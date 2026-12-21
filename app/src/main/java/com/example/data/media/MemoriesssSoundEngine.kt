package com.example.data.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaActionSound
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class CameraSoundStyle(val label: String) {
    CLASSIC_SLR("Classic SLR"),
    INSTANT_SNAP("Instant Snap"),
    POLAROID_SX70("Polaroid SX-70"),
    HASSELBLAD_MF("Hasselblad MF"),
    LEICA_LEAF("Leica Leaf"),
    MODERN_MIRRORLESS("Mirrorless Pro"),
    RANGEFINDER("Rangefinder"),
    PRO_BURST("Pro 10fps Burst"),
    ROLLEIFLEX_TLR("Rolleiflex TLR"),
    FOCAL_1000("1/1000s Focal"),
    STUDIO_GLASS("Studio Glass"),
    CINEMA_GATE("Cinema Gate"),
    SOFT_CLICK("Soft Click"),
    FILM_ADVANCE("Film Advance"),
    STUDIO_STROBE("Studio Strobe"),
    TOY_CAM("Toy Cam"),
    SHUTTER_BEEP("Focus Beep"),
    DIGITAL_SNAP("Digital Snap"),
    SONY_ALPHA("Sony Alpha Pro"),
    CANON_EOS("Canon EOS R"),
    FUJI_X_SHUTTER("Fuji X-Dial"),
    KODAK_ADVANCE("Kodak Pro Wind"),
    VIDEO_SLATE("Cinema Slate"),
    SILENT("Silent")
}

enum class PrintSoundStyle(val label: String) {
    MOTOR_WHIR("Motor Whir"),
    POLAROID_600("Polaroid 600"),
    INSTAX_WHIR("Instax Roller"),
    PRO_INKJET("Pro Inkjet"),
    DARKROOM_LAB("Darkroom Lab"),
    LAB_CASSETTE("Lab Cassette"),
    POCKET_WHIR("Pocket Whir"),
    THERMAL_ROLL("Thermal Roll"),
    SOFT_SLIDE("Paper Slide"),
    VINTAGE_SLIDE("Glossy Eject"),
    RETRO_TICK("Mech Tick"),
    ACOUSTIC_CHIME("Warm Acoustic"),
    CHIME_ONLY("Chime Only"),
    SILENT("Silent")
}

/**
 * Pure offline multi-layer PCM audio synthesizer producing authentic mechanical camera shutters,
 * medium-format mirror lock-ups, leaf apertures, brass film advances, dual-stage instant-print
 * motors, inkjet carriages, darkroom relays, rubber rollers, and warm harmonic ready chimes.
 */
object MemoriesssSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var systemSound: MediaActionSound? = null

    fun warmUp() {
        runCatching {
            if (systemSound == null) {
                systemSound = MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) }
            }
        }
    }

    fun playShutter(style: CameraSoundStyle, silentOverride: Boolean = false) {
        if (silentOverride || style == CameraSoundStyle.SILENT) return
        when (style) {
            CameraSoundStyle.CLASSIC_SLR -> scope.launch {
                // Mirror up slap + curtain snap + mirror return thud
                playFilteredBurst(durationMs = 46, centerFreq = 1150f, resonance = 0.45f, gain = 0.54f, decay = 56f)
                playBurstNow(durationMs = 24, baseFreq = 260f, noiseMix = 0.50f, gain = 0.34f, decay = 70f)
                Thread.sleep(36)
                playFilteredBurst(durationMs = 68, centerFreq = 640f, resonance = 0.4f, gain = 0.46f, decay = 40f)
            }
            CameraSoundStyle.INSTANT_SNAP -> scope.launch {
                playBurstNow(durationMs = 30, baseFreq = 1920f, noiseMix = 0.38f, gain = 0.44f, decay = 72f)
                Thread.sleep(16)
                playFilteredBurst(durationMs = 76, centerFreq = 1480f, resonance = 0.52f, gain = 0.52f, decay = 44f)
            }
            CameraSoundStyle.POLAROID_SX70 -> scope.launch {
                // Classic iconic snappy pop + micro motor chirp
                playBurstNow(durationMs = 44, baseFreq = 1420f, noiseMix = 0.58f, gain = 0.56f, decay = 52f)
                playBurstNow(durationMs = 28, baseFreq = 320f, noiseMix = 0.30f, gain = 0.30f, decay = 64f)
                Thread.sleep(48)
                playMotorHum(durationMs = 240, baseHz = 185f, gain = 0.16f)
            }
            CameraSoundStyle.HASSELBLAD_MF -> scope.launch {
                // Deep medium-format mirror box thump + brass leaf blade snap + auxiliary baffle settle
                playMixedBuffer(durationMs = 195, sampleRate = 44100) { mix, sr ->
                    addTonePulse(mix, sr, startMs = 0f, durMs = 48f, freq = 142f, harm2 = 0.35f, decay = 52f, gain = 0.52f)
                    addFilteredNoise(mix, sr, startMs = 6f, durMs = 52f, centerHz = 780f, resonance = 0.48f, decay = 48f, gain = 0.48f)
                    addFilteredNoise(mix, sr, startMs = 22f, durMs = 28f, centerHz = 2850f, resonance = 0.72f, decay = 88f, gain = 0.34f)
                    addTonePulse(mix, sr, startMs = 92f, durMs = 64f, freq = 186f, harm2 = 0.25f, decay = 40f, gain = 0.42f)
                    addFilteredNoise(mix, sr, startMs = 94f, durMs = 62f, centerHz = 520f, resonance = 0.38f, decay = 44f, gain = 0.34f)
                }
            }
            CameraSoundStyle.LEICA_LEAF -> scope.launch {
                // Whisper-quiet precision metallic leaf shutter
                playFilteredBurst(durationMs = 24, centerFreq = 2650f, resonance = 0.72f, gain = 0.32f, decay = 95f)
                Thread.sleep(10)
                playFilteredBurst(durationMs = 20, centerFreq = 1850f, resonance = 0.65f, gain = 0.24f, decay = 110f)
            }
            CameraSoundStyle.MODERN_MIRRORLESS -> scope.launch {
                // Tight dual-curtain mechanical-electronic snap with crisp metallic transient
                playMixedBuffer(durationMs = 110, sampleRate = 44100) { mix, sr ->
                    addFilteredNoise(mix, sr, startMs = 0f, durMs = 22f, centerHz = 3150f, resonance = 0.68f, decay = 115f, gain = 0.42f)
                    addTonePulse(mix, sr, startMs = 0f, durMs = 18f, freq = 620f, harm2 = 0.15f, decay = 130f, gain = 0.24f)
                    addFilteredNoise(mix, sr, startMs = 28f, durMs = 26f, centerHz = 2180f, resonance = 0.62f, decay = 98f, gain = 0.38f)
                    addTonePulse(mix, sr, startMs = 28f, durMs = 20f, freq = 440f, harm2 = 0.15f, decay = 120f, gain = 0.20f)
                }
            }
            CameraSoundStyle.RANGEFINDER -> scope.launch {
                playBurstNow(durationMs = 32, baseFreq = 2250f, noiseMix = 0.28f, gain = 0.40f, decay = 74f)
                Thread.sleep(14)
                playBurstNow(durationMs = 18, baseFreq = 1100f, noiseMix = 0.35f, gain = 0.20f, decay = 90f)
            }
            CameraSoundStyle.PRO_BURST -> scope.launch {
                // Rapid 3-shot high-speed pro sports shutter burst (~100ms intervals)
                playMixedBuffer(durationMs = 310, sampleRate = 44100) { mix, sr ->
                    listOf(0f, 95f, 190f).forEachIndexed { idx, offset ->
                        val g = 0.42f - idx * 0.02f
                        addFilteredNoise(mix, sr, startMs = offset, durMs = 24f, centerHz = 2400f, resonance = 0.58f, decay = 100f, gain = g)
                        addTonePulse(mix, sr, startMs = offset, durMs = 20f, freq = 480f, harm2 = 0.2f, decay = 110f, gain = 0.26f)
                        addFilteredNoise(mix, sr, startMs = offset + 32f, durMs = 20f, centerHz = 1650f, resonance = 0.50f, decay = 105f, gain = g * 0.72f)
                    }
                }
            }
            CameraSoundStyle.ROLLEIFLEX_TLR -> scope.launch {
                // Silky Compur leaf shutter + tiny clockwork escapement whir
                playMixedBuffer(durationMs = 160, sampleRate = 44100) { mix, sr ->
                    addFilteredNoise(mix, sr, startMs = 0f, durMs = 18f, centerHz = 2900f, resonance = 0.76f, decay = 120f, gain = 0.28f)
                    addRatchetSegment(mix, sr, startMs = 12f, durMs = 58f, rateHz = 62f, toneHz = 1950f, gain = 0.16f)
                    addFilteredNoise(mix, sr, startMs = 74f, durMs = 24f, centerHz = 2100f, resonance = 0.70f, decay = 95f, gain = 0.26f)
                }
            }
            CameraSoundStyle.FOCAL_1000 -> scope.launch {
                // Razor-sharp titanium focal-plane curtain snap + spring cocking zip
                playMixedBuffer(durationMs = 140, sampleRate = 44100) { mix, sr ->
                    addFilteredNoise(mix, sr, startMs = 0f, durMs = 16f, centerHz = 3600f, resonance = 0.74f, decay = 140f, gain = 0.48f)
                    addFilteredNoise(mix, sr, startMs = 12f, durMs = 26f, centerHz = 1420f, resonance = 0.52f, decay = 85f, gain = 0.44f)
                    addTonePulse(mix, sr, startMs = 10f, durMs = 24f, freq = 290f, harm2 = 0.30f, decay = 90f, gain = 0.32f)
                    addSweepSegment(mix, sr, startMs = 52f, durMs = 55f, startHz = 950f, endHz = 2450f, gain = 0.14f)
                }
            }
            CameraSoundStyle.STUDIO_GLASS -> scope.launch {
                // Clean damped optical actuator click + subtle acoustic chime air-puff
                playMixedBuffer(durationMs = 115, sampleRate = 44100) { mix, sr ->
                    addTonePulse(mix, sr, startMs = 0f, durMs = 34f, freq = 1320f, harm2 = 0.22f, decay = 78f, gain = 0.26f)
                    addTonePulse(mix, sr, startMs = 8f, durMs = 36f, freq = 1760f, harm2 = 0.12f, decay = 74f, gain = 0.18f)
                    addFilteredNoise(mix, sr, startMs = 0f, durMs = 24f, centerHz = 2600f, resonance = 0.55f, decay = 110f, gain = 0.24f)
                }
            }
            CameraSoundStyle.CINEMA_GATE -> scope.launch {
                playRatchetNow(durationMs = 145, rateHz = 24f, gain = 0.28f)
                playFilteredBurst(durationMs = 55, centerFreq = 920f, resonance = 0.5f, gain = 0.44f, decay = 48f)
            }
            CameraSoundStyle.SOFT_CLICK -> scope.launch {
                playBurstNow(durationMs = 38, baseFreq = 1320f, noiseMix = 0.20f, gain = 0.28f, decay = 64f)
            }
            CameraSoundStyle.FILM_ADVANCE -> scope.launch {
                playFilteredBurst(durationMs = 52, centerFreq = 1040f, resonance = 0.48f, gain = 0.44f, decay = 46f)
                Thread.sleep(48)
                playRatchetNow(durationMs = 310, rateHz = 26f, gain = 0.26f)
            }
            CameraSoundStyle.STUDIO_STROBE -> scope.launch {
                // Fast pop + subtle capacitor charge whine
                playBurstNow(durationMs = 38, baseFreq = 2800f, noiseMix = 0.42f, gain = 0.46f, decay = 68f)
                Thread.sleep(40)
                playSweepNow(startFreq = 1100f, endFreq = 3200f, durationMs = 260, gain = 0.08f)
            }
            CameraSoundStyle.TOY_CAM -> scope.launch {
                playBurstNow(durationMs = 50, baseFreq = 2580f, noiseMix = 0.22f, gain = 0.46f, decay = 56f)
                playToneNow(freq = 1520f, durationMs = 45, gain = 0.20f)
            }
            CameraSoundStyle.SHUTTER_BEEP -> scope.launch {
                playToneNow(freq = 1760f, durationMs = 60, gain = 0.22f)
                Thread.sleep(52)
                playToneNow(freq = 2217f, durationMs = 74, gain = 0.24f)
                Thread.sleep(28)
                playFilteredBurst(durationMs = 46, centerFreq = 1480f, resonance = 0.5f, gain = 0.40f, decay = 56f)
            }
            CameraSoundStyle.DIGITAL_SNAP -> scope.launch {
                // Crisp modern digital compact shutter chime + micro click
                playMixedBuffer(durationMs = 95, sampleRate = 44100) { mix, sr ->
                    addTonePulse(mix, sr, startMs = 0f, durMs = 34f, freq = 1980f, harm2 = 0.08f, decay = 78f, gain = 0.22f)
                    addFilteredNoise(mix, sr, startMs = 14f, durMs = 18f, centerHz = 3400f, resonance = 0.65f, decay = 135f, gain = 0.30f)
                    addTonePulse(mix, sr, startMs = 28f, durMs = 40f, freq = 2640f, harm2 = 0.05f, decay = 82f, gain = 0.18f)
                }
            }
            CameraSoundStyle.SONY_ALPHA -> scope.launch {
                // Ultra-fast flagship dual-curtain Alpha mechanical transient
                playMixedBuffer(durationMs = 105, sampleRate = 44100) { mix, sr ->
                    addFilteredNoise(mix, sr, startMs = 0f, durMs = 14f, centerHz = 3900f, resonance = 0.78f, decay = 155f, gain = 0.46f)
                    addTonePulse(mix, sr, startMs = 0f, durMs = 16f, freq = 760f, harm2 = 0.28f, decay = 140f, gain = 0.28f)
                    addFilteredNoise(mix, sr, startMs = 22f, durMs = 22f, centerHz = 2550f, resonance = 0.66f, decay = 115f, gain = 0.40f)
                    addTonePulse(mix, sr, startMs = 24f, durMs = 20f, freq = 510f, harm2 = 0.22f, decay = 125f, gain = 0.22f)
                }
            }
            CameraSoundStyle.CANON_EOS -> scope.launch {
                // Warm resonant EOS R mirrorless shutter double-thump
                playMixedBuffer(durationMs = 128, sampleRate = 44100) { mix, sr ->
                    addTonePulse(mix, sr, startMs = 0f, durMs = 30f, freq = 340f, harm2 = 0.30f, decay = 88f, gain = 0.38f)
                    addFilteredNoise(mix, sr, startMs = 4f, durMs = 28f, centerHz = 1850f, resonance = 0.56f, decay = 92f, gain = 0.44f)
                    addTonePulse(mix, sr, startMs = 38f, durMs = 34f, freq = 260f, harm2 = 0.24f, decay = 80f, gain = 0.32f)
                    addFilteredNoise(mix, sr, startMs = 40f, durMs = 32f, centerHz = 1320f, resonance = 0.50f, decay = 86f, gain = 0.36f)
                }
            }
            CameraSoundStyle.FUJI_X_SHUTTER -> scope.launch {
                // Silky precision Fuji leaf click + fine machined brass dial detent
                playMixedBuffer(durationMs = 98, sampleRate = 44100) { mix, sr ->
                    addFilteredNoise(mix, sr, startMs = 0f, durMs = 16f, centerHz = 2950f, resonance = 0.80f, decay = 135f, gain = 0.34f)
                    addTonePulse(mix, sr, startMs = 6f, durMs = 22f, freq = 1480f, harm2 = 0.14f, decay = 115f, gain = 0.18f)
                    addFilteredNoise(mix, sr, startMs = 24f, durMs = 18f, centerHz = 2200f, resonance = 0.74f, decay = 120f, gain = 0.28f)
                }
            }
            CameraSoundStyle.KODAK_ADVANCE -> scope.launch {
                // Warm vintage film snap followed by smooth mechanical thumb-wind lever
                playMixedBuffer(durationMs = 340, sampleRate = 44100) { mix, sr ->
                    addFilteredNoise(mix, sr, startMs = 0f, durMs = 36f, centerHz = 1180f, resonance = 0.50f, decay = 62f, gain = 0.48f)
                    addTonePulse(mix, sr, startMs = 0f, durMs = 28f, freq = 280f, harm2 = 0.34f, decay = 70f, gain = 0.32f)
                    addRatchetSegment(mix, sr, startMs = 74f, durMs = 220f, rateHz = 24f, toneHz = 1360f, gain = 0.20f)
                }
            }
            CameraSoundStyle.VIDEO_SLATE -> scope.launch {
                // Crisp dual-tone cinema clapper slate beep
                playMixedBuffer(durationMs = 145, sampleRate = 44100) { mix, sr ->
                    addTonePulse(mix, sr, startMs = 0f, durMs = 56f, freq = 1000f, harm2 = 0.08f, decay = 28f, gain = 0.26f)
                    addFilteredNoise(mix, sr, startMs = 66f, durMs = 26f, centerHz = 2200f, resonance = 0.60f, decay = 95f, gain = 0.38f)
                }
            }
            CameraSoundStyle.SILENT -> Unit
        }
    }

    fun playVideoTone(start: Boolean, silentOverride: Boolean = false) {
        if (silentOverride) return
        scope.launch {
            if (start) {
                playToneNow(freq = 880f, durationMs = 60, gain = 0.18f)
                Thread.sleep(48)
                playToneNow(freq = 1318f, durationMs = 80, gain = 0.20f)
            } else {
                playToneNow(freq = 1174f, durationMs = 60, gain = 0.18f)
                Thread.sleep(46)
                playToneNow(freq = 659f, durationMs = 95, gain = 0.18f)
            }
        }
    }

    fun playCountdownTick(finalTick: Boolean = false) {
        scope.launch {
            playToneNow(
                freq = if (finalTick) 1568f else 1046f,
                durationMs = if (finalTick) 85 else 42,
                gain = if (finalTick) 0.22f else 0.15f
            )
        }
    }

    fun playUiPop() {
        scope.launch {
            playSweepNow(startFreq = 480f, endFreq = 860f, durationMs = 38, gain = 0.10f)
        }
    }

    fun playPrintEjectWhir(enabled: Boolean, style: PrintSoundStyle = PrintSoundStyle.MOTOR_WHIR) {
        if (!enabled || style == PrintSoundStyle.SILENT || style == PrintSoundStyle.CHIME_ONLY) return
        scope.launch {
            when (style) {
                PrintSoundStyle.MOTOR_WHIR -> {
                    playMotorHum(durationMs = 2150, baseHz = 138f, gain = 0.24f)
                    playBurstNow(durationMs = 36, baseFreq = 1600f, noiseMix = 0.65f, gain = 0.20f, decay = 65f)
                }
                PrintSoundStyle.POLAROID_600 -> {
                    // Solenoid latch release + high-torque DC gear train + rubber roller feed + frog-tongue snap
                    playMixedBuffer(durationMs = 2100, sampleRate = 22050) { mix, sr ->
                        addFilteredNoise(mix, sr, startMs = 0f, durMs = 42f, centerHz = 1850f, resonance = 0.55f, decay = 68f, gain = 0.34f)
                        addMotorSegment(mix, sr, startMs = 30f, durMs = 1750f, baseHz = 162f, endHz = 188f, flutterHz = 24f, gain = 0.28f)
                        addPaperSegment(mix, sr, startMs = 260f, durMs = 1520f, gain = 0.24f)
                        addFilteredNoise(mix, sr, startMs = 1780f, durMs = 65f, centerHz = 2450f, resonance = 0.62f, decay = 58f, gain = 0.38f)
                    }
                }
                PrintSoundStyle.INSTAX_WHIR -> {
                    playMotorHum(durationMs = 2250, baseHz = 210f, gain = 0.21f)
                    playPaperSlide(durationMs = 420, gain = 0.26f)
                }
                PrintSoundStyle.PRO_INKJET -> {
                    // Stepper micro-advance + 3 bidirectional printhead carriage passes + suction settle
                    playMixedBuffer(durationMs = 2250, sampleRate = 22050) { mix, sr ->
                        addRatchetSegment(mix, sr, startMs = 0f, durMs = 180f, rateHz = 44f, toneHz = 960f, gain = 0.16f)
                        listOf(220f, 820f, 1420f).forEachIndexed { i, t ->
                            val low = if (i % 2 == 0) 420f else 680f
                            val high = if (i % 2 == 0) 760f else 440f
                            addSweepSegment(mix, sr, startMs = t, durMs = 420f, startHz = low, endHz = high, gain = 0.18f)
                            addPaperSegment(mix, sr, startMs = t + 40f, durMs = 360f, gain = 0.18f)
                            addRatchetSegment(mix, sr, startMs = t + 440f, durMs = 120f, rateHz = 36f, toneHz = 840f, gain = 0.14f)
                        }
                        addPaperSegment(mix, sr, startMs = 1880f, durMs = 310f, gain = 0.24f)
                    }
                }
                PrintSoundStyle.DARKROOM_LAB -> {
                    // Heavy analog timer relay clack + liquid tray wash + subtle synchronous timer tick
                    playMixedBuffer(durationMs = 2000, sampleRate = 22050) { mix, sr ->
                        addTonePulse(mix, sr, startMs = 0f, durMs = 36f, freq = 240f, harm2 = 0.35f, decay = 70f, gain = 0.38f)
                        addFilteredNoise(mix, sr, startMs = 0f, durMs = 30f, centerHz = 1480f, resonance = 0.55f, decay = 80f, gain = 0.30f)
                        addPaperSegment(mix, sr, startMs = 90f, durMs = 1750f, gain = 0.22f)
                        addRatchetSegment(mix, sr, startMs = 150f, durMs = 1650f, rateHz = 4f, toneHz = 1120f, gain = 0.14f)
                        addTonePulse(mix, sr, startMs = 1840f, durMs = 42f, freq = 210f, harm2 = 0.3f, decay = 65f, gain = 0.32f)
                    }
                }
                PrintSoundStyle.LAB_CASSETTE -> {
                    // Precision dual-roller cassette feed + crisp sheet shear cutter zip
                    playMixedBuffer(durationMs = 2050, sampleRate = 22050) { mix, sr ->
                        addMotorSegment(mix, sr, startMs = 0f, durMs = 1450f, baseHz = 124f, endHz = 148f, flutterHz = 18f, gain = 0.24f)
                        addPaperSegment(mix, sr, startMs = 200f, durMs = 1250f, gain = 0.22f)
                        addSweepSegment(mix, sr, startMs = 1480f, durMs = 160f, startHz = 1100f, endHz = 2900f, gain = 0.20f)
                        addFilteredNoise(mix, sr, startMs = 1640f, durMs = 45f, centerHz = 2600f, resonance = 0.65f, decay = 72f, gain = 0.32f)
                        addPaperSegment(mix, sr, startMs = 1700f, durMs = 320f, gain = 0.24f)
                    }
                }
                PrintSoundStyle.POCKET_WHIR -> {
                    // Compact high-RPM mini gearbox spin + bouncy spring latch release
                    playMixedBuffer(durationMs = 1750, sampleRate = 22050) { mix, sr ->
                        addMotorSegment(mix, sr, startMs = 0f, durMs = 1480f, baseHz = 285f, endHz = 340f, flutterHz = 32f, gain = 0.22f)
                        addPaperSegment(mix, sr, startMs = 140f, durMs = 1320f, gain = 0.20f)
                        addTonePulse(mix, sr, startMs = 1510f, durMs = 45f, freq = 920f, harm2 = 0.25f, decay = 65f, gain = 0.26f)
                    }
                }
                PrintSoundStyle.THERMAL_ROLL -> {
                    playRatchetNow(durationMs = 1950, rateHz = 36f, gain = 0.16f)
                    playBurstNow(durationMs = 60, baseFreq = 2400f, noiseMix = 0.85f, gain = 0.22f, decay = 48f)
                }
                PrintSoundStyle.SOFT_SLIDE -> playPaperSlide(durationMs = 1850, gain = 0.34f)
                PrintSoundStyle.VINTAGE_SLIDE -> {
                    playPaperSlide(durationMs = 1200, gain = 0.30f)
                    playFilteredBurst(durationMs = 42, centerFreq = 1800f, resonance = 0.6f, gain = 0.22f, decay = 70f)
                    playPaperSlide(durationMs = 680, gain = 0.26f)
                }
                PrintSoundStyle.RETRO_TICK -> playRatchetNow(durationMs = 1980, rateHz = 14f, gain = 0.24f)
                PrintSoundStyle.ACOUSTIC_CHIME -> playPaperSlide(durationMs = 1350, gain = 0.22f)
                else -> Unit
            }
        }
    }

    fun playPrintReadyChime(enabled: Boolean, style: PrintSoundStyle = PrintSoundStyle.MOTOR_WHIR) {
        if (!enabled || style == PrintSoundStyle.SILENT) return
        scope.launch {
            when (style) {
                PrintSoundStyle.DARKROOM_LAB -> {
                    // Authentic darkroom timer bell ding
                    playMixedBuffer(durationMs = 680, sampleRate = 22050) { mix, sr ->
                        addTonePulse(mix, sr, startMs = 0f, durMs = 620f, freq = 1975.5f, harm2 = 0.32f, decay = 5.5f, gain = 0.24f)
                        addTonePulse(mix, sr, startMs = 0f, durMs = 420f, freq = 3951f, harm2 = 0.10f, decay = 9.0f, gain = 0.10f)
                    }
                }
                PrintSoundStyle.ACOUSTIC_CHIME -> {
                    // Warm 4-note major-9th studio chord chime (E5 - B5 - F#6 - G#6)
                    playMixedBuffer(durationMs = 760, sampleRate = 22050) { mix, sr ->
                        addTonePulse(mix, sr, startMs = 0f, durMs = 420f, freq = 659.25f, harm2 = 0.20f, decay = 7f, gain = 0.16f)
                        addTonePulse(mix, sr, startMs = 65f, durMs = 440f, freq = 987.77f, harm2 = 0.18f, decay = 7f, gain = 0.16f)
                        addTonePulse(mix, sr, startMs = 130f, durMs = 480f, freq = 1479.98f, harm2 = 0.14f, decay = 6.5f, gain = 0.15f)
                        addTonePulse(mix, sr, startMs = 195f, durMs = 540f, freq = 1661.22f, harm2 = 0.12f, decay = 6f, gain = 0.16f)
                    }
                }
                else -> {
                    // Warm studio major triad arpeggio chime
                    playToneNow(freq = 659.25f, durationMs = 140, gain = 0.17f) // E5
                    Thread.sleep(58)
                    playToneNow(freq = 880.00f, durationMs = 155, gain = 0.19f) // A5
                    Thread.sleep(62)
                    playToneNow(freq = 1318.51f, durationMs = 260, gain = 0.22f) // E6
                }
            }
        }
    }

    fun release() {
        runCatching {
            systemSound?.release()
            systemSound = null
        }
    }

    private fun playMixedBuffer(
        durationMs: Int,
        sampleRate: Int,
        build: (mix: FloatArray, sampleRate: Int) -> Unit
    ) {
        runCatching {
            val count = ((sampleRate * durationMs) / 1000).coerceAtLeast(1)
            val mix = FloatArray(count)
            build(mix, sampleRate)
            val out = ShortArray(count) { i ->
                // Smooth soft saturation preventing clipping while keeping transients punchy
                val v = mix[i]
                val limited = v / (1f + kotlin.math.abs(v) * 0.35f)
                (limited.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(out, sampleRate)
        }
    }

    private fun addTonePulse(
        mix: FloatArray,
        sr: Int,
        startMs: Float,
        durMs: Float,
        freq: Float,
        harm2: Float,
        decay: Float,
        gain: Float
    ) {
        val s0 = ((startMs / 1000f) * sr).toInt().coerceIn(0, mix.size)
        val len = ((durMs / 1000f) * sr).toInt().coerceAtLeast(1)
        val s1 = (s0 + len).coerceAtMost(mix.size)
        for (i in s0 until s1) {
            val t = (i - s0).toFloat() / sr
            val atk = (t / 0.003f).coerceIn(0f, 1f)
            val env = exp(-t * decay) * atk
            val wave = sin(2f * PI.toFloat() * freq * t) + harm2 * sin(2f * PI.toFloat() * freq * 2f * t)
            mix[i] += wave * env * gain
        }
    }

    private fun addFilteredNoise(
        mix: FloatArray,
        sr: Int,
        startMs: Float,
        durMs: Float,
        centerHz: Float,
        resonance: Float,
        decay: Float,
        gain: Float
    ) {
        val s0 = ((startMs / 1000f) * sr).toInt().coerceIn(0, mix.size)
        val len = ((durMs / 1000f) * sr).toInt().coerceAtLeast(1)
        val s1 = (s0 + len).coerceAtMost(mix.size)
        val rng = Random(System.nanoTime() + s0)
        var low = 0f
        var band = 0f
        val f = (2f * sin(PI.toFloat() * centerHz / sr)).coerceIn(0.02f, 0.92f)
        val q = (1f - resonance * 0.72f).coerceIn(0.16f, 0.9f)
        for (i in s0 until s1) {
            val t = (i - s0).toFloat() / sr
            val atk = (t / 0.0015f).coerceIn(0f, 1f)
            val env = exp(-t * decay) * atk
            val input = rng.nextFloat() * 2f - 1f
            low += f * band
            val high = input - low - q * band
            band += f * high
            mix[i] += band * env * gain * 1.55f
        }
    }

    private fun addSweepSegment(
        mix: FloatArray,
        sr: Int,
        startMs: Float,
        durMs: Float,
        startHz: Float,
        endHz: Float,
        gain: Float
    ) {
        val s0 = ((startMs / 1000f) * sr).toInt().coerceIn(0, mix.size)
        val len = ((durMs / 1000f) * sr).toInt().coerceAtLeast(1)
        val s1 = (s0 + len).coerceAtMost(mix.size)
        var phase = 0f
        for (i in s0 until s1) {
            val prog = (i - s0).toFloat() / len
            val freq = startHz + (endHz - startHz) * prog
            phase += 2f * PI.toFloat() * freq / sr
            val fadeIn = (prog / 0.08f).coerceIn(0f, 1f)
            val fadeOut = ((1f - prog) / 0.12f).coerceIn(0f, 1f)
            mix[i] += sin(phase) * fadeIn * fadeOut * gain
        }
    }

    private fun addRatchetSegment(
        mix: FloatArray,
        sr: Int,
        startMs: Float,
        durMs: Float,
        rateHz: Float,
        toneHz: Float,
        gain: Float
    ) {
        val s0 = ((startMs / 1000f) * sr).toInt().coerceIn(0, mix.size)
        val len = ((durMs / 1000f) * sr).toInt().coerceAtLeast(1)
        val s1 = (s0 + len).coerceAtMost(mix.size)
        val period = (sr / rateHz).toInt().coerceAtLeast(1)
        val rng = Random(31 + s0)
        for (i in s0 until s1) {
            val inPeriod = (i - s0) % period
            val pt = inPeriod.toFloat() / sr
            val click = exp(-pt * 210f)
            val noise = rng.nextFloat() * 2f - 1f
            val tone = sin(2f * PI.toFloat() * toneHz * pt)
            mix[i] += (tone * 0.48f + noise * 0.52f) * click * gain
        }
    }

    private fun addMotorSegment(
        mix: FloatArray,
        sr: Int,
        startMs: Float,
        durMs: Float,
        baseHz: Float,
        endHz: Float,
        flutterHz: Float,
        gain: Float
    ) {
        val s0 = ((startMs / 1000f) * sr).toInt().coerceIn(0, mix.size)
        val len = ((durMs / 1000f) * sr).toInt().coerceAtLeast(1)
        val s1 = (s0 + len).coerceAtMost(mix.size)
        val rng = Random(91 + s0)
        var phase = 0f
        for (i in s0 until s1) {
            val t = (i - s0).toFloat() / sr
            val prog = (i - s0).toFloat() / len
            val fadeIn = (prog / 0.08f).coerceIn(0f, 1f)
            val fadeOut = ((1f - prog) / 0.14f).coerceIn(0f, 1f)
            val f = baseHz + (endHz - baseHz) * prog
            phase += 2f * PI.toFloat() * f / sr
            val pulse = 0.76f + 0.24f * sin(2f * PI.toFloat() * flutterHz * t)
            val hum = sin(phase) * 0.52f + sin(phase * 2f) * 0.22f + sin(phase * 3f) * 0.09f
            val brush = (rng.nextFloat() * 2f - 1f) * 0.18f
            mix[i] += (hum + brush) * pulse * fadeIn * fadeOut * gain
        }
    }

    private fun addPaperSegment(
        mix: FloatArray,
        sr: Int,
        startMs: Float,
        durMs: Float,
        gain: Float
    ) {
        val s0 = ((startMs / 1000f) * sr).toInt().coerceIn(0, mix.size)
        val len = ((durMs / 1000f) * sr).toInt().coerceAtLeast(1)
        val s1 = (s0 + len).coerceAtMost(mix.size)
        val rng = Random(42 + s0)
        var last = 0f
        for (i in s0 until s1) {
            val prog = (i - s0).toFloat() / len
            val fadeIn = (prog / 0.10f).coerceIn(0f, 1f)
            val fadeOut = ((1f - prog) / 0.18f).coerceIn(0f, 1f)
            val white = rng.nextFloat() * 2f - 1f
            val swish = (white - last * 0.68f) * 0.42f
            last = white
            mix[i] += swish * fadeIn * fadeOut * gain
        }
    }

    private fun playBurstNow(durationMs: Int, baseFreq: Float, noiseMix: Float, gain: Float, decay: Float) {
        runCatching {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            val rng = Random(System.nanoTime())
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * decay)
                val tone = sin(2f * PI.toFloat() * baseFreq * t)
                val noise = rng.nextFloat() * 2f - 1f
                val sample = ((tone * (1f - noiseMix) + noise * noiseMix) * env * gain).coerceIn(-1f, 1f)
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(buffer, sampleRate)
        }
    }

    private fun playFilteredBurst(durationMs: Int, centerFreq: Float, resonance: Float, gain: Float, decay: Float) {
        runCatching {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            val rng = Random(System.nanoTime())
            var low = 0f
            var band = 0f
            val f = (2f * sin(PI.toFloat() * centerFreq / sampleRate)).coerceIn(0.02f, 0.9f)
            val q = (1f - resonance * 0.72f).coerceIn(0.18f, 0.9f)
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * decay)
                val input = rng.nextFloat() * 2f - 1f
                low += f * band
                val high = input - low - q * band
                band += f * high
                val sample = (band * env * gain * 1.6f).coerceIn(-1f, 1f)
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(buffer, sampleRate)
        }
    }

    private fun playMotorHum(durationMs: Int, baseHz: Float = 145f, gain: Float = 0.22f) {
        runCatching {
            val sampleRate = 16000
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            val rng = Random(77)
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val totalSec = durationMs / 1000f
                val fadeIn = (t / 0.14f).coerceIn(0f, 1f)
                val fadeOut = ((totalSec - t) / 0.22f).coerceIn(0f, 1f)
                val pitchRamp = 0.92f + 0.10f * (t / totalSec).coerceIn(0f, 1f)
                val f = baseHz * pitchRamp
                val pulse = 0.74f + 0.26f * sin(2f * PI.toFloat() * 20f * t)
                val hum = sin(2f * PI.toFloat() * f * t) * 0.50f +
                    sin(2f * PI.toFloat() * f * 2f * t) * 0.22f +
                    sin(2f * PI.toFloat() * f * 3f * t) * 0.08f
                val rasp = (rng.nextFloat() * 2f - 1f) * 0.24f
                val sample = ((hum + rasp) * pulse * fadeIn * fadeOut * gain).coerceIn(-1f, 1f)
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(buffer, sampleRate)
        }
    }

    private fun playPaperSlide(durationMs: Int, gain: Float = 0.36f) {
        runCatching {
            val sampleRate = 16000
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            val rng = Random(42)
            var last = 0f
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val fadeIn = (t / 0.14f).coerceIn(0f, 1f)
                val fadeOut = ((durationMs / 1000f - t) / 0.28f).coerceIn(0f, 1f)
                val white = rng.nextFloat() * 2f - 1f
                val swish = (white - last * 0.68f) * 0.38f
                last = white
                val sample = (swish * fadeIn * fadeOut * gain).coerceIn(-1f, 1f)
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(buffer, sampleRate)
        }
    }

    private fun playRatchetNow(durationMs: Int, rateHz: Float, gain: Float) {
        runCatching {
            val sampleRate = 16000
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            val rng = Random(19)
            val periodSamples = (sampleRate / rateHz).toInt().coerceAtLeast(1)
            for (i in 0 until count) {
                val inPeriod = i % periodSamples
                val pt = inPeriod.toFloat() / sampleRate
                val click = exp(-pt * 220f)
                val noise = rng.nextFloat() * 2f - 1f
                val tone = sin(2f * PI.toFloat() * 720f * pt)
                val sample = ((tone * 0.45f + noise * 0.55f) * click * gain).coerceIn(-1f, 1f)
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(buffer, sampleRate)
        }
    }

    private fun playToneNow(freq: Float, durationMs: Int, gain: Float) {
        runCatching {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val attack = (t / 0.008f).coerceIn(0f, 1f)
                val env = exp(-t * 11f) * attack
                val body = sin(2f * PI.toFloat() * freq * t) + 0.18f * sin(2f * PI.toFloat() * freq * 2f * t)
                val sample = (body * env * gain).coerceIn(-1f, 1f)
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(buffer, sampleRate)
        }
    }

    private fun playSweepNow(startFreq: Float, endFreq: Float, durationMs: Int, gain: Float) {
        runCatching {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            var phase = 0f
            for (i in 0 until count) {
                val prog = i.toFloat() / count
                val freq = startFreq + (endFreq - startFreq) * prog
                phase += 2f * PI.toFloat() * freq / sampleRate
                val env = (1f - prog * 0.7f) * (i / 120f).coerceIn(0f, 1f)
                val sample = (sin(phase) * env * gain).coerceIn(-1f, 1f)
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(buffer, sampleRate)
        }
    }

    private fun playPcm(samples: ShortArray, sampleRate: Int) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        Thread.sleep(((samples.size * 1000L) / sampleRate) + 40L)
        track.stop()
        track.release()
    }
}
