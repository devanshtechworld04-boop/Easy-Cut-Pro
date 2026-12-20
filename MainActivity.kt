package com.easycutpro.editor

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.easycutpro.editor.catalog.*
import com.easycutpro.editor.engine.*
import com.easycutpro.editor.theme.EasyCutColors
import com.google.android.gms.ads.MobileAds

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this)
        val allAssets = CatalogRepository(this).loadAll()
        setContent {
            EasyCutProApp(assets = allAssets)
        }
    }
}

@Composable
fun EasyCutProApp(assets: List<CatalogAsset>) {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var activeTab by remember { mutableStateOf(AssetKind.EFFECT) }
    var showExports by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var appliedAsset by remember { mutableStateOf<CatalogAsset?>(null) }
    var intensity by remember { mutableFloatStateOf(0.75f) }
    var isPro by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    val gate = remember(isPro) { AccessGate(isProSubscribed = { isPro }) }
    val unlockedTick = remember { mutableIntStateOf(0) }
    val undoStack = remember { mutableStateListOf<CatalogAsset?>() }
    val redoStack = remember { mutableStateListOf<CatalogAsset?>() }
    var exportedVideos by remember { mutableStateOf(GalleryManager.listEasyCutVideos(context)) }
    var status by remember { mutableStateOf("Ready • ${assets.size} Offline Assets") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedUri = uri
            showExports = false
            status = "Clip loaded"
        }
    }

    val player = remember(selectedUri) {
        ExoPlayer.Builder(context).build().apply {
            selectedUri?.let {
                setMediaItem(MediaItem.fromUri(it))
                prepare()
                playWhenReady = true
            }
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }

    val filtered = remember(activeTab, search, assets) {
        assets.filter {
            it.kind == activeTab &&
            (search.isBlank() || it.name.contains(search, true) || it.category.contains(search, true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EasyCutColors.Black)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("EASY CUT PRO", color = EasyCutColors.Yellow, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (showExports) "EDITOR" else "EXPORTS (${exportedVideos.size})",
                    color = EasyCutColors.Yellow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        showExports = !showExports
                        exportedVideos = GalleryManager.listEasyCutVideos(context)
                    }
                )
                Text(
                    if (isPro) "PRO" else "₹149/₹999",
                    color = if (isPro) EasyCutColors.Yellow else EasyCutColors.Red,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { isPro = !isPro }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (showExports) {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(exportedVideos, key = { it.id }) { vid ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EasyCutColors.CardBlack, RoundedCornerShape(10.dp))
                            .border(1.dp, EasyCutColors.Red.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(vid.name, color = EasyCutColors.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            if (GalleryManager.deleteVideo(context, vid)) {
                                exportedVideos = GalleryManager.listEasyCutVideos(context)
                                status = "Deleted ${vid.name}"
                            } else {
                                status = "Unable to delete (check system permission)"
                            }
                        }) {
                            Text("Delete", color = EasyCutColors.Red, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(EasyCutColors.CardBlack, RoundedCornerShape(12.dp))
                    .border(1.dp, EasyCutColors.Red.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                if (selectedUri != null) {
                    AndroidView(
                        factory = { ctx -> PlayerView(ctx).apply { this.player = player } },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Button(
                        onClick = { picker.launch("video/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = EasyCutColors.Yellow, contentColor = EasyCutColors.Black),
                        modifier = Modifier.align(Alignment.Center)
                    ) { Text("CREATE • Pick Video", fontWeight = FontWeight.Bold) }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(status, color = EasyCutColors.Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Row {
                    Text("Undo", color = EasyCutColors.Yellow, fontSize = 11.sp, modifier = Modifier.clickable {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(appliedAsset)
                            appliedAsset = undoStack.removeAt(undoStack.lastIndex)
                        }
                    }.padding(horizontal = 6.dp))
                    Text("Redo", color = EasyCutColors.Yellow, fontSize = 11.sp, modifier = Modifier.clickable {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(appliedAsset)
                            appliedAsset = redoStack.removeAt(redoStack.lastIndex)
                        }
                    }.padding(horizontal = 6.dp))
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search ${activeTab.name.lowercase()}s...", color = Color.Gray, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EasyCutColors.Yellow,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedTextColor = EasyCutColors.White,
                    unfocusedTextColor = EasyCutColors.White
                )
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AssetKind.entries) { kind ->
                    FilterChip(
                        selected = activeTab == kind,
                        onClick = { activeTab = kind },
                        label = { Text("${kind.name} (${assets.count { it.kind == kind }})", fontSize = 11.sp) }
                    )
                }
            }

            if (appliedAsset != null) {
                Slider(
                    value = intensity,
                    onValueChange = { intensity = it },
                    colors = SliderDefaults.colors(thumbColor = EasyCutColors.Yellow, activeTrackColor = EasyCutColors.Red)
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                items(filtered.take(120), key = { it.id }) { item ->
                    val tick = unlockedTick.intValue
                    val allowed = tick >= 0 && gate.canUse(item.id, item.access)
                    Box(
                        modifier = Modifier
                            .width(128.dp)
                            .height(74.dp)
                            .background(EasyCutColors.CardBlack, RoundedCornerShape(10.dp))
                            .border(
                                if (appliedAsset?.id == item.id) 2.dp else 1.dp,
                                if (appliedAsset?.id == item.id) EasyCutColors.Yellow else EasyCutColors.Red.copy(alpha = 0.45f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                if (allowed) {
                                    undoStack.add(appliedAsset)
                                    redoStack.clear()
                                    appliedAsset = item
                                    intensity = item.defaultIntensity
                                    status = "Applied ${item.name}"
                                } else {
                                    gate.unlockByRewardedAd(item.id)
                                    unlockedTick.intValue++
                                    undoStack.add(appliedAsset)
                                    appliedAsset = item
                                    status = "Unlocked: ${item.name}"
                                }
                            }
                            .padding(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                            Text(
                                if (item.access == AccessTier.FREE) "FREE" else if (allowed) "UNLOCKED" else "AD / PRO",
                                color = if (allowed) EasyCutColors.FreeGreen else EasyCutColors.Red,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(item.name, color = EasyCutColors.White, fontSize = 11.sp, maxLines = 2)
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { picker.launch("video/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = EasyCutColors.CardBlack, contentColor = EasyCutColors.Yellow),
                    modifier = Modifier.weight(1f)
                ) { Text("Replace") }

                Button(
                    enabled = !isExporting,
                    onClick = {
                        val uri = selectedUri
                        if (uri == null) {
                            status = "Pick a video first"
                            return@Button
                        }
                        isExporting = true
                        status = "Exporting..."
                        ExportBridge.exportToGallery(context, uri, appliedAsset, intensity) { ok, msg ->
                            isExporting = false
                            status = msg
                            if (ok) {
                                gate.resetAfterExport()
                                unlockedTick.intValue++
                                exportedVideos = GalleryManager.listEasyCutVideos(context)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EasyCutColors.Red, contentColor = EasyCutColors.White),
                    modifier = Modifier.weight(1f)
                ) { Text(if (isExporting) "Exporting..." else "Export", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
