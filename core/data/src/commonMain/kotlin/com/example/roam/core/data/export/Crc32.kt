package com.example.roam.core.data.export

/** Standard CRC-32 (as used by ZIP), returned as the raw 32-bit value in an Int. */
internal object Crc32 {
    private val table = IntArray(256) { n ->
        var c = n
        repeat(8) { c = if (c and 1 != 0) 0xEDB88320.toInt() xor (c ushr 1) else c ushr 1 }
        c
    }

    fun of(bytes: ByteArray): Int {
        var crc = -1
        for (b in bytes) crc = (crc ushr 8) xor table[(crc xor b.toInt()) and 0xFF]
        return crc.inv()
    }
}
