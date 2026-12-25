package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.example.ui.theme.CreamGoldPalette
import com.example.ui.theme.CranberryHollyPalette
import com.example.ui.theme.EmeraldGoldPalette
import com.example.ui.theme.FrostBluePalette
import com.example.ui.theme.SheetPalette
import com.example.ui.theme.StarryNightPalette
import com.example.ui.theme.WinterForestPalette
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PageTheme(
    val id: String,
    val labelRu: String,
    @DrawableRes val bannerRes: Int,
) {
    EMERALD_GOLD("emerald_gold", "Хвоя и золото", R.drawable.img_cover_hero),
    WINTER_FOREST("winter_forest", "Снежный лес", R.drawable.img_winter_forest),
    CRANBERRY_HOLLY("cranberry_holly", "Клюква и свечи", R.drawable.img_cozy_holiday),
    CREAM_GOLD("cream_gold", "Кремовый винтаж", R.drawable.img_festive_wreath),
    STARRY_NIGHT("starry_night", "Ночное небо", R.drawable.img_winter_forest),
    FROST_BLUE("frost_blue", "Морозное утро", R.drawable.img_winter_forest);

    fun palette(): SheetPalette = when (this) {
        EMERALD_GOLD -> EmeraldGoldPalette
        WINTER_FOREST -> WinterForestPalette
        CRANBERRY_HOLLY -> CranberryHollyPalette
        CREAM_GOLD -> CreamGoldPalette
        STARRY_NIGHT -> StarryNightPalette
        FROST_BLUE -> FrostBluePalette
    }

    companion object {
        fun fromId(raw: String?): PageTheme =
            entries.firstOrNull { it.id == raw } ?: EMERALD_GOLD
    }
}

enum class PageKind(
    val id: String,
    val labelRu: String,
    val hintRu: String,
) {
    NOTES("notes", "Заметка", "Свободные мысли, итоги, воспоминания"),
    CHECKLIST("checklist", "Список", "Пункты, подарки, желания и галочки"),
    PHOTOS("photos", "Фотоальбом", "Тёплые снимки с подписями"),
    LETTER("letter", "Письмо", "Послание себе или близким");

    companion object {
        fun fromId(raw: String?): PageKind =
            entries.firstOrNull { it.id == raw } ?: NOTES
    }
}

enum class SnowIntensity(val labelRu: String, val flakeCount: Int, val speedMultiplier: Float) {
    GENTLE("Нежный снег", 28, 0.7f),
    MAGIC("Снегопад", 56, 1.15f),
    OFF("Без снега", 0, 0f);

    fun next(): SnowIntensity = when (this) {
        GENTLE -> MAGIC
        MAGIC -> OFF
        OFF -> GENTLE
    }
}

data class ChecklistEntry(
    val checked: Boolean,
    val text: String,
)

fun encodeChecklistEntry(checked: Boolean, text: String): String =
    "${if (checked) "1" else "0"}|${text.trim().take(280)}"

fun decodeChecklistEntry(raw: String): ChecklistEntry {
    return if (raw.startsWith("1|")) {
        ChecklistEntry(true, raw.removePrefix("1|"))
    } else if (raw.startsWith("0|")) {
        ChecklistEntry(false, raw.removePrefix("0|"))
    } else {
        ChecklistEntry(false, raw)
    }
}

@Keep
@IgnoreExtraProperties
data class NotebookPage(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val theme: String = PageTheme.EMERALD_GOLD.id,
    val kind: String = PageKind.NOTES.id,
    val orderIndex: Long = 0L,
    val items: List<String> = emptyList(),
    val photoFiles: List<String> = emptyList(),
    val photoCaptions: List<String> = emptyList(),
    val dateLabel: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedTheme(): PageTheme = PageTheme.fromId(theme)
    fun resolvedKind(): PageKind = PageKind.fromId(kind)
    fun decodedItems(): List<ChecklistEntry> = items.map(::decodeChecklistEntry)
    fun completedCount(): Int = decodedItems().count { it.checked }
}

