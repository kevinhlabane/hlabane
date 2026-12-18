package com.hlabane.tvhome

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class AppEntry(val label: String, val pkg: String, val icon: ImageBitmap?)

data class Shortcut(val name: String, val packages: List<String>, val glyph: String, val tint: Color)

val Shortcuts = listOf(
    Shortcut("Netflix", listOf("com.netflix.ninja", "com.netflix.mediaclient"), "N", Color(0xFFE50914)),
    Shortcut("YouTube", listOf("com.google.android.youtube.tv", "com.google.android.youtube"), "▶", Color(0xFFFF2020)),
    Shortcut("Showmax", listOf("com.showmax.tv", "com.showmax.app"), "Ⅱ", Color(0xFFB12BCA)),
    Shortcut("Disney+", listOf("com.disney.disneyplus"), "D+", Color(0xFF55B8D9)),
    Shortcut("Prime Video", listOf("com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient"), "prime", Color(0xFF8CC8F4)),
    Shortcut("DStv", listOf("com.dstv.now.android.tv", "com.dstv.now.android"), "DStv", Color(0xFF28A8E8)),
    Shortcut("Spotify", listOf("com.spotify.tv.android", "com.spotify.music"), "≋", Color(0xFF1ED760))
)

fun launch(ctx: Context, intent: Intent): Boolean =
    runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)

fun toast(ctx: Context, text: String) = Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show()

fun installedApps(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    val seen = HashSet<String>()
    val out = ArrayList<AppEntry>()
    for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
        val query = Intent(Intent.ACTION_MAIN).addCategory(cat)
        for (ri in pm.queryIntentActivities(query, 0)) {
            val pkg = ri.activityInfo.packageName
            if (pkg == ctx.packageName || !seen.add(pkg)) continue
            val icon = runCatching { ri.loadIcon(pm).toBitmap(96, 96).asImageBitmap() }.getOrNull()
            out.add(AppEntry(ri.loadLabel(pm).toString(), pkg, icon))
        }
    }
    return out.sortedBy { it.label.lowercase() }
}

fun findApp(apps: List<AppEntry>, sc: Shortcut): AppEntry? =
    apps.firstOrNull { it.pkg in sc.packages } ?: apps.firstOrNull { it.label.contains(sc.name, ignoreCase = true) }

fun openPackage(ctx: Context, pkg: String): Boolean {
    val pm = ctx.packageManager
    val intent = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg) ?: return false
    return launch(ctx, intent)
}

fun openShortcut(ctx: Context, sc: Shortcut, apps: List<AppEntry>) {
    val app = findApp(apps, sc)
    if (app != null && openPackage(ctx, app.pkg)) return
    val store = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=${Uri.encode(sc.name)}"))
    if (!launch(ctx, store)) toast(ctx, "${sc.name} isn't installed")
}
