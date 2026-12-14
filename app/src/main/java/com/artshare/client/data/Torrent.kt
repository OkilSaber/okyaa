package com.okyaa.client.data

/** One file inside a torrent: its path segments (folders, then name) and size in bytes. */
data class TorrentFile(val path: List<String>, val length: Long) {
    val name: String get() = path.last()
    val folder: String get() = path.dropLast(1).joinToString("/")
}

data class TorrentInfo(
    val name: String,
    val files: List<TorrentFile>,
    val pieceLength: Long,
    val pieceCount: Int,
    val createdBy: String?,
    val creationDate: Long?,
    val comment: String?,
    val trackers: List<String>,
) {
    val totalSize: Long get() = files.sumOf { it.length }

    companion object {
        /** Reads the metadata of a .torrent file. Throws [IllegalArgumentException] if it is not one. */
        fun parse(bytes: ByteArray): TorrentInfo {
            val root = Bencode(bytes).decode() as? Map<*, *>
                ?: throw IllegalArgumentException("Pas un fichier .torrent")
            val info = root["info"] as? Map<*, *>
                ?: throw IllegalArgumentException("Section info absente")

            val name = info.str("name.utf-8") ?: info.str("name") ?: "Sans nom"
            val multi = info["files"] as? List<*>
            val files = if (multi != null) {
                multi.mapNotNull { f ->
                    val m = f as? Map<*, *> ?: return@mapNotNull null
                    // BEP 47 padding files are not real content.
                    if ((m.str("attr") ?: "").contains('p')) return@mapNotNull null
                    val path = (m["path.utf-8"] ?: m["path"]) as? List<*> ?: return@mapNotNull null
                    TorrentFile(path.mapNotNull { (it as? ByteArray)?.decodeToString() }, (m["length"] as? Long) ?: 0L)
                }
            } else {
                listOf(TorrentFile(listOf(name), (info["length"] as? Long) ?: 0L))
            }

            val trackers = buildList {
                root.str("announce")?.let(::add)
                (root["announce-list"] as? List<*>)?.forEach { tier ->
                    (tier as? List<*>)?.forEach { (it as? ByteArray)?.decodeToString()?.let(::add) }
                }
            }.distinct()

            return TorrentInfo(
                name = name,
                files = files.sortedBy { it.path.joinToString("/").lowercase() },
                pieceLength = (info["piece length"] as? Long) ?: 0L,
                pieceCount = ((info["pieces"] as? ByteArray)?.size ?: 0) / 20,
                createdBy = root.str("created by"),
                creationDate = root["creation date"] as? Long,
                comment = root.str("comment"),
                trackers = trackers,
            )
        }

        private fun Map<*, *>.str(key: String): String? = (this[key] as? ByteArray)?.decodeToString()
    }
}

/**
 * Minimal bencode decoder. Strings stay [ByteArray] (piece hashes are binary);
 * integers are [Long], lists are [List], dictionaries are [Map] keyed by [String].
 */
private class Bencode(private val data: ByteArray) {
    private var pos = 0

    fun decode(): Any = when (val c = data[pos].toInt().toChar()) {
        'i' -> {
            pos++
            val end = indexOf('e')
            String(data, pos, end - pos, Charsets.US_ASCII).toLong().also { pos = end + 1 }
        }
        'l' -> {
            pos++
            val list = mutableListOf<Any>()
            while (data[pos].toInt().toChar() != 'e') list += decode()
            pos++
            list
        }
        'd' -> {
            pos++
            val map = LinkedHashMap<String, Any>()
            while (data[pos].toInt().toChar() != 'e') {
                val key = (decode() as ByteArray).decodeToString()
                map[key] = decode()
            }
            pos++
            map
        }
        in '0'..'9' -> {
            val colon = indexOf(':')
            val len = String(data, pos, colon - pos, Charsets.US_ASCII).toInt()
            require(len >= 0 && colon + 1 + len <= data.size) { "Chaîne bencode tronquée" }
            data.copyOfRange(colon + 1, colon + 1 + len).also { pos = colon + 1 + len }
        }
        else -> throw IllegalArgumentException("Bencode invalide à l'octet $pos ('$c')")
    }

    private fun indexOf(ch: Char): Int {
        var i = pos
        while (i < data.size && data[i].toInt().toChar() != ch) i++
        require(i < data.size) { "Bencode tronqué" }
        return i
    }
}

/** 1536 -> "1,5 Kio" style sizes. */
fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes o"
    val units = listOf("Kio", "Mio", "Gio", "Tio")
    var v = bytes.toDouble()
    var i = -1
    while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
    return String.format(java.util.Locale.FRANCE, if (v >= 100) "%.0f %s" else "%.1f %s", v, units[i])
}
