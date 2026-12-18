package com.yesilkampus.server.routes

import com.yesilkampus.server.ApiException
import com.yesilkampus.server.AuthResponse
import com.yesilkampus.server.JwtService
import com.yesilkampus.server.LoginRequest
import com.yesilkampus.server.RegisterRequest
import com.yesilkampus.server.badRequest
import com.yesilkampus.server.db.Activities
import com.yesilkampus.server.db.Roles
import com.yesilkampus.server.db.Universities
import com.yesilkampus.server.db.Users
import com.yesilkampus.server.db.dbQuery
import com.yesilkampus.server.db.loadUser
import com.yesilkampus.server.db.toActivityDto
import com.yesilkampus.server.db.toUniversityDto
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.selectAll
import org.mindrot.jbcrypt.BCrypt
import java.time.Instant

private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

fun Route.publicRoutes(jwt: JwtService) {
    get("/universities") {
        call.respond(dbQuery {
            Universities.selectAll().orderBy(Universities.name).map { it.toUniversityDto() }
        })
    }

    get("/activities") {
        call.respond(dbQuery {
            Activities.selectAll().orderBy(Activities.sortOrder).map { it.toActivityDto() }
        })
    }

    route("/auth") {
        post("/register") {
            val req = call.receive<RegisterRequest>()
            val email = req.email.trim().lowercase()
            val fullName = req.fullName.trim()
            if (!EMAIL_REGEX.matches(email)) throw badRequest("Geçerli bir e-posta adresi girin")
            if (req.password.length < 6) throw badRequest("Şifre en az 6 karakter olmalı")
            if (fullName.length < 2) throw badRequest("Ad soyad gerekli")

            val user = dbQuery {
                if (Universities.selectAll().where { Universities.id eq req.universityId }.empty()) {
                    throw badRequest("Üniversite bulunamadı")
                }
                if (!Users.selectAll().where { Users.email eq email }.empty()) {
                    throw ApiException(HttpStatusCode.Conflict, "Bu e-posta ile zaten bir hesap var")
                }
                val id = Users.insertAndGetId {
                    it[Users.email] = email
                    it[passwordHash] = BCrypt.hashpw(req.password, BCrypt.gensalt())
                    it[Users.fullName] = fullName
                    it[universityId] = EntityID(req.universityId, Universities)
                    it[faculty] = req.faculty?.trim()?.takeIf { f -> f.isNotEmpty() }
                    it[role] = Roles.USER
                    it[habits] = "{}"
                    it[createdAt] = Instant.now()
                }
                loadUser(id.value)!!
            }
            call.respond(HttpStatusCode.Created, AuthResponse(jwt.token(user.id, user.role), user))
        }

        post("/login") {
            val req = call.receive<LoginRequest>()
            val email = req.email.trim().lowercase()
            val user = dbQuery {
                val row = Users.selectAll().where { Users.email eq email }.singleOrNull()
                if (row == null || !BCrypt.checkpw(req.password, row[Users.passwordHash])) {
                    throw ApiException(HttpStatusCode.Unauthorized, "E-posta veya şifre hatalı")
                }
                loadUser(row[Users.id].value)!!
            }
            call.respond(AuthResponse(jwt.token(user.id, user.role), user))
        }
    }
}
