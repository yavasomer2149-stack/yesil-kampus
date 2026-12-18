package com.yesilkampus.server.routes

import com.yesilkampus.server.ApiException
import com.yesilkampus.server.CategoryValue
import com.yesilkampus.server.DailyValue
import com.yesilkampus.server.HabitsRequest
import com.yesilkampus.server.MyStatsResponse
import com.yesilkampus.server.badRequest
import com.yesilkampus.server.db.Activities
import com.yesilkampus.server.db.Entries
import com.yesilkampus.server.db.Universities
import com.yesilkampus.server.db.Users
import com.yesilkampus.server.db.dbQuery
import com.yesilkampus.server.db.encodeHabits
import com.yesilkampus.server.db.loadUser
import com.yesilkampus.server.db.round3
import com.yesilkampus.server.db.today
import com.yesilkampus.server.userId
import io.ktor.http.HttpStatusCode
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
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.sum
import org.jetbrains.exposed.sql.update

fun Route.userRoutes() {
    get("/me") {
        val uid = call.userId()
        val user = dbQuery { loadUser(uid) } ?: throw ApiException(HttpStatusCode.Unauthorized, "Kullanıcı bulunamadı")
        call.respond(user)
    }

    put("/me/habits") {
        val uid = call.userId()
        val req = call.receive<HabitsRequest>()
        if (req.habits.isEmpty()) throw badRequest("En az bir soruyu cevaplayın")
        val cleaned = req.habits
            .filterKeys { it.length <= 40 }
            .mapValues { it.value.take(40) }
        val user = dbQuery {
            Users.update({ Users.id eq uid }) { it[habits] = encodeHabits(cleaned) }
            loadUser(uid)!!
        }
        call.respond(user)
    }

    get("/me/stats") {
        val uid = call.userId()
        val days = (call.parameters["days"]?.toIntOrNull() ?: 7).coerceIn(1, 365)
        val end = today()
        val start = end.minusDays(days - 1L)

        val stats = dbQuery {
            val sumKg = Entries.co2Kg.sum()
            val inPeriod = (Entries.userId eq uid) and (Entries.date greaterEq start) and (Entries.date lessEq end)

            val dailyMap = Entries.select(Entries.date, sumKg)
                .where { inPeriod }
                .groupBy(Entries.date)
                .associate { it[Entries.date] to (it[sumKg] ?: 0.0) }
            val daily = (0 until days).map { offset ->
                val d = start.plusDays(offset.toLong())
                DailyValue(d.toString(), (dailyMap[d] ?: 0.0).round3())
            }

            val byCategory = (Entries innerJoin Activities)
                .select(Activities.category, sumKg)
                .where { inPeriod }
                .groupBy(Activities.category)
                .map { CategoryValue(it[Activities.category], (it[sumKg] ?: 0.0).round3()) }
                .sortedByDescending { it.kg }

            // Üniversite ortalaması: veri girilen her (kullanıcı, gün) için ortalama günlük kg
            val uniId = Users.selectAll().where { Users.id eq uid }.single()[Users.universityId]?.value
            val uniAvg = uniId?.let { id ->
                val perUserDay = (Entries innerJoin Users)
                    .select(Entries.userId, Entries.date, sumKg)
                    .where {
                        (Users.universityId eq EntityID(id, Universities)) and
                            (Entries.date greaterEq start) and (Entries.date lessEq end)
                    }
                    .groupBy(Entries.userId, Entries.date)
                    .map { it[sumKg] ?: 0.0 }
                if (perUserDay.isEmpty()) null else perUserDay.average().round3()
            }

            val periodKg = daily.sumOf { it.kg }
            val activeDays = daily.count { dailyMap.containsKey(java.time.LocalDate.parse(it.date)) }
            MyStatsResponse(
                days = days,
                todayKg = (dailyMap[end] ?: 0.0).round3(),
                periodKg = periodKg.round3(),
                dailyAvgKg = if (activeDays == 0) 0.0 else (periodKg / activeDays).round3(),
                daily = daily,
                byCategory = byCategory,
                universityDailyAvgKg = uniAvg,
            )
        }
        call.respond(stats)
    }
}

fun Route.achievementRoutes() {
    get("/me/achievements") {
        val uid = call.userId()
        val result = dbQuery {
            val habits = Users.selectAll().where { Users.id eq uid }.singleOrNull()
                ?.let { com.yesilkampus.server.db.parseHabits(it[Users.habits]) }
                ?: throw ApiException(HttpStatusCode.Unauthorized, "Kullanıcı bulunamadı")
            val days = (Entries innerJoin Activities)
                .select(Entries.date, Activities.code, Entries.quantity, Entries.co2Kg)
                .where { Entries.userId eq uid }
                .toList()
                .groupBy({ it[Entries.date] }, { Triple(it[Activities.code], it[Entries.quantity], it[Entries.co2Kg]) })
                .map { (date, rows) ->
                    com.yesilkampus.server.DayLog(
                        date = date,
                        quantities = rows.associate { it.first to it.second },
                        totalKg = rows.sumOf { it.third },
                    )
                }
            com.yesilkampus.server.computeAchievements(days, habits, today())
        }
        call.respond(result)
    }
}
