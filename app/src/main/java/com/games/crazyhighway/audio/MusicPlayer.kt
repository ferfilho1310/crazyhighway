package com.games.crazyhighway.audio

import android.content.Context
import android.media.MediaPlayer
import com.games.crazyhighway.R

/**
 * Música de fundo em loop, baixinha. Toca só com o app em primeiro plano
 * ([onStart]/[onStop] da Activity) e se o jogador deixou ligada.
 */
class MusicPlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private var enabled = true
    private var foreground = false

    fun setEnabled(on: Boolean) {
        enabled = on
        update()
    }

    fun onStart() {
        foreground = true
        update()
    }

    fun onStop() {
        foreground = false
        update()
    }

    private fun update() {
        if (enabled && foreground) {
            val p = player ?: MediaPlayer.create(context, R.raw.music_drive)?.apply {
                isLooping = true
                setVolume(VOLUME, VOLUME)
            }.also { player = it }
            if (p != null && !p.isPlaying) p.start()
        } else {
            player?.let {
                if (it.isPlaying) it.pause()
            }
            if (!enabled) {
                player?.release()
                player = null
            }
        }
    }

    private companion object {
        const val VOLUME = 0.25f
    }
}
