package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log

/**
 * Manages soft-looping Background Music (BGM) for active Premium members
 * and outgoing Caller Tune playback during WebRTC call ringing.
 */
object AudioPlayerManager {
    private const val TAG = "FleearnAudio"
    private const val BGM_VOLUME = 0.22f
    private const val CALLER_TUNE_VOLUME = 0.78f

    private var bgmPlayer: MediaPlayer? = null
    private var callerTunePlayer: MediaPlayer? = null

    private var desiredBgmEnabled: Boolean = false
    private var desiredBgmUrl: String? = null
    private var isInForeground: Boolean = true
    private var isCallerTuneActive: Boolean = false
    private var isCallConnected: Boolean = false
    private var loadedBgmUrl: String? = null

    fun updateBgmPreference(context: Context, enabled: Boolean, url: String?) {
        desiredBgmEnabled = enabled
        desiredBgmUrl = url?.trim()?.takeIf { it.isNotBlank() }
        syncBgmPlayback(context)
    }

    fun onAppForegrounded(context: Context) {
        isInForeground = true
        syncBgmPlayback(context)
    }

    fun onAppBackgrounded() {
        isInForeground = false
        pauseBgmInternal()
    }

    fun onCallConnected(connected: Boolean, context: Context? = null) {
        isCallConnected = connected
        if (connected) {
            stopCallerTune(context)
            pauseBgmInternal()
        } else if (context != null) {
            syncBgmPlayback(context)
        }
    }

    fun playCallerTune(context: Context, url: String?) {
        val cleanUrl = url?.trim()?.takeIf { it.isNotBlank() } ?: return
        isCallerTuneActive = true
        pauseBgmInternal()
        stopCallerTunePlayerOnly()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                isLooping = true
                setVolume(CALLER_TUNE_VOLUME, CALLER_TUNE_VOLUME)
                setDataSource(cleanUrl)
                setOnPreparedListener { player ->
                    if (isCallerTuneActive && !isCallConnected) {
                        runCatching { player.start() }
                    } else {
                        runCatching { player.release() }
                    }
                }
                setOnErrorListener { player, _, _ ->
                    runCatching { player.release() }
                    if (callerTunePlayer === player) callerTunePlayer = null
                    true
                }
                prepareAsync()
            }
            callerTunePlayer = mp
        }.onFailure {
            Log.w(TAG, "Failed to start caller tune: ${it.message}")
            isCallerTuneActive = false
            syncBgmPlayback(context)
        }
    }

    fun stopCallerTune(context: Context? = null) {
        isCallerTuneActive = false
        stopCallerTunePlayerOnly()
        if (context != null) {
            syncBgmPlayback(context)
        }
    }

    fun stopAll() {
        desiredBgmEnabled = false
        desiredBgmUrl = null
        isCallerTuneActive = false
        isCallConnected = false
        stopCallerTunePlayerOnly()
        releaseBgmInternal()
    }

    private fun stopCallerTunePlayerOnly() {
        val player = callerTunePlayer ?: return
        callerTunePlayer = null
        runCatching {
            if (player.isPlaying) player.stop()
        }
        runCatching { player.release() }
    }

    private fun syncBgmPlayback(context: Context) {
        val url = desiredBgmUrl
        val shouldPlay = desiredBgmEnabled &&
            !url.isNullOrBlank() &&
            isInForeground &&
            !isCallerTuneActive &&
            !isCallConnected

        if (!shouldPlay) {
            if (!desiredBgmEnabled || url.isNullOrBlank()) {
                releaseBgmInternal()
            } else {
                pauseBgmInternal()
            }
            return
        }

        val existing = bgmPlayer
        if (existing != null && loadedBgmUrl == url) {
            runCatching {
                existing.setVolume(BGM_VOLUME, BGM_VOLUME)
                if (!existing.isPlaying) existing.start()
            }
            return
        }

        releaseBgmInternal()
        loadedBgmUrl = url
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                isLooping = true
                setVolume(BGM_VOLUME, BGM_VOLUME)
                setDataSource(url)
                setOnPreparedListener { player ->
                    if (desiredBgmEnabled && isInForeground && !isCallerTuneActive && !isCallConnected && bgmPlayer === player) {
                        runCatching { player.start() }
                    }
                }
                setOnErrorListener { player, _, _ ->
                    runCatching { player.release() }
                    if (bgmPlayer === player) {
                        bgmPlayer = null
                        loadedBgmUrl = null
                    }
                    true
                }
                prepareAsync()
            }
            bgmPlayer = mp
        }.onFailure {
            Log.w(TAG, "Failed to start BGM: ${it.message}")
            loadedBgmUrl = null
        }
    }

    private fun pauseBgmInternal() {
        runCatching {
            bgmPlayer?.let { if (it.isPlaying) it.pause() }
        }
    }

    private fun releaseBgmInternal() {
        val player = bgmPlayer
        bgmPlayer = null
        loadedBgmUrl = null
        if (player != null) {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.release() }
        }
    }
}
