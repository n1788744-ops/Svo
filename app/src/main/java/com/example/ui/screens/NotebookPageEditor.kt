package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.PhotoStorage
import com.example.model.NotebookPage
import com.example.model.PageTheme
import com.example.ui.components.OrnamentalGoldDivider
import com.example.ui.components.PolaroidPhotoCard
import com.example.ui.components.drawRuledPaperLines
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.CranberryVelvet
import com.example.ui.theme.LoraFont
import com.example.ui.theme.PlayfairDisplayFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.absoluteValue

@Composable
fun NotebookPageEditor(
    pages: List<NotebookPage>,
    initialPageId: String?,
    photoStorage: PhotoStorage,
    onActivePageChanged: (NotebookPage) -> Unit,
    onSavePage: (NotebookPage, Boolean) -> Unit,
    onToggleFavorite: (NotebookPage) -> Unit,
    onChangeTheme: (NotebookPage, PageTheme) -> Unit,
    onToggleChecklist: (NotebookPage, Int) -> Unit,
    onAddChecklist: (NotebookPage, String) -> Unit,
    onRemoveChecklist: (NotebookPage, Int) -> Unit,
    onAttachPhoto: (NotebookPage, android.net.Uri) -> Unit,
    onUpdateCaption: (NotebookPage, Int, String) -> Unit,
    onRemovePhoto: (NotebookPage, Int) -> Unit,
    onDeletePage: (NotebookPage) -> Unit,
    onExportSingleSheet: (NotebookPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pages.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Нажмите «+», чтобы добавить первый праздничный листок",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val initialIndex = remember(pages, initialPageId) {
        pages.indexOfFirst { it.id == initialPageId }.takeIf { it >= 0 } ?: 0
    }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(initialPageId, pages.size) {
        if (initialPageId != null) {
            val targetIdx = pages.indexOfFirst { it.id == initialPageId }
            if (targetIdx >= 0 && targetIdx != pagerState.currentPage) {
                pagerState.animateScrollToPage(targetIdx)
            }
        }
    }

    LaunchedEffect(pagerState.currentPage, pages) {
        pages.getOrNull(pagerState.currentPage)?.let(onActivePageChanged)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Page indicator / flipping ribbon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = {
                    if (pagerState.currentPage > 0) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    }
                },
                enabled = pagerState.currentPage > 0,
                modifier = Modifier.testTag("prev_page_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Предыдущий листок",
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Листок ${pagerState.currentPage + 1} из ${pages.size}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = LoraFont),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    pages.take(12).forEachIndexed { idx, _ ->
                        val active = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (active) 18.dp else 5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                ),
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    if (pagerState.currentPage < pages.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                enabled = pagerState.currentPage < pages.lastIndex,
                modifier = Modifier.testTag("next_page_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Следующий листок",
                )
            }
        }

        // Flipping Notebook Sheets Pager
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { index ->
            val page = pages[index]
            val pageOffset = ((pagerState.currentPage - index) + pagerState.currentPageOffsetFraction)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
                        val scale = lerp(0.92f, 1f, 1f - absOffset)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(0.65f, 1f, 1f - absOffset)
                        rotationY = -pageOffset * 10f
                        cameraDistance = 12f * density
                    }
                    .padding(bottom = 86.dp),
            ) {
                SingleFestiveSheet(
                    page = page,
                    photoStorage = photoStorage,
                    onSavePage = onSavePage,
                    onToggleFavorite = { onToggleFavorite(page) },
                    onChangeTheme = { onChangeTheme(page, it) },
                    onToggleChecklist = { onToggleChecklist(page, it) },
                    onAddChecklist = { onAddChecklist(page, it) },
                    onRemoveChecklist = { onRemoveChecklist(page, it) },
                    onAttachPhoto = { onAttachPhoto(page, it) },
                    onUpdateCaption = { photoIdx, caption -> onUpdateCaption(page, photoIdx, caption) },
                    onRemovePhoto = { onRemovePhoto(page, it) },
                    onDeletePage = { onDeletePage(page) },
                    onExportPdf = { onExportSingleSheet(page) },
                )
            }
        }
    }
}

