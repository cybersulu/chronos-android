package com.example.ui.screens

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.CategoryEntity
import com.example.data.CountdownEntity
import com.example.model.CountdownBreakdown
import com.example.model.CountdownCategories
import com.example.model.CountdownSortOption
import com.example.ui.components.CategoryEditDialog
import com.example.ui.components.CategoryFilterBar
import com.example.ui.components.ManageCategoriesSheet
import com.example.ui.components.SingleLineCountdownRow
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.layout.AdaptiveLayoutInfo
import com.example.ui.layout.safeAreaWindowInsets
import com.example.ui.theme.isChronosLightTheme
import com.example.ui.theme.readableOnSurface
import com.example.ui.viewmodel.CountdownViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountdownListScreen(
    viewModel: CountdownViewModel,
    onNavigateToDetail: (Long) -> Unit,
    onNavigateToAdd: () -> Unit,
    onNavigateToEdit: (Long) -> Unit,
    onNavigateToSettings: () -> Unit = {}
) {
    val filteredTimers by viewModel.filteredTimers.collectAsState()
    val allTimers by viewModel.allTimers.collectAsState()
    val categoryCounts by viewModel.categoryCounts.collectAsState()
    val customCategories by viewModel.customCategories.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    val context = LocalContext.current
    val density = LocalDensity.current
    val gridState = rememberLazyGridState()
    val safeInsets = safeAreaWindowInsets()

    // Drag-and-drop state (optimistic local list during drag to avoid Room Flow races)
    var localTimers by remember { mutableStateOf(filteredTimers) }
    var pendingPersistedIds by remember { mutableStateOf<List<Long>?>(null) }
    var draggedItemId by remember { mutableStateOf<Long?>(null) }
    var draggedOffsetX by remember { mutableFloatStateOf(0f) }
    var draggedOffsetY by remember { mutableFloatStateOf(0f) }
    var pointerYInViewport by remember { mutableFloatStateOf(0f) }
    var minPointerY by remember { mutableFloatStateOf(0f) }
    var maxPointerY by remember { mutableFloatStateOf(0f) }
    var gridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    var showAddCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var showManageCategoriesSheet by rememberSaveable { mutableStateOf(false) }
    var categoryToEdit by remember { mutableStateOf<CategoryEntity?>(null) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    var cardOptionsTarget by remember { mutableStateOf<CountdownEntity?>(null) }
    var lastAppliedSort by remember { mutableStateOf(sortOption) }

    val isDragging = draggedItemId != null

    LaunchedEffect(sortOption) {
        if (lastAppliedSort != sortOption) {
            lastAppliedSort = sortOption
            if (localTimers.isNotEmpty() && !isDragging) {
                gridState.animateScrollToItem(0)
            }
        }
    }

    LaunchedEffect(filteredTimers, isDragging) {
        if (!isDragging) {
            val pending = pendingPersistedIds
            if (pending == null) {
                localTimers = filteredTimers
            } else if (filteredTimers.map { it.id } == pending || filteredTimers.size != localTimers.size) {
                pendingPersistedIds = null
                localTimers = filteredTimers
            } else {
                // Wait briefly for Room emission to match persisted order, then sync regardless
                delay(400L)
                pendingPersistedIds = null
                localTimers = filteredTimers
            }
        }
    }

    fun triggerDragHaptic() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(30)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val layout = AdaptiveLayoutInfo(maxWidth, maxHeight)
        val columnCount = layout.gridColumnCount
        val verticalSpacingDp = layout.gridVerticalSpacing
        val horizontalSpacingDp = layout.gridHorizontalSpacing
        val verticalSpacingPx = with(density) { verticalSpacingDp.toPx() }
        val autoScrollZonePx = with(density) { (if (layout.isCompactHeight) 64.dp else 88.dp).toPx() }
        val maxAutoScrollSpeedPxPerSec = with(density) { 780.dp.toPx() }
        val minAutoScrollSpeedPxPerSec = with(density) { 140.dp.toPx() }
        val edgeDragTriggerPx = with(density) { 8.dp.toPx() }

        LaunchedEffect(columnCount) {
            if (draggedItemId != null) {
                draggedItemId = null
                draggedOffsetX = 0f
                draggedOffsetY = 0f
                localTimers = filteredTimers
            }
        }

        fun checkAndSwap() {
            val activeId = draggedItemId ?: return
            val currentIndex = localTimers.indexOfFirst { it.id == activeId }
            if (currentIndex == -1) return

            val visibleItems = gridState.layoutInfo.visibleItemsInfo
            val draggedInfo = visibleItems.find { it.key == activeId } ?: return
            // Wait until LazyVerticalGrid layout reflects the latest swap before checking again
            if (draggedInfo.index != currentIndex) return

            if (columnCount == 1) {
                val visualTop = draggedInfo.offset.y + draggedOffsetY
                val visualBottom = visualTop + draggedInfo.size.height

                if (currentIndex < localTimers.lastIndex) {
                    val nextId = localTimers[currentIndex + 1].id
                    val nextInfo = visibleItems.find { it.key == nextId }
                    if (nextInfo != null) {
                        val nextMidpoint = nextInfo.offset.y + nextInfo.size.height / 2f
                        if (visualBottom > nextMidpoint) {
                            val firstIdx = gridState.firstVisibleItemIndex
                            val firstOffset = gridState.firstVisibleItemScrollOffset

                            val mutable = localTimers.toMutableList()
                            val moved = mutable.removeAt(currentIndex)
                            mutable.add(currentIndex + 1, moved)
                            localTimers = mutable
                            draggedOffsetY -= (nextInfo.size.height + verticalSpacingPx)

                            if (currentIndex <= firstIdx || (currentIndex + 1) <= firstIdx) {
                                gridState.requestScrollToItem(firstIdx, firstOffset)
                            }
                            triggerDragHaptic()
                            return
                        }
                    }
                }

                if (currentIndex > 0) {
                    val prevId = localTimers[currentIndex - 1].id
                    val prevInfo = visibleItems.find { it.key == prevId }
                    if (prevInfo != null) {
                        val prevMidpoint = prevInfo.offset.y + prevInfo.size.height / 2f
                        if (visualTop < prevMidpoint) {
                            val firstIdx = gridState.firstVisibleItemIndex
                            val firstOffset = gridState.firstVisibleItemScrollOffset

                            val mutable = localTimers.toMutableList()
                            val moved = mutable.removeAt(currentIndex)
                            mutable.add(currentIndex - 1, moved)
                            localTimers = mutable
                            draggedOffsetY += (prevInfo.size.height + verticalSpacingPx)

                            if (currentIndex <= firstIdx || (currentIndex - 1) <= firstIdx) {
                                gridState.requestScrollToItem(firstIdx, firstOffset)
                            }
                            triggerDragHaptic()
                        }
                    }
                }
            } else {
                // 2D hit-test for multi-column grid (landscape phones, unfolded foldables, tablets)
                val visualCenterX = draggedInfo.offset.x + draggedOffsetX + draggedInfo.size.width / 2f
                val visualCenterY = draggedInfo.offset.y + draggedOffsetY + draggedInfo.size.height / 2f

                val targetInfo = visibleItems.find { info ->
                    info.key != activeId &&
                        info.index in localTimers.indices &&
                        visualCenterX >= info.offset.x.toFloat() &&
                        visualCenterX <= (info.offset.x + info.size.width).toFloat() &&
                        visualCenterY >= info.offset.y.toFloat() &&
                        visualCenterY <= (info.offset.y + info.size.height).toFloat()
                }

                if (targetInfo != null) {
                    val targetIndex = targetInfo.index
                    val firstIdx = gridState.firstVisibleItemIndex
                    val firstOffset = gridState.firstVisibleItemScrollOffset

                    val mutable = localTimers.toMutableList()
                    val moved = mutable.removeAt(currentIndex)
                    mutable.add(targetIndex, moved)
                    localTimers = mutable

                    draggedOffsetX -= (targetInfo.offset.x - draggedInfo.offset.x).toFloat()
                    draggedOffsetY -= (targetInfo.offset.y - draggedInfo.offset.y).toFloat()

                    if (currentIndex <= firstIdx || targetIndex <= firstIdx) {
                        gridState.requestScrollToItem(firstIdx, firstOffset)
                    }
                    triggerDragHaptic()
                }
            }
        }

        // Continuous smooth edge auto-scroll loop while dragging near top or bottom of LazyVerticalGrid
        LaunchedEffect(draggedItemId, columnCount) {
            val activeId = draggedItemId ?: return@LaunchedEffect
            var lastFrameNanos = 0L

            while (isActive && draggedItemId == activeId) {
                val scrollDelta = withFrameNanos { frameNanos ->
                    if (lastFrameNanos == 0L) {
                        lastFrameNanos = frameNanos
                        return@withFrameNanos 0f
                    }
                    val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastFrameNanos = frameNanos

                    val layoutInfo = gridState.layoutInfo
                    val viewportStart = layoutInfo.viewportStartOffset.toFloat()
                    val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
                    val viewportHeight = viewportEnd - viewportStart
                    if (viewportHeight <= 0f) return@withFrameNanos 0f

                    val effectiveZone = min(autoScrollZonePx, viewportHeight * 0.22f)
                    val pointerY = pointerYInViewport

                    when {
                        gridState.canScrollBackward &&
                            pointerY < viewportStart + effectiveZone &&
                            pointerY < maxPointerY - edgeDragTriggerPx -> {
                            val depth = ((viewportStart + effectiveZone - pointerY) / effectiveZone).coerceIn(0f, 1.3f)
                            val speed = minAutoScrollSpeedPxPerSec +
                                (maxAutoScrollSpeedPxPerSec - minAutoScrollSpeedPxPerSec) * min(depth, 1f) *
                                max(1f, depth)
                            -speed * dt
                        }
                        gridState.canScrollForward &&
                            pointerY > viewportEnd - effectiveZone &&
                            pointerY > minPointerY + edgeDragTriggerPx -> {
                            val depth = ((pointerY - (viewportEnd - effectiveZone)) / effectiveZone).coerceIn(0f, 1.3f)
                            val speed = minAutoScrollSpeedPxPerSec +
                                (maxAutoScrollSpeedPxPerSec - minAutoScrollSpeedPxPerSec) * min(depth, 1f) *
                                max(1f, depth)
                            speed * dt
                        }
                        else -> 0f
                    }
                }

                if (scrollDelta != 0f) {
                    val consumed = gridState.scrollBy(scrollDelta)
                    if (consumed != 0f) {
                        draggedOffsetY += consumed
                        checkAndSwap()
                    }
                } else {
                    checkAndSwap()
                }
            }
        }

        Scaffold(
            contentWindowInsets = safeInsets,
            topBar = {
                TopAppBar(
                    windowInsets = safeInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (layout.isLandscapeShort) 34.dp else 38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.secondary
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HourglassBottom,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(if (layout.isLandscapeShort) 20.dp else 22.dp)
                                )
                            }
                            if (layout.isLandscapeShort) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Chronos",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.4.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "• ${allTimers.size} active",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Column {
                                    Text(
                                        text = "Chronos",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.5.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${allTimers.size} active countdowns",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        val isLight = isChronosLightTheme
                        val actionNeutralBg = if (isLight) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        }
                        val actionNeutralBorder = MaterialTheme.colorScheme.outline.copy(
                            alpha = if (isLight) 0.55f else 0.3f
                        )

                        Row(
                            modifier = Modifier.padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isCustom = sortOption == CountdownSortOption.CUSTOM
                            Surface(
                                onClick = { showSortSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCustom) {
                                    actionNeutralBg
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isCustom) {
                                        actionNeutralBorder
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (isLight) 0.6f else 0.4f)
                                    }
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sort_menu_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = "Sort countdowns",
                                        tint = if (isCustom) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = sortOption.shortLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isCustom) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        }
                                    )
                                }
                            }

                            Surface(
                                onClick = onNavigateToSettings,
                                shape = RoundedCornerShape(14.dp),
                                color = actionNeutralBg,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = actionNeutralBorder
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("settings_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = stringResource(R.string.settings_open_content_desc),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onNavigateToAdd,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("fab_add_countdown")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Timer"
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            val layoutDirection = LocalLayoutDirection.current
            val bottomInset = paddingValues.calculateBottomPadding()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = paddingValues.calculateTopPadding(),
                        start = paddingValues.calculateStartPadding(layoutDirection),
                        end = paddingValues.calculateEndPadding(layoutDirection)
                    )
                    .consumeWindowInsets(paddingValues)
            ) {
                // Category Filter Pills with distinct counters and edit/manage triggers
                CategoryFilterBar(
                    categoryCounts = categoryCounts,
                    selectedCategory = selectedCategory,
                    onCategorySelected = { viewModel.selectCategory(it) },
                    onAddCategoryClick = {
                        categoryToEdit = null
                        showAddCategoryDialog = true
                    },
                    onManageCategoriesClick = {
                        showManageCategoriesSheet = true
                    },
                    onEditSelectedCategory = { catName ->
                        val found = customCategories.find { it.name.equals(catName, ignoreCase = true) }
                        categoryToEdit = found ?: CategoryEntity(
                            name = catName,
                            iconName = catName,
                            colorHex = CountdownCategories.getColorHexForCategory(catName)
                        )
                        showAddCategoryDialog = true
                    },
                    compact = layout.isLandscapeShort,
                    horizontalPadding = layout.contentHorizontalPadding
                )

                if (showManageCategoriesSheet) {
                    ManageCategoriesSheet(
                        categories = customCategories,
                        categoryCounts = categoryCounts,
                        onDismiss = { showManageCategoriesSheet = false },
                        onEditCategory = { cat ->
                            showManageCategoriesSheet = false
                            categoryToEdit = cat
                            showAddCategoryDialog = true
                        },
                        onAddNewCategory = {
                            showManageCategoriesSheet = false
                            categoryToEdit = null
                            showAddCategoryDialog = true
                        }
                    )
                }

                if (showAddCategoryDialog) {
                    CategoryEditDialog(
                        categoryToEdit = categoryToEdit,
                        onDismissRequest = {
                            showAddCategoryDialog = false
                            categoryToEdit = null
                        },
                        onSaveCategory = { name, iconName, colorHex ->
                            val targetCat = categoryToEdit
                            if (targetCat != null) {
                                viewModel.updateCategory(
                                    oldName = targetCat.name,
                                    category = targetCat.copy(
                                        name = name,
                                        iconName = iconName,
                                        colorHex = colorHex
                                    )
                                )
                            } else {
                                viewModel.addCategory(name, iconName, colorHex)
                                viewModel.selectCategory(name)
                            }
                        },
                        onDeleteCategory = if (categoryToEdit != null) {
                            {
                                viewModel.deleteCategory(categoryToEdit!!)
                            }
                        } else null,
                        existingCategoryNames = categoryCounts.map { it.name }
                    )
                }

                if (showSortSheet) {
                    SortOptionsSheet(
                        currentSort = sortOption,
                        onSelectSort = { option ->
                            showSortSheet = false
                            viewModel.selectSortOption(option)
                        },
                        onDismiss = { showSortSheet = false }
                    )
                }

                cardOptionsTarget?.let { targetTimer ->
                    val targetIndex = localTimers.indexOfFirst { it.id == targetTimer.id }
                    if (targetIndex >= 0) {
                        CardOptionsSheet(
                            timer = targetTimer,
                            canMoveUp = targetIndex > 0,
                            canMoveDown = targetIndex < localTimers.size - 1,
                            onDismiss = { cardOptionsTarget = null },
                            onMoveUp = {
                                cardOptionsTarget = null
                                viewModel.moveTimerUp(targetTimer)
                            },
                            onMoveDown = {
                                cardOptionsTarget = null
                                viewModel.moveTimerDown(targetTimer)
                            },
                            onEdit = {
                                cardOptionsTarget = null
                                onNavigateToEdit(targetTimer.id)
                            },
                            onDelete = {
                                cardOptionsTarget = null
                                viewModel.deleteTimer(targetTimer)
                            }
                        )
                    }
                }

                if (localTimers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomInset)
                    ) {
                        EmptyStateView(
                            category = selectedCategory,
                            isLandscapeShort = layout.isLandscapeShort,
                            onAddNew = onNavigateToAdd
                        )
                    }
                } else {
                    val isCompactCard = columnCount > 1 && layout.maxWidth < 760.dp

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columnCount),
                        state = gridState,
                        userScrollEnabled = !isDragging,
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { gridCoords = it },
                        contentPadding = PaddingValues(
                            start = layout.contentHorizontalPadding,
                            end = layout.contentHorizontalPadding,
                            top = if (layout.isLandscapeShort) 4.dp else 6.dp,
                            bottom = 88.dp + bottomInset
                        ),
                        horizontalArrangement = Arrangement.spacedBy(horizontalSpacingDp),
                        verticalArrangement = Arrangement.spacedBy(verticalSpacingDp)
                    ) {
                        itemsIndexed(
                            items = localTimers,
                            key = { _, item -> item.id }
                        ) { _, timer ->
                            val isBeingDragged = draggedItemId == timer.id
                            var handleCoords by remember(timer.id) { mutableStateOf<LayoutCoordinates?>(null) }

                            // Use the default Accent Color set for the timer's category
                            val itemColor = Color(CountdownCategories.getColorHexForCategory(timer.category))

                            CountdownCard(
                                timer = timer,
                                tickerFlow = viewModel.currentTickerTime,
                                accentColor = itemColor,
                                isBeingDragged = isBeingDragged,
                                dragOffsetX = if (isBeingDragged) draggedOffsetX else 0f,
                                dragOffsetY = if (isBeingDragged) draggedOffsetY else 0f,
                                isCompactCard = isCompactCard,
                                itemModifier = if (isBeingDragged) {
                                    Modifier
                                } else {
                                    Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                                },
                                onCardClick = { onNavigateToDetail(timer.id) },
                                onOpenOptions = { cardOptionsTarget = timer },
                                dragModifier = Modifier
                                    .onGloballyPositioned { handleCoords = it }
                                    .pointerInput(timer.id, columnCount) {
                                        fun startDragAt(localStartPos: Offset) {
                                            val gCoords = gridCoords
                                            val hCoords = handleCoords
                                            val startY = if (gCoords != null && hCoords != null && gCoords.isAttached && hCoords.isAttached) {
                                                gCoords.localPositionOf(hCoords, localStartPos).y
                                            } else {
                                                val info = gridState.layoutInfo.visibleItemsInfo.find { it.key == timer.id }
                                                (info?.offset?.y ?: 0).toFloat() + localStartPos.y
                                            }
                                            draggedItemId = timer.id
                                            draggedOffsetX = 0f
                                            draggedOffsetY = 0f
                                            pointerYInViewport = startY
                                            minPointerY = startY
                                            maxPointerY = startY
                                            triggerDragHaptic()
                                        }

                                        fun handleDragStep(localPos: Offset, delta: Offset) {
                                            if (columnCount > 1) {
                                                draggedOffsetX += delta.x
                                            }
                                            draggedOffsetY += delta.y
                                            val gCoords = gridCoords
                                            val hCoords = handleCoords
                                            val currentY = if (gCoords != null && hCoords != null && gCoords.isAttached && hCoords.isAttached) {
                                                gCoords.localPositionOf(hCoords, localPos).y
                                            } else {
                                                pointerYInViewport + delta.y
                                            }
                                            pointerYInViewport = currentY
                                            if (currentY < minPointerY) minPointerY = currentY
                                            if (currentY > maxPointerY) maxPointerY = currentY
                                            checkAndSwap()
                                        }

                                        fun finishDrag(commit: Boolean) {
                                            if (commit && localTimers.map { it.id } != filteredTimers.map { it.id }) {
                                                pendingPersistedIds = localTimers.map { it.id }
                                                viewModel.persistTimerOrder(localTimers)
                                            } else if (!commit) {
                                                localTimers = filteredTimers
                                            }
                                            draggedItemId = null
                                            draggedOffsetX = 0f
                                            draggedOffsetY = 0f
                                        }

                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis

                                            val immediateDrag = withTimeoutOrNull(longPressTimeout) {
                                                var overSlop = Offset.Zero
                                                val dragChange = awaitTouchSlopOrCancellation(down.id) { change, over ->
                                                    change.consume()
                                                    overSlop = over
                                                }
                                                if (dragChange != null) Pair(dragChange, overSlop) else null
                                            }

                                            if (immediateDrag != null) {
                                                val (dragChange, overSlop) = immediateDrag
                                                startDragAt(dragChange.position)
                                                if (overSlop != Offset.Zero) {
                                                    handleDragStep(dragChange.position, overSlop)
                                                }
                                                val finished = drag(dragChange.id) { change ->
                                                    val delta = change.positionChange()
                                                    change.consume()
                                                    if (delta != Offset.Zero) {
                                                        handleDragStep(change.position, delta)
                                                    }
                                                }
                                                finishDrag(commit = finished)
                                            } else if (currentEvent.changes.any { it.id == down.id && it.pressed }) {
                                                startDragAt(down.position)
                                                val finished = drag(down.id) { change ->
                                                    val delta = change.positionChange()
                                                    change.consume()
                                                    if (delta != Offset.Zero) {
                                                        handleDragStep(change.position, delta)
                                                    }
                                                }
                                                finishDrag(commit = finished)
                                            }
                                        }
                                    }
                            )
                        }

                        item(
                            key = "bottom_spacer",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Spacer(modifier = Modifier.height(72.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CountdownCard(
    timer: CountdownEntity,
    tickerFlow: StateFlow<Long>,
    accentColor: Color,
    isBeingDragged: Boolean,
    dragOffsetY: Float,
    dragOffsetX: Float = 0f,
    isCompactCard: Boolean = false,
    itemModifier: Modifier = Modifier,
    onCardClick: () -> Unit,
    onOpenOptions: () -> Unit,
    dragModifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tickerTime by tickerFlow.collectAsState()
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val breakdown = remember(timer.targetEpochMillis, timer.timeZoneId, tickerTime, is24Hour) {
        CountdownBreakdown.compute(timer.targetEpochMillis, timer.timeZoneId, is24Hour)
    }
    val isLight = isChronosLightTheme
    val displayAccent = accentColor.readableOnSurface()
    val cardShape = RoundedCornerShape(if (isCompactCard) 20.dp else 24.dp)

    Box(
        modifier = itemModifier
            .fillMaxWidth()
            .zIndex(if (isBeingDragged) 10f else 1f)
            .graphicsLayer {
                translationX = dragOffsetX
                translationY = dragOffsetY
                if (isBeingDragged) {
                    scaleX = 1.02f
                    scaleY = 1.02f
                }
            }
            .shadow(
                elevation = if (isBeingDragged) 16.dp else if (isLight) 3.dp else 4.dp,
                shape = cardShape,
                ambientColor = if (isLight) Color.Black.copy(alpha = 0.16f) else accentColor.copy(alpha = 0.4f),
                spotColor = if (isLight) Color.Black.copy(alpha = 0.22f) else accentColor
            )
            .clip(cardShape)
            .background(
                if (isLight) {
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        )
                    )
                }
            )
            .border(
                width = if (isLight) 1.25.dp else 1.dp,
                brush = Brush.linearGradient(
                    if (isLight) {
                        listOf(
                            displayAccent.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                        )
                    } else {
                        listOf(
                            accentColor.copy(alpha = 0.4f),
                            accentColor.copy(alpha = 0.1f)
                        )
                    }
                ),
                shape = cardShape
            )
            .clickable(onClick = onCardClick)
            .padding(if (isCompactCard) 14.dp else 18.dp)
            .testTag("countdown_card_${timer.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Row: Category tag, Drag handle & Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Category Tag
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(displayAccent.copy(alpha = if (isLight) 0.14f else 0.16f))
                            .border(
                                width = 1.dp,
                                color = displayAccent.copy(alpha = if (isLight) 0.35f else 0.0f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = CountdownCategories.getIconForCategory(timer.category),
                                contentDescription = null,
                                tint = displayAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = timer.category,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = displayAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Drag handle and overflow menu
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Drag handle (supports both immediate drag and long-press drag)
                    Box(
                        modifier = dragModifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isBeingDragged) displayAccent.copy(alpha = 0.16f) else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = "Drag to reorder",
                            tint = if (isBeingDragged) {
                                displayAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isLight) 0.85f else 0.6f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Overflow Menu trigger (opens ModalBottomSheet)
                    IconButton(
                        onClick = onOpenOptions,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("card_options_button_${timer.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactCard) 6.dp else 10.dp))

            // Title
            Text(
                text = timer.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isCompactCard) 18.sp else 20.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Date & Timezone string
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${breakdown.formattedTargetDate} at ${breakdown.formattedTargetTime} • ${breakdown.timeZoneDisplayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(if (isCompactCard) 10.dp else 14.dp))

            // 6-Unit Countdown all on the same line: Years, Months, Days, Hours, Mins, and Secs
            SingleLineCountdownRow(
                breakdown = breakdown,
                accentColor = accentColor
            )

            if (breakdown.isPast) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                        .padding(vertical = 4.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Event has arrived! (Counting elapsed time)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortOptionsSheet(
    currentSort: CountdownSortOption,
    onSelectSort: (CountdownSortOption) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    fun closeThen(action: () -> Unit) {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = {
            safeAreaWindowInsets().only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        },
        modifier = Modifier.testTag("sheet_sort_options")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sort Countdowns",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                IconButton(onClick = { closeThen(onDismiss) }) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            CountdownSortOption.entries.forEach { option ->
                val isSelected = option == currentSort
                val optionIcon = when (option) {
                    CountdownSortOption.CUSTOM -> Icons.Default.DragHandle
                    CountdownSortOption.CHRONOLOGICAL_ASC -> Icons.Default.ArrowUpward
                    CountdownSortOption.CHRONOLOGICAL_DESC -> Icons.Default.ArrowDownward
                    CountdownSortOption.ALPHABETICAL_ASC,
                    CountdownSortOption.ALPHABETICAL_DESC -> Icons.Default.SortByAlpha
                }

                Surface(
                    onClick = { closeThen { onSelectSort(option) } },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("sort_option_${option.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = optionIcon,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Column {
                                Text(
                                    text = option.menuLabel,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardOptionsSheet(
    timer: CountdownEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onDismiss: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    fun closeThen(action: () -> Unit) {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = {
            safeAreaWindowInsets().only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = timer.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { closeThen(onDismiss) }) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            if (canMoveUp) {
                CardOptionRow(
                    icon = Icons.Default.ArrowUpward,
                    label = "Move Up",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = { closeThen(onMoveUp) }
                )
            }
            if (canMoveDown) {
                CardOptionRow(
                    icon = Icons.Default.ArrowDownward,
                    label = "Move Down",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = { closeThen(onMoveDown) }
                )
            }
            CardOptionRow(
                icon = Icons.Default.Edit,
                label = "Edit",
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = { closeThen(onEdit) }
            )
            CardOptionRow(
                icon = Icons.Default.Delete,
                label = "Delete",
                tint = MaterialTheme.colorScheme.error,
                onClick = { closeThen(onDelete) }
            )
        }
    }
}

@Composable
private fun CardOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = tint
            )
        }
    }
}

@Composable
fun EmptyStateView(
    category: String,
    isLandscapeShort: Boolean = false,
    onAddNew: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLandscapeShort) {
            Row(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassBottom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (category == CountdownCategories.ALL) "No Countdowns Yet" else "No $category Countdowns",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Create an event to start tracking years, months, days, hours, and seconds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onAddNew,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Countdown")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassBottom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = if (category == CountdownCategories.ALL) "No Countdowns Yet" else "No $category Countdowns",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Create an event to start tracking years, months, days, hours, and seconds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onAddNew,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create Countdown")
                }
            }
        }
    }
}
