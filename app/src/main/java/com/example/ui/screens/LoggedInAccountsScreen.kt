package com.example.ui.screens

import com.example.data.Profile
import androidx.compose.material3.CircularProgressIndicator
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.telephony.TelephonyManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SavedAccount
import com.example.data.UserProfileState
import com.example.network.SupabaseClient
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint
import com.example.viewmodel.MegaViewModel
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class WorldCountry(
    val isoCode: String,
    val name: String,
    val flagEmoji: String
)

internal fun isoCodeToFlagEmoji(isoCode: String): String {
    val upper = isoCode.trim().uppercase(Locale.US)
    if (upper.length != 2 || !upper[0].isLetter() || !upper[1].isLetter()) return "🌍"
    val first = Character.toChars(0x1F1E6 + (upper[0] - 'A'))
    val second = Character.toChars(0x1F1E6 + (upper[1] - 'A'))
    return String(first) + String(second)
}

private val curatedWorldCountryPairs: List<Pair<String, String>> = listOf(
    "AF" to "Afghanistan",
    "AL" to "Albania",
    "DZ" to "Algeria",
    "AD" to "Andorra",
    "AO" to "Angola",
    "AG" to "Antigua and Barbuda",
    "AR" to "Argentina",
    "AM" to "Armenia",
    "AU" to "Australia",
    "AT" to "Austria",
    "AZ" to "Azerbaijan",
    "BS" to "Bahamas",
    "BH" to "Bahrain",
    "BD" to "Bangladesh",
    "BB" to "Barbados",
    "BY" to "Belarus",
    "BE" to "Belgium",
    "BZ" to "Belize",
    "BJ" to "Benin",
    "BT" to "Bhutan",
    "BO" to "Bolivia",
    "BA" to "Bosnia and Herzegovina",
    "BW" to "Botswana",
    "BR" to "Brazil",
    "BN" to "Brunei",
    "BG" to "Bulgaria",
    "BF" to "Burkina Faso",
    "BI" to "Burundi",
    "CV" to "Cabo Verde",
    "KH" to "Cambodia",
    "CM" to "Cameroon",
    "CA" to "Canada",
    "CF" to "Central African Republic",
    "TD" to "Chad",
    "CL" to "Chile",
    "CN" to "China",
    "CO" to "Colombia",
    "KM" to "Comoros",
    "CG" to "Congo",
    "CD" to "Democratic Republic of the Congo",
    "CR" to "Costa Rica",
    "CI" to "Côte d'Ivoire",
    "HR" to "Croatia",
    "CU" to "Cuba",
    "CY" to "Cyprus",
    "CZ" to "Czechia",
    "DK" to "Denmark",
    "DJ" to "Djibouti",
    "DM" to "Dominica",
    "DO" to "Dominican Republic",
    "EC" to "Ecuador",
    "EG" to "Egypt",
    "SV" to "El Salvador",
    "GQ" to "Equatorial Guinea",
    "ER" to "Eritrea",
    "EE" to "Estonia",
    "SZ" to "Eswatini",
    "ET" to "Ethiopia",
    "FJ" to "Fiji",
    "FI" to "Finland",
    "FR" to "France",
    "GA" to "Gabon",
    "GM" to "Gambia",
    "GE" to "Georgia",
    "DE" to "Germany",
    "GH" to "Ghana",
    "GR" to "Greece",
    "GD" to "Grenada",
    "GT" to "Guatemala",
    "GN" to "Guinea",
    "GW" to "Guinea-Bissau",
    "GY" to "Guyana",
    "HT" to "Haiti",
    "HN" to "Honduras",
    "HU" to "Hungary",
    "IS" to "Iceland",
    "IN" to "India",
    "ID" to "Indonesia",
    "IR" to "Iran",
    "IQ" to "Iraq",
    "IE" to "Ireland",
    "IL" to "Israel",
    "IT" to "Italy",
    "JM" to "Jamaica",
    "JP" to "Japan",
    "JO" to "Jordan",
    "KZ" to "Kazakhstan",
    "KE" to "Kenya",
    "KI" to "Kiribati",
    "KW" to "Kuwait",
    "KG" to "Kyrgyzstan",
    "LA" to "Laos",
    "LV" to "Latvia",
    "LB" to "Lebanon",
    "LS" to "Lesotho",
    "LR" to "Liberia",
    "LY" to "Libya",
    "LI" to "Liechtenstein",
    "LT" to "Lithuania",
    "LU" to "Luxembourg",
    "MG" to "Madagascar",
    "MW" to "Malawi",
    "MY" to "Malaysia",
    "MV" to "Maldives",
    "ML" to "Mali",
    "MT" to "Malta",
    "MH" to "Marshall Islands",
    "MR" to "Mauritania",
    "MU" to "Mauritius",
    "MX" to "Mexico",
    "FM" to "Micronesia",
    "MD" to "Moldova",
    "MC" to "Monaco",
    "MN" to "Mongolia",
    "ME" to "Montenegro",
    "MA" to "Morocco",
    "MZ" to "Mozambique",
    "MM" to "Myanmar",
    "NA" to "Namibia",
    "NR" to "Nauru",
    "NP" to "Nepal",
    "NL" to "Netherlands",
    "NZ" to "New Zealand",
    "NI" to "Nicaragua",
    "NE" to "Niger",
    "NG" to "Nigeria",
    "KP" to "North Korea",
    "MK" to "North Macedonia",
    "NO" to "Norway",
    "OM" to "Oman",
    "PK" to "Pakistan",
    "PW" to "Palau",
    "PS" to "Palestine",
    "PA" to "Panama",
    "PG" to "Papua New Guinea",
    "PY" to "Paraguay",
    "PE" to "Peru",
    "PH" to "Philippines",
    "PL" to "Poland",
    "PT" to "Portugal",
    "QA" to "Qatar",
    "RO" to "Romania",
    "RU" to "Russia",
    "RW" to "Rwanda",
    "KN" to "Saint Kitts and Nevis",
    "LC" to "Saint Lucia",
    "VC" to "Saint Vincent and the Grenadines",
    "WS" to "Samoa",
    "SM" to "San Marino",
    "ST" to "Sao Tome and Principe",
    "SA" to "Saudi Arabia",
    "SN" to "Senegal",
    "RS" to "Serbia",
    "SC" to "Seychelles",
    "SL" to "Sierra Leone",
    "SG" to "Singapore",
    "SK" to "Slovakia",
    "SI" to "Slovenia",
    "SB" to "Solomon Islands",
    "SO" to "Somalia",
    "ZA" to "South Africa",
    "KR" to "South Korea",
    "SS" to "South Sudan",
    "ES" to "Spain",
    "LK" to "Sri Lanka",
    "SD" to "Sudan",
    "SR" to "Suriname",
    "SE" to "Sweden",
    "CH" to "Switzerland",
    "SY" to "Syria",
    "TW" to "Taiwan",
    "TJ" to "Tajikistan",
    "TZ" to "Tanzania",
    "TH" to "Thailand",
    "TL" to "Timor-Leste",
    "TG" to "Togo",
    "TO" to "Tonga",
    "TT" to "Trinidad and Tobago",
    "TN" to "Tunisia",
    "TR" to "Turkey",
    "TM" to "Turkmenistan",
    "TV" to "Tuvalu",
    "UG" to "Uganda",
    "UA" to "Ukraine",
    "AE" to "United Arab Emirates",
    "GB" to "United Kingdom",
    "US" to "United States",
    "UY" to "Uruguay",
    "UZ" to "Uzbekistan",
    "VU" to "Vanuatu",
    "VA" to "Vatican City",
    "VE" to "Venezuela",
    "VN" to "Vietnam",
    "YE" to "Yemen",
    "ZM" to "Zambia",
    "ZW" to "Zimbabwe"
)

fun getAllWorldCountries(): List<WorldCountry> {
    val byIso = linkedMapOf<String, WorldCountry>()
    curatedWorldCountryPairs.forEach { (iso, name) ->
        val code = iso.uppercase(Locale.US)
        byIso[code] = WorldCountry(
            isoCode = code,
            name = name,
            flagEmoji = isoCodeToFlagEmoji(code)
        )
    }
    Locale.getISOCountries().forEach { rawIso ->
        val code = rawIso.uppercase(Locale.US)
        if (!byIso.containsKey(code)) {
            val displayName = Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.ENGLISH).trim()
            if (displayName.isNotBlank() && !displayName.equals(code, ignoreCase = true)) {
                byIso[code] = WorldCountry(
                    isoCode = code,
                    name = displayName,
                    flagEmoji = isoCodeToFlagEmoji(code)
                )
            }
        }
    }
    return byIso.values.sortedBy { it.name.lowercase(Locale.US) }
}

/**
 * Automatically detects the user's country using Android LocationManager + Geocoder,
 * with fallback to coordinate bounding boxes, TelephonyManager country ISO, or Botswana (BW).
 */
@SuppressLint("MissingPermission")
fun detectCountryFromDeviceLocation(context: Context): WorldCountry {
    val allCountries = getAllWorldCountries()
    val hasFine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    if (hasFine || hasCoarse) {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (locationManager != null) {
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var bestLocation: Location? = null
            for (provider in providers) {
                val loc = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
                if (loc != null) {
                    if (bestLocation == null || loc.time > bestLocation.time) {
                        bestLocation = loc
                    }
                }
            }

            if (bestLocation != null) {
                val lat = bestLocation.latitude
                val lon = bestLocation.longitude

                // 1. Try Geocoder reverse-geocoding
                val geocodedIso = runCatching {
                    @Suppress("DEPRECATION")
                    val addresses = Geocoder(context, Locale.US).getFromLocation(lat, lon, 1)
                    addresses?.firstOrNull()?.countryCode
                }.getOrNull()

                if (!geocodedIso.isNullOrBlank()) {
                    allCountries.find { it.isoCode.equals(geocodedIso, ignoreCase = true) }?.let {
                        return it
                    }
                }

                // 2. Coordinate bounding box fallback for common regions
                val inferredIso = when {
                    lat in -27.0..-17.5 && lon in 19.9..29.4 -> "BW" // Botswana
                    lat in -35.0..-22.0 && lon in 16.0..33.0 -> "ZA" // South Africa
                    lat in -22.5..-15.5 && lon in 25.0..33.1 -> "ZW" // Zimbabwe
                    lat in -29.0..-17.0 && lon in 11.5..25.0 -> "NA" // Namibia
                    lat in -18.1..-8.2 && lon in 21.9..33.7 -> "ZM"  // Zambia
                    lat in -5.0..5.0 && lon in 33.5..42.0 -> "KE"   // Kenya
                    lat in 4.0..14.0 && lon in 2.5..15.0 -> "NG"    // Nigeria
                    lat in 49.5..61.0 && lon in -8.5..2.0 -> "GB"   // United Kingdom
                    lat in 24.0..49.5 && lon in -125.0..-66.0 -> "US" // United States
                    else -> null
                }
                if (inferredIso != null) {
                    allCountries.find { it.isoCode.equals(inferredIso, ignoreCase = true) }?.let {
                        return it
                    }
                }
            }
        }
    }

    // 3. Check TelephonyManager network / SIM country if available
    val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    val simOrNetIso = telephony?.networkCountryIso?.takeIf { it.length == 2 }
        ?: telephony?.simCountryIso?.takeIf { it.length == 2 }
    if (!simOrNetIso.isNullOrBlank() && !simOrNetIso.equals("US", ignoreCase = true)) {
        allCountries.find { it.isoCode.equals(simOrNetIso, ignoreCase = true) }?.let {
            return it
        }
    }

    // Default to Botswana (BW) for MegaChat Go
    return allCountries.find { it.isoCode == "BW" }
        ?: WorldCountry(isoCode = "BW", name = "Botswana", flagEmoji = "🇧🇼")
}

/**
 * Composable effect that resolves the user's country using already-granted location,
 * SIM/network country, or default region without prompting for location permission on launch.
 */
@Composable
fun AutoSelectCountryFromLocationEffect(
    onCountryAutoSelected: (WorldCountry) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(MegaViewModel.PREFS_NAME, Context.MODE_PRIVATE)
    }

    LaunchedEffect(Unit) {
        val manuallyChosen = prefs.getBoolean("country_manually_selected", false)
        if (!manuallyChosen) {
            val detected = detectCountryFromDeviceLocation(context)
            prefs.edit()
                .putString(MegaViewModel.KEY_SELECTED_COUNTRY, detected.name)
                .putString(MegaViewModel.KEY_SELECTED_COUNTRY_ISO, detected.isoCode)
                .putBoolean("country_auto_detected_on_install", true)
                .apply()
            onCountryAutoSelected(detected)
        }
    }
}

/**
 * Logged-In Accounts screen ("where logged in accounts are"):
 * - Top-left back icon removed
 * - Top-right 3-dots menu with "Select country"
 * - Tapping "Select country" opens a searchable list of all countries in the world (auto-selected via location on install)
 * - Account rows display email instead of phone number
 * - Removes the words "Saved account" and only shows the location and the username
 * - Includes "Create new account" and "Log into another account"
 */
