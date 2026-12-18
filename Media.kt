package com.hlabane.tvhome

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat

// Only exists so Android lets the launcher read active media sessions (needs "Notification access").
class MediaListener : NotificationListenerService()

class NowPlaying(
    val title: String,
    val artist: String,
    val source: String,
    val art: ImageBitmap?,
    val playing: Boolean,
    val controller: MediaController,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updateTime: Long = 0L,
    val speed: Float = 1f
)

fun hasMediaAccess(ctx: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

fun currentMedia(ctx: Context): NowPlaying? {
    if (!hasMediaAccess(ctx)) return null
    val manager = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    val sessions = runCatching { manager.getActiveSessions(ComponentName(ctx, MediaListener::class.java)) }
        .getOrDefault(emptyList())
    val c = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        ?: sessions.firstOrNull() ?: return null
    val md = c.metadata ?: return null
    val title = md.getString(MediaMetadata.METADATA_KEY_TITLE) ?: return null
    val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)
        ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""
    val art = (md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART))
        ?.asImageBitmap()
    val pm = ctx.packageManager
    val source = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(c.packageName, 0)).toString() }
        .getOrDefault("Now playing")
    val ps = c.playbackState
    val duration = md.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
    val position = ps?.position?.takeIf { it >= 0 } ?: 0L
    return NowPlaying(
        title, artist, source, art, ps?.state == PlaybackState.STATE_PLAYING, c,
        positionMs = position,
        durationMs = duration,
        updateTime = ps?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
        speed = ps?.playbackSpeed ?: 1f
    )
}
