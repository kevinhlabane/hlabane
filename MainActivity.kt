package com.hlabane.tvhome

import android.Manifest
import android.app.SearchManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---- Ice-glass palette -------------------------------------------------------------------
private val White = Color(0xFFF2FBFF)      // cool white
private val Muted = Color(0xFFA9C6D6)      // frosted blue-grey
private val Ice = Color(0xFF9FE6FF)        // ice blue
private val Cyan = Color(0xFF4FD8F5)       // cyan highlight

// ---- Glass surface -----------------------------------------------------------------------
// Translucent frosted body, a water-like reflection band, soft refraction glow, and a delicate
// icy edge. `quiet` surfaces (e.g. unselected nav items) only appear when focused.
private fun Modifier.glass(
    radius: Dp,
    onClick: (() -> Unit)? = null,
    strength: Float = 1f,
    quiet: Boolean = false
): Modifier = composed {
    val shape = RoundedCornerShape(radius)
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.045f else 1f, tween(160), label = "focusScale")
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .onFocusChanged { focused = it.isFocused }
        .clip(shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .drawWithContent {
            val show = !quiet || focused
            if (show) drawGlassBody(radius.toPx(), strength, focused)
            drawContent()
            if (show) drawGlassEdges(radius.toPx(), focused)
        }
}

private fun DrawScope.drawGlassBody(r: Float, strength: Float, focused: Boolean) {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(r, r)
    val a = strength.coerceIn(0f, 1f)

    // frosted body
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0x38DDF5FF), Color(0x1AA6DCF2), Color(0x26102F44))),
        cornerRadius = corner, alpha = a
    )
    if (focused) drawRoundRect(Color(0x26FFFFFF), cornerRadius = corner)

    // soft internal refraction: cool glow top-left, deeper ice glow bottom-right
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0x4DA8F0FF), Color.Transparent),
            center = Offset(w * 0.16f, h * 0.06f), radius = maxOf(w, h) * 0.6f
        ),
        radius = maxOf(w, h) * 0.6f, center = Offset(w * 0.16f, h * 0.06f), alpha = a
    )
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0x3358CBEA), Color.Transparent),
            center = Offset(w * 0.92f, h * 1.0f), radius = maxOf(w, h) * 0.5f
        ),
        radius = maxOf(w, h) * 0.5f, center = Offset(w * 0.92f, h * 1.0f), alpha = a
    )

    // water-like reflection band across the top
    val band = Path().apply {
        moveTo(0f, h * 0.30f)
        cubicTo(w * 0.25f, h * 0.13f, w * 0.52f, h * 0.44f, w, h * 0.17f)
        lineTo(w, 0f); lineTo(0f, 0f); close()
    }
    drawPath(
        band,
        Brush.verticalGradient(listOf(Color(0x30FFFFFF), Color(0x06FFFFFF)), startY = 0f, endY = h * 0.45f),
        alpha = a
    )
    // thin ripple line riding the reflection edge
    val ripple = Path().apply {
        moveTo(0f, h * 0.30f)
        cubicTo(w * 0.25f, h * 0.13f, w * 0.52f, h * 0.44f, w, h * 0.17f)
    }
    drawPath(ripple, Color(0x2ED4F6FF), style = Stroke(1.1f * density), alpha = a)
}

