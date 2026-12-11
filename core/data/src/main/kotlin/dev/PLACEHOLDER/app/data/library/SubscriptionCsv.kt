package dev.PLACEHOLDER.app.data.library

internal val channelIdPattern = Regex("UC[A-Za-z0-9_-]{22}")

internal fun parseSubscriptionCsv(csv: String): Map<String, String> {
    val channels = linkedMapOf<String, String>()
    val rows = csvRows(csv.removePrefix("\uFEFF"))
    for (row in rows.drop(1)) {
        val id = row.firstOrNull()?.trim() ?: continue
        if (!channelIdPattern.matches(id) || row.size != 3) continue
        channels.putIfAbsent(id, row[2].trim().take(200).ifBlank { id })
        require(channels.size <= 5_000) { "Dosya 5.000 kanal sınırını aşıyor." }
    }
    require(channels.isNotEmpty()) { "Dosyada geçerli abonelik kaydı bulunamadı." }
    return channels
}

private fun csvRows(csv: String): Sequence<List<String>> = sequence {
    val row = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var index = 0
    while (index < csv.length) {
        val char = csv[index++]
        when {
            char == '"' && quoted && csv.getOrNull(index) == '"' -> {
                field.append('"')
                index++
            }

            char == '"' && (quoted || field.isEmpty()) -> quoted = !quoted

            quoted -> field.append(char)

            char == ',' -> {
                row.add(field.toString())
                field.clear()
            }

            char == '\r' || char == '\n' -> {
                if (char == '\r' && csv.getOrNull(index) == '\n') index++
                row.add(field.toString())
                yield(row.toList())
                row.clear()
                field.clear()
            }

            else -> field.append(char)
        }
    }
    require(!quoted) { "Abonelik dosyasının biçimi geçersiz." }
    if (row.isNotEmpty() || field.isNotEmpty()) yield(row + field.toString())
}
