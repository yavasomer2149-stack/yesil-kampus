package com.yesilkampus.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate

class ApiError(message: String, val code: Int? = null) : Exception(message)

class Repository(
    private val api: YesilKampusApi,
    private val session: SessionStore,
    private val json: Json,
    private val reminders: ReminderStore,
) {
    val unauthorized = session.unauthorized

    private var activitiesCache: List<ActivityDto>? = null
    private var universitiesCache: List<UniversityDto>? = null

    suspend fun savedToken(): String? = session.load()

    suspend fun login(email: String, password: String): Result<UserDto> = call {
        val res = api.login(LoginRequest(email.trim(), password))
        session.save(res.token)
        res.user
    }

    suspend fun register(
        email: String,
        password: String,
        fullName: String,
        universityId: Int,
        faculty: String?,
    ): Result<UserDto> = call {
        val res = api.register(RegisterRequest(email.trim(), password, fullName.trim(), universityId, faculty?.trim()))
        session.save(res.token)
        res.user
    }

    suspend fun logout() {
        session.clear()
        activitiesCache = null
        reminders.setEnabled(false)
        reminders.clearProgress()
    }

    suspend fun me() = call { api.me() }
    suspend fun updateHabits(habits: Map<String, String>) = call { api.updateHabits(HabitsRequest(habits)) }

    suspend fun universities() = call { universitiesCache ?: api.universities().also { universitiesCache = it } }
    suspend fun activities() = call { activitiesCache ?: api.activities().also { activitiesCache = it } }

    suspend fun entries(date: LocalDate) = call { api.entries(date.toString()) }
    suspend fun updateEntry(date: LocalDate, code: String, quantity: Double) =
        call { api.updateEntry(EntryUpdateRequest(date.toString(), code, quantity)) }

    suspend fun myStats(days: Int) = call { api.myStats(days) }

    suspend fun adminOverview(days: Int) = call { api.adminOverview(days) }
    suspend fun adminUniversity(id: Int, days: Int) = call { api.adminUniversity(id, days) }

    /** Seri ve rozetler; seri bilgisi hatırlatıcı bildirimi için de saklanır. */
    suspend fun achievements(today: LocalDate) = call {
        api.achievements().also { a ->
            reminders.saveProgress(a.currentStreak, if (a.loggedToday) today.toString() else null)
        }
    }

    /** Kayıt girildiği anda hatırlatıcıya "bugün girildi" bilgisini verir. */
    suspend fun markLoggedToday(today: LocalDate) {
        val current = reminders.current()
        reminders.saveProgress(current.streak, today.toString())
    }

    suspend fun uniAdmins() = call { api.uniAdmins() }
    suspend fun addUniAdmin(email: String, universityId: Int) =
        call { api.addUniAdmin(NewUniAdminRequest(email.trim(), universityId)) }
    suspend fun removeUniAdmin(userId: Int) = call {
        val res = api.removeUniAdmin(userId)
        if (!res.isSuccessful) throw HttpException(res)
    }

    private suspend fun <T> call(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        Result.failure(ApiError(parseError(e), e.code()))
    } catch (e: IOException) {
        Result.failure(ApiError("Sunucuya ulaşılamadı. İnternet bağlantını kontrol et."))
    } catch (e: Exception) {
        Result.failure(ApiError(e.message ?: "Beklenmeyen bir hata oluştu"))
    }

    private fun parseError(e: HttpException): String {
        val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val parsed = body?.let { runCatching { json.decodeFromString<ErrorResponse>(it).error }.getOrNull() }
        return parsed ?: "İstek başarısız (${e.code()})"
    }
}