@Composable
fun LoggedInAccountsScreen(
    currentProfile: UserProfileState,
    savedAccounts: List<SavedAccount>,
    onSelectAccount: (SavedAccount) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onAddAnotherAccount: () -> Unit,
    onCreateNewAccount: ((String, String, String, String, String, String) -> Unit)? = null,
    onWireSignupFinalStep: ((Context, String, String, String, String, String, String, String, String?, (String) -> Unit, (String) -> Unit) -> Unit)? = null,
    onUploadAvatar: (suspend (Context, Uri) -> String?)? = null,
    onSelectCountry: ((String, String, String, Boolean) -> Unit)? = null,
    onWireLogin: ((Context, String, String, (Profile) -> Unit, (String) -> Unit) -> Unit)? = null,
    onStartChatting: (() -> Unit)? = null,
    bannedAccountStates: Map<String, com.example.security.BannedAccountState> = emptyMap(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(MegaViewModel.PREFS_NAME, Context.MODE_PRIVATE)
    }
    val allCountries = remember { getAllWorldCountries() }

    var selectedCountry by remember {
        val savedIso = prefs.getString(
            MegaViewModel.KEY_SELECTED_COUNTRY_ISO,
            currentProfile.selectedCountryIso.ifBlank { "BW" }
        ) ?: "BW"
        val initial = allCountries.find { it.isoCode.equals(savedIso, ignoreCase = true) }
            ?: detectCountryFromDeviceLocation(context)
        mutableStateOf(initial)
    }
    var isLocationAutoDetected by remember {
        mutableStateOf(!prefs.getBoolean("country_manually_selected", false))
    }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showSelectCountryScreen by rememberSaveable { mutableStateOf(false) }
    var showCreateAccountScreen by rememberSaveable { mutableStateOf(false) }
    var showLoginAnotherAccountScreen by remember { mutableStateOf(false) }

    val displayedAccounts = remember(savedAccounts, currentProfile) {
        val hasActiveProfile = currentProfile.isAuthenticated &&
            (currentProfile.id.isNotBlank() || currentProfile.handle.isNotBlank())
        if (!hasActiveProfile) {
            savedAccounts.distinctBy { acc ->
                acc.handle.removePrefix("@").trim().lowercase(Locale.US)
                    .ifBlank { acc.email.trim().lowercase(Locale.US) }
                    .ifBlank { acc.id }
            }
        } else {
            val currHandle = currentProfile.handle.removePrefix("@").lowercase(Locale.US)
            val activeAccount = SavedAccount(
                id = currentProfile.id.ifBlank { "curr_active_account" },
                name = currentProfile.fullName.ifBlank { currentProfile.name.ifBlank { "Active User" } },
                handle = if (currentProfile.handle.startsWith("@")) currentProfile.handle else "@${currentProfile.handle.ifBlank { "user" }}",
                email = currentProfile.email,
                phone = "",
                city = currentProfile.city,
                bio = currentProfile.bio,
                avatarResName = currentProfile.avatarResName,
                customAvatarUri = currentProfile.customAvatarUri,
                isVerified = currentProfile.hasPurchasedVerifiedBadge,
                lastActiveLabel = "Active now"
            )
            val otherAccounts = savedAccounts.filter { acc ->
                val h = acc.handle.removePrefix("@").lowercase(Locale.US)
                (currHandle.isBlank() || h != currHandle) &&
                (currentProfile.id.isBlank() || acc.id != currentProfile.id) &&
                (currentProfile.email.isBlank() || !acc.email.equals(currentProfile.email, ignoreCase = true))
            }.distinctBy { acc ->
                acc.handle.removePrefix("@").trim().lowercase(Locale.US)
                    .ifBlank { acc.email.trim().lowercase(Locale.US) }
                    .ifBlank { acc.id }
            }
            listOf(activeAccount) + otherAccounts
        }
    }

    // Automatically access location when installed / opened to select the country for the user
    AutoSelectCountryFromLocationEffect { detected ->
        selectedCountry = detected
        isLocationAutoDetected = true
        onSelectCountry?.invoke(detected.name, detected.isoCode, detected.flagEmoji, true)
    }

    BackHandler {
        when {
            showSelectCountryScreen -> showSelectCountryScreen = false
            showCreateAccountScreen -> showCreateAccountScreen = false
            showLoginAnotherAccountScreen -> showLoginAnotherAccountScreen = false
            showMoreMenu -> showMoreMenu = false
            else -> onBack()
        }
    }

    val pageBackground = if (currentProfile.isDarkMode) {
        MaterialTheme.colorScheme.background
    } else {
        Color(0xFFF3F2F7)
    }
    val cardBackground = if (currentProfile.isDarkMode) {
        MaterialTheme.colorScheme.surface
    } else {
        Color.White
    }

    if (showSelectCountryScreen) {
        SelectCountryFullScreen(
            isDarkMode = currentProfile.isDarkMode,
            allCountries = allCountries,
            selectedCountry = selectedCountry,
            isAutoDetected = isLocationAutoDetected,
            onCountryChosen = { chosen, autoDetected ->
                selectedCountry = chosen
                isLocationAutoDetected = autoDetected
                prefs.edit()
                    .putString(MegaViewModel.KEY_SELECTED_COUNTRY, chosen.name)
                    .putString(MegaViewModel.KEY_SELECTED_COUNTRY_ISO, chosen.isoCode)
                    .putBoolean("country_manually_selected", !autoDetected)
                    .apply()
                onSelectCountry?.invoke(chosen.name, chosen.isoCode, chosen.flagEmoji, autoDetected)
                if (!autoDetected) {
                    showSelectCountryScreen = false
                }
            },
            onBack = { showSelectCountryScreen = false }
        )
        return
    }

    if (showCreateAccountScreen) {
        CreateNewAccountFullScreen(
            isDarkMode = currentProfile.isDarkMode,
            selectedCountry = selectedCountry,
            onWireSignupFinalStep = onWireSignupFinalStep,
            onUploadAvatar = onUploadAvatar,
            onPersistCreatedAccount = { name, handle, email, location, bio, avatarRes ->
                val formattedHandle = if (handle.startsWith("@")) handle else "@$handle"
                val newAcc = SavedAccount(
                    id = "acc_${System.currentTimeMillis()}",
                    name = name,
                    handle = formattedHandle,
                    email = email,
                    phone = "",
                    city = location,
                    bio = bio,
                    avatarResName = avatarRes,
                    customAvatarUri = "",
                    lastActiveLabel = "$location • $formattedHandle"
                )
                onCreateNewAccount?.invoke(name, formattedHandle, email, location, bio, avatarRes)
            },
            onCountrySelectedDuringOnboarding = { chosen ->
                selectedCountry = chosen
                isLocationAutoDetected = false
                prefs.edit()
                    .putString(MegaViewModel.KEY_SELECTED_COUNTRY, chosen.name)
                    .putString(MegaViewModel.KEY_SELECTED_COUNTRY_ISO, chosen.isoCode)
                    .putBoolean("country_manually_selected", true)
                    .apply()
                onSelectCountry?.invoke(chosen.name, chosen.isoCode, chosen.flagEmoji, false)
            },
            onCreateAccount = { name, handle, email, location, bio, avatarRes ->
                val formattedHandle = if (handle.startsWith("@")) handle else "@$handle"
                val newAcc = SavedAccount(
                    id = "acc_${System.currentTimeMillis()}",
                    name = name,
                    handle = formattedHandle,
                    email = email,
                    phone = "",
                    city = location,
                    bio = bio,
                    avatarResName = avatarRes,
                    customAvatarUri = "",
                    lastActiveLabel = "$location • $formattedHandle"
                )
                onCreateNewAccount?.invoke(name, formattedHandle, email, location, bio, avatarRes)
                showCreateAccountScreen = false
                onStartChatting?.invoke()
            },
            onStartChatting = { onStartChatting?.invoke() },
            onCancel = { showCreateAccountScreen = false }
        )
        return
    }

    if (showLoginAnotherAccountScreen) {
        val loginContext = LocalContext.current
        val loginScope = rememberCoroutineScope()
        AuthScreen(
            currentProfile = currentProfile,
            onWireSignupFinalStep = onWireSignupFinalStep,
            onCreateNewAccount = onCreateNewAccount,
            onSelectCountry = onSelectCountry,
            onWireLogin = onWireLogin,
            onCompleteAuth = { emailOrPhone, _, _, _ ->
                val isOnline = try {
                    val cm = loginContext.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                    val net = cm?.activeNetwork
                    val caps = if (net != null) cm.getNetworkCapabilities(net) else null
                    caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                } catch (_: Exception) {
                    true
                }
                if (!isOnline) {
                    android.widget.Toast.makeText(
                        loginContext,
                        "Check your Internet connection and try again",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    return@AuthScreen
                }
                val authUser = com.example.network.SupabaseClient.auth.currentUserOrNull()
                if (authUser == null ||
                    authUser.id.isBlank() ||
                    authUser.email.isNullOrBlank() ||
                    com.example.network.SupabaseClient.isAnonymousAuthSession(authUser)
                ) {
                    runCatching { com.example.network.SupabaseClient.clearActiveSession(loginContext) }
                    android.widget.Toast.makeText(
                        loginContext,
                        "No account found. Please create an account first.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                    return@AuthScreen
                }
                val trimmedInput = emailOrPhone.trim().lowercase()
                val verifiedUid = authUser.id.trim()
                val verifiedEmail = authUser.email.trim().lowercase()
                if (trimmedInput.isNotBlank() && !verifiedEmail.equals(trimmedInput, ignoreCase = true)) {
                    android.widget.Toast.makeText(
                        loginContext,
                        "No account found. Please create an account first.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                    return@AuthScreen
                }
                loginScope.launch {
                    val lookup = com.example.network.SupabaseClient.fetchExistingDatabaseProfileForSignIn(
                        verifiedUid,
                        verifiedEmail
                    )
                    when (lookup) {
                        is com.example.network.SupabaseClient.ProfileLookupResult.Found -> {
                            val prof = lookup.profile
                            if (prof.is_deleted == true) {
                                runCatching { com.example.network.SupabaseClient.clearActiveSession(loginContext) }
                                android.widget.Toast.makeText(
                                    loginContext,
                                    "This account is unavailable.",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                                return@launch
                            }
                            val matchedAcc = displayedAccounts.find { acc ->
                                acc.id.equals(prof.id, ignoreCase = true) ||
                                    acc.email.equals(verifiedEmail, ignoreCase = true)
                            } ?: run {
                                val resolvedName = prof.full_name?.takeIf { it.isNotBlank() }
                                    ?: listOfNotNull(prof.first_name, prof.last_name)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" ")
                                        .takeIf { it.isNotBlank() }
                                    ?: prof.username?.removePrefix("@")
                                    ?: verifiedEmail.substringBefore("@")
                                val resolvedHandle = prof.username?.takeIf { it.isNotBlank() }
                                    ?.let { if (it.startsWith("@")) it else "@$it" }
                                    ?: "@" + resolvedName.lowercase(Locale.US)
                                        .replace("[^a-z0-9]+".toRegex(), "_")
                                        .trim('_')
                                val avatarUrl = prof.avatar_url.orEmpty()
                                SavedAccount(
                                    id = prof.id,
                                    name = resolvedName,
                                    handle = resolvedHandle,
                                    email = prof.email.ifBlank { verifiedEmail },
                                    phone = "",
                                    city = prof.country?.takeIf { it.isNotBlank() } ?: "",
                                    bio = "",
                                    avatarResName = if (avatarUrl.isNotBlank()) avatarUrl else "MC",
                                    customAvatarUri = avatarUrl,
                                    lastActiveLabel = "${prof.country?.takeIf { it.isNotBlank() } ?: ""} • $resolvedHandle"
                                )
                            }
                            showLoginAnotherAccountScreen = false
                            onSelectAccount(matchedAcc)
                            onStartChatting?.invoke()
                        }
                        is com.example.network.SupabaseClient.ProfileLookupResult.NotFound -> {
                            runCatching { com.example.network.SupabaseClient.clearActiveSession(loginContext) }
                            android.widget.Toast.makeText(
                                loginContext,
                                "No account found. Please create an account first.",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                        is com.example.network.SupabaseClient.ProfileLookupResult.Error -> {
                            runCatching { com.example.network.SupabaseClient.clearActiveSession(loginContext) }
                            android.widget.Toast.makeText(
                                loginContext,
                                lookup.message,
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            },
            onCancel = { showLoginAnotherAccountScreen = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackground)
            .testTag("logged_in_accounts_screen")
    ) {
        // Top Bar: NO back icon on the top-left corner; 3-dots menu on the top-right corner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            // Subtle country badge showing the auto-detected or user-selected country
            Surface(
                onClick = { showSelectCountryScreen = true },
                color = DeepPurplePrimary.copy(alpha = 0.10f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("selected_country_badge")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${selectedCountry.flagEmoji} ${selectedCountry.name}",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepPurplePrimary
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Box {
                IconButton(
                    onClick = { showMoreMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("logged_in_accounts_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }

                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    modifier = Modifier.testTag("logged_in_accounts_more_menu")
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Select country",
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                tint = DeepPurplePrimary
                            )
                        },
                        onClick = {
                            showMoreMenu = false
                            showSelectCountryScreen = true
                        },
                        modifier = Modifier.testTag("select_country_menu_item")
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // App Icon & Header
            Image(
                painter = painterResource(id = R.drawable.megachat_white_bubble_purple_bolt_icon_1790579095122),
                contentDescription = "App Icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .shadow(8.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Logged-in Accounts",
                fontFamily = InterFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Tap an account on this device to log in",
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Logged-In Accounts List Card
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (currentProfile.isDarkMode) 0.dp else 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_accounts_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    displayedAccounts.forEachIndexed { index, account ->
                        val isCurrentAccount = account.handle.equals(currentProfile.handle, ignoreCase = true)
                        val resolvedEmail = remember(account.email, account.handle) {
                            account.email.ifBlank {
                                "${account.handle.removePrefix("@").lowercase(Locale.US)}@gmail.com"
                            }
                        }
                        // Clean location without any "Saved account" words
                        val resolvedLocation = remember(account.city, selectedCountry, isLocationAutoDetected) {
                            val baseCity = account.city
                                .replace("Saved account", "", ignoreCase = true)
                                .replace("•", "")
                                .trim()
                            if (!isLocationAutoDetected) {
                                val cityPart = baseCity.substringBefore(",").trim()
                                if (cityPart.isNotBlank() && !cityPart.equals(selectedCountry.name, ignoreCase = true)) {
                                    "$cityPart, ${selectedCountry.name} ${selectedCountry.flagEmoji}"
                                } else {
                                    "${selectedCountry.name} ${selectedCountry.flagEmoji}"
                                }
                            } else {
                                baseCity.ifBlank { "${selectedCountry.name} ${selectedCountry.flagEmoji}" }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectAccount(account) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("saved_account_row_${account.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Account Avatar
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                val cachedThumbFile = remember(account.cachedAvatarPath) {
                                    account.cachedAvatarPath.takeIf { it.isNotBlank() }
                                        ?.let { java.io.File(it) }
                                        ?.takeIf { it.exists() && it.length() > 0L }
                                }
                                if (cachedThumbFile != null) {
                                    AsyncImage(
                                        model = cachedThumbFile,
                                        contentDescription = account.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (account.customAvatarUri.isNotBlank()) {
                                    if (account.customAvatarUri.startsWith("drawable://")) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_avatar_kabelo_1790436036130),
                                            contentDescription = account.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        AsyncImage(
                                            model = Uri.parse(account.customAvatarUri),
                                            contentDescription = account.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                } else {
                                    MegaAvatar(
                                        avatarResName = account.avatarResName,
                                        name = account.name,
                                        size = 54.dp,
                                        isOnline = false,
                                        hasStoryRing = false
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    com.example.ui.components.OwnerNameBadge(
                                        name = account.name,
                                        isVerified = account.isOwner || account.isVerified,
                                        isOwner = account.isOwner,
                                        handle = account.handle,
                                        fontFamily = InterFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        badgeSize = 16.dp,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    val accountBanState = bannedAccountStates[account.id.trim().lowercase()]
                                        ?: bannedAccountStates["@${account.handle.trim().removePrefix("@").lowercase()}"]
                                    val isActivelyBannedSaved = !account.isOwner && accountBanState != null &&
                                        com.example.security.ModerationConstants.isUserActivelyBanned(
                                            isBanned = true,
                                            bannedUntil = accountBanState.bannedUntil
                                        )
                                    if (isActivelyBannedSaved) {
                                        val isPermBan = com.example.security.ModerationConstants.isPermanentBan(
                                            isBanned = true,
                                            bannedUntil = accountBanState?.bannedUntil
                                        )
                                        Surface(
                                            color = Color(0xFFEF4444).copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.testTag("saved_account_banned_badge_${account.id}")
                                        ) {
                                            Text(
                                                text = if (isPermBan) "Banned" else "Suspended",
                                                color = Color(0xFFEF4444),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (isCurrentAccount) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Recent account",
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                // Email used by the account (replaces phone number)
                                Text(
                                    text = resolvedEmail,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = DeepPurplePrimary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("saved_account_email_${account.id}")
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    val isActivelySignedInRow = currentProfile.isAuthenticated && isCurrentAccount
                                    val statusLabel = if (isActivelySignedInRow) {
                                        "Active now • ${account.handle}"
                                    } else {
                                        "Signed out • ${account.handle}"
                                    }
                                    Text(
                                        text = statusLabel,
                                        fontFamily = InterFontFamily,
                                        fontSize = 11.5.sp,
                                        color = if (isActivelySignedInRow) OnlineGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("saved_account_location_username_${account.id}")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = { onSelectAccount(account) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("login_account_button_${account.id}")
                            ) {
                                Text(
                                    text = "Log in",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }

                            if (displayedAccounts.size > 1) {
                                IconButton(
                                    onClick = { onRemoveAccount(account.id) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("remove_account_button_${account.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove account",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (index < displayedAccounts.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                modifier = Modifier.padding(start = 84.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Create new account button
            Button(
                onClick = { showCreateAccountScreen = true },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("create_new_account_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PersonAdd,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Create new account",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Log into another account button
            OutlinedButton(
                onClick = {
                    showLoginAnotherAccountScreen = true
                    onAddAnotherAccount()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_another_account_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Log into another account",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = DeepPurplePrimary
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Bottom Brand Signature Footer: Chat bubble with ⚡️ inside + "from Lyno"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("logged_in_accounts_lyno_footer")
            ) {
                LynoChatBubbleBoltIcon(
                    size = 24.dp,
                    bubbleColor = Color(0xFF4B0D96),
                    modifier = Modifier.testTag("lyno_footer_chat_bolt_icon")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "from Lyno",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (currentProfile.isDarkMode) Color(0xFFB8B3C8) else Color(0xFF6B6878)
                )
            }
        }
    }
}

/**
 * Full-screen "Select country" view showing all countries in the world with a search bar at the top,
 * and automatic location detection to select the country for the user.
 */
@Composable
private fun SelectCountryFullScreen(
    isDarkMode: Boolean,
    allCountries: List<WorldCountry>,
    selectedCountry: WorldCountry,
    isAutoDetected: Boolean,
    onCountryChosen: (WorldCountry, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredCountries = remember(allCountries, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            allCountries
        } else {
            allCountries.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.isoCode.contains(q, ignoreCase = true)
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val detected = detectCountryFromDeviceLocation(context)
        onCountryChosen(detected, true)
    }

    val pageBackground = if (isDarkMode) MaterialTheme.colorScheme.background else Color(0xFFF3F2F7)
    val cardBackground = if (isDarkMode) MaterialTheme.colorScheme.surface else Color.White
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackground)
            .testTag("select_country_screen")
    ) {
        // Header Bar
        Surface(
            color = cardBackground,
            tonalElevation = 1.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("select_country_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = primaryTextColor
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Select country",
                            fontFamily = InterFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            modifier = Modifier.testTag("select_country_title")
                        )
                        Text(
                            text = "${allCountries.size} countries worldwide • Location auto-select active",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = secondaryTextColor
                        )
                    }

                    IconButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                val detected = detectCountryFromDeviceLocation(context)
                                onCountryChosen(detected, true)
                            } else {
                                val detected = detectCountryFromDeviceLocation(context)
                                onCountryChosen(detected, true)
                                runCatching {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("detect_country_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Auto-detect country from location",
                            tint = DeepPurplePrimary
                        )
                    }
                }

                // Search bar at the top to easily search your country
                Surface(
                    color = if (isDarkMode) Color(0xFF26183D) else Color(0xFFF0EEF6),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        .height(44.dp)
                        .testTag("country_search_bar")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search country",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search your country...",
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.sp,
                                    color = secondaryTextColor
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Search
                                ),
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.sp,
                                    color = primaryTextColor
                                ),
                                cursorBrush = SolidColor(DeepPurplePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("country_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("country_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = secondaryTextColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
            }
        }

        // Auto-selected country banner from device location
        Surface(
            color = DeepPurplePrimary.copy(alpha = 0.10f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("auto_selected_country_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.MyLocation,
                    contentDescription = null,
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAutoDetected) {
                            "Auto-selected via location"
                        } else {
                            "Selected country"
                        },
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepPurplePrimary
                    )
                    Text(
                        text = "${selectedCountry.flagEmoji} ${selectedCountry.name} (${selectedCountry.isoCode})",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor,
                        modifier = Modifier.testTag("current_selected_country_text")
                    )
                }
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected",
                    tint = OnlineGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // List of all countries in the world
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("countries_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filteredCountries, key = { it.isoCode }) { country ->
                val isSelected = country.isoCode.equals(selectedCountry.isoCode, ignoreCase = true)
                Surface(
                    onClick = { onCountryChosen(country, false) },
                    color = if (isSelected) DeepPurplePrimary.copy(alpha = 0.12f) else cardBackground,
                    shape = RoundedCornerShape(14.dp),
                    border = if (isSelected) BorderStroke(1.2.dp, DeepPurplePrimary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("country_row_${country.isoCode.lowercase(Locale.US)}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = country.flagEmoji,
                            fontSize = 22.sp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = country.name,
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = primaryTextColor
                            )
                            Text(
                                text = country.isoCode,
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                color = secondaryTextColor
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected country",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen flow shown when the user taps "Create new account" on the Logged-in Accounts screen.
 * Starts with the exact "Welcome to MegaChat" onboarding screen from the design specification,
 * with the Lyno footer icon featuring the ⚡️ lightning bolt inside the chat bubble just like the app icon.
 * Tapping "⚡ Get Started" opens the account creation details step.
 */
@Composable
fun CreateNewAccountFullScreen(
    isDarkMode: Boolean,
    selectedCountry: WorldCountry,
    onWireSignupFinalStep: ((Context, String, String, String, String, String, String, String, String?, (String) -> Unit, (String) -> Unit) -> Unit)? = null,
    onUploadAvatar: (suspend (Context, Uri) -> String?)? = null,
    onPersistCreatedAccount: ((String, String, String, String, String, String) -> Unit)? = null,
    onCountrySelectedDuringOnboarding: ((WorldCountry) -> Unit)? = null,
    onCreateAccount: (String, String, String, String, String, String) -> Unit,
    onStartChatting: () -> Unit,
    onCancel: () -> Unit
) {
    var showAccountDetailsForm by rememberSaveable { mutableStateOf(false) }

    BackHandler {
        if (showAccountDetailsForm) {
            showAccountDetailsForm = false
        } else {
            onCancel()
        }
    }

    if (!showAccountDetailsForm) {
        WelcomeToMegaChatScreen(
            onGetStarted = { showAccountDetailsForm = true }
        )
        return
    }

    EmailThreeStepOnboardingScreen(
        initialEmail = "",
        initialName = "",
        initialLocation = "${selectedCountry.name} ${selectedCountry.flagEmoji}",
        onWireSignupFinalStep = onWireSignupFinalStep,
        onUploadAvatar = onUploadAvatar,
        onAccountCreatedPersist = onPersistCreatedAccount,
        onCountrySelected = onCountrySelectedDuringOnboarding,
        onComplete = { finalName, finalHandle, finalEmail, finalLocation, finalBio, selectedAvatar ->
            onCreateAccount(
                finalName,
                finalHandle,
                finalEmail,
                finalLocation,
                finalBio,
                selectedAvatar
            )
        },
        onStartChatting = onStartChatting,
        onBackFromStepOne = { showAccountDetailsForm = false }
    )
}

/**
 * 4-Step Email Onboarding Flow + Celebration Completion Screen:
 * - Step 1 of 4: "Enter your email" ("example@gmail.com" placeholder, @ email keyboard).
 * - Step 2 of 4: "Create a password" (At least 8 characters + Passwords match).
 * - Step 3 of 4: "Create your profile" (Add photo, Full name, Surname, locked @username, Birthdate 13+, Gender, Terms & Privacy).
 * - Step 4 of 4: "Select your country" (Searchable list of all world countries).
 * - Celebration Screen ("Step 3 complete" / "Account created!" / "Welcome to MegaChat, @username" / "Start chatting ⚡").
 */
@Composable
fun EmailThreeStepOnboardingScreen(
    initialEmail: String = "",
    initialName: String = "",
    initialLocation: String = "Botswana 🇧🇼",
    onWireSignupFinalStep: ((Context, String, String, String, String, String, String, String, String?, (String) -> Unit, (String) -> Unit) -> Unit)? = null,
    onUploadAvatar: (suspend (Context, Uri) -> String?)? = null,
    onAccountCreatedPersist: ((name: String, handle: String, email: String, location: String, bio: String, avatarResName: String) -> Unit)? = null,
    onCountrySelected: ((WorldCountry) -> Unit)? = null,
    onComplete: (name: String, handle: String, email: String, location: String, bio: String, avatarResName: String) -> Unit,
    onStartChatting: () -> Unit,
    onBackFromStepOne: () -> Unit
) {
    var step by rememberSaveable { mutableStateOf(1) } // 1 = Email, 2 = Create password, 3 = Create profile, 4 = Select country, 5 = Account created!
    var generatedUsernameState by rememberSaveable { mutableStateOf<String?>(null) }
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var fullName by rememberSaveable { mutableStateOf(initialName) }
    var surname by rememberSaveable { mutableStateOf("") }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedBirthDay by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedBirthMonth by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedBirthYear by rememberSaveable { mutableStateOf<Int?>(null) }
    var activeBirthdatePickerType by rememberSaveable { mutableStateOf<String?>(null) } // "DAY", "MONTH", "YEAR"
    var selectedGender by rememberSaveable { mutableStateOf("Male") }
    val allWorldCountries = remember { getAllWorldCountries() }
    var countrySearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCountryIso by rememberSaveable { mutableStateOf("") }
    var bio by rememberSaveable { mutableStateOf("") }
    var selectedAvatar by rememberSaveable { mutableStateOf("") }
    var selectedPhotoUriString by rememberSaveable { mutableStateOf<String?>(null) }
    val avatarUrlState = remember { mutableStateOf<String?>(null) }
    var isSubmittingSignup by remember { mutableStateOf(false) }
    var signupProtectionError by rememberSaveable { mutableStateOf<String?>(null) }
    var lastReportedAttemptKey by remember { mutableStateOf("") }
    val signupCoroutineScope = rememberCoroutineScope()
    val currentContext = LocalContext.current

    LaunchedEffect(selectedPhotoUriString) {
        val uriStr = selectedPhotoUriString
        if (uriStr != null) {
            val uri = runCatching { Uri.parse(uriStr) }.getOrNull()
            if (uri != null && onUploadAvatar != null) {
                val url = onUploadAvatar(currentContext, uri)
                if (url != null) {
                    avatarUrlState.value = url
                    selectedAvatar = url
                }
            } else if (uri != null) {
                avatarUrlState.value = uriStr
                selectedAvatar = uriStr
            }
        }
    }
    var agreedToTermsAndPrivacy by rememberSaveable { mutableStateOf(false) }
    var showTermsRequiredError by rememberSaveable { mutableStateOf(false) }
    var activeLegalDialog by rememberSaveable { mutableStateOf<String?>(null) } // "TERMS" or "PRIVACY"

    val selectedWorldCountry = remember(selectedCountryIso, allWorldCountries) {
        allWorldCountries.firstOrNull { it.isoCode == selectedCountryIso }
    }

    val filteredOnboardingCountries = remember(countrySearchQuery, allWorldCountries) {
        val q = countrySearchQuery.trim()
        if (q.isEmpty()) {
            allWorldCountries
        } else {
            allWorldCountries.filter {
                it.name.contains(q, ignoreCase = true) || it.isoCode.contains(q, ignoreCase = true)
            }
        }
    }

    // Strictly auto-generated in lowercase from Full name & Surname (e.g. Tebogo + Seroke -> @tebogo_seroke)
    val autoGeneratedUsername = remember(fullName, surname) {
        val cleanFirst = fullName.trim().split("\\s+".toRegex()).firstOrNull()?.lowercase(Locale.US)?.replace("[^a-z0-9]".toRegex(), "") ?: ""
        val cleanLast = surname.trim().lowercase(Locale.US).replace("[^a-z0-9]".toRegex(), "")
        when {
            cleanFirst.isNotBlank() && cleanLast.isNotBlank() -> "@${cleanFirst}_${cleanLast}"
            cleanFirst.isNotBlank() -> "@$cleanFirst"
            cleanLast.isNotBlank() -> "@$cleanLast"
            else -> "@username"
        }
    }

    // Calculate user's exact age when Day, Month, and Year are selected
    val calculatedAge: Int? = remember(selectedBirthDay, selectedBirthMonth, selectedBirthYear) {
        val d = selectedBirthDay
        val m = selectedBirthMonth
        val y = selectedBirthYear
        if (d != null && m != null && y != null) {
            val today = Calendar.getInstance()
            var age = today.get(Calendar.YEAR) - y
            val todayMonth = today.get(Calendar.MONTH) + 1
            val todayDay = today.get(Calendar.DAY_OF_MONTH)
            if (todayMonth < m || (todayMonth == m && todayDay < d)) {
                age -= 1
            }
            age
        } else {
            null
        }
    }

    val isBirthdateUnder13 = calculatedAge != null && calculatedAge < 13
    val isBirthdateValid13Plus = calculatedAge != null && calculatedAge >= 13

    // Email format validation: allows valid emails like name@gmail.com, blocks incomplete/invalid formats like name@gmail
    val trimmedEmail = email.trim()
    val isEmailFormatValid = remember(trimmedEmail) {
        isValidEmailAddressFormat(trimmedEmail)
    }
    val isEmailFormatInvalid = trimmedEmail.isNotEmpty() && !isEmailFormatValid

    // Step validation states (Continue button stays untouchable until required fields are valid)
    val isStep1Valid = isEmailFormatValid
    val isPasswordAtLeast8 = password.length >= 8
    val isPasswordMatching = password.isNotEmpty() && password == confirmPassword
    val isStep2Valid = isPasswordAtLeast8 && isPasswordMatching
    val isReservedUsername = remember(autoGeneratedUsername) {
        com.example.security.OwnerAccountProtection.isReservedUsername(autoGeneratedUsername)
    }
    val isFakeOwnerClaim = remember(fullName, surname) {
        com.example.security.OwnerAccountProtection.isFakeOwnerClaim(
            fullName = "${fullName.trim()} ${surname.trim()}",
            bio = "",
            isOwner = false
        )
    }
    val isStep3FieldsReady = fullName.trim().isNotBlank() &&
        surname.trim().isNotBlank() &&
        isBirthdateValid13Plus &&
        agreedToTermsAndPrivacy
    val isStep3Valid = isStep3FieldsReady &&
        !isReservedUsername &&
        !isFakeOwnerClaim
    val isStep4Valid = selectedWorldCountry != null && agreedToTermsAndPrivacy

    LaunchedEffect(fullName, surname, isReservedUsername, isFakeOwnerClaim) {
        if (!isReservedUsername && !isFakeOwnerClaim) {
            signupProtectionError = null
        }
    }

    fun reportBlockedSignupAttempt(attemptedFullName: String, attemptedHandle: String, errorMsg: String) {
        signupProtectionError = errorMsg
        val dedupKey = "${attemptedFullName.trim().lowercase()}|${attemptedHandle.trim().lowercase()}"
        if (dedupKey.isNotBlank() && lastReportedAttemptKey != dedupKey) {
            lastReportedAttemptKey = dedupKey
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    com.example.network.SupabaseClient.submitImpersonationReport(
                        reporterId = "system",
                        reportedId = "",
                        attemptedName = attemptedFullName,
                        attemptedUsername = attemptedHandle,
                        reason = "Tried name: $attemptedFullName / username: $attemptedHandle"
                    )
                }
            }
        }
    }

    // Resolved created account details for Step 4 -> Step 5 ("Account created!")
    val resolvedFinalEmail = remember(email) {
        email.trim().ifBlank { "example@gmail.com" }
    }
    val resolvedFinalName = remember(fullName, surname, resolvedFinalEmail) {
        val emailPrefix = resolvedFinalEmail.substringBefore("@")
            .replace("[^a-zA-Z0-9]+".toRegex(), " ")
            .trim()
        val combinedInputName = listOf(fullName.trim(), surname.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        combinedInputName.ifBlank {
            if (emailPrefix.isNotBlank()) {
                emailPrefix.replaceFirstChar { it.uppercase() }
            } else {
                "John Doe"
            }
        }
    }
    val resolvedFinalHandle = remember(autoGeneratedUsername, resolvedFinalName) {
        if (autoGeneratedUsername != "@username") {
            autoGeneratedUsername
        } else {
            "@" + resolvedFinalName.lowercase(Locale.US)
                .replace("[^a-z0-9]+".toRegex(), "_")
                .trim('_')
        }
    }
    val resolvedFinalLocation = remember(selectedWorldCountry, initialLocation) {
        selectedWorldCountry?.let { "${it.name} ${it.flagEmoji}" } ?: initialLocation
    }

    val monthNames = remember {
        listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPhotoUriString = uri.toString()
            selectedAvatar = uri.toString()
        }
    }

    BackHandler {
        if (activeBirthdatePickerType != null) {
            activeBirthdatePickerType = null
        } else if (activeLegalDialog != null) {
            activeLegalDialog = null
        } else if (step > 1) {
            step -= 1
        } else {
            onBackFromStepOne()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("email_three_step_onboarding_screen")
    ) {
    if (activeBirthdatePickerType != null) {
        val pickerType = activeBirthdatePickerType!!
        AlertDialog(
            onDismissRequest = { activeBirthdatePickerType = null },
            containerColor = Color.White,
            title = {
                Text(
                    text = when (pickerType) {
                        "DAY" -> "Select Day"
                        "MONTH" -> "Select Month"
                        else -> "Select Year (1925–$currentYear)"
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0A0A0F)
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .testTag("birthdate_picker_list_$pickerType")
                ) {
                    when (pickerType) {
                        "DAY" -> {
                            val daysList = (1..31).toList()
                            items(daysList) { dayNum ->
                                val isSel = selectedBirthDay == dayNum
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) Color(0xFFF3EEFA) else Color.Transparent)
                                        .clickable {
                                            selectedBirthDay = dayNum
                                            activeBirthdatePickerType = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("birthdate_day_option_$dayNum"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%02d", dayNum),
                                        fontFamily = InterFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSel) Color(0xFF430687) else Color(0xFF111118)
                                    )
                                    if (isSel) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF430687),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        "MONTH" -> {
                            val monthsList = (1..12).toList()
                            items(monthsList) { monthNum ->
                                val isSel = selectedBirthMonth == monthNum
                                val mLabel = "${String.format(Locale.US, "%02d", monthNum)} - ${monthNames[monthNum - 1]}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) Color(0xFFF3EEFA) else Color.Transparent)
                                        .clickable {
                                            selectedBirthMonth = monthNum
                                            activeBirthdatePickerType = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("birthdate_month_option_$monthNum"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = mLabel,
                                        fontFamily = InterFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSel) Color(0xFF430687) else Color(0xFF111118)
                                    )
                                    if (isSel) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF430687),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            // List of years ending with currentYear
                            val yearsList = (1925..currentYear).toList().reversed()
                            items(yearsList) { yearNum ->
                                val isSel = selectedBirthYear == yearNum
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) Color(0xFFF3EEFA) else Color.Transparent)
                                        .clickable {
                                            selectedBirthYear = yearNum
                                            activeBirthdatePickerType = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("birthdate_year_option_$yearNum"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = yearNum.toString(),
                                        fontFamily = InterFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSel) Color(0xFF430687) else Color(0xFF111118)
                                    )
                                    if (isSel) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF430687),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeBirthdatePickerType = null }) {
                    Text(
                        text = "Close",
                        fontFamily = InterFontFamily,
                        color = Color(0xFF430687),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }

        if (activeLegalDialog != null) {
        val isTerms = activeLegalDialog == "TERMS"
        AlertDialog(
            onDismissRequest = { activeLegalDialog = null },
            containerColor = Color.White,
            title = {
                Text(
                    text = if (isTerms) "Terms of Service" else "Privacy Policy",
                    fontFamily = InterFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0A0A0F)
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isTerms) {
                        Text(
                            text = "Welcome to MegaChat Go, a flagship communication platform developed by Tebogo Thamiso Seroke (born 14 May 2009 in Serowe, Botswana at the age of 17), Co-Founder & CEO of Lyno Platforms and creator of Lyno AI.",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFF3A3A44)
                        )
                        Text(
                            text = "1. Account Registration & Eligibility: You must be at least 13 years old to register. Your @username is automatically generated from your Full name and Surname and locked for authentic identity verification.",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFF3A3A44)
                        )
                        Text(
                            text = "2. Acceptable Use: You agree to use MegaChat Go respectfully and lawfully, without impersonation, spam, or abuse.",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFF3A3A44)
                        )
                    } else {
                        Text(
                            text = "MegaChat Go Privacy Policy — Operated by Lyno Platforms, founded and led by Tebogo Thamiso Seroke (born 14 May 2009 in Serowe, Botswana), creator of Lyno AI.",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFF3A3A44)
                        )
                        Text(
                            text = "1. Data We Collect: We collect your email address, full name, surname, birthdate, gender, and country selection to create and secure your MegaChat profile.",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFF3A3A44)
                        )
                        Text(
                            text = "2. End-to-End Security: Your private messages and account credentials are protected with industry-standard security protocols developed by Lyno Platforms.",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFF3A3A44)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        agreedToTermsAndPrivacy = true
                        showTermsRequiredError = false
                        activeLegalDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF430687)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Agree & Close",
                        fontFamily = InterFontFamily,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { activeLegalDialog = null }) {
                    Text(
                        text = "Close",
                        fontFamily = InterFontFamily,
                        color = Color(0xFF50505A)
                    )
                }
            }
        )
    }

    if (step == 5) {
        val finalDisplayUsername = generatedUsernameState ?: resolvedFinalHandle
        AccountCreatedCelebrationScreen(
            createdUsername = finalDisplayUsername,
            onStartChatting = {
                onComplete(
                    resolvedFinalName,
                    finalDisplayUsername,
                    resolvedFinalEmail,
                    resolvedFinalLocation,
                    bio,
                    selectedAvatar
                )
                onStartChatting()
            }
        )
        return
    }

    if (step == 2) {
        // STEP 2 OF 4: Exact "Create password" screen matching the uploaded reference image
        val strengthLevel = remember(password) {
            when {
                password.isEmpty() -> 0
                password.length < 4 -> 1
                password.length < 6 -> 2
                password.length < 8 -> 3
                else -> 4
            }
        }
        val strengthLabel = when (strengthLevel) {
            0, 1 -> "Strength: Weak"
            2 -> "Strength: Fair"
            3 -> "Strength: Good"
            else -> "Strength: Strong"
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .testTag("create_new_account_form_screen"),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Progress Bar + "Step 2 of 4"
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF430687))
                        .testTag("step_2_password_progress_bar")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Step 2 of 4",
                        fontFamily = InterFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF8A8A93),
                        modifier = Modifier
                            .clickable { step = 1 }
                            .testTag("email_step_indicator_text")
                    )
                }
            }

            // Main Password Creation Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "Create password",
                    fontFamily = InterFontFamily,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0A0A0F),
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.testTag("create_password_title")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Secure your Lyno account",
                    fontFamily = InterFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF55555E),
                    modifier = Modifier.testTag("create_password_subtitle")
                )

                Spacer(modifier = Modifier.height(36.dp))

                // 1. "Password" Label + Input + Underline + 4-Segment Strength Bar
                Text(
                    text = "Password",
                    fontFamily = InterFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF50505A)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(8.dp))
                    SolidPurpleLockIcon(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(16.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (password.isEmpty()) {
                            Text(
                                text = "Enter password",
                                fontFamily = InterFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF8A8A93)
                            )
                        }
                        BasicTextField(
                            value = password,
                            onValueChange = { password = it },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                keyboardType = KeyboardType.Text,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Next
                            ),
                            textStyle = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF0A0A0F)
                            ),
                            cursorBrush = SolidColor(Color(0xFF430687)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_password_input")
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { passwordVisible = !passwordVisible }
                            .testTag("toggle_password_visibility"),
                        contentAlignment = Alignment.Center
                    ) {
                        PasswordEyeIcon(
                            isVisible = passwordVisible,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Deep purple underline under Password
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Color(0xFF430687))
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 4-Segment Strength Bar on the left + "Strength: Strong" on the right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (seg in 1..4) {
                            val isFilled = if (password.isEmpty()) true else seg <= strengthLevel
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(5.5.dp)
                                    .background(Color(0xFFC8E6C9))
                            ) {
                                if (isFilled) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.65f)
                                            .fillMaxHeight()
                                            .background(Color(0xFF52A463))
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (password.isEmpty()) "Strength: Strong" else strengthLabel,
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF8A8A93),
                        modifier = Modifier.testTag("password_strength_label")
                    )
                }

                Spacer(modifier = Modifier.height(34.dp))

                // 2. "Confirm password" Label + Input + Underline
                Text(
                    text = "Confirm password",
                    fontFamily = InterFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF50505A)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(8.dp))
                    SolidPurpleLockIcon(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(16.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (confirmPassword.isEmpty()) {
                            Text(
                                text = "Confirm password",
                                fontFamily = InterFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF8A8A93)
                            )
                        }
                        BasicTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            singleLine = true,
                            visualTransformation = if (confirmPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                keyboardType = KeyboardType.Text,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Done
                            ),
                            textStyle = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF0A0A0F)
                            ),
                            cursorBrush = SolidColor(Color(0xFF430687)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_password_input")
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { confirmPasswordVisible = !confirmPasswordVisible }
                            .testTag("toggle_confirm_password_visibility"),
                        contentAlignment = Alignment.Center
                    ) {
                        PasswordEyeIcon(
                            isVisible = confirmPasswordVisible,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Gray/purple underline under Confirm password
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(if (isPasswordMatching) Color(0xFF430687) else Color(0xFFB5B5BE))
                )

                Spacer(modifier = Modifier.height(34.dp))

                // Validation Row 1: "At least 8 characters"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("password_rule_8_chars")
                ) {
                    GreenCheckCircleIcon(
                        isPassed = isPasswordAtLeast8,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "At least 8 characters",
                        fontFamily = InterFontFamily,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF3E4E42)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Validation Row 2: "Must match"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("password_rule_must_match")
                ) {
                    GreenCheckCircleIcon(
                        isPassed = isPasswordMatching,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Must match",
                        fontFamily = InterFontFamily,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF3E4E42)
                    )
                }
            }

            // Bottom Button + Lyno Footer (untouchable until password is >= 8 chars and matches)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    onClick = {
                        if (isStep2Valid) {
                            step = 3
                        }
                    },
                    enabled = isStep2Valid,
                    color = if (isStep2Valid) {
                        Color(0xFF430687)
                    } else {
                        Color(0xFF430687).copy(alpha = 0.38f)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("email_step_continue_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        GoldenLightningBoltIcon(size = 22.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Continue",
                            fontFamily = InterFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .testTag("email_step_lyno_footer")
                ) {
                    WhatsAppStyleBoltBubbleIcon(
                        size = 20.dp,
                        strokeColor = Color(0xFF8A8A93),
                        modifier = Modifier.testTag("email_step_lyno_footer_icon")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "from Lyno",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF8A8A93)
                    )
                }
            }
        }
        return
    }

    if (step == 3) {
        // STEP 3 OF 4: Single-screen "Create your profile" layout moved slightly up so the stacked
        // "from" / "[icon] Lyno" footer is completely visible at the bottom.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(bottom = 12.dp)
                .testTag("create_new_account_form_screen"),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Full-Bleed Progress Bar + "Step 3 of 4"
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .testTag("step_3_top_progress_bar")
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.75f)
                            .fillMaxHeight()
                            .background(Color(0xFF430687))
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.25f)
                            .fillMaxHeight()
                            .background(Color(0xFF9C7AC9))
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Step 3 of 4",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF5E5E68),
                        modifier = Modifier
                            .clickable { step = 2 }
                            .testTag("email_step_indicator_text")
                    )
                }
            }

            // 2. Centered Dotted-Ring "Add photo" Circular Widget (moved slightly up & compact)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .clip(CircleShape)
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("create_profile_photo_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    DottedRingAddPhotoCanvas(
                        modifier = Modifier.fillMaxSize()
                    )
                    if (selectedPhotoUriString != null) {
                        AsyncImage(
                            model = Uri.parse(selectedPhotoUriString),
                            contentDescription = "Selected profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                        )
                    } else if (fullName.trim().isNotBlank() || surname.trim().isNotBlank()) {
                        val fInitial = fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: ""
                        val sInitial = surname.trim().firstOrNull()?.uppercaseChar()?.toString() ?: ""
                        val dynamicInitials = (fInitial + sInitial).ifBlank { "MC" }
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4B0082))
                                .testTag("onboarding_initials_avatar_preview"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dynamicInitials,
                                fontFamily = InterFontFamily,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Add photo",
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF5E5E68),
                    modifier = Modifier.testTag("add_photo_label")
                )
            }

            // 3. Main Form Content (shifted up with tighter vertical rhythm so footer is fully visible)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Heading: "Create your profile"
                Text(
                    text = "Create your profile",
                    fontFamily = InterFontFamily,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0A0A0F),
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.testTag("create_your_profile_title")
                )

                // Field 1: Full name (Icon on left + underlined field on right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PurplePersonOutlineIcon(
                        modifier = Modifier.size(25.dp),
                        strokeWidthDp = 2.3f
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (fullName.isEmpty()) {
                                Text(
                                    text = "Full name",
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF8373A1)
                                )
                            }
                            BasicTextField(
                                value = fullName,
                                onValueChange = { input ->
                                    // Strictly disallow any spacing/second names by stripping all whitespace characters immediately
                                    fullName = input.replace("\\s+".toRegex(), "")
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF0A0A0F)
                                ),
                                cursorBrush = SolidColor(Color(0xFF430687)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_account_name_input")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(Color(0xFF430687))
                        )
                    }
                }

                // Field 2: Surname (Icon on left + underlined field on right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PurplePersonOutlineIcon(
                        modifier = Modifier.size(25.dp),
                        strokeWidthDp = 2.3f
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (surname.isEmpty()) {
                                Text(
                                    text = "Surname",
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF666670)
                                )
                            }
                            BasicTextField(
                                value = surname,
                                onValueChange = { input ->
                                    // Strictly disallow any spacing/second names by stripping all whitespace characters immediately
                                    surname = input.replace("\\s+".toRegex(), "")
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF0A0A0F)
                                ),
                                cursorBrush = SolidColor(Color(0xFF430687)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_account_surname_input")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(Color(0xFF7E57B2))
                        )
                    }
                }

                // Section 3: Username (Auto-generated · locked pill)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Username",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF50505A)
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Surface(
                        color = Color(0xFF430687),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("auto_generated_username_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WhiteLockOutlineIcon(
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = autoGeneratedUsername,
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.testTag("auto_generated_username_text")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Auto-generated · locked",
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF555560),
                        modifier = Modifier.testTag("auto_generated_locked_label")
                    )

                    if (isReservedUsername) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Username reserved!",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD32F2F),
                            modifier = Modifier.testTag("auto_generated_username_reserved_error")
                        )
                    }
                    if (isFakeOwnerClaim) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "This name + bio combination is reserved for the owner of MegaChat Go!",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD32F2F),
                            modifier = Modifier.testTag("fake_owner_claim_error")
                        )
                    }
                }

                // Section 4: Birthdate (Lists of Days, Months, and Years ending with currentYear + 13+ Age Check)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Birthdate",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = if (isBirthdateUnder13) Color(0xFFD32F2F) else Color(0xFF50505A)
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PurpleCalendarGridIcon(
                            modifier = Modifier.size(24.dp)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .testTag("create_account_birthdate_input"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Day Selector (01..31)
                                Surface(
                                    onClick = { activeBirthdatePickerType = "DAY" },
                                    color = Color(0xFFF6F5FA),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isBirthdateUnder13) Color(0xFFD32F2F) else Color(0xFFD5C4EE)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .testTag("birthdate_select_day_button")
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = selectedBirthDay?.let {
                                                String.format(Locale.US, "%02d", it)
                                            } ?: "DD (Day)",
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = if (selectedBirthDay != null) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when {
                                                isBirthdateUnder13 -> Color(0xFFD32F2F)
                                                selectedBirthDay != null -> Color(0xFF0A0A0F)
                                                else -> Color(0xFF8C8C96)
                                            }
                                        )
                                    }
                                }

                                // Month Selector (01..12)
                                Surface(
                                    onClick = { activeBirthdatePickerType = "MONTH" },
                                    color = Color(0xFFF6F5FA),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isBirthdateUnder13) Color(0xFFD32F2F) else Color(0xFFD5C4EE)
                                    ),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(32.dp)
                                        .testTag("birthdate_select_month_button")
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = selectedBirthMonth?.let {
                                                "${monthNames[it - 1].take(3)} (${String.format(Locale.US, "%02d", it)})"
                                            } ?: "MM (Month)",
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = if (selectedBirthMonth != null) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when {
                                                isBirthdateUnder13 -> Color(0xFFD32F2F)
                                                selectedBirthMonth != null -> Color(0xFF0A0A0F)
                                                else -> Color(0xFF8C8C96)
                                            }
                                        )
                                    }
                                }

                                // Year Selector (1925..currentYear)
                                Surface(
                                    onClick = { activeBirthdatePickerType = "YEAR" },
                                    color = Color(0xFFF6F5FA),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isBirthdateUnder13) Color(0xFFD32F2F) else Color(0xFFD5C4EE)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .testTag("birthdate_select_year_button")
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = selectedBirthYear?.toString() ?: "YYYY (Year)",
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = if (selectedBirthYear != null) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when {
                                                isBirthdateUnder13 -> Color(0xFFD32F2F)
                                                selectedBirthYear != null -> Color(0xFF0A0A0F)
                                                else -> Color(0xFF8C8C96)
                                            }
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(
                                        if (isBirthdateUnder13) Color(0xFFD32F2F) else Color(0xFF7E57B2)
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.padding(start = 36.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfoCircleOutlineIcon(
                            color = if (isBirthdateUnder13) Color(0xFFD32F2F) else Color(0xFF50505A),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when {
                                isBirthdateUnder13 -> "Age: ${calculatedAge ?: 0} yrs — Must be 13 years or older (Access denied)"
                                isBirthdateValid13Plus -> "Age: ${calculatedAge ?: 13} yrs · Must be 13 years or older"
                                else -> "Must be 13 years or older"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = if (isBirthdateUnder13) FontWeight.Bold else FontWeight.Normal,
                            color = if (isBirthdateUnder13) Color(0xFFD32F2F) else Color(0xFF50505A),
                            modifier = Modifier.testTag("birthdate_age_validation_text")
                        )
                    }
                }

                // Section 5: Gender ("Male" & "Female" capsule pills)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Gender",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF50505A)
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val isMale = selectedGender == "Male"
                        Surface(
                            onClick = { selectedGender = "Male" },
                            color = if (isMale) Color(0xFF430687) else Color.White,
                            shape = RoundedCornerShape(999.dp),
                            border = if (isMale) null else BorderStroke(1.2.dp, Color(0xFFB8B8C2)),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("gender_male_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                MaleSilhouetteIcon(
                                    color = if (isMale) Color.White else Color(0xFF5A5A64),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = "Male",
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = if (isMale) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isMale) Color.White else Color(0xFF5A5A64)
                                )
                            }
                        }

                        val isFemale = selectedGender == "Female"
                        Surface(
                            onClick = { selectedGender = "Female" },
                            color = if (isFemale) Color(0xFF430687) else Color.White,
                            shape = RoundedCornerShape(999.dp),
                            border = if (isFemale) null else BorderStroke(1.2.dp, Color(0xFFB8B8C2)),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("gender_female_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                FemaleSilhouetteIcon(
                                    color = if (isFemale) Color.White else Color(0xFF5A5A64),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = "Female",
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = if (isFemale) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isFemale) Color.White else Color(0xFF5A5A64)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Required Terms of Service & Privacy Policy Checkbox + Bottom "⚡ Continue" Button + Stacked Lyno Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 2.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TermsAndPrivacyRequiredCheckboxRow(
                    checked = agreedToTermsAndPrivacy,
                    showError = showTermsRequiredError,
                    onCheckedChange = { isChecked ->
                        agreedToTermsAndPrivacy = isChecked
                        if (isChecked) showTermsRequiredError = false
                    },
                    onOpenTerms = { activeLegalDialog = "TERMS" },
                    onOpenPrivacy = { activeLegalDialog = "PRIVACY" }
                )

                Spacer(modifier = Modifier.height(4.dp))

                val displayedStep3Error = when {
                    isReservedUsername -> "Username reserved!"
                    isFakeOwnerClaim -> "This name + bio combination is reserved for the owner of MegaChat Go!"
                    else -> signupProtectionError
                }
                if (!displayedStep3Error.isNullOrBlank()) {
                    Text(
                        text = displayedStep3Error,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFD32F2F),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .testTag("signup_step3_protection_error")
                    )
                }

                Surface(
                    onClick = {
                        val combinedAttemptName = "${fullName.trim()} ${surname.trim()}".trim()
                        if (isReservedUsername) {
                            reportBlockedSignupAttempt(combinedAttemptName, autoGeneratedUsername, "Username reserved!")
                            android.widget.Toast.makeText(currentContext, "Username reserved!", android.widget.Toast.LENGTH_SHORT).show()
                            return@Surface
                        }
                        if (isFakeOwnerClaim) {
                            val msg = "This name + bio combination is reserved for the owner of MegaChat Go!"
                            reportBlockedSignupAttempt(combinedAttemptName, autoGeneratedUsername, msg)
                            android.widget.Toast.makeText(currentContext, msg, android.widget.Toast.LENGTH_LONG).show()
                            return@Surface
                        }
                        if (isStep3Valid) {
                            showTermsRequiredError = false
                            signupProtectionError = null
                            step = 4
                        }
                    },
                    enabled = isStep3FieldsReady,
                    color = if (isStep3Valid) {
                        Color(0xFF430687)
                    } else {
                        Color(0xFF430687).copy(alpha = 0.38f)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("email_step_continue_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        WhiteLightningBoltIcon(size = 19.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Continue",
                            fontFamily = InterFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bottom Footer: "from" on top of the icon and "Lyno"
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .testTag("email_step_lyno_footer")
                ) {
                    Text(
                        text = "from",
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF8A8A93),
                        modifier = Modifier.testTag("step3_lyno_footer_from_text")
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.testTag("step3_lyno_footer_brand_row")
                    ) {
                        WhatsAppStyleBoltBubbleIcon(
                            size = 18.dp,
                            strokeColor = Color(0xFF4B0D96),
                            boltColor = Color(0xFFF59E0B),
                            modifier = Modifier.testTag("email_step_lyno_footer_icon")
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Lyno",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A0B2E),
                            modifier = Modifier.testTag("step3_lyno_footer_lyno_text")
                        )
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("create_new_account_form_screen")
    ) {
        // Top Header: "<" purple chevron on the left, "Step X of 3" on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (step > 1) {
                            step -= 1
                        } else {
                            onBackFromStepOne()
                        }
                    }
                    .testTag("email_step_back_button"),
                contentAlignment = Alignment.CenterStart
            ) {
                Canvas(modifier = Modifier.size(22.dp)) {
                    val w = size.width
                    val h = size.height
                    val chevronPath = Path().apply {
                        moveTo(w * 0.68f, h * 0.14f)
                        lineTo(w * 0.24f, h * 0.50f)
                        lineTo(w * 0.68f, h * 0.86f)
                    }
                    drawPath(
                        path = chevronPath,
                        color = Color(0xFF430687),
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            Text(
                text = "Step $step of 4",
                fontFamily = InterFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF7B7B86),
                modifier = Modifier.testTag("email_step_indicator_text")
            )
        }

        // 4 Segmented Capsule Progress Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("email_step_progress_pills"),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            for (pillIndex in 1..4) {
                val isFilled = pillIndex <= step
                Surface(
                    color = if (isFilled) Color(0xFF430687) else Color(0xFFF2F2F5),
                    shape = RoundedCornerShape(999.dp),
                    border = if (isFilled) null else BorderStroke(1.3.dp, Color(0xFFB5B5BE)),
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                        .testTag("email_step_pill_$pillIndex")
                ) {}
            }
        }

        when (step) {
            1 -> {
                // Step 1 of 4: Exact "Enter your email" layout with "example@gmail.com" placeholder and @ email keyboard
                Spacer(modifier = Modifier.weight(0.38f))

                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Enter your email",
                        fontFamily = InterFontFamily,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A0615),
                        letterSpacing = (-0.3).sp,
                        modifier = Modifier.testTag("enter_your_email_title")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "We'll send you a verification code to your email",
                        fontFamily = InterFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF686777),
                        modifier = Modifier.testTag("enter_your_email_subtitle")
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    // Email Input Box with purple/red outlined envelope icon and "example@gmail.com" placeholder
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (isEmailFormatInvalid) 1.8.dp else 1.3.dp,
                            color = if (isEmailFormatInvalid) Color(0xFFD32F2F) else Color(0xFFC2C2C8)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .testTag("enter_email_input_container")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PurpleEnvelopeOutlineIcon(
                                color = if (isEmailFormatInvalid) Color(0xFFD32F2F) else Color(0xFF4B0D96),
                                modifier = Modifier.size(width = 30.dp, height = 22.dp)
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (email.isEmpty()) {
                                    Text(
                                        text = "example@gmail.com",
                                        fontFamily = InterFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFF767682)
                                    )
                                }
                                BasicTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.None,
                                        autoCorrectEnabled = false,
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    textStyle = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = if (isEmailFormatInvalid) Color(0xFFD32F2F) else Color(0xFF0A0615)
                                    ),
                                    cursorBrush = SolidColor(
                                        if (isEmailFormatInvalid) Color(0xFFD32F2F) else Color(0xFF430687)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("create_account_email_input")
                                )
                            }
                        }
                    }

                    if (isEmailFormatInvalid) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                                .testTag("email_format_error_row")
                        ) {
                            InfoCircleOutlineIcon(
                                color = Color(0xFFD32F2F),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Incorrect email format. Enter a valid email (e.g. example@gmail.com)",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFD32F2F),
                                modifier = Modifier.testTag("email_format_error_text")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(0.62f))
            }

            else -> {
                // Step 4 of 4: Select Country / Location from searchable list of all world countries
                // (User cannot skip selecting a country or edit the auto-generated locked username)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 10.dp)
                ) {
                    Text(
                        text = "Select your country",
                        fontFamily = InterFontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A0615),
                        letterSpacing = (-0.3).sp,
                        modifier = Modifier.testTag("select_country_step_title")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Choose your country from the list below",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF686777)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Read-only locked username summary pill (non-editable)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color(0xFF430687),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WhiteLockOutlineIcon(modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = autoGeneratedUsername,
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        Text(
                            text = "Auto-generated · locked",
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = Color(0xFF686777)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Search bar to search all countries in the world
                    Surface(
                        color = Color(0xFFF6F5FA),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, Color(0xFFD5D2E0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("onboarding_country_search_container")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search country",
                                tint = Color(0xFF430687),
                                modifier = Modifier.size(20.dp)
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (countrySearchQuery.isEmpty()) {
                                    Text(
                                        text = "Search country...",
                                        fontFamily = InterFontFamily,
                                        fontSize = 15.sp,
                                        color = Color(0xFF7B7B86)
                                    )
                                }
                                BasicTextField(
                                    value = countrySearchQuery,
                                    onValueChange = { countrySearchQuery = it },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Search
                                    ),
                                    textStyle = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 15.sp,
                                        color = Color(0xFF0A0615)
                                    ),
                                    cursorBrush = SolidColor(Color(0xFF430687)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_country_search_input")
                                )
                            }

                            if (countrySearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { countrySearchQuery = "" },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = Color(0xFF7B7B86),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Scrollable list of all world countries for selection
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFFE5E3EE)),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("onboarding_countries_list"),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(
                                items = filteredOnboardingCountries,
                                key = { it.isoCode }
                            ) { country ->
                                val isSelected = country.isoCode == selectedWorldCountry?.isoCode
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedCountryIso = country.isoCode
                                        }
                                        .background(
                                            if (isSelected) Color(0xFFF3EEFA) else Color.Transparent
                                        )
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .testTag("onboarding_country_item_${country.isoCode}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = country.flagEmoji,
                                        fontSize = 22.sp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = country.name,
                                            fontFamily = InterFontFamily,
                                            fontSize = 15.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color(0xFF430687) else Color(0xFF111118)
                                        )
                                        Text(
                                            text = country.isoCode,
                                            fontFamily = InterFontFamily,
                                            fontSize = 12.sp,
                                            color = Color(0xFF7B7B86)
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF430687),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = Color(0xFFF1EFF7),
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (step == 4) {
            TermsAndPrivacyRequiredCheckboxRow(
                checked = agreedToTermsAndPrivacy,
                showError = showTermsRequiredError,
                onCheckedChange = { isChecked ->
                    agreedToTermsAndPrivacy = isChecked
                    if (isChecked) showTermsRequiredError = false
                },
                onOpenTerms = { activeLegalDialog = "TERMS" },
                onOpenPrivacy = { activeLegalDialog = "PRIVACY" }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        val isBottomContinueEnabled = when (step) {
            1 -> isStep1Valid
            2 -> isStep2Valid
            3 -> isStep3FieldsReady
            else -> isStep4Valid
        }

        val currentContext = LocalContext.current
        val emailState = resolvedFinalEmail
        val passwordState = password
        val firstNameState = fullName.trim()
        val lastNameState = surname.trim()
        val dobState = String.format(
            Locale.US,
            "%02d-%02d-%04d",
            selectedBirthDay ?: 15,
            selectedBirthMonth ?: 8,
            selectedBirthYear ?: 2000
        )
        val countryState = selectedWorldCountry?.name ?: "Botswana"
        val selectedImageUri = selectedPhotoUriString?.takeIf { it.isNotBlank() }?.let {
            runCatching { Uri.parse(it) }.getOrNull()
        }

        if (!signupProtectionError.isNullOrBlank()) {
            Text(
                text = signupProtectionError.orEmpty(),
                fontFamily = InterFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD32F2F),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("signup_bottom_protection_error")
            )
        }

        // Bottom "⚡ Continue" Button (untouchable until current step's required fields are filled)
        Surface(
            onClick = {
                val combinedAttemptName = "${fullName.trim()} ${surname.trim()}".trim()
                when (step) {
                    1 -> {
                        if (isStep1Valid) step = 2
                    }
                    2 -> {
                        if (isStep2Valid) step = 3
                    }
                    3 -> {
                        if (isReservedUsername) {
                            reportBlockedSignupAttempt(combinedAttemptName, autoGeneratedUsername, "Username reserved!")
                            android.widget.Toast.makeText(currentContext, "Username reserved!", android.widget.Toast.LENGTH_SHORT).show()
                            return@Surface
                        }
                        if (isFakeOwnerClaim) {
                            val msg = "This name + bio combination is reserved for the owner of MegaChat Go!"
                            reportBlockedSignupAttempt(combinedAttemptName, autoGeneratedUsername, msg)
                            android.widget.Toast.makeText(currentContext, msg, android.widget.Toast.LENGTH_LONG).show()
                            return@Surface
                        }
                        if (isStep3Valid) {
                            signupProtectionError = null
                            step = 4
                        }
                    }
                    else -> {
                        if (isReservedUsername || com.example.security.OwnerAccountProtection.isReservedUsername(resolvedFinalHandle)) {
                            reportBlockedSignupAttempt(combinedAttemptName, resolvedFinalHandle, "Username reserved!")
                            android.widget.Toast.makeText(currentContext, "Username reserved!", android.widget.Toast.LENGTH_SHORT).show()
                            return@Surface
                        }
                        if (isFakeOwnerClaim) {
                            val msg = "This name + bio combination is reserved for the owner of MegaChat Go!"
                            reportBlockedSignupAttempt(combinedAttemptName, resolvedFinalHandle, msg)
                            android.widget.Toast.makeText(currentContext, msg, android.widget.Toast.LENGTH_LONG).show()
                            return@Surface
                        }
                        if (!isStep4Valid || isSubmittingSignup) return@Surface
                        val chosenCountry = selectedWorldCountry ?: return@Surface
                        val isOnlineNow = try {
                            val cm = currentContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                            val net = cm?.activeNetwork
                            val caps = if (net != null) cm.getNetworkCapabilities(net) else null
                            caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                        } catch (_: Exception) {
                            true
                        }
                        if (!isOnlineNow) {
                            android.widget.Toast.makeText(
                                currentContext,
                                "Check your Internet connection and try again",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                            return@Surface
                        }
                        onCountrySelected?.invoke(chosenCountry)
                        isSubmittingSignup = true
                        onWireSignupFinalStep?.invoke(
                            currentContext,
                            emailState, // from Screen 1
                            passwordState,
                            firstNameState, // Tebogo
                            lastNameState, // Seroke
                            dobState, // 15-08-2000
                            countryState, // Botswana
                            selectedGender, // Gender
                            selectedPhotoUriString, // original selected local photo URI to be uploaded after auth session creation
                            { generatedUsername ->
                                isSubmittingSignup = false
                                println(generatedUsername)
                                generatedUsernameState = generatedUsername
                                step = 5
                            },
                            { friendlyErr ->
                                isSubmittingSignup = false
                                val safeMsg = com.example.network.SupabaseClient.sanitizeAuthErrorMessageForUi(
                                    friendlyErr,
                                    "Check your Internet connection and try again"
                                )
                                android.widget.Toast.makeText(
                                    currentContext,
                                    safeMsg,
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    }
                }
            },
            enabled = isBottomContinueEnabled && !isSubmittingSignup,
            color = if (isBottomContinueEnabled && !isSubmittingSignup) {
                Color(0xFF430687)
            } else {
                Color(0xFF430687).copy(alpha = 0.38f)
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .testTag(if (step == 4) "create_account_submit_button" else "email_step_continue_button")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isSubmittingSignup) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Creating account...",
                        fontFamily = InterFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                } else {
                    if (step == 1) {
                        GoldenLightningBoltIcon(size = 22.dp)
                    } else {
                        WhiteLightningBoltIcon(size = 20.dp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Continue",
                        fontFamily = InterFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Bottom Footer: WhatsApp-style chat bubble with ⚡️ inside + "from Lyno"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
                .testTag("email_step_lyno_footer")
        ) {
            WhatsAppStyleBoltBubbleIcon(
                size = 22.dp,
                strokeColor = Color(0xFF8A8A93),
                modifier = Modifier.testTag("email_step_lyno_footer_icon")
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = "from Lyno",
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF8A8A93)
            )
        }
    }
    }
}

/**
 * Required checkbox row at the bottom of the registration screen for the user to agree
 * to the Terms of Service and Privacy Policy before proceeding.
 */
@Composable
private fun TermsAndPrivacyRequiredCheckboxRow(
    checked: Boolean,
    showError: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("terms_privacy_agreement_container")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onCheckedChange(!checked) }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onCheckedChange(it) },
                colors = CheckboxDefaults.colors(
                    checkedColor = Color(0xFF430687),
                    uncheckedColor = if (showError) Color(0xFFD32F2F) else Color(0xFF7E57B2),
                    checkmarkColor = Color.White
                ),
                modifier = Modifier
                    .size(24.dp)
                    .testTag("terms_privacy_checkbox")
            )

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "I agree to the ",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    color = Color(0xFF50505A)
                )
                Text(
                    text = "Terms of Service",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF430687),
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable { onOpenTerms() }
                        .testTag("terms_of_service_link")
                )
                Text(
                    text = " and ",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    color = Color(0xFF50505A)
                )
                Text(
                    text = "Privacy Policy",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF430687),
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable { onOpenPrivacy() }
                        .testTag("privacy_policy_link")
                )
                Text(
                    text = " *",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD32F2F)
                )
            }
        }

        if (showError && !checked) {
            Text(
                text = "Please agree to the Terms of Service and Privacy Policy to continue.",
                fontFamily = InterFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFD32F2F),
                modifier = Modifier
                    .padding(start = 34.dp, top = 2.dp)
                    .testTag("terms_privacy_error_text")
            )
        }
    }
}

