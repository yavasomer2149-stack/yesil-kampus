package com.yesilkampus.server.db

import org.jetbrains.exposed.dao.id.IntIdTable
import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.javatime.date
import org.jetbrains.exposed.sql.javatime.timestamp

object Universities : IntIdTable("universities") {
    val name = varchar("name", 200).uniqueIndex()
    val city = varchar("city", 80)
}

object Users : IntIdTable("users") {
    val email = varchar("email", 200).uniqueIndex()
    val passwordHash = varchar("password_hash", 100)
    val fullName = varchar("full_name", 120)
    val universityId = reference("university_id", Universities).nullable()
    val faculty = varchar("faculty", 120).nullable()
    val role = varchar("role", 20).default(Roles.USER)
    /** Alışkanlık anketi cevapları, JSON nesnesi olarak ({"smoking":"yes",...}). */
    val habits = text("habits").default("{}")
    val createdAt = timestamp("created_at")
}

object Roles {
    const val USER = "USER"
    const val ADMIN = "ADMIN"
    /** Yalnızca kendi üniversitesinin verisini görebilen yönetici. */
    const val UNI_ADMIN = "UNI_ADMIN"
}

/** Ölçülebilen aktiviteler ve emisyon katsayıları (kg CO2e / birim). */
object Activities : IntIdTable("activities") {
    val code = varchar("code", 50).uniqueIndex()
    val category = varchar("category", 30)
    val name = varchar("name", 100)
    val unit = varchar("unit", 30)
    val factorKg = double("factor_kg")
    val emoji = varchar("emoji", 16)
    val step = double("step").default(1.0)
    val habitKey = varchar("habit_key", 40).nullable()
    val habitValues = varchar("habit_values", 200).nullable()
    val sortOrder = integer("sort_order")
}

/** Bir kullanıcının bir gündeki bir aktivite sayacı. */
object Entries : IntIdTable("entries") {
    val userId = reference("user_id", Users, onDelete = ReferenceOption.CASCADE)
    val activityId = reference("activity_id", Activities)
    val date = date("entry_date")
    val quantity = double("quantity")
    /** Kayıt anındaki katsayıyla hesaplanan değer; katsayı sonradan değişse de geçmiş bozulmaz. */
    val co2Kg = double("co2_kg")
    val updatedAt = timestamp("updated_at")

    init {
        uniqueIndex(userId, activityId, date)
    }
}
