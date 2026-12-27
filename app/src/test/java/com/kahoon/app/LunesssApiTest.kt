package com.kahoon.app

import com.kahoon.app.data.manga.LunesssApi
import com.kahoon.app.data.manga.LunesssSource
import com.kahoon.app.data.manga.Manga
import com.kahoon.app.data.manga.MangaRelease
import com.kahoon.app.data.manga.MangaStatus
import com.kahoon.app.ui.manga.KomikHomeState
import com.squareup.moshi.Moshi
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunesssApiTest {
    private fun withServer(
        body: String,
        block: suspend (LunesssSource, MockWebServer) -> Unit,
    ) {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody(body).setHeader("Content-Type", "application/json"))
        server.start()
        try {
            val source = LunesssSource(LunesssApi.create(OkHttpClient(), server.url("/").toString()))
            runBlocking { block(source, server) }
        } finally {
            server.shutdown()
        }
    }

    @Test fun browseMapsItemsAndQueries() =
        withServer(
            """{"items":[{"id":"km:black-clover","source":"komiku","title":"Black Clover","coverUrl":"https://img/x.webp","description":"","tags":["Action","action","Fantasy"],"status":"ongoing","year":null,"author":null,"altTitles":[],"type":"Manga"}],"page":1,"limit":30,"total":57,"hasMore":true}""",
        ) { source, server ->
            val page = source.browse("komiku", "popular", page = 1, limit = 30, type = "manga", genre = "Action")
            val req = server.takeRequest()
            assertEquals("/v1/manga/browse", req.requestUrl!!.encodedPath)
            assertEquals("komiku", req.requestUrl!!.queryParameter("source"))
            assertEquals("popular", req.requestUrl!!.queryParameter("sort"))
            assertEquals("1", req.requestUrl!!.queryParameter("page"))
            assertEquals("30", req.requestUrl!!.queryParameter("limit"))
            assertEquals("manga", req.requestUrl!!.queryParameter("type"))
            assertEquals("Action", req.requestUrl!!.queryParameter("genre"))
            assertEquals(1, page.items.size)
            val manga = page.items.first()
            assertEquals("km:black-clover", manga.id)
            assertEquals("Black Clover", manga.title)
            assertEquals(MangaStatus.ONGOING, manga.status)
            assertEquals(listOf("Action", "Fantasy"), manga.tags)
            assertEquals(57, page.total)
            assertTrue(
                page.items
                    .first()
                    .coverUrl!!
                    .startsWith("https://img/"),
            )
        }

    @Test fun searchMapsAndSendsQuery() =
        withServer(
            """{"items":[{"id":"sh:abc","source":"shinigami","title":"Solo Leveling","description":"Sinopsis","tags":["Action"],"status":"completed","year":2020,"author":"Chugong","altTitles":["Na Honjaman"],"type":"Manhwa"}],"page":2,"limit":30,"total":null,"hasMore":false}""",
        ) { source, server ->
            val page = source.search("solo", page = 2)
            val req = server.takeRequest()
            assertEquals("/v1/manga/search", req.requestUrl!!.encodedPath)
            assertEquals("solo", req.requestUrl!!.queryParameter("q"))
            assertEquals("all", req.requestUrl!!.queryParameter("source"))
            assertEquals("2", req.requestUrl!!.queryParameter("page"))
            val manga = page.items.single()
            assertEquals("sh:abc", manga.id)
            assertEquals(MangaStatus.COMPLETED, manga.status)
            assertEquals(2020, manga.year)
            assertEquals("Chugong", manga.author)
            assertEquals("Manhwa", manga.type)
            assertEquals(listOf("Na Honjaman"), manga.altTitles)
            assertFalse(page.items.isEmpty())
        }

    @Test fun detailChaptersAndPagesKeepPrefixedIds() =
        runBlocking {
            val server = MockWebServer()
            server.enqueue(
                MockResponse().setBody(
                    """{"id":"km:black-clover","source":"komiku","title":"Black Clover","coverUrl":null,"description":"<p>Desc</p>","tags":["Action"],"status":"ongoing","year":null,"author":null,"altTitles":["Klover Hitam"],"type":null,"artist":null,"characters":[],"related":[]}""",
                ),
            )
            server.enqueue(
                MockResponse().setBody(
                    """{"items":[{"id":"km:black-clover-chapter-2","number":"2","title":null,"language":"id","group":"Komiku","pages":26,"externalUrl":null,"publishAt":1553513317000},{"id":"km:black-clover-chapter-1","number":"1","title":null,"language":"id","group":"Komiku","pages":52,"externalUrl":null,"publishAt":1576052379000}],"total":2}""",
                ),
            )
            server.enqueue(
                MockResponse().setBody("""{"id":"km:black-clover-chapter-1","pages":["https://img.mangaku.top/1.jpg","https://img.mangaku.top/2.jpg"]}"""),
            )
            server.start()
            try {
                val source = LunesssSource(LunesssApi.create(OkHttpClient(), server.url("/").toString()))
                val detail = source.detail("km:black-clover")
                val detailReq = server.takeRequest()
                assertEquals("/v1/manga/km:black-clover", detailReq.requestUrl!!.encodedPath)
                assertEquals("Black Clover", detail.title)
                assertEquals("Desc", detail.description)
                assertEquals(listOf("Klover Hitam"), detail.altTitles)
                assertNull(detail.coverUrl)

                val chapters = source.chapters("km:black-clover")
                val chaptersReq = server.takeRequest()
                assertEquals("/v1/manga/km:black-clover/chapters", chaptersReq.requestUrl!!.encodedPath)
                assertEquals(listOf("1", "2"), chapters.map { it.number })
                assertEquals(52, chapters.first().pages)

                val pages = source.pages("km:black-clover-chapter-1")
                val pagesReq = server.takeRequest()
                assertEquals("/v1/chapter/km:black-clover-chapter-1/pages", pagesReq.requestUrl!!.encodedPath)
                assertEquals(listOf("https://img.mangaku.top/1.jpg", "https://img.mangaku.top/2.jpg"), pages)
            } finally {
                server.shutdown()
            }
        }

    @Test fun releasesMapToReleaseModels() =
        withServer(
            """{"items":[{"mangaId":"km:world-trigger","title":"World Trigger","chapterId":"km:world-trigger-chapter-265","chapter":"Chapter 265","publishAt":1798326895000}],"total":1}""",
        ) { source, server ->
            val releases = source.releases(40)
            val req = server.takeRequest()
            assertEquals("/v1/manga/releases", req.requestUrl!!.encodedPath)
            assertEquals("40", req.requestUrl!!.queryParameter("limit"))
            assertEquals(1, releases.size)
            val r = releases.single()
            assertEquals("km:world-trigger", r.mangaId)
            assertEquals("km:world-trigger-chapter-265", r.chapterId)
            assertEquals("Chapter 265", r.chapter)
            assertEquals(1798326895000, r.publishAt)
        }

    @Test fun homeStateDerivesTodayAndOngoingShelves() {
        val now = System.currentTimeMillis()
        val manga =
            Manga(
                id = "km:one",
                title = "One",
                coverUrl = "https://img/1.webp",
                description = "",
                tags = listOf("Action"),
                status = MangaStatus.ONGOING,
                year = null,
                author = null,
            )
        val done = manga.copy(id = "km:two", title = "Two", status = MangaStatus.COMPLETED)
        val state =
            KomikHomeState(
                archive = listOf(manga, done),
                releases = listOf(MangaRelease("km:one", "One", "km:one-chapter-2", "Chapter 2", now)),
            )
        assertEquals(listOf("km:one"), state.todayItems.map { it.first.id })
        assertEquals(
            "Chapter 2",
            state.todayItems
                .single()
                .second.chapter,
        )
        assertEquals(listOf("km:one"), state.seasonItems.map { it.id })
    }

    @Test fun moshiIgnoresUnknownDetailFields() {
        val dto =
            Moshi
                .Builder()
                .build()
                .adapter(com.kahoon.app.data.manga.LunesssMangaDto::class.java)
                .fromJson("""{"id":"km:x","title":"X","stats":{"viewsTotal":1},"characters":["A"],"related":[]}""")
        assertEquals("km:x", dto!!.id)
    }
}
