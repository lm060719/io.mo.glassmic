package io.mo.glassmic.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder

internal object StereoPcm16 {
    /** Expand the mono samples written at offset zero backwards to avoid overwriting input. */
    fun expandMono(buffer: ByteBuffer) {
        val bytes = buffer.position()
        buffer.limit(bytes * 2)
        for (i in bytes - 2 downTo 0 step 2) {
            val sample = buffer.getShort(i)
            buffer.putShort(i * 2, sample)
            buffer.putShort(i * 2 + 2, sample)
        }
        buffer.position(bytes * 2)
    }

    fun resample(input: ByteArray, speed: Float): ByteArray {
        val frames = input.size / 4
        if (frames == 0 || speed == 1f) return input
        val src = ByteBuffer.wrap(input).order(ByteOrder.LITTLE_ENDIAN)
        val count = (frames / speed).toInt().coerceAtLeast(1)
        val out = ByteBuffer.allocate(count * 4).order(ByteOrder.LITTLE_ENDIAN)
        repeat(count) { frame ->
            val position = frame * speed
            val first = position.toInt().coerceAtMost(frames - 1)
            val next = minOf(first + 1, frames - 1)
            for (offset in 0..2 step 2) {
                val a = src.getShort(first * 4 + offset)
                val b = src.getShort(next * 4 + offset)
                out.putShort((a + (b - a) * (position - first)).toInt().toShort())
            }
        }
        return out.array()
    }
}
