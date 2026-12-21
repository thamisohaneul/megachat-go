package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.LanguagePreferencesDataStore
import com.example.data.LocalAppLanguage
import com.example.data.UserProfileState
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SoftPurpleTint
import kotlinx.coroutines.launch

@Composable
fun LanguageSettingsScreen(
    profile: UserProfileState,
    onSelectLanguage: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val activeAppLanguage = LocalAppLanguage.current

    var selectedCode by remember(profile.appLanguageCode, activeAppLanguage.code) {
        mutableStateOf(
            activeAppLanguage.code.ifBlank {
                profile.appLanguageCode.ifBlank {
                    LanguagePreferencesDataStore.getSavedLanguageCodeSync(context) ?: "en"
                }
            }
        )
    }

    LaunchedEffect(activeAppLanguage.code) {
        if (activeAppLanguage.code.isNotBlank()) {
            selectedCode = activeAppLanguage.code
        }
    }

    val currentLanguage = remember(selectedCode) {
        AppLanguage.fromCodeOrName(selectedCode)
    }
    val s = currentLanguage.localizedStrings

    var searchQuery by remember { mutableStateOf("") }

    BackHandler {
        onBack()
    }

    val applyLanguageSelection: (AppLanguage) -> Unit = { lang ->
        selectedCode = lang.code
        LanguagePreferencesDataStore.saveLanguagePreferenceSync(context, lang.code)
        onSelectLanguage(lang.code)
        coroutineScope.launch {
            LanguagePreferencesDataStore.saveLanguagePreference(context, lang.code)
        }
    }

    val filteredLanguages = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            AppLanguage.ALL_LANGUAGES
        } else {
            AppLanguage.ALL_LANGUAGES.filter { lang ->
                lang.englishName.contains(q, ignoreCase = true) ||
                    lang.nativeName.contains(q, ignoreCase = true) ||
                    lang.code.equals(q, ignoreCase = true)
            }
        }
    }

    val pageBackground = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.background
    } else {
        Color.White
    }
    val surfaceBackground = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.surface
    } else {
        Color.White
    }
    val dividerColor = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    } else {
        Color(0xFFEEEEF2)
    }
    val searchContainerColor = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color(0xFFF3F2F7)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackground)
            .testTag("language_settings_screen")
    ) {
        // WhatsApp-style Top Bar with Back Arrow + "App Language" title
        Surface(
            color = surfaceBackground,
            tonalElevation = 0.dp
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("language_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (profile.isDarkMode) Color.White else Color(0xFF1F1F24)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = s.appLanguageTitle,
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("language_settings_title")
                    )
                }

                // Top Search bar: "Search language" - filters list instantly
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = s.searchLanguagePlaceholder,
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = s.searchLanguagePlaceholder,
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(20.dp)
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
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Search
                    ),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeepPurplePrimary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = searchContainerColor,
                        unfocusedContainerColor = searchContainerColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("language_search_input")
                )

                HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
            }
        }

        // Scrollable WhatsApp-style Languages List
        if (filteredLanguages.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("language_empty_search_state")
            ) {
                Text(
                    text = "No matching language found for \"$searchQuery\"",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("language_list")
            ) {
                itemsIndexed(
                    items = filteredLanguages,
                    key = { _, lang -> lang.code }
                ) { index, language ->
                    val isSelected = currentLanguage.code == language.code
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { applyLanguageSelection(language) }
                            .background(
                                if (isSelected) {
                                    SoftPurpleTint.copy(alpha = if (profile.isDarkMode) 0.14f else 0.32f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("language_option_${language.code}")
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = language.nativeName,
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) DeepPurplePrimary else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = language.englishName,
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = s.selectedBadgeText,
                                tint = DeepPurplePrimary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .testTag("language_check_${language.code}")
                            )
                        }
                    }

                    if (index < filteredLanguages.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = dividerColor,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }
    }
}
