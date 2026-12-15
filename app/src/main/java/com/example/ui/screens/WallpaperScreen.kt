package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BuiltInWallpapers
import com.example.data.WallpaperPreset
import com.example.data.WallpaperTone
import com.example.ui.components.GlassSurface
import com.example.ui.theme.IosBlueDark
import com.example.ui.theme.LocalGlassTokens

private enum class WallpaperFilter {
    ALL,
    DARK,
    LIGHT
}

@Composable
fun WallpaperScreen(
    selectedWallpaperId: String,
    onApplyBuiltIn: (WallpaperPreset, Boolean) -> Unit,
    onApplyCustomUri: (Uri, Float, Float, Float, Boolean) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val tokens = LocalGlassTokens.current
    var filter by remember { mutableStateOf(WallpaperFilter.ALL) }
    var previewPreset by remember { mutableStateOf<WallpaperPreset?>(null) }
    var pickedGalleryUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedGalleryUri = uri
        }
    }

    val wallpapers = remember(filter) {
        when (filter) {
            WallpaperFilter.ALL -> BuiltInWallpapers.all
            WallpaperFilter.DARK -> BuiltInWallpapers.all.filter { it.tone == WallpaperTone.DARK }
            WallpaperFilter.LIGHT -> BuiltInWallpapers.all.filter { it.tone == WallpaperTone.LIGHT }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.scrimColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("wallpaper_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = tokens.textOnWallpaper
                        )
                    }
                    Text(
                        text = "Wallpapers",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textOnWallpaper
                    )
                }

                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("wallpaper_gallery_btn")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gallery")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter == WallpaperFilter.ALL,
                    onClick = { filter = WallpaperFilter.ALL },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = filter == WallpaperFilter.DARK,
                    onClick = { filter = WallpaperFilter.DARK },
                    label = { Text("Dark") }
                )
                FilterChip(
                    selected = filter == WallpaperFilter.LIGHT,
                    onClick = { filter = WallpaperFilter.LIGHT },
                    label = { Text("Light") }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(wallpapers, key = { it.id }) { preset ->
                    val isSelected = preset.id == selectedWallpaperId
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.58f)
                            .clip(RoundedCornerShape(24.dp))
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.5.dp, IosBlueDark, RoundedCornerShape(24.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { previewPreset = preset },
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (preset) {
                                is WallpaperPreset.DrawableWallpaper -> {
                                    Image(
                                        painter = painterResource(id = preset.drawableRes),
                                        contentDescription = preset.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                is WallpaperPreset.GradientWallpaper -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(preset.colors))
                                    )
                                }
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected wallpaper",
                                    tint = IosBlueDark,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(26.dp)
                                )
                            }

                            Surface(
                                color = Color.Black.copy(alpha = 0.52f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (preset.tone == WallpaperTone.DARK) "Dark Theme" else "Light Theme",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Built-in Wallpaper Preview Modal
        previewPreset?.let { preset ->
            BuiltInWallpaperPreviewDialog(
                preset = preset,
                onDismiss = { previewPreset = null },
                onApply = { alsoSystem ->
                    onApplyBuiltIn(preset, alsoSystem)
                    previewPreset = null
                }
            )
        }

        // Gallery Wallpaper Crop & Preview Modal
        pickedGalleryUri?.let { uri ->
            GalleryWallpaperCropDialog(
                imageUri = uri,
                onDismiss = { pickedGalleryUri = null },
                onApply = { zoom, panX, panY, alsoSystem ->
                    onApplyCustomUri(uri, zoom, panX, panY, alsoSystem)
                    pickedGalleryUri = null
                }
            )
        }
    }
}

@Composable
private fun BuiltInWallpaperPreviewDialog(
    preset: WallpaperPreset,
    onDismiss: () -> Unit,
    onApply: (Boolean) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var alsoSetSystem by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(30.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textOnWallpaper
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .aspectRatio(0.56f)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    when (preset) {
                        is WallpaperPreset.DrawableWallpaper -> Image(
                            painter = painterResource(id = preset.drawableRes),
                            contentDescription = preset.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        is WallpaperPreset.GradientWallpaper -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(preset.colors))
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { alsoSetSystem = !alsoSetSystem }
                ) {
                    Checkbox(checked = alsoSetSystem, onCheckedChange = { alsoSetSystem = it })
                    Text(
                        text = "Also set Android system wallpaper",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textOnWallpaper
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = { onApply(alsoSetSystem) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("apply_builtin_wallpaper_btn")
                    ) {
                        Text("Set Wallpaper")
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryWallpaperCropDialog(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onApply: (Float, Float, Float, Boolean) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var alsoSetSystem by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp),
            shape = RoundedCornerShape(30.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Crop & Preview Wallpaper",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textOnWallpaper
                )
                Text(
                    text = "Drag image to reposition and adjust zoom",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.subTextOnWallpaper
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .aspectRatio(0.54f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                panX = (panX + dragAmount.x / 200f).coerceIn(-1f, 1f)
                                panY = (panY + dragAmount.y / 250f).coerceIn(-1f, 1f)
                            }
                        }
                ) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Wallpaper crop preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = panX * 140f
                                translationY = panY * 220f
                            }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Zoom", style = MaterialTheme.typography.labelMedium, color = tokens.textOnWallpaper)
                    Spacer(modifier = Modifier.width(12.dp))
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..2.5f,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { alsoSetSystem = !alsoSetSystem }
                ) {
                    Checkbox(checked = alsoSetSystem, onCheckedChange = { alsoSetSystem = it })
                    Text(
                        text = "Also set Android system wallpaper",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textOnWallpaper
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = { onApply(zoom, panX, panY, alsoSetSystem) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("apply_custom_wallpaper_btn")
                    ) {
                        Text("Save & Apply")
                    }
                }
            }
        }
    }
}