/**
 * Dotted-ring "Add photo" circle with 3 concentric rings of fine purple dots, a solid purple circle,
 * and a centered smaller purple circle containing a '+' plus sign, matching the Step 2 screenshot.
 */
@Composable
private fun DottedRingAddPhotoCanvas(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val purple = Color(0xFF430687)

        // 3 Concentric Outer Dotted Rings
        val ringSpecs = listOf(
            Triple(w * 0.415f, 64, 1.15.dp.toPx()),
            Triple(w * 0.450f, 72, 0.95.dp.toPx()),
            Triple(w * 0.482f, 80, 0.75.dp.toPx())
        )
        ringSpecs.forEach { (radius, dotCount, dotRadius) ->
            for (i in 0 until dotCount) {
                val angle = (2.0 * PI * i) / dotCount
                val dx = cx + (radius * cos(angle)).toFloat()
                val dy = cy + (radius * sin(angle)).toFloat()
                drawCircle(
                    color = purple.copy(alpha = 0.78f),
                    radius = dotRadius,
                    center = Offset(dx, dy)
                )
            }
        }

        // Solid Inner Purple Ring
        drawCircle(
            color = purple,
            radius = w * 0.375f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.2.dp.toPx())
        )

        // Center Small Purple Circle Outline
        val innerPlusCircleRadius = w * 0.125f
        drawCircle(
            color = purple,
            radius = innerPlusCircleRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // '+' Plus Sign Inside Center Small Circle
        val plusHalfArm = innerPlusCircleRadius * 0.48f
        drawLine(
            color = purple,
            start = Offset(cx - plusHalfArm, cy),
            end = Offset(cx + plusHalfArm, cy),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = purple,
            start = Offset(cx, cy - plusHalfArm),
            end = Offset(cx, cy + plusHalfArm),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Outlined white padlock icon inside the "@tebogo_seroke" username capsule pill.
 */
@Composable
private fun WhiteLockOutlineIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = 1.6.dp.toPx()

        // Lock body rounded rect
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.18f, h * 0.45f),
            size = Size(w * 0.64f, h * 0.46f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
            style = Stroke(width = strokePx)
        )

        // Top shackle U-arch
        val shacklePath = Path().apply {
            moveTo(w * 0.31f, h * 0.45f)
            lineTo(w * 0.31f, h * 0.29f)
            cubicTo(
                w * 0.31f, h * 0.13f,
                w * 0.69f, h * 0.13f,
                w * 0.69f, h * 0.29f
            )
            lineTo(w * 0.69f, h * 0.45f)
        }
        drawPath(
            path = shacklePath,
            color = Color.White,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        // Center keyhole dot
        drawCircle(
            color = Color.White,
            radius = 1.3.dp.toPx(),
            center = Offset(w * 0.50f, h * 0.68f)
        )
    }
}

