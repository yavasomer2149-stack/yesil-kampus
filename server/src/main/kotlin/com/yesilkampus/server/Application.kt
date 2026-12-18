package com.yesilkampus.server

import com.yesilkampus.server.db.DatabaseFactory
import com.yesilkampus.server.routes.achievementRoutes
import com.yesilkampus.server.routes.adminRoutes
import com.yesilkampus.server.routes.entryRoutes
import com.yesilkampus.server.routes.publicRoutes
import com.yesilkampus.server.routes.uniAdminRoutes
import com.yesilkampus.server.routes.userRoutes
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json

fun main() {
    val config = AppConfig.fromEnv()
    DatabaseFactory.init(config)
    embeddedServer(Netty, port = config.port, host = "0.0.0.0") {
        module(config)
    }.start(wait = true)
}

fun Application.module(config: AppConfig) {
    install(CallLogging)
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        })
    }
    install(StatusPages) {
        exception<ApiException> { call, e ->
            call.respond(e.status, ErrorResponse(e.message ?: "Hata"))
        }
        exception<BadRequestException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse("Geçersiz istek"))
        }
        exception<Throwable> { call, e ->
            call.application.log.error("Beklenmeyen hata", e)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Sunucu hatası"))
        }
    }

    val jwtService = JwtService(config.jwtSecret)
    install(Authentication) {
        jwt("auth") {
            verifier(jwtService.verifier)
            validate { credential ->
                if (credential.payload.getClaim("uid").asInt() != null) JWTPrincipal(credential.payload) else null
            }
            challenge { _, _ ->
                call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Oturum süresi doldu, lütfen tekrar giriş yapın"))
            }
        }
    }

    routing {
        get("/") { call.respondText("Yeşil Kampüs API çalışıyor 🌿") }
        publicRoutes(jwtService)
        authenticate("auth") {
            userRoutes()
            achievementRoutes()
            entryRoutes()
            route("/admin") {
                adminRoutes()
                uniAdminRoutes()
            }
        }
    }
}
