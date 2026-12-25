package com.music.bitchord

import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.music.bitchord.playback.karaoke.StemSeparator
import com.music.bitchord.playback.karaoke.KaraokeDevice
import com.music.bitchord.playback.karaoke.KaraokeMasks
import com.music.bitchord.playback.smart.AutomixModels
import com.music.bitchord.playback.smart.VocalTracker
import com.music.bitchord.playback.smart.VocalSpectrogram
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Times the currently shipped separator with deterministic stereo audio. */
@RunWith(AndroidJUnit4::class)
class StemPerformanceBenchmark {
    @Test
    fun coldAndWarmWindows() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val memory = android.app.ActivityManager.MemoryInfo()
        context.getSystemService(android.app.ActivityManager::class.java)?.getMemoryInfo(memory)
        Log.i("StemBenchmark", "available cores=${Runtime.getRuntime().availableProcessors()} total memory=${memory.totalMem} hardware eligible=${KaraokeDevice.mayRun}")
        val model = File(context.filesDir, "stems_scnet_q8.onnx")
        check(model.isFile) { "Stem model missing" }
        val left = FloatArray(StemSeparator.SEGMENT_SAMPLES) { i ->
            (0.25 * sin(i * 2 * PI * 220 / StemSeparator.RATE) + 0.1 * sin(i * 2 * PI * 440 / StemSeparator.RATE)).toFloat()
        }
        val right = FloatArray(left.size) { i -> (left[i] * 0.8f + 0.08 * sin(i * 2 * PI * 330 / StemSeparator.RATE)).toFloat() }
        for (threads in listOf(2, 4)) {
            val separator = StemSeparator({ model.absolutePath }, { threads })
            try {
                repeat(3) { window ->
                    val start = SystemClock.elapsedRealtime()
                    val result = separator.separate(left, right)
                    assertNotNull(result)
                    val elapsed = SystemClock.elapsedRealtime() - start
                    Log.i("StemBenchmark", "threads=$threads window=$window total=${elapsed}ms work=${result!!.millis}ms speed=${7300.0 / elapsed}x")
                }
            } finally {
                separator.close()
            }
        }
    }

    @Test
    fun vocalOnlyWindows() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val model = File(context.filesDir, VocalTracker.MODEL_ASSET)
        if (!model.isFile) context.assets.open(VocalTracker.MODEL_ASSET).use { input ->
            model.outputStream().use { input.copyTo(it) }
        }
        val rate = VocalSpectrogram.sampleRate
        val count = (VocalTracker.FIXED_FRAMES - 1) * VocalSpectrogram.hop
        val left = FloatArray(count) { i -> (0.25 * sin(i * 2 * PI * 220 / rate)).toFloat() }
        val right = FloatArray(count) { i -> (left[i] * 0.8f + 0.08 * sin(i * 2 * PI * 330 / rate)).toFloat() }
        val tracker = VocalTracker({ model.absolutePath }, { 2 })
        try {
            repeat(3) { window ->
                val start = SystemClock.elapsedRealtime()
                assertNotNull(tracker.mask(left, right, rate))
                val elapsed = SystemClock.elapsedRealtime() - start
                Log.i("StemBenchmark", "vocal-only window=$window total=${elapsed}ms speed=${20000.0 / elapsed}x")
            }
        } finally {
            tracker.release()
        }
    }

    @Test
    fun vocalFallbackThroughPlaybackMasks() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        AutomixModels.install(context)
        val rate = 44_100
        val seconds = 24
        val frames = seconds * rate
        val wave = File(context.cacheDir, "karaoke-benchmark.wav")
        val bytes = ByteBuffer.allocate(44 + frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        bytes.put("RIFF".toByteArray()).putInt(36 + frames * 4).put("WAVEfmt ".toByteArray())
        bytes.putInt(16).putShort(1).putShort(2).putInt(rate).putInt(rate * 4).putShort(4).putShort(16)
        bytes.put("data".toByteArray()).putInt(frames * 4)
        repeat(frames) { i ->
            bytes.putShort((6000 * sin(i * 2 * PI * 220 / rate)).toInt().toShort())
            bytes.putShort((4800 * sin(i * 2 * PI * 330 / rate)).toInt().toShort())
        }
        wave.writeBytes(bytes.array())
        val engine = KaraokeMasks(context)
        try {
            val began = SystemClock.elapsedRealtime()
            val (track, _) = engine.follow(KaraokeMasks.Item("benchmark", android.net.Uri.fromFile(wave), seconds.toDouble()), null)
            checkNotNull(track)
            track.playheadAt(1.0)
            while (!track.ready && !track.failed && SystemClock.elapsedRealtime() - began < 20_000) Thread.sleep(100)
            assertTrue("Vocal mask failed or was late", track.ready)
            val shares = FloatArray(StemSeparator.BINS * StemSeparator.STEMS)
            assertTrue(track.sharesAt(rate.toLong(), rate, 0, shares))
            val vocal = shares[StemSeparator.VOCALS * StemSeparator.BINS]
            val accompaniment = shares[StemSeparator.OTHER * StemSeparator.BINS]
            assertTrue(kotlin.math.abs(vocal + accompaniment - 1f) < 0.001f)
            Log.i("StemBenchmark", "playback vocal mask ready in ${SystemClock.elapsedRealtime() - began}ms")
        } finally {
            engine.stop()
            wave.delete()
        }
    }
}
