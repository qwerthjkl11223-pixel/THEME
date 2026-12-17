@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.theme.app

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDateTime
import kotlin.math.roundToInt

sealed interface Dlg {
    data class Menu(val id: String) : Dlg
    data class Content(val id: String) : Dlg
    data class ChangeType(val id: String) : Dlg
    data class SongEdit(val id: String) : Dlg
    data class Add(val page: Int, val col: Int, val row: Int) : Dlg
    data class PickDock(val index: Int) : Dlg
    data object Settings : Dlg
    data object Drawer : Dlg
}

@Composable
fun HomeScreen(vm: HomeViewModel) {
    val context = LocalContext.current
    val layout by vm.items.collectAsState()
    val pages by vm.pages.collectAsState()
    val dockSaved by vm.dock.collectAsState()
    val now by vm.now.collectAsState()
    val music by MusicState.info.collectAsState()
    val apps = remember { loadApps(context) }
    val dockPkgs: List<String> = if (dockSaved.isEmpty()) apps.take(4).map { it.pkg } else dockSaved

    val pagerState = rememberPagerState(pageCount = { pages })
    var selected by remember { mutableStateOf<String?>(null) }
    var dlg by remember { mutableStateOf<Dlg?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var pickFor by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pickFor
        if (uri != null && target != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            vm.setItems(layout.map { if (it.id == target) it.copy(art = uri.toString()) else it })
        }
        pickFor = null
    }

    LaunchedEffect(message) {
        if (message != null) {
            kotlinx.coroutines.delay(2200)
            message = null
        }
    }

    fun moveWidget(id: String, col: Int, row: Int) {
        val item = layout.firstOrNull { it.id == id } ?: return
        if (fits(layout, id, item.page, col, row, item.w, item.h)) {
            vm.setItems(layout.map { if (it.id == id) it.copy(col = col, row = row) else it })
        } else {
            message = "That space is taken"
        }
    }

    fun resizeWidget(id: String, c: Int, r: Int, w: Int, h: Int) {
        val item = layout.firstOrNull { it.id == id } ?: return
        if (fits(layout, id, item.page, c, r, w, h)) {
            vm.setItems(layout.map { if (it.id == id) it.copy(col = c, row = r, w = w, h = h) else it })
        } else {
            message = "That space is taken"
        }
    }

    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.wallpaper),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { page ->
                PageGrid(
                    page = page,
                    pageItems = layout.filter { it.page == page },
                    selected = selected,
                    now = now,
                    music = music,
                    onSelect = { id -> selected = if (selected == id) null else id },
                    onLong = { id -> dlg = Dlg.Menu(id) },
                    onEmptyLong = { c, r -> dlg = Dlg.Add(page, c, r) },
                    onMove = { id, c, r -> moveWidget(id, c, r) },
                    onResize = { id, c, r, w, h -> resizeWidget(id, c, r, w, h) }
                )
            }
            PageDots(current = pagerState.currentPage, count = pages)
            DockBar(
                pkgs = dockPkgs,
                apps = apps,
                onTap = { pkg -> launchApp(context, pkg) },
                onLong = { index -> dlg = Dlg.PickDock(index) }
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { dlg = Dlg.Drawer }) { Text("All apps", color = Ivory) }
                TextButton(onClick = { dlg = Dlg.Settings }) { Text("Settings", color = Ivory) }
            }
        }
        message?.let { m ->
            Box(Modifier.fillMaxWidth().padding(top = 70.dp), contentAlignment = Alignment.TopCenter) {
                Text(
                    m,
                    color = Ivory,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Surf)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }

    when (val d = dlg) {
        null -> Unit
        is Dlg.Menu -> {
            val item = layout.firstOrNull { it.id == d.id }
            if (item != null) {
                val options = buildList<Pair<String, () -> Unit>> {
                    if (item.kind.isEditableText || item.kind.isMusic) {
                        add("Change content" to { dlg = Dlg.Content(item.id) })
                    }
                    add("Change widget" to { dlg = Dlg.ChangeType(item.id) })
                    add("Delete widget" to {
                        vm.setItems(layout.filter { it.id != item.id })
                        selected = null
                        dlg = null
                    })
                }
                ListDialog(item.kind.label, options) { dlg = null }
            } else {
                dlg = null
            }
        }
        is Dlg.Content -> {
            val item = layout.firstOrNull { it.id == d.id }
            if (item != null && item.kind.isEditableText) {
                TextEditDialog(
                    title = item.kind.label,
                    initial = item.text,
                    onSave = { t ->
                        vm.setItems(layout.map { if (it.id == item.id) it.copy(text = t) else it })
                        dlg = null
                    },
                    onDismiss = { dlg = null }
                )
            } else if (item != null) {
                val designOptions = if (item.kind == Kind.MUSIC_DESIGN) listOf(
                    "Type song" to { dlg = Dlg.SongEdit(item.id) },
                    "Use live song" to {
                        vm.setItems(layout.map { if (it.id == item.id) it.copy(text = "") else it })
                        dlg = null
                    }
                ) else emptyList()
                ListDialog(
                    if (item.kind == Kind.MUSIC_DESIGN) "Photo and song" else "Album art",
                    designOptions + listOf(
                        "Choose photo" to {
                            pickFor = item.id
                            dlg = null
                            picker.launch(arrayOf("image/*"))
                        },
                        "Use live photo" to {
                            vm.setItems(layout.map { if (it.id == item.id) it.copy(art = "") else it })
                            dlg = null
                        }
                    )
                ) { dlg = null }
            } else {
                dlg = null
            }
        }
        is Dlg.SongEdit -> {
            val item = layout.firstOrNull { it.id == d.id }
            if (item != null) {
                TextEditDialog(
                    title = "Song",
                    initial = item.text,
                    onSave = { t ->
                        vm.setItems(layout.map { if (it.id == item.id) it.copy(text = t) else it })
                        dlg = null
                    },
                    onDismiss = { dlg = null }
                )
            } else {
                dlg = null
            }
        }
        is Dlg.ChangeType -> {
            val item = layout.firstOrNull { it.id == d.id }
            if (item != null) {
                val options = Kind.values().map { k ->
                    k.label to {
                        val others = layout.filter { it.id != item.id }
                        val spot = if (fits(layout, item.id, item.page, item.col, item.row, k.defW, k.defH)) {
                            item.col to item.row
                        } else {
                            findSpot(others, item.page, k.defW, k.defH)
                        }
                        if (spot == null) {
                            message = "No room for that widget here"
                        } else {
                            vm.setItems(layout.map {
                                if (it.id == item.id) {
                                    it.copy(
                                        kind = k,
                                        col = spot.first,
                                        row = spot.second,
                                        w = k.defW,
                                        h = k.defH
                                    )
                                } else it
                            })
                        }
                        dlg = null
                    }
                }
                ListDialog("Change widget", options) { dlg = null }
            } else {
                dlg = null
            }
        }
        is Dlg.Add -> {
            val options = Kind.values().map { k ->
                k.label to {
                    val spot = if (fits(layout, null, d.page, d.col, d.row, k.defW, k.defH)) {
                        d.col to d.row
                    } else {
                        findSpot(layout, d.page, k.defW, k.defH)
                    }
                    if (spot == null) {
                        message = "No room on this page"
                    } else {
                        val text = when (k) {
                            Kind.TASKS -> "Add your tasks"
                            Kind.QUOTE_CUSTOM -> "Your quote here"
                            else -> ""
                        }
                        vm.setItems(
                            layout + Item(
                                id = newId(),
                                kind = k,
                                page = d.page,
                                col = spot.first,
                                row = spot.second,
                                w = k.defW,
                                h = k.defH,
                                text = text
                            )
                        )
                    }
                    dlg = null
                }
            }
            ListDialog("Add widget", options) { dlg = null }
        }
        is Dlg.PickDock -> {
            val options = apps.map { a ->
                a.label to {
                    val list = dockPkgs.toMutableList()
                    if (d.index < list.size) list[d.index] = a.pkg else list.add(a.pkg)
                    vm.setDock(list.take(4))
                    dlg = null
                }
            }
            ListDialog("Choose app for dock", options) { dlg = null }
        }
        is Dlg.Settings -> {
            ListDialog(
                "THEME settings",
                listOf(
                    "Allow music access" to {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        dlg = null
                    },
                    "Set THEME as home app" to {
                        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                        dlg = null
                    },
                    "Add page" to {
                        vm.addPage()
                        dlg = null
                    },
                    "Restore default layout" to {
                        vm.resetLayout()
                        dlg = null
                    }
                )
            ) { dlg = null }
        }
        is Dlg.Drawer -> {
            Dialog(
                onDismissRequest = { dlg = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Bg)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(12.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(apps, key = { it.pkg }) { app ->
                            AppTile(
                                app = app,
                                size = 56.dp,
                                showLabel = true,
                                modifier = Modifier.clickable {
                                    launchApp(context, app.pkg)
                                    dlg = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageGrid(
    page: Int,
    pageItems: List<Item>,
    selected: String?,
    now: LocalDateTime,
    music: MusicInfo?,
    onSelect: (String) -> Unit,
    onLong: (String) -> Unit,
    onEmptyLong: (Int, Int) -> Unit,
    onMove: (String, Int, Int) -> Unit,
    onResize: (String, Int, Int, Int, Int) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        val cellW = maxWidth / COLS
        val cellH = cellW * 1.05f
        Box(Modifier.fillMaxSize()) {
            for (r in 0 until ROWS) {
                for (c in 0 until COLS) {
                    Box(
                        Modifier
                            .offset(x = cellW * c, y = cellH * r)
                            .size(cellW, cellH)
                            .combinedClickable(onClick = {}, onLongClick = { onEmptyLong(c, r) })
                    )
                }
            }
            pageItems.forEach { item ->
                key(item.id) {
                    WidgetBox(
                        item = item,
                        cellW = cellW,
                        cellH = cellH,
                        selected = selected == item.id,
                        now = now,
                        music = music,
                        onSelect = { onSelect(item.id) },
                        onLong = { onLong(item.id) },
                        onMove = { c, r -> onMove(item.id, c, r) },
                        onResize = { c, r, w, h -> onResize(item.id, c, r, w, h) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetBox(
    item: Item,
    cellW: Dp,
    cellH: Dp,
    selected: Boolean,
    now: LocalDateTime,
    music: MusicInfo?,
    onSelect: () -> Unit,
    onLong: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onResize: (Int, Int, Int, Int) -> Unit
) {
    val density = LocalDensity.current
    val cwPx = with(density) { cellW.toPx() }
    val chPx = with(density) { cellH.toPx() }
    val currentItem by rememberUpdatedState(item)
    val moveNow by rememberUpdatedState(onMove)
    val resizeNow by rememberUpdatedState(onResize)
    // Drag offsets in pixels: whole-widget move, and each edge's drag distance.
    var dx by remember { mutableFloatStateOf(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    var eL by remember { mutableFloatStateOf(0f) }
    var eR by remember { mutableFloatStateOf(0f) }
    var eT by remember { mutableFloatStateOf(0f) }
    var eB by remember { mutableFloatStateOf(0f) }
    val shape = RoundedCornerShape(18.dp)

    Box(
        Modifier
            .offset {
                IntOffset(
                    (item.col * cwPx + dx + eL).roundToInt(),
                    (item.row * chPx + dy + eT).roundToInt()
                )
            }
            .size(
                width = with(density) { (cwPx * item.w + eR - eL).toDp() },
                height = with(density) { (chPx * item.h + eB - eT).toDp() }
            )
            .clip(shape)
            .border(if (selected) 1.dp else 0.5.dp, if (selected) Ivory else Edge, shape)
            .combinedClickable(onClick = onSelect, onLongClick = onLong)
            .pointerInput(item.id) {
                detectDragGestures(
                    onDragEnd = {
                        val it0 = currentItem
                        val nc = (it0.col + (dx / cwPx).roundToInt()).coerceIn(0, COLS - it0.w)
                        val nr = (it0.row + (dy / chPx).roundToInt()).coerceIn(0, ROWS - it0.h)
                        dx = 0f
                        dy = 0f
                        moveNow(nc, nr)
                    },
                    onDragCancel = {
                        dx = 0f
                        dy = 0f
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        dx += drag.x
                        dy += drag.y
                    }
                )
            }
    ) {
        WidgetContent(item = item, now = now, music = music)
        if (selected) {
            val handleColor = Modifier.clip(RoundedCornerShape(3.dp)).background(Ivory)

            // Left edge: moves the left side, so column and width change together.
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 2.dp)
                    .size(5.dp, 28.dp)
                    .then(handleColor)
                    .pointerInput(item.id) {
                        detectDragGestures(
                            onDragEnd = {
                                val it0 = currentItem
                                val delta = (eL / cwPx).roundToInt()
                                val newCol = (it0.col + delta)
                                    .coerceIn(0, it0.col + it0.w - it0.kind.minW)
                                val newW = it0.col + it0.w - newCol
                                eL = 0f
                                resizeNow(newCol, it0.row, newW, it0.h)
                            },
                            onDragCancel = { eL = 0f },
                            onDrag = { change, drag ->
                                change.consume()
                                eL += drag.x
                            }
                        )
                    }
            )

            // Right edge: changes width only.
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp)
                    .size(5.dp, 28.dp)
                    .then(handleColor)
                    .pointerInput(item.id) {
                        detectDragGestures(
                            onDragEnd = {
                                val it0 = currentItem
                                val delta = (eR / cwPx).roundToInt()
                                val newW = (it0.w + delta).coerceIn(it0.kind.minW, COLS - it0.col)
                                eR = 0f
                                resizeNow(it0.col, it0.row, newW, it0.h)
                            },
                            onDragCancel = { eR = 0f },
                            onDrag = { change, drag ->
                                change.consume()
                                eR += drag.x
                            }
                        )
                    }
            )

            // Top edge: moves the top side, so row and height change together.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp)
                    .size(28.dp, 5.dp)
                    .then(handleColor)
                    .pointerInput(item.id) {
                        detectDragGestures(
                            onDragEnd = {
                                val it0 = currentItem
                                val delta = (eT / chPx).roundToInt()
                                val newRow = (it0.row + delta)
                                    .coerceIn(0, it0.row + it0.h - it0.kind.minH)
                                val newH = it0.row + it0.h - newRow
                                eT = 0f
                                resizeNow(it0.col, newRow, it0.w, newH)
                            },
                            onDragCancel = { eT = 0f },
                            onDrag = { change, drag ->
                                change.consume()
                                eT += drag.y
                            }
                        )
                    }
            )

            // Bottom edge: changes height only.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .size(28.dp, 5.dp)
                    .then(handleColor)
                    .pointerInput(item.id) {
                        detectDragGestures(
                            onDragEnd = {
                                val it0 = currentItem
                                val delta = (eB / chPx).roundToInt()
                                val newH = (it0.h + delta).coerceIn(it0.kind.minH, ROWS - it0.row)
                                eB = 0f
                                resizeNow(it0.col, it0.row, it0.w, newH)
                            },
                            onDragCancel = { eB = 0f },
                            onDrag = { change, drag ->
                                change.consume()
                                eB += drag.y
                            }
                        )
                    }
            )
        }
    }
}

@Composable
private fun PageDots(current: Int, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(count) { i ->
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (i == current) Ivory else Ash)
            )
        }
    }
}

@Composable
private fun DockBar(
    pkgs: List<String>,
    apps: List<AppEntry>,
    onTap: (String) -> Unit,
    onLong: (Int) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Surf)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        for (index in 0 until 4) {
            val app = apps.firstOrNull { it.pkg == pkgs.getOrNull(index) }
            Box(
                Modifier
                    .weight(1f)
                    .combinedClickable(
                        onClick = { if (app != null) onTap(app.pkg) },
                        onLongClick = { onLong(index) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (app != null) {
                    AppTile(app = app, size = 52.dp, showLabel = false)
                }
            }
        }
    }
}

@Composable
private fun AppTile(app: AppEntry, size: Dp, showLabel: Boolean, modifier: Modifier = Modifier) {
    val tileShape = RoundedCornerShape(size * 0.3f)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(size)
                .clip(tileShape)
                .background(Surf)
                .border(0.5.dp, Edge, tileShape),
            contentAlignment = Alignment.Center
        ) {
            if (app.iconRes != 0) {
                Image(
                    painter = painterResource(app.iconRes),
                    contentDescription = app.label,
                    modifier = Modifier.size(size * 0.6f)
                )
            } else {
                Text(
                    app.label.take(1).uppercase(),
                    color = Ivory,
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                app.label,
                color = Ivory,
                fontSize = 10.sp,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ListDialog(
    title: String,
    options: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surf,
        title = { Text(title, color = Ivory) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                options.forEach { (label, action) ->
                    TextButton(onClick = action, modifier = Modifier.fillMaxWidth()) {
                        Text(label, color = Ivory)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Stone) }
        }
    )
}

@Composable
private fun TextEditDialog(
    title: String,
    initial: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surf,
        title = { Text(title, color = Ivory) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text("One item per line") },
                minLines = 2,
                maxLines = 8
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }) { Text("Save", color = Ivory) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Stone) }
        }
    )
}
