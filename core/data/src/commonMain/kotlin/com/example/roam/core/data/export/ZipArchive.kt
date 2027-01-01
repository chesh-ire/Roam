package com.example.roam.core.data.export

import okio.BufferedSink

/**
 * Writes a portable ZIP archive with stored (uncompressed) entries to [sink]. Entries are added one
 * at a time, so only one file's bytes are held at once; photos are already compressed, so storing
 * them keeps the archive small without a Deflate implementation. Call [finish] once at the end.
 *
 * ZIP64 records are added only when the archive outgrows the classic format (65,534 files or 4 GB),
 * whose narrower fields would otherwise wrap around and make the archive unreadable.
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
        val zip64 = record.offset >= MAX_INT_FIELD
        val version = if (zip64) ZIP64_VERSION else 20
        writeInt(0x02014b50)
        writeShort(version); writeShort(version) // version made by / needed
        writeShort(0); writeShort(0)   // flags / method
        writeShort(0); writeShort(0)   // mod time/date
        writeInt(record.crc)
        writeInt(record.size); writeInt(record.size)
        writeShort(record.nameBytes.size)
        writeShort(if (zip64) 12 else 0); writeShort(0) // extra / comment length
        writeShort(0)                  // disk number start
        writeShort(0)                  // internal attributes
        writeInt(0)                    // external attributes
        writeInt(if (zip64) -1 else record.offset.toInt())
        writeBytes(record.nameBytes)
        if (zip64) {
            writeShort(0x0001); writeShort(8) // ZIP64 extra field: the real offset
            writeLong(record.offset)
        }
    }

    private fun writeEndRecord(count: Int, directorySize: Long, directoryStart: Long) {
        val zip64 = count >= MAX_SHORT_FIELD || directorySize >= MAX_INT_FIELD || directoryStart >= MAX_INT_FIELD
        if (zip64) writeZip64EndRecord(count, directorySize, directoryStart)
        writeInt(0x06054b50)
        writeShort(0); writeShort(0)   // disk numbers
        // All ones means "see the ZIP64 record".
        repeat(2) { writeShort(if (zip64) MAX_SHORT_FIELD else count) }
        writeInt(if (zip64) -1 else directorySize.toInt())
        writeInt(if (zip64) -1 else directoryStart.toInt())
        writeShort(0)                  // comment length
    }

    private fun writeZip64EndRecord(count: Int, directorySize: Long, directoryStart: Long) {
        val recordStart = position
        writeInt(0x06064b50)
        writeLong(44)                  // size of the rest of this record
        writeShort(ZIP64_VERSION); writeShort(ZIP64_VERSION) // version made by / needed
        writeInt(0); writeInt(0)       // disk numbers
        writeLong(count.toLong()); writeLong(count.toLong())
        writeLong(directorySize)
        writeLong(directoryStart)

        writeInt(0x07064b50)           // locator
        writeInt(0)                    // disk number
        writeLong(recordStart)
        writeInt(1)                    // number of disks
    }

    private fun writeLong(value: Long) {
        sink.writeLongLe(value); position += 8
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

    private companion object {
        const val MAX_SHORT_FIELD = 0xFFFF
        const val MAX_INT_FIELD = 0xFFFFFFFFL
        const val ZIP64_VERSION = 45
    }
}
