package com.example.gigadisco

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.provider.Settings

/** Legge il brano in riproduzione da qualsiasi player (Spotify, YouTube Music...) tramite MediaSession. */
class MainActivity : Activity() {
    private lateinit var v: TurntableView
    private lateinit var msm: MediaSessionManager
    private lateinit var listener: ComponentName
    private var ctrl: MediaController? = null
    private var asked = false

    private val cb = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
        override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
        override fun onSessionDestroyed() { ctrl = null; refresh() }
    }
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { pick(it) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        v = TurntableView(this)
        v.onPrev = { ctrl?.transportControls?.skipToPrevious() }
        v.onNext = { ctrl?.transportControls?.skipToNext() }
        v.onPlay = {
            if (!hasAccess()) openSettings()
            else ctrl?.let {
                if (it.playbackState?.state == PlaybackState.STATE_PLAYING) it.transportControls.pause()
                else it.transportControls.play()
            }
        }
        setContentView(v)
        msm = getSystemService(MediaSessionManager::class.java)
        listener = ComponentName(this, MediaListener::class.java)
    }

    override fun onResume() {
        super.onResume()
        if (!hasAccess()) {
            v.title = "Serve l'accesso"; v.artist = "Tocca il disco e concedilo"
            if (!asked) { asked = true; openSettings() }
            return
        }
        try {
            msm.addOnActiveSessionsChangedListener(sessionsListener, listener)
            pick(msm.getActiveSessions(listener))
        } catch (e: SecurityException) { v.title = "Accesso negato"; v.artist = "" }
    }

    override fun onPause() {
        super.onPause()
        msm.removeOnActiveSessionsChangedListener(sessionsListener)
        ctrl?.unregisterCallback(cb)
    }

    private fun pick(list: List<MediaController>?) {
        ctrl?.unregisterCallback(cb)
        ctrl = list?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list?.firstOrNull()
        ctrl?.registerCallback(cb)
        refresh()
    }

    private fun refresh() {
        val c = ctrl
        if (c == null) { v.title = "Nessun brano"; v.artist = "Avvia la musica (es. Spotify)"; v.art = null; v.playing = false; return }
        val m = c.metadata
        v.title = m?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Sconosciuto"
        v.artist = m?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""
        v.art = m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: m?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val st = c.playbackState
        v.playing = st?.state == PlaybackState.STATE_PLAYING
        v.posMs = st?.position ?: 0L
        v.posAt = st?.lastPositionUpdateTime ?: 0L
        v.speed = st?.playbackSpeed ?: 1f
        v.durMs = m?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    }

    private fun hasAccess() =
        Settings.Secure.getString(contentResolver, "enabled_notification_listeners")?.contains(packageName) == true

    private fun openSettings() = startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
}
