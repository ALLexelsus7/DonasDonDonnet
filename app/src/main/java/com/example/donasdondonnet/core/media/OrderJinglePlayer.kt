package com.example.donasdondonnet.core.media

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

class OrderJinglePlayer(private val context: Context) {

    fun playConfirmationJingle() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 400)
        } catch (e: Exception) {
            Log.e("OrderJinglePlayer", "Error playing jingle tone", e)
        }
    }
}
