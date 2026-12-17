package com.kahoon.app

import com.kahoon.app.data.manga.KakaMangaSource
import com.kahoon.app.data.manga.MangaStatus
import com.kahoon.app.data.manga.ShListDto
import com.kahoon.app.data.manga.mangaImageReferer
import com.kahoon.app.data.manga.parseKomikuPages
import com.kahoon.app.data.manga.toManga
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MangaAuditParsersTest {
    private val client = OkHttpClient()

    @Test fun komikuPagesReadLazyDataSrcOnNewCdn() {
        val html = """
            <div id="Baca_Komik">
              <img src="https://komiku.org/asset/img/opening.webp">
              <img data-src="https://img.mangaku.top/upload5/one-piece/1201/2026-12-03/1.webp" class="klazy ww">
              <img data-src="https://img.mangaku.top/upload5/one-piece/1201/2026-12-03/2.webp" class="klazy ww">
            </div>
            <footer><img src="https://img.mangaku.top/upload5/other/cover.webp"></footer>
        """.trimIndent()
        assertEquals(
            listOf(
                "https://img.mangaku.top/upload5/one-piece/1201/2026-12-03/1.webp",
                "https://img.mangaku.top/upload5/one-piece/1201/2026-12-03/2.webp",
            ),
            parseKomikuPages(html),
        )
    }

    @Test fun mangagokuCardsReadCoverAndBadge() {
        val html = """
            <div class="group relative flex flex-col">
              <img src="https://img-r1.2xstorage.com/thumb/naruto.webp" alt="Naruto">
              <span class="font-mono font-semibold text-[#38a8ff]">Manga</span>
              <h3><a href="/manga/naruto" title="Naruto">Naruto</a></h3>
            </div>
            <div class="group relative flex flex-col">
              <img src="https://img-r1.2xstorage.com/thumb/solo.webp" alt="Solo">
              <span class="font-mono font-semibold text-[#38a8ff]">Manhwa</span>
              <h3><a href="/manga/solo-leveling" title="Solo Leveling">Solo Leveling</a></h3>
            </div>
        """.trimIndent()
        val items = KakaMangaSource(client).parseList(html, "https://www.mangagoku.com")
        assertEquals(listOf("Naruto", "Solo Leveling"), items.map { it.title })
        assertEquals("https://img-r1.2xstorage.com/thumb/naruto.webp", items.first().coverUrl)
        assertEquals("Manga", items.first().type)
        assertEquals("Manhwa", items.last().type)
    }

    @Test fun mangagokuDetailUsesBookJsonLdNotSeoDescription() {
        val html = """
            <h1>Sillyongui Juin</h1>
            <script type="application/ld+json">{"@context":"https://schema.org","@type":"Book","name":"Sillyongui Juin","image":"https://img-r1.2xstorage.com/thumb/sillyongui-juin.webp","author":[{"@type":"Person","name":"Tae-Seon"}],"genre":["Fantasy","Action"],"description":"Shan found a dragon egg."}</script>
            <meta property="og:description" content="Read Sillyongui Juin latest chapter full, read free manga online">
            <span class="text-xs font-bold">Manga</span>
            <span>Status</span><span class="font-semibold">Completed</span>
        """.trimIndent()
        val m = KakaMangaSource(client).parseDetail(html, "sillyongui-juin", "https://www.mangagoku.com")
        assertEquals("Sillyongui Juin", m.title)
        assertEquals("Shan found a dragon egg.", m.description)
        assertEquals("Tae-Seon", m.author)
        assertEquals(listOf("Fantasy", "Action"), m.tags)
        assertEquals(MangaStatus.COMPLETED, m.status)
        assertEquals("Manga", m.type)
    }

    @Test fun shinigamiReadsOffsetMetaAndPipeAlternatives() {
        val json = """{"retcode":0,"data":[{"manga_id":"a","title":"Demonic Emperor","alternative_title":"Magic Emperor | The Devil Butler"}],"meta":{"has_next":true,"limit":30,"offset":0}}"""
        val dto = Moshi.Builder().build().adapter(ShListDto::class.java).fromJson(json)!!
        assertTrue(dto.meta.hasNext)
        val m = dto.data.single().toManga()
        assertEquals(listOf("Magic Emperor", "The Devil Butler"), m.altTitles)
        assertEquals("sh:a", m.id)
    }

    @Test fun imageReferersCoverMangaCdnHosts() {
        assertEquals("https://www.mangagoku.com/", mangaImageReferer("https://img-r1.2xstorage.com/slug/1/0.webp"))
        assertEquals("https://mangapark.cc/", mangaImageReferer("https://saita1a.imgeu2.lol/s4x/manga/Naruto/1.png"))
        assertEquals("http://www.webtoons.com", mangaImageReferer("https://webtoon-phinf.pstatic.net/x.jpg"))
        assertNull(mangaImageReferer("https://cdn.rawkuma.com/x.jpg"))
        assertFalse(mangaImageReferer("https://example.com/x.jpg") != null)
    }
}
