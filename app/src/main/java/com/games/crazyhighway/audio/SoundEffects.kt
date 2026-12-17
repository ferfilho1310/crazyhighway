package com.games.crazyhighway.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.games.crazyhighway.R
import com.games.crazyhighway.ui.game.Sound

/** Toca os efeitos sonoros. [play] recebe os bits de [Sound]. */
interface SoundEffects {
    fun play(bits: Int)
}

object NoSoundEffects : SoundEffects {
    override fun play(bits: Int) = Unit
}

/** Efeitos curtos com SoundPool (carregados uma vez, tocam sem atraso). */
class SoundPoolEffects(context: Context) : SoundEffects {
    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val ids = mapOf(
        Sound.LANE to load(context, R.raw.sfx_lane),
        Sound.CONE to load(context, R.raw.sfx_cone),
        Sound.NEAR_MISS to load(context, R.raw.sfx_near_miss),
        Sound.CRASH to load(context, R.raw.sfx_crash),
        Sound.HORN to load(context, R.raw.sfx_horn),
        Sound.MISSION to load(context, R.raw.sfx_mission),
        Sound.GAME_OVER to load(context, R.raw.sfx_game_over),
        Sound.RECORD to load(context, R.raw.sfx_record),
    )

    private val volumes = mapOf(
        Sound.LANE to 0.35f,
        Sound.CONE to 0.6f,
        Sound.NEAR_MISS to 0.7f,
        Sound.CRASH to 0.9f,
        Sound.HORN to 0.7f,
        Sound.MISSION to 0.7f,
        Sound.GAME_OVER to 0.6f,
        Sound.RECORD to 0.8f,
    )

    private fun load(context: Context, res: Int): Int = pool.load(context, res, 1)

    override fun play(bits: Int) {
        for ((bit, id) in ids) {
            if (bits and bit != 0) {
                val v = volumes[bit] ?: 0.6f
                pool.play(id, v, v, 1, 0, 1f)
            }
        }
    }
}
