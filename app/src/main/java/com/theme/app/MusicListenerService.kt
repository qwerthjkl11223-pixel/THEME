package com.theme.app

import android.content.ComponentName
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MusicInfo(
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val playing: Boolean,
    val position: Long,
    val duration: Long
)

object MusicState {
    private val _info = MutableStateFlow<MusicInfo?>(null)
    val info: StateFlow<MusicInfo?> = _info.asStateFlow()

    @Volatile
    var controller: MediaController? = null

    fun publish(value: MusicInfo?) {
        _info.value = value
    }

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) {
            c.transportControls.pause()
        } else {
            c.transportControls.play()
        }
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }
}

class MusicListenerService : NotificationListenerService() {

    private var manager: MediaSessionManager? = null
    private var current: MediaController? = null
    private val handler = Handler(Looper.getMainLooper())

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publish()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publish()
        }

        override fun onSessionDestroyed() {
            detach()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        attach(list?.firstOrNull())
    }

    override fun onListenerConnected() {
        val m = getSystemService(MediaSessionManager::class.java) ?: return
        manager = m
        val component = ComponentName(this, MusicListenerService::class.java)
        try {
            m.addOnActiveSessionsChangedListener(sessionsListener, component)
            attach(m.getActiveSessions(component).firstOrNull())
        } catch (e: SecurityException) {
            MusicState.publish(null)
        }
    }

    override fun onListenerDisconnected() {
        manager?.removeOnActiveSessionsChangedListener(sessionsListener)
        detach()
    }

    private fun attach(c: MediaController?) {
        if (c?.sessionToken == current?.sessionToken) return
        current?.unregisterCallback(callback)
        current = c
        MusicState.controller = c
        c?.registerCallback(callback, handler)
        publish()
    }

    private fun detach() {
        current?.unregisterCallback(callback)
        current = null
        MusicState.controller = null
        MusicState.publish(null)
    }

    private fun publish() {
        val c = current
        if (c == null) {
            MusicState.publish(null)
            return
        }
        val md = c.metadata
        val ps = c.playbackState
        val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        MusicState.publish(
            MusicInfo(
                title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Nothing playing",
                artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "",
                art = art,
                playing = ps?.state == PlaybackState.STATE_PLAYING,
                position = ps?.position ?: 0L,
                duration = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            )
        )
    }
}
