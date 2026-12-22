package com.kahoon.app.ui.source

/** Hasil pemutaran: URL langsung (ExoPlayer) dan/atau halaman web (cadangan). */
internal data class Play(
    val url: String?,
    val headers: Map<String, String> = emptyMap(),
    val web: String? = null,
    val judul: String = "",
    /** Alasan stream gagal diambil, ditampilkan di layar pemutar. */
    val catatan: String? = null,
    // Konteks histori: supaya pemutar bisa menyimpan progres dan detail bisa "Lanjut ...".
    val episodeId: String = "",
    val episodeLabel: String = "",
    val seriId: String = "",
    val seriJudul: String = "",
    val poster: String = "",
    /** Label server/CDN yang sedang diputar (ditampilkan di bar atas pemutar). */
    val serverLabel: String = "",
    /** Semua server dari /playback, untuk pemilih kualitas. */
    val varian: List<com.kahoon.app.data.source.SourceServer> = emptyList(),
    val lanjutMs: Long = 0,
    val prevId: String? = null,
    val nextId: String? = null,
    val daftarEp: List<Pair<String, String>> = emptyList(),
)
