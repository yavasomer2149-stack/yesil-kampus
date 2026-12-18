package com.yesilkampus.server.routes

import com.yesilkampus.server.ActivityValue
import com.yesilkampus.server.AdminOverview
import com.yesilkampus.server.ApiException
import com.yesilkampus.server.CategoryValue
import com.yesilkampus.server.DailyValue
import com.yesilkampus.server.FacultyValue
import com.yesilkampus.server.FactorUpdateRequest
import com.yesilkampus.server.NewUniAdminRequest
import com.yesilkampus.server.NewUniversityRequest
import com.yesilkampus.server.UniAdminDto
import com.yesilkampus.server.UniversityDetail
import com.yesilkampus.server.UniversitySummary
import com.yesilkampus.server.badRequest
import com.yesilkampus.server.db.Activities
import com.yesilkampus.server.db.Entries
import com.yesilkampus.server.db.Roles
import com.yesilkampus.server.db.Universities
import com.yesilkampus.server.db.Users
import com.yesilkampus.server.db.dbQuery
import com.yesilkampus.server.db.round3
import com.yesilkampus.server.db.toActivityDto
import com.yesilkampus.server.db.toUniversityDto
import com.yesilkampus.server.db.today
import com.yesilkampus.server.userId
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.Op
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.greaterEq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.lessEq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.inList
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.count
import org.jetbrains.exposed.sql.countDistinct
import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.sum
import org.jetbrains.exposed.sql.update
import java.time.LocalDate

/** Yönetim yetkisinin kapsamı: universityId null ise tüm üniversiteler (ana yönetici). */
private data class AdminScope(val universityId: Int?) {
    val isSuper: Boolean get() = universityId == null
}

private fun forbidden() = ApiException(HttpStatusCode.Forbidden, "Bu alan yalnızca yöneticiler içindir")

private suspend fun ApplicationCall.adminScope(): AdminScope {
    val uid = userId()
    val row = dbQuery { Users.selectAll().where { Users.id eq uid }.singleOrNull() } ?: throw forbidden()
    return when (row[Users.role]) {
        Roles.ADMIN -> AdminScope(null)
        Roles.UNI_ADMIN -> AdminScope(row[Users.universityId]?.value ?: throw forbidden())
        else -> throw forbidden()
    }
}

private suspend fun ApplicationCall.requireSuperAdmin() {
    if (!adminScope().isSuper) throw ApiException(HttpStatusCode.Forbidden, "Bu işlem yalnızca ana yönetici içindir")
}

private fun ApplicationCall.periodDays(): Int = (parameters["days"]?.toIntOrNull() ?: 30).coerceIn(1, 365)

private fun inPeriod(start: LocalDate, end: LocalDate): Op<Boolean> =
    (Entries.date greaterEq start) and (Entries.date lessEq end)

/** Transaction içinde: her üniversite için özet (kayıtlı kullanıcı, aktif kullanıcı, toplam). */
private fun universitySummaries(start: LocalDate, end: LocalDate, onlyId: Int? = null): List<UniversitySummary> {
    val sumKg = Entries.co2Kg.sum()
    val active = Entries.userId.countDistinct()
    val uniFilter: Op<Boolean> = onlyId?.let { Users.universityId eq EntityID(it, Universities) } ?: Op.TRUE

    val totals = (Entries innerJoin Users)
        .select(Users.universityId, sumKg, active)
        .where { inPeriod(start, end) and uniFilter }
        .groupBy(Users.universityId)
        .associate { it[Users.universityId]?.value to ((it[sumKg] ?: 0.0) to it[active].toInt()) }

    val userCount = Users.id.count()
    val registered = Users
        .select(Users.universityId, userCount)
        .where { (Users.role inList listOf(Roles.USER, Roles.UNI_ADMIN)) and uniFilter }
        .groupBy(Users.universityId)
        .associate { it[Users.universityId]?.value to it[userCount].toInt() }

    val universities = if (onlyId == null) Universities.selectAll() else Universities.selectAll().where { Universities.id eq onlyId }
    return universities.map { row ->
        val id = row[Universities.id].value
        val (kg, activeUsers) = totals[id] ?: (0.0 to 0)
        UniversitySummary(
            id = id,
            name = row[Universities.name],
            city = row[Universities.city],
            userCount = registered[id] ?: 0,
            activeUsers = activeUsers,
            totalKg = kg.round3(),
            perUserKg = if (activeUsers == 0) 0.0 else (kg / activeUsers).round3(),
        )
    }.sortedWith(compareByDescending<UniversitySummary> { it.totalKg }.thenByDescending { it.userCount }.thenBy { it.name })
}

