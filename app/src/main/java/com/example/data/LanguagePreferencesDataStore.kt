package com.example.data

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.languageDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "megachat_language_preferences"
)

enum class LanguageRegionCategory(val label: String) {
    ALL("All Languages 🌍"),
    SOUTHERN_AFRICA("Southern Africa 🇧🇼"),
    AFRICA("Pan-Africa 🌍"),
    GLOBAL("World Languages 🌐")
}

data class LocalizedUiStrings(
    val settingsTitle: String,
    val appLanguageTitle: String,
    val accountTitle: String,
    val privacyTitle: String,
    val chatsTitle: String,
    val notificationsTitle: String,
    val storageTitle: String,
    val helpTitle: String,
    val inviteFriendTitle: String,
    val logoutTitle: String,
    val updatesTab: String,
    val channelsTab: String,
    val peepsTab: String,
    val chatsTab: String,
    val profileTab: String,
    val searchPlaceholder: String,
    val selectedBadgeText: String
)

data class AppLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val countryOrRegion: String,
    val flagEmoji: String,
    val category: LanguageRegionCategory,
    val sampleGreeting: String,
    val localizedStrings: LocalizedUiStrings
) {
    companion object {
        val ENGLISH_STRINGS = LocalizedUiStrings(
            settingsTitle = "Settings",
            appLanguageTitle = "App language",
            accountTitle = "Account",
            privacyTitle = "Privacy",
            chatsTitle = "Chats",
            notificationsTitle = "Notifications",
            storageTitle = "Storage and data",
            helpTitle = "Help and feedback",
            inviteFriendTitle = "Invite a friend",
            logoutTitle = "Log out",
            updatesTab = "Updates",
            channelsTab = "Waves",
            peepsTab = "Peeps",
            chatsTab = "Chats",
            profileTab = "Profile",
            searchPlaceholder = "Search languages (e.g. Setswana, English, Zulu)...",
            selectedBadgeText = "Selected"
        )

        val SETSWANA_STRINGS = LocalizedUiStrings(
            settingsTitle = "Dipaakanyo",
            appLanguageTitle = "Puo ya tiriso",
            accountTitle = "Akhaonte",
            privacyTitle = "Sephiri",
            chatsTitle = "Dipuisano",
            notificationsTitle = "Dikitsiso",
            storageTitle = "Polokelo le data",
            helpTitle = "Thuso le maikutlo",
            inviteFriendTitle = "Laletsa tsala",
            logoutTitle = "Tswa mo tirisong",
            updatesTab = "Dikgang",
            channelsTab = "Metlhale",
            peepsTab = "Ditsala",
            chatsTab = "Dipuisano",
            profileTab = "Porofaele",
            searchPlaceholder = "Batla dipuo (sekai: Setswana, Sekgoa)...",
            selectedBadgeText = "E tlhophilwe"
        )

        val ENGLISH = AppLanguage(
            code = "en",
            englishName = "English",
            nativeName = "English",
            countryOrRegion = "Botswana / International",
            flagEmoji = "🇬🇧",
            category = LanguageRegionCategory.SOUTHERN_AFRICA,
            sampleGreeting = "Hello! Welcome to MegaChat Go ⚡",
            localizedStrings = ENGLISH_STRINGS
        )

        val SETSWANA = AppLanguage(
            code = "tn",
            englishName = "Setswana",
            nativeName = "Setswana (Puo ya Setswana)",
            countryOrRegion = "Botswana / South Africa",
            flagEmoji = "🇧🇼",
            category = LanguageRegionCategory.SOUTHERN_AFRICA,
            sampleGreeting = "Dumela! Amogelesega mo MegaChat Go 🇧🇼💜",
            localizedStrings = SETSWANA_STRINGS
        )

        val ALL_LANGUAGES: List<AppLanguage> = listOf(
            ENGLISH,
            SETSWANA,
            AppLanguage(
                code = "kck",
                englishName = "Kalanga",
                nativeName = "Ikalanga",
                countryOrRegion = "Botswana / Zimbabwe",
                flagEmoji = "🇧🇼",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Dumilani!atihanganiseni ku MegaChat Go 🇧🇼",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Ndongoloso",
                    appLanguageTitle = "Lulimi lwe App",
                    chatsTitle = "Zwiambaro",
                    peepsTab = "Banhu",
                    selectedBadgeText = "Yakakhetwa"
                )
            ),
            AppLanguage(
                code = "zu",
                englishName = "Zulu",
                nativeName = "isiZulu",
                countryOrRegion = "South Africa",
                flagEmoji = "🇿🇦",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Sawubona! Siyakwamukela ku-MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Izilungiselelo",
                    appLanguageTitle = "Ulimi lohlelo",
                    accountTitle = "I-akhawunti",
                    privacyTitle = "Ubumfihlo",
                    chatsTitle = "Izingxoxo",
                    notificationsTitle = "Izaziso",
                    storageTitle = "Isitoreji nedatha",
                    helpTitle = "Usizo nempendulo",
                    inviteFriendTitle = "Mema umngani",
                    logoutTitle = "Phuma",
                    selectedBadgeText = "Kukhethiwe"
                )
            ),
            AppLanguage(
                code = "xh",
                englishName = "Xhosa",
                nativeName = "isiXhosa",
                countryOrRegion = "South Africa",
                flagEmoji = "🇿🇦",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Molo! Wamkelekile ku-MegaChat Go 💜",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Iisetingi",
                    appLanguageTitle = "Ulwimi lwe-App",
                    accountTitle = "I-akhawunti",
                    privacyTitle = "Ubumfihlo",
                    chatsTitle = "Iincoko",
                    notificationsTitle = "Izaziso",
                    helpTitle = "Uncedo",
                    inviteFriendTitle = "Memela umhlobo",
                    logoutTitle = "Phuma",
                    selectedBadgeText = "Ikhethiwe"
                )
            ),
            AppLanguage(
                code = "st",
                englishName = "Sesotho",
                nativeName = "Sesotho",
                countryOrRegion = "Lesotho / South Africa",
                flagEmoji = "🇱🇸",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Lumela! Rea u amohela ho MegaChat Go 🇱🇸",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Litlhophiso",
                    appLanguageTitle = "Puo ea App",
                    accountTitle = "Ak'haonte",
                    privacyTitle = "Lekunutu",
                    chatsTitle = "Meqoqo",
                    notificationsTitle = "Litsebiso",
                    helpTitle = "Thuso",
                    inviteFriendTitle = "Mema motsoalle",
                    logoutTitle = "Tsoa",
                    selectedBadgeText = "E khethiloeng"
                )
            ),
            AppLanguage(
                code = "nso",
                englishName = "Sepedi",
                nativeName = "Sepedi (Sesotho sa Leboa)",
                countryOrRegion = "South Africa / Botswana",
                flagEmoji = "🇿🇦",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Thobela! O amogetšwe go MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Dipeakanyo",
                    appLanguageTitle = "Polelo ya App",
                    chatsTitle = "Dipoledišano",
                    selectedBadgeText = "E kgethilwe"
                )
            ),
            AppLanguage(
                code = "af",
                englishName = "Afrikaans",
                nativeName = "Afrikaans",
                countryOrRegion = "South Africa / Namibia",
                flagEmoji = "🇿🇦",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Hallo! Welkom by MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Instellings",
                    appLanguageTitle = "Programtaal",
                    accountTitle = "Rekening",
                    privacyTitle = "Privaatheid",
                    chatsTitle = "Kletse",
                    notificationsTitle = "Kennisgewings",
                    storageTitle = "Berging en data",
                    helpTitle = "Hulp en terugvoer",
                    inviteFriendTitle = "Nooi 'n vriend",
                    logoutTitle = "Meld af",
                    selectedBadgeText = "Gekies"
                )
            ),
            AppLanguage(
                code = "sn",
                englishName = "Shona",
                nativeName = "ChiShona",
                countryOrRegion = "Zimbabwe",
                flagEmoji = "🇿🇼",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Mhoro! Titambire paMegaChat Go 🇿🇼",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Zvirongwa",
                    appLanguageTitle = "Mutauro weApp",
                    chatsTitle = "Hurukuro",
                    helpTitle = "Rubatsiro",
                    inviteFriendTitle = "Koka shamwari",
                    selectedBadgeText = "Yakasarudzwa"
                )
            ),
            AppLanguage(
                code = "ny",
                englishName = "Chichewa",
                nativeName = "Chichewa (Chinyanja)",
                countryOrRegion = "Malawi / Zambia",
                flagEmoji = "🇲🇼",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Moni! Takulandirani ku MegaChat Go 🇲🇼",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Zosintha",
                    appLanguageTitle = "Chiyankhulo cha App",
                    chatsTitle = "Macheza",
                    selectedBadgeText = "Chosankhidwa"
                )
            ),
            AppLanguage(
                code = "bem",
                englishName = "Bemba",
                nativeName = "Ichibemba",
                countryOrRegion = "Zambia",
                flagEmoji = "🇿🇲",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Mwapoleni! Mwaiseni ku MegaChat Go 🇿🇲",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Ifyakupanga",
                    appLanguageTitle = "Ululimi lwa App",
                    chatsTitle = "Ukanshanya",
                    selectedBadgeText = "Casalwa"
                )
            ),
            AppLanguage(
                code = "kj",
                englishName = "Oshiwambo",
                nativeName = "Oshiwambo",
                countryOrRegion = "Namibia",
                flagEmoji = "🇳🇦",
                category = LanguageRegionCategory.SOUTHERN_AFRICA,
                sampleGreeting = "Wa lalapo! Hambelela ko MegaChat Go 🇳🇦",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Omalongekidho",
                    appLanguageTitle = "Elaka lyoApp",
                    chatsTitle = "Oonkundathana",
                    selectedBadgeText = "Osha hogololwa"
                )
            ),
            AppLanguage(
                code = "sw",
                englishName = "Swahili",
                nativeName = "Kiswahili",
                countryOrRegion = "Kenya / Tanzania / East Africa",
                flagEmoji = "🇰🇪",
                category = LanguageRegionCategory.AFRICA,
                sampleGreeting = "Jambo! Karibu kwenye MegaChat Go 🌍",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Mipangilio",
                    appLanguageTitle = "Lugha ya programu",
                    accountTitle = "Akaunti",
                    privacyTitle = "Faragha",
                    chatsTitle = "Mazungumzo",
                    notificationsTitle = "Arifa",
                    storageTitle = "Hifadhi na data",
                    helpTitle = "Msaada na maoni",
                    inviteFriendTitle = "Alika rafiki",
                    logoutTitle = "Ondoka",
                    selectedBadgeText = "Imechaguliwa"
                )
            ),
            AppLanguage(
                code = "yo",
                englishName = "Yoruba",
                nativeName = "Èdè Yorùbá",
                countryOrRegion = "Nigeria / West Africa",
                flagEmoji = "🇳🇬",
                category = LanguageRegionCategory.AFRICA,
                sampleGreeting = "Ẹ káàbọ̀ sí MegaChat Go! ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Ètò",
                    appLanguageTitle = "Èdè Ohun èlò",
                    chatsTitle = "Ìfọ̀rọ̀wérọ̀",
                    selectedBadgeText = "Àṣàyàn"
                )
            ),
            AppLanguage(
                code = "ig",
                englishName = "Igbo",
                nativeName = "Asụsụ Igbo",
                countryOrRegion = "Nigeria",
                flagEmoji = "🇳🇬",
                category = LanguageRegionCategory.AFRICA,
                sampleGreeting = "Nnọọ na MegaChat Go! 💜",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Ntọala",
                    appLanguageTitle = "Asụsụ Ngwa",
                    chatsTitle = "Mkparịta ụka",
                    selectedBadgeText = "Ahọpụtara"
                )
            ),
            AppLanguage(
                code = "ha",
                englishName = "Hausa",
                nativeName = "Harshen Hausa",
                countryOrRegion = "Nigeria / Niger / West Africa",
                flagEmoji = "🇳🇬",
                category = LanguageRegionCategory.AFRICA,
                sampleGreeting = "Sannu! Barka da zuwa MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Saituna",
                    appLanguageTitle = "Harshen Manhaja",
                    chatsTitle = "Tattaunawa",
                    selectedBadgeText = "An zaɓa"
                )
            ),
            AppLanguage(
                code = "am",
                englishName = "Amharic",
                nativeName = "አማርኛ (Amarəñña)",
                countryOrRegion = "Ethiopia",
                flagEmoji = "🇪🇹",
                category = LanguageRegionCategory.AFRICA,
                sampleGreeting = "ሰላም! እንኳን ወደ MegaChat Go በደህና መጡ 🇪🇹",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "ቅንብሮች",
                    appLanguageTitle = "የመተግበሪያ ቋንቋ",
                    chatsTitle = "ውይይቶች",
                    selectedBadgeText = "ተመርጧል"
                )
            ),
            AppLanguage(
                code = "fr",
                englishName = "French",
                nativeName = "Français",
                countryOrRegion = "Francophone Africa / France",
                flagEmoji = "🇫🇷",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "Bonjour ! Bienvenue sur MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Paramètres",
                    appLanguageTitle = "Langue de l'application",
                    accountTitle = "Compte",
                    privacyTitle = "Confidentialité",
                    chatsTitle = "Discussions",
                    notificationsTitle = "Notifications",
                    storageTitle = "Stockage et données",
                    helpTitle = "Aide et commentaires",
                    inviteFriendTitle = "Inviter un ami",
                    logoutTitle = "Se déconnecter",
                    selectedBadgeText = "Sélectionné"
                )
            ),
            AppLanguage(
                code = "pt",
                englishName = "Portuguese",
                nativeName = "Português",
                countryOrRegion = "Angola / Mozambique / Portugal / Brazil",
                flagEmoji = "🇵🇹",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "Olá! Bem-vindo ao MegaChat Go 💜",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Definições",
                    appLanguageTitle = "Idioma da aplicação",
                    accountTitle = "Conta",
                    privacyTitle = "Privacidade",
                    chatsTitle = "Conversas",
                    notificationsTitle = "Notificações",
                    storageTitle = "Armazenamento e dados",
                    helpTitle = "Ajuda e comentários",
                    inviteFriendTitle = "Convidar um amigo",
                    logoutTitle = "Terminar sessão",
                    selectedBadgeText = "Selecionado"
                )
            ),
            AppLanguage(
                code = "es",
                englishName = "Spanish",
                nativeName = "Español",
                countryOrRegion = "Spain / Latin America / Equatorial Guinea",
                flagEmoji = "🇪🇸",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "¡Hola! Bienvenido a MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Ajustes",
                    appLanguageTitle = "Idioma de la aplicación",
                    accountTitle = "Cuenta",
                    privacyTitle = "Privacidad",
                    chatsTitle = "Chats",
                    notificationsTitle = "Notificaciones",
                    storageTitle = "Almacenamiento y datos",
                    helpTitle = "Ayuda y comentarios",
                    inviteFriendTitle = "Invitar a un amigo",
                    logoutTitle = "Cerrar sesión",
                    selectedBadgeText = "Seleccionado"
                )
            ),
            AppLanguage(
                code = "ar",
                englishName = "Arabic",
                nativeName = "العربية",
                countryOrRegion = "North Africa / Middle East",
                flagEmoji = "🇪🇬",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "مرحباً! أهلاً بك في MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "الإعدادات",
                    appLanguageTitle = "لغة التطبيق",
                    accountTitle = "الحساب",
                    privacyTitle = "الخصوصية",
                    chatsTitle = "الدردشات",
                    notificationsTitle = "الإشعارات",
                    storageTitle = "التخزين والبيانات",
                    helpTitle = "المساعدة والملاحظات",
                    inviteFriendTitle = "دعوة صديق",
                    logoutTitle = "تسجيل الخروج",
                    selectedBadgeText = "محدد"
                )
            ),
            AppLanguage(
                code = "de",
                englishName = "German",
                nativeName = "Deutsch",
                countryOrRegion = "Germany / Namibia",
                flagEmoji = "🇩🇪",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "Hallo! Willkommen bei MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Einstellungen",
                    appLanguageTitle = "App-Sprache",
                    accountTitle = "Konto",
                    privacyTitle = "Datenschutz",
                    chatsTitle = "Chats",
                    notificationsTitle = "Benachrichtigungen",
                    storageTitle = "Speicher und Daten",
                    helpTitle = "Hilfe und Feedback",
                    inviteFriendTitle = "Freund einladen",
                    logoutTitle = "Abmelden",
                    selectedBadgeText = "Ausgewählt"
                )
            ),
            AppLanguage(
                code = "hi",
                englishName = "Hindi",
                nativeName = "हिन्दी",
                countryOrRegion = "India",
                flagEmoji = "🇮🇳",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "नमस्ते! MegaChat Go में आपका स्वागत है ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "सेटिंग्स",
                    appLanguageTitle = "ऐप की भाषा",
                    chatsTitle = "चैट",
                    selectedBadgeText = "चयनित"
                )
            ),
            AppLanguage(
                code = "zh",
                englishName = "Chinese (Simplified)",
                nativeName = "中文 (简体)",
                countryOrRegion = "China / Global",
                flagEmoji = "🇨🇳",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "你好！欢迎使用 MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "设置",
                    appLanguageTitle = "应用语言",
                    chatsTitle = "聊天",
                    selectedBadgeText = "已选择"
                )
            ),
            AppLanguage(
                code = "ja",
                englishName = "Japanese",
                nativeName = "日本語",
                countryOrRegion = "Japan",
                flagEmoji = "🇯🇵",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "こんにちは！MegaChat Goへようこそ ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "設定",
                    appLanguageTitle = "アプリの言語",
                    chatsTitle = "チャット",
                    selectedBadgeText = "選択中"
                )
            ),
            AppLanguage(
                code = "ko",
                englishName = "Korean",
                nativeName = "한국어",
                countryOrRegion = "South Korea",
                flagEmoji = "🇰🇷",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "안녕하세요! MegaChat Go에 오신 것을 환영합니다 ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "설정",
                    appLanguageTitle = "앱 언어",
                    chatsTitle = "채팅",
                    selectedBadgeText = "선택됨"
                )
            ),
            AppLanguage(
                code = "ru",
                englishName = "Russian",
                nativeName = "Русский",
                countryOrRegion = "Russia / Eurasia",
                flagEmoji = "🇷🇺",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "Привет! Добро пожаловать в MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Настройки",
                    appLanguageTitle = "Язык приложения",
                    chatsTitle = "Чаты",
                    selectedBadgeText = "Выбрано"
                )
            ),
            AppLanguage(
                code = "it",
                englishName = "Italian",
                nativeName = "Italiano",
                countryOrRegion = "Italy",
                flagEmoji = "🇮🇹",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "Ciao! Benvenuto su MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Impostazioni",
                    appLanguageTitle = "Lingua dell'app",
                    chatsTitle = "Chat",
                    selectedBadgeText = "Selezionato"
                )
            ),
            AppLanguage(
                code = "nl",
                englishName = "Dutch",
                nativeName = "Nederlands",
                countryOrRegion = "Netherlands / Belgium",
                flagEmoji = "🇳🇱",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "Hallo! Welkom bij MegaChat Go ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Instellingen",
                    appLanguageTitle = "App-taal",
                    chatsTitle = "Chats",
                    selectedBadgeText = "Geselecteerd"
                )
            ),
            AppLanguage(
                code = "tr",
                englishName = "Turkish",
                nativeName = "Türkçe",
                countryOrRegion = "Türkiye",
                flagEmoji = "🇹🇷",
                category = LanguageRegionCategory.GLOBAL,
                sampleGreeting = "Merhaba! MegaChat Go'ya hoş geldiniz ⚡",
                localizedStrings = ENGLISH_STRINGS.copy(
                    settingsTitle = "Ayarlar",
                    appLanguageTitle = "Uygulama dili",
                    chatsTitle = "Sohbetler",
                    selectedBadgeText = "Seçildi"
                )
            )
        )

        fun fromCodeOrName(value: String?): AppLanguage {
            if (value.isNullOrBlank()) return ENGLISH
            val trimmed = value.trim()
            return ALL_LANGUAGES.find {
                it.code.equals(trimmed, ignoreCase = true) ||
                    it.englishName.equals(trimmed, ignoreCase = true) ||
                    it.nativeName.equals(trimmed, ignoreCase = true)
            } ?: ALL_LANGUAGES.find {
                it.englishName.contains(trimmed, ignoreCase = true) ||
                    it.nativeName.contains(trimmed, ignoreCase = true)
            } ?: ENGLISH
        }
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.ENGLISH }