@Keep
@IgnoreExtraProperties
data class NotebookCover(
    @DocumentId val id: String = "",
    val notebookTitle: String = "Зимний блокнот",
    val notebookSubtitle: String = "Самые тёплые планы, мечты и фото",
    val yearLabel: String = "2027",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PageFilter(val labelRu: String) {
    ALL("Все листки"),
    FAVORITES("Избранное"),
    CHECKLISTS("Списки"),
    PHOTOS("С фото"),
    LETTERS("Письма"),
}

data class DefaultPageSeed(
    val docId: String,
    val title: String,
    val subtitle: String,
    val body: String,
    val theme: PageTheme,
    val kind: PageKind,
    val orderIndex: Long,
    val items: List<String>,
    val dateLabel: String,
    val favorite: Boolean,
)

fun defaultFestivePages(): List<DefaultPageSeed> = listOf(
    DefaultPageSeed(
        docId = "page_year_review",
        title = "Итоги года",
        subtitle = "За что я благодарю уходящий год",
        body = "Три главных события, которые согрели сердце:\n1. \n2. \n3. \n\nЧему важному я научилась(ся) за этот год:\n",
        theme = PageTheme.EMERALD_GOLD,
        kind = PageKind.NOTES,
        orderIndex = 0L,
        items = listOf(
            encodeChecklistEntry(true, "Загадать желание под бой курантов"),
            encodeChecklistEntry(false, "Сделать уютное зимнее фото"),
            encodeChecklistEntry(false, "Поблагодарить самых близких"),
        ),
        dateLabel = "25 дек 2026",
        favorite = true,
    ),
    DefaultPageSeed(
        docId = "page_wishes_goals",
        title = "Карта желаний",
        subtitle = "Мечты и маленькие шаги в новый год",
        body = "Слово-девиз наступающего года: \n\nСамая смелая мечта:\n",
        theme = PageTheme.WINTER_FOREST,
        kind = PageKind.CHECKLIST,
        orderIndex = 1L,
        items = listOf(
            encodeChecklistEntry(false, "Путешествие в место мечты"),
            encodeChecklistEntry(false, "Больше времени на отдых и близких"),
            encodeChecklistEntry(false, "Освоить новое творческое хобби"),
            encodeChecklistEntry(false, "Прочитать 12 вдохновляющих книг"),
            encodeChecklistEntry(false, "Сохранить традицию семейных ужинов"),
        ),
        dateLabel = "Декабрь 2026",
        favorite = true,
    ),
    DefaultPageSeed(
        docId = "page_gifts",
        title = "Список подарков",
        subtitle = "Кому подарить кусочек волшебства",
        body = "Идеи упаковки: крафтовая бумага, бархатная лента, веточка пихты и открытка от руки.\n",
        theme = PageTheme.CRANBERRY_HOLLY,
        kind = PageKind.CHECKLIST,
        orderIndex = 2L,
        items = listOf(
            encodeChecklistEntry(false, "Маме — тёплый плед и любимый чай"),
            encodeChecklistEntry(false, "Папе — книга или кожаный аксессуар"),
            encodeChecklistEntry(false, "Близкому другу — уютный свитер"),
            encodeChecklistEntry(false, "Сладкие наборы и открытки коллегам"),
            encodeChecklistEntry(false, "Порадовать себя маленьким сюрпризом"),
        ),
        dateLabel = "До 31 дек",
        favorite = false,
    ),
    DefaultPageSeed(
        docId = "page_menu",
        title = "Новогоднее меню",
        subtitle = "Ароматы корицы, мандаринов и домашнего уюта",
        body = "Любимые семейные рецепты и список покупок к праздничному столу.\n\nСекретный ингредиент вечера: хорошее настроение и свечи!\n",
        theme = PageTheme.CREAM_GOLD,
        kind = PageKind.CHECKLIST,
        orderIndex = 3L,
        items = listOf(
            encodeChecklistEntry(false, "Закуски и сырная тарелка"),
            encodeChecklistEntry(false, "Главное горячее блюдо"),
            encodeChecklistEntry(false, "Имбирное печенье или торт"),
            encodeChecklistEntry(false, "Глинтвейн или какао с маршмеллоу"),
            encodeChecklistEntry(false, "Корзина спелых мандаринов"),
        ),
        dateLabel = "31 дек 2026",
        favorite = false,
    ),
    DefaultPageSeed(
        docId = "page_letter_future",
        title = "Письмо в будущее",
        subtitle = "Открою ровно через один год",
        body = "Здравствуй, дорогая(ой) я из будущего!\n\nСегодня за окном зима, пахнет хвоей и приближается праздник. Я хочу, чтобы ты помнил(а), как много у тебя сил и света.\n\nВот что для меня важно прямо сейчас:\n",
        theme = PageTheme.STARRY_NIGHT,
        kind = PageKind.LETTER,
        orderIndex = 4L,
        items = emptyList(),
        dateLabel = "1 янв 2027",
        favorite = true,
    ),
    DefaultPageSeed(
        docId = "page_photo_memories",
        title = "Зимние фото",
        subtitle = "Мгновения, которые хочется сохранить",
        body = "Добавь сюда снимки наряженной ёлки, прогулки под снегопадом, праздничного стола и улыбок любимых людей. Все фото красиво попадут в PDF-книгу!",
        theme = PageTheme.FROST_BLUE,
        kind = PageKind.PHOTOS,
        orderIndex = 5L,
        items = emptyList(),
        dateLabel = "Зима 2026/27",
        favorite = false,
    ),
    DefaultPageSeed(
        docId = "page_holiday_prep",
        title = "Подготовка к чуду",
        subtitle = "Уютные дела перед главной ночью",
        body = "Не спеши успеть всё идеально — пусть каждый пункт приносит радость и спокойствие.\n",
        theme = PageTheme.EMERALD_GOLD,
        kind = PageKind.CHECKLIST,
        orderIndex = 6L,
        items = listOf(
            encodeChecklistEntry(false, "Нарядить ёлку и повесить гирлянды"),
            encodeChecklistEntry(false, "Посмотреть любимый новогодний фильм"),
            encodeChecklistEntry(false, "Приготовить праздничный наряд"),
            encodeChecklistEntry(false, "Подписать бумажные открытки"),
            encodeChecklistEntry(false, "Составить плейлист для ночи 31 декабря"),
        ),
        dateLabel = "Декабрь",
        favorite = false,
    ),
    DefaultPageSeed(
        docId = "page_winter_holidays",
        title = "Планы на каникулы",
        subtitle = "Медленные утра и сказочные прогулки",
        body = "Выпиши идеи для уютных январских выходных: каток, настольные игры, термос с чаем в парке и долгие разговоры.\n",
        theme = PageTheme.CRANBERRY_HOLLY,
        kind = PageKind.CHECKLIST,
        orderIndex = 7L,
        items = listOf(
            encodeChecklistEntry(false, "Прогулка по снежному парку"),
            encodeChecklistEntry(false, "Вечер настольных игр"),
            encodeChecklistEntry(false, "Сходить на каток или горку"),
            encodeChecklistEntry(false, "Встретиться с друзьями за кофе"),
        ),
        dateLabel = "Январь 2027",
        favorite = false,
    ),
)
