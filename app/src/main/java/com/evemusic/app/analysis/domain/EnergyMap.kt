package com.evemusic.app.analysis.domain

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/** The musical role of a stretch of a song, used to anticipate and fire the glow. */
enum class SectionKind { CALM, BUILD_UP, DROP, BREAKDOWN }

data class Section(val startMs: Long, val endMs: Long, val kind: SectionKind)

/**
 * The loudness profile of a whole song: one normalized level (0..1) per window,
 * plus the sections detected from it.
 */
class EnergyMap(
    val windowMs: Int,
    val levels: FloatArray,
    val sections: List<Section> = detectSections(levels, windowMs),
) {
    val durationMs: Long get() = levels.size.toLong() * windowMs

    /** Energy at [positionMs], linearly interpolated between windows. */
    fun levelAt(positionMs: Long): Float {
        if (levels.isEmpty()) return 0f
        val x = (positionMs.toFloat() / windowMs).coerceIn(0f, (levels.size - 1).toFloat())
        val i = x.toInt()
        val next = (i + 1).coerceAtMost(levels.size - 1)
        val t = x - i
        return levels[i] + (levels[next] - levels[i]) * t
    }

    fun sectionAt(positionMs: Long): Section? =
        sections.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs } ?: sections.lastOrNull()

    fun encode(): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(MAGIC)
            out.writeInt(windowMs)
            out.writeInt(levels.size)
            levels.forEach(out::writeFloat)
            out.writeInt(sections.size)
            sections.forEach {
                out.writeLong(it.startMs)
                out.writeLong(it.endMs)
                out.writeInt(it.kind.ordinal)
            }
        }
        return bytes.toByteArray()
    }

    companion object {
        private const val MAGIC = 0x45564531 // "EVE1"

        fun decode(bytes: ByteArray): EnergyMap = DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            require(input.readInt() == MAGIC) { "Not an energy map" }
            val windowMs = input.readInt()
            val levels = FloatArray(input.readInt()) { input.readFloat() }
            val sections = List(input.readInt()) {
                Section(input.readLong(), input.readLong(), SectionKind.entries[input.readInt()])
            }
            EnergyMap(windowMs, levels, sections)
        }
    }
}
