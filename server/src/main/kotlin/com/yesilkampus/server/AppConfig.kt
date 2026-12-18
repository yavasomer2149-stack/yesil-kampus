package com.yesilkampus.server

data class AppConfig(
    val port: Int,
    val dbUrl: String,
    val dbUser: String,
    val dbPassword: String,
    val jwtSecret: String,
    val adminEmail: String,
    val adminPassword: String,
) {
    companion object {
        fun fromEnv(): AppConfig {
            val env = System.getenv()
            return AppConfig(
                port = env["PORT"]?.toIntOrNull() ?: 8080,
                // Varsayılan: geliştirme için dosya tabanlı H2. Üretimde DATABASE_URL ile PostgreSQL verin:
                // jdbc:postgresql://localhost:5432/yesilkampus
                dbUrl = env["DATABASE_URL"]
                    ?: "jdbc:h2:file:./data/yesilkampus;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
                dbUser = env["DB_USER"] ?: "sa",
                dbPassword = env["DB_PASSWORD"] ?: "",
                jwtSecret = env["JWT_SECRET"] ?: "gelistirme-icin-gizli-anahtar-uretimde-degistirin",
                adminEmail = env["ADMIN_EMAIL"] ?: "admin@yesilkampus.app",
                adminPassword = env["ADMIN_PASSWORD"] ?: "Admin123!",
            )
        }
    }
}
