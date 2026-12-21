package gr.hua.smartcampus.data

import retrofit2.http.GET

interface SmartCampusApi {
    @GET("rooms/4.9/now")
    suspend fun getNow(): Map<String, List<Reading>>

    @GET("rooms/4.9/usual")
    suspend fun getUsual(): Usual
}