package com.example.roam.core.data.export

import okio.BufferedSink

/**
 * Writes a portable ZIP archive with stored (uncompressed) entries to [sink]. Entries are added one
 * at a time, so only one file's bytes are held at once; photos are already compressed, so storing
 * them keeps the archive small without a Deflate implementation. Call [finish] once at the end.
 */
internal class ZipArchive(private val sink: BufferedSink) {
    private class Record(val nameBytes: ByteArray, val crc: Int, val size: Int, val offset: Long)

    private val records = mutableListOf<Record>()
    private var position = 0L

    /** Adds [bytes] under the archive path [name] (always forward slashes). */
    fun put(name: String, bytes: ByteArray) {
        val nameBytes = name.encodeToByteArray()
        val crc = Crc32.of(bytes)
        val offset = position
        writeLocalHeader(nameBytes, crc, bytes.size)
        sink.write(bytes)
        position += bytes.size
        records += Record(nameBytes, crc, bytes.size, offset)
    }

    /** Writes the central directory and end record. The sink is left open for the caller to close. */
    fun finish() {
        val directoryStart = position
        for (record in records) writeCentralHeader(record)
        val directorySize = position - directoryStart
        writeEndRecord(records.size, directorySize, directoryStart)
        sink.flush()
    }

    private fun writeLocalHeader(nameBytes: ByteArray, crc: Int, size: Int) {
        writeInt(0x04034b50)
        writeShort(20) // version needed
        writeShort(0)  // flags
        writeShort(0)  // method: stored
        writeShort(0); writeShort(0) // mod time/date
        writeInt(crc)
        writeInt(size) // compressed
        writeInt(size) // uncompressed
        writeShort(nameBytes.size)
        writeShort(0)  // extra length
        writeBytes(nameBytes)
    }

    private fun writeCentralHeader(record: Record) {
        writeInt(0x02014b50)
        writeShort(20); writeShort(20) // version made by / needed
        writeShort(0); writeShort(0)   // flags / method
        writeShort(0); writeShort(0)   // mod time/date
        writeInt(record.crc)
        writeInt(record.size); writeInt(record.size)
        writeShort(record.nameBytes.size)
        writeShort(0); writeShort(0)   // extra / comment length
        writeShort(0)                  // disk number start
        writeShort(0)                  // internal attributes
        writeInt(0)                    // external attributes
        writeInt(record.offset.toInt())
        writeBytes(record.nameBytes)
    }

    private fun writeEndRecord(count: Int, directorySize: Long, directoryStart: Long) {
        writeInt(0x06054b50)
        writeShort(0); writeShort(0)   // disk numbers
        writeShort(count); writeShort(count)
        writeInt(directorySize.toInt())
        writeInt(directoryStart.toInt())
        writeShort(0)                  // comment length
    }

    private fun writeInt(value: Int) {
        sink.writeIntLe(value); position += 4
    }

    private fun writeShort(value: Int) {
        sink.writeShortLe(value); position += 2
    }

    private fun writeBytes(bytes: ByteArray) {
        sink.write(bytes); position += bytes.size
    }
}
