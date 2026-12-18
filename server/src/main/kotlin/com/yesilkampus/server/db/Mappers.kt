package com.yesilkampus.server.db

import com.yesilkampus.server.ActivityDto
import com.yesilkampus.server.UniversityDto
import com.yesilkampus.server.UserDto
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.selectAll

private val json = Json { ignoreUnknownKeys = true }

fun parseHabits(raw: String): Map<String, String> =
    runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())

fun encodeHabits(habits: Map<String, String>): String = json.encodeToString(habits)

fun ResultRow.toUniversityDto() = UniversityDto(
    id = this[Universities.id].value,
    name = this[Universities.name],
    city = this[Universities.city],
)

fun ResultRow.toActivityDto() = ActivityDto(
    code = this[Activities.code],
    category = this[Activities.category],
    name = this[Activities.name],
    unit = this[Activities.unit],
    factorKg = this[Activities.factorKg],
    emoji = this[Activities.emoji],
    step = this[Activities.step],
    habitKey = this[Activities.habitKey],
    habitValues = this[Activities.habitValues]?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
)

/** Kullanıcıyı üniversite adıyla birlikte yükler. Transaction içinde çağrılmalı. */
fun loadUser(userId: Int): UserDto? =
    (Users leftJoin Universities).selectAll().where { Users.id eq userId }.singleOrNull()?.let { row ->
        val habits = parseHabits(row[Users.habits])
        UserDto(
            id = row[Users.id].value,
            email = row[Users.email],
            fullName = row[Users.fullName],
            universityId = row[Users.universityId]?.value,
            universityName = row.getOrNull(Universities.name),
            faculty = row[Users.faculty],
            role = row[Users.role],
            habits = habits,
            onboarded = habits.isNotEmpty(),
        )
    }