fun Route.adminRoutes() {
    get("/overview") {
        val scope = call.adminScope()
        val days = call.periodDays()
        val end = today()
        val start = end.minusDays(days - 1L)
        val overview = dbQuery {
            val unis = universitySummaries(start, end, scope.universityId)
            val sumKg = Entries.co2Kg.sum()
            val uniFilter: Op<Boolean> = scope.universityId?.let { Users.universityId eq EntityID(it, Universities) } ?: Op.TRUE
            val byCategory = Entries.innerJoin(Users).innerJoin(Activities)
                .select(Activities.category, sumKg)
                .where { inPeriod(start, end) and uniFilter }
                .groupBy(Activities.category)
                .map { CategoryValue(it[Activities.category], (it[sumKg] ?: 0.0).round3()) }
                .sortedByDescending { it.kg }
            AdminOverview(
                days = days,
                totalKg = unis.sumOf { it.totalKg }.round3(),
                totalUsers = unis.sumOf { it.userCount },
                activeUsers = unis.sumOf { it.activeUsers },
                universities = unis,
                byCategory = byCategory,
            )
        }
        call.respond(overview)
    }

    get("/universities/{id}") {
        val scope = call.adminScope()
        val uniId = call.parameters["id"]?.toIntOrNull() ?: throw badRequest("Geçersiz üniversite")
        if (!scope.isSuper && scope.universityId != uniId) {
            throw ApiException(HttpStatusCode.Forbidden, "Yalnızca kendi üniversitenizin verisini görebilirsiniz")
        }
        val days = call.periodDays()
        val end = today()
        val start = end.minusDays(days - 1L)

        val detail = dbQuery {
            val summary = universitySummaries(start, end, uniId).firstOrNull()
                ?: throw ApiException(HttpStatusCode.NotFound, "Üniversite bulunamadı")
            val filter = inPeriod(start, end) and (Users.universityId eq EntityID(uniId, Universities))
            val sumKg = Entries.co2Kg.sum()
            val sumQty = Entries.quantity.sum()

            val dailyMap = (Entries innerJoin Users)
                .select(Entries.date, sumKg)
                .where { filter }
                .groupBy(Entries.date)
                .associate { it[Entries.date] to (it[sumKg] ?: 0.0) }
            val daily = (0 until days).map { i ->
                val d = start.plusDays(i.toLong())
                DailyValue(d.toString(), (dailyMap[d] ?: 0.0).round3())
            }

            val joined = Entries.innerJoin(Users).innerJoin(Activities)
            val byCategory = joined
                .select(Activities.category, sumKg)
                .where { filter }
                .groupBy(Activities.category)
                .map { CategoryValue(it[Activities.category], (it[sumKg] ?: 0.0).round3()) }
                .sortedByDescending { it.kg }

            val topActivities = joined
                .select(Activities.code, Activities.name, Activities.emoji, Activities.unit, sumQty, sumKg)
                .where { filter }
                .groupBy(Activities.code, Activities.name, Activities.emoji, Activities.unit)
                .orderBy(sumKg, SortOrder.DESC)
                .limit(10)
                .map {
                    ActivityValue(
                        code = it[Activities.code],
                        name = it[Activities.name],
                        emoji = it[Activities.emoji],
                        unit = it[Activities.unit],
                        quantity = (it[sumQty] ?: 0.0).round3(),
                        kg = (it[sumKg] ?: 0.0).round3(),
                    )
                }

            val activeUsers = Entries.userId.countDistinct()
            val byFaculty = (Entries innerJoin Users)
                .select(Users.faculty, sumKg, activeUsers)
                .where { filter }
                .groupBy(Users.faculty)
                .map {
                    FacultyValue(
                        faculty = it[Users.faculty] ?: "Belirtilmemiş",
                        userCount = it[activeUsers].toInt(),
                        kg = (it[sumKg] ?: 0.0).round3(),
                    )
                }
                .sortedByDescending { it.kg }

            UniversityDetail(days, summary, daily, byCategory, topActivities, byFaculty)
        }
        call.respond(detail)
    }

    post("/universities") {
        call.requireSuperAdmin()
        val req = call.receive<NewUniversityRequest>()
        val name = req.name.trim()
        val city = req.city.trim()
        if (name.length < 3 || city.isEmpty()) throw badRequest("Üniversite adı ve şehir gerekli")
        val created = dbQuery {
            if (!Universities.selectAll().where { Universities.name eq name }.empty()) {
                throw ApiException(HttpStatusCode.Conflict, "Bu üniversite zaten kayıtlı")
            }
            val id = Universities.insertAndGetId {
                it[Universities.name] = name
                it[Universities.city] = city
            }
            Universities.selectAll().where { Universities.id eq id }.single().toUniversityDto()
        }
        call.respond(HttpStatusCode.Created, created)
    }

    put("/activities/{code}") {
        call.requireSuperAdmin()
        val code = call.parameters["code"] ?: throw badRequest("Aktivite kodu gerekli")
        val req = call.receive<FactorUpdateRequest>()
        if (req.factorKg.isNaN() || req.factorKg < -10 || req.factorKg > 100) throw badRequest("Katsayı -10 ile 100 arasında olmalı")
        val updated = dbQuery {
            val n = Activities.update({ Activities.code eq code }) { it[factorKg] = req.factorKg }
            if (n == 0) throw ApiException(HttpStatusCode.NotFound, "Aktivite bulunamadı")
            Activities.selectAll().where { Activities.code eq code }.single().toActivityDto()
        }
        call.respond(updated)
    }
}