object LanguagePreferencesDataStore {
    val KEY_APP_LANGUAGE_CODE = stringPreferencesKey("app_language_code")
    val KEY_APP_LANGUAGE_NAME = stringPreferencesKey("app_language_name")
    const val DEFAULT_LANGUAGE_CODE = "en"

    fun observeLanguageCode(context: Context): Flow<String> {
        return context.languageDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { preferences ->
                preferences[KEY_APP_LANGUAGE_CODE] ?: DEFAULT_LANGUAGE_CODE
            }
    }

    fun observeAppLanguage(context: Context): Flow<AppLanguage> {
        return observeLanguageCode(context).map { code ->
            AppLanguage.fromCodeOrName(code)
        }
    }

    suspend fun saveLanguagePreference(context: Context, languageCodeOrName: String): AppLanguage {
        val resolved = AppLanguage.fromCodeOrName(languageCodeOrName)
        context.languageDataStore.edit { preferences ->
            preferences[KEY_APP_LANGUAGE_CODE] = resolved.code
            preferences[KEY_APP_LANGUAGE_NAME] = resolved.englishName
        }
        context.getSharedPreferences("megachat_async_storage", Context.MODE_PRIVATE)
            .edit()
            .putString("app_language_code", resolved.code)
            .apply()
        return resolved
    }
}