/**
 * Purple outlined calendar icon with top rings and a 3x3 grid of dots inside, matching the Birthdate field.
 */
@Composable
private fun PurpleCalendarGridIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val purple = Color(0xFF430687)
        val strokePx = 2.0.dp.toPx()

        // Outer calendar rounded box
        drawRoundRect(
            color = purple,
            topLeft = Offset(w * 0.10f, h * 0.18f),
            size = Size(w * 0.80f, h * 0.74f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = strokePx)
        )

        // Horizontal header divider line
        drawLine(
            color = purple,
            start = Offset(w * 0.10f, h * 0.38f),
            end = Offset(w * 0.90f, h * 0.38f),
            strokeWidth = strokePx
        )

        // Two top vertical binding pegs
        drawLine(
            color = purple,
            start = Offset(w * 0.32f, h * 0.08f),
            end = Offset(w * 0.32f, h * 0.24f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = purple,
            start = Offset(w * 0.68f, h * 0.08f),
            end = Offset(w * 0.68f, h * 0.24f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )

        // 3x3 Grid of small dots inside the calendar body
        val cols = listOf(0.30f, 0.50f, 0.70f)
        val rows = listOf(0.51f, 0.64f, 0.77f)
        val dotR = 1.4.dp.toPx()
        for (r in rows) {
            for (c in cols) {
                drawCircle(
                    color = purple,
                    radius = dotR,
                    center = Offset(w * c, h * r)
                )
            }
        }
    }
}

