package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.PhotoStorage
import com.example.model.NotebookCover
import com.example.model.NotebookPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object PdfExporter {
    private const val PAGE_WIDTH = 595 // A4 pt at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 44f

    suspend fun exportToPdf(
        context: Context,
        cover: NotebookCover,
        pages: List<NotebookPage>,
        photoStorage: PhotoStorage,
        includeCover: Boolean = true,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply {
                if (!exists()) mkdirs()
            }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val outputFile = File(exportDir, "zimniy_bloknot_$stamp.pdf")

            val displayTypeface = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
            val serifTypeface = ResourcesCompat.getFont(context, R.font.lora) ?: Typeface.SERIF
            val bodyTypeface = ResourcesCompat.getFont(context, R.font.nunito) ?: Typeface.SANS_SERIF

            val pdf = PdfDocument()
            try {
                var pageNumber = 1
                if (includeCover) {
                    val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber++).create()
                    val pdfPage = pdf.startPage(info)
                    drawCoverPage(pdfPage.canvas, cover, pages.size, displayTypeface, serifTypeface, bodyTypeface)
                    pdf.finishPage(pdfPage)
                }

                pages.forEachIndexed { idx, sheet ->
                    val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber++).create()
                    val pdfPage = pdf.startPage(info)
                    drawSheetPage(
                        canvas = pdfPage.canvas,
                        page = sheet,
                        sheetNumber = idx + 1,
                        totalSheets = pages.size,
                        photoStorage = photoStorage,
                        displayTypeface = displayTypeface,
                        serifTypeface = serifTypeface,
                        bodyTypeface = bodyTypeface,
                    )
                    pdf.finishPage(pdfPage)
                }

                FileOutputStream(outputFile).use { stream ->
                    pdf.writeTo(stream)
                }
            } finally {
                pdf.close()
            }
            outputFile
        }
    }

    private fun drawCoverPage(
        canvas: Canvas,
        cover: NotebookCover,
        sheetCount: Int,
        displayTypeface: Typeface,
        serifTypeface: Typeface,
        bodyTypeface: Typeface,
    ) {
        val emerald = Color.parseColor("#0F3A2F")
        val gold = Color.parseColor("#C9A24B")
        val goldSoft = Color.parseColor("#E6CE8A")
        val cream = Color.parseColor("#FDF8F0")

        // Deep pine velvet cover
        canvas.drawColor(emerald)

        // Outer & inner ornate gold frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = gold
            strokeWidth = 2.2f
        }
        canvas.drawRoundRect(RectF(28f, 28f, PAGE_WIDTH - 28f, PAGE_HEIGHT - 28f), 14f, 14f, framePaint)
        framePaint.strokeWidth = 0.8f
        framePaint.color = goldSoft
        canvas.drawRoundRect(RectF(36f, 36f, PAGE_WIDTH - 36f, PAGE_HEIGHT - 36f), 10f, 10f, framePaint)

        // Delicate falling snowflakes across the cover
        val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 255, 252, 240)
            strokeWidth = 1.2f
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val flakes = listOf(
            Triple(95f, 110f, 18f),
            Triple(490f, 125f, 16f),
            Triple(140f, 250f, 10f),
            Triple(460f, 290f, 11f),
            Triple(88f, 640f, 14f),
            Triple(505f, 680f, 20f),
            Triple(165f, 745f, 11f),
            Triple(425f, 735f, 9f),
        )
        flakes.forEach { (cx, cy, r) -> drawSnowflake(canvas, cx, cy, r, snowPaint) }

        // Central grand snowflake emblem
        val emblemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldSoft
            strokeWidth = 2.6f
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, 201, 162, 75)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(PAGE_WIDTH / 2f, 275f, 72f, circlePaint)
        drawSnowflake(canvas, PAGE_WIDTH / 2f, 275f, 52f, emblemPaint)

        // Year badge
        val yearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldSoft
            textSize = 18f
            typeface = serifTypeface
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.25f
        }
        canvas.drawText(cover.yearLabel, PAGE_WIDTH / 2f, 386f, yearPaint)

        // Main title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cream
            textSize = 38f
            typeface = displayTypeface
        }
        drawCenteredTextBlock(canvas, cover.notebookTitle, titlePaint, PAGE_WIDTH - 120, PAGE_WIDTH / 2f, 420f)

        // Gold divider line
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            strokeWidth = 1.5f
        }
        canvas.drawLine(PAGE_WIDTH / 2f - 70f, 520f, PAGE_WIDTH / 2f + 70f, 520f, divPaint)

        // Subtitle
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 244, 238, 224)
            textSize = 16f
            typeface = serifTypeface
        }
        drawCenteredTextBlock(canvas, cover.notebookSubtitle, subPaint, PAGE_WIDTH - 140, PAGE_WIDTH / 2f, 544f)

        // Footer metadata
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldSoft
            textSize = 12f
            typeface = bodyTypeface
            textAlign = Paint.Align.CENTER
        }
        val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("ru")).format(Date())
        canvas.drawText(
            "Листков: $sheetCount  •  Экспорт: $dateStr",
            PAGE_WIDTH / 2f,
            PAGE_HEIGHT - 74f,
            footerPaint,
        )
    }

    private fun drawSheetPage(
        canvas: Canvas,
        page: NotebookPage,
        sheetNumber: Int,
        totalSheets: Int,
        photoStorage: PhotoStorage,
        displayTypeface: Typeface,
        serifTypeface: Typeface,
        bodyTypeface: Typeface,
    ) {
        val palette = page.resolvedTheme().palette()
        val paperBg = palette.paperBg.toArgb()
        val headerBg = palette.headerBg.toArgb()
        val accent = palette.accent.toArgb()
        val gold = palette.gold.toArgb()
        val ink = palette.ink.toArgb()
        val secondaryInk = palette.secondaryInk.toArgb()
        val borderColor = palette.border.toArgb()

        // Fill paper background
        canvas.drawColor(paperBg)

        // Top festive header strip
        val headerRect = RectF(0f, 0f, PAGE_WIDTH.toFloat(), 118f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerBg }
        canvas.drawRect(headerRect, headerPaint)

        // Gold trim under header
        val goldTrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            strokeWidth = 2f
        }
        canvas.drawLine(0f, 118f, PAGE_WIDTH.toFloat(), 118f, goldTrim)

        // Snowflakes inside header
        val headerSnowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
            strokeCap = Paint.Cap.ROUND
        }
        drawSnowflake(canvas, 520f, 44f, 18f, headerSnowPaint)
        drawSnowflake(canvas, 558f, 82f, 10f, headerSnowPaint)
        drawSnowflake(canvas, 478f, 86f, 8f, headerSnowPaint)

        // Inner paper border frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(RectF(24f, 134f, PAGE_WIDTH - 24f, PAGE_HEIGHT - 28f), 10f, 10f, framePaint)

        // Category + date line in header
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 255, 248, 228)
            textSize = 10.5f
            typeface = bodyTypeface
            letterSpacing = 0.08f
        }
        val headerMeta = buildString {
            append(page.resolvedTheme().labelRu.uppercase(Locale.forLanguageTag("ru")))
            if (page.dateLabel.isNotBlank()) {
                append("  •  ")
                append(page.dateLabel)
            }
        }
        canvas.drawText(headerMeta, MARGIN, 40f, tagPaint)

        // Sheet Title in header
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = displayTypeface
        }
        val titleLayout = StaticLayout.Builder
            .obtain(page.title.ifBlank { "Праздничный листок" }, 0, page.title.ifBlank { "Праздничный листок" }.length, titlePaint, PAGE_WIDTH - 160)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(MARGIN, 52f)
        titleLayout.draw(canvas)
        canvas.restore()

        var cursorY = 156f
        val contentWidth = (PAGE_WIDTH - MARGIN * 2).toInt()

        // Subtitle
        if (page.subtitle.isNotBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryInk
                textSize = 13.5f
                typeface = serifTypeface
            }
            val subLayout = StaticLayout.Builder
                .obtain(page.subtitle, 0, page.subtitle.length, subPaint, contentWidth)
                .setMaxLines(3)
                .build()
            canvas.save()
            canvas.translate(MARGIN, cursorY)
            subLayout.draw(canvas)
            canvas.restore()
            cursorY += subLayout.height + 14f
        }

        // Body text
        if (page.body.isNotBlank()) {
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink
                textSize = 11.8f
                typeface = bodyTypeface
            }
            val bodyLayout = StaticLayout.Builder
                .obtain(page.body, 0, page.body.length, bodyPaint, contentWidth)
                .setLineSpacing(4f, 1.1f)
                .build()
            val maxBodyHeight = if (page.photoFiles.isNotEmpty()) 250 else 440
            canvas.save()
            canvas.translate(MARGIN, cursorY)
            canvas.clipRect(0f, 0f, contentWidth.toFloat(), maxBodyHeight.toFloat())
            bodyLayout.draw(canvas)
            canvas.restore()
            cursorY += min(bodyLayout.height, maxBodyHeight) + 18f
        }

        // Checklist items
        val entries = page.decodedItems()
        if (entries.isNotEmpty() && cursorY < PAGE_HEIGHT - 120f) {
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 11f
                typeface = bodyTypeface
                isFakeBoldText = true
            }
            canvas.drawText("СПИСОК (${entries.count { it.checked }}/${entries.size})", MARGIN, cursorY, sectionPaint)
            cursorY += 12f

            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
            val checkFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                style = Paint.Style.FILL
            }
            val checkMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
                strokeCap = Paint.Cap.ROUND
            }
            val itemTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink
                textSize = 11.5f
                typeface = bodyTypeface
            }

            for (entry in entries) {
                if (cursorY > PAGE_HEIGHT - (if (page.photoFiles.isNotEmpty()) 250f else 66f)) break
                val boxRect = RectF(MARGIN, cursorY, MARGIN + 12f, cursorY + 12f)
                if (entry.checked) {
                    canvas.drawRoundRect(boxRect, 3f, 3f, checkFillPaint)
                    canvas.drawLine(MARGIN + 2.5f, cursorY + 6f, MARGIN + 5f, cursorY + 9f, checkMarkPaint)
                    canvas.drawLine(MARGIN + 5f, cursorY + 9f, MARGIN + 9.5f, cursorY + 3f, checkMarkPaint)
                    itemTextPaint.flags = itemTextPaint.flags or Paint.STRIKE_THRU_TEXT_FLAG
                    itemTextPaint.color = secondaryInk
                } else {
                    canvas.drawRoundRect(boxRect, 3f, 3f, boxPaint)
                    itemTextPaint.flags = itemTextPaint.flags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                    itemTextPaint.color = ink
                }
                val itemLayout = StaticLayout.Builder
                    .obtain(entry.text, 0, entry.text.length, itemTextPaint, contentWidth - 24)
                    .setMaxLines(2)
                    .build()
                canvas.save()
                canvas.translate(MARGIN + 20f, cursorY - 2f)
                itemLayout.draw(canvas)
                canvas.restore()
                cursorY += maxOf(18f, itemLayout.height + 6f)
            }
            cursorY += 12f
        }

        // Photos in Polaroid frames
        if (page.photoFiles.isNotEmpty() && cursorY < PAGE_HEIGHT - 160f) {
            val cols = 2
            val gap = 14f
            val cardWidth = (contentWidth - gap) / cols
            val cardHeight = min(180f, (PAGE_HEIGHT - 74f - cursorY).coerceAtLeast(120f))
            val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#3E3B35")
                textSize = 9.5f
                typeface = serifTypeface
                textAlign = Paint.Align.CENTER
            }
            val polaroidBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            val polaroidStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DCD3C5")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }

            page.photoFiles.take(4).forEachIndexed { index, fileName ->
                val col = index % cols
                val row = index / cols
                val left = MARGIN + col * (cardWidth + gap)
                val top = cursorY + row * (cardHeight + 12f)
                if (top + cardHeight > PAGE_HEIGHT - 44f) return@forEachIndexed

                val bitmap = photoStorage.loadBitmapForPdf(fileName, maxDimension = 700)
                val frame = RectF(left, top, left + cardWidth, top + cardHeight)
                canvas.drawRoundRect(frame, 4f, 4f, polaroidBg)
                canvas.drawRoundRect(frame, 4f, 4f, polaroidStroke)

                val photoRect = RectF(left + 7f, top + 7f, left + cardWidth - 7f, top + cardHeight - 26f)
                if (bitmap != null) {
                    drawCenterCropBitmap(canvas, bitmap, photoRect)
                    bitmap.recycle()
                }
                val caption = page.photoCaptions.getOrNull(index).orEmpty().ifBlank { "Зимний снимок" }
                canvas.drawText(
                    caption.take(30),
                    frame.centerX(),
                    frame.bottom - 9f,
                    captionPaint,
                )
            }
        }

        // Footer page number
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryInk
            textSize = 9.5f
            typeface = bodyTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "❄  Страница $sheetNumber из $totalSheets  •  Зимний блокнот  ❄",
            PAGE_WIDTH / 2f,
            PAGE_HEIGHT - 40f,
            footerPaint,
        )
    }

    private fun drawCenterCropBitmap(canvas: Canvas, bitmap: Bitmap, dest: RectF) {
        val srcRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val dstRatio = dest.width() / dest.height()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bitmap.height * dstRatio).toInt()
            val x = (bitmap.width - cropW) / 2
            Rect(x, 0, x + cropW, bitmap.height)
        } else {
            val cropH = (bitmap.width / dstRatio).toInt()
            val y = (bitmap.height - cropH) / 2
            Rect(0, y, bitmap.width, y + cropH)
        }
        canvas.drawBitmap(bitmap, srcRect, dest, null)
    }

    private fun drawCenteredTextBlock(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        width: Int,
        centerX: Float,
        topY: Float,
    ) {
        if (text.isBlank()) return
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(centerX - width / 2f, topY)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawSnowflake(canvas: Canvas, cx: Float, cy: Float, radius: Float, paint: Paint) {
        for (i in 0 until 6) {
            val angle = Math.toRadians(i * 60.0)
            val ex = cx + (cos(angle) * radius).toFloat()
            val ey = cy + (sin(angle) * radius).toFloat()
            canvas.drawLine(cx, cy, ex, ey, paint)

            val branchStart = radius * 0.58f
            val branchLen = radius * 0.28f
            val bx = cx + (cos(angle) * branchStart).toFloat()
            val by = cy + (sin(angle) * branchStart).toFloat()
            for (dir in listOf(-1, 1)) {
                val bAngle = angle + Math.toRadians(dir * 42.0)
                val bex = bx + (cos(bAngle) * branchLen).toFloat()
                val bey = by + (sin(bAngle) * branchLen).toFloat()
                canvas.drawLine(bx, by, bex, bey, paint)
            }
        }
    }

    fun sharePdf(context: Context, file: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Зимний блокнот PDF")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Поделиться PDF"))
    }

    fun openPdf(context: Context, file: File): Boolean {
        return try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
