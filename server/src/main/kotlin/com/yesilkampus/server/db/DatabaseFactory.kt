package com.yesilkampus.server.db

import com.yesilkampus.server.AppConfig
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.Transaction
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import java.time.LocalDate
import java.time.ZoneId

object DatabaseFactory {
    fun init(config: AppConfig) {
        val hikari = HikariConfig().apply {
            jdbcUrl = config.dbUrl
            username = config.dbUser
            password = config.dbPassword
            driverClassName = if (config.dbUrl.startsWith("jdbc:postgresql")) "org.postgresql.Driver" else "org.h2.Driver"
            maximumPoolSize = 10
        }
        Database.connect(HikariDataSource(hikari))
        transaction {
            SchemaUtils.createMissingTablesAndColumns(Universities, Users, Activities, Entries)
            Seed.run(config)
        }
    }
}

suspend fun <T> dbQuery(block: suspend Transaction.() -> T): T =
    newSuspendedTransaction(Dispatchers.IO) { block() }

val TURKEY: ZoneId = ZoneId.of("Europe/Istanbul")
fun today(): LocalDate = LocalDate.now(TURKEY)

fun Double.round3(): Double = Math.round(this * 1000.0) / 1000.0
