package com.kahoon.app

import com.kahoon.app.data.remote.AnimeApiService
import com.kahoon.app.data.remote.ApiResponse
import com.kahoon.app.data.remote.DetailData
import com.kahoon.app.data.remote.EpisodeListData
import com.kahoon.app.data.remote.GenreListData
import com.kahoon.app.data.remote.HomeListData
import com.kahoon.app.data.remote.MovieListData
import com.kahoon.app.data.remote.StreamData
import com.kahoon.app.data.remote.YearListData

/** Serves fixtures and records which endpoints the repository called. */
open class FakeAnimeApi : AnimeApiService {
    val calls: MutableList<String> = java.util.Collections.synchronizedList(mutableListOf())

    override suspend fun explore(page: Int, sort: String, keyword: String): ApiResponse<MovieListData> {
        calls += "explore(page=$page, sort=$sort, keyword=$keyword)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun exploreByType(type: String, page: Int, sort: String): ApiResponse<MovieListData> {
        calls += "exploreByType(type=$type, page=$page, sort=$sort)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun exploreByStudio(studio: String, page: Int, sort: String): ApiResponse<MovieListData> {
        calls += "exploreByStudio(studio=$studio, page=$page, sort=$sort)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun exploreByYear(year: String, page: Int, sort: String): ApiResponse<MovieListData> {
        calls += "exploreByYear(year=$year, page=$page, sort=$sort)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun years(): ApiResponse<YearListData> = ApiResponse(data = YearListData(emptyList()))

    override suspend fun homeHot(limit: Int): ApiResponse<MovieListData> {
        calls += "homeHot($limit)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun homePopular(limit: Int): ApiResponse<MovieListData> {
        calls += "homePopular($limit)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun homeNew(limit: Int): ApiResponse<MovieListData> {
        calls += "homeNew($limit)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun homeRandom(limit: Int): ApiResponse<MovieListData> {
        calls += "homeRandom($limit)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun homeList(): ApiResponse<HomeListData> {
        calls += "homeList()"
        return ApiResponse(data = HomeListData(emptyList()))
    }

    override suspend fun genres(): ApiResponse<GenreListData> = ApiResponse(data = GenreListData(emptyList()))

    override suspend fun exploreByGenre(genreId: String, page: Int, sort: String): ApiResponse<MovieListData> =
        ApiResponse(data = MovieListData(emptyList()))

    override suspend fun latestEpisodes(limit: Int): ApiResponse<MovieListData> {
        calls += "latestEpisodes($limit)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun schedule(day: String): ApiResponse<MovieListData> {
        calls += "schedule($day)"
        return ApiResponse(data = MovieListData(emptyList()))
    }

    override suspend fun detail(animeId: String, idUser: String, keyClient: String): ApiResponse<DetailData> {
        calls += "detail($animeId)"
        return Fixtures.response("detail.json")
    }

    override suspend fun episodes(
        animeId: String,
        page: Int,
        search: String,
        idUser: String,
        keyClient: String,
    ): ApiResponse<EpisodeListData> = ApiResponse(data = EpisodeListData(emptyList()))

    override suspend fun stream(episodeId: String): ApiResponse<StreamData> = ApiResponse(data = null)
}
