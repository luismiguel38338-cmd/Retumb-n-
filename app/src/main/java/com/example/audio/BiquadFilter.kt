package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Double-precision Transposed Direct Form II Biquad filter (RBJ Audio EQ Cookbook)
 * with smooth per-sample coefficient interpolation to eliminate clicks/pops when adjusting bands.
 */
class BiquadFilter(private val maxChannels: Int = 8) {

    @Volatile private var targetB0 = 1.0
    @Volatile private var targetB1 = 0.0
    @Volatile private var targetB2 = 0.0
    @Volatile private var targetA1 = 0.0
    @Volatile private var targetA2 = 0.0
    @Volatile private var targetBypass = true
    @Volatile private var smoothTransitions = true

    private var curB0 = 1.0
    private var curB1 = 0.0
    private var curB2 = 0.0
    private var curA1 = 0.0
    private var curA2 = 0.0

    private val z1 = DoubleArray(maxChannels)
    private val z2 = DoubleArray(maxChannels)

    fun reset() {
        z1.fill(0.0)
        z2.fill(0.0)
        curB0 = targetB0
        curB1 = targetB1
        curB2 = targetB2
        curA1 = targetA1
        curA2 = targetA2
    }

    fun setSmoothTransitions(smooth: Boolean) {
        smoothTransitions = smooth
    }

    fun configurePeaking(sampleRate: Int, centerFreqHz: Double, q: Double, gainDb: Double) {
        if (abs(gainDb) < 0.05 || sampleRate <= 0 || centerFreqHz >= sampleRate * 0.48) {
            targetB0 = 1.0
            targetB1 = 0.0
            targetB2 = 0.0
            targetA1 = 0.0
            targetA2 = 0.0
            targetBypass = true
            if (!smoothTransitions) snapCoefficients()
            return
        }

        val a = 10.0.pow(gainDb / 40.0)
        val omega = 2.0 * PI * centerFreqHz / sampleRate
        val sinW = sin(omega)
        val cosW = cos(omega)
        val alpha = sinW / (2.0 * q)

        val rawB0 = 1.0 + alpha * a
        val rawB1 = -2.0 * cosW
        val rawB2 = 1.0 - alpha * a
        val rawA0 = 1.0 + alpha / a
        val rawA1 = -2.0 * cosW
        val rawA2 = 1.0 - alpha / a

        val invA0 = 1.0 / rawA0
        targetB0 = rawB0 * invA0
        targetB1 = rawB1 * invA0
        targetB2 = rawB2 * invA0
        targetA1 = rawA1 * invA0
        targetA2 = rawA2 * invA0
        targetBypass = false
        if (!smoothTransitions) snapCoefficients()
    }

    fun configureLowShelf(sampleRate: Int, shelfFreqHz: Double, slope: Double, gainDb: Double) {
        if (abs(gainDb) < 0.05 || sampleRate <= 0) {
            targetB0 = 1.0
            targetB1 = 0.0
            targetB2 = 0.0
            targetA1 = 0.0
            targetA2 = 0.0
            targetBypass = true
            if (!smoothTransitions) snapCoefficients()
            return
        }

        val a = 10.0.pow(gainDb / 40.0)
        val omega = 2.0 * PI * shelfFreqHz / sampleRate
        val sinW = sin(omega)
        val cosW = cos(omega)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * (sinW / 2.0) * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)

