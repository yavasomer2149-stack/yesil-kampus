package com.yesilkampus.server

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import java.util.Date

class JwtService(secret: String) {
    private val algorithm = Algorithm.HMAC256(secret)

    val verifier: JWTVerifier = JWT.require(algorithm).withIssuer(ISSUER).build()

    fun token(userId: Int, role: String): String = JWT.create()
        .withIssuer(ISSUER)
        .withClaim("uid", userId)
        .withClaim("role", role)
        .withExpiresAt(Date(System.currentTimeMillis() + VALIDITY_MS))
        .sign(algorithm)

    private companion object {
        const val ISSUER = "yesilkampus"
        const val VALIDITY_MS = 30L * 24 * 60 * 60 * 1000 // 30 gün
    }
}

fun ApplicationCall.userId(): Int =
    principal<JWTPrincipal>()?.payload?.getClaim("uid")?.asInt()
        ?: throw ApiException(io.ktor.http.HttpStatusCode.Unauthorized, "Oturum geçersiz")