private fun DrawScope.drawGlassEdges(r: Float, focused: Boolean) {
    val w = size.width
    val h = size.height
    val edge = (if (focused) 2.6f else 1.2f) * density

    if (focused) {
        // cyan halo hugging the edge
        drawRoundRect(
            Color(0x4D38D4F5), Offset(edge, edge), Size(w - 2 * edge, h - 2 * edge),
            CornerRadius(r), style = Stroke(6f * density)
        )
    }
    // icy outer edge: bright at top-left, fading, catching light again bottom-right
    val outer = Brush.linearGradient(
        if (focused) listOf(Color(0xFFFFFFFF), Color(0xFF7BE8FF), Color(0x669FE3FF), Color(0xFFBFF3FF))
        else listOf(Color(0xCCFFFFFF), Color(0x6657D8F2), Color(0x1A9FE3FF), Color(0x8088E6FF)),
        start = Offset.Zero, end = Offset(w, h)
    )
    drawRoundRect(
        outer, Offset(edge / 2, edge / 2), Size(w - edge, h - edge),
        CornerRadius((r - edge / 2).coerceAtLeast(0f)), style = Stroke(edge)
    )
    // inner refraction line
    val inset = 3.5f * density
    drawRoundRect(
        Brush.linearGradient(
            listOf(Color(0x40FFFFFF), Color.Transparent, Color(0x2663E6FF)),
            start = Offset.Zero, end = Offset(w, h)
        ),
        Offset(inset, inset), Size(w - 2 * inset, h - 2 * inset),
        CornerRadius((r - inset).coerceAtLeast(0f)), style = Stroke(1f * density)
    )
    // specular glint along the top edge
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, Color(0xB3FFFFFF), Color.Transparent)),
        Offset(r, edge * 1.4f), Offset((w - r).coerceAtLeast(r + 1f), edge * 1.4f), strokeWidth = 1f * density
    )
}

// A small glass plate that holds an icon / glyph.
@Composable
private fun GlassPlate(size: Dp, radius: Dp, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.size(size).glass(radius, strength = 0.9f), contentAlignment = Alignment.Center, content = content)
}

class MainActivity : ComponentActivity() {
    private var permissionVersion by mutableIntStateOf(0)
    private var resumeTick by mutableIntStateOf(0)

