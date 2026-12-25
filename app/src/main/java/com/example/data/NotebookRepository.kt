package com.example.data

import com.example.model.NotebookCover
import com.example.model.NotebookPage
import com.example.model.PageKind
import com.example.model.PageTheme
import com.example.model.defaultFestivePages
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class NotebookRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Войдите через Google, чтобы работать с блокнотом.")

    private fun pagesCollection(uid: String) =
        db.collection("users").document(uid).collection("pages")

    private fun coverDocument(uid: String) =
        db.collection("users").document(uid).collection("meta").document("cover")

    fun observePages(userId: String): Flow<List<NotebookPage>> = flow {
        val path = "users/$userId/pages"
        emitAll(
            pagesCollection(userId)
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NotebookPage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCover(userId: String): Flow<NotebookCover> = flow {
        val path = "users/$userId/meta/cover"
        emitAll(
            coverDocument(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        NotebookCover::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ) ?: NotebookCover()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedDefaultsIfEmpty(userId: String): Result<Unit> {
        var path = "users/$userId/pages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Пользователь изменился." }

            val existing = pagesCollection(uid).limit(1).get().await()
            if (existing.isEmpty) {
                val batch = db.batch()
                defaultFestivePages().forEach { seed ->
                    val docRef = pagesCollection(uid).document(seed.docId)
                    batch.set(
                        docRef,
                        mapOf(
                            "title" to seed.title.take(100),
                            "subtitle" to seed.subtitle.take(160),
                            "body" to seed.body.take(8000),
                            "theme" to seed.theme.id,
                            "kind" to seed.kind.id,
                            "orderIndex" to seed.orderIndex,
                            "items" to seed.items.take(60),
                            "photoFiles" to emptyList<String>(),
                            "photoCaptions" to emptyList<String>(),
                            "dateLabel" to seed.dateLabel.take(40),
                            "favorite" to seed.favorite,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                val coverSnap = coverDocument(uid).get().await()
                if (!coverSnap.exists()) {
                    batch.set(
                        coverDocument(uid),
                        mapOf(
                            "notebookTitle" to "Зимний блокнот",
                            "notebookSubtitle" to "Самые тёплые планы, мечты и фото",
                            "yearLabel" to "2027",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createPage(
        userId: String,
        title: String,
        subtitle: String,
        theme: PageTheme,
        kind: PageKind,
        orderIndex: Long,
        dateLabel: String,
    ): Result<String> {
        val docId = "page_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$userId/pages/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Пользователь изменился." }
            val cleanTitle = title.trim().ifBlank { "Новый листок" }.take(100)
            val initialItems = if (kind == PageKind.CHECKLIST) {
                listOf("0|Первый пункт списка")
            } else {
                emptyList()
            }
            val payload = mapOf(
                "title" to cleanTitle,
                "subtitle" to subtitle.trim().take(160),
                "body" to "",
                "theme" to theme.id,
                "kind" to kind.id,
                "orderIndex" to orderIndex.coerceIn(0L, 10000L),
                "items" to initialItems,
                "photoFiles" to emptyList<String>(),
                "photoCaptions" to emptyList<String>(),
                "dateLabel" to dateLabel.trim().take(40),
                "favorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            pagesCollection(uid).document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePage(userId: String, page: NotebookPage): Result<Unit> {
        val path = "users/$userId/pages/${page.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Пользователь изменился." }
            require(page.id.isNotBlank()) { "ID страницы пустой." }

            val cleanTitle = page.title.trim().ifBlank { "Без названия" }.take(100)
            val cleanItems = page.items.take(60).map { it.take(300) }
            val cleanPhotoFiles = page.photoFiles.take(8).map { it.take(120) }
            val cleanCaptions = page.photoCaptions.take(8).map { it.take(200) }

            val updates = mapOf(
                "title" to cleanTitle,
                "subtitle" to page.subtitle.take(160),
                "body" to page.body.take(8000),
                "theme" to page.resolvedTheme().id,
                "kind" to page.resolvedKind().id,
                "orderIndex" to page.orderIndex.coerceIn(0L, 10000L),
                "items" to cleanItems,
                "photoFiles" to cleanPhotoFiles,
                "photoCaptions" to cleanCaptions,
                "dateLabel" to page.dateLabel.take(40),
                "favorite" to page.favorite,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            pagesCollection(uid).document(page.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePage(userId: String, pageId: String): Result<Unit> {
        val path = "users/$userId/pages/$pageId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Пользователь изменился." }
            require(pageId.isNotBlank()) { "ID страницы пустой." }
            pagesCollection(uid).document(pageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCover(
        userId: String,
        title: String,
        subtitle: String,
        yearLabel: String,
    ): Result<Unit> {
        val path = "users/$userId/meta/cover"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Пользователь изменился." }
            val cleanTitle = title.trim().ifBlank { "Зимний блокнот" }.take(80)
            val cleanSub = subtitle.trim().take(140)
            val cleanYear = yearLabel.trim().ifBlank { "2027" }.take(20)
            val ref = coverDocument(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "notebookTitle" to cleanTitle,
                        "notebookSubtitle" to cleanSub,
                        "yearLabel" to cleanYear,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "notebookTitle" to cleanTitle,
                        "notebookSubtitle" to cleanSub,
                        "yearLabel" to cleanYear,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
