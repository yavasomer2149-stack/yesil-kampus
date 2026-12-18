package com.yesilkampus.app.data

import kotlinx.serialization.Serializable

@Serializable data class ErrorResponse(val error: String)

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
    val universityId: Int? = null,
    val universityName: String? = null,
    val faculty: String? = null,
    val role: String,
    val habits: Map<String, String> = emptyMap(),
    val onboarded: Boolean = false,
) {
    /** Ana yönetici: tüm üniversiteleri görür. */
    val isAdmin: Boolean get() = role == "ADMIN"
    /** Üniversite yöneticisi: yalnızca kendi üniversitesini görür. */
    val isUniAdmin: Boolean get() = role == "UNI_ADMIN"
    val hasAdminPanel: Boolean get() = isAdmin || (isUniAdmin && universityId != null)
    val firstName: String get() = fullName.substringBefore(' ')
}
@Serializable data class AuthResponse(val token: String, val user: UserDto)
@Serializable data class HabitsRequest(val habits: Map<String, String>)

@Serializable data class UniversityDto(val id: Int, val name: String, val city: String)
@Serializable data class ActivityDto(
    val code: String,
    val category: String,
    val name: String,
    val unit: String,
    val factorKg: Double,
    val emoji: String,
    val step: Double = 1.0,
    val habitKey: String? = null,
    val habitValues: List<String> = emptyList(),
) {
    /** Kullanıcının alışkanlıklarına göre bu aktivite ana listede mi gösterilsin? */
    fun isRelevantFor(habits: Map<String, String>): Boolean =
        habitKey == null || habits[habitKey] in habitValues
}

@Serializable data class EntryDto(val activityCode: String, val quantity: Double, val co2Kg: Double)
@Serializable data class DayEntriesResponse(val date: String, val entries: List<EntryDto>, val totalKg: Double)
@Serializable data class EntryUpdateRequest(val date: String, val activityCode: String, val quantity: Double)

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
    val universityDailyAvgKg: Double? = null,
)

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

@Serializable data class BadgeDto(
    val code: String,
    val emoji: String,
    val title: String,
    val description: String,
    val earned: Boolean,
    val earnedOn: String? = null,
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

@Serializable data class UniAdminDto(
    val userId: Int,
    val email: String,
    val fullName: String,
    val universityId: Int,
    val universityName: String,
)
@Serializable data class NewUniAdminRequest(val email: String, val universityId: Int)
