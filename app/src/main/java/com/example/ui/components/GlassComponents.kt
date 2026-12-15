package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppComponentKey
import com.example.data.BuiltInWallpapers
import com.example.data.LauncherSettings
import com.example.data.WallpaperPreset
import com.example.ui.theme.IosRed
import com.example.ui.theme.LocalGlassTokens
import java.io.File

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    backgroundColor: Color = LocalGlassTokens.current.panelSurface,
    borderColor: Color = LocalGlassTokens.current.panelBorder,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .clip(shape)
            .border(width = 0.8.dp, color = borderColor, shape = shape),
        shape = shape,
        color = backgroundColor,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (LocalGlassTokens.current.isDark) 0.10f else 0.35f),
                            Color.Transparent
                        )
                    )
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun WallpaperBackground(
    settings: LauncherSettings,
    modifier: Modifier = Modifier
) {
    val customFile = settings.customWallpaperPath?.let { File(it) }?.takeIf { it.exists() }
    if (settings.selectedWallpaperId == "custom" && customFile != null) {
        AsyncImage(
            model = customFile,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else {
        when (val preset = BuiltInWallpapers.findById(settings.selectedWallpaperId)) {
            is WallpaperPreset.DrawableWallpaper -> {
                Image(
                    painter = painterResource(id = preset.drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = modifier.fillMaxSize()
                )
            }
            is WallpaperPreset.GradientWallpaper -> {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(preset.colors))
                )
            }
        }
    }
}

@Composable
fun rememberAppIcon(
    key: AppComponentKey,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?
): ImageBitmap? {
    val state by produceState<ImageBitmap?>(initialValue = null, key1 = key.serialize()) {
        value = iconLoader(key)
    }
    return state
}

@Composable
fun AppIconImage(
    key: AppComponentKey,
    contentDescription: String?,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    size: Dp,
    cornerRadius: Dp = (size * 0.24f),
    modifier: Modifier = Modifier
) {
    val bitmap = rememberAppIcon(key, iconLoader)
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = shape, clip = false)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(0.6.dp, Color.White.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
fun NotificationBadgePill(
    count: Int,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val text = if (count > 99) "99+" else count.toString()
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = IosRed,
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.9f)),
        shadowElevation = 4.dp
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
fun RemoveBadgeButton(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(22.dp),
        shape = CircleShape,
        color = Color(0xD9E5E7EB),
        shadowElevation = 3.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove item",
                tint = Color(0xFF111827),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun FolderTilePreview(
    apps: List<AppComponentKey>,
    iconLoader: suspend (AppComponentKey) -> ImageBitmap?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(size * 0.26f)
    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = shape, clip = false)
            .clip(shape)
            .background(tokens.dockSurface)
            .border(0.9.dp, tokens.dockBorder, shape)
            .padding(size * 0.12f),
        contentAlignment = Alignment.Center
    ) {
        val preview = apps.take(4)
        val miniSize = size * 0.34f
        Column(
            verticalArrangement = Arrangement.spacedBy(size * 0.06f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(size * 0.06f)) {
                preview.getOrNull(0)?.let {
                    AppIconImage(key = it, contentDescription = null, iconLoader = iconLoader, size = miniSize)
                } ?: Spacer(modifier = Modifier.size(miniSize))
                preview.getOrNull(1)?.let {
                    AppIconImage(key = it, contentDescription = null, iconLoader = iconLoader, size = miniSize)
                } ?: Spacer(modifier = Modifier.size(miniSize))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(size * 0.06f)) {
                preview.getOrNull(2)?.let {
                    AppIconImage(key = it, contentDescription = null, iconLoader = iconLoader, size = miniSize)
                } ?: Spacer(modifier = Modifier.size(miniSize))
                preview.getOrNull(3)?.let {
                    AppIconImage(key = it, contentDescription = null, iconLoader = iconLoader, size = miniSize)
                } ?: Spacer(modifier = Modifier.size(miniSize))
            }
        }
    }
}

@Composable
fun AppGridLabel(
    text: String,
    textColor: Color = LocalGlassTokens.current.textOnWallpaper
) {
    Text(
        text = text,
        color = textColor,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Medium,
            shadow = androidx.compose.ui.graphics.Shadow(
                color = Color.Black.copy(alpha = 0.45f),
                blurRadius = 6f
            )
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
    )
}

@Composable
fun Modifier.jiggleAnimation(enabled: Boolean, seed: Int = 0): Modifier {
    if (!enabled) return this
    val transition = rememberInfiniteTransition(label = "jiggle")
    val angle by transition.animateFloat(
        initialValue = if (seed % 2 == 0) -1.8f else 1.8f,
        targetValue = if (seed % 2 == 0) 1.8f else -1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 150 + (seed % 5) * 15),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggleAngle"
    )
    return this.graphicsLayer {
        rotationZ = angle
    }
}

@Composable
fun IconWithOptionalBadge(
    badgeCount: Int,
    showRemove: Boolean,
    iconContent: @Composable () -> Unit
) {
    Box(contentAlignment = Alignment.Center) {
        iconContent()
        if (showRemove) {
            RemoveBadgeButton(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-5).dp, y = (-5).dp)
            )
        } else if (badgeCount > 0) {
            NotificationBadgePill(
                count = badgeCount,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-5).dp)
            )
        }
    }
}
