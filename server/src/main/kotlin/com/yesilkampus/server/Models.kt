package com.yesilkampus.server

import io.ktor.http.HttpStatusCode
import kotlinx.serialization.Serializable

class ApiException(val status: HttpStatusCode, message: String) : RuntimeException(message)

fun badRequest(message: String) = ApiException(HttpStatusCode.BadRequest, message)

@Serializable data class ErrorResponse(val error: String)

// ---- Kimlik ----
@Serializable data class RegisterRequest(
    val email: String,
    val password: String,
    val fullName: String,
    val universityId: Int,
    val faculty: String? = null,
)
@Serializable data class LoginRequest(val email: String, val password: String)
@Serializable data class UserDto(
    val id: Int,
    val email: String,
    val fullName: String,
    val universityId: Int?,
    val universityName: String?,
    val faculty: String?,
    val role: String,
    val habits: Map<String, String>,
    val onboarded: Boolean,
)
@Serializable data class AuthResponse(val token: String, val user: UserDto)
@Serializable data class HabitsRequest(val habits: Map<String, String>)

// ---- Katalog ----
@Serializable data class UniversityDto(val id: Int, val name: String, val city: String)
@Serializable data class ActivityDto(
    val code: String,
    val category: String,
    val name: String,
    val unit: String,
    val factorKg: Double,
    val emoji: String,
    val step: Double,
    val habitKey: String?,
    val habitValues: List<String>,
)

// ---- Günlük kayıtlar ----
@Serializable data class EntryDto(val activityCode: String, val quantity: Double, val co2Kg: Double)
@Serializable data class DayEntriesResponse(val date: String, val entries: List<EntryDto>, val totalKg: Double)
@Serializable data class EntryUpdateRequest(val date: String, val activityCode: String, val quantity: Double)

// ---- İstatistik ----
@Serializable data class DailyValue(val date: String, val kg: Double)
@Serializable data class CategoryValue(val category: String, val kg: Double)
@Serializable data class ActivityValue(
    val code: String,
    val name: String,
    val emoji: String,
    val unit: String,
    val quantity: Double,
    val kg: Double,
)
@Serializable data class MyStatsResponse(
    val days: Int,
    val todayKg: Double,
    val periodKg: Double,
    val dailyAvgKg: Double,
    val daily: List<DailyValue>,
    val byCategory: List<CategoryValue>,
    val universityDailyAvgKg: Double?,
)

// ---- Yönetim ----
@Serializable data class UniversitySummary(
    val id: Int,
    val name: String,
    val city: String,
    val userCount: Int,
    val activeUsers: Int,
    val totalKg: Double,
    val perUserKg: Double,
)
@Serializable data class AdminOverview(
    val days: Int,
    val totalKg: Double,
    val totalUsers: Int,
    val activeUsers: Int,
    val universities: List<UniversitySummary>,
    val byCategory: List<CategoryValue>,
)
@Serializable data class FacultyValue(val faculty: String, val userCount: Int, val kg: Double)
@Serializable data class UniversityDetail(
    val days: Int,
    val university: UniversitySummary,
    val daily: List<DailyValue>,
    val byCategory: List<CategoryValue>,
    val topActivities: List<ActivityValue>,
    val byFaculty: List<FacultyValue>,
)
@Serializable data class NewUniversityRequest(val name: String, val city: String)
@Serializable data class FactorUpdateRequest(val factorKg: Double)

// ---- Seri ve rozetler ----
@Serializable data class BadgeDto(
    val code: String,
    val emoji: String,
    val title: String,
    val description: String,
    val earned: Boolean,
    val earnedOn: String?,
    val progress: Double,
    val progressText: String,
)
@Serializable data class AchievementsResponse(
    val currentStreak: Int,
    val longestStreak: Int,
    val loggedDays: Int,
    val loggedToday: Boolean,
    val badges: List<BadgeDto>,
)

// ---- Üniversite yöneticileri ----
@Serializable data class UniAdminDto(
    val userId: Int,
    val email: String,
    val fullName: String,
    val universityId: Int,
    val universityName: String,
)
@Serializable data class NewUniAdminRequest(val email: String, val universityId: Int)
