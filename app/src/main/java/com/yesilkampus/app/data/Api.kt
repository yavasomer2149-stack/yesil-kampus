package com.yesilkampus.app.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface YesilKampusApi {
    @GET("universities") suspend fun universities(): List<UniversityDto>
    @GET("activities") suspend fun activities(): List<ActivityDto>

    @POST("auth/register") suspend fun register(@Body body: RegisterRequest): AuthResponse
    @POST("auth/login") suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("me") suspend fun me(): UserDto
    @PUT("me/habits") suspend fun updateHabits(@Body body: HabitsRequest): UserDto
    @GET("me/stats") suspend fun myStats(@Query("days") days: Int): MyStatsResponse

    @GET("entries") suspend fun entries(@Query("date") date: String): DayEntriesResponse
    @PUT("entries") suspend fun updateEntry(@Body body: EntryUpdateRequest): DayEntriesResponse

    @GET("admin/overview") suspend fun adminOverview(@Query("days") days: Int): AdminOverview
    @GET("admin/universities/{id}") suspend fun adminUniversity(@Path("id") id: Int, @Query("days") days: Int): UniversityDetail

    @GET("me/achievements") suspend fun achievements(): AchievementsResponse

    @GET("admin/uni-admins") suspend fun uniAdmins(): List<UniAdminDto>
    @POST("admin/uni-admins") suspend fun addUniAdmin(@Body body: NewUniAdminRequest): UniAdminDto
    @DELETE("admin/uni-admins/{userId}") suspend fun removeUniAdmin(@Path("userId") userId: Int): Response<Unit>
}