/**
 * Outlined circle 'i' info icon next to "Must be 13 years or older".
 */
@Composable
private fun InfoCircleOutlineIcon(
    color: Color = Color(0xFF50505A),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = 1.2.dp.toPx()

        drawCircle(
            color = color,
            radius = w * 0.44f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = strokePx)
        )

        // Top dot of 'i'
        drawCircle(
            color = color,
            radius = 0.9.dp.toPx(),
            center = Offset(w * 0.50f, h * 0.31f)
        )

        // Vertical stem of 'i'
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.46f),
            end = Offset(w * 0.50f, h * 0.72f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Solid deep purple padlock icon with shackle and white keyhole dot for Password fields in Step 2 of 4.
 */
@Composable
private fun SolidPurpleLockIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val purple = Color(0xFF430687)

        // Shackle U-arch
        val shacklePath = Path().apply {
            moveTo(w * 0.28f, h * 0.44f)
            lineTo(w * 0.28f, h * 0.27f)
            cubicTo(
                w * 0.28f, h * 0.08f,
                w * 0.72f, h * 0.08f,
                w * 0.72f, h * 0.27f
            )
            lineTo(w * 0.72f, h * 0.44f)
        }
        drawPath(
            path = shacklePath,
            color = purple,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Solid lock body rounded rectangle
        drawRoundRect(
            color = purple,
            topLeft = Offset(w * 0.14f, h * 0.42f),
            size = Size(w * 0.72f, h * 0.50f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // White keyhole circle + stem
        drawCircle(
            color = Color.White,
            radius = 1.8.dp.toPx(),
            center = Offset(w * 0.50f, h * 0.62f)
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.50f, h * 0.64f),
            end = Offset(w * 0.50f, h * 0.77f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Eye visibility icon on the right side of Password and Confirm Password fields in Step 2 of 4.
 */
@Composable
private fun PasswordEyeIcon(
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gray = Color(0xFF75757F)
        val strokePx = 1.8.dp.toPx()

        val eyePath = Path().apply {
            moveTo(w * 0.08f, h * 0.50f)
            cubicTo(
                w * 0.28f, h * 0.20f,
                w * 0.72f, h * 0.20f,
                w * 0.92f, h * 0.50f
            )
            cubicTo(
                w * 0.72f, h * 0.80f,
                w * 0.28f, h * 0.80f,
                w * 0.08f, h * 0.50f
            )
            close()
        }
        drawPath(
            path = eyePath,
            color = gray,
            style = Stroke(width = strokePx, join = StrokeJoin.Round)
        )

        drawCircle(
            color = gray,
            radius = w * 0.13f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = strokePx)
        )

        if (!isVisible) {
            drawCircle(
                color = gray,
                radius = w * 0.05f,
                center = Offset(w * 0.50f, h * 0.50f)
            )
        } else {
            drawLine(
                color = gray,
                start = Offset(w * 0.18f, h * 0.82f),
                end = Offset(w * 0.82f, h * 0.18f),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Green circle with a white checkmark inside for the password requirement items in Step 2 of 4.
 */
@Composable
private fun GreenCheckCircleIcon(
    isPassed: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val circleColor = if (isPassed) Color(0xFF3DBE62) else Color(0xFFC5C5CE)

        drawCircle(
            color = circleColor,
            radius = w * 0.48f,
            center = Offset(w * 0.50f, h * 0.50f)
        )

        val checkPath = Path().apply {
            moveTo(w * 0.28f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.68f)
            lineTo(w * 0.73f, h * 0.35f)
        }
        drawPath(
            path = checkPath,
            color = Color.White,
            style = Stroke(
                width = 2.0.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Standing Male silhouette icon inside the "Male" gender pill button.
 */
@Composable
private fun MaleSilhouetteIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Head
        drawCircle(
            color = color,
            radius = w * 0.14f,
            center = Offset(w * 0.50f, h * 0.15f)
        )

        // Torso & shoulders
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.30f, h * 0.33f),
            size = Size(w * 0.40f, h * 0.30f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )

        // Left leg & Right leg
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.35f, h * 0.60f),
            size = Size(w * 0.12f, h * 0.34f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.53f, h * 0.60f),
            size = Size(w * 0.12f, h * 0.34f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}

/**
 * Standing Female silhouette icon inside the "Female" gender pill button.
 */
@Composable
private fun FemaleSilhouetteIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Head
        drawCircle(
            color = color,
            radius = w * 0.14f,
            center = Offset(w * 0.50f, h * 0.15f)
        )

        // Flared dress / torso path
        val dressPath = Path().apply {
            moveTo(w * 0.38f, h * 0.33f)
            lineTo(w * 0.62f, h * 0.33f)
            lineTo(w * 0.74f, h * 0.66f)
            lineTo(w * 0.26f, h * 0.66f)
            close()
        }
        drawPath(path = dressPath, color = color)

        // Left leg & Right leg
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.37f, h * 0.64f),
            size = Size(w * 0.10f, h * 0.30f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.53f, h * 0.64f),
            size = Size(w * 0.10f, h * 0.30f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}

/**
 * Purple outlined person icon matching both the circular avatar placeholder and the Full Name input field icon.
 */
@Composable
private fun PurplePersonOutlineIcon(
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.2f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = strokeWidthDp.dp.toPx()
        val purple = Color(0xFF4B0D96)

        // Head circle
        drawCircle(
            color = purple,
            radius = w * 0.21f,
            center = Offset(w * 0.50f, h * 0.30f),
            style = Stroke(width = strokePx)
        )

        // Shoulders / body rounded arch
        val bodyPath = Path().apply {
            moveTo(w * 0.17f, h * 0.86f)
            lineTo(w * 0.17f, h * 0.75f)
            cubicTo(
                w * 0.17f, h * 0.61f,
                w * 0.30f, h * 0.56f,
                w * 0.50f, h * 0.56f
            )
            cubicTo(
                w * 0.70f, h * 0.56f,
                w * 0.83f, h * 0.61f,
                w * 0.83f, h * 0.75f
            )
            lineTo(w * 0.83f, h * 0.86f)
        }
        drawPath(
            path = bodyPath,
            color = purple,
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * White outlined camera icon inside the circular deep purple camera badge on the avatar picker.
 */
@Composable
private fun WhiteCameraOutlineIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = 1.9.dp.toPx()

        val cameraPath = Path().apply {
            // Top-left shoulder to viewfinder hump
            moveTo(w * 0.18f, h * 0.30f)
            lineTo(w * 0.31f, h * 0.30f)
            lineTo(w * 0.38f, h * 0.18f)
            lineTo(w * 0.62f, h * 0.18f)
            lineTo(w * 0.69f, h * 0.30f)
            lineTo(w * 0.82f, h * 0.30f)
            // Right edge
            cubicTo(
                w * 0.90f, h * 0.30f,
                w * 0.92f, h * 0.35f,
                w * 0.92f, h * 0.42f
            )
            lineTo(w * 0.92f, h * 0.76f)
            // Bottom-right corner
            cubicTo(
                w * 0.92f, h * 0.83f,
                w * 0.88f, h * 0.86f,
                w * 0.80f, h * 0.86f
            )
            lineTo(w * 0.20f, h * 0.86f)
            // Bottom-left corner
            cubicTo(
                w * 0.12f, h * 0.86f,
                w * 0.08f, h * 0.83f,
                w * 0.08f, h * 0.76f
            )
            lineTo(w * 0.08f, h * 0.42f)
            // Top-left corner
            cubicTo(
                w * 0.08f, h * 0.35f,
                w * 0.10f, h * 0.30f,
                w * 0.18f, h * 0.30f
            )
            close()
        }

        drawPath(
            path = cameraPath,
            color = Color.White,
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Central camera lens circle
        drawCircle(
            color = Color.White,
            radius = w * 0.17f,
            center = Offset(w * 0.50f, h * 0.57f),
            style = Stroke(width = strokePx)
        )
    }
}

/**
 * Crisp white lightning bolt icon inside the Continue button on Step 2 ("Create your profile").
 */
@Composable
private fun WhiteLightningBoltIcon(
    size: androidx.compose.ui.unit.Dp = 20.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val boltPath = Path().apply {
            moveTo(w * 0.58f, h * 0.06f)
            lineTo(w * 0.20f, h * 0.54f)
            lineTo(w * 0.49f, h * 0.54f)
            lineTo(w * 0.38f, h * 0.94f)
            lineTo(w * 0.80f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(
            path = boltPath,
            color = Color.White
        )
    }
}

/**
 * Validates that an email address has a complete, well-formed local part and domain with extension
 * (e.g. allows `<name>@gmail.com`, rejects `<name>@gmail` or `<name>@`).
 */
internal fun isValidEmailAddressFormat(rawEmail: String): Boolean {
    val trimmed = rawEmail.trim()
    if (trimmed.isEmpty() || trimmed.contains(" ")) return false

    val parts = trimmed.split("@")
    if (parts.size != 2) return false

    val localPart = parts[0]
    val domainPart = parts[1]
    if (localPart.isEmpty() || domainPart.isEmpty()) return false

    // Validate local part (the name of the email the user enters)
    if (localPart.startsWith(".") || localPart.endsWith(".") || localPart.contains("..")) return false
    val localRegex = Regex("^[A-Za-z0-9._%+\\-]+$")
    if (!localRegex.matches(localPart)) return false

    // Domain must contain at least one dot and a valid extension (e.g. gmail.com, NOT just gmail)
    if (!domainPart.contains(".")) return false
    if (domainPart.startsWith(".") || domainPart.endsWith(".") || domainPart.contains("..")) return false

    val domainLabels = domainPart.split(".")
    if (domainLabels.size < 2) return false
    val labelRegex = Regex("^[A-Za-z0-9](?:[A-Za-z0-9\\-]*[A-Za-z0-9])?$")
    if (!domainLabels.all { it.isNotEmpty() && labelRegex.matches(it) }) return false

    // Host name before extension (e.g. "gmail") must be at least 2 characters
    if (domainLabels.first().length < 2) return false

    // Top-level domain (e.g. "com") must be at least 2 alphabetic characters
    val tld = domainLabels.last()
    if (tld.length < 2 || !tld.all { it.isLetter() }) return false

    // Ensure @gmail addresses use the full gmail.com domain
    if (domainLabels.first().equals("gmail", ignoreCase = true) &&
        !domainPart.equals("gmail.com", ignoreCase = true)
    ) {
        return false
    }

    return true
}

/**
 * Purple outlined envelope icon matching the "Enter your email" input field icon.
 */
@Composable
private fun PurpleEnvelopeOutlineIcon(
    color: Color = Color(0xFF4B0D96),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = 2.1.dp.toPx()
        val purple = color

        // Outer rounded envelope body
        drawRoundRect(
            color = purple,
            topLeft = Offset(strokePx / 2f, strokePx / 2f),
            size = Size(w - strokePx, h - strokePx),
            cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
            style = Stroke(width = strokePx)
        )

        // Top envelope V-flap
        val flapPath = Path().apply {
            moveTo(w * 0.06f, h * 0.12f)
            lineTo(w * 0.50f, h * 0.58f)
            lineTo(w * 0.94f, h * 0.12f)
        }
        drawPath(
            path = flapPath,
            color = purple,
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Bottom-left and bottom-right diagonal fold lines
        drawLine(
            color = purple,
            start = Offset(w * 0.06f, h * 0.88f),
            end = Offset(w * 0.38f, h * 0.46f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = purple,
            start = Offset(w * 0.94f, h * 0.88f),
            end = Offset(w * 0.62f, h * 0.46f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
    }
}

/**
 * WhatsApp-style outlined chat bubble with the ⚡️ lightning bolt inside it for the "from Lyno" footer.
 */
@Composable
fun WhatsAppStyleBoltBubbleIcon(
    size: androidx.compose.ui.unit.Dp = 22.dp,
    strokeColor: Color = Color(0xFF8A8A93),
    boltColor: Color = Color(0xFFF59E0B),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Outlined speech bubble with bottom-left tail (same silhouette as WhatsApp's chat bubble)
        val bubblePath = Path().apply {
            moveTo(w * 0.52f, h * 0.10f)
            cubicTo(
                w * 0.82f, h * 0.10f,
                w * 0.94f, h * 0.29f,
                w * 0.92f, h * 0.51f
            )
            cubicTo(
                w * 0.90f, h * 0.72f,
                w * 0.67f, h * 0.84f,
                w * 0.40f, h * 0.82f
            )
            // Bottom-left tail
            lineTo(w * 0.16f, h * 0.90f)
            lineTo(w * 0.23f, h * 0.71f)
            cubicTo(
                w * 0.10f, h * 0.59f,
                w * 0.10f, h * 0.35f,
                w * 0.21f, h * 0.21f
            )
            cubicTo(
                w * 0.29f, h * 0.13f,
                w * 0.40f, h * 0.10f,
                w * 0.52f, h * 0.10f
            )
            close()
        }

        drawPath(
            path = bubblePath,
            color = strokeColor,
            style = Stroke(
                width = 1.7.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // ⚡️ Lightning bolt inside the chat bubble (just like WhatsApp has the phone icon inside the chat bubble)
        val boltPath = Path().apply {
            moveTo(w * 0.57f, h * 0.24f)
            lineTo(w * 0.37f, h * 0.49f)
            lineTo(w * 0.51f, h * 0.49f)
            lineTo(w * 0.44f, h * 0.72f)
            lineTo(w * 0.67f, h * 0.45f)
            lineTo(w * 0.53f, h * 0.45f)
            close()
        }

        drawPath(
            path = boltPath,
            color = boltColor
        )
    }
}

/**
 * Exact "Welcome to MegaChat" onboarding screen shown after the user taps "Create new account"
 * on the Logged-in Accounts screen:
 * - Rich purple wave + bokeh hero section with the 3D white chat bubble & golden lightning bolt inside
 * - Rounded white bottom sheet with:
 *   - "Welcome to\nMegaChat"
 *   - "Fast, secure messaging with lightning speed"
 *   - 3 feature cards: "Lightning Fast", "Secure & Private", "Beautiful Chats"
 *   - Deep purple pill button: "⚡ Get Started"
 *   - Footer: "[Chat bubble with ⚡️ inside] from Lyno"
 */
@Composable
fun WelcomeToMegaChatScreen(
    onGetStarted: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF390873))
            .testTag("create_new_account_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("welcome_to_megachat_screen")
        ) {
        // 1. Top Half: Purple Wave + Bokeh Hero Section with 3D Chat Bubble & Golden Lightning Bolt
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.54f)
                .align(Alignment.TopCenter),
            contentAlignment = Alignment.Center
        ) {
            // Sweeping 3D Purple Waves & Glowing Bokeh Particles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Base deep royal purple gradient
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF430C87),
                            Color(0xFF5615A8),
                            Color(0xFF34076B),
                            Color(0xFF280454)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )

                // Soft ambient glow behind the central chat bubble
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF8B3DFF).copy(alpha = 0.55f),
                            Color(0xFF6B21A8).copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.48f),
                        radius = w * 0.55f
                    ),
                    center = Offset(w * 0.50f, h * 0.48f),
                    radius = w * 0.55f
                )

                // Upper-left soft glowing bokeh orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF9333EA).copy(alpha = 0.55f),
                            Color(0xFF7E22CE).copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.30f, h * 0.14f),
                        radius = w * 0.14f
                    ),
                    center = Offset(w * 0.30f, h * 0.14f),
                    radius = w * 0.14f
                )

                // Flowing diagonal S-wave ribbon 1 (luminous violet wave sweeping from bottom-left to upper-right)
                val wavePath1 = Path().apply {
                    moveTo(0f, h * 0.78f)
                    cubicTo(
                        w * 0.28f, h * 0.54f,
                        w * 0.62f, h * 0.60f,
                        w, h * 0.22f
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = wavePath1,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF8B3DFF).copy(alpha = 0.42f),
                            Color(0xFF5B16A6).copy(alpha = 0.55f),
                            Color(0xFF2E065E).copy(alpha = 0.85f)
                        ),
                        start = Offset(0f, h * 0.45f),
                        end = Offset(w, h)
                    )
                )

                // Flowing diagonal S-wave ribbon 2 (brighter crest highlight)
                val wavePath2 = Path().apply {
                    moveTo(w * 0.08f, h * 0.95f)
                    cubicTo(
                        w * 0.36f, h * 0.64f,
                        w * 0.74f, h * 0.52f,
                        w * 1.05f, h * 0.36f
                    )
                    lineTo(w * 1.05f, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = wavePath2,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFA855F7).copy(alpha = 0.34f),
                            Color(0xFF4C0E9B).copy(alpha = 0.65f),
                            Color(0xFF2B0558).copy(alpha = 0.95f)
                        ),
                        start = Offset(w * 0.2f, h * 0.5f),
                        end = Offset(w * 0.9f, h)
                    )
                )

                // Sparkle / Bokeh dots matching the reference image
                val sparkles = listOf(
                    Triple(0.75f, 0.24f, 6.5f),
                    Triple(0.79f, 0.20f, 3.5f),
                    Triple(0.16f, 0.58f, 4.5f),
                    Triple(0.28f, 0.72f, 4.0f),
                    Triple(0.47f, 0.80f, 5.5f),
                    Triple(0.84f, 0.75f, 3.5f),
                    Triple(0.64f, 0.16f, 3.0f)
                )
                sparkles.forEach { (fx, fy, radiusDp) ->
                    val center = Offset(w * fx, h * fy)
                    val r = radiusDp.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFE9D5FF).copy(alpha = 0.85f),
                                Color(0xFFC084FC).copy(alpha = 0.35f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = r * 2.4f
                        ),
                        center = center,
                        radius = r * 2.4f
                    )
                    drawCircle(
                        color = Color(0xFFF3E8FF).copy(alpha = 0.9f),
                        center = center,
                        radius = r * 0.55f
                    )
                }
            }

            // Centerpiece 3D White Speech Bubble with Golden Lightning Bolt inside
            Hero3DChatBubbleWithBolt(
                modifier = Modifier
                    .size(230.dp)
                    .offset(y = (-12).dp)
                    .testTag("welcome_hero_chat_bubble")
            )
        }

        // 2. Bottom White Sheet with Rounded Top Corners
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.53f)
                .align(Alignment.BottomCenter)
                .testTag("welcome_bottom_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 34.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Title: "Welcome to\nMegaChat"
                    Text(
                        text = "Welcome to\nMegaChat",
                        fontFamily = InterFontFamily,
                        fontSize = 35.sp,
                        lineHeight = 41.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F0722),
                        textAlign = TextAlign.Center,
                        letterSpacing = (-0.5).sp,
                        modifier = Modifier.testTag("welcome_megachat_title")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Subtitle: "Fast, secure messaging with lightning speed"
                    Text(
                        text = "Fast, secure messaging with lightning speed",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF5A586E),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("welcome_megachat_subtitle")
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    // 3 Feature Pills Row: Lightning Fast | Secure & Private | Beautiful Chats
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("welcome_features_row"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WelcomeFeaturePill(
                            titleLine1 = "Lightning",
                            titleLine2 = "Fast",
                            iconType = WelcomeFeatureIconType.BOLT,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feature_pill_lightning_fast")
                        )
                        WelcomeFeaturePill(
                            titleLine1 = "Secure &",
                            titleLine2 = "Private",
                            iconType = WelcomeFeatureIconType.SHIELD_LOCK,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feature_pill_secure_private")
                        )
                        WelcomeFeaturePill(
                            titleLine1 = "Beautiful",
                            titleLine2 = "Chats",
                            iconType = WelcomeFeatureIconType.BEAUTIFUL_CHATS,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feature_pill_beautiful_chats")
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    // "⚡ Get Started" Deep Purple Pill Button
                    Surface(
                        onClick = onGetStarted,
                        color = Color(0xFF430687),
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("welcome_get_started_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            GoldenLightningBoltIcon(size = 24.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Get Started",
                                fontFamily = InterFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Footer: Chat bubble with ⚡️ icon inside + "from Lyno"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("welcome_from_lyno_footer")
                ) {
                    LynoChatBubbleBoltIcon(
                        size = 22.dp,
                        bubbleColor = Color(0xFF4B0D96),
                        modifier = Modifier.testTag("welcome_lyno_footer_icon")
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "from Lyno",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6E6B7B)
                    )
                }
            }
        }
    }
}
}

