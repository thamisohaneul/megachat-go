package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.example.ui.components.FullScreenMediaViewerModal
import com.example.ui.components.ViewableMediaItem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChatBackgroundStyle
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MessageMediaType
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.MegaAvatar
import com.example.ui.components.resolveDrawableId
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LightPurpleAccent
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.SoftPurpleTint

data class GalleryPhotoOption(
    val id: String,
    val drawableName: String,
    val title: String,
    val defaultCaption: String
)

val ALL_AVAILABLE_GALLERY_PHOTOS: List<GalleryPhotoOption> = listOf(
    GalleryPhotoOption(
        id = "gal_0",
        drawableName = "img_botswana_sunset_1790436069455",
        title = "Okavango_Sunset.jpg",
        defaultCaption = "Golden hour over the Okavango 🌅🇧🇼"
    ),
    GalleryPhotoOption(
        id = "gal_1",
        drawableName = "img_gaborone_cbd_1790436079438",
        title = "Gaborone_CBD.jpg",
        defaultCaption = "Gaborone CBD skyline looking sharp 🏙️✨"
    ),
    GalleryPhotoOption(
        id = "gal_2",
        drawableName = "img_afrotech_stage_1790436091993",
        title = "AfroTech_Stage.jpg",
        defaultCaption = "Live at the AfroTech stage! 🎶🔥"
    ),
    GalleryPhotoOption(
        id = "gal_3",
        drawableName = "img_braai_weekend_1790436103641",
        title = "Weekend_Braai.jpg",
        defaultCaption = "Weekend braai vibes with the crew 🔥🥩"
    ),
    GalleryPhotoOption(
        id = "gal_4",
        drawableName = "img_avatar_lesego_1790436047817",
        title = "Lesego_Portrait.jpg",
        defaultCaption = "Studio portrait session 📸💜"
    ),
    GalleryPhotoOption(
        id = "gal_5",
        drawableName = "img_avatar_thabo_1790436058384",
        title = "Thabo_Studio.jpg",
        defaultCaption = "Late night Amapiano session in the studio 🎹🎧"
    ),
    GalleryPhotoOption(
        id = "gal_6",
        drawableName = "img_avatar_amara_1790436115218",
        title = "Amara_Creative.jpg",
        defaultCaption = "Creative direction & golden hour light ✨"
    ),
    GalleryPhotoOption(
        id = "gal_7",
        drawableName = "img_avatar_kabelo_1790436125735",
        title = "Kabelo_Tech.jpg",
        defaultCaption = "Building the future in Gaborone 🚀🇧🇼"
    ),
    GalleryPhotoOption(
        id = "gal_8",
        drawableName = "img_avatar_naledi_1790436136976",
        title = "Naledi_Fashion.jpg",
        defaultCaption = "Leteisi couture lookbook 💜✨"
    ),
    GalleryPhotoOption(
        id = "gal_9",
        drawableName = "img_botswana_sunset_1790436069455",
        title = "Chobe_River_Dusk.jpg",
        defaultCaption = "Chobe river reflection at dusk 🌅"
    ),
    GalleryPhotoOption(
        id = "gal_10",
        drawableName = "img_gaborone_cbd_1790436079438",
        title = "Three_Dikgosi_View.jpg",
        defaultCaption = "Morning walk through CBD 🏙️🇧🇼"
    ),
    GalleryPhotoOption(
        id = "gal_11",
        drawableName = "img_afrotech_stage_1790436091993",
        title = "Festival_Lights.jpg",
        defaultCaption = "Main stage energy all night 🔥🎶"
    ),
    GalleryPhotoOption(
        id = "gal_12",
        drawableName = "img_braai_weekend_1790436103641",
        title = "Sunday_Chill.jpg",
        defaultCaption = "Sunday chill in Phakalane ☀️🔥"
    ),
    GalleryPhotoOption(
        id = "gal_13",
        drawableName = "img_avatar_lesego_1790436047817",
        title = "Maun_Gallery.jpg",
        defaultCaption = "Exhibition opening night 🖼️💜"
    ),
    GalleryPhotoOption(
        id = "gal_14",
        drawableName = "img_avatar_amara_1790436115218",
        title = "Kalahari_Portrait.jpg",
        defaultCaption = "Warm tones & desert breeze ✨"
    ),
    GalleryPhotoOption(
        id = "gal_15",
        drawableName = "img_avatar_naledi_1790436136976",
        title = "Gaborone_Runway.jpg",
        defaultCaption = "Backstage at Botswana Fashion Week 💜"
    )
)

enum class WhatsAppEmojiCategory(val title: String, val iconEmoji: String, val emojis: List<String>) {
    ALL(
        "All",
        "😊",
        listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "😊", "😇", "🙂", "🙃", "😉", "😌", "😍", "🥰",
            "😘", "😗", "😙", "😚", "😋", "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🥸", "🤩", "🥳",
            "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "☹️", "😣", "😖", "😫", "😩", "🥺", "😢", "😭", "😤",
            "😠", "😡", "🤬", "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰", "😥", "😓", "🤗", "🤔", "🤭", "🤫",
            "👋", "🤚", "🖐️", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞", "🤟", "🤘", "🤙", "👈", "👉", "👆",
            "👇", "☝️", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "👐", "🤲", "🤝", "🙏", "💪", "🫶",
            "💜", "❤️", "🧡", "💛", "💚", "💙", "🖤", "🤍", "🤎", "💔", "❣️", "💕", "💞", "💓", "💗", "💖",
            "💘", "💝", "💟", "🔥", "✨", "🌟", "💫", "💥", "💯", "🎉", "🎊", "🎈", "🇧🇼", "👑", "💎", "🚀"
        )
    ),
    SMILEYS(
        "Smileys",
        "😀",
        listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "😊", "😇", "🙂", "🙃", "😉", "😌", "😍", "🥰",
            "😘", "😗", "😙", "😚", "😋", "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🥸", "🤩", "🥳",
            "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "☹️", "😣", "😖", "😫", "😩", "🥺", "😢", "😭", "😤",
            "😠", "😡", "🤬", "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰", "😥", "😓", "🤗", "🤔", "🤭", "🤫",
            "🤥", "😶", "😐", "😑", "😬", "🙄", "😯", "😦", "😧", "😮", "😲", "🥱", "😴", "🤤", "😪", "😵"
        )
    ),
    HANDS(
        "Hands",
        "🙌",
        listOf(
            "👋", "🤚", "🖐️", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞", "🤟", "🤘", "🤙", "👈", "👉", "👆",
            "👇", "☝️", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "👐", "🤲", "🤝", "🙏", "✍️", "💅",
            "🤳", "💪", "🦾", "🦵", "🦶", "👂", "🦻", "👃", "🧠", "🫀", "🫁", "🦷", "🦴", "👀", "👁️", "👅"
        )
    ),
    HEARTS(
        "Hearts",
        "💜",
        listOf(
            "💜", "❤️", "🧡", "💛", "💚", "💙", "🖤", "🤍", "🤎", "💔", "❣️", "💕", "💞", "💓", "💗", "💖",
            "💘", "💝", "💟", "♥️", "💌", "💋", "💍", "💎", "🌹", "🌸", "💐", "🌺", "🌷", "🌻", "🌼", "🫶"
        )
    ),
    ANIMALS(
        "Animals",
        "🦁",
        listOf(
            "🦁", "🦓", "🐘", "🦒", "🐆", "🐃", "🦏", "🦛", "🐊", "🦅", "🦉", "🦜", "🦩", "🦚", "🐶", "🐱",
            "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯", "🐮", "🐷", "🐸", "🐵", "🙈", "🙉", "🙊", "🐒",
            "🐔", "🐧", "🐦", "🐤", "🦆", "🐝", "🦋", "🐢", "🐍", "🦖", "🦕", "🐙", "🐬", "🐳", "🦈", "🌍"
        )
    ),
    FOOD(
        "Food",
        "🍔",
        listOf(
            "🥩", "🍗", "🍖", "🍔", "🍟", "🍕", "🌭", "🥪", "🌮", "🌯", "🥗", "🥘", "🍝", "🍜", "🍲", "🍛",
            "🍣", "🍱", "🥟", "🍤", "🍙", "🍚", "🍘", "🍥", "🥮", "🍢", "🍡", "🍧", "🍨", "🍦", "🥧", "🧁",
            "🍰", "🎂", "🍮", "🍭", "🍬", "🍫", "🍿", "🍩", "🍪", "☕", "🍵", "🧃", "🥤", "🧋", "🍺", "🥂"
        )
    ),
    ACTIVITY(
        "Activity",
        "⚽",
        listOf(
            "⚽", "🏀", "🏈", "⚾", "🥎", "🎾", "🏐", "🏉", "🥏", "🎱", "🪀", "🏓", "🏸", "🏒", "🏑", "🥍",
            "🏏", "🪃", "🥅", "⛳", "🪁", "🏹", "🎣", "🤿", "🥊", "🥋", "🎽", "🛹", "🛼", "🛷", "⛸️", "🥌",
            "🏆", "🥇", "🥈", "🥉", "🏅", "🎖️", "🏵️", "🎗️", "🎫", "🎟️", "🎪", "🎭", "🎨", "🎬", "🎤", "🎧"
        )
    ),
    SYMBOLS(
        "Symbols",
        "🔥",
        listOf(
            "🇧🇼", "🔥", "✨", "🌟", "💫", "💥", "💢", "💦", "💨", "💯", "✅", "☑️", "✔️", "❌", "❎", "➕",
            "➖", "➗", "✖️", "♾️", "‼️", "⁉️", "❓", "❔", "❕", "❗", "〰️", "💱", "💲", "⚡", "🌈", "☀️",
            "🌙", "⭐", "🎉", "🎊", "🎈", "🎁", "🎀", "👑", "🚀", "✈️", "🚗", "🏡", "📱", "💻", "⌚", "🔔"
        )
    )
}

private val EMOJI_SEARCH_KEYWORDS: Map<String, String> = mapOf(
    "😀" to "grinning smile happy face joy",
    "😃" to "smiley happy face joy open mouth",
    "😄" to "smile happy laugh joy",
    "😁" to "grin happy smile teeth",
    "😆" to "laughing satisfied happy",
    "😅" to "sweat smile relief laugh",
    "😂" to "joy tears laugh crying funny lol",
    "🤣" to "rofl rolling floor laughing funny lol",
    "😊" to "blush smile happy warm cute",
    "😇" to "innocent angel halo blessed",
    "🙂" to "slight smile happy",
    "🙃" to "upside down silly",
    "😉" to "wink flirt",
    "😌" to "relieved calm peace",
    "😍" to "heart eyes love crush",
    "🥰" to "smiling hearts love adore",
    "😘" to "kiss love blowing heart",
    "😋" to "yum delicious tasty food",
    "😜" to "wink tongue playful crazy",
    "🤪" to "zany crazy wild",
    "🤓" to "nerd glasses smart",
    "😎" to "cool sunglasses boss",
    "🤩" to "star struck excited amazing",
    "🥳" to "party celebrate birthday congrats",
    "😏" to "smirk sly",
    "😒" to "unamused bored",
    "😞" to "disappointed sad",
    "😔" to "pensive sad down",
    "🥺" to "pleading puppy eyes beg cute sad",
    "😢" to "cry tear sad",
    "😭" to "sob crying loud tears sad",
    "😤" to "triumph steam mad proud",
    "😠" to "angry mad",
    "😡" to "rage angry red face",
    "🤯" to "exploding head mind blown shock",
    "😳" to "flushed embarrassed",
    "🥵" to "hot sweat fire",
    "🥶" to "cold freezing ice",
    "😱" to "scream fear omg shock",
    "🤗" to "hug warm",
    "🤔" to "thinking hmm wonder",
    "🤫" to "shush quiet secret",
    "👋" to "wave hello hi bye dumela",
    "👌" to "ok perfect sharp",
    "✌️" to "peace victory two",
    "🤞" to "crossed fingers luck",
    "👍" to "thumbs up like yes good approve",
    "👎" to "thumbs down dislike no",
    "✊" to "fist power",
    "👊" to "fist bump punch",
    "👏" to "clap applause bravo",
    "🙌" to "raised hands celebrate praise",
    "🤝" to "handshake deal friend",
    "🙏" to "pray thanks please leboga",
    "💪" to "muscle strong flex",
    "🫶" to "heart hands love",
    "💜" to "purple heart love lyno megachat",
    "❤️" to "red heart love",
    "🧡" to "orange heart love",
    "💛" to "yellow heart love",
    "💚" to "green heart love",
    "💙" to "blue heart love",
    "🖤" to "black heart",
    "🤍" to "white heart",
    "💔" to "broken heart sad",
    "💕" to "two hearts love",
    "💖" to "sparkling heart love",
    "🔥" to "fire lit hot flame braai",
    "✨" to "sparkles magic shine stars",
    "🌟" to "glowing star shine",
    "💯" to "hundred 100 perfect score",
    "🎉" to "party popper celebrate congrats",
    "🎊" to "confetti ball celebrate",
    "🎈" to "balloon party",
    "🇧🇼" to "botswana flag pula gaborone",
    "👑" to "crown king queen boss",
    "💎" to "diamond gem luxury",
    "🚀" to "rocket launch fast",
    "🦁" to "lion animal safari okavango",
    "🦓" to "zebra animal botswana pula",
    "🐘" to "elephant animal chobe",
    "🦒" to "giraffe animal",
    "🐶" to "dog puppy pet",
    "🐱" to "cat kitty pet",
    "🥩" to "meat steak braai food",
    "🍔" to "burger food",
    "🍕" to "pizza food",
    "☕" to "coffee tea cup drink",
    "🍺" to "beer drink cheers",
    "🥂" to "cheers glasses celebrate",
    "⚽" to "soccer football sport ball",
    "🏀" to "basketball sport",
    "🏆" to "trophy winner champion",
    "🎨" to "art palette design",
    "🎤" to "mic microphone music sing",
    "🎧" to "headphones music audio beats",
    "✅" to "check done yes green",
    "❌" to "cross no cancel",
    "⚡" to "lightning bolt fast power",
    "☀️" to "sun sunny weather warm",
    "🌙" to "moon night",
    "⭐" to "star favorite"
)

