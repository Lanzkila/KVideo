package com.lanzkila.kvideo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.media3.common.AudioAttributes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.lanzkila.kvideo.ui.KVideoApp
import com.lanzkila.kvideo.ui.theme.KVideoTheme

@UnstableApi
class MainActivity : ComponentActivity() {
    private var activePlayer: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val player = remember {
                ExoPlayer.Builder(applicationContext)
                    .setAudioAttributes(AudioAttributes.DEFAULT, true)
                    .setHandleAudioBecomingNoisy(true)
                    .build()
            }

            DisposableEffect(player) {
                activePlayer = player
                onDispose {
                    if (activePlayer === player) {
                        activePlayer = null
                    }
                    player.release()
                }
            }

            KVideoTheme {
                KVideoApp(player = player)
            }
        }
    }

    override fun onStop() {
        activePlayer?.pause()
        super.onStop()
    }
}