private enum class WelcomeFeatureIconType {
    BOLT,
    SHIELD_LOCK,
    BEAUTIFUL_CHATS
}

@Composable
private fun WelcomeFeaturePill(
    titleLine1: String,
    titleLine2: String,
    iconType: WelcomeFeatureIconType,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFEDE8F8),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.height(68.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular deep purple badge with white icon inside
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4B0D96)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(16.dp)) {
                    val w = size.width
                    val h = size.height
                    when (iconType) {
                        WelcomeFeatureIconType.BOLT -> {
                            val boltPath = Path().apply {
                                moveTo(w * 0.58f, h * 0.06f)
                                lineTo(w * 0.20f, h * 0.54f)
                                lineTo(w * 0.48f, h * 0.54f)
                                lineTo(w * 0.38f, h * 0.94f)
                                lineTo(w * 0.80f, h * 0.44f)
                                lineTo(w * 0.52f, h * 0.44f)
                                close()
                            }
                            drawPath(path = boltPath, color = Color.White)
                        }

                        WelcomeFeatureIconType.SHIELD_LOCK -> {
                            val shieldPath = Path().apply {
                                moveTo(w * 0.50f, h * 0.08f)
                                lineTo(w * 0.86f, h * 0.22f)
                                lineTo(w * 0.86f, h * 0.50f)
                                cubicTo(
                                    w * 0.86f, h * 0.74f,
                                    w * 0.68f, h * 0.88f,
                                    w * 0.50f, h * 0.95f
                                )
                                cubicTo(
                                    w * 0.32f, h * 0.88f,
                                    w * 0.14f, h * 0.74f,
                                    w * 0.14f, h * 0.50f
                                )
                                lineTo(w * 0.14f, h * 0.22f)
                                close()
                            }
                            drawPath(
                                path = shieldPath,
                                color = Color.White,
                                style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
                            )
                            // Small keyhole/lock inside shield
                            drawCircle(
                                color = Color.White,
                                radius = w * 0.10f,
                                center = Offset(w * 0.50f, h * 0.46f)
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(w * 0.45f, h * 0.48f),
                                size = Size(w * 0.10f, h * 0.18f),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }

                        WelcomeFeatureIconType.BEAUTIFUL_CHATS -> {
                            // Back chat bubble outline
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(w * 0.08f, h * 0.14f),
                                size = Size(w * 0.62f, h * 0.48f),
                                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                            // Front overlapping chat bubble
                            drawRoundRect(
                                color = Color(0xFF4B0D96),
                                topLeft = Offset(w * 0.28f, h * 0.34f),
                                size = Size(w * 0.64f, h * 0.48f),
                                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(w * 0.28f, h * 0.34f),
                                size = Size(w * 0.64f, h * 0.48f),
                                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                            // 3 tiny dots inside front chat bubble
                            val dotY = h * 0.58f
                            drawCircle(Color.White, radius = 1.1.dp.toPx(), center = Offset(w * 0.47f, dotY))
                            drawCircle(Color.White, radius = 1.1.dp.toPx(), center = Offset(w * 0.60f, dotY))
                            drawCircle(Color.White, radius = 1.1.dp.toPx(), center = Offset(w * 0.73f, dotY))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(7.dp))

            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = titleLine1,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF160B29),
                    maxLines = 1
                )
                Text(
                    text = titleLine2,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF160B29),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 3D glossy white chat bubble with a glowing golden lightning bolt inside, matching the hero artwork.
 */
@Composable
private fun Hero3DChatBubbleWithBolt(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. Soft white/lavender outer halo glow around the 3D bubble
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.40f),
                    Color(0xFFD8B4FE).copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = Offset(w * 0.50f, h * 0.48f),
                radius = w * 0.48f
            ),
            topLeft = Offset(w * 0.04f, h * 0.06f),
            size = Size(w * 0.92f, h * 0.84f)
        )

        // 2. 3D White Speech Bubble Path (plump oval body + smooth bottom-left tail)
        val bubblePath = Path().apply {
            moveTo(w * 0.52f, h * 0.15f)
            cubicTo(
                w * 0.80f, h * 0.15f,
                w * 0.91f, h * 0.33f,
                w * 0.89f, h * 0.52f
            )
            cubicTo(
                w * 0.87f, h * 0.71f,
                w * 0.66f, h * 0.83f,
                w * 0.40f, h * 0.81f
            )
            // Smooth bottom-left tail pointing down-left
            cubicTo(
                w * 0.33f, h * 0.85f,
                w * 0.24f, h * 0.89f,
                w * 0.19f, h * 0.88f
            )
            cubicTo(
                w * 0.16f, h * 0.87f,
                w * 0.19f, h * 0.78f,
                w * 0.21f, h * 0.72f
            )
            cubicTo(
                w * 0.12f, h * 0.61f,
                w * 0.11f, h * 0.42f,
                w * 0.20f, h * 0.28f
            )
            cubicTo(
                w * 0.28f, h * 0.18f,
                w * 0.39f, h * 0.15f,
                w * 0.52f, h * 0.15f
            )
            close()
        }

        // Base 3D shaded white fill (bright white top-left to soft cool lavender-gray bottom-right)
        drawPath(
            path = bubblePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFFDFCFF),
                    Color(0xFFECE8F6),
                    Color(0xFFD7D0E8)
                ),
                start = Offset(w * 0.25f, h * 0.20f),
                end = Offset(w * 0.82f, h * 0.82f)
            )
        )

        // Inner 3D glossy highlight on upper dome of bubble
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White,
                    Color.White.copy(alpha = 0.0f)
                ),
                center = Offset(w * 0.45f, h * 0.36f),
                radius = w * 0.32f
            ),
            topLeft = Offset(w * 0.18f, h * 0.17f),
            size = Size(w * 0.62f, h * 0.48f)
        )

        // 3. Soft purple glow behind the lightning bolt inside the white bubble
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF9333EA).copy(alpha = 0.38f),
                    Color(0xFFC084FC).copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(w * 0.51f, h * 0.49f),
                radius = w * 0.22f
            ),
            center = Offset(w * 0.51f, h * 0.49f),
            radius = w * 0.22f
        )

        // 4. 3D Purple Lightning Bolt (⚡) centered inside the white bubble
        val boltPath = Path().apply {
            moveTo(w * 0.56f, h * 0.26f)
            lineTo(w * 0.38f, h * 0.51f)
            lineTo(w * 0.50f, h * 0.51f)
            lineTo(w * 0.44f, h * 0.72f)
            lineTo(w * 0.64f, h * 0.46f)
            lineTo(w * 0.52f, h * 0.46f)
            close()
        }

        // Bolt main 3D purple gradient fill
        drawPath(
            path = boltPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFD8B4FE),
                    Color(0xFFA855F7),
                    Color(0xFF9333EA),
                    Color(0xFF6B21A8)
                ),
                start = Offset(w * 0.42f, h * 0.26f),
                end = Offset(w * 0.58f, h * 0.72f)
            )
        )

        // Soft rounded 3D bevel stroke on the purple lightning bolt
        drawPath(
            path = boltPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF3E8FF),
                    Color(0xFF7E22CE)
                ),
                start = Offset(w * 0.40f, h * 0.26f),
                end = Offset(w * 0.60f, h * 0.72f)
            ),
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Golden lightning bolt icon (⚡) used inside the "Get Started" button.
 */
