package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.NotebookCover
import com.example.model.PageKind
import com.example.model.PageTheme
import com.example.ui.screens.PdfExportState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CranberryVelvet
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewSheetBottomSheet(
    onDismiss: () -> Unit,
    onCreate: (title: String, subtitle: String, theme: PageTheme, kind: PageKind, dateLabel: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf("Декабрь 2026") }
    var selectedTheme by remember { mutableStateOf(PageTheme.EMERALD_GOLD) }
    var selectedKind by remember { mutableStateOf(PageKind.NOTES) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Новый праздничный листок",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                label = { Text("Название листка") },
                placeholder = { Text("Например: Мои рецепты глинтвейна") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_sheet_title_input"),
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = { if (it.length <= 160) subtitle = it },
                label = { Text("Подпись или девиз") },
                placeholder = { Text("Необязательная тёплая строчка…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = dateLabel,
                onValueChange = { if (it.length <= 40) dateLabel = it },
                label = { Text("Дата на листке") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "Тип листка",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp),
            ) {
                items(PageKind.entries) { kind ->
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text(kind.labelRu) },
                        modifier = Modifier.testTag("kind_chip_${kind.id}"),
                    )
                }
            }

            Text(
                text = "Праздничное оформление бумаги",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp),
            ) {
                items(PageTheme.entries) { theme ->
                    val palette = theme.palette()
                    val isSelected = selectedTheme == theme
                    Surface(
                        onClick = { selectedTheme = theme },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.paperBg,
                        border = BorderStroke(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else palette.border,
                        ),
                        modifier = Modifier
                            .width(126.dp)
                            .testTag("theme_swatch_${theme.id}"),
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .background(palette.headerBg),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 8.dp)
                                            .size(20.dp)
                                            .background(Color.White, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = palette.headerBg,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AcUnit,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .padding(end = 8.dp)
                                            .size(14.dp),
                                    )
                                }
                            }
                            Text(
                                text = theme.labelRu,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.ink,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    val finalTitle = title.trim().ifBlank { "Новый листок" }
                    onCreate(finalTitle, subtitle.trim(), selectedTheme, selectedKind, dateLabel.trim())
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_sheet_confirm_button"),
            ) {
                Text(
                    text = "Добавить в блокнот",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
fun CoverEditDialog(
    cover: NotebookCover,
    onDismiss: () -> Unit,
    onSave: (title: String, subtitle: String, yearLabel: String) -> Unit,
) {
    var title by remember(cover) { mutableStateOf(cover.notebookTitle) }
    var subtitle by remember(cover) { mutableStateOf(cover.notebookSubtitle) }
    var yearLabel by remember(cover) { mutableStateOf(cover.yearLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Обложка блокнота",
                style = MaterialTheme.typography.headlineMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { if (it.length <= 140) subtitle = it },
                    label = { Text("Посвящение или подзаголовок") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = yearLabel,
                    onValueChange = { if (it.length <= 20) yearLabel = it },
                    label = { Text("Год на обложке") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, subtitle, yearLabel) },
                modifier = Modifier.testTag("save_cover_button"),
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportPdfBottomSheet(
    exportState: PdfExportState,
    totalSheets: Int,
    hasCurrentSheet: Boolean,
    onExportAll: () -> Unit,
    onExportCurrent: () -> Unit,
    onShare: (File) -> Unit,
    onOpen: (File) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = {
            onReset()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(CranberryVelvet.copy(alpha = 0.12f), CircleShape)
                    .border(1.dp, ChampagneGold.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = null,
                    tint = CranberryVelvet,
                    modifier = Modifier.size(30.dp),
                )
            }

            Text(
                text = "Экспорт в PDF-книгу",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )

            when (exportState) {
                is PdfExportState.Idle -> {
                    Text(
                        text = "Все тексты, списки, праздничные рамки, снежинки и добавленные фото аккуратно сверстаются на листах A4.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onExportAll,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("export_all_pdf_button"),
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Весь блокнот ($totalSheets листков + обложка)")
                    }
                    if (hasCurrentSheet) {
                        OutlinedButton(
                            onClick = onExportCurrent,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("export_current_pdf_button"),
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Только текущий листок")
                        }
                    }
                }

                is PdfExportState.Generating -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "Собираем праздничные страницы и фото…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                is PdfExportState.Ready -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                    Text(
                        text = "PDF готов! Страниц: ${exportState.pageCount}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = exportState.file.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onShare(exportState.file) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("share_pdf_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Поделиться")
                        }
                        OutlinedButton(
                            onClick = { onOpen(exportState.file) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("open_pdf_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Открыть")
                        }
                    }
                    TextButton(onClick = onReset) {
                        Text("Сделать ещё экспорт")
                    }
                }

                is PdfExportState.Error -> {
                    Text(
                        text = exportState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CranberryVelvet,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onReset,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Попробовать снова")
                    }
                }
            }
        }
    }
}
