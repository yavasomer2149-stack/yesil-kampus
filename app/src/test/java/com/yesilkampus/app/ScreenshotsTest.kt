package com.yesilkampus.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.yesilkampus.app.data.AchievementsResponse
import com.yesilkampus.app.data.ActivityDto
import com.yesilkampus.app.data.BadgeDto
import com.yesilkampus.app.data.ReminderSettings
import com.yesilkampus.app.data.UniAdminDto
import com.yesilkampus.app.ui.admin.UniAdminsContent
import com.yesilkampus.app.ui.admin.UniAdminsUiState
import com.yesilkampus.app.data.ActivityValue
import com.yesilkampus.app.data.AdminOverview
import com.yesilkampus.app.data.CategoryValue
import com.yesilkampus.app.data.DailyValue
import com.yesilkampus.app.data.FacultyValue
import com.yesilkampus.app.data.MyStatsResponse
import com.yesilkampus.app.data.UniversityDetail
import com.yesilkampus.app.data.UniversityDto
import com.yesilkampus.app.data.UniversitySummary
import com.yesilkampus.app.data.UserDto
import com.yesilkampus.app.ui.AppBottomBar
import com.yesilkampus.app.ui.FormState
import com.yesilkampus.app.ui.admin.AdminContent
import com.yesilkampus.app.ui.admin.AdminUiState
import com.yesilkampus.app.ui.admin.AdminUniversityContent
import com.yesilkampus.app.ui.admin.UniversityDetailState
import com.yesilkampus.app.ui.appTabs
import com.yesilkampus.app.ui.auth.HabitsScreen
import com.yesilkampus.app.ui.auth.LoginContent
import com.yesilkampus.app.ui.auth.RegisterContent
import com.yesilkampus.app.ui.home.HomeContent
import com.yesilkampus.app.ui.home.HomeUiState
import com.yesilkampus.app.ui.profile.ProfileScreen
import com.yesilkampus.app.ui.stats.StatsContent
import com.yesilkampus.app.ui.stats.StatsUiState
import com.yesilkampus.app.ui.theme.YesilKampusTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * Ekranları emülatörsüz PNG'ye çizer:  ./gradlew :app:recordPaparazziDebug
 * Çıktı: app/src/test/snapshots/images/
 */
class ScreenshotsTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6,
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    /** Ekranı verilen yükseklikte (dp) çizer; uzun ekranlar baştan sona görünsün diye. */
    private fun shot(name: String, heightDp: Int, content: @Composable () -> Unit) {
        val base = DeviceConfig.PIXEL_6
        val px = (heightDp * base.density.dpiValue / 160f).toInt()
        paparazzi.unsafeUpdateConfig(deviceConfig = base.copy(screenHeight = px, softButtons = false))
        paparazzi.snapshot(name) {
            YesilKampusTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }

    // ---------- Örnek veri ----------

    private val banu = UniversityDto(1, "Bandırma Onyedi Eylül Üniversitesi", "Balıkesir")
    private val user = UserDto(
        id = 7, email = "ayse.yilmaz@ornek.com", fullName = "Ayşe Yılmaz",
        universityId = 1, universityName = banu.name, faculty = "Mühendislik ve Doğa Bilimleri Fakültesi",
        role = "USER",
        habits = mapOf(
            "transport" to "bus", "smoking" to "yes", "coffee" to "1-2", "tea" to "yes",
            "diet" to "mixed", "plastic" to "yes", "ac" to "no",
        ),
        onboarded = true,
    )

    private fun act(code: String, cat: String, name: String, unit: String, f: Double, e: String,
                    step: Double = 1.0, key: String? = null, values: String? = null) =
        ActivityDto(code, cat, name, unit, f, e, step, key, values?.split(",") ?: emptyList())

    private val activities = listOf(
        act("car_km", "TRANSPORT", "Otomobil", "km", 0.170, "🚗", key = "transport", values = "car,mixed"),
        act("taxi_km", "TRANSPORT", "Taksi", "km", 0.200, "🚕", key = "transport", values = "car,mixed"),
        act("bus_km", "TRANSPORT", "Otobüs / servis", "km", 0.100, "🚌", key = "transport", values = "bus,mixed"),
        act("motorcycle_km", "TRANSPORT", "Motosiklet", "km", 0.110, "🏍️", key = "transport", values = "motorcycle,mixed"),
        act("train_km", "TRANSPORT", "Tren / raylı sistem", "km", 0.035, "🚆", key = "transport", values = "mixed"),
        act("walk_km", "TRANSPORT", "Yürüyüş / bisiklet", "km", 0.0, "🚲", key = "transport", values = "walk,mixed"),
        act("coffee_cup", "FOOD", "Kahve", "fincan", 0.210, "☕", key = "coffee", values = "1-2,3+"),
        act("tea_cup", "FOOD", "Çay", "bardak", 0.020, "🍵", key = "tea", values = "yes"),
        act("red_meat_meal", "FOOD", "Kırmızı etli öğün", "öğün", 3.0, "🥩", key = "diet", values = "meat,mixed"),
        act("chicken_meal", "FOOD", "Tavuklu öğün", "öğün", 1.0, "🍗", key = "diet", values = "meat,mixed"),
        act("veg_meal", "FOOD", "Vejetaryen öğün", "öğün", 0.5, "🥗", key = "diet", values = "vegetarian,mixed"),
        act("fast_food", "FOOD", "Paket / fast food", "porsiyon", 1.5, "🍔"),
        act("plastic_bottle", "FOOD", "Pet şişe su", "şişe", 0.080, "🧴", key = "plastic", values = "yes"),
        act("phone_charge", "ENERGY", "Telefon şarjı", "şarj", 0.006, "📱"),
        act("laptop_hour", "ENERGY", "Bilgisayar kullanımı", "saat", 0.025, "💻"),
        act("ac_hour", "ENERGY", "Klima / ısıtıcı", "saat", 0.600, "❄️", key = "ac", values = "yes"),
        act("shower_min", "ENERGY", "Sıcak duş", "dakika", 0.050, "🚿", step = 5.0),
        act("washing_load", "ENERGY", "Çamaşır makinesi", "yıkama", 0.350, "🧺"),
        act("cigarette", "WASTE", "Sigara", "adet", 0.014, "🚬", key = "smoking", values = "yes"),
        act("paper_cup", "WASTE", "Karton bardak", "adet", 0.110, "🥤"),
        act("plastic_bag", "WASTE", "Plastik poşet", "adet", 0.033, "🛍️"),
        act("print_page", "WASTE", "Kâğıt çıktı", "sayfa", 0.005, "🖨️", step = 5.0),
        act("recycled_item", "WASTE", "Geri dönüşüme atılan", "adet", -0.030, "♻️"),
    )

    private val today: LocalDate = LocalDate.now(java.time.ZoneId.of("Europe/Istanbul"))
    private fun days(values: List<Double>) =
        values.mapIndexed { i, v -> DailyValue(today.minusDays((values.size - 1 - i).toLong()).toString(), v) }

    private fun uni(id: Int, name: String, city: String, users: Int, active: Int, kg: Double) =
        UniversitySummary(id, name, city, users, active, kg, if (active == 0) 0.0 else kg / active)

    private val universities = listOf(
        uni(1, banu.name, "Balıkesir", 412, 268, 18_420.5),
        uni(2, "Balıkesir Üniversitesi", "Balıkesir", 296, 171, 12_310.2),
        uni(3, "Çanakkale Onsekiz Mart Üniversitesi", "Çanakkale", 188, 102, 7_904.8),
        uni(4, "Bursa Uludağ Üniversitesi", "Bursa", 151, 77, 6_120.0),
        uni(5, "Bursa Teknik Üniversitesi", "Bursa", 64, 31, 2_240.4),
        uni(6, "Ege Üniversitesi", "İzmir", 40, 18, 1_310.9),
        uni(7, "Marmara Üniversitesi", "İstanbul", 22, 9, 655.3),
        uni(8, "Ankara Üniversitesi", "Ankara", 5, 0, 0.0),
    )

    // ---------- Ekranlar ----------

    private fun badge(code: String, emoji: String, title: String, desc: String, earnedOn: String?, progress: Double, text: String) =
        BadgeDto(code, emoji, title, desc, earnedOn != null, earnedOn, progress, text)

    private val achievements = AchievementsResponse(
        currentStreak = 12, longestStreak = 12, loggedDays = 19, loggedToday = true,
        badges = listOf(
            badge("first_step", "🌱", "İlk adım", "İlk kaydını gir", today.minusDays(24).toString(), 1.0, "1/1 gün"),
            badge("streak_7", "🔥", "Bir hafta seri", "7 gün üst üste kayıt gir", today.minusDays(5).toString(), 1.0, "7/7 gün"),
            badge("streak_30", "🏆", "30 günlük seri", "30 gün üst üste kayıt gir", null, 0.4, "12/30 gün"),
            badge("smoke_free_7", "🚭", "Bir hafta sigarasız", "7 gün üst üste sigarasız gün kaydet", null, 0.43, "3/7 gün"),
            badge("plastic_free_7", "🌊", "Plastiksiz hafta", "7 gün üst üste pet şişe, poşet ve karton bardak kullanma", null, 0.71, "5/7 gün"),
            badge("green_commuter", "🚲", "Yeşil ulaşım", "Toplam 50 km yürü ya da bisiklet sür", null, 0.36, "18/50 km"),
            badge("recycler", "♻️", "Geri dönüşüm kahramanı", "50 atığı geri dönüşüme at", null, 0.12, "6/50 adet"),
            badge("low_carbon_5", "🍃", "Düşük karbon", "5 gün 2 kg CO₂e'nin altında kal", today.minusDays(2).toString(), 1.0, "5/5 gün"),
        ),
    )

    @Test
    fun s01_login() = shot("01_giris", 820) {
        LoginContent(FormState(), onLogin = { _, _ -> }, onRegisterClick = {}, initialEmail = "ayse.yilmaz@ornek.com")
    }

    @Test
    fun s02_register() = shot("02_kayit", 820) {
        RegisterContent(
            FormState(), listOf(banu), onRegister = { _, _, _, _, _ -> }, onLoginClick = {},
            initialFullName = "Ayşe Yılmaz", initialEmail = "ayse.yilmaz@ornek.com",
            initialUniversityId = 1, initialFaculty = "Mühendislik ve Doğa Bilimleri Fakültesi",
        )
    }

    @Test
    fun s03_habits() = shot("03_aliskanliklar", 1500) {
        HabitsScreen(
            initial = user.habits - "ac" - "plastic", onboarding = true, form = FormState(),
            onSave = {}, onBack = null,
        )
    }

    @Test
    fun s04_home() = shot("04_bugun", 1830) {
        HomeContent(
            user = user,
            state = HomeUiState(
                date = today, loading = false, activities = activities, uniAvgKg = 2.41, streak = 12,
                quantities = mapOf(
                    "bus_km" to 12.0, "coffee_cup" to 2.0, "tea_cup" to 4.0, "chicken_meal" to 1.0,
                    "plastic_bottle" to 1.0, "phone_charge" to 1.0, "laptop_hour" to 5.0,
                    "shower_min" to 10.0, "cigarette" to 6.0, "paper_cup" to 1.0,
                ),
            ),
            onRetry = {}, onShiftDay = {}, onSetQuantity = { _, _ -> },
        )
    }

    @Test
    fun s05_stats() = shot("05_istatistik", 2080) {
        StatsContent(
            StatsUiState(
                days = 7, loading = false,
                stats = MyStatsResponse(
                    days = 7, todayKg = 2.03, periodKg = 15.62, dailyAvgKg = 2.23,
                    daily = days(listOf(2.6, 1.9, 3.4, 2.1, 0.0, 1.6, 2.03)),
                    byCategory = listOf(
                        CategoryValue("FOOD", 7.10), CategoryValue("TRANSPORT", 5.40),
                        CategoryValue("ENERGY", 2.12), CategoryValue("WASTE", 1.00),
                    ),
                    universityDailyAvgKg = 2.41,
                ),
                achievements = achievements,
            ),
            onDays = {}, onRetry = {},
        )
    }

    @Test
    fun s06_profile() = shot("06_profil", 960) {
        ProfileScreen(
            user = user, reminder = ReminderSettings(enabled = true, hour = 20, minute = 30),
            onReminderToggle = {}, onReminderTime = { _, _ -> }, onEditHabits = {}, onLogout = {},
        )
    }

    @Test
    fun s07_admin() = shot("07_yonetim", 1700) {
        AdminContent(
            state = AdminUiState(
                days = 30, loading = false,
                overview = AdminOverview(
                    days = 30,
                    totalKg = universities.sumOf { it.totalKg },
                    totalUsers = universities.sumOf { it.userCount },
                    activeUsers = universities.sumOf { it.activeUsers },
                    universities = universities,
                    byCategory = listOf(
                        CategoryValue("TRANSPORT", 19_840.0), CategoryValue("FOOD", 17_220.0),
                        CategoryValue("ENERGY", 8_105.0), CategoryValue("WASTE", 3_797.1),
                    ),
                ),
            ),
            onReload = {}, onDays = {}, onQuery = {}, onToggleOnlyActive = {}, onUniversityClick = {},
        )
    }

    @Test
    fun s08_admin_university() = shot("08_universite_detay", 1440) {
        AdminUniversityContent(
            state = UniversityDetailState(
                days = 30, loading = false,
                detail = UniversityDetail(
                    days = 30,
                    university = universities.first(),
                    daily = days((1..30).map { 480.0 + 180 * kotlin.math.sin(it / 2.3) + (it % 7) * 22 }),
                    byCategory = listOf(
                        CategoryValue("TRANSPORT", 7_610.0), CategoryValue("FOOD", 6_480.2),
                        CategoryValue("ENERGY", 2_940.3), CategoryValue("WASTE", 1_390.0),
                    ),
                    topActivities = listOf(
                        ActivityValue("bus_km", "Otobüs / servis", "🚌", "km", 41_200.0, 4_120.0),
                        ActivityValue("red_meat_meal", "Kırmızı etli öğün", "🥩", "öğün", 1_180.0, 3_540.0),
                        ActivityValue("car_km", "Otomobil", "🚗", "km", 18_600.0, 3_162.0),
                        ActivityValue("chicken_meal", "Tavuklu öğün", "🍗", "öğün", 1_620.0, 1_620.0),
                        ActivityValue("coffee_cup", "Kahve", "☕", "fincan", 6_400.0, 1_344.0),
                    ),
                    byFaculty = listOf(
                        FacultyValue("Mühendislik ve Doğa Bilimleri Fakültesi", 84, 6_210.0),
                        FacultyValue("Denizcilik Fakültesi", 61, 4_330.6),
                        FacultyValue("İktisadi ve İdari Bilimler Fakültesi", 52, 3_402.1),
                        FacultyValue("Sağlık Bilimleri Fakültesi", 39, 2_655.8),
                        FacultyValue("Belirtilmemiş", 32, 1_822.0),
                    ),
                ),
            ),
            onBack = {}, onRetry = {}, onDays = {},
        )
    }

    @Test
    fun s09_uni_admins() = shot("09_universite_yoneticileri", 900) {
        UniAdminsContent(
            state = UniAdminsUiState(
                loading = false,
                universities = listOf(banu, UniversityDto(2, "Balıkesir Üniversitesi", "Balıkesir")),
                info = "Mert Aydın, Balıkesir Üniversitesi yöneticisi yapıldı",
                admins = listOf(
                    UniAdminDto(31, "surdurulebilirlik@ornek.com", "Elif Şahin", 1, banu.name),
                    UniAdminDto(44, "mert.aydin@ornek.com", "Mert Aydın", 2, "Balıkesir Üniversitesi"),
                ),
            ),
            onBack = {}, onAdd = { _, _, _ -> }, onRemove = {},
            initialEmail = "cevre.ofisi@ornek.com", initialUniversityId = 1,
        )
    }

    @Test
    fun s10_uni_admin_view() = shot("10_universite_yoneticisi_paneli", 640) {
        AdminUniversityContent(
            state = UniversityDetailState(
                days = 30, loading = false,
                detail = UniversityDetail(
                    days = 30, university = universities.first(),
                    daily = days((1..30).map { 480.0 + 180 * kotlin.math.sin(it / 2.3) + (it % 7) * 22 }),
                    byCategory = emptyList(), topActivities = emptyList(), byFaculty = emptyList(),
                ),
            ),
            onBack = null, onRetry = {}, onDays = {},
        )
    }

    // ---------- Alt menü çubukları (galeride ekranların altına sabitlenir) ----------

    @Test
    fun bar_user_today() = shot("bar_kullanici_bugun", 480) { AppBottomBar(appTabs(false), "today") {} }

    @Test
    fun bar_user_stats() = shot("bar_kullanici_istatistik", 480) { AppBottomBar(appTabs(false), "stats") {} }

    @Test
    fun bar_user_profile() = shot("bar_kullanici_profil", 480) { AppBottomBar(appTabs(false), "profile") {} }

    @Test
    fun bar_uni_admin() = shot("bar_universite_yoneticisi", 480) { AppBottomBar(appTabs(false, isUniAdmin = true), "admin") {} }

    @Test
    fun bar_admin() = shot("bar_yonetici", 480) { AppBottomBar(appTabs(true), "admin") {} }
}