@Composable
private fun GoldenLightningBoltIcon(
    size: androidx.compose.ui.unit.Dp = 22.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val boltPath = Path().apply {
            moveTo(w * 0.60f, h * 0.06f)
            lineTo(w * 0.18f, h * 0.55f)
            lineTo(w * 0.48f, h * 0.55f)
            lineTo(w * 0.36f, h * 0.95f)
            lineTo(w * 0.82f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(
            path = boltPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFEA55),
                    Color(0xFFFBBF24),
                    Color(0xFFF59E0B)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
    }
}

/**
 * Lyno footer icon: Chat bubble with the ⚡️ lightning bolt inside it (just same as the app icon).
 */
@Composable
fun LynoChatBubbleBoltIcon(
    size: androidx.compose.ui.unit.Dp = 22.dp,
    bubbleColor: Color = Color(0xFF4B0D96),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Chat bubble with bottom-left tail
        val bubblePath = Path().apply {
            moveTo(w * 0.52f, h * 0.10f)
            cubicTo(
                w * 0.84f, h * 0.10f,
                w * 0.96f, h * 0.30f,
                w * 0.94f, h * 0.52f
            )
            cubicTo(
                w * 0.92f, h * 0.74f,
                w * 0.68f, h * 0.86f,
                w * 0.40f, h * 0.84f
            )
            // Bottom-left tail
            lineTo(w * 0.14f, h * 0.92f)
            lineTo(w * 0.22f, h * 0.72f)
            cubicTo(
                w * 0.08f, h * 0.60f,
                w * 0.08f, h * 0.36f,
                w * 0.20f, h * 0.22f
            )
            cubicTo(
                w * 0.28f, h * 0.13f,
                w * 0.39f, h * 0.10f,
                w * 0.52f, h * 0.10f
            )
            close()
        }

        drawPath(
            path = bubblePath,
            color = bubbleColor
        )

        // Vibrant purple ⚡️ lightning bolt inside the chat bubble (matching the white bubble + purple bolt app icon)
        val boltPath = Path().apply {
            moveTo(w * 0.58f, h * 0.22f)
            lineTo(w * 0.35f, h * 0.51f)
            lineTo(w * 0.51f, h * 0.51f)
            lineTo(w * 0.43f, h * 0.76f)
            lineTo(w * 0.69f, h * 0.45f)
            lineTo(w * 0.53f, h * 0.45f)
            close()
        }

        drawPath(
            path = boltPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFC084FC),
                    Color(0xFF9333EA),
                    Color(0xFF6B21A8)
                ),
                start = Offset(w * 0.35f, h * 0.22f),
                end = Offset(w * 0.69f, h * 0.76f)
            )
        )
    }
}

