package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.LanguagePreferencesDataStore
import com.example.data.LanguageRegionCategory
import com.example.data.UserProfileState
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint
import kotlinx.coroutines.launch

private val LanguageScreenLightBg = Color(0xFFF3F2F7)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageSettingsScreen(
    profile: UserProfileState,
    onSelectLanguage: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val dataStoreLanguageCode by LanguagePreferencesDataStore
        .observeLanguageCode(context)
        .collectAsStateWithLifecycle(initialValue = profile.appLanguageCode)

    var selectedCode by remember(profile.appLanguageCode) {
        mutableStateOf(profile.appLanguageCode.ifBlank { "en" })
    }

    LaunchedEffect(dataStoreLanguageCode) {
        if (dataStoreLanguageCode.isNotBlank()) {
            selectedCode = dataStoreLanguageCode
        }
    }

    val currentLanguage = remember(selectedCode) {
        AppLanguage.fromCodeOrName(selectedCode)
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(LanguageRegionCategory.ALL) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }

    BackHandler {
        onBack()
    }

    val applyLanguageSelection: (AppLanguage) -> Unit = { lang ->
        selectedCode = lang.code
        onSelectLanguage(lang.code)
        statusBannerText = "Saved ${lang.englishName} (${lang.nativeName}) to DataStore ${lang.flagEmoji}"
        coroutineScope.launch {
            LanguagePreferencesDataStore.saveLanguagePreference(context, lang.code)
        }
    }

    val filteredLanguages = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim()
        AppLanguage.ALL_LANGUAGES.filter { lang ->
            val matchesCategory = selectedCategory == LanguageRegionCategory.ALL ||
                lang.category == selectedCategory
            val matchesSearch = q.isEmpty() ||
                lang.englishName.contains(q, ignoreCase = true) ||
                lang.nativeName.contains(q, ignoreCase = true) ||
                lang.countryOrRegion.contains(q, ignoreCase = true) ||
                lang.code.equals(q, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    val pageBackground = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.background
    } else {
        LanguageScreenLightBg
    }
    val cardBackground = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.surface
    } else {
        Color.White
    }
    val dividerColor = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    } else {
        Color(0xFFEEEEF2)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackground)
            .testTag("language_settings_screen")
    ) {
        // Top Header Bar
        Surface(
            color = cardBackground,
            tonalElevation = 0.dp
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(48.dp)
                            .testTag("language_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = if (profile.isDarkMode) Color.White else Color(0xFF3A3A3C),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = "App language",
                            fontFamily = InterFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("language_settings_title")
                        )
                        if (currentLanguage.code != "en") {
                            Text(
                                text = currentLanguage.localizedStrings.appLanguageTitle,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = DeepPurplePrimary
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active Language & Live Translation Preview Banner
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBackground,
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("language_live_preview_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = if (profile.isDarkMode) {
                                    listOf(Color(0xFF28124C), Color(0xFF1A0B2E))
                                } else {
                                    listOf(Color(0xFFF5F0FF), Color(0xFFFFFFFF))
                                }
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DeepPurplePrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currentLanguage.flagEmoji,
                                    fontSize = 22.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${currentLanguage.englishName} • ${currentLanguage.nativeName}",
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.testTag("active_language_title")
                                )
                                Text(
                                    text = currentLanguage.sampleGreeting,
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    color = DeepPurplePrimary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.testTag("active_language_greeting")
                                )
                            }
                        }

                        Surface(
                            color = OnlineGreen.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storage,
                                    contentDescription = null,
                                    tint = OnlineGreen,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "DataStore (${currentLanguage.code.uppercase()})",
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnlineGreen,
                                    modifier = Modifier.testTag("datastore_active_code_badge")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Live Localized Menu Terms Preview
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val s = currentLanguage.localizedStrings
                        listOf(
                            s.settingsTitle,
                            s.chatsTitle,
                            s.peepsTab,
                            s.updatesTab,
                            s.notificationsTitle
                        ).distinct().forEach { term ->
                            Surface(
                                color = SoftPurpleTint,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = term,
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    statusBannerText?.let { banner ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(OnlineGreen.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("language_saved_banner")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = OnlineGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = banner,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Quick Switch Card: English <-> Setswana (Botswana's two main languages)
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Text(
                        text = "QUICK SWITCH • ENGLISH & SETSWANA",
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(AppLanguage.ENGLISH, AppLanguage.SETSWANA).forEach { featured ->
                            val isSelected = currentLanguage.code == featured.code
                            Surface(
                                onClick = { applyLanguageSelection(featured) },
                                color = if (isSelected) {
                                    DeepPurplePrimary
                                } else if (profile.isDarkMode) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    Color(0xFFF6F4FB)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) DeepPurplePrimary else dividerColor,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .testTag("language_quick_switch_${featured.code}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = featured.flagEmoji,
                                        fontSize = 20.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (featured.code == "tn") "Setswana 🇧🇼 (Dumela)" else "English 🇬🇧 (Default)",
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = featured.countryOrRegion,
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.sp,
                                            color = if (isSelected) {
                                                Color.White.copy(alpha = 0.85f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search Bar & Category Filter Chips
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = currentLanguage.localizedStrings.searchPlaceholder,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search languages",
                                tint = DeepPurplePrimary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("language_search_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Search
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = dividerColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("language_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        LanguageRegionCategory.entries.forEach { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategory = category },
                                label = {
                                    Text(
                                        text = category.label,
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepPurplePrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("language_category_chip_${category.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // All Available Languages List Card
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("language_list_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ALL LANGUAGES (${filteredLanguages.size})",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                        }
                        Text(
                            text = "Stored in DataStore",
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor)

                    if (filteredLanguages.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 20.dp)
                                .testTag("language_empty_search_state")
                        ) {
                            Text(
                                text = "No matching language found for \"$searchQuery\"",
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching for English, Setswana, Zulu, Swahili, French, or Arabic.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        filteredLanguages.forEachIndexed { index, language ->
                            val isSelected = currentLanguage.code == language.code
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { applyLanguageSelection(language) }
                                    .background(
                                        if (isSelected) {
                                            SoftPurpleTint.copy(alpha = if (profile.isDarkMode) 0.16f else 0.45f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("language_option_${language.code}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) DeepPurplePrimary else SoftPurpleTint
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = language.flagEmoji,
                                        fontSize = 20.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = language.englishName,
                                            fontFamily = InterFontFamily,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) {
                                                DeepPurplePrimary
                                            } else {
                                                MaterialTheme.colorScheme.onBackground
                                            }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "• ${language.nativeName}",
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = "${language.countryOrRegion} • ${language.sampleGreeting}",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                if (isSelected) {
                                    Surface(
                                        color = DeepPurplePrimary,
                                        shape = CircleShape,
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = language.localizedStrings.selectedBadgeText,
                                                fontFamily = InterFontFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                RadioButton(
                                    selected = isSelected,
                                    onClick = { applyLanguageSelection(language) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = DeepPurplePrimary,
                                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("language_radio_${language.code}")
                                )
                            }

                            if (index < filteredLanguages.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = dividerColor,
                                    modifier = Modifier.padding(start = 72.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
