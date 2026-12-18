package com.yesilkampus.server.db

import com.yesilkampus.server.AppConfig
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.mindrot.jbcrypt.BCrypt
import org.slf4j.LoggerFactory
import java.time.Instant

object Seed {
    private val log = LoggerFactory.getLogger("Seed")

    fun run(config: AppConfig) {
        seedUniversities()
        seedActivities()
        seedAdmin(config)
    }

    private fun seedUniversities() {
        val existing = Universities.selectAll().map { it[Universities.name] }.toSet()
        UNIVERSITIES.filter { it.first !in existing }.forEach { (name, city) ->
            Universities.insert {
                it[Universities.name] = name
                it[Universities.city] = city
            }
        }
    }

    /** Yalnızca eksik aktiviteleri ekler; yöneticinin değiştirdiği katsayıların üzerine yazmaz. */
    private fun seedActivities() {
        val existing = Activities.selectAll().map { it[Activities.code] }.toSet()
        ACTIVITIES.forEachIndexed { index, a ->
            if (a.code in existing) return@forEachIndexed
            Activities.insert {
                it[code] = a.code
                it[category] = a.category
                it[name] = a.name
                it[unit] = a.unit
                it[factorKg] = a.factorKg
                it[emoji] = a.emoji
                it[step] = a.step
                it[habitKey] = a.habitKey
                it[habitValues] = a.habitValues
                it[sortOrder] = index
            }
        }
    }

    private fun seedAdmin(config: AppConfig) {
        val email = config.adminEmail.lowercase()
        if (!Users.selectAll().where { Users.email eq email }.empty()) return
        Users.insert {
            it[Users.email] = email
            it[passwordHash] = BCrypt.hashpw(config.adminPassword, BCrypt.gensalt())
            it[fullName] = "Sistem Yöneticisi"
            it[role] = Roles.ADMIN
            it[habits] = "{}"
            it[createdAt] = Instant.now()
        }
        log.warn("Yönetici hesabı oluşturuldu: {} (şifreyi ADMIN_PASSWORD ile değiştirin)", email)
    }

    private data class SeedActivity(
        val code: String,
        val category: String,
        val name: String,
        val unit: String,
        val factorKg: Double,
        val emoji: String,
        val step: Double = 1.0,
        val habitKey: String? = null,
        val habitValues: String? = null,
    )

    /*
     * Katsayılar kg CO2e / birim cinsinden, kamuya açık kaynaklardan (DEFRA/BEIS dönüşüm
     * faktörleri, Our World in Data gıda emisyonları, Türkiye elektrik şebekesi ~0,44 kg/kWh)
     * yuvarlanmış YAKLAŞIK değerlerdir. Yönetim panelinden güncellenebilir.
     */
    private val ACTIVITIES = listOf(
        // Ulaşım
        SeedActivity("car_km", "TRANSPORT", "Otomobil", "km", 0.170, "🚗", 1.0, "transport", "car,mixed"),
        SeedActivity("taxi_km", "TRANSPORT", "Taksi", "km", 0.200, "🚕", 1.0, "transport", "car,mixed"),
        SeedActivity("bus_km", "TRANSPORT", "Otobüs / servis", "km", 0.100, "🚌", 1.0, "transport", "bus,mixed"),
        SeedActivity("motorcycle_km", "TRANSPORT", "Motosiklet", "km", 0.110, "🏍️", 1.0, "transport", "motorcycle,mixed"),
        SeedActivity("train_km", "TRANSPORT", "Tren / raylı sistem", "km", 0.035, "🚆", 1.0, "transport", "mixed"),
        SeedActivity("walk_km", "TRANSPORT", "Yürüyüş / bisiklet", "km", 0.0, "🚲", 1.0, "transport", "walk,mixed"),
        // Yeme-içme
        SeedActivity("coffee_cup", "FOOD", "Kahve", "fincan", 0.210, "☕", 1.0, "coffee", "1-2,3+"),
        SeedActivity("tea_cup", "FOOD", "Çay", "bardak", 0.020, "🍵", 1.0, "tea", "yes"),
        SeedActivity("red_meat_meal", "FOOD", "Kırmızı etli öğün", "öğün", 3.000, "🥩", 1.0, "diet", "meat,mixed"),
        SeedActivity("chicken_meal", "FOOD", "Tavuklu öğün", "öğün", 1.000, "🍗", 1.0, "diet", "meat,mixed"),
        SeedActivity("veg_meal", "FOOD", "Vejetaryen öğün", "öğün", 0.500, "🥗", 1.0, "diet", "vegetarian,mixed"),
        SeedActivity("fast_food", "FOOD", "Paket / fast food", "porsiyon", 1.500, "🍔", 1.0),
        SeedActivity("plastic_bottle", "FOOD", "Pet şişe su", "şişe", 0.080, "🧴", 1.0, "plastic", "yes"),
        // Enerji & cihaz
        SeedActivity("phone_charge", "ENERGY", "Telefon şarjı", "şarj", 0.006, "📱"),
        SeedActivity("laptop_hour", "ENERGY", "Bilgisayar kullanımı", "saat", 0.025, "💻"),
        SeedActivity("ac_hour", "ENERGY", "Klima / ısıtıcı", "saat", 0.600, "❄️", 1.0, "ac", "yes"),
        SeedActivity("shower_min", "ENERGY", "Sıcak duş", "dakika", 0.050, "🚿", 5.0),
        SeedActivity("washing_load", "ENERGY", "Çamaşır makinesi", "yıkama", 0.350, "🧺"),
        // Tüketim & atık
        SeedActivity("cigarette", "WASTE", "Sigara", "adet", 0.014, "🚬", 1.0, "smoking", "yes"),
        SeedActivity("paper_cup", "WASTE", "Karton bardak", "adet", 0.110, "🥤"),
        SeedActivity("plastic_bag", "WASTE", "Plastik poşet", "adet", 0.033, "🛍️"),
        SeedActivity("print_page", "WASTE", "Kâğıt çıktı", "sayfa", 0.005, "🖨️", 5.0),
        SeedActivity("recycled_item", "WASTE", "Geri dönüşüme atılan", "adet", -0.030, "♻️"),
    )

