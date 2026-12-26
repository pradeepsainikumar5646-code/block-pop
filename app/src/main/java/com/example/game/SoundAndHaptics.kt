package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundAndHaptics(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var bgmJob: Job? = null
    private val sampleRate = 22050

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    @Volatile private var sfxButton = 0
    @Volatile private var sfxPick = 0
    @Volatile private var sfxSnap = 0
    @Volatile private var sfxPlace = 0
    @Volatile private var sfxClear = 0
    @Volatile private var sfxMultiClear = 0
    @Volatile private var sfxAchievement = 0
    @Volatile private var sfxLevelClear = 0
    @Volatile private var sfxGameOver = 0

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    @Volatile var settings: GameSettings = GameSettings()
    @Volatile private var isForeground: Boolean = true

    init {
        scope.launch { preloadSounds() }
    }

    private fun preloadSounds() {
        runCatching {
            val dir = File(appContext.cacheDir, "sfx_v2").apply { mkdirs() }
            sfxButton = loadWav(dir, "btn.wav", genButtonPop())
            sfxPick = loadWav(dir, "pick.wav", genBubblePick())
            sfxSnap = loadWav(dir, "snap.wav", genSoftTick())
            sfxPlace = loadWav(dir, "place.wav", genJuicyPlace())
            sfxClear = loadWav(dir, "clear.wav", genSparkleClear())
            sfxMultiClear = loadWav(dir, "multiclear.wav", genMultiBlastChord())
            sfxAchievement = loadWav(dir, "achieve.wav", genAchievementChime())
            sfxLevelClear = loadWav(dir, "win.wav", genArpeggio(listOf(523.25, 659.25, 783.99, 1046.5, 1318.5), 95, 0.36f))
            sfxGameOver = loadWav(dir, "over.wav", genArpeggio(listOf(440.0, 392.0, 349.23, 293.66), 140, 0.30f))
        }
    }

    private fun loadWav(dir: File, name: String, pcm: ShortArray): Int {
        val file = File(dir, name)
        if (!file.exists()) {
            writeWavFile(file, pcm, sampleRate)
        }
        return soundPool.load(file.absolutePath, 1)
    }

    fun updateSettings(newSettings: GameSettings) {
        val bgmChanged = settings.bgmEnabled != newSettings.bgmEnabled
        settings = newSettings
        if (bgmChanged || (!newSettings.bgmEnabled && bgmJob != null)) {
            syncBgm()
        }
    }

    fun setForeground(foreground: Boolean) {
        isForeground = foreground
        syncBgm()
    }

    private fun syncBgm() {
        if (settings.bgmEnabled && isForeground) {
            if (bgmJob?.isActive != true) {
                bgmJob = scope.launch {
                    val melody = doubleArrayOf(
                        523.25, 659.25, 783.99, 659.25,
                        587.33, 698.46, 880.00, 698.46,
                        523.25, 659.25, 987.77, 783.99,
                        440.00, 523.25, 659.25, 587.33,
                    )
                    val minBuf = AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    ).coerceAtLeast(4096)
                    val track = runCatching {
                        AudioTrack.Builder()
                            .setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_GAME)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build(),
                            )
                            .setAudioFormat(
                                AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(sampleRate)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build(),
                            )
                            .setBufferSizeInBytes(minBuf)
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .build()
                    }.getOrNull() ?: return@launch

                    try {
                        track.play()
                        var step = 0
                        while (isActive && settings.bgmEnabled && isForeground) {
                            val freq = melody[step % melody.size]
                            val pcm = genTone(doubleArrayOf(freq, freq * 0.5), 390, 0.06f, 6.0)
                            track.write(pcm, 0, pcm.size)
                            step++
                            delay(20)
                        }
                    } finally {
                        runCatching {
                            track.stop()
                            track.release()
                        }
                    }
                }
            }
        } else {
            bgmJob?.cancel()
            bgmJob = null
        }
    }

    fun playButton() {
        if (settings.soundEnabled && sfxButton != 0) {
            soundPool.play(sfxButton, 0.85f, 0.85f, 1, 0, 1.0f)
        }
        vibrate(durationMs = 12, strengthFactor = 0.35f)
    }

    fun playPick() {
        if (settings.soundEnabled && sfxPick != 0) {
            soundPool.play(sfxPick, 0.9f, 0.9f, 1, 0, 1.0f)
        }
        vibrate(durationMs = 10, strengthFactor = 0.3f)
    }

    fun playHoverSnap(willClear: Boolean) {
        if (settings.soundEnabled && sfxSnap != 0) {
            soundPool.play(sfxSnap, if (willClear) 0.55f else 0.32f, if (willClear) 0.55f else 0.32f, 1, 0, if (willClear) 1.38f else 1.0f)
        }
        if (willClear) vibrate(durationMs = 8, strengthFactor = 0.25f)
    }

    fun playPlace() {
        if (settings.soundEnabled && sfxPlace != 0) {
            soundPool.play(sfxPlace, 1.0f, 1.0f, 2, 0, 1.0f)
        }
        vibrate(durationMs = 24, strengthFactor = 0.65f)
    }

    fun playClear(linesCleared: Int, combo: Int) {
        if (settings.soundEnabled) {
            val rate = (1.0f + ((combo - 1).coerceIn(0, 8) * 0.08f)).coerceIn(0.95f, 1.72f)
            if (linesCleared >= 2 && sfxMultiClear != 0) {
                soundPool.play(sfxMultiClear, 1.0f, 1.0f, 4, 0, rate)
            } else if (sfxClear != 0) {
                soundPool.play(sfxClear, 1.0f, 1.0f, 3, 0, rate)
            }
        }
        vibrate(durationMs = (36L + linesCleared * 18L).coerceAtMost(100L), strengthFactor = 1.0f)
    }

    fun playAchievement() {
        if (settings.soundEnabled && sfxAchievement != 0) {
            soundPool.play(sfxAchievement, 1.0f, 1.0f, 4, 0, 1.0f)
        }
        vibrate(durationMs = 45, strengthFactor = 0.85f)
    }

    fun playLevelClear() {
        if (settings.soundEnabled && sfxLevelClear != 0) {
            soundPool.play(sfxLevelClear, 1.0f, 1.0f, 3, 0, 1.0f)
        }
        vibrate(durationMs = 70, strengthFactor = 1.0f)
    }

    fun playGameOver() {
        if (settings.soundEnabled && sfxGameOver != 0) {
            soundPool.play(sfxGameOver, 0.9f, 0.9f, 2, 0, 1.0f)
        }
        vibrate(durationMs = 80, strengthFactor = 0.8f)
    }

    fun previewVibration(intensity: Float) {
        if (!settings.vibrationEnabled || intensity <= 0.02f) return
        val amp = (intensity.coerceIn(0.05f, 1f) * 255).toInt().coerceIn(1, 255)
        emitVibration(25L, amp)
    }

    private fun vibrate(durationMs: Long, strengthFactor: Float) {
        if (!settings.vibrationEnabled || settings.vibrationIntensity <= 0.02f) return
        val scaled = (settings.vibrationIntensity * strengthFactor).coerceIn(0.05f, 1f)
        val amp = (scaled * 255).toInt().coerceIn(1, 255)
        emitVibration(durationMs, amp)
    }

    private fun emitVibration(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    // Crisp playful button click
    private fun genButtonPop(): ShortArray = mix(
        genSweep(520.0, 820.0, 48, 0.30f),
        genTone(doubleArrayOf(1040.0), 36, 0.14f, 45.0),
    )

    // Joyful upward bubble pop when lifting a candy piece
    private fun genBubblePick(): ShortArray = mix(
        genSweep(290.0, 680.0, 68, 0.34f),
        genTone(doubleArrayOf(587.33), 50, 0.18f, 34.0),
    )

    // Soft tactile wooden marimba tick while hovering between grid cells
    private fun genSoftTick(): ShortArray = genTone(doubleArrayOf(740.0, 1480.0), 28, 0.22f, 70.0)

    // Super satisfying double-layered wood-pop + bright candy chime when dropping ANY piece!
    private fun genJuicyPlace(): ShortArray {
        val thump = genSweep(310.0, 125.0, 92, 0.42f)
        val sparkle = genTone(doubleArrayOf(659.25, 987.77), 85, 0.22f, 22.0)
        return mix(thump, sparkle)
    }

    // Sparkling single-line blast chime + rising bubbly pop!
    private fun genSparkleClear(): ShortArray {
        val pop = genSweep(260.0, 920.0, 120, 0.24f)
        val arp = genArpeggio(listOf(523.25, 659.25, 783.99, 1046.5), 62, 0.38f)
        return mix(pop, arp)
    }

    // Extra joyful shimmering rainbow blast chord for 2+ lines simultaneously!
    private fun genMultiBlastChord(): ShortArray {
        val pop = genSweep(220.0, 1180.0, 160, 0.26f)
        val arp = genArpeggio(listOf(523.25, 659.25, 783.99, 987.77, 1318.5), 55, 0.42f)
        return mix(pop, arp)
    }

    // Bright golden trophy unlock chime
    private fun genAchievementChime(): ShortArray =
        genArpeggio(listOf(659.25, 880.0, 1174.66, 1567.98), 80, 0.36f)

    private fun mix(a: ShortArray, b: ShortArray): ShortArray {
        val len = maxOf(a.size, b.size)
        val out = ShortArray(len)
        for (i in 0 until len) {
            val va = if (i < a.size) a[i].toInt() else 0
            val vb = if (i < b.size) b[i].toInt() else 0
            out[i] = (va + vb).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun genTone(freqs: DoubleArray, durationMs: Int, volume: Float, decay: Double): ShortArray {
        val n = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val pcm = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * decay)
            var sum = 0.0
            for (f in freqs) sum += sin(2.0 * PI * f * t)
            sum /= freqs.size
            val attack = (i / (sampleRate * 0.003)).coerceAtMost(1.0)
            pcm[i] = (sum * env * attack * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private fun genSweep(startFreq: Double, endFreq: Double, durationMs: Int, volume: Float): ShortArray {
        val n = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val pcm = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val p = i.toDouble() / n
            val freq = startFreq + (endFreq - startFreq) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - p) * (i / (sampleRate * 0.003)).coerceAtMost(1.0)
            pcm[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private fun genArpeggio(notes: List<Double>, noteMs: Int, volume: Float): ShortArray {
        val perNote = (sampleRate * (noteMs / 1000.0)).toInt().coerceAtLeast(1)
        val total = perNote * notes.size
        val pcm = ShortArray(total)
        notes.forEachIndexed { idx, freq ->
            val noteBuf = genTone(doubleArrayOf(freq, freq * 1.5), noteMs + 55, volume, 9.0)
            val start = idx * perNote
            for (j in noteBuf.indices) {
                val dst = start + j
                if (dst < total) {
                    pcm[dst] = (pcm[dst] + noteBuf[j])
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
        }
        return pcm
    }

    private fun writeWavFile(file: File, pcm: ShortArray, rate: Int) {
        val byteLen = pcm.size * 2
        val header = ByteArray(44)
        fun putInt(offset: Int, v: Int) {
            header[offset] = (v and 0xFF).toByte()
            header[offset + 1] = ((v shr 8) and 0xFF).toByte()
            header[offset + 2] = ((v shr 16) and 0xFF).toByte()
            header[offset + 3] = ((v shr 24) and 0xFF).toByte()
        }
        fun putShort(offset: Int, v: Int) {
            header[offset] = (v and 0xFF).toByte()
            header[offset + 1] = ((v shr 8) and 0xFF).toByte()
        }
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        putInt(4, 36 + byteLen)
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        putInt(16, 16)
        putShort(20, 1)
        putShort(22, 1)
        putInt(24, rate)
        putInt(28, rate * 2)
        putShort(32, 2)
        putShort(34, 16)
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        putInt(40, byteLen)

        val pcmBytes = ByteArray(byteLen)
        for (i in pcm.indices) {
            val s = pcm[i].toInt()
            pcmBytes[i * 2] = (s and 0xFF).toByte()
            pcmBytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
        }
        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBytes)
        }
    }

    fun release() {
        bgmJob?.cancel()
        soundPool.release()
        scope.cancel()
    }
}
