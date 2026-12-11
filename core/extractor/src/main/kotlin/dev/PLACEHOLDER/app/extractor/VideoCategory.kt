package dev.PLACEHOLDER.app.extractor

private val categoryNames = mapOf(
    1 to listOf("Film & Animation", "Film ve Animasyon", "Film und Animation", "Cine y animación"),
    2 to listOf("Autos & Vehicles", "Otomobiller ve Araçlar"),
    10 to listOf("Music", "Müzik", "Musik", "Música"),
    15 to listOf("Pets & Animals", "Evcil Hayvanlar ve Hayvanlar"),
    17 to listOf("Sports", "Spor", "Sport", "Deportes"),
    19 to listOf("Travel & Events", "Seyahat ve Etkinlikler"),
    20 to listOf("Gaming", "Oyun", "Oyunlar", "Videospiele", "Videojuegos"),
    22 to listOf("People & Blogs", "Kişiler ve Bloglar"),
    23 to listOf("Comedy", "Komedi", "Komödie", "Comedia"),
    24 to listOf("Entertainment", "Eğlence", "Unterhaltung", "Entretenimiento"),
    25 to listOf("News & Politics", "Haberler ve Politika"),
    26 to listOf("Howto & Style", "Nasıl Yapılır ve Stil"),
    27 to listOf("Education", "Eğitim", "Bildung", "Educación"),
    28 to listOf("Science & Technology", "Bilim ve Teknoloji", "Wissenschaft und Technik", "Ciencia y tecnología"),
    29 to listOf("Nonprofits & Activism", "Kâr Amacı Gütmeyen Kuruluşlar ve Aktivizm"),
).flatMap { (id, names) -> names.map { it.lowercase(java.util.Locale.ROOT) to id } }.toMap()

internal fun sourceCategoryId(value: String?): Int? = value?.trim()?.takeIf(String::isNotBlank)
    ?.lowercase(java.util.Locale.ROOT)?.let { categoryNames[it] ?: 0 }