    private val UNIVERSITIES = listOf(
        "Bandırma Onyedi Eylül Üniversitesi" to "Balıkesir",
        "Balıkesir Üniversitesi" to "Balıkesir",
        "Çanakkale Onsekiz Mart Üniversitesi" to "Çanakkale",
        "Bursa Uludağ Üniversitesi" to "Bursa",
        "Bursa Teknik Üniversitesi" to "Bursa",
        "İstanbul Üniversitesi" to "İstanbul",
        "İstanbul Teknik Üniversitesi" to "İstanbul",
        "Boğaziçi Üniversitesi" to "İstanbul",
        "Yıldız Teknik Üniversitesi" to "İstanbul",
        "Marmara Üniversitesi" to "İstanbul",
        "Ankara Üniversitesi" to "Ankara",
        "Orta Doğu Teknik Üniversitesi" to "Ankara",
        "Hacettepe Üniversitesi" to "Ankara",
        "Gazi Üniversitesi" to "Ankara",
        "Ege Üniversitesi" to "İzmir",
        "Dokuz Eylül Üniversitesi" to "İzmir",
        "İzmir Yüksek Teknoloji Enstitüsü" to "İzmir",
        "Kocaeli Üniversitesi" to "Kocaeli",
        "Sakarya Üniversitesi" to "Sakarya",
        "Eskişehir Teknik Üniversitesi" to "Eskişehir",
        "Anadolu Üniversitesi" to "Eskişehir",
        "Akdeniz Üniversitesi" to "Antalya",
        "Pamukkale Üniversitesi" to "Denizli",
        "Manisa Celal Bayar Üniversitesi" to "Manisa",
        "Selçuk Üniversitesi" to "Konya",
        "Erciyes Üniversitesi" to "Kayseri",
        "Atatürk Üniversitesi" to "Erzurum",
        "Karadeniz Teknik Üniversitesi" to "Trabzon",
        "Ondokuz Mayıs Üniversitesi" to "Samsun",
        "Çukurova Üniversitesi" to "Adana",
        "Trakya Üniversitesi" to "Edirne",
        "Tekirdağ Namık Kemal Üniversitesi" to "Tekirdağ",
        "Kütahya Dumlupınar Üniversitesi" to "Kütahya",
        "Süleyman Demirel Üniversitesi" to "Isparta",
        "Muğla Sıtkı Koçman Üniversitesi" to "Muğla",
        "Aydın Adnan Menderes Üniversitesi" to "Aydın",
        "Fırat Üniversitesi" to "Elazığ",
        "İnönü Üniversitesi" to "Malatya",
        "Dicle Üniversitesi" to "Diyarbakır",
        "Gaziantep Üniversitesi" to "Gaziantep",
    )
}