/**
 * Full-screen "Account created!" celebration screen displayed right after selecting a country,
 * matching the exact uploaded reference image:
 * - Top centered "Step 3 complete" header with deep-purple horizontal underline bar
 * - Celebratory green checkmark badge, confetti, lightning bolts, and purple lynx mascot in a party hat & Lyno hoodie
 * - Bold "Account created!" title
 * - "Welcome to MegaChat, @<created_username>" using the username of the account created
 * - Festive stars, lightning bolts, sparkles, and confetti dots band
 * - Deep royal purple pill button "Start chatting ⚡" that takes the user to the main app
 * - Bottom golden lightning-in-circle emblem + "Lyno" footer
 */
@Composable
fun AccountCreatedCelebrationScreen(
    createdUsername: String,
    onStartChatting: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedUsername = remember(createdUsername) {
        val trimmed = createdUsername.trim()
        when {
            trimmed.isBlank() -> "@user"
            trimmed.startsWith("@") -> trimmed.lowercase(Locale.US)
            else -> "@${trimmed.lowercase(Locale.US)}"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 28.dp, vertical = 18.dp)
            .testTag("account_created_celebration_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Top Header: "Step 3 complete"
        Text(
            text = "Step 3 complete",
            fontFamily = InterFontFamily,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF3E3B47),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("step_complete_header_text")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Deep-purple horizontal underline bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(2.8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF430687))
                .testTag("step_complete_purple_bar")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Center Celebration Illustration (Green Checkmark Badge + Confetti + Party Hat Lyno Mascot)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_account_created_mascot_1790565541458),
                contentDescription = "Account created celebration illustration",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("account_created_mascot_image")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Main Title: "Account created!"
        Text(
            text = "Account created!",
            fontFamily = InterFontFamily,
            fontSize = 33.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF0A0615),
            letterSpacing = (-0.4).sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("account_created_title")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Subtitle with the username of the account created
        Text(
            text = "Welcome to MegaChat, $formattedUsername",
            fontFamily = InterFontFamily,
            fontSize = 17.5.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF4E4D58),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("account_created_welcome_text")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Decorative band of stars, lightning bolts, confetti dots, and sparkles above the button
        CelebrationBottomSparklesRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Deep Royal Purple Pill Button: "Start chatting ⚡"
        Surface(
            onClick = onStartChatting,
            color = Color(0xFF38007F),
            shape = RoundedCornerShape(999.dp),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .testTag("start_chatting_button")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Start chatting",
                    fontFamily = InterFontFamily,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = (-0.2).sp
                )
                Spacer(modifier = Modifier.width(10.dp))
                GoldenLightningBoltIcon(size = 26.dp)
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Bottom Footer: Golden lightning circle emblem + "Lyno"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .testTag("account_created_lyno_footer")
        ) {
            LynoGoldenCircleBoltEmblem(size = 26.dp)
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = "Lyno",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4D4C56)
            )
        }
    }
}

/**
 * Festive horizontal row of golden stars, yellow lightning bolts, sparkles, and pastel confetti dots
 * displayed between "Welcome to MegaChat, @username" and the "Start chatting ⚡" pill button.
 */
@Composable
private fun CelebrationBottomSparklesRow(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left confetti dots
        drawCircle(color = Color(0xFF4A2574), radius = 4.5.dp.toPx(), center = Offset(w * 0.08f, h * 0.48f))
        drawCircle(color = Color(0xFFDCC9F0), radius = 3.5.dp.toPx(), center = Offset(w * 0.07f, h * 0.80f))
        drawCircle(color = Color(0xFFB39DDB), radius = 5.5.dp.toPx(), center = Offset(w * 0.14f, h * 0.72f))

        // Left 5-point golden star
        fun drawFivePointStar(cx: Float, cy: Float, outerR: Float, innerR: Float) {
            val starPath = Path()
            for (i in 0 until 10) {
                val angle = -PI / 2 + i * (PI / 5)
                val r = if (i % 2 == 0) outerR else innerR
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
            }
            starPath.close()
            drawPath(path = starPath, color = Color(0xFFFFCA28))
            drawPath(
                path = starPath,
                color = Color(0xFFE69B1E),
                style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
            )
        }

        drawFivePointStar(cx = w * 0.22f, cy = h * 0.45f, outerR = 11.dp.toPx(), innerR = 5.dp.toPx())
        drawCircle(color = Color(0xFF6B7FD7), radius = 3.2.dp.toPx(), center = Offset(w * 0.29f, h * 0.76f))

        // Small left-center lightning bolt
        val smallBolt = Path().apply {
            moveTo(w * 0.35f, h * 0.18f)
            lineTo(w * 0.32f, h * 0.48f)
            lineTo(w * 0.345f, h * 0.48f)
            lineTo(w * 0.33f, h * 0.72f)
            lineTo(w * 0.37f, h * 0.40f)
            lineTo(w * 0.345f, h * 0.40f)
            close()
        }
        drawPath(path = smallBolt, color = Color(0xFFFBC02D))

        drawCircle(color = Color(0xFFFFCC80), radius = 3.dp.toPx(), center = Offset(w * 0.39f, h * 0.62f))
        drawCircle(color = Color(0xFF5C6BC0), radius = 5.dp.toPx(), center = Offset(w * 0.42f, h * 0.28f))
        drawCircle(color = Color(0xFF5C6BC0), radius = 4.dp.toPx(), center = Offset(w * 0.43f, h * 0.72f))

        // Center large golden lightning bolt
        val centerBolt = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.46f, h * 0.52f)
            lineTo(w * 0.495f, h * 0.52f)
            lineTo(w * 0.47f, h * 0.94f)
            lineTo(w * 0.535f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.44f)
            close()
        }
        drawPath(path = centerBolt, color = Color(0xFFFBC02D))

        // Right-center dots & smaller golden star
        drawCircle(color = Color(0xFFFFD54F), radius = 4.5.dp.toPx(), center = Offset(w * 0.57f, h * 0.32f))
        drawCircle(color = Color(0xFFD1A7E2), radius = 4.2.dp.toPx(), center = Offset(w * 0.61f, h * 0.68f))
        drawFivePointStar(cx = w * 0.66f, cy = h * 0.28f, outerR = 7.5.dp.toPx(), innerR = 3.5.dp.toPx())

        drawCircle(color = Color(0xFF7986CB), radius = 4.8.dp.toPx(), center = Offset(w * 0.71f, h * 0.34f))
        drawCircle(color = Color(0xFF2ECC71), radius = 6.dp.toPx(), center = Offset(w * 0.70f, h * 0.74f))

        // Right 4-point golden sparkles
        fun drawFourPointSparkle(cx: Float, cy: Float, r: Float, outlined: Boolean) {
            val p = Path().apply {
                moveTo(cx, cy - r)
                cubicTo(cx, cy - r * 0.2f, cx + r * 0.2f, cy, cx + r, cy)
                cubicTo(cx + r * 0.2f, cy, cx, cy + r * 0.2f, cx, cy + r)
                cubicTo(cx, cy + r * 0.2f, cx - r * 0.2f, cy, cx - r, cy)
                cubicTo(cx - r * 0.2f, cy, cx, cy - r * 0.2f, cx, cy - r)
                close()
            }
            if (outlined) {
                drawPath(path = p, color = Color.White)
                drawPath(path = p, color = Color(0xFFF5B727), style = Stroke(width = 1.6.dp.toPx()))
            } else {
                drawPath(path = p, color = Color(0xFFFBC02D))
            }
        }

        drawFourPointSparkle(cx = w * 0.78f, cy = h * 0.48f, r = 7.dp.toPx(), outlined = false)
        drawFourPointSparkle(cx = w * 0.87f, cy = h * 0.45f, r = 13.dp.toPx(), outlined = true)
        drawCircle(color = Color(0xFF2ECC71), radius = 4.2.dp.toPx(), center = Offset(w * 0.93f, h * 0.72f))
    }
}

/**
 * Golden circular lightning bolt emblem displayed next to "Lyno" at the bottom of the Account Created screen.
 */
@Composable
private fun LynoGoldenCircleBoltEmblem(
    size: androidx.compose.ui.unit.Dp = 26.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFCE38A), Color(0xFFF59E0B))
            ),
            radius = w * 0.42f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = 2.2.dp.toPx())
        )

        val boltPath = Path().apply {
            moveTo(w * 0.58f, h * 0.12f)
            lineTo(w * 0.28f, h * 0.53f)
            lineTo(w * 0.49f, h * 0.53f)
            lineTo(w * 0.40f, h * 0.88f)
            lineTo(w * 0.72f, h * 0.46f)
            lineTo(w * 0.51f, h * 0.46f)
            close()
        }
        drawPath(
            path = boltPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFE047), Color(0xFFF59E0B))
            )
        )
    }
}
