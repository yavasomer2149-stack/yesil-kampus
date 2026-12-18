package com.yesilkampus.server.routes

import com.yesilkampus.server.DayEntriesResponse
import com.yesilkampus.server.EntryDto
import com.yesilkampus.server.EntryUpdateRequest
import com.yesilkampus.server.badRequest
import com.yesilkampus.server.db.Activities
import com.yesilkampus.server.db.Entries
import com.yesilkampus.server.db.Users
import com.yesilkampus.server.db.round3
import com.yesilkampus.server.db.dbQuery
import com.yesilkampus.server.db.today
import com.yesilkampus.server.userId
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.put
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.greaterEq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.lessEq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.time.Instant
import java.time.LocalDate

/** Geçmişe dönük en fazla bu kadar gün düzenlenebilir. */
private const val EDITABLE_DAYS = 30L

private fun parseDate(raw: String?): LocalDate {
    val date = runCatching { LocalDate.parse(raw) }.getOrNull() ?: throw badRequest("Tarih YYYY-AA-GG biçiminde olmalı")
    val now = today()
    if (date.isAfter(now)) throw badRequest("Gelecek bir tarihe kayıt girilemez")
    if (date.isBefore(now.minusDays(EDITABLE_DAYS))) throw badRequest("En fazla $EDITABLE_DAYS gün öncesi düzenlenebilir")
    return date
}

/** Transaction içinde çağrılmalı. */
private fun dayEntries(uid: Int, date: LocalDate): DayEntriesResponse {
    val entries = (Entries innerJoin Activities).selectAll()
        .where { (Entries.userId eq uid) and (Entries.date eq date) }
        .map { EntryDto(it[Activities.code], it[Entries.quantity], it[Entries.co2Kg].round3()) }
    return DayEntriesResponse(date.toString(), entries, entries.sumOf { it.co2Kg }.round3())
}

fun Route.entryRoutes() {
    get("/entries") {
        val uid = call.userId()
        val date = parseDate(call.parameters["date"])
        call.respond(dbQuery { dayEntries(uid, date) })
    }

    put("/entries") {
        val uid = call.userId()
        val req = call.receive<EntryUpdateRequest>()
        val date = parseDate(req.date)
        if (req.quantity.isNaN() || req.quantity < 0 || req.quantity > 10_000) {
            throw badRequest("Miktar 0 ile 10.000 arasında olmalı")
        }

        val result = dbQuery {
            val activity = Activities.selectAll().where { Activities.code eq req.activityCode }.singleOrNull()
                ?: throw badRequest("Bilinmeyen aktivite: ${req.activityCode}")
            val activityId = activity[Activities.id]
            val userRef = EntityID(uid, Users)
            val match = (Entries.userId eq uid) and (Entries.activityId eq activityId) and (Entries.date eq date)

            if (req.quantity == 0.0) {
                Entries.deleteWhere { match }
            } else {
                val co2 = req.quantity * activity[Activities.factorKg]
                val updated = Entries.update({ match }) {
                    it[quantity] = req.quantity
                    it[co2Kg] = co2
                    it[updatedAt] = Instant.now()
                }
                if (updated == 0) {
                    Entries.insert {
                        it[userId] = userRef
                        it[Entries.activityId] = activityId
                        it[Entries.date] = date
                        it[quantity] = req.quantity
                        it[co2Kg] = co2
                        it[updatedAt] = Instant.now()
                    }
                }
            }
            dayEntries(uid, date)
        }
        call.respond(result)
    }
}