        val rawB0 = a * ((a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha)
        val rawB1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW)
        val rawB2 = a * ((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha)
        val rawA0 = (a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha
        val rawA1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW)
        val rawA2 = (a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha

        val invA0 = 1.0 / rawA0
        targetB0 = rawB0 * invA0
        targetB1 = rawB1 * invA0
        targetB2 = rawB2 * invA0
        targetA1 = rawA1 * invA0
        targetA2 = rawA2 * invA0
        targetBypass = false
        if (!smoothTransitions) snapCoefficients()
    }

    /** Filtro High-Shelf RBJ para moldear brillos con suavidad (perilla Calidez). */
    fun configureHighShelf(sampleRate: Int, shelfFreqHz: Double, slope: Double, gainDb: Double) {
        if (abs(gainDb) < 0.05 || sampleRate <= 0 || shelfFreqHz >= sampleRate * 0.48) {
            targetB0 = 1.0
            targetB1 = 0.0
            targetB2 = 0.0
            targetA1 = 0.0
            targetA2 = 0.0
            targetBypass = true
            if (!smoothTransitions) snapCoefficients()
            return
        }

        val a = 10.0.pow(gainDb / 40.0)
        val omega = 2.0 * PI * shelfFreqHz / sampleRate
        val sinW = sin(omega)
        val cosW = cos(omega)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * (sinW / 2.0) * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)

        val rawB0 = a * ((a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha)
        val rawB1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW)
        val rawB2 = a * ((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha)
        val rawA0 = (a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha
        val rawA1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW)
        val rawA2 = (a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha

        val invA0 = 1.0 / rawA0
        targetB0 = rawB0 * invA0
        targetB1 = rawB1 * invA0
        targetB2 = rawB2 * invA0
        targetA1 = rawA1 * invA0
        targetA2 = rawA2 * invA0
        targetBypass = false
        if (!smoothTransitions) snapCoefficients()
    }

    /** Filtro pasa-banda RBJ de ganancia 0 dB en el pico para el Restaurador de bajos (Sweep + Wide). */
    fun configureBandPass(sampleRate: Int, centerFreqHz: Double, q: Double) {
        if (sampleRate <= 0 || centerFreqHz <= 5.0 || centerFreqHz >= sampleRate * 0.48) {
            targetB0 = 1.0
            targetB1 = 0.0
            targetB2 = 0.0
            targetA1 = 0.0
            targetA2 = 0.0
            targetBypass = true
            if (!smoothTransitions) snapCoefficients()
            return
        }

        val safeQ = q.coerceIn(0.35, 8.0)
        val omega = 2.0 * PI * centerFreqHz / sampleRate
        val sinW = sin(omega)
        val cosW = cos(omega)
        val alpha = sinW / (2.0 * safeQ)

        val rawB0 = alpha
        val rawB1 = 0.0
        val rawB2 = -alpha
        val rawA0 = 1.0 + alpha
        val rawA1 = -2.0 * cosW
        val rawA2 = 1.0 - alpha

        val invA0 = 1.0 / rawA0
        targetB0 = rawB0 * invA0
        targetB1 = rawB1 * invA0
        targetB2 = rawB2 * invA0
        targetA1 = rawA1 * invA0
        targetA2 = rawA2 * invA0
        targetBypass = false
        if (!smoothTransitions) snapCoefficients()
    }

    /** Filtro pasa-bajos RBJ para limpiar armónicos superiores del sintetizador sub-armónico. */
    fun configureLowPass(sampleRate: Int, cutoffFreqHz: Double, q: Double = 0.707) {
        if (sampleRate <= 0 || cutoffFreqHz <= 5.0 || cutoffFreqHz >= sampleRate * 0.48) {
            targetB0 = 1.0
            targetB1 = 0.0
            targetB2 = 0.0
            targetA1 = 0.0
            targetA2 = 0.0
            targetBypass = true
            if (!smoothTransitions) snapCoefficients()
            return
        }

        val safeQ = q.coerceIn(0.35, 4.0)
        val omega = 2.0 * PI * cutoffFreqHz / sampleRate
        val sinW = sin(omega)
        val cosW = cos(omega)
        val alpha = sinW / (2.0 * safeQ)

        val rawB0 = (1.0 - cosW) * 0.5
        val rawB1 = 1.0 - cosW
        val rawB2 = (1.0 - cosW) * 0.5
        val rawA0 = 1.0 + alpha
        val rawA1 = -2.0 * cosW
        val rawA2 = 1.0 - alpha

        val invA0 = 1.0 / rawA0
        targetB0 = rawB0 * invA0
        targetB1 = rawB1 * invA0
        targetB2 = rawB2 * invA0
        targetA1 = rawA1 * invA0
        targetA2 = rawA2 * invA0
        targetBypass = false
        if (!smoothTransitions) snapCoefficients()
    }

    private fun snapCoefficients() {
        curB0 = targetB0
        curB1 = targetB1
        curB2 = targetB2
        curA1 = targetA1
        curA2 = targetA2
    }

    fun stepRamp(channelZeroSample: Boolean, slewCoeff: Double = 0.002) {
        if (!channelZeroSample) return
        if (!smoothTransitions || slewCoeff >= 0.999) {
            snapCoefficients()
            return
        }
        val slew = slewCoeff.coerceIn(0.0002, 1.0)
        curB0 += (targetB0 - curB0) * slew
        curB1 += (targetB1 - curB1) * slew
        curB2 += (targetB2 - curB2) * slew
        curA1 += (targetA1 - curA1) * slew
        curA2 += (targetA2 - curA2) * slew
    }

    fun processSample(channel: Int, input: Double): Double {
        if (channel >= maxChannels) return input
        val convergedBypass = targetBypass &&
            abs(curB0 - 1.0) < 0.0005 &&
            abs(curB1) < 0.0005 &&
            abs(curB2) < 0.0005 &&
            abs(curA1) < 0.0005 &&
            abs(curA2) < 0.0005
        if (convergedBypass) return input

        val out = curB0 * input + z1[channel]
        z1[channel] = curB1 * input - curA1 * out + z2[channel]
        z2[channel] = curB2 * input - curA2 * out
        return out
    }
}
