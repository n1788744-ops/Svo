package com.example.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.NotebookCover
import com.example.model.NotebookPage
import com.example.model.PageFilter
import com.example.ui.components.OrnamentalGoldDivider
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.CranberryVelvet
import com.example.ui.theme.LoraFont
import com.example.ui.theme.PineEmerald
import com.example.ui.theme.PineEmeraldDark

@Composable
fun NotebookOverviewTab(
    cover: NotebookCover,
    allPages: List<NotebookPage>,
    filteredPages: List<NotebookPage>,
    activeFilter: PageFilter,
    onSelectFilter: (PageFilter) -> Unit,
    onOpenPage: (String) -> Unit,
    onToggleFavorite: (NotebookPage) -> Unit,
    onEditCover: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalPhotos = allPages.sumOf { it.photoFiles.size }
    val totalChecklist = allPages.sumOf { it.items.size }
    val doneChecklist = allPages.sumOf { it.completedCount() }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Personalized Velvet Cover Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            CoverHeroCard(
                cover = cover,
                pageCount = allPages.size,
                photoCount = totalPhotos,
                doneCount = doneChecklist,
                totalTasks = totalChecklist,
                onEditCover = onEditCover,
            )
        }

        // Filter chips strip
        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(PageFilter.entries) { filter ->
                    val selected = activeFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = {
                            Text(
                                text = filter.labelRu,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        if (filteredPages.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyFilterState(activeFilter = activeFilter)
            }
        } else {
            items(filteredPages, key = { it.id }) { page ->
                MiniatureSheetCard(
                    page = page,
                    onClick = { onOpenPage(page.id) },
                    onToggleFavorite = { onToggleFavorite(page) },
                )
            }
        }
    }
}

@Composable
private fun CoverHeroCard(
    cover: NotebookCover,
    pageCount: Int,
    photoCount: Int,
    doneCount: Int,
    totalTasks: Int,
    onEditCover: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_cover_hero)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = PineEmerald,
        border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.65f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditCover)
            .testTag("cover_hero_card"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_cover_hero,
                contentDescription = "Обложка блокнота",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                PineEmeraldDark.copy(alpha = 0.72f),
                                PineEmerald.copy(alpha = 0.86f),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = CranberryVelvet,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, ChampagneGoldLight.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = ChampagneGoldLight,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = cover.yearLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = LoraFont,
                                    letterSpacing = 1.sp,
                                ),
                                color = Color.White,
                            )
                        }
                    }

                    IconButton(
                        onClick = onEditCover,
                        modifier = Modifier.testTag("edit_cover_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color.White.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Редактировать обложку",
                                tint = ChampagneGoldLight,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = cover.notebookTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = Color(0xFFFDF8F0),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = cover.notebookSubtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = LoraFont),
                    color = Color(0xFFE5EAE7),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(14.dp))
                OrnamentalGoldDivider(color = ChampagneGoldLight.copy(alpha = 0.65f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CoverStatPill(value = "$pageCount", label = "листков", modifier = Modifier.weight(1f))
                    CoverStatPill(value = "$photoCount", label = "фото", modifier = Modifier.weight(1f))
                    CoverStatPill(
                        value = "$doneCount/$totalTasks",
                        label = "сделано",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverStatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.11f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, ChampagneGoldLight.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = ChampagneGoldLight,
                ),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE5EFEA),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MiniatureSheetCard(
    page: NotebookPage,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val theme = page.resolvedTheme()
    val palette = theme.palette()
    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(theme.bannerRes)
    } else {
        null
    }
    val totalItems = page.items.size
    val doneItems = page.completedCount()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = palette.paperBg,
        border = BorderStroke(1.1.dp, palette.border),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sheet_card_${page.id}"),
    ) {
        Column {
            // Miniature festive banner header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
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
                                    palette.headerBg.copy(alpha = 0.25f),
                                    palette.headerBg.copy(alpha = 0.80f),
                                ),
                            ),
                        ),
                )
                // Bookmark button with 48.dp hit target
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("favorite_toggle_${page.id}"),
                ) {
                    Icon(
                        imageVector = if (page.favorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (page.favorite) "Убрать из избранного" else "В избранное",
                        tint = if (page.favorite) ChampagneGoldLight else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Kind pill bottom left
                Surface(
                    color = Color.Black.copy(alpha = 0.32f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 8.dp),
                ) {
                    Text(
                        text = page.resolvedKind().labelRu,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Gold accent stripe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(palette.gold.copy(alpha = 0.7f)),
            )

            // Sheet text content preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = page.title.ifBlank { "Без названия" },
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = page.subtitle.ifBlank { page.body.ifBlank { "Коснитесь, чтобы заполнить…" } },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2,
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (totalItems > 0) {
                    LinearProgressIndicator(
                        progress = { doneItems.toFloat() / totalItems.toFloat() },
                        color = palette.accent,
                        trackColor = palette.lineColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = page.dateLabel.ifBlank { theme.labelRu },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (totalItems > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckBox,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "$doneItems/$totalItems",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                )
                            }
                        }
                        if (page.photoFiles.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = CranberryVelvet,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "${page.photoFiles.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CranberryVelvet,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFilterState(activeFilter: PageFilter) {
    val previewWreath = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_festive_wreath)
    } else {
        null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = R.drawable.img_festive_wreath,
            contentDescription = "Новогодний венок",
            placeholder = previewWreath,
            error = previewWreath,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(136.dp)
                .clip(CircleShape)
                .border(1.dp, ChampagneGold.copy(alpha = 0.5f), CircleShape),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = when (activeFilter) {
                PageFilter.FAVORITES -> "Пока нет избранных листков"
                PageFilter.PHOTOS -> "Пока нет листков с фотографиями"
                else -> "В этом разделе пока пусто"
            },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Откройте любой листок или нажмите «+», чтобы создать новый праздничный разворот.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
