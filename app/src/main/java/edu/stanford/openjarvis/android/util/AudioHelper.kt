package edu.stanford.openjarvis.android.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class AudioRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun startRecording(): File {
        stopRecording()
        val file = File(context.cacheDir, "oj_recording_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioSamplingRate(16000)
        mr.setAudioEncodingBitRate(64000)
        mr.setOutputFile(file.absolutePath)
        mr.prepare()
        mr.start()
        recorder = mr
        outputFile = file
        return file
    }

    fun stopRecording(): File? {
        val file = outputFile
        try {
            recorder?.stop()
        } catch (_: RuntimeException) {
            // Short tap before recording initialized cleanly
        } finally {
            recorder?.release()
            recorder = null
            outputFile = null
        }
        return file?.takeIf { it.exists() && it.length() > 0L }
    }

    fun cancel() {
        val file = outputFile
        runCatching { recorder?.stop() }
        recorder?.release()
        recorder = null
        outputFile = null
        file?.delete()
    }
}

class AudioPlayerHelper(private val context: Context) {
    private var player: MediaPlayer? = null
    var currentId: String? = null
        private set

    fun playBytes(id: String, bytes: ByteArray, extension: String = "wav", onComplete: () -> Unit) {
        stop()
        val tempFile = File(context.cacheDir, "oj_audio_${id.hashCode()}.$extension")
        tempFile.writeBytes(bytes)
        val mp = MediaPlayer()
        player = mp
        currentId = id
        mp.setDataSource(tempFile.absolutePath)
        mp.setOnCompletionListener {
            stop()
            onComplete()
        }
        mp.setOnErrorListener { _, _, _ ->
            stop()
            onComplete()
            true
        }
        mp.prepare()
        mp.start()
    }

    fun stop() {
        player?.let {
            runCatching {
                if (it.isPlaying) it.stop()
            }
            it.release()
        }
        player = null
        currentId = null
    }
}