    private val locationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionVersion++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.keepScreenOn = true
        setContent {
            MaterialTheme {
                LauncherScreen(
                    permissionVersion = permissionVersion,
                    resumeTick = resumeTick,
                    onRequestLocation = {
                        locationPermission.launch(arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

// Optional artwork: drop recent_art.jpg / live_art.jpg into res/drawable-nodpi and it is picked up automatically.
private fun artId(ctx: android.content.Context, name: String): Int =
    ctx.resources.getIdentifier(name, "drawable", ctx.packageName)

@Composable
private fun LauncherScreen(permissionVersion: Int, resumeTick: Int, onRequestLocation: () -> Unit) {
    val ctx = LocalContext.current
    val activity = ctx as ComponentActivity
    val scope = rememberCoroutineScope()

    var selected by remember { mutableStateOf("Home") }
    var showApps by remember { mutableStateOf(false) }
    var asleep by remember { mutableStateOf(false) }
    var place by remember { mutableStateOf(Place(Config.HOME_LABEL, Config.HOME_LAT, Config.HOME_LON)) }
    var weather by remember { mutableStateOf<Weather?>(null) }

    val clock by produceState(initialValue = "" to "") {
        while (true) {
            val now = Date()
            value = SimpleDateFormat("h:mm a", Locale.getDefault()).format(now) to
                SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now)
            delay(15_000)
        }
    }
    val apps by produceState(emptyList<AppEntry>(), resumeTick) {
        value = withContext(Dispatchers.IO) { installedApps(ctx) }
    }
    val mediaAccess by produceState(false, resumeTick) {
        while (true) { value = hasMediaAccess(ctx); delay(2000) }
    }
    val media by produceState<NowPlaying?>(null, resumeTick) {
        while (true) { value = withContext(Dispatchers.IO) { currentMedia(ctx) }; delay(1500) }
    }

    LaunchedEffect(permissionVersion) {
        place = resolvePlace(ctx)
        while (true) {
            weather = fetchWeather(place.lat, place.lon) ?: weather
            delay(15 * 60_000L)
        }
    }
    LaunchedEffect(asleep) { activity.window.decorView.keepScreenOn = !asleep }

    val firstTile = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstTile.requestFocus() } }

    BackHandler { showApps = false; selected = "Home" }

    fun openSettings() {
        if (!launch(ctx, Intent(Settings.ACTION_SETTINGS))) toast(ctx, "Settings unavailable")
    }
    fun openCast() {
        if (!launch(ctx, Intent(Settings.ACTION_CAST_SETTINGS)) && !launch(ctx, Intent(Settings.ACTION_WIFI_SETTINGS)))
            toast(ctx, "Cast settings unavailable")
    }
    fun openSearch() {
        val web = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, "")
        if (!launch(ctx, web) && !launch(ctx, Intent(Intent.ACTION_ASSIST))) toast(ctx, "No search app found")
    }
    fun openEmail() {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        if (!launch(ctx, Intent.createChooser(intent, "Open email"))) toast(ctx, "No email app installed")
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF050B14))) {
        // mountain wallpaper + legibility scrim
        Image(painterResource(R.drawable.wallpaper), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x59050B14), Color(0x1A050B14), Color(0x80050B14)))
            )
        )

        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ---- top bar: profile chip, search pill, weather + clock ----------------------------
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(RailWidth + 14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.glass(26.dp, onClick = { openEmail() }).padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    GlassPlate(34.dp, 17.dp) {
                        Text(Config.DISPLAY_NAME.take(1), color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(Config.DISPLAY_NAME, color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(
                            Config.DEVICE_EMAIL.ifBlank { "Open mail" },
                            color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Spacer(Modifier.weight(1f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.width(280.dp).glass(26.dp, onClick = { openSearch() }).padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Search, null, tint = Ice, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Search apps & content", color = Muted, fontSize = 13.sp)
                }
                Spacer(Modifier.weight(1f))
                val label = weather?.label?.lowercase().orEmpty()
                val weatherIcon = when {
                    "clear" in label || "sun" in label -> Icons.Default.WbSunny
                    "rain" in label || "shower" in label || "drizzle" in label -> Icons.Default.WaterDrop
                    else -> Icons.Default.Cloud
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.glass(16.dp, quiet = true, onClick = {
                        if (!hasLocationPermission(ctx)) onRequestLocation()
                        else scope.launch { place = resolvePlace(ctx); weather = fetchWeather(place.lat, place.lon) ?: weather }
                    }).padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(weatherIcon, null, tint = White, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(weather?.let { "${it.tempC}°" } ?: "--°", color = White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        Text(place.label, color = Muted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.width(1.dp).height(34.dp).background(Color(0x66FFFFFF)))
                    Spacer(Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(clock.first, color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(clock.second, color = Muted, fontSize = 11.sp)
                    }
                }
            }

            // ---- rail + the three cards (rail is exactly as tall as the cards) ---------------------
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val rail = listOf(
                    "Home" to Icons.Default.Home,
                    "Cast" to Icons.Default.Cast,
                    "Apps" to Icons.Default.Apps,
                    "Power" to Icons.Default.PowerSettingsNew,
                    "Settings" to Icons.Default.Settings
                )
                Column(
                    Modifier.width(RailWidth).fillMaxHeight().glass(24.dp, strength = 0.85f).padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    rail.forEach { (name, icon) ->
                        val isSel = selected == name
                        Box(
                            Modifier.size(42.dp).glass(14.dp, quiet = !isSel, onClick = {
                                selected = name
                                when (name) {
                                    "Home" -> showApps = false
                                    "Cast" -> openCast()
                                    "Apps" -> showApps = true
                                    "Power" -> asleep = true
                                    "Settings" -> openSettings()
                                }
                            }),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, name, tint = if (isSel) White else Ice, modifier = Modifier.size(22.dp))
                        }
                    }
                }

                val netflix = Shortcuts.first { it.name == "Netflix" }
                val dstv = Shortcuts.first { it.name == "DStv" }
                RecentlyCard(netflix, findApp(apps, netflix)?.icon, Modifier.weight(1.3f)) { openShortcut(ctx, netflix, apps) }
                DstvCard(dstv, findApp(apps, dstv)?.icon, Modifier.weight(1f)) { openShortcut(ctx, dstv, apps) }
                MusicCard(
                    Modifier.weight(1.05f), mediaAccess, media,
                    onAllow = { launch(ctx, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                    onOpenSpotify = { openShortcut(ctx, Shortcuts.first { it.name == "Spotify" }, apps) }
                )
            }

            // ---- Your Apps ---------------------------------------------------------------------
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Your Apps", color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(RailWidth + 8.dp))
                Shortcuts.forEachIndexed { i, sc ->
                    val m = Modifier.weight(1f).let { if (i == 0) it.focusRequester(firstTile) else it }
                    AppTile(sc, findApp(apps, sc)?.icon, m) { selected = sc.name; openShortcut(ctx, sc, apps) }
                }
                Row(
                    Modifier.glass(16.dp, quiet = true, onClick = { showApps = true; selected = "Apps" }).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("See all", color = White, fontSize = 12.sp)
                    Icon(Icons.Default.ChevronRight, null, tint = White, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (showApps) {
            Box(Modifier.fillMaxSize().background(Color(0xF2050E18)).padding(30.dp)) {
                Column {
                    Text("All apps", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(14.dp))
                    LazyVerticalGrid(columns = GridCells.Adaptive(110.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(apps) { app ->
                            Column(
                                Modifier.fillMaxWidth().height(104.dp).glass(16.dp, onClick = { openPackage(ctx, app.pkg) }).padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                            ) {
                                if (app.icon != null) Image(app.icon, null, Modifier.size(48.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(app.label, color = White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        if (asleep) {
            val wake = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { wake.requestFocus() } }
            Box(
                Modifier.fillMaxSize().background(Color.Black)
                    .onPreviewKeyEvent { asleep = false; selected = "Home"; true }
                    .focusRequester(wake).focusable()
                    .clickable { asleep = false; selected = "Home" }
            )
        }
    }
}

private val RailWidth = 60.dp

@Composable
private fun RecentlyCard(sc: Shortcut, icon: ImageBitmap?, modifier: Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val art = remember { artId(ctx, "recent_art") }
    Column(modifier.glass(24.dp, onClick = onClick).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text("Recently", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Continue watching", color = Muted, fontSize = 12.sp)
        }
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp))) {
            if (art != 0) Image(painterResource(art), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(listOf(Color(0xFF8FA3B5), Color(0xFF2A3B4C), Color(0xFF111B27)))
                )
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x22000000), Color(0x99000000)))))
            Text(
                Config.RECENT_TITLE.uppercase(), color = White, fontSize = 24.sp, fontWeight = FontWeight.Light,
                fontFamily = FontFamily.Serif, letterSpacing = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp)
            )
            Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                if (icon != null) Image(icon, null, Modifier.size(26.dp))
                else Text(sc.glyph, color = sc.tint, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x55FFFFFF))) {
                    Box(
                        Modifier.fillMaxWidth(Config.RECENT_PROGRESS.coerceIn(0f, 1f)).fillMaxHeight()
                            .background(Color(0xFFE50914))
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Default.PlayArrow, null, tint = White, modifier = Modifier.size(14.dp))
                Text(Config.RECENT_TIME_LEFT, color = White, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun DstvCard(sc: Shortcut, icon: ImageBitmap?, modifier: Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val art = remember { artId(ctx, "live_art") }
    Column(modifier.glass(24.dp, onClick = onClick).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassPlate(44.dp, 14.dp) {
                if (icon != null) Image(icon, null, Modifier.size(32.dp))
                else Text(sc.glyph, color = sc.tint, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("DStv", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Live TV & Catch Up", color = Muted, fontSize = 11.sp)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp))) {
            if (art != 0) Image(painterResource(art), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(listOf(Color(0xFF2E7A42), Color(0xFF14391F), Color(0xFF0A1A12)))
                )
            )
            Box(
                Modifier.align(Alignment.TopEnd).padding(8.dp).clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFE5262D)).padding(horizontal = 8.dp, vertical = 3.dp)
            ) { Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Config.LIVE_TITLE, color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(Config.LIVE_SUBTITLE, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(34.dp).glass(17.dp, onClick = onClick), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.KeyboardArrowDown, null, tint = White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

@Composable
private fun MusicCard(
    modifier: Modifier, access: Boolean, media: NowPlaying?,
    onAllow: () -> Unit, onOpenSpotify: () -> Unit
) {
    // live playback position, ticking between the 1.5s media polls
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(media?.playing) {
        while (true) { now = SystemClock.elapsedRealtime(); delay(500) }
    }
    val duration = media?.durationMs ?: 0L
    val position = media?.let { m ->
        val p = if (m.playing) m.positionMs + ((now - m.updateTime) * m.speed).toLong() else m.positionMs
        if (m.durationMs > 0) p.coerceIn(0L, m.durationMs) else p.coerceAtLeast(0L)
    } ?: 0L
    val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f

    Box(modifier.glass(24.dp)) {
        // full-bleed album art
        if (media?.art != null) Image(media.art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFB3162A), Color(0xFF5A0B16), Color(0xFF14070C)))))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66000000), Color(0x11000000), Color(0xB3000000)))))

        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassPlate(44.dp, 14.dp) { Icon(Icons.Default.MusicNote, null, tint = White, modifier = Modifier.size(24.dp)) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Music", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (media != null) "Recently played" else if (!access) "Media access off" else "Nothing playing",
                        color = Muted, fontSize = 11.sp
                    )
                }
                Box(Modifier.size(34.dp).glass(17.dp, quiet = true, onClick = onOpenSpotify), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFF1ED760)), contentAlignment = Alignment.Center) {
                        Text("≋", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            if (media != null) {
                Column {
                    Text(media.title, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(media.artist, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Waveform(media.playing)
                    Spacer(Modifier.height(4.dp))
                    ProgressBar(fraction, formatTime(position), if (duration > 0) formatTime(duration) else "--:--")
                    Spacer(Modifier.height(8.dp))
                    val tc = media.controller.transportControls
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        RoundIcon(Icons.Default.SkipPrevious, 40.dp) { tc.skipToPrevious() }
                        RoundIcon(if (media.playing) Icons.Default.Pause else Icons.Default.PlayArrow, 52.dp) { if (media.playing) tc.pause() else tc.play() }
                        RoundIcon(Icons.Default.SkipNext, 40.dp) { tc.skipToNext() }
                    }
                }
            } else {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (!access) "Allow media access" else "Open Spotify", color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.glass(14.dp, onClick = { if (!access) onAllow() else onOpenSpotify() })
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

// Animated audio waveform, tapered toward both ends; flat when nothing is playing.
@Composable
private fun Waveform(playing: Boolean) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "phase"
    )
    Canvas(Modifier.fillMaxWidth().height(36.dp)) {
        val n = 44
        val step = size.width / n
        for (i in 0 until n) {
            val env = Math.pow(Math.sin(Math.PI * (i + 0.5) / n), 0.8).toFloat()
            val wobble = if (playing) Math.abs(Math.sin((phase * 2 * Math.PI) + i * 0.55 + Math.sin(i * 1.7))).toFloat() else 0.08f
            val barH = (size.height * (0.14f + 0.86f * wobble * env)).coerceAtLeast(3f)
            val x = step * (i + 0.5f)
            drawLine(
                Color(0xCCEAF8FF), Offset(x, (size.height - barH) / 2), Offset(x, (size.height + barH) / 2),
                strokeWidth = step * 0.45f, cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float, left: String, right: String) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(14.dp)) {
            Box(
                Modifier.align(Alignment.Center).fillMaxWidth().height(4.dp)
                    .clip(RoundedCornerShape(2.dp)).background(Color(0x44CFEFFF))
            )
            Row(Modifier.align(Alignment.CenterStart).fillMaxWidth(fraction).height(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(Brush.horizontalGradient(listOf(Cyan, Color(0xFFE6FBFF))))
                )
                if (fraction > 0f) Box(Modifier.size(10.dp).clip(CircleShape).background(White))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(left, color = Muted, fontSize = 10.sp)
            Text(right, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, size: Dp, onClick: () -> Unit) {
    Box(Modifier.size(size).glass(size / 2, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = White, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
private fun AppTile(sc: Shortcut, icon: ImageBitmap?, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(76.dp).glass(18.dp, onClick = onClick).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        if (icon != null) Image(icon, null, Modifier.size(34.dp))
        else Text(sc.glyph, color = sc.tint, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(sc.name, color = White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