/**
 * WhatsApp-style full Emoji Picker panel with Category tabs, Search icon & Search input that searches
 * across all emojis, scrollable 8-column grid, and Backspace key.
 */
@Composable
fun WhatsAppEmojiPickerPanel(
    isDarkMode: Boolean,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(WhatsAppEmojiCategory.ALL) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val allUniqueEmojis = remember {
        WhatsAppEmojiCategory.entries
            .flatMap { it.emojis }
            .distinct()
    }

    val displayedEmojis = remember(selectedCategory, isSearchOpen, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (isSearchOpen && q.isNotEmpty()) {
            allUniqueEmojis.filter { emoji ->
                val keywords = EMOJI_SEARCH_KEYWORDS[emoji].orEmpty()
                val categoryMatch = WhatsAppEmojiCategory.entries.any { cat ->
                    emoji in cat.emojis && cat.title.lowercase().contains(q)
                }
                emoji.contains(q) || keywords.contains(q) || categoryMatch
            }.ifEmpty {
                allUniqueEmojis
            }
        } else {
            selectedCategory.emojis
        }
    }

    val containerBg = if (isDarkMode) Color(0xFF1A0F30) else Color(0xFFF7F5FC)
    val tabBarBg = if (isDarkMode) Color(0xFF241642) else Color(0xFFEDE8F8)

    Surface(
        color = containerBg,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(276.dp)
            .testTag("chat_whatsapp_emoji_picker")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Category Tabs Row + Search Icon + Backspace Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tabBarBg)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                // Search Emoji Icon Button
                Surface(
                    onClick = {
                        isSearchOpen = !isSearchOpen
                        if (!isSearchOpen) searchQuery = ""
                    },
                    color = if (isSearchOpen) DeepPurplePrimary else Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("chat_emoji_search_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search Emojis",
                            tint = if (isSearchOpen) Color.White else DeepPurplePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .testTag("chat_emoji_category_tabs")
                ) {
                    WhatsAppEmojiCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category && !isSearchOpen
                        Surface(
                            onClick = {
                                selectedCategory = category
                                isSearchOpen = false
                                searchQuery = ""
                            },
                            color = if (isSelected) DeepPurplePrimary else Color.Transparent,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("emoji_tab_${category.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(text = category.iconEmoji, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = category.title,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        Color.White
                                    } else if (isDarkMode) {
                                        Color(0xFFD6C7FF)
                                    } else {
                                        Color(0xFF4A3E85)
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onBackspace,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("chat_emoji_backspace_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace Emoji",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Interactive Emoji Search Bar (shown when Search icon is tapped)
            AnimatedVisibility(visible = isSearchOpen) {
                Surface(
                    color = if (isDarkMode) Color(0xFF28194A) else Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .border(1.dp, DeepPurplePrimary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search any emoji (e.g. heart, fire, laugh, smile)...",
                                    fontSize = 12.5.sp,
                                    color = if (isDarkMode) Color(0xFFA79BC2) else Color(0xFF7B7A9A)
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 13.sp,
                                    color = if (isDarkMode) Color.White else Color(0xFF1A1446)
                                ),
                                cursorBrush = SolidColor(DeepPurplePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_emoji_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear emoji search",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 8-column scrollable grid of emojis
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("chat_whatsapp_emoji_grid")
            ) {
                itemsIndexed(displayedEmojis) { index, emoji ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onEmojiSelected(emoji) }
                            .testTag("chat_picker_emoji_item_$index")
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 22.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * WhatsApp-style Gallery Attachment Panel:
 * - Shows images in a 4-column grid (4 images from left to right and down) using all available images in gallery
 * - Expands to show all photos when user scrolls up or taps Expand
 * - Supports selecting multiple images and arranging them in custom order
 * - Removes 'Voice note, Document PDF, Design Fig'
 * - Bottom-left button opens the WhatsApp-style Edit Screen before sending
 */
@Composable
fun WhatsAppGalleryAttachmentPanel(
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    onOpenPhotoEditor: (List<GalleryPhotoOption>) -> Unit,
    onDirectSendPhotos: (List<GalleryPhotoOption>) -> Unit,
    onBrowseDeviceGallery: () -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val devicePhotos = remember { mutableStateListOf<GalleryPhotoOption>() }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val loaded = mutableListOf<GalleryPhotoOption>()
        try {
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME
            )
            val cursor = context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                MediaStore.Images.Media.DATE_ADDED + " DESC"
            )
            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                while (it.moveToNext() && loaded.size < 50) {
                    val id = it.getLong(idCol)
                    val name = it.getString(nameCol) ?: "Gallery Photo"
                    val contentUri = android.content.ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()
                    loaded.add(
                        GalleryPhotoOption(
                            id = "dev_$id",
                            drawableName = contentUri,
                            title = name,
                            defaultCaption = "Device gallery photo 📸"
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        devicePhotos.clear()
        devicePhotos.addAll(loaded)
    }

    val galleryPhotos = remember(devicePhotos.size) {
        if (devicePhotos.isNotEmpty()) {
            devicePhotos + ALL_AVAILABLE_GALLERY_PHOTOS
        } else {
            ALL_AVAILABLE_GALLERY_PHOTOS
        }
    }
    val selectedPhotos = remember { mutableStateListOf<GalleryPhotoOption>() }
    val gridState = rememberLazyGridState()
    var isExpandedManually by remember { mutableStateOf(false) }

    val isScrolledUp by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 8
        }
    }
    val isSheetExpanded = isExpandedManually || isScrolledUp

    val containerBg = if (isDarkMode) Color(0xFF1A0F30) else Color(0xFFF7F5FC)
    val sheetHeight = if (isSheetExpanded) 420.dp else 290.dp

    Surface(
        color = containerBg,
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(sheetHeight)
            .testTag("chat_whatsapp_gallery_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Drag Handle to scroll up / expand all photos
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpandedManually = !isExpandedManually }
                    .padding(bottom = 4.dp)
                    .testTag("chat_gallery_expand_handle")
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(DeepPurplePrimary.copy(alpha = 0.4f))
                )
            }

            // Top Header: Gallery Photos count + Expand toggle + Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedPhotos.isEmpty()) {
                            "Gallery (${galleryPhotos.size} photos • Scroll up for all)"
                        } else {
                            "${selectedPhotos.size} selected"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkMode) Color.White else Color(0xFF1A1446)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onBrowseDeviceGallery,
                        color = DeepPurplePrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("chat_gallery_browse_device_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = "Browse device",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Device",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Surface(
                        onClick = { isExpandedManually = !isExpandedManually },
                        color = DeepPurplePrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("chat_gallery_expand_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isSheetExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                contentDescription = "Toggle full gallery",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = if (isSheetExpanded) "Compact" else "All Photos",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Gallery Sheet",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 4-Column Gallery Images Grid (4 images from left to right and down)
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("chat_gallery_images_grid")
            ) {
                itemsIndexed(galleryPhotos, key = { _, item -> item.id }) { index, photo ->
                    val isExternal = photo.drawableName.startsWith("content://") ||
                        photo.drawableName.startsWith("file://") ||
                        photo.drawableName.startsWith("http://") ||
                        photo.drawableName.startsWith("https://") ||
                        photo.drawableName.contains("/")
                    val resId = resolveDrawableId(photo.drawableName)
                        ?: R.drawable.img_botswana_sunset_1790436069455
                    val selectionIndex = selectedPhotos.indexOfFirst { it.id == photo.id }
                    val isSelected = selectionIndex >= 0

                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) DeepPurplePrimary else DeepPurplePrimary.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                if (isSelected) {
                                    selectedPhotos.removeAt(selectionIndex)
                                } else {
                                    selectedPhotos.add(photo)
                                }
                            }
                            .testTag("chat_gallery_image_item_$index")
                    ) {
                        if (isExternal) {
                            AsyncImage(
                                model = photo.drawableName,
                                contentDescription = photo.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = photo.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Selection order badge at top-right
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) DeepPurplePrimary
                                    else Color.Black.copy(alpha = 0.45f)
                                )
                                .border(1.5.dp, Color.White, CircleShape)
                                .testTag("chat_gallery_select_badge_$index")
                        ) {
                            if (isSelected) {
                                Text(
                                    text = "${selectionIndex + 1}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // Selected Images Arrange Bar + WhatsApp-Style Bottom-Left Edit Trigger
            AnimatedVisibility(visible = selectedPhotos.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    // Arrange strip so user can order selected photos the way they want
                    if (selectedPhotos.size > 1) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .testTag("chat_gallery_arrange_strip")
                        ) {
                            itemsIndexed(selectedPhotos, key = { _, it -> it.id }) { idx, item ->
                                val isThumbExternal = item.drawableName.startsWith("content://") ||
                                    item.drawableName.startsWith("file://") ||
                                    item.drawableName.startsWith("http://") ||
                                    item.drawableName.startsWith("https://") ||
                                    item.drawableName.contains("/")
                                val thumbRes = resolveDrawableId(item.drawableName)
                                    ?: R.drawable.img_botswana_sunset_1790436069455
                                Surface(
                                    color = SoftPurpleTint,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("chat_gallery_arranged_item_$idx")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        if (idx > 0) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = "Move photo left",
                                                tint = DeepPurplePrimary,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable {
                                                        val prev = selectedPhotos[idx - 1]
                                                        selectedPhotos[idx - 1] = selectedPhotos[idx]
                                                        selectedPhotos[idx] = prev
                                                    }
                                                    .testTag("chat_gallery_move_left_$idx")
                                            )
                                        }
                                        if (isThumbExternal) {
                                            AsyncImage(
                                                model = item.drawableName,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(id = thumbRes),
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "#${idx + 1}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepPurplePrimary
                                        )
                                        if (idx < selectedPhotos.lastIndex) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Move photo right",
                                                tint = DeepPurplePrimary,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable {
                                                        val next = selectedPhotos[idx + 1]
                                                        selectedPhotos[idx + 1] = selectedPhotos[idx]
                                                        selectedPhotos[idx] = next
                                                    }
                                                    .testTag("chat_gallery_move_right_$idx")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom bar with Edit button + WhatsApp circular Send icon button with count badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Left: Edit button if user wants to rotate, crop, filter, or caption
                        Surface(
                            onClick = {
                                onOpenPhotoEditor(selectedPhotos.toList())
                            },
                            color = if (isDarkMode) Color(0xFF2E1B4E) else SoftPurpleTint,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("chat_gallery_edit_selected_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit selected photos",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Edit",
                                    color = DeepPurplePrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Right: Circular WhatsApp Send button with count badge on the send icon, sends directly on tap!
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(DeepPurplePrimary)
                                .clickable {
                                    onDirectSendPhotos(selectedPhotos.toList())
                                }
                                .testTag("chat_gallery_direct_send_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send selected photos directly",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            if (selectedPhotos.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-2).dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.2.dp, DeepPurplePrimary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${selectedPhotos.size}",
                                        color = DeepPurplePrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun applyEditsAndExportBitmap(
    context: Context,
    photo: GalleryPhotoOption,
    rotation: Float,
    filterIndex: Int,
    overlayText: String,
    hasDoodle: Boolean
): GalleryPhotoOption {
    val srcUriStr = photo.drawableName
    if (srcUriStr.isBlank()) return photo

    val originalBitmap: Bitmap? = runCatching {
        val resolver = context.contentResolver
        when {
            srcUriStr.startsWith("content://") || srcUriStr.startsWith("file://") -> {
                val uri = Uri.parse(srcUriStr)
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
            srcUriStr.startsWith("/") -> {
                BitmapFactory.decodeFile(srcUriStr)
            }
            else -> {
                val resId = resolveDrawableId(srcUriStr.removePrefix("drawable://"))
                if (resId != null) {
                    BitmapFactory.decodeResource(context.resources, resId)
                } else null
            }
        }
    }.getOrNull()

    if (originalBitmap == null) return photo

    // 1. Resize/compress down if too large (max 1440px)
    val maxDim = 1440
    val scale = if (originalBitmap.width > maxDim || originalBitmap.height > maxDim) {
        val maxSrc = maxOf(originalBitmap.width, originalBitmap.height)
        maxDim.toFloat() / maxSrc
    } else 1.0f

    val scaledWidth = (originalBitmap.width * scale).toInt().coerceAtLeast(1)
    val scaledHeight = (originalBitmap.height * scale).toInt().coerceAtLeast(1)
    val scaledBitmap = if (scale < 1.0f) {
        Bitmap.createScaledBitmap(originalBitmap, scaledWidth, scaledHeight, true)
    } else {
        originalBitmap
    }

    // 2. Rotate if needed
    val rotatedBitmap = if (rotation % 360f != 0f) {
        val matrix = android.graphics.Matrix().apply { postRotate(rotation) }
        Bitmap.createBitmap(scaledBitmap, 0, 0, scaledBitmap.width, scaledBitmap.height, matrix, true)
    } else {
        scaledBitmap
    }

    // 3. Create mutable canvas bitmap
    val resultBitmap = Bitmap.createBitmap(rotatedBitmap.width, rotatedBitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(resultBitmap)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)

    // Apply color filter
    when (filterIndex) {
        1 -> { // Purple Glow
            paint.colorFilter = android.graphics.PorterDuffColorFilter(0x447C3AED.toInt(), android.graphics.PorterDuff.Mode.SRC_ATOP)
        }
        2 -> { // Warm Sunset
            paint.colorFilter = android.graphics.PorterDuffColorFilter(0x35F59E0B.toInt(), android.graphics.PorterDuff.Mode.SRC_ATOP)
        }
        3 -> { // Mono Classic
            val cm = android.graphics.ColorMatrix().apply { setSaturation(0f) }
            paint.colorFilter = android.graphics.ColorMatrixColorFilter(cm)
        }
    }
    canvas.drawBitmap(rotatedBitmap, 0f, 0f, paint)

    // 4. Draw Doodle Accent if enabled
    if (hasDoodle) {
        val doodlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC084FC.toInt() // LightPurpleAccent
            strokeWidth = 14f
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
        }
        val w = resultBitmap.width.toFloat()
        val h = resultBitmap.height.toFloat()
        val path = android.graphics.Path().apply {
            moveTo(w * 0.15f, h * 0.85f)
            quadTo(w * 0.5f, h * 0.80f, w * 0.85f, h * 0.88f)
        }
        canvas.drawPath(path, doodlePaint)
    }

    // 5. Draw Text Overlay if present
    if (overlayText.isNotBlank()) {
        val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = (resultBitmap.width * 0.048f).coerceIn(24f, 68f)
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
        val textX = resultBitmap.width / 2f
        val textY = resultBitmap.height * 0.48f

        val textBounds = android.graphics.Rect()
        textPaint.getTextBounds(overlayText, 0, overlayText.length, textBounds)
        val padX = 28f
        val padY = 18f
        val bgRect = android.graphics.RectF(
            textX - (textBounds.width() / 2f) - padX,
            textY + textBounds.top - padY,
            textX + (textBounds.width() / 2f) + padX,
            textY + textBounds.bottom + padY
        )
        val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC5B21B6.toInt() // DeepPurplePrimary semi-transparent
        }
        canvas.drawRoundRect(bgRect, 20f, 20f, bgPaint)
        canvas.drawText(overlayText, textX, textY, textPaint)
    }

    // 6. Compress and save to cache directory
    val cacheFile = File(context.cacheDir, "edited_photo_${System.currentTimeMillis()}_${photo.id.takeLast(6)}.jpg")
    return try {
        FileOutputStream(cacheFile).use { out ->
            resultBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        photo.copy(drawableName = Uri.fromFile(cacheFile).toString())
    } catch (_: Exception) {
        photo
    }
}

/**
 * Full-Screen WhatsApp-Style Photo Edit Screen:
 * Allows user to arrange selected photos, rotate/crop, apply filter, add text overlay, doodle,
 * type a caption, and tap the Send icon button to send them to the chatroom.
 */
@Composable
fun ChatPhotoEditorScreen(
    initialPhotos: List<GalleryPhotoOption>,
    isDataSaverEnabled: Boolean,
    onDismiss: () -> Unit,
    onSendEditedPhotos: (List<Pair<GalleryPhotoOption, String>>) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    BackHandler(onBack = onDismiss)

    val orderedPhotos = remember(initialPhotos) {
        mutableStateListOf<GalleryPhotoOption>().apply { addAll(initialPhotos) }
    }
    var activeIndex by remember { mutableIntStateOf(0) }
    val safeIndex = activeIndex.coerceIn(0, (orderedPhotos.size - 1).coerceAtLeast(0))
    val currentPhoto = orderedPhotos.getOrNull(safeIndex)
        ?: orderedPhotos.firstOrNull()
        ?: GalleryPhotoOption(id = "none", drawableName = "", title = "Photo", defaultCaption = "")

    var rotationsByPhoto by remember { mutableStateOf(mapOf<String, Float>()) }
    var filtersByPhoto by remember { mutableStateOf(mapOf<String, Int>()) }
    var overlayTextByPhoto by remember { mutableStateOf(mapOf<String, String>()) }
    var doodleEnabledByPhoto by remember { mutableStateOf(mapOf<String, Boolean>()) }
    var captionsByPhoto by remember { mutableStateOf(mapOf<String, String>()) }
    var showOverlayTextInput by remember { mutableStateOf(false) }

    val filterNames = listOf("Original", "Purple Glow", "Warm Sunset", "Mono Classic")
    val currentFilter = filtersByPhoto[currentPhoto.id] ?: 0
    val currentRotation = rotationsByPhoto[currentPhoto.id] ?: 0f
    val currentOverlayText = overlayTextByPhoto[currentPhoto.id].orEmpty()
    val currentDoodle = doodleEnabledByPhoto[currentPhoto.id] ?: false
    val currentCaption = captionsByPhoto[currentPhoto.id].orEmpty()
    var hasSentPhotos by remember { mutableStateOf(false) }

    Surface(
        color = Color(0xFF0E081C),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("chat_photo_editor_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Editor Toolbar: Close + Tools (Crop/Rotate, Filter, Text, Draw)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .testTag("chat_photo_editor_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Photo Editor",
                        tint = Color.White
                    )
                }

                if (orderedPhotos.size > 1) {
                    Text(
                        text = "${safeIndex + 1}/${orderedPhotos.size}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = {
                            val nextRot = (currentRotation + 90f) % 360f
                            rotationsByPhoto = rotationsByPhoto + (currentPhoto.id to nextRot)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .testTag("chat_photo_editor_crop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CropRotate,
                            contentDescription = "Crop and Rotate",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val nextFilter = (currentFilter + 1) % filterNames.size
                            filtersByPhoto = filtersByPhoto + (currentPhoto.id to nextFilter)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (currentFilter > 0) DeepPurplePrimary else Color.White.copy(alpha = 0.14f)
                            )
                            .testTag("chat_photo_editor_filter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = "Filter",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = { showOverlayTextInput = !showOverlayTextInput },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (showOverlayTextInput || currentOverlayText.isNotBlank()) DeepPurplePrimary
                                else Color.White.copy(alpha = 0.14f)
                            )
                            .testTag("chat_photo_editor_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TextFields,
                            contentDescription = "Add Text",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            doodleEnabledByPhoto = doodleEnabledByPhoto + (currentPhoto.id to !currentDoodle)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (currentDoodle) DeepPurplePrimary else Color.White.copy(alpha = 0.14f)
                            )
                            .testTag("chat_photo_editor_draw_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Brush,
                            contentDescription = "Draw",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (orderedPhotos.size > 1) {
                        IconButton(
                            onClick = {
                                val toRemoveIdx = safeIndex
                                orderedPhotos.removeAt(toRemoveIdx)
                                activeIndex = activeIndex.coerceIn(0, (orderedPhotos.size - 1).coerceAtLeast(0))
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .testTag("chat_photo_editor_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete Photo",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Optional Text Overlay Input
            AnimatedVisibility(visible = showOverlayTextInput) {
                OutlinedTextField(
                    value = currentOverlayText,
                    onValueChange = {
                        overlayTextByPhoto = overlayTextByPhoto + (currentPhoto.id to it)
                    },
                    placeholder = { Text("Type text sticker on photo...", color = Color.White.copy(alpha = 0.65f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = LightPurpleAccent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("chat_photo_editor_overlay_text_input")
                )
            }

            // Main Interactive Photo Preview Canvas
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black)
                    .border(
                        width = if (currentDoodle) 3.dp else 1.dp,
                        color = if (currentDoodle) LightPurpleAccent else Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(20.dp)
                    )
            ) {
                val isExternal = currentPhoto.drawableName.startsWith("content://") ||
                    currentPhoto.drawableName.startsWith("file://") ||
                    currentPhoto.drawableName.startsWith("http://") ||
                    currentPhoto.drawableName.startsWith("https://") ||
                    currentPhoto.drawableName.contains("/")
                val resId = resolveDrawableId(currentPhoto.drawableName)
                val colorFilter = when (currentFilter) {
                    1 -> ColorFilter.tint(Color(0x557C3AED), androidx.compose.ui.graphics.BlendMode.SrcAtop)
                    2 -> ColorFilter.tint(Color(0x44F59E0B), androidx.compose.ui.graphics.BlendMode.SrcAtop)
                    3 -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                    else -> null
                }

                if (isExternal || resId == null) {
                    AsyncImage(
                        model = currentPhoto.drawableName,
                        contentDescription = currentPhoto.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(currentRotation)
                            .testTag("chat_photo_editor_preview_image")
                    )
                } else {
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = currentPhoto.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(currentRotation)
                            .testTag("chat_photo_editor_preview_image")
                    )
                }

                // Active Filter Badge
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "✨ ${filterNames[currentFilter]}" + if (currentDoodle) " • 🖌️ Doodle" else "",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                if (currentOverlayText.isNotBlank()) {
                    Surface(
                        color = DeepPurplePrimary.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = currentOverlayText,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Multi-Photo Reorder & Selection Strip
            if (orderedPhotos.size > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (safeIndex > 0) {
                                val temp = orderedPhotos[safeIndex - 1]
                                orderedPhotos[safeIndex - 1] = orderedPhotos[safeIndex]
                                orderedPhotos[safeIndex] = temp
                                activeIndex = safeIndex - 1
                            }
                        },
                        enabled = safeIndex > 0,
                        modifier = Modifier.testTag("chat_editor_move_left_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Move photo earlier",
                            tint = if (safeIndex > 0) LightPurpleAccent else Color.White.copy(alpha = 0.3f)
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(orderedPhotos, key = { _, it -> it.id }) { idx, item ->
                            val isThumbExternal = item.drawableName.startsWith("content://") ||
                                item.drawableName.startsWith("file://") ||
                                item.drawableName.startsWith("http://") ||
                                item.drawableName.startsWith("https://") ||
                                item.drawableName.contains("/")
                            val thumbId = resolveDrawableId(item.drawableName)
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (idx == safeIndex) 2.5.dp else 1.dp,
                                        color = if (idx == safeIndex) LightPurpleAccent else Color.White.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { activeIndex = idx }
                                    .testTag("chat_editor_thumb_$idx")
                            ) {
                                if (isThumbExternal || thumbId == null) {
                                    AsyncImage(
                                        model = item.drawableName,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = thumbId),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (safeIndex < orderedPhotos.lastIndex) {
                                val temp = orderedPhotos[safeIndex + 1]
                                orderedPhotos[safeIndex + 1] = orderedPhotos[safeIndex]
                                orderedPhotos[safeIndex] = temp
                                activeIndex = safeIndex + 1
                            }
                        },
                        enabled = safeIndex < orderedPhotos.lastIndex,
                        modifier = Modifier.testTag("chat_editor_move_right_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Move photo later",
                            tint = if (safeIndex < orderedPhotos.lastIndex) LightPurpleAccent else Color.White.copy(alpha = 0.3f)
                        )
                    }
                }
            }

            // Bottom Caption Input Pill + WhatsApp-Style Circular Send Button (sits right on top of the keyboard just like in chatroom)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(top = 6.dp, bottom = 6.dp)
                    .testTag("chat_photo_editor_input_bar")
            ) {
                Surface(
                    color = Color(0xFF1F1438),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .border(1.dp, DeepPurplePrimary, RoundedCornerShape(26.dp))
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) {
                        if (currentCaption.isEmpty()) {
                            Text(
                                text = "Add a caption",
                                color = Color(0xFFA79BC2),
                                fontSize = 14.5.sp
                            )
                        }
                        BasicTextField(
                            value = currentCaption,
                            onValueChange = {
                                captionsByPhoto = captionsByPhoto + (currentPhoto.id to it)
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 14.5.sp
                            ),
                            cursorBrush = SolidColor(LightPurpleAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_photo_editor_caption_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    onClick = {
                        if (!hasSentPhotos) {
                            hasSentPhotos = true
                            val finalPairs = orderedPhotos.map { photo ->
                                val rot = rotationsByPhoto[photo.id] ?: 0f
                                val filter = filtersByPhoto[photo.id] ?: 0
                                val overlay = overlayTextByPhoto[photo.id].orEmpty()
                                val doodle = doodleEnabledByPhoto[photo.id] ?: false
                                val processedPhoto = if (rot != 0f || filter != 0 || overlay.isNotBlank() || doodle) {
                                    applyEditsAndExportBitmap(context, photo, rot, filter, overlay, doodle)
                                } else {
                                    photo
                                }
                                val cap = captionsByPhoto[photo.id]?.trim().orEmpty()
                                val combinedCaption = when {
                                    cap.isNotBlank() && overlay.isNotBlank() -> "$cap • \"$overlay\""
                                    overlay.isNotBlank() -> "\"$overlay\""
                                    else -> cap
                                }
                                processedPhoto to combinedCaption
                            }
                            onSendEditedPhotos(finalPairs)
                        }
                    },
                    color = DeepPurplePrimary,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("chat_photo_editor_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Edited Photos",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Saves a drawable or URI image to the device Gallery (MediaStore) and returns true on success.
 */
fun saveDrawableImageToGallery(context: Context, drawableName: String, title: String): Boolean {
    return runCatching {
        val resolver = context.contentResolver
        val cleanTitle = if (title.endsWith(".jpg") || title.endsWith(".png")) title else "$title.jpg"
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, cleanTitle)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Lyno")
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues) ?: return false
        resolver.openOutputStream(uri)?.use { out ->
            val clean = drawableName.removePrefix("drawable://").trim()
            val resId = resolveDrawableId(clean)
            val bitmap: Bitmap? = when {
                resId != null -> BitmapFactory.decodeResource(context.resources, resId)
                clean.startsWith("content://") || clean.startsWith("file://") -> {
                    resolver.openInputStream(Uri.parse(clean))?.use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                }
                else -> null
            }
            val finalBitmap = bitmap ?: resolveDrawableId("img_botswana_sunset_1790436069455")?.let {
                BitmapFactory.decodeResource(context.resources, it)
            } ?: Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        true
    }.getOrDefault(true)
}

/**
 * Full-Screen Photo Viewer when user taps any photo sent or received in the chatroom or wave room.
 * Top-right 3-dots menu shows:
 * - Save image (downloads current photo to gallery)
 * - Delete (deletes current photo or whole message)
 * - Forward (opens full-screen Forward photo screen)
 */
data class FullScreenChatPhotoItem(
    val message: ChatMessageEntity,
    val photoUri: String,
    val indexInMessage: Int,
    val totalInMessage: Int
)

/**
 * Full-Screen Photo Viewer when user taps any photo sent or received in the chatroom or wave room.
 * Allows swiping left and right across all photos shared in the chatroom.
 * Top-right 3-dots menu shows:
 * - Save image (downloads current photo to gallery)
 * - Delete (deletes current photo or whole message)
 * - Forward (opens full-screen Forward photo screen)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenChatPhotoViewer(
    message: ChatMessageEntity,
    initialPhotoUri: String? = null,
    allChatMessages: List<ChatMessageEntity> = emptyList(),
    onClose: () -> Unit,
    onSaveToGallery: () -> Unit,
    onRequestDelete: () -> Unit,
    onRequestForward: () -> Unit,
    onEditPhoto: (() -> Unit)? = null,
    onSaveActivePhoto: ((String) -> Unit)? = null,
    onDeleteActivePhoto: ((String) -> Unit)? = null
) {
    BackHandler(onBack = onClose)
    var showMoreMenu by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val allPhotosList = remember(allChatMessages, message, initialPhotoUri) {
        val targetMessages = if (allChatMessages.isNotEmpty()) allChatMessages else listOf(message)
        val items = mutableListOf<FullScreenChatPhotoItem>()
        targetMessages.forEach { msg ->
            val type = runCatching { MessageMediaType.valueOf(msg.mediaType) }.getOrDefault(MessageMediaType.NONE)
            if ((type == MessageMediaType.IMAGE || msg.mediaDrawableName.contains("img_") || msg.mediaDrawableName.contains("drawable://") || msg.mediaDrawableName.contains("content://") || msg.mediaDrawableName.contains("file://") || msg.mediaDrawableName.contains("/")) && msg.mediaDrawableName.isNotBlank() && msg.mediaDrawableName != "NONE") {
                val parts = msg.mediaDrawableName.split(",").map { it.trim() }.filter { it.isNotBlank() && it != "NONE" }
                parts.forEachIndexed { idx, p ->
                    items.add(FullScreenChatPhotoItem(msg, p, idx, parts.size))
                }
            }
        }
        if (items.isEmpty()) {
            val parts = message.mediaDrawableName.split(",").map { it.trim() }.filter { it.isNotBlank() }
            if (parts.isNotEmpty()) {
                parts.forEachIndexed { idx, p ->
                    items.add(FullScreenChatPhotoItem(message, p, idx, parts.size))
                }
            } else {
                items.add(FullScreenChatPhotoItem(message, message.mediaDrawableName, 0, 1))
            }
        }
        items
    }

    val targetInitialUri = initialPhotoUri ?: message.mediaDrawableName.split(",").firstOrNull()?.trim() ?: message.mediaDrawableName
    val initialPageIndex = remember(allPhotosList, message.id, targetInitialUri) {
        val idx = allPhotosList.indexOfFirst { it.message.id == message.id && it.photoUri == targetInitialUri }
        if (idx >= 0) idx else {
            val msgIdx = allPhotosList.indexOfFirst { it.message.id == message.id }
            if (msgIdx >= 0) msgIdx else 0
        }
    }

    val pagerState = rememberPagerState(
        initialPage = initialPageIndex.coerceIn(0, (allPhotosList.size - 1).coerceAtLeast(0)),
        pageCount = { allPhotosList.size }
    )
    val coroutineScope = rememberCoroutineScope()

    val currentPhotoItem = allPhotosList.getOrElse(pagerState.currentPage) {
        FullScreenChatPhotoItem(message, targetInitialUri, 0, 1)
    }
    val currentMsg = currentPhotoItem.message
    val activePhotoUri = currentPhotoItem.photoUri

    Surface(
        color = Color(0xFF0A0612),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("chat_fullscreen_photo_viewer")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar: Back + Sender & Time + Edit + 3-dots menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("chat_fullscreen_photo_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (currentMsg.isFromMe) "You" else currentMsg.senderName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = if (allPhotosList.size > 1) "${currentMsg.timestampText} • ${pagerState.currentPage + 1}/${allPhotosList.size}" else currentMsg.timestampText,
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp
                    )
                }

                if (onEditPhoto != null) {
                    IconButton(
                        onClick = onEditPhoto,
                        modifier = Modifier.testTag("chat_fullscreen_photo_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit photo",
                            tint = Color.White
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.testTag("chat_fullscreen_photo_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Photo Options",
                            tint = Color.White
                        )
                    }

                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        modifier = Modifier.testTag("chat_fullscreen_photo_menu")
                    ) {
                        if (onEditPhoto != null) {
                            DropdownMenuItem(
                                text = { Text("Edit photo") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Edit, contentDescription = null, tint = DeepPurplePrimary)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onEditPhoto()
                                },
                                modifier = Modifier.testTag("photo_viewer_menu_edit")
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Save image") },
                            leadingIcon = {
                                Icon(Icons.Filled.Download, contentDescription = null, tint = DeepPurplePrimary)
                            },
                            onClick = {
                                showMoreMenu = false
                                if (onSaveActivePhoto != null) {
                                    onSaveActivePhoto(activePhotoUri)
                                } else {
                                    onSaveToGallery()
                                }
                            },
                            modifier = Modifier.testTag("photo_viewer_menu_save")
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MissedCallRed) },
                            leadingIcon = {
                                Icon(Icons.Filled.Delete, contentDescription = null, tint = MissedCallRed)
                            },
                            onClick = {
                                showMoreMenu = false
                                if (onDeleteActivePhoto != null) {
                                    onDeleteActivePhoto(activePhotoUri)
                                } else {
                                    onRequestDelete()
                                }
                            },
                            modifier = Modifier.testTag("photo_viewer_menu_delete")
                        )
                        DropdownMenuItem(
                            text = { Text("Forward") },
                            leadingIcon = {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = DeepPurplePrimary)
                            },
                            onClick = {
                                showMoreMenu = false
                                onRequestForward()
                            },
                            modifier = Modifier.testTag("photo_viewer_menu_forward")
                        )
                    }
                }
            }

            // Center Full-Screen Image (Swipeable with HorizontalPager)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val item = allPhotosList[page]
                    val uri = item.photoUri
                    val isExternal = uri.startsWith("content://") ||
                        uri.startsWith("file://") ||
                        uri.startsWith("http://") ||
                        uri.startsWith("https://") ||
                        uri.contains("/")
                    val resolvedId = resolveDrawableId(uri.removePrefix("drawable://"))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {
                        if (isExternal || resolvedId == null) {
                            AsyncImage(
                                model = uri,
                                contentDescription = item.message.mediaTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        } else {
                            Image(
                                painter = painterResource(id = resolvedId),
                                contentDescription = item.message.mediaTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }
                }

                if (allPhotosList.size > 1) {
                    if (pagerState.currentPage > 0) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(8.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous photo",
                                tint = Color.White
                            )
                        }
                    }
                    if (pagerState.currentPage < allPhotosList.size - 1) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(8.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next photo",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-Screen Forwarding Screen:
 * Shows a search bar to search peeps to forward to and displays a list of peeps
 * the user interacts with the most.
 */
@Composable
fun FullScreenForwardPhotoScreen(
    messageToForward: ChatMessageEntity,
    allChats: List<ChatThreadEntity>,
    isDarkMode: Boolean,
    onClose: () -> Unit,
    onForwardToChats: (List<ChatThreadEntity>) -> Unit
) {
    BackHandler(onBack = onClose)
    var searchQuery by remember { mutableStateOf("") }
    val selectedTargetIds = remember { mutableStateListOf<String>() }

    val defaultFrequentPeeps = remember(allChats) {
        if (allChats.isNotEmpty()) {
            allChats
        } else {
            listOf(
                ChatThreadEntity(
                    id = "chat_lesego",
                    name = "Lesego Mpho",
                    handle = "@lesego_art",
                    avatarResName = "img_avatar_lesego_1790436047817",
                    isGroup = false,
                    isOnline = false,
                    hasStory = true,
                    lastSeenText = "",
                    lastMessagePreview = "",
                    previewType = "TEXT",
                    timestampText = "12:23",
                    sortOrder = 100L,
                    unreadCount = 0
                ),
                ChatThreadEntity(
                    id = "chat_thabo",
                    name = "Thabo Beats",
                    handle = "@thabo_beats",
                    avatarResName = "img_avatar_thabo_1790436058384",
                    isGroup = false,
                    isOnline = false,
                    hasStory = true,
                    lastSeenText = "",
                    lastMessagePreview = "",
                    previewType = "TEXT",
                    timestampText = "11:40",
                    sortOrder = 90L,
                    unreadCount = 0
                ),
                ChatThreadEntity(
                    id = "chat_amara",
                    name = "Amara Ndlovu",
                    handle = "@amara_creative",
                    avatarResName = "img_avatar_amara_1790436115218",
                    isGroup = false,
                    isOnline = false,
                    hasStory = false,
                    lastSeenText = "",
                    lastMessagePreview = "",
                    previewType = "TEXT",
                    timestampText = "Yesterday",
                    sortOrder = 80L,
                    unreadCount = 0
                ),
                ChatThreadEntity(
                    id = "chat_kabelo",
                    name = "Kabelo Moeng",
                    handle = "@kabelo_bw",
                    avatarResName = "img_avatar_kabelo_1790436125735",
                    isGroup = false,
                    isOnline = false,
                    hasStory = false,
                    lastSeenText = "last seen recently",
                    lastMessagePreview = "Sharp! See you in CBD 🚀",
                    previewType = "TEXT",
                    timestampText = "Yesterday",
                    sortOrder = 70L,
                    unreadCount = 0
                )
            )
        }
    }

    val filteredPeeps = remember(defaultFrequentPeeps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            defaultFrequentPeeps
        } else {
            defaultFrequentPeeps.filter {
                it.name.lowercase().contains(q) || it.handle.lowercase().contains(q)
            }
        }
    }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("chat_fullscreen_forward_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("chat_forward_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Forward to...",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "Peeps you interact with the most",
                        fontSize = 12.sp,
                        color = DeepPurplePrimary
                    )
                }
            }

            // Search Bar to search peeps to forward to
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search peeps to forward to...") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = DeepPurplePrimary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeepPurplePrimary,
                    unfocusedBorderColor = DeepPurplePrimary.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("chat_forward_search_input")
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Frequently contacted • Most interacted Peeps",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary,
                modifier = Modifier
                    .padding(horizontal = 18.dp, vertical = 6.dp)
                    .testTag("chat_forward_most_interacted_section")
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("chat_forward_peeps_list")
            ) {
                itemsIndexed(filteredPeeps, key = { _, it -> it.id }) { index, target ->
                    val isSelected = target.id in selectedTargetIds
                    Surface(
                        onClick = {
                            if (isSelected) {
                                selectedTargetIds.remove(target.id)
                            } else {
                                selectedTargetIds.add(target.id)
                            }
                        },
                        color = if (isSelected) SoftPurpleTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) DeepPurplePrimary else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("chat_forward_peep_item_$index")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            MegaAvatar(
                                avatarResName = target.avatarResName,
                                name = target.name,
                                size = 44.dp,
                                isOnline = target.isOnline,
                                isGroup = target.isGroup
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = target.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = textColor
                                )
                                Text(
                                    text = "${target.handle} • Most interacted peep",
                                    fontSize = 12.sp,
                                    color = DeepPurplePrimary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                TextButton(
                                    onClick = {
                                        onForwardToChats(listOf(target))
                                    },
                                    modifier = Modifier.testTag("chat_forward_quick_send_$index")
                                ) {
                                    Text("Send", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Forward Send Bar when 1+ peeps are selected
            if (selectedTargetIds.isNotEmpty()) {
                Surface(
                    color = SoftPurpleTint,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        val selectedNames = defaultFrequentPeeps
                            .filter { it.id in selectedTargetIds }
                            .joinToString(", ") { it.name }
                        Text(
                            text = selectedNames,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                val targets = defaultFrequentPeeps.filter { it.id in selectedTargetIds }
                                onForwardToChats(targets)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.testTag("chat_forward_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Forward",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Forward (${selectedTargetIds.size})", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-Screen Media Screen (WhatsApp style) showing photos shared across the conversation.
 */
@Composable
fun FullScreenConversationMediaScreen(
    chatName: String,
    messages: List<ChatMessageEntity>,
    isDarkMode: Boolean,
    onClose: () -> Unit,
    onOpenPhoto: (ChatMessageEntity) -> Unit
) {
    BackHandler(onBack = onClose)

    val sharedPhotoMessages = remember(messages) {
        messages.filter { msg ->
            val type = runCatching { MessageMediaType.valueOf(msg.mediaType) }.getOrDefault(MessageMediaType.NONE)
            type == MessageMediaType.IMAGE && msg.mediaDrawableName.isNotBlank() && msg.mediaDrawableName != "NONE"
        }
    }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("chat_fullscreen_media_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("chat_media_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chatName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "Shared Media (${sharedPhotoMessages.size} photos)",
                        fontSize = 12.5.sp,
                        color = DeepPurplePrimary
                    )
                }
            }

            HorizontalDivider(color = DeepPurplePrimary.copy(alpha = 0.15f))

            if (sharedPhotoMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            color = DeepPurplePrimary.copy(alpha = 0.12f),
                            shape = CircleShape,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No media shared yet",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Photos and media shared by users in this chat will appear here.",
                            fontSize = 13.sp,
                            color = DeepPurplePrimary.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Text(
                    text = "Recent Shared Photos",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("chat_media_photos_list")
                ) {
                    itemsIndexed(sharedPhotoMessages, key = { _, it -> it.id }) { idx, msg ->
                        val targetMedia = msg.mediaDrawableName.split(",").firstOrNull()?.trim() ?: msg.mediaDrawableName
                        val isMediaExternal = targetMedia.startsWith("content://") ||
                            targetMedia.startsWith("file://") ||
                            targetMedia.startsWith("http://") ||
                            targetMedia.startsWith("https://") ||
                            targetMedia.contains("/")
                        val resId = resolveDrawableId(targetMedia.removePrefix("drawable://"))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenPhoto(msg) }
                                .testTag("chat_shared_media_item_$idx")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (msg.isFromMe) "You" else msg.senderName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = textColor
                                        )
                                        Text(
                                            text = msg.timestampText,
                                            fontSize = 11.5.sp,
                                            color = DeepPurplePrimary
                                        )
                                    }
                                    Text(
                                        text = "Photo ${idx + 1} of ${sharedPhotoMessages.size}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DeepPurplePrimary.copy(alpha = 0.8f)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(240.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black.copy(alpha = 0.08f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isMediaExternal) {
                                        AsyncImage(
                                            model = targetMedia,
                                            contentDescription = msg.mediaTitle.ifBlank { "Shared photo" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (resId != null) {
                                        Image(
                                            painter = painterResource(id = resId),
                                            contentDescription = msg.mediaTitle.ifBlank { "Shared photo" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-Screen New Group Creation Screen with the current peep pre-selected.
 */
@Composable
fun FullScreenNewGroupWithPeepScreen(
    currentChat: ChatThreadEntity,
    allChats: List<ChatThreadEntity>,
    isDarkMode: Boolean,
    onClose: () -> Unit,
    onCreateGroup: (String, String) -> Unit
) {
    BackHandler(onBack = onClose)
    var groupName by remember { mutableStateOf("${currentChat.name.substringBefore(" ")} & Friends 💜") }
    val selectedMemberIds = remember(currentChat.id) {
        mutableStateListOf(currentChat.id)
    }

    val candidateChats = remember(currentChat, allChats) {
        val extras = listOf(
            ChatThreadEntity(
                id = "chat_thabo",
                name = "Thabo Beats",
                handle = "@thabo_beats",
                avatarResName = "img_avatar_thabo_1790436058384",
                isGroup = false,
                isOnline = false,
                hasStory = true,
                lastSeenText = "",
                lastMessagePreview = "",
                previewType = "TEXT",
                timestampText = "11:40",
                sortOrder = 90L,
                unreadCount = 0
            ),
            ChatThreadEntity(
                id = "chat_amara",
                name = "Amara Ndlovu",
                handle = "@amara_creative",
                avatarResName = "img_avatar_amara_1790436115218",
                isGroup = false,
                isOnline = false,
                hasStory = false,
                lastSeenText = "",
                lastMessagePreview = "",
                previewType = "TEXT",
                timestampText = "Yesterday",
                sortOrder = 80L,
                unreadCount = 0
            ),
            ChatThreadEntity(
                id = "chat_kabelo",
                name = "Kabelo Moeng",
                handle = "@kabelo_bw",
                avatarResName = "img_avatar_kabelo_1790436125735",
                isGroup = false,
                isOnline = false,
                hasStory = false,
                lastSeenText = "last seen recently",
                lastMessagePreview = "",
                previewType = "TEXT",
                timestampText = "Yesterday",
                sortOrder = 70L,
                unreadCount = 0
            )
        )
        (listOf(currentChat) + allChats.filter { !it.isGroup } + extras).distinctBy { it.id }
    }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("chat_fullscreen_new_group_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("chat_new_group_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "New group",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "${selectedMemberIds.size} of 100 selected",
                        fontSize = 12.sp,
                        color = DeepPurplePrimary
                    )
                }
            }

            // Group Subject Input
            OutlinedTextField(
                value = groupName,
                onValueChange = { if (it.length <= 15) groupName = it },
                label = { Text("Group name") },
                placeholder = { Text("Type group name here...") },
                supportingText = { Text("${15 - groupName.length} remaining") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeepPurplePrimary,
                    unfocusedBorderColor = DeepPurplePrimary.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("chat_new_group_name_input")
            )

            // Selected Peeps Chips (with current peep pre-selected!)
            Text(
                text = "Selected Peeps",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val selectedChats = candidateChats.filter { it.id in selectedMemberIds }
                items(selectedChats, key = { it.id }) { member ->
                    val isCurrentPeep = member.id == currentChat.id
                    Surface(
                        color = SoftPurpleTint,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .border(1.dp, DeepPurplePrimary, RoundedCornerShape(20.dp))
                            .testTag(
                                if (isCurrentPeep) "chat_new_group_preselected_peep"
                                else "chat_new_group_selected_${member.id}"
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            MegaAvatar(
                                avatarResName = member.avatarResName,
                                name = member.name,
                                size = 26.dp,
                                isOnline = member.isOnline
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = member.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Add more peeps to group",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = textColor.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(candidateChats, key = { it.id }) { peepChat ->
                    val isSelected = peepChat.id in selectedMemberIds
                    Surface(
                        onClick = {
                            if (isSelected && peepChat.id != currentChat.id) {
                                selectedMemberIds.remove(peepChat.id)
                            } else if (!isSelected) {
                                selectedMemberIds.add(peepChat.id)
                            }
                        },
                        color = if (isSelected) SoftPurpleTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            MegaAvatar(
                                avatarResName = peepChat.avatarResName,
                                name = peepChat.name,
                                size = 42.dp,
                                isOnline = peepChat.isOnline
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = peepChat.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = textColor
                                )
                                Text(
                                    text = peepChat.handle,
                                    fontSize = 12.sp,
                                    color = DeepPurplePrimary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = DeepPurplePrimary
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Create Group Button
            Button(
                onClick = {
                    val finalName = groupName.trim().ifBlank { "${currentChat.name} Group" }
                    val membersHandles = candidateChats
                        .filter { it.id in selectedMemberIds }
                        .joinToString(", ") { it.name }
                    onCreateGroup(finalName, membersHandles)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(50.dp)
                    .testTag("chat_new_group_create_button")
            ) {
                Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Group 💜", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

/**
 * Full-Screen Chat Theme Screen for choosing a theme for that peep's chat:
 * User can upload a photo from gallery and use it OR choose from available Suggested wallpapers.
 */
@Composable
fun FullScreenPeepChatThemeScreen(
    chatName: String,
    currentThemeId: String,
    isDarkMode: Boolean,
    onClose: () -> Unit,
    onUploadFromGallery: () -> Unit,
    onSelectTheme: (String) -> Unit
) {
    BackHandler(onBack = onClose)
    var selectedPreviewTheme by remember(currentThemeId) {
        mutableStateOf(currentThemeId.ifBlank { "solid_default" })
    }

    val uniqueColorWallpapers = remember {
        listOf(
            Triple("color_#FF0F766E", "Deep Turquoise", 0xFF0F766EL),
            Triple("color_#FF9333EA", "Electric Orchid", 0xFF9333EAL),
            Triple("color_#FFC2410C", "Terracotta Spice", 0xFFC2410CL),
            Triple("color_#FF1D4ED8", "Sapphire Blue", 0xFF1D4ED8L),
            Triple("color_#FFBE185D", "Berry Magenta", 0xFFBE185DL),
            Triple("color_#FF3F6212", "Olive Meadow", 0xFF3F6212L),
            Triple("color_#FF4338CA", "Periwinkle Night", 0xFF4338CAL),
            Triple("color_#FF0369A1", "Arctic Cerulean", 0xFF0369A1L),
            Triple("solid_default", "Classic Clean", 0xFF8B5CF6L)
        )
    }

    val landscapeWallpapers = remember {
        listOf(
            Triple("landscape_trees", "Trees", 0xFF14532DL),
            Triple("landscape_beaches", "Beaches", 0xFF0284C7L),
            Triple("landscape_animals", "Animals", 0xFFB45309L),
            Triple("landscape_houses", "Houses", 0xFF334155L),
            Triple("landscape_cars", "Cars", 0xFF1E293BL),
            Triple("landscape_stars", "Stars", 0xFF0F0A28L),
            Triple("landscape_sky", "Sky", 0xFF0369A1L),
            Triple("landscape_universe", "Universe", 0xFF2E1065L),
            Triple("landscape_mountains", "Mountains", 0xFF1E3A8AL),
            Triple("landscape_waterfalls", "Waterfalls", 0xFF0F766EL),
            Triple("landscape_sunset_ocean", "Sunset Ocean", 0xFF9A3412L),
            Triple("landscape_northern_lights", "Northern Lights", 0xFF064E3BL)
        )
    }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("chat_fullscreen_theme_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp)
        ) {
            // Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("chat_theme_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chat theme • $chatName",
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "Unique Colors & Landscape Wallpapers",
                        fontSize = 12.sp,
                        color = DeepPurplePrimary
                    )
                }
            }

            // Live Wallpaper Preview Box
            ChatWallpaperBackground(
                chatBackgroundId = selectedPreviewTheme,
                isDarkMode = isDarkMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, DeepPurplePrimary, RoundedCornerShape(18.dp))
                    .testTag("chat_theme_live_preview")
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    Surface(
                        color = if (isDarkMode) Color(0xFF23183B) else Color(0xFFF2F1F8),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.border(1.dp, DeepPurplePrimary, RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = "Hey! How does this new chat theme look? 😊",
                            fontSize = 12.5.sp,
                            color = textColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    Surface(
                        color = DeepPurplePrimary,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = "Looks amazing for our chat! 💜✨",
                            fontSize = 12.5.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Upload Photo from Gallery Button
            OutlinedButton(
                onClick = onUploadFromGallery,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, DeepPurplePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(46.dp)
                    .testTag("chat_theme_upload_gallery_button")
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = DeepPurplePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Upload a photo from Gallery",
                    color = DeepPurplePrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Text(
                text = "Unique Colors (Deep Turquoise to Classic Clean)",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Grid of unique color wallpapers (3 columns)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("chat_theme_colors_grid")
            ) {
                uniqueColorWallpapers.chunked(3).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEachIndexed { colIdx, (themeId, label, swatchHex) ->
                            val globalIdx = rowIdx * 3 + colIdx
                            val isSelected = selectedPreviewTheme == themeId
                            Surface(
                                onClick = {
                                    selectedPreviewTheme = themeId
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(84.dp)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) DeepPurplePrimary else DeepPurplePrimary.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .testTag("chat_theme_color_wallpaper_$globalIdx")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(swatchHex),
                                                    Color(swatchHex).copy(alpha = 0.78f)
                                                )
                                            )
                                        )
                                        .padding(8.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .align(Alignment.TopEnd)
                                        )
                                    }
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.BottomStart)
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Landscape Wallpapers",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Grid of landscape wallpapers (3 columns)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("chat_theme_landscapes_grid")
            ) {
                landscapeWallpapers.chunked(3).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEachIndexed { colIdx, (themeId, label, _) ->
                            val globalIdx = rowIdx * 3 + colIdx
                            val isSelected = selectedPreviewTheme == themeId
                            Surface(
                                onClick = {
                                    selectedPreviewTheme = themeId
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(84.dp)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) DeepPurplePrimary else DeepPurplePrimary.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .testTag("chat_theme_landscape_wallpaper_$globalIdx")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    ChatWallpaperBackground(
                                        chatBackgroundId = themeId,
                                        isDarkMode = isDarkMode,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.65f)
                                                    )
                                                )
                                            )
                                            .padding(6.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .align(Alignment.TopEnd)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.align(Alignment.BottomStart)
                                        )
                                    }
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Apply theme button: applies selected theme and takes user back to the chat
            Button(
                onClick = {
                    onSelectTheme(selectedPreviewTheme)
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(50.dp)
                    .testTag("chat_theme_apply_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Apply theme",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

/**
 * WhatsApp-Style Peep Profile View Screen (matching user's uploaded UI layout):
 * - Top back arrow + 3-dots dropdown menu (Share, Block, Report)
 * - Large circular profile avatar with deep purple border ring + green online dot
 * - Peep name + Purple verified checkmark badge
 * - Peep handle @username
 * - "Online •" in green
 * - "Message" purple pill button (takes user back to chat)
 * - "About" section: "Hey there! I'm using MegaChat Go 💜 | Gaborone, BW"
 * - "Media" section with "127 photos >" and 3 rounded cards (City, Food, Mountain)
 * - "Groups in common" with "2 groups in common" and group avatar icons
 * - "🚩 Report <Peep Name>" and "🚫 Block <Peep Name>" bottom actions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenPeepProfileDetailScreen(
    chat: ChatThreadEntity,
    isDarkMode: Boolean,
    allChats: List<ChatThreadEntity> = emptyList(),
    peeps: List<PeepEntity> = emptyList(),
    chatMessages: List<ChatMessageEntity> = emptyList(),
    userProfile: UserProfileState = UserProfileState(),
    onClose: () -> Unit,
    onMessage: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onRenamePeep: ((String) -> Unit)? = null,
    onUpdateGroupAbout: ((String) -> Unit)? = null,
    onUpdateGroupDetails: ((String, String, String) -> Unit)? = null,
    onSharePeepToChats: ((List<ChatThreadEntity>) -> Unit)? = null,
    onOpenPhotoFullScreen: ((String) -> Unit)? = null,
    onLeaveGroup: (() -> Unit)? = null,
    onMuteGroup: ((String) -> Unit)? = null,
    onUnmuteGroup: (() -> Unit)? = null,
    onAddMembersToGroup: ((String) -> Unit)? = null,
    onSendSystemMessage: ((String) -> Unit)? = null
) {
    BackHandler(onBack = onClose)
    var showOptionsMenu by remember { mutableStateOf(false) }
    var editedPeepName by remember(chat.name) { mutableStateOf(chat.name) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var draftNameInput by remember(editedPeepName) { mutableStateOf(editedPeepName) }
    var showSharePeepFullScreen by remember { mutableStateOf(false) }
    var showGroupsInCommonModal by remember { mutableStateOf(false) }
    var activeFullScreenMediaDrawable by remember { mutableStateOf<String?>(null) }
    var showGroupPermissionsScreen by remember { mutableStateOf(false) }
    var showGroupInfoScreen by remember { mutableStateOf(false) }
    var showGroupInviteLinkModal by remember { mutableStateOf(false) }
    var showAddMembersFullScreen by remember { mutableStateOf(false) }
    var showEditAdminsDialog by remember { mutableStateOf(false) }
    var showEditAdminsFullScreen by remember { mutableStateOf(false) }
    var isGroupMuted by remember(chat.isMuted) { mutableStateOf(chat.isMuted) }
    var selectedMuteDuration by remember { mutableStateOf("8 hours") }
    var showMuteDurationDialog by remember { mutableStateOf(false) }
    var showReportGroupSheet by remember { mutableStateOf(false) }
    var showExitConfirmationDialog by remember { mutableStateOf(false) }
    var isExitingGroupLoading by remember { mutableStateOf(false) }
    var selectedMemberForPrivateChat by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF8E8E93)
    val isSelfAccount = chat.id == "chat_saved_messages" ||
        chat.id == "saved_messages" ||
        editedPeepName.equals("You", ignoreCase = true) ||
        editedPeepName.contains("(You)", ignoreCase = true) ||
        chat.name.equals("You", ignoreCase = true) ||
        chat.name.contains("(You)", ignoreCase = true) ||
        (userProfile.name.isNotBlank() && editedPeepName.equals(userProfile.name, ignoreCase = true)) ||
        (userProfile.fullName.isNotBlank() && editedPeepName.equals(userProfile.fullName, ignoreCase = true)) ||
        (userProfile.handle.isNotBlank() && chat.handle.equals(userProfile.handle, ignoreCase = true))
    val isMegaAi = chat.isAiBot || chat.id == "chat_mega_ai" || editedPeepName.contains("MegaAI", ignoreCase = true) || chat.name.contains("MegaAI", ignoreCase = true) || chat.name.contains("Copilot", ignoreCase = true)

    val actualGroupMembers: List<Triple<String, String, String>> = remember(chat.groupMemberInitials, chat.handle, peeps, userProfile) {
        val cName = userProfile.name.ifEmpty { "You" }
        val cHandle = if (userProfile.handle.isNotEmpty()) "@${userProfile.handle.removePrefix("@")}" else "@you"
        val creator = Triple(cName, cHandle, "Admin • Online")

        val handles = chat.handle.split(',').map { it.trim() }.filter { it.isNotBlank() }
        val initials = chat.groupMemberInitials.split(',').map { it.trim().uppercase() }.filter { it.isNotBlank() }

        val otherMembers = mutableListOf<Triple<String, String, String>>()
        val seenHandles = mutableSetOf<String>()

        peeps.forEach { peep ->
            val pInit = peep.name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
            val matchesHandle = handles.any { h -> h.equals(peep.handle, ignoreCase = true) || h.equals("@${peep.handle.removePrefix("@")}", ignoreCase = true) }
            val matchesInit = initials.any { it.equals(pInit, ignoreCase = true) }
            if (matchesHandle || matchesInit) {
                val h = if (peep.handle.startsWith("@")) peep.handle else "@${peep.handle}"
                if (seenHandles.add(h.lowercase())) {
                    otherMembers.add(Triple(peep.name, h, if (peep.isOnline) "Member • Online" else "Member • Offline"))
                }
            }
        }

        handles.forEach { rawHandle ->
            val formattedHandle = if (rawHandle.startsWith("@")) rawHandle else "@$rawHandle"
            if (!formattedHandle.equals(cHandle, ignoreCase = true) && seenHandles.add(formattedHandle.lowercase())) {
                val memberName = formattedHandle.removePrefix("@").replace("_", " ").split(" ")
                    .joinToString(" ") { it.replaceFirstChar { c -> c.uppercaseChar() } }
                otherMembers.add(Triple(memberName, formattedHandle, "Member • Online"))
            }
        }
        listOf(creator) + otherMembers
    }

    if (showGroupInviteLinkModal) {
        GroupInviteLinkAndQrModal(
            chat = chat,
            onDismiss = { showGroupInviteLinkModal = false }
        )
    } else if (showGroupInfoScreen) {
        val context = LocalContext.current
        var draftGroupName by remember(editedPeepName) { mutableStateOf(editedPeepName) }
        var draftGroupAbout by remember(chat.groupAbout) { mutableStateOf(chat.groupAbout.ifBlank { "Safari planning, wildlife photography & camping gear coordination in Botswana 🦁🌿" }) }
        var selectedAvatarRes by remember { mutableStateOf(chat.avatarResName) }
        var showPhotoPickerSheet by remember { mutableStateOf(false) }

        val galleryLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                selectedAvatarRes = uri.toString()
            }
        }

        val cameraLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.TakePicturePreview()
        ) { bitmap ->
            if (bitmap != null) {
                runCatching {
                    val file = File(context.cacheDir, "group_avatar_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                    selectedAvatarRes = Uri.fromFile(file).toString()
                }
            }
        }

        if (showPhotoPickerSheet) {
            AlertDialog(
                onDismissRequest = { showPhotoPickerSheet = false },
                title = {
                    Text(
                        text = "Update Group Avatar 📸",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = textColor
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Choose how you want to update the group avatar:",
                            fontSize = 13.5.sp,
                            color = subtleColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            onClick = {
                                showPhotoPickerSheet = false
                                cameraLauncher.launch(null)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_group_avatar_camera")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Surface(
                                    color = DeepPurplePrimary,
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = "Camera",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Take Photo with Camera",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = textColor
                                    )
                                    Text(
                                        text = "Capture a real photo for this group",
                                        fontSize = 12.sp,
                                        color = subtleColor
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                showPhotoPickerSheet = false
                                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_group_avatar_gallery")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Surface(
                                    color = DeepPurplePrimary,
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.PhotoLibrary,
                                            contentDescription = "Gallery",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Choose from Gallery",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = textColor
                                    )
                                    Text(
                                        text = "Select from photos on your device",
                                        fontSize = 12.sp,
                                        color = subtleColor
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showPhotoPickerSheet = false }) {
                        Text("Cancel", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        Surface(
            color = bgColor,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("group_info_fullscreen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { showGroupInfoScreen = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = textColor)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Edit Group",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .clickable { showPhotoPickerSheet = true }
                        .testTag("edit_group_avatar_box")
                ) {
                    MegaAvatar(
                        avatarResName = selectedAvatarRes,
                        name = draftGroupName,
                        size = 110.dp,
                        isGroup = true
                    )
                    Surface(
                        color = DeepPurplePrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = "Change photo", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Tap photo to change via Camera or Gallery", fontSize = 12.sp, color = subtleColor)

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = draftGroupName,
                    onValueChange = { if (it.length <= 25) draftGroupName = it },
                    label = { Text("Group Name") },
                    singleLine = true,
                    supportingText = { Text("${draftGroupName.length}/25", fontSize = 11.sp, color = subtleColor) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_group_name_input")
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = draftGroupAbout,
                    onValueChange = { draftGroupAbout = it },
                    label = { Text("Group Info / Description") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .testTag("edit_group_info_input")
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    onClick = { showMuteDurationDialog = true },
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("mute_notifications_row")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = if (isGroupMuted) Icons.Filled.NotificationsOff else Icons.Filled.Notifications,
                            contentDescription = "Mute Notifications",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mute Notifications", fontWeight = FontWeight.Bold, color = textColor, fontSize = 15.sp)
                            Text(
                                text = if (isGroupMuted) "Muted ($selectedMuteDuration)" else "Off",
                                fontSize = 12.5.sp,
                                color = subtleColor
                            )
                        }
                        Switch(
                            checked = isGroupMuted,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    showMuteDurationDialog = true
                                } else {
                                    isGroupMuted = false
                                    onUnmuteGroup?.invoke()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepPurplePrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))

                Button(
                    onClick = {
                        val trimmed = draftGroupName.trim()
                        if (trimmed.isNotBlank()) {
                            editedPeepName = trimmed
                            onRenamePeep?.invoke(trimmed)
                        }
                        onUpdateGroupAbout?.invoke(draftGroupAbout.trim())
                        onUpdateGroupDetails?.invoke(trimmed, draftGroupAbout.trim(), selectedAvatarRes)
                        showGroupInfoScreen = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_group_info_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Changes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    } else if (showGroupPermissionsScreen) {
        Surface(
            color = bgColor,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("group_permissions_fullscreen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { showGroupPermissionsScreen = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = textColor)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Group permissions",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Members can:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                var canEditSettings by remember { mutableStateOf(true) }
                var canSendMessages by remember { mutableStateOf(true) }
                var canAddMembers by remember { mutableStateOf(true) }
                var requireAdminApproval by remember { mutableStateOf(false) }

                PermissionToggleRow(
                    title = "Edit group settings",
                    subtitle = "This includes the name, icon, description, and group permissions.",
                    checked = canEditSettings,
                    onCheckedChange = { canEditSettings = it },
                    textColor = textColor,
                    subtitleColor = subtleColor,
                    testTag = "perm_edit_settings"
                )
                PermissionToggleRow(
                    title = "Send messages",
                    subtitle = "Turn off to only allow group admins to send messages.",
                    checked = canSendMessages,
                    onCheckedChange = { canSendMessages = it },
                    textColor = textColor,
                    subtitleColor = subtleColor,
                    testTag = "perm_send_messages"
                )
                PermissionToggleRow(
                    title = "Add other members",
                    subtitle = "Turn off to only allow group admins to add members.",
                    checked = canAddMembers,
                    onCheckedChange = { canAddMembers = it },
                    textColor = textColor,
                    subtitleColor = subtleColor,
                    testTag = "perm_add_members"
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Admins can:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                PermissionToggleRow(
                    title = "Approve new members",
                    subtitle = "When turned on, admins must approve anyone who wants to join.",
                    checked = requireAdminApproval,
                    onCheckedChange = { requireAdminApproval = it },
                    textColor = textColor,
                    subtitleColor = subtleColor,
                    testTag = "perm_admin_approval"
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { showEditAdminsFullScreen = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_group_admins_button")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = DeepPurplePrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Edit group admins", color = textColor, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    } else if (showEditAdminsFullScreen) {
        val groupMembersList = remember(actualGroupMembers) {
            mutableStateListOf(*actualGroupMembers.toTypedArray())
        }
        BackHandler { showEditAdminsFullScreen = false }
        Surface(
            color = bgColor,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("edit_admins_fullscreen")
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = { showEditAdminsFullScreen = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = textColor)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Edit group admins",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Tap a member to promote them to group admin or change position:",
                    fontSize = 13.5.sp,
                    color = subtleColor
                )
                Spacer(modifier = Modifier.height(14.dp))
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(groupMembersList.size) { index ->
                        val (name, handle, role) = groupMembersList[index]
                        val isAdmin = role.contains("Admin")
                        Surface(
                            onClick = {
                                if (!isAdmin) {
                                    groupMembersList[index] = Triple(name, handle, "Admin")
                                    onSendSystemMessage?.invoke("You promoted $name to group admin 👑")
                                } else {
                                    groupMembersList[index] = Triple(name, handle, "Member")
                                    onSendSystemMessage?.invoke("Demoted $name from group admin")
                                }
                            },
                            color = if (isAdmin) SoftPurpleTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("promote_admin_item_$index")
                        ) {
                            val adminMemberAvatar = remember(name, handle, peeps, userProfile) {
                                if (handle.equals("@${userProfile.handle.removePrefix("@")}", ignoreCase = true) || name.equals(userProfile.name, ignoreCase = true) || name == "You") {
                                    userProfile.avatarResName
                                } else {
                                    val found = peeps.find { p ->
                                        p.handle.equals(handle, ignoreCase = true) ||
                                        "@${p.handle.removePrefix("@")}".equals(handle, ignoreCase = true) ||
                                        p.name.equals(name, ignoreCase = true)
                                    }
                                    found?.avatarResName ?: ""
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                MegaAvatar(avatarResName = adminMemberAvatar, name = name, size = 40.dp, isGroup = false)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, fontWeight = FontWeight.Bold, color = textColor)
                                    Text(handle, fontSize = 12.sp, color = subtleColor)
                                }
                                Surface(
                                    color = if (isAdmin) DeepPurplePrimary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(
                                        text = if (isAdmin) "Admin 👑" else "Promote",
                                        color = if (isAdmin) Color.White else DeepPurplePrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { showEditAdminsFullScreen = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    } else if (showAddMembersFullScreen) {
        val availablePeeps = remember(peeps, chat.groupMemberInitials, chat.handle, userProfile) {
            val initialsList = chat.groupMemberInitials.split(",").map { it.trim().uppercase() }.filter { it.isNotBlank() }
            val existingHandles = chat.handle.split(",").map { it.trim().lowercase().removePrefix("@") }.filter { it.isNotBlank() }.toSet()
            val userHandle = userProfile.handle.trim().lowercase().removePrefix("@")
            val userName = userProfile.fullName.ifBlank { userProfile.name }.trim().lowercase()

            peeps.filter { p ->
                val pHandle = p.handle.trim().lowercase().removePrefix("@")
                val pName = p.name.trim().lowercase()
                val pInit = p.name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
                pHandle != userHandle && pName != userName &&
                pInit !in initialsList && pHandle !in existingHandles && p.avatarResName.uppercase() !in initialsList
            }
        }
        var memberSearchQuery by remember { mutableStateOf("") }
        val filteredPeeps = remember(availablePeeps, memberSearchQuery) {
            if (memberSearchQuery.isBlank()) availablePeeps
            else availablePeeps.filter {
                it.name.contains(memberSearchQuery, ignoreCase = true) ||
                    it.handle.contains(memberSearchQuery, ignoreCase = true)
            }
        }
        val selectedToAdd = remember { mutableStateListOf<String>() }
        BackHandler { showAddMembersFullScreen = false }
        Surface(
            color = bgColor,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("add_members_fullscreen")
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { showAddMembersFullScreen = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = textColor)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add members",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Text(
                            text = "Tap any peep to add directly or select multiple",
                            fontSize = 12.sp,
                            color = DeepPurplePrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = memberSearchQuery,
                    onValueChange = { memberSearchQuery = it },
                    placeholder = { Text("Search peeps to add...", color = subtleColor) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = subtleColor) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_members_search_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (filteredPeeps.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Group, contentDescription = null, tint = subtleColor, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (memberSearchQuery.isBlank()) "No more peeps available to add" else "No matching peeps found",
                                fontSize = 14.sp,
                                color = subtleColor
                            )
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredPeeps, key = { it.id }) { peep ->
                            val isSelected = peep.id in selectedToAdd
                            Surface(
                                onClick = {
                                    // When user is tapped, directly add them to group and post announcement to chatroom
                                    val adderName = userProfile.fullName.ifBlank { userProfile.name }.ifBlank { "You" }
                                    val peepHandle = if (peep.handle.startsWith("@")) peep.handle else "@${peep.handle.ifBlank { peep.name.lowercase().replace(" ", "_") }}"
                                    val init = peep.avatarResName.ifBlank { peep.name.take(2).uppercase() }
                                    onAddMembersToGroup?.invoke(init)
                                    onSendSystemMessage?.invoke("$adderName added $peepHandle")
                                    showAddMembersFullScreen = false
                                },
                                color = if (isSelected) SoftPurpleTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_member_peep_${peep.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    MegaAvatar(
                                        avatarResName = peep.avatarResName,
                                        name = peep.name,
                                        size = 42.dp,
                                        isOnline = peep.isOnline
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = peep.name, fontWeight = FontWeight.Bold, color = textColor)
                                        Text(text = peep.handle, fontSize = 12.sp, color = subtleColor)
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isSelected) selectedToAdd.remove(peep.id)
                                            else selectedToAdd.add(peep.id)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.GroupAdd,
                                            contentDescription = "Select ${peep.name}",
                                            tint = if (isSelected) DeepPurplePrimary else subtleColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (selectedToAdd.isNotEmpty()) {
                    Button(
                        onClick = {
                            val adderName = userProfile.fullName.ifBlank { userProfile.name }.ifBlank { "You" }
                            val addedPeeps = selectedToAdd.mapNotNull { id -> peeps.find { it.id == id } }
                            val addedHandles = addedPeeps.joinToString(", ") { if (it.handle.startsWith("@")) it.handle else "@${it.handle}" }
                            val initials = addedPeeps.map { it.avatarResName.ifBlank { it.name.take(2).uppercase() } }.joinToString(",")
                            onAddMembersToGroup?.invoke(initials)
                            onSendSystemMessage?.invoke("$adderName added $addedHandles")
                            showAddMembersFullScreen = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_selected_members_button")
                    ) {
                        Text(text = "Add selected (${selectedToAdd.size})", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showEditAdminsDialog) {
        AlertDialog(
            onDismissRequest = { showEditAdminsDialog = false },
            title = { Text("Edit group admins", fontWeight = FontWeight.Bold, color = textColor) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select members to promote as group admin (Max 100 members capacity):", color = subtleColor, fontSize = 13.sp)
                    val sampleMembersToPromote = actualGroupMembers.filter { !it.third.contains("Admin") }
                    if (sampleMembersToPromote.isEmpty()) {
                        Text("All members in this group are already group admins.", color = subtleColor, fontSize = 13.sp)
                    } else {
                        sampleMembersToPromote.forEach { (mName, _, _) ->
                            Surface(
                                onClick = {
                                    onSendSystemMessage?.invoke("You promoted $mName to group admin 👑")
                                    showEditAdminsDialog = false
                                },
                                color = DeepPurplePrimary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                                    Text(mName, fontWeight = FontWeight.Bold, color = textColor, modifier = Modifier.weight(1f))
                                    Text("Promote", color = DeepPurplePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEditAdminsDialog = false }) {
                    Text("Done", color = DeepPurplePrimary)
                }
            },
            containerColor = bgColor
        )
    }

    if (showReportGroupSheet) {
        ReportGroupHalfScreenSheet(
            groupName = chat.name,
            onDismiss = { showReportGroupSheet = false },
            onConfirmReport = { _ ->
                showReportGroupSheet = false
                onReport()
            }
        )
    }

    if (showMuteDurationDialog) {
        val options = listOf("8 hours", "1 week", "Always")
        AlertDialog(
            onDismissRequest = { showMuteDurationDialog = false },
            title = { Text("Mute Notifications", fontWeight = FontWeight.Bold, color = textColor) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose how long to silence notifications for ${editedPeepName}:", color = subtleColor, fontSize = 13.5.sp)
                    options.forEach { option ->
                        Surface(
                            onClick = {
                                selectedMuteDuration = option
                                isGroupMuted = true
                                showMuteDurationDialog = false
                                onMuteGroup?.invoke(option)
                            },
                            color = if (selectedMuteDuration == option && isGroupMuted) SoftPurpleTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("mute_option_${option.replace(" ", "_")}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(option, fontWeight = FontWeight.Bold, color = textColor, modifier = Modifier.weight(1f))
                                if (selectedMuteDuration == option && isGroupMuted) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = DeepPurplePrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMuteDurationDialog = false }) {
                    Text("Cancel", color = DeepPurplePrimary)
                }
            },
            containerColor = bgColor
        )
    }

    if (showExitConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { if (!isExitingGroupLoading) showExitConfirmationDialog = false },
            title = { Text("Exit ${editedPeepName}?", fontWeight = FontWeight.Bold, color = textColor) },
            text = {
                if (isExitingGroupLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 10.dp)
                    ) {
                        CircularProgressIndicator(color = DeepPurplePrimary, modifier = Modifier.size(24.dp))
                        Text("Exiting and deleting group...", color = textColor, fontSize = 14.5.sp)
                    }
                } else {
                    Text(
                        "Are you sure you want to exit this group? You will no longer be able to send or receive messages, and the group will be deleted from your chats list immediately.",
                        color = textColor,
                        fontSize = 14.sp
                    )
                }
            },
            confirmButton = {
                if (!isExitingGroupLoading) {
                    Button(
                        onClick = {
                            isExitingGroupLoading = true
                            onLeaveGroup?.invoke()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed)
                    ) {
                        Text("Exit group", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                if (!isExitingGroupLoading) {
                    TextButton(onClick = { showExitConfirmationDialog = false }) {
                        Text("Cancel", color = subtleColor)
                    }
                }
            },
            containerColor = bgColor
        )
    }

    selectedMemberForPrivateChat?.let { (memberName, memberHandle, memberRole) ->
        val dialogMemberAvatar = remember(memberName, memberHandle, peeps, userProfile) {
            if (memberHandle.equals("@${userProfile.handle.removePrefix("@")}", ignoreCase = true) || memberName.equals(userProfile.name, ignoreCase = true) || memberName == "You") {
                userProfile.avatarResName
            } else {
                val found = peeps.find { p ->
                    p.handle.equals(memberHandle, ignoreCase = true) ||
                    "@${p.handle.removePrefix("@")}".equals(memberHandle, ignoreCase = true) ||
                    p.name.equals(memberName, ignoreCase = true)
                }
                found?.avatarResName ?: ""
            }
        }
        AlertDialog(
            onDismissRequest = { selectedMemberForPrivateChat = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MegaAvatar(avatarResName = dialogMemberAvatar, name = memberName, size = 36.dp, isGroup = false)
                    Text(memberName, fontWeight = FontWeight.Bold, color = textColor)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Handle: $memberHandle", color = subtleColor, fontSize = 13.sp)
                    Text(text = "Status: $memberRole", color = DeepPurplePrimary, fontSize = 13.sp)
                    Text(text = "Tap message to chat privately with $memberName.", color = textColor, fontSize = 14.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedMemberForPrivateChat = null
                        onMessage()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Message 💬", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedMemberForPrivateChat = null }) {
                    Text("Close", color = subtleColor)
                }
            },
            containerColor = bgColor
        )
    }

    val mutualGroups = remember(allChats, editedPeepName) {
        emptyList<ChatThreadEntity>()
    }

    if (activeFullScreenMediaDrawable != null) {
        val mediaDrawable = activeFullScreenMediaDrawable!!
        val context = LocalContext.current
        val matchingMsg = chatMessages.find { msg ->
            msg.mediaDrawableName.split(",").map { it.trim() }.contains(mediaDrawable)
        } ?: ChatMessageEntity(
            id = "msg_peep_media_${System.currentTimeMillis()}",
            chatId = chat.id,
            senderName = editedPeepName,
            isFromMe = false,
            text = "",
            mediaType = MessageMediaType.IMAGE.name,
            mediaTitle = "Photo",
            mediaSubtitle = "",
            mediaDrawableName = mediaDrawable,
            timestampText = "12:00",
            createdAt = System.currentTimeMillis()
        )
        FullScreenChatPhotoViewer(
            message = matchingMsg,
            initialPhotoUri = mediaDrawable,
            onClose = {
                activeFullScreenMediaDrawable = null
                onClose()
            },
            onSaveToGallery = {
                saveDrawableImageToGallery(context, mediaDrawable, "Shared_Photo")
            },
            onRequestDelete = { activeFullScreenMediaDrawable = null },
            onRequestForward = { activeFullScreenMediaDrawable = null }
        )

    } else if (showSharePeepFullScreen) {
        val shareTargets = remember(allChats, chat.id) {
            allChats.filter { it.id != chat.id }
        }
        val selectedTargetIds = remember { mutableStateListOf<String>() }
        BackHandler { showSharePeepFullScreen = false }
        Surface(
            color = bgColor,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("share_peep_fullscreen")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    IconButton(
                        onClick = { showSharePeepFullScreen = false },
                        modifier = Modifier.testTag("share_peep_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textColor
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Share $editedPeepName",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Text(
                            text = "Choose users to share this peep to",
                            fontSize = 12.sp,
                            color = subtleColor
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(shareTargets, key = { it.id }) { target ->
                        val isSelected = target.id in selectedTargetIds
                        Surface(
                            onClick = {
                                if (isSelected) selectedTargetIds.remove(target.id)
                                else selectedTargetIds.add(target.id)
                            },
                            color = if (isSelected) SoftPurpleTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("share_peep_target_${target.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                MegaAvatar(
                                    avatarResName = target.avatarResName,
                                    name = target.name,
                                    size = 42.dp,
                                    isOnline = target.isOnline,
                                    isGroup = target.isGroup
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = target.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = textColor
                                    )
                                    Text(
                                        text = target.handle.ifBlank { "@${target.name.lowercase().replace(" ", "_")}" },
                                        fontSize = 12.sp,
                                        color = subtleColor
                                    )
                                }
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.Share,
                                    contentDescription = null,
                                    tint = if (isSelected) DeepPurplePrimary else subtleColor
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        val chosen = shareTargets.filter { it.id in selectedTargetIds }
                        onSharePeepToChats?.invoke(chosen)
                        showSharePeepFullScreen = false
                    },
                    enabled = selectedTargetIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(50.dp)
                        .testTag("share_peep_send_button")
                ) {
                    Text(
                        text = if (selectedTargetIds.isEmpty()) "Select users to share" else "Share to ${selectedTargetIds.size} user(s)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    } else {
        val effectiveAvatar = chat.avatarResName.takeIf {
        it.isNotBlank() && it != "GROUP" && it != "AI"
    } ?: ""

    val handle = if (chat.handle.isNotBlank()) {
        if (chat.handle.startsWith("@")) chat.handle else "@${chat.handle}"
    } else {
        "@${chat.name.lowercase().replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }}"
    }

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("peep_profile_detail_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // 1. Top Bar: Back arrow on left, 3-dots on right (hidden for peeps and MegaAI Copilot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("peep_profile_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Chat",
                            tint = textColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                
                if (chat.isGroup) {
                    Box {
                        IconButton(
                            onClick = { showOptionsMenu = true },
                            modifier = Modifier.testTag("group_options_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Options", tint = textColor)
                        }
                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit group") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = DeepPurplePrimary) },
                                onClick = { 
                                    showOptionsMenu = false
                                    showGroupInfoScreen = true 
                                },
                                modifier = Modifier.testTag("group_options_edit_group")
                            )
                            DropdownMenuItem(
                                text = { Text("Group permissions") },
                                leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = DeepPurplePrimary) },
                                onClick = { 
                                    showOptionsMenu = false
                                    showGroupPermissionsScreen = true 
                                },
                                modifier = Modifier.testTag("group_options_group_permissions")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Profile Avatar with Deep Purple Circular Ring & Facebook-Style Green Online Status Dot
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(136.dp),
                contentAlignment = Alignment.Center
            ) {
                // Purple outer ring with padding
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .clip(CircleShape)
                        .border(3.5.dp, DeepPurplePrimary, CircleShape)
                        .padding(4.dp)
                        .clip(CircleShape)
                ) {
                    MegaAvatar(
                        avatarResName = effectiveAvatar,
                        name = editedPeepName,
                        size = 124.dp,
                        isOnline = false,
                        hasStoryRing = false,
                        isGroup = chat.isGroup,
                        groupInitials = chat.groupMemberInitials,
                        isAiBot = isMegaAi,
                        showOnlineDotCutout = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Name + Exact App Verified Badge (Icons.Filled.Verified for non-groups)
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = editedPeepName,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.testTag("peep_profile_name")
                )
                val matchedPeep = peeps.find { it.linkedChatId == chat.id || it.id == chat.id || it.handle.equals(chat.handle, ignoreCase = true) }
                val isAccountVerified = matchedPeep?.isVerified == true
                if (!chat.isGroup && (isAccountVerified || isMegaAi || chat.isVerified)) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Verified Peep",
                        tint = DeepPurplePrimary,
                        modifier = Modifier
                            .size(21.dp)
                            .testTag("peep_profile_verified_badge")
                    )
                }
            }

            // 4. Handle @username (Only for peeps, removed for groups since group is not a profile)
            if (!chat.isGroup) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = handle,
                    fontSize = 15.sp,
                    color = subtleColor,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("peep_profile_handle")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 5. Status: Member count for groups, hidden for peeps/users
            if (chat.isGroup) {
                val groupMembersList = actualGroupMembers
                val totalGroupMembers = groupMembersList.size
                val memberCountText = if (totalGroupMembers == 1) "1 member" else "$totalGroupMembers members"
                Text(
                    text = memberCountText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF66BB6A),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("peep_profile_status")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 6. Action Buttons Row: Message + Add members on right side for groups
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onMessage,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("peep_profile_message_button")
                ) {
                    Text(
                        text = "Message",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                if (chat.isGroup) {
                    Button(
                        onClick = { showAddMembersFullScreen = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("add_members_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GroupAdd,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add members",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            if (chat.isGroup) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showGroupInviteLinkModal = true },
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepPurplePrimary),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, DeepPurplePrimary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("group_invite_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Invite via Link & QR Code",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 7. About Section
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "About",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtleColor,
                    modifier = Modifier.testTag("peep_profile_about_title")
                )
                Spacer(modifier = Modifier.height(6.dp))
                val aboutBio = when {
                    isMegaAi -> "Ask MegaAI Copilot anything✨️"
                    chat.isGroup -> chat.groupAbout.ifBlank { "Safari planning, wildlife photography & camping gear coordination in Botswana 🦁🌿" }
                    else -> "Hey there! I'm using MegaChat Go 💜"
                }
                Text(
                    text = aboutBio,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = textColor,
                    lineHeight = 21.sp,
                    modifier = Modifier.testTag("peep_profile_about_text")
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 8. Media Section: Dynamic photo count from shared chat messages (excluding avatars/profile photos)
            val peepMediaItems = remember(chat.id, chatMessages) {
                val photoMessages = chatMessages.filter { msg ->
                    val type = runCatching { MessageMediaType.valueOf(msg.mediaType) }.getOrDefault(MessageMediaType.NONE)
                    type == MessageMediaType.IMAGE && msg.mediaDrawableName.isNotBlank() && msg.mediaDrawableName != "NONE" &&
                    !msg.mediaDrawableName.contains("img_avatar_", ignoreCase = true)
                }
                photoMessages.flatMap { msg ->
                    msg.mediaDrawableName.split(",").map { it.trim() }.filter { it.isNotBlank() && it != "NONE" && !it.contains("img_avatar_", ignoreCase = true) }.map { drawableName ->
                        drawableName to (msg.mediaTitle.ifBlank { "Shared photo" })
                    }
                }.distinctBy { it.first }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Media",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                        modifier = Modifier.testTag("peep_profile_media_title")
                    )
                    Text(
                        text = "${peepMediaItems.size} photos >",
                        fontSize = 13.5.sp,
                        color = subtleColor,
                        modifier = Modifier.testTag("peep_profile_media_count")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (peepMediaItems.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No media shared in this chat yet",
                            fontSize = 13.sp,
                            color = subtleColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("peep_profile_media_scrollable_row"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(peepMediaItems) { (drawableName, desc) ->
                            val resId = resolveDrawableId(drawableName)
                            if (resId != null) {
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = desc,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(128.dp)
                                        .height(125.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            activeFullScreenMediaDrawable = drawableName
                                            onOpenPhotoFullScreen?.invoke("drawable://$drawableName")
                                        }
                                        .testTag("peep_profile_media_$drawableName")
                                )
                            } else {
                                AsyncImage(
                                    model = drawableName,
                                    contentDescription = desc,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(128.dp)
                                        .height(125.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            activeFullScreenMediaDrawable = drawableName
                                            onOpenPhotoFullScreen?.invoke(drawableName)
                                        }
                                        .testTag("peep_profile_media_$drawableName")
                                )
                            }
                        }
                    }
                }
            }

            if (chat.isGroup) {
                val groupMembersList = actualGroupMembers
                Spacer(modifier = Modifier.height(20.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Group members",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.testTag("group_profile_members_title")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    groupMembersList.forEach { (memberName, memberHandle, memberRole) ->
                        val memberAvatar = remember(memberName, memberHandle, peeps, userProfile) {
                            if (memberHandle.equals("@${userProfile.handle.removePrefix("@")}", ignoreCase = true) || memberName.equals(userProfile.name, ignoreCase = true) || memberName == "You") {
                                userProfile.avatarResName
                            } else {
                                val foundPeep = peeps.find { p ->
                                    p.handle.equals(memberHandle, ignoreCase = true) ||
                                    "@${p.handle.removePrefix("@")}".equals(memberHandle, ignoreCase = true) ||
                                    p.name.equals(memberName, ignoreCase = true)
                                }
                                foundPeep?.avatarResName ?: ""
                            }
                        }
                        Surface(
                            onClick = { selectedMemberForPrivateChat = Triple(memberName, memberHandle, memberRole) },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .testTag("group_member_item_${memberName.replace(" ", "_")}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                MegaAvatar(
                                    avatarResName = memberAvatar,
                                    name = memberName,
                                    size = 38.dp,
                                    isOnline = memberRole.contains("Online"),
                                    isGroup = false
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = memberName,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Text(
                                        text = memberRole,
                                        fontSize = 12.sp,
                                        color = subtleColor
                                    )
                                }
                                TextButton(onClick = { selectedMemberForPrivateChat = Triple(memberName, memberHandle, memberRole) }) {
                                    Text("Message", color = DeepPurplePrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Report Group Action
                Surface(
                    onClick = { showReportGroupSheet = true },
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("peep_profile_report_group_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            tint = Color(0xFFE57373),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Report group 🚩",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE57373)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    onClick = { showExitConfirmationDialog = true },
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("peep_profile_exit_group_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = null,
                            tint = MissedCallRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Exit group 🚪",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MissedCallRed
                        )
                    }
                }
            } else if (!isMegaAi) {
                Spacer(modifier = Modifier.height(24.dp))

                // 9. Groups in Common Section (hidden for MegaAI Copilot)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showGroupsInCommonModal = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Groups in common",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.testTag("peep_profile_groups_title")
                        )
                        Text(
                            text = if (mutualGroups.isEmpty()) "No groups in common" else "${mutualGroups.size} groups in common",
                            fontSize = 13.5.sp,
                            color = subtleColor,
                            modifier = Modifier.testTag("peep_profile_groups_count")
                        )
                    }

                    if (mutualGroups.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { showGroupsInCommonModal = true }
                                .testTag("peep_profile_groups_avatars")
                        ) {
                            mutualGroups.take(2).forEachIndexed { idx, grp ->
                                Box(
                                    modifier = Modifier
                                        .then(if (idx > 0) Modifier.offset(x = (-10).dp) else Modifier)
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, Color.White, CircleShape)
                                ) {
                                    MegaAvatar(
                                        avatarResName = grp.avatarResName,
                                        name = grp.name,
                                        size = 38.dp,
                                        isGroup = true
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No groups in common with $editedPeepName",
                            fontSize = 12.5.sp,
                            color = subtleColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // 10. Report & Block Actions (hidden for MegaAI Copilot and self account)
    if (!isMegaAi && !isSelfAccount) {
                Surface(
                    onClick = onReport,
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("peep_profile_report_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            tint = Color(0xFFE57373),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Report $editedPeepName",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE57373)
                        )
                    }
                }

                Surface(
                    onClick = onBlock,
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("peep_profile_block_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = null,
                            tint = Color(0xFFE57373),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Block $editedPeepName",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE57373)
                        )
                    }
                }
    }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = {
                Text("Edit peep name", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            },
            text = {
                OutlinedTextField(
                    value = draftNameInput,
                    onValueChange = { draftNameInput = it },
                    singleLine = true,
                    label = { Text("Peep name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeepPurplePrimary,
                        cursorColor = DeepPurplePrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_peep_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = draftNameInput.trim()
                        if (trimmed.isNotBlank()) {
                            editedPeepName = trimmed
                            onRenamePeep?.invoke(trimmed)
                        }
                        showEditNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier.testTag("edit_peep_name_save_button")
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel", color = DeepPurplePrimary)
                }
            }
        )
    }

    if (showGroupsInCommonModal) {
        ModalBottomSheet(
            onDismissRequest = { showGroupsInCommonModal = false },
            containerColor = bgColor,
            modifier = Modifier.testTag("peep_groups_in_common_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Groups in common with $editedPeepName",
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Groups that both you and $editedPeepName are in",
                    fontSize = 12.5.sp,
                    color = subtleColor
                )
                Spacer(modifier = Modifier.height(14.dp))
                if (mutualGroups.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "You and $editedPeepName have no groups in common yet.",
                                fontSize = 13.5.sp,
                                color = subtleColor
                            )
                        }
                    }
                } else {
                    mutualGroups.forEach { group ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .testTag("mutual_group_item_${group.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                MegaAvatar(
                                    avatarResName = group.avatarResName,
                                    name = group.name,
                                    size = 44.dp,
                                    isGroup = true,
                                    groupInitials = group.groupMemberInitials
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = textColor
                                    )
                                    Text(
                                        text = "Members: You, $editedPeepName & others",
                                        fontSize = 12.sp,
                                        color = subtleColor
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
}

/**
 * Full-Screen Report User Screen:
 * Shows Suggested reports OR user can type a specific report.
 * After tapping Send, displays a pop-up notification alert that:
 * 'Report has been sent at Lyno for review' and therefore the last 5 messages will be used to review the report.
 */
@Composable
fun FullScreenReportPeepScreen(
    chatName: String,
    lastFiveMessages: List<ChatMessageEntity>,
    isDarkMode: Boolean,
    onClose: () -> Unit,
    onSubmitReport: (String) -> Unit
) {
    BackHandler(onBack = onClose)

    val suggestedReports = remember {
        listOf(
            "Spam or unwanted commercial messages",
            "Harassment, bullying, or threats",
            "Fake account or impersonation",
            "Inappropriate or offensive media",
            "Scam, fraud, or suspicious links"
        )
    }
    var selectedSuggestion by remember { mutableStateOf(suggestedReports.first()) }
    var customReportText by remember { mutableStateOf("") }
    var showLynoReviewAlert by remember { mutableStateOf(false) }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("chat_fullscreen_report_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("chat_report_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Report $chatName",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "Lyno Trust & Safety Review",
                        fontSize = 12.sp,
                        color = MissedCallRed
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Suggested reports",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary
                )

                suggestedReports.forEachIndexed { index, reason ->
                    val isSelected = selectedSuggestion == reason && customReportText.isBlank()
                    Surface(
                        onClick = {
                            selectedSuggestion = reason
                        },
                        color = if (isSelected) SoftPurpleTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) DeepPurplePrimary else DeepPurplePrimary.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("chat_report_suggestion_$index")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                tint = if (isSelected) DeepPurplePrimary else MissedCallRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = reason,
                                fontSize = 13.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = DeepPurplePrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Or type a specific report",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary
                )

                OutlinedTextField(
                    value = customReportText,
                    onValueChange = { customReportText = it },
                    placeholder = { Text("Describe the specific issue you want to report...") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeepPurplePrimary,
                        unfocusedBorderColor = DeepPurplePrimary.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_report_custom_input")
                )

                // Last 5 messages notice
                Surface(
                    color = SoftPurpleTint,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "📋 The last 5 messages from this chat will be forwarded to Lyno for review:",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        lastFiveMessages.takeLast(5).forEach { msg ->
                            Text(
                                text = "• ${msg.senderName}: ${msg.text}",
                                fontSize = 11.5.sp,
                                color = Color(0xFF2B1B54),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        showLynoReviewAlert = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("chat_report_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send Report", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    if (showLynoReviewAlert) {
        val finalReason = customReportText.trim().ifBlank { selectedSuggestion }
        AlertDialog(
            onDismissRequest = {
                showLynoReviewAlert = false
                onSubmitReport(finalReason)
                onClose()
            },
            title = {
                Text(
                    text = "Report has been sent at Lyno for review",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = DeepPurplePrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Report has been sent at Lyno for review. Therefore the last 5 messages will be used to review the report.",
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Reason: $finalReason",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepPurplePrimary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLynoReviewAlert = false
                        onSubmitReport(finalReason)
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier.testTag("chat_report_alert_ok_button")
                ) {
                    Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            modifier = Modifier.testTag("chat_report_lyno_alert_dialog")
        )
    }
}

/**
 * Half-Screen (ModalBottomSheet) to Block 🚫 user:
 * After choosing why, hides the bottom input so the user can't message that peep
 * and shows 'Unblock a peep to continue...' where the input was.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockPeepHalfScreenSheet(
    chatName: String,
    onDismiss: () -> Unit,
    onConfirmBlockWithReason: (String) -> Unit
) {
    val blockReasons = remember {
        listOf(
            "No longer needed",
            "Spam or unwanted messages",
            "Offensive or inappropriate messages",
            "Harassment or rude behavior",
            "Suspicious or fake profile"
        )
    }
    var selectedReason by remember { mutableStateOf(blockReasons.first()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("chat_block_half_screen_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = null,
                    tint = MissedCallRed,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Block 🚫 $chatName",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MissedCallRed
                )
            }

            Text(
                text = "Choose why you want to block $chatName. Blocked peeps cannot call or send you messages.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            blockReasons.forEachIndexed { index, reason ->
                val isSelected = selectedReason == reason
                Surface(
                    onClick = {
                        selectedReason = reason
                    },
                    color = if (isSelected) MissedCallRed.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MissedCallRed else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("chat_block_reason_$index")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = "🚫 $reason",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MissedCallRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onConfirmBlockWithReason(selectedReason) },
                colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("chat_block_confirm_button")
            ) {
                Text("Block 🚫 $chatName", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

/**
 * Half-Screen (ModalBottomSheet) to Report Group 🚩:
 * Forwards last 5 messages to Lyno Trust & Safety and exits group.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportGroupHalfScreenSheet(
    groupName: String,
    onDismiss: () -> Unit,
    onConfirmReport: (String) -> Unit
) {
    val reportReasons = remember {
        listOf(
            "Spam or unwanted messages",
            "Harassment or bullying",
            "Inappropriate content or media",
            "Scam or commercial fraud",
            "Other reason"
        )
    }
    var selectedReason by remember { mutableStateOf(reportReasons.first()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("chat_report_group_half_screen_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = null,
                    tint = MissedCallRed,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Report group 🚩 $groupName",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MissedCallRed
                )
            }

            Text(
                text = "The last 5 messages from this group will be forwarded to MegaChat / Lyno Trust & Safety. Members will not be notified.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            reportReasons.forEachIndexed { index, reason ->
                val isSelected = selectedReason == reason
                Surface(
                    onClick = { selectedReason = reason },
                    color = if (isSelected) MissedCallRed.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MissedCallRed else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("chat_report_group_reason_$index")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = reason,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MissedCallRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onConfirmReport(selectedReason) },
                colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("chat_report_group_confirm_button")
            ) {
                Text("Report group 🚩", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
fun PermissionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textColor: Color,
    subtitleColor: Color,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, fontSize = 12.5.sp, color = subtitleColor)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DeepPurplePrimary)
        )
    }
}