/** Ana yöneticinin üniversite yöneticilerini atadığı / kaldırdığı uç noktalar. */
fun Route.uniAdminRoutes() {
    fun org.jetbrains.exposed.sql.ResultRow.toUniAdminDto() = UniAdminDto(
        userId = this[Users.id].value,
        email = this[Users.email],
        fullName = this[Users.fullName],
        universityId = this[Users.universityId]!!.value,
        universityName = this[Universities.name],
    )

    get("/uni-admins") {
        call.requireSuperAdmin()
        val list = dbQuery {
            (Users innerJoin Universities).selectAll()
                .where { Users.role eq Roles.UNI_ADMIN }
                .orderBy(Universities.name to SortOrder.ASC, Users.fullName to SortOrder.ASC)
                .map { it.toUniAdminDto() }
        }
        call.respond(list)
    }

    post("/uni-admins") {
        call.requireSuperAdmin()
        val req = call.receive<NewUniAdminRequest>()
        val email = req.email.trim().lowercase()
        val dto = dbQuery {
            if (Universities.selectAll().where { Universities.id eq req.universityId }.empty()) {
                throw badRequest("Üniversite bulunamadı")
            }
            val user = Users.selectAll().where { Users.email eq email }.singleOrNull()
                ?: throw ApiException(HttpStatusCode.NotFound, "Bu e-postayla kayıtlı kullanıcı yok. Önce uygulamadan kayıt olmalı.")
            if (user[Users.role] == Roles.ADMIN) throw badRequest("Ana yönetici, üniversite yöneticisi yapılamaz")
            val uid = user[Users.id].value
            Users.update({ Users.id eq uid }) {
                it[role] = Roles.UNI_ADMIN
                it[universityId] = EntityID(req.universityId, Universities)
            }
            (Users innerJoin Universities).selectAll().where { Users.id eq uid }.single().toUniAdminDto()
        }
        call.respond(HttpStatusCode.Created, dto)
    }

    delete("/uni-admins/{userId}") {
        call.requireSuperAdmin()
        val uid = call.parameters["userId"]?.toIntOrNull() ?: throw badRequest("Geçersiz kullanıcı")
        dbQuery {
            val n = Users.update({ (Users.id eq uid) and (Users.role eq Roles.UNI_ADMIN) }) { it[role] = Roles.USER }
            if (n == 0) throw ApiException(HttpStatusCode.NotFound, "Üniversite yöneticisi bulunamadı")
        }
        call.respond(HttpStatusCode.NoContent)
    }
}
