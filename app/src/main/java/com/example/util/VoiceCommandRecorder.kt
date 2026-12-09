package com.example.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

class VoiceCommandRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var isRecordingActive = false

    fun startRecording(): Boolean {
        stopAndDiscard()
        return try {
            val file = File(context.cacheDir, "halabja_voice_cmd.m4a")
            if (file.exists()) file.delete()
            outputFile = file

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(48_000)
                setMaxDuration(12_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            isRecordingActive = true
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice command recording", e)
            stopAndDiscard()
            false
        }
    }

    fun stopAndReadBytes(): ByteArray? {
        val file = outputFile
        try {
            if (isRecordingActive) {
                recorder?.stop()
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaRecorder stop warning: ${e.message}")
        } finally {
            releaseRecorder()
        }
        return try {
            if (file != null && file.exists() && file.length() > 128L) {
                file.readBytes()
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read recorded audio bytes", e)
            null
        }
    }

    fun stopAndDiscard() {
        try {
            if (isRecordingActive) {
                recorder?.stop()
            }
        } catch (_: Exception) {
        } finally {
            releaseRecorder()
        }
        try {
            outputFile?.delete()
        } catch (_: Exception) {
        }
        outputFile = null
    }

    private fun releaseRecorder() {
        isRecordingActive = false
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }

    private companion object {
        const val TAG = "VoiceCommandRecorder"
    }
}
