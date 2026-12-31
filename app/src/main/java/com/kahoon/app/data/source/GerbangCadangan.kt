package com.kahoon.app.data.source

/**
 * Coba [utama] (API), dan kalau gagal apa pun penyebabnya, pakai [cadangan] (scraping HTML).
 * Tujuannya: satu endpoint bermasalah tidak boleh membuat layar kosong atau aplikasi berhenti.
 */
class GerbangCadangan(
    private val utama: SourceGateway,
    private val cadangan: SourceGateway,
) : SourceGateway {
    override val pesanGagal: String?
        get() = utama.pesanGagal ?: cadangan.pesanGagal

    override fun home(): SourceHome =
        runCatching { utama.home() }
            .getOrElse { runCatching { cadangan.home() }.getOrThrow() }

    override fun detail(kunci: String): SourceDetail =
        runCatching { utama.detail(kunci) }
            .getOrElse {
                val cadanganKunci = kunciCadangan(kunci)
                runCatching { cadangan.detail(cadanganKunci) }
                    .getOrElse { cadangan.detail(cadanganKunci.replace(Regex("-episode-\\d+(?:\\.\\d+)?$"), "")) }
            }

    /** Scraping HTML butuh slug; API memakai id numerik. Petakan lewat ingatan id → slug. */
    private fun kunciCadangan(item: String): String = SourceCache.slug(item) ?: item

    override fun streamUrl(item: String): Pair<String, Map<String, String>>? =
        runCatching { utama.streamUrl(item) }.getOrNull()
            ?: runCatching { cadangan.streamUrl(kunciCadangan(item)) }.getOrNull()
            ?: runCatching {
                val cadanganKunci = kunciCadangan(item)
                val seri = cadanganKunci.replace(Regex("-episode-\\d+(?:\\.\\d+)?$"), "")
                val detail = cadangan.detail(seri)
                val ep = detail.items.firstOrNull { it.id.ifBlank { it.slug } == item || it.slug == cadanganKunci } ?: return@runCatching null
                cadangan.streamUrl(ep.slug.ifBlank { ep.id })
            }.getOrNull()

    override fun playPage(item: String): String? =
        runCatching { utama.playPage(item) }.getOrNull()
            ?: runCatching { cadangan.playPage(kunciCadangan(item)) }.getOrNull()

    override fun streamHeaders(): Map<String, String> = runCatching { utama.streamHeaders() }.getOrDefault(emptyMap())

    override fun search(query: String): List<SourceItem> =
        runCatching { utama.search(query) }
            .getOrElse { runCatching { cadangan.search(query) }.getOrDefault(emptyList()) }

    override fun playback(item: String): SourcePlayback? =
        runCatching { utama.playback(item) }.getOrNull()
            ?: runCatching { cadangan.playback(kunciCadangan(item)) }.getOrNull()

    override fun notifications(): List<SourceNotice> =
        runCatching { utama.notifications() }
            .getOrElse { runCatching { cadangan.notifications() }.getOrDefault(emptyList()) }

    override fun genres(): List<SourceGenre> =
        runCatching { utama.genres() }
            .getOrElse { runCatching { cadangan.genres() }.getOrDefault(emptyList()) }

    override fun catalogList(
        jenis: String,
        list: String,
        page: Int,
    ): List<SourceItem> =
        runCatching { utama.catalogList(jenis, list, page) }
            .getOrElse { runCatching { cadangan.catalogList(jenis, list, page) }.getOrDefault(emptyList()) }

    override fun catalog(
        genreSlug: String,
        page: Int,
    ): List<SourceItem> =
        runCatching { utama.catalog(genreSlug, page) }
            .getOrElse { runCatching { cadangan.catalog(genreSlug, page) }.getOrDefault(emptyList()) }

    override fun catalogFiltered(
        jenis: String,
        list: String,
        status: String,
        genreSlug: String,
        page: Int,
    ): List<SourceItem> =
        runCatching { utama.catalogFiltered(jenis, list, status, genreSlug, page) }
            .getOrElse {
                runCatching { cadangan.catalogFiltered(jenis, list, status, genreSlug, page) }.getOrDefault(emptyList())
            }
}