@Composable
private fun SingleFestiveSheet(
    page: NotebookPage,
    photoStorage: PhotoStorage,
    onSavePage: (NotebookPage, Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    onChangeTheme: (PageTheme) -> Unit,
    onToggleChecklist: (Int) -> Unit,
    onAddChecklist: (String) -> Unit,
    onRemoveChecklist: (Int) -> Unit,
    onAttachPhoto: (android.net.Uri) -> Unit,
    onUpdateCaption: (Int, String) -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onDeletePage: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val theme = page.resolvedTheme()
    val palette = theme.palette()

    var titleText by remember(page.id) { mutableStateOf(page.title) }
    var subtitleText by remember(page.id) { mutableStateOf(page.subtitle) }
    var bodyText by remember(page.id) { mutableStateOf(page.body) }
    var dateText by remember(page.id) { mutableStateOf(page.dateLabel) }
    var newItemText by remember(page.id) { mutableStateOf("") }
    var hasDirtyText by remember(page.id) { mutableStateOf(false) }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var captionEditIndex by remember { mutableStateOf<Int?>(null) }
    var fullScreenPhoto by remember { mutableStateOf<Pair<File, String>?>(null) }

    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(theme.bannerRes)
    } else {
        null
    }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                onAttachPhoto(uri)
            }
        },
    )

    // Keep text fields synced when switching cloud state (only if user isn't mid-edit)
    LaunchedEffect(page.title, page.subtitle, page.body, page.dateLabel) {
        if (!hasDirtyText) {
            titleText = page.title
            subtitleText = page.subtitle
            bodyText = page.body
            dateText = page.dateLabel
        }
    }

    // Auto-save text changes after short pause so user never loses writing
    LaunchedEffect(titleText, subtitleText, bodyText, dateText, hasDirtyText) {
        if (hasDirtyText) {
            delay(900L)
            onSavePage(
                page.copy(
                    title = titleText.ifBlank { "Без названия" },
                    subtitle = subtitleText,
                    body = bodyText,
                    dateLabel = dateText,
                ),
                true,
            )
            hasDirtyText = false
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.paperBg,
        border = BorderStroke(1.3.dp, palette.border),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Festive Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            ) {
                AsyncImage(
                    model = theme.bannerRes,
                    contentDescription = theme.labelRu,
                    placeholder = previewBanner,
                    error = previewBanner,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.headerBg.copy(alpha = 0.42f),
                                    palette.headerBg.copy(alpha = 0.88f),
                                ),
                            ),
                        ),
                )

                // Top header actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.30f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = page.resolvedKind().labelRu,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    Row {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("editor_favorite_button"),
                        ) {
                            Icon(
                                imageVector = if (page.favorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Избранное",
                                tint = if (page.favorite) ChampagneGoldLight else Color.White,
                            )
                        }
                        IconButton(
                            onClick = onExportPdf,
                            modifier = Modifier.testTag("editor_export_pdf_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = "Экспорт листка в PDF",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("editor_delete_page_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Удалить листок",
                                tint = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                }

                // Editable Title & Date inside the festive banner
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    BasicTextField(
                        value = dateText,
                        onValueChange = {
                            if (it.length <= 40) {
                                dateText = it
                                hasDirtyText = true
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelMedium.copy(
                            color = ChampagneGoldLight,
                            letterSpacing = 0.8.sp,
                        ),
                        cursorBrush = SolidColor(ChampagneGoldLight),
                        decorationBox = { inner ->
                            if (dateText.isEmpty()) {
                                Text("Добавить дату…", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.6f))
                            }
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicTextField(
                        value = titleText,
                        onValueChange = {
                            if (it.length <= 100) {
                                titleText = it
                                hasDirtyText = true
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = PlayfairDisplayFont,
                            color = Color.White,
                        ),
                        cursorBrush = SolidColor(Color.White),
                        decorationBox = { inner ->
                            if (titleText.isEmpty()) {
                                Text("Название листка…", style = MaterialTheme.typography.headlineLarge, color = Color.White.copy(alpha = 0.6f))
                            }
                            inner()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_title_input"),
                    )
                }
            }

            // Gold trim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(palette.gold),
            )

            // Festive paper theme picker strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(PageTheme.entries) { option ->
                    val optPalette = option.palette()
                    val selected = option == theme
                    Surface(
                        onClick = { onChangeTheme(option) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) optPalette.headerBg else optPalette.chipBg,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 0.8.dp,
                            color = if (selected) optPalette.gold else optPalette.border,
                        ),
                        modifier = Modifier.testTag("editor_theme_${option.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = option.labelRu,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else optPalette.chipText,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Poetic subtitle field
                BasicTextField(
                    value = subtitleText,
                    onValueChange = {
                        if (it.length <= 160) {
                            subtitleText = it
                            hasDirtyText = true
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = LoraFont,
                        color = palette.secondaryInk,
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    decorationBox = { inner ->
                        if (subtitleText.isEmpty()) {
                            Text(
                                text = "Короткая подпись или настроение страницы…",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = LoraFont),
                                color = palette.secondaryInk.copy(alpha = 0.55f),
                            )
                        }
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                OrnamentalGoldDivider(color = palette.gold)

                // Ruled Paper Notes Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(0.8.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .drawBehind {
                            drawRuledPaperLines(
                                lineColor = palette.lineColor,
                                spacingPx = 28.dp.toPx(),
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    BasicTextField(
                        value = bodyText,
                        onValueChange = {
                            if (it.length <= 8000) {
                                bodyText = it
                                hasDirtyText = true
                            }
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = palette.ink,
                            lineHeight = 28.sp,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (bodyText.isEmpty()) {
                                    Text(
                                        text = "Запишите свои новогодние мысли, желания, благодарности или любимые рецепты…",
                                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                                        color = palette.secondaryInk.copy(alpha = 0.55f),
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .testTag("editor_body_input"),
                    )
                }

                // Manual Save button when user edited text
                if (hasDirtyText) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = {
                                onSavePage(
                                    page.copy(
                                        title = titleText.ifBlank { "Без названия" },
                                        subtitle = subtitleText,
                                        body = bodyText,
                                        dateLabel = dateText,
                                    ),
                                    false,
                                )
                                hasDirtyText = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("save_page_button"),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Сохранить текст")
                        }
                    }
                }

                // Interactive Checklist Section
                val entries = page.decodedItems()
                val doneCount = entries.count { it.checked }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.chipBg.copy(alpha = 0.55f),
                    border = BorderStroke(0.8.dp, palette.border.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Праздничный список",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = LoraFont,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = palette.ink,
                            )
                            if (entries.isNotEmpty()) {
                                Text(
                                    text = "$doneCount из ${entries.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                )
                            }
                        }

                        if (entries.isNotEmpty()) {
                            LinearProgressIndicator(
                                progress = { doneCount.toFloat() / entries.size.toFloat() },
                                color = palette.accent,
                                trackColor = palette.lineColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        }

                        entries.forEachIndexed { idx, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleChecklist(idx) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = entry.checked,
                                    onCheckedChange = { onToggleChecklist(idx) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.accent,
                                        uncheckedColor = palette.secondaryInk,
                                    ),
                                )
                                Text(
                                    text = entry.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (entry.checked) TextDecoration.LineThrough else TextDecoration.None,
                                    ),
                                    color = if (entry.checked) palette.secondaryInk else palette.ink,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onRemoveChecklist(idx) },
                                    modifier = Modifier.testTag("delete_checklist_item_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Удалить пункт",
                                        tint = palette.secondaryInk.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        // Add new checklist item row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = newItemText,
                                onValueChange = { if (it.length <= 280) newItemText = it },
                                placeholder = { Text("Добавить пункт…") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("checklist_add_input"),
                            )
                            IconButton(
                                onClick = {
                                    if (newItemText.isNotBlank()) {
                                        onAddChecklist(newItemText)
                                        newItemText = ""
                                    }
                                },
                                modifier = Modifier
                                    .background(palette.accent, CircleShape)
                                    .testTag("checklist_add_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Добавить пункт",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }

                // Photos Polaroid Section
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Фотографии на листке",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = LoraFont,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = palette.ink,
                            )
                            Text(
                                text = "${page.photoFiles.size} из 8 • попадут в PDF-книгу",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryInk,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = page.photoFiles.size < 8,
                            border = BorderStroke(1.dp, palette.accent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("add_photo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Фото", color = palette.accent)
                        }
                    }

                    if (page.photoFiles.isNotEmpty()) {
                        val chunks = page.photoFiles.withIndex().chunked(2)
                        chunks.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                pair.forEach { (idx, fileName) ->
                                    val file = photoStorage.getPhotoFile(fileName)
                                    val caption = page.photoCaptions.getOrNull(idx).orEmpty()
                                    val tilt = if (idx % 2 == 0) -1.8f else 1.8f
                                    PolaroidPhotoCard(
                                        photoFile = file,
                                        caption = caption,
                                        tiltDegrees = tilt,
                                        accentColor = palette.accent,
                                        onTap = { fullScreenPhoto = file to caption },
                                        onEditCaption = { captionEditIndex = idx },
                                        onDelete = { onRemovePhoto(idx) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = palette.chipBg.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Прикрепить праздничный снимок",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ink,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить этот листок?") },
            text = { Text("Листок «${page.title}» и прикреплённые к нему фотографии будут удалены.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePage()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CranberryVelvet),
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Отмена")
                }
            },
        )
    }

    val editIdx = captionEditIndex
    if (editIdx != null) {
        var captionDraft by remember(editIdx) {
            mutableStateOf(page.photoCaptions.getOrNull(editIdx).orEmpty())
        }
        AlertDialog(
            onDismissRequest = { captionEditIndex = null },
            title = { Text("Подпись к фото") },
            text = {
                OutlinedTextField(
                    value = captionDraft,
                    onValueChange = { if (it.length <= 200) captionDraft = it },
                    label = { Text("Подпись") },
                    placeholder = { Text("Например: Наш тёплый вечер у ёлки") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateCaption(editIdx, captionDraft)
                    captionEditIndex = null
                }) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { captionEditIndex = null }) {
                    Text("Отмена")
                }
            },
        )
    }

    val zoomPhoto = fullScreenPhoto
    if (zoomPhoto != null) {
        Dialog(onDismissRequest = { fullScreenPhoto = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFFFFEFA),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = zoomPhoto.first,
                            contentDescription = zoomPhoto.second,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 5f)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        IconButton(
                            onClick = { fullScreenPhoto = null },
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
                            }
                        }
                    }
                    if (zoomPhoto.second.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = zoomPhoto.second,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = LoraFont),
                            color = Color(0xFF2B2720),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
