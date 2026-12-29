package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.heightIn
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
import com.example.orbit.components.orbitLiveRingAnchor
import com.example.ui.components.ChatThemeScopeBottomSheet
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DataSaverOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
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
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.BookmarkBorder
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
import com.example.data.StoryEntity
import com.example.data.allMedia
import com.example.data.getChatMediaUrls
import com.example.data.isVideoUrlString
import com.example.ui.components.FullScreenMediaViewerModal
import com.example.ui.components.HoldSendFloatingMenuOverlay
import com.example.ui.components.ScheduleMessageBottomSheet
import com.example.ui.components.ViewableMediaItem
import com.example.ui.components.VideoPlayer
import com.example.ui.components.triggerStrongHoldSendHaptic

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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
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
import com.example.ui.components.megaStyledChatBubble
import com.example.ui.components.megaStyledCommentBubble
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
            "💘", "💝", "💟", "🔥", "✨", "🌟", "💫", "💥", "💯", "🎉", "🎊", "🎈", "🇧🇼", "", "💎", "🚀"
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
            "🌙", "⭐", "🎉", "🎊", "🎈", "🎁", "🎀", "", "🚀", "✈️", "🚗", "🏡", "📱", "💻", "⌚", "🔔"
        )
    )
}

internal val EMOJI_SEARCH_KEYWORDS: Map<String, String> = mapOf(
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
    selectedPhotos: List<GalleryPhotoOption> = emptyList(),
    reloadKey: Int = 0,
    onToggleSelectPhoto: (GalleryPhotoOption) -> Unit = {},
    onReorderPhotos: (List<GalleryPhotoOption>) -> Unit = {},
    onOpenPhotoEditor: (List<GalleryPhotoOption>) -> Unit,
    onDirectSendPhotos: (List<GalleryPhotoOption>) -> Unit = {},
    onBrowseDeviceGallery: () -> Unit = {},
    onBrowseDeviceVideos: () -> Unit = {},
    onLaunchCamera: () -> Unit = {},
    onOpenVideoEditor: (List<GalleryPhotoOption>) -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val devicePhotos = remember { mutableStateListOf<GalleryPhotoOption>() }
    LaunchedEffect(reloadKey) {
        val loaded = withContext(Dispatchers.IO) {
            val items = mutableListOf<GalleryPhotoOption>()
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
                    while (it.moveToNext() && items.size < 2000) {
                        val id = it.getLong(idCol)
                        val name = it.getString(nameCol) ?: "Gallery Photo"
                        val contentUri = android.content.ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            id
                        ).toString()
                        items.add(
                            GalleryPhotoOption(
                                id = "dev_$id",
                                drawableName = contentUri,
                                title = name,
                                defaultCaption = ""
                            )
                        )
                    }
                }
            } catch (_: Exception) {}
            items
        }
        devicePhotos.clear()
        devicePhotos.addAll(loaded)
    }

    // Only device gallery photos - zero mock photos
    val galleryPhotos = remember(devicePhotos.size) {
        devicePhotos.toList()
    }
    val gridState = rememberLazyGridState()
    var isExpandedManually by remember { mutableStateOf(false) }

    val isScrolledUp by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 8
        }
    }
    val isSheetExpanded = isExpandedManually || isScrolledUp

    val containerBg = if (isDarkMode) Color(0xFF1A0F30) else Color(0xFFF7F5FC)
    val sheetHeight = if (isSheetExpanded) 460.dp else 340.dp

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
                if (isDataSaverEnabled) {
                    Icon(
                        imageVector = Icons.Filled.DataSaverOn,
                        contentDescription = "Data Saver on",
                        tint = DeepPurplePrimary,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                            .size(15.dp)
                            .testTag("gallery_data_saver_icon")
                    )
                }
            }

            // WhatsApp Attachment Shortcut Buttons: ONLY Photos, Videos, and Camera
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                // Photos Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onBrowseDeviceGallery() }
                        .testTag("chat_attachment_photos_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF7C3AED)) // Purple
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = "Photos",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Photos",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkMode) Color.White else Color(0xFF1E1B4B)
                    )
                }

                // Videos Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onBrowseDeviceVideos() }
                        .testTag("chat_attachment_videos_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE53935)) // WhatsApp Red for Videos
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Videos",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Videos",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkMode) Color.White else Color(0xFF1E1B4B)
                    )
                }

                // Camera Button (Take photo & edit in real-time)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onLaunchCamera() }
                        .testTag("chat_attachment_camera_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEC4899)) // Pink
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Camera",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Camera",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkMode) Color.White else Color(0xFF1E1B4B)
                    )
                }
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
                        text = if (selectedPhotos.isEmpty()) "Photos" else "${selectedPhotos.size} selected",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkMode) Color.White else Color(0xFF1A1446)
                    )
                }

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
                                onToggleSelectPhoto(photo)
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

                        // Selection badge at top-right (checkmark only, no #1 #2 numbering)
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
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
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
                                                        val list = selectedPhotos.toMutableList()
                                                        val prev = list[idx - 1]
                                                        list[idx - 1] = list[idx]
                                                        list[idx] = prev
                                                        onReorderPhotos(list)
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
                                        if (idx < selectedPhotos.lastIndex) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Move photo right",
                                                tint = DeepPurplePrimary,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable {
                                                        val list = selectedPhotos.toMutableList()
                                                        val next = list[idx + 1]
                                                        list[idx + 1] = list[idx]
                                                        list[idx] = next
                                                        onReorderPhotos(list)
                                                    }
                                                    .testTag("chat_gallery_move_right_$idx")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom bar with Edit button only (Sending is handled exclusively by the single bottom send icon along the input bar)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit selected photos",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Edit",
                                    color = DeepPurplePrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveTargetAspectRatio(cropMode: String): Float? = when (cropMode) {
    "1:1" -> 1f
    "4:3" -> 4f / 3f
    "3:4" -> 3f / 4f
    "16:9" -> 16f / 9f
    else -> null
}

private fun resolveEditorFilterMatrixArray(filterIndex: Int): FloatArray? = when (filterIndex) {
    1 -> floatArrayOf( // Bright
        1.12f, 0f, 0f, 0f, 22f,
        0f, 1.12f, 0f, 0f, 22f,
        0f, 0f, 1.12f, 0f, 22f,
        0f, 0f, 0f, 1f, 0f
    )
    2 -> floatArrayOf( // Warm
        1.12f, 0f, 0f, 0f, 14f,
        0f, 1.02f, 0f, 0f, 6f,
        0f, 0f, 0.88f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
    3 -> floatArrayOf( // Cool
        0.90f, 0f, 0f, 0f, 0f,
        0f, 1.00f, 0f, 0f, 6f,
        0f, 0f, 1.16f, 0f, 16f,
        0f, 0f, 0f, 1f, 0f
    )
    else -> null
}

private fun resolveComposePreviewColorFilter(filterIndex: Int): ColorFilter? = when (filterIndex) {
    1, 2, 3 -> resolveEditorFilterMatrixArray(filterIndex)?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
    4 -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    5 -> ColorFilter.tint(Color(0x557C3AED), androidx.compose.ui.graphics.BlendMode.SrcAtop)
    else -> null
}

fun applyEditsAndExportBitmap(
    context: Context,
    photo: GalleryPhotoOption,
    rotation: Float,
    filterIndex: Int,
    overlayText: String,
    hasDoodle: Boolean,
    cropMode: String = "Original"
): GalleryPhotoOption {
    val srcUriStr = photo.drawableName
    if (srcUriStr.isBlank()) return photo

    val maxDim = 1440
    val originalBitmap: Bitmap? = runCatching {
        val resolver = context.contentResolver
        fun calculateInSampleSize(options: BitmapFactory.Options): Int {
            val height = options.outHeight
            val width = options.outWidth
            var inSampleSize = 1
            if (height > maxDim || width > maxDim) {
                val halfHeight = height / 2
                val halfWidth = width / 2
                while ((halfHeight / inSampleSize) >= maxDim && (halfWidth / inSampleSize) >= maxDim) {
                    inSampleSize *= 2
                }
            }
            return inSampleSize.coerceAtLeast(1)
        }
        when {
            srcUriStr.startsWith("content://") || srcUriStr.startsWith("file://") -> {
                val uri = Uri.parse(srcUriStr)
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(boundsOpts)
                }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            }
            srcUriStr.startsWith("/") -> {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(srcUriStr, boundsOpts)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(boundsOpts)
                }
                BitmapFactory.decodeFile(srcUriStr, decodeOpts)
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

    // 2b. Crop center to selected aspect ratio if requested
    val targetRatio = resolveTargetAspectRatio(cropMode)
    val croppedBitmap = if (targetRatio != null && rotatedBitmap.width > 0 && rotatedBitmap.height > 0) {
        val srcW = rotatedBitmap.width
        val srcH = rotatedBitmap.height
        val srcRatio = srcW.toFloat() / srcH.toFloat()
        val cropW: Int
        val cropH: Int
        if (srcRatio > targetRatio) {
            cropH = srcH
            cropW = (srcH * targetRatio).toInt().coerceIn(1, srcW)
        } else {
            cropW = srcW
            cropH = (srcW / targetRatio).toInt().coerceIn(1, srcH)
        }
        val offsetX = ((srcW - cropW) / 2).coerceAtLeast(0)
        val offsetY = ((srcH - cropH) / 2).coerceAtLeast(0)
        Bitmap.createBitmap(rotatedBitmap, offsetX, offsetY, cropW, cropH)
    } else {
        rotatedBitmap
    }

    // 3. Create mutable canvas bitmap
    val resultBitmap = Bitmap.createBitmap(croppedBitmap.width, croppedBitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(resultBitmap)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)

    // Apply color filter
    when (filterIndex) {
        1, 2, 3 -> {
            resolveEditorFilterMatrixArray(filterIndex)?.let { matrixArr ->
                paint.colorFilter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix(matrixArr))
            }
        }
        4 -> { // B&W
            val cm = android.graphics.ColorMatrix().apply { setSaturation(0f) }
            paint.colorFilter = android.graphics.ColorMatrixColorFilter(cm)
        }
        5 -> { // Purple Glow
            paint.colorFilter = android.graphics.PorterDuffColorFilter(0x447C3AED.toInt(), android.graphics.PorterDuff.Mode.SRC_ATOP)
        }
    }
    canvas.drawBitmap(croppedBitmap, 0f, 0f, paint)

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
 * Full-Screen Telegram-Style Media Photo Edit Screen:
 * - Shows selected gallery/camera media with full preview + live crop grid + live filter + text + doodle
 * - Bottom Telegram-style labeled edit dock (Crop, Filters, Text, Draw)
 * - Multi-photo thumbnail carousel with per-item delete & reorder
 * - Caption input bar sits flush atop the keyboard (single outer imePadding)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatPhotoEditorScreen(
    initialPhotos: List<GalleryPhotoOption>,
    isDataSaverEnabled: Boolean,
    initialCaption: String = "",
    themeButtonColor: Color = DeepPurplePrimary,
    isDarkMode: Boolean = true,
    onDismiss: () -> Unit,
    onSendEditedPhotos: (List<Pair<GalleryPhotoOption, String>>) -> Unit,
    onSendViewOncePhotos: ((List<Pair<GalleryPhotoOption, String>>) -> Unit)? = null,
    onSchedulePhotos: ((List<Pair<GalleryPhotoOption, String>>, String) -> Unit)? = null
) {
    val context = LocalContext.current
    val editorScope = rememberCoroutineScope()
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
    var cropModesByPhoto by remember { mutableStateOf(mapOf<String, String>()) }
    var filtersByPhoto by remember { mutableStateOf(mapOf<String, Int>()) }
    var overlayTextByPhoto by remember { mutableStateOf(mapOf<String, String>()) }
    var doodleEnabledByPhoto by remember { mutableStateOf(mapOf<String, Boolean>()) }
    var captionsByPhoto by remember {
        mutableStateOf<Map<String, String>>(
            if (initialCaption.isNotBlank() && initialPhotos.isNotEmpty()) {
                mapOf(initialPhotos.first().id to initialCaption)
            } else {
                emptyMap()
            }
        )
    }
    var showOverlayTextInput by remember { mutableStateOf(false) }
    var activeToolPanel by remember { mutableStateOf<String?>(null) }

    val filterNames = listOf("Original", "Bright", "Warm", "Cool", "B&W", "Purple Glow")
    val cropModes = listOf("Original", "1:1", "4:3", "3:4", "16:9")
    val currentFilter = filtersByPhoto[currentPhoto.id] ?: 0
    val currentRotation = rotationsByPhoto[currentPhoto.id] ?: 0f
    val currentCropMode = cropModesByPhoto[currentPhoto.id] ?: "Original"
    val currentOverlayText = overlayTextByPhoto[currentPhoto.id].orEmpty()
    val currentDoodle = doodleEnabledByPhoto[currentPhoto.id] ?: false
    val currentCaption = captionsByPhoto[currentPhoto.id].orEmpty()
    val hasAnyEditOnCurrent = currentFilter > 0 || currentRotation != 0f || currentCropMode != "Original" || currentOverlayText.isNotBlank() || currentDoodle
    var hasSentPhotos by remember { mutableStateOf(false) }
    var showHoldSendMenu by remember { mutableStateOf(false) }
    var showScheduleBottomSheet by remember { mutableStateOf(false) }
    val supportsHoldSendMenu = onSendViewOncePhotos != null || onSchedulePhotos != null

    fun processAndDeliverPhotos(deliver: (List<Pair<GalleryPhotoOption, String>>) -> Unit) {
        if (hasSentPhotos) return
        hasSentPhotos = true
        val snapshot = orderedPhotos.toList()
        val needsBitmapProcessing = snapshot.any { photo ->
            (rotationsByPhoto[photo.id] ?: 0f) != 0f ||
                (filtersByPhoto[photo.id] ?: 0) != 0 ||
                overlayTextByPhoto[photo.id].orEmpty().isNotBlank() ||
                (doodleEnabledByPhoto[photo.id] ?: false) ||
                (cropModesByPhoto[photo.id] ?: "Original") != "Original"
        }
        if (!needsBitmapProcessing) {
            val finalPairs = snapshot.map { photo ->
                photo to captionsByPhoto[photo.id]?.trim().orEmpty()
            }
            deliver(finalPairs)
        } else {
            editorScope.launch {
                val finalPairs = withContext(Dispatchers.IO) {
                    snapshot.map { photo ->
                        val rot = rotationsByPhoto[photo.id] ?: 0f
                        val cropMode = cropModesByPhoto[photo.id] ?: "Original"
                        val filter = filtersByPhoto[photo.id] ?: 0
                        val overlay = overlayTextByPhoto[photo.id].orEmpty()
                        val doodle = doodleEnabledByPhoto[photo.id] ?: false
                        val processedPhoto = if (rot != 0f || filter != 0 || overlay.isNotBlank() || doodle || cropMode != "Original") {
                            applyEditsAndExportBitmap(context, photo, rot, filter, overlay, doodle, cropMode)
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
                }
                deliver(finalPairs)
            }
        }
    }

    val focusManager = LocalFocusManager.current
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var sendButtonBoundsInWindow by remember { mutableStateOf<Rect?>(null) }

    Surface(
        color = Color(0xFF0A0614),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .testTag("chat_photo_editor_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootOriginInWindow = it.positionInWindow() }
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Telegram-style Top Bar: Close + Counter/Reset + Delete
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .testTag("chat_photo_editor_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Photo Editor",
                        tint = Color.White
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (orderedPhotos.size > 1) "${safeIndex + 1} of ${orderedPhotos.size}" else "Edit Media",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            )
                            if (isDataSaverEnabled) {
                                Icon(
                                    imageVector = Icons.Filled.DataSaverOn,
                                    contentDescription = "Data Saver on",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .testTag("photo_editor_data_saver_icon")
                                )
                            }
                        }
                    }

                    if (hasAnyEditOnCurrent) {
                        Surface(
                            onClick = {
                                rotationsByPhoto = rotationsByPhoto - currentPhoto.id
                                cropModesByPhoto = cropModesByPhoto - currentPhoto.id
                                filtersByPhoto = filtersByPhoto - currentPhoto.id
                                overlayTextByPhoto = overlayTextByPhoto - currentPhoto.id
                                doodleEnabledByPhoto = doodleEnabledByPhoto - currentPhoto.id
                            },
                            color = DeepPurplePrimary.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LightPurpleAccent.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Reset",
                                color = LightPurpleAccent,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        if (safeIndex in orderedPhotos.indices) {
                            orderedPhotos.removeAt(safeIndex)
                            if (orderedPhotos.isEmpty()) {
                                onDismiss()
                            } else {
                                activeIndex = safeIndex.coerceIn(0, orderedPhotos.lastIndex)
                            }
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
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

            // Optional Text Sticker Input (Telegram style pill)
            AnimatedVisibility(visible = showOverlayTextInput) {
                OutlinedTextField(
                    value = currentOverlayText,
                    onValueChange = {
                        overlayTextByPhoto = overlayTextByPhoto + (currentPhoto.id to it)
                    },
                    placeholder = { Text("Type text sticker on photo...", color = Color.White.copy(alpha = 0.65f)) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showOverlayTextInput = false }) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Done text sticker",
                                tint = LightPurpleAccent
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = LightPurpleAccent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                        focusedContainerColor = Color(0xFF1A112D),
                        unfocusedContainerColor = Color(0xFF1A112D)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("chat_photo_editor_overlay_text_input")
                )
            }

            // Main Interactive Photo Preview Canvas (bounded cleanly inside BoxWithConstraints so Crop never overflows)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black)
                    .border(
                        width = if (currentDoodle) 2.5.dp else 1.dp,
                        color = if (currentDoodle) LightPurpleAccent else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                val isExternal = currentPhoto.drawableName.startsWith("content://") ||
                    currentPhoto.drawableName.startsWith("file://") ||
                    currentPhoto.drawableName.startsWith("http://") ||
                    currentPhoto.drawableName.startsWith("https://") ||
                    currentPhoto.drawableName.contains("/")
                val resId = resolveDrawableId(currentPhoto.drawableName)
                val colorFilter = resolveComposePreviewColorFilter(currentFilter)
                val targetCropRatio = resolveTargetAspectRatio(currentCropMode)
                val showCropOverlay = activeToolPanel == "crop" || currentCropMode != "Original"

                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (showCropOverlay) 8.dp else 0.dp)
                ) {
                    val cropBoxModifier = if (targetCropRatio != null && maxHeight > 0.dp && maxWidth > 0.dp) {
                        val availRatio = maxWidth / maxHeight
                        val (frameW, frameH) = if (availRatio > targetCropRatio) {
                            (maxHeight * targetCropRatio) to maxHeight
                        } else {
                            maxWidth to (maxWidth / targetCropRatio)
                        }
                        Modifier
                            .width(frameW)
                            .height(frameH)
                            .clip(RoundedCornerShape(8.dp))
                    } else {
                        Modifier.fillMaxSize()
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = cropBoxModifier
                    ) {
                        if (isExternal || resId == null) {
                            AsyncImage(
                                model = currentPhoto.drawableName,
                                contentDescription = currentPhoto.title,
                                contentScale = if (targetCropRatio != null) ContentScale.Crop else ContentScale.Fit,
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
                                contentScale = if (targetCropRatio != null) ContentScale.Crop else ContentScale.Fit,
                                colorFilter = colorFilter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .rotate(currentRotation)
                                    .testTag("chat_photo_editor_preview_image")
                            )
                        }

                        // Live purple doodle stroke preview matching bitmap export
                        if (currentDoodle) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val path = Path().apply {
                                    moveTo(size.width * 0.15f, size.height * 0.85f)
                                    quadraticTo(
                                        size.width * 0.5f,
                                        size.height * 0.80f,
                                        size.width * 0.85f,
                                        size.height * 0.88f
                                    )
                                }
                                drawPath(
                                    path = path,
                                    color = LightPurpleAccent,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }

                        // Telegram-style Rule-of-Thirds Crop Grid & Corner Brackets
                        if (showCropOverlay) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val gridColor = Color.White.copy(alpha = 0.42f)
                                val borderStroke = 1.5.dp.toPx()
                                val gridStroke = 1.dp.toPx()
                                val cornerLen = minOf(w, h) * 0.08f
                                val cornerStroke = 3.dp.toPx()

                                drawRect(
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = Stroke(width = borderStroke)
                                )
                                // 3x3 grid lines
                                drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), gridStroke)
                                drawLine(gridColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), gridStroke)
                                drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), gridStroke)
                                drawLine(gridColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), gridStroke)

                                // Top-Left corner bracket
                                drawLine(Color.White, Offset(0f, 0f), Offset(cornerLen, 0f), cornerStroke)
                                drawLine(Color.White, Offset(0f, 0f), Offset(0f, cornerLen), cornerStroke)
                                // Top-Right corner bracket
                                drawLine(Color.White, Offset(w - cornerLen, 0f), Offset(w, 0f), cornerStroke)
                                drawLine(Color.White, Offset(w, 0f), Offset(w, cornerLen), cornerStroke)
                                // Bottom-Left corner bracket
                                drawLine(Color.White, Offset(0f, h), Offset(cornerLen, h), cornerStroke)
                                drawLine(Color.White, Offset(0f, h - cornerLen), Offset(0f, h), cornerStroke)
                                // Bottom-Right corner bracket
                                drawLine(Color.White, Offset(w - cornerLen, h), Offset(w, h), cornerStroke)
                                drawLine(Color.White, Offset(w, h - cornerLen), Offset(w, h), cornerStroke)
                            }
                        }
                    }
                }

                // Active Filter & Crop Badge
                val activeBadges = buildList {
                    if (currentFilter > 0) add("✨ ${filterNames[currentFilter]}")
                    if (currentCropMode != "Original") add("✂️ $currentCropMode")
                    if (currentRotation != 0f) add("↻ ${currentRotation.toInt()}°")
                    if (currentDoodle) add("🖌️ Doodle")
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (activeBadges.isEmpty()) "✨ Original" else activeBadges.joinToString(" • "),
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

            // Multi-Photo Reorder & Selection Strip (shows delete 'X' on each item)
            if (orderedPhotos.size > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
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
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.78f))
                                        .clickable {
                                            orderedPhotos.removeAt(idx)
                                            if (orderedPhotos.isEmpty()) {
                                                onDismiss()
                                            } else {
                                                activeIndex = activeIndex.coerceIn(0, orderedPhotos.lastIndex)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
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

            // Telegram-style Crop Panel (Aspect Ratios + Rotate 90°)
            AnimatedVisibility(visible = activeToolPanel == "crop") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                        .testTag("chat_photo_editor_crop_panel")
                ) {
                    Surface(
                        onClick = {
                            val nextRot = (currentRotation + 90f) % 360f
                            rotationsByPhoto = rotationsByPhoto + (currentPhoto.id to nextRot)
                        },
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, LightPurpleAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("chat_photo_editor_rotate_90_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CropRotate,
                                contentDescription = "Rotate 90 degrees",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Rotate",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    cropModes.forEach { mode ->
                        val isSelected = currentCropMode == mode
                        Surface(
                            onClick = {
                                cropModesByPhoto = cropModesByPhoto + (currentPhoto.id to mode)
                            },
                            color = if (isSelected) DeepPurplePrimary else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) LightPurpleAccent else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.testTag("chat_photo_editor_crop_mode_$mode")
                        ) {
                            Text(
                                text = mode,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Telegram-style Horizontal Filter Strip (with live filtered previews)
            AnimatedVisibility(visible = activeToolPanel == "filter") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("chat_photo_editor_filter_strip")
                ) {
                    itemsIndexed(filterNames) { idx, name ->
                        val isSelected = idx == currentFilter
                        val chipColorFilter = resolveComposePreviewColorFilter(idx)
                        val isThumbExt = currentPhoto.drawableName.startsWith("content://") ||
                            currentPhoto.drawableName.startsWith("file://") ||
                            currentPhoto.drawableName.startsWith("http://") ||
                            currentPhoto.drawableName.startsWith("https://") ||
                            currentPhoto.drawableName.contains("/")
                        val thumbRes = resolveDrawableId(currentPhoto.drawableName)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    filtersByPhoto = filtersByPhoto + (currentPhoto.id to idx)
                                }
                                .testTag("chat_photo_editor_filter_chip_$idx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) LightPurpleAccent else Color.White.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                            ) {
                                if (isThumbExt || thumbRes == null) {
                                    AsyncImage(
                                        model = currentPhoto.drawableName,
                                        contentDescription = name,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = chipColorFilter,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = thumbRes),
                                        contentDescription = name,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = chipColorFilter,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = name,
                                color = if (isSelected) LightPurpleAccent else Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Telegram-style Labeled Bottom Tool Bar (Crop, Filters, Text, Draw) right above caption bar
            Surface(
                color = Color(0xFF160E29),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    val cropHighlighted = activeToolPanel == "crop" || currentCropMode != "Original" || currentRotation != 0f
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (cropHighlighted) DeepPurplePrimary else Color.Transparent)
                            .clickable {
                                activeToolPanel = if (activeToolPanel == "crop") null else "crop"
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("chat_photo_editor_crop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CropRotate,
                            contentDescription = "Crop",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Crop",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (cropHighlighted) FontWeight.Bold else FontWeight.Medium
                        )
                    }

                    val filterHighlighted = activeToolPanel == "filter" || currentFilter > 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (filterHighlighted) DeepPurplePrimary else Color.Transparent)
                            .clickable {
                                activeToolPanel = if (activeToolPanel == "filter") null else "filter"
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("chat_photo_editor_filter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = "Filters",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Filters",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (filterHighlighted) FontWeight.Bold else FontWeight.Medium
                        )
                    }

                    val textHighlighted = showOverlayTextInput || currentOverlayText.isNotBlank()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (textHighlighted) DeepPurplePrimary else Color.Transparent)
                            .clickable { showOverlayTextInput = !showOverlayTextInput }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("chat_photo_editor_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TextFields,
                            contentDescription = "Text",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Text",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (textHighlighted) FontWeight.Bold else FontWeight.Medium
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (currentDoodle) DeepPurplePrimary else Color.Transparent)
                            .clickable {
                                doodleEnabledByPhoto = doodleEnabledByPhoto + (currentPhoto.id to !currentDoodle)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("chat_photo_editor_draw_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Brush,
                            contentDescription = "Draw",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Draw",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (currentDoodle) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Telegram-style Caption Input Pill + Send FAB (sits flush atop keyboard via outer Surface .imePadding())
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp)
                    .testTag("chat_photo_editor_input_bar")
            ) {
                Surface(
                    color = Color(0xFF1F1438),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp, max = 96.dp)
                        .border(1.dp, DeepPurplePrimary.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (currentCaption.isEmpty()) {
                            Text(
                                text = "Add a caption...",
                                color = Color(0xFFA79BC2),
                                fontSize = 14.5.sp
                            )
                        }
                        BasicTextField(
                            value = currentCaption,
                            onValueChange = {
                                captionsByPhoto = captionsByPhoto + (currentPhoto.id to it)
                            },
                            singleLine = false,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            ),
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

                Box(
                    modifier = Modifier.onGloballyPositioned {
                        sendButtonBoundsInWindow = it.boundsInWindow()
                    }
                ) {
                    Surface(
                        color = themeButtonColor,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                enabled = !hasSentPhotos,
                                onClick = { processAndDeliverPhotos(onSendEditedPhotos) },
                                onLongClick = if (supportsHoldSendMenu) {
                                    {
                                        if (!hasSentPhotos) {
                                            triggerStrongHoldSendHaptic(context)
                                            showHoldSendMenu = true
                                        }
                                    }
                                } else null
                            )
                            .testTag("chat_photo_editor_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (hasSentPhotos) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send Edited Photos",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HoldSendFloatingMenuOverlay(
            visible = showHoldSendMenu && supportsHoldSendMenu,
            anchorBoundsInWindow = sendButtonBoundsInWindow,
            rootOriginInWindow = rootOriginInWindow,
            isDarkMode = isDarkMode,
            accentColor = themeButtonColor,
            onDismiss = { showHoldSendMenu = false },
            onSelectViewOnce = {
                onSendViewOncePhotos?.let { cb ->
                    processAndDeliverPhotos(cb)
                }
            },
            onSelectSchedule = {
                focusManager.clearFocus(force = true)
                showScheduleBottomSheet = true
            }
        )
        }

        ScheduleMessageBottomSheet(
            visible = showScheduleBottomSheet && supportsHoldSendMenu,
            isDarkMode = isDarkMode,
            themeButtonColor = themeButtonColor,
            onDismiss = { showScheduleBottomSheet = false },
            onConfirmSchedule = { scheduledIso, _ ->
                showScheduleBottomSheet = false
                onSchedulePhotos?.let { cb ->
                    processAndDeliverPhotos { pairs ->
                        cb(pairs, scheduledIso)
                    }
                }
            }
        )
    }
}

/**
 * Telegram-Style Video Editor & Preview Screen before sending:
 * - Shows video in VideoPlayer so user can play & test it before sending
 * - Multi-video strip with per-item delete if multiple videos are selected
 * - Caption input field docked cleanly atop the keyboard with Purple send FAB
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatVideoEditorScreen(
    initialVideos: List<GalleryPhotoOption>,
    isDataSaverEnabled: Boolean,
    initialCaption: String = "",
    themeButtonColor: Color = DeepPurplePrimary,
    isDarkMode: Boolean = true,
    onDismiss: () -> Unit,
    onSendEditedVideos: (List<Pair<GalleryPhotoOption, String>>) -> Unit,
    onSendViewOnceVideos: ((List<Pair<GalleryPhotoOption, String>>) -> Unit)? = null,
    onScheduleVideos: ((List<Pair<GalleryPhotoOption, String>>, String) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current

    val orderedVideos = remember(initialVideos) {
        mutableStateListOf<GalleryPhotoOption>().apply { addAll(initialVideos) }
    }
    var activeIndex by remember { mutableIntStateOf(0) }
    val safeIndex = activeIndex.coerceIn(0, (orderedVideos.size - 1).coerceAtLeast(0))
    val currentVideo = orderedVideos.getOrNull(safeIndex)
        ?: orderedVideos.firstOrNull()
        ?: GalleryPhotoOption(id = "none", drawableName = "", title = "Video", defaultCaption = "")

    var captionsByVideo by remember {
        mutableStateOf<Map<String, String>>(
            if (initialCaption.isNotBlank() && initialVideos.isNotEmpty()) {
                mapOf(initialVideos.first().id to initialCaption)
            } else {
                emptyMap()
            }
        )
    }
    val currentCaption = captionsByVideo[currentVideo.id].orEmpty()
    var hasSentVideos by remember { mutableStateOf(false) }
    var showHoldSendMenu by remember { mutableStateOf(false) }
    var showScheduleBottomSheet by remember { mutableStateOf(false) }
    val supportsHoldSendMenu = onSendViewOnceVideos != null || onScheduleVideos != null
    val focusManager = LocalFocusManager.current
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var sendButtonBoundsInWindow by remember { mutableStateOf<Rect?>(null) }

    Surface(
        color = Color(0xFF0A0614),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .testTag("chat_video_editor_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootOriginInWindow = it.positionInWindow() }
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Toolbar: Close button & Video indicator & Delete
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .testTag("chat_video_editor_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Video Editor",
                        tint = Color.White
                    )
                }

                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = Color(0xFFE53935),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (orderedVideos.size > 1) "Video ${safeIndex + 1} of ${orderedVideos.size}" else "Edit Video",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                        if (isDataSaverEnabled) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.DataSaverOn,
                                contentDescription = "Data Saver on",
                                tint = DeepPurplePrimary,
                                modifier = Modifier
                                    .size(15.dp)
                                    .testTag("video_editor_data_saver_icon")
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        if (safeIndex in orderedVideos.indices) {
                            orderedVideos.removeAt(safeIndex)
                            if (orderedVideos.isEmpty()) {
                                onDismiss()
                            } else {
                                activeIndex = safeIndex.coerceIn(0, orderedVideos.lastIndex)
                            }
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .testTag("chat_video_editor_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete Video",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Center Video Player: User plays & tests video before sending
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black)
            ) {
                VideoPlayer(
                    videoUrl = currentVideo.drawableName,
                    thumbnailUrl = null,
                    autoPlay = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Multi-Video Thumbnail Row
            if (orderedVideos.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    itemsIndexed(orderedVideos, key = { _, it -> it.id }) { index, _ ->
                        val isSelected = index == safeIndex
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) LightPurpleAccent else Color.White.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { activeIndex = index }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.78f))
                                    .clickable {
                                        orderedVideos.removeAt(index)
                                        if (orderedVideos.isEmpty()) {
                                            onDismiss()
                                        } else {
                                            activeIndex = activeIndex.coerceIn(0, orderedVideos.lastIndex)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove video",
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Caption Input Bar (sits flush atop keyboard via outer Surface .imePadding())
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp)
                    .testTag("chat_video_editor_input_bar")
            ) {
                Surface(
                    color = Color(0xFF1F1438),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp, max = 96.dp)
                        .border(1.dp, DeepPurplePrimary.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (currentCaption.isEmpty()) {
                            Text(
                                text = "Add a caption...",
                                color = Color(0xFFA79BC2),
                                fontSize = 14.5.sp
                            )
                        }
                        BasicTextField(
                            value = currentCaption,
                            onValueChange = { text ->
                                captionsByVideo = captionsByVideo + (currentVideo.id to text)
                            },
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 14.5.sp
                            ),
                            cursorBrush = SolidColor(LightPurpleAccent),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            ),
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_video_editor_caption_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier.onGloballyPositioned {
                        sendButtonBoundsInWindow = it.boundsInWindow()
                    }
                ) {
                    Surface(
                        color = themeButtonColor,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                enabled = !hasSentVideos,
                                onClick = {
                                    if (!hasSentVideos) {
                                        hasSentVideos = true
                                        val finalPairs = orderedVideos.toList().map { vid ->
                                            vid to captionsByVideo[vid.id].orEmpty().trim()
                                        }
                                        onSendEditedVideos(finalPairs)
                                    }
                                },
                                onLongClick = if (supportsHoldSendMenu) {
                                    {
                                        if (!hasSentVideos) {
                                            triggerStrongHoldSendHaptic(context)
                                            showHoldSendMenu = true
                                        }
                                    }
                                } else null
                            )
                            .testTag("chat_video_editor_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send Video",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }

        HoldSendFloatingMenuOverlay(
            visible = showHoldSendMenu && supportsHoldSendMenu,
            anchorBoundsInWindow = sendButtonBoundsInWindow,
            rootOriginInWindow = rootOriginInWindow,
            isDarkMode = isDarkMode,
            accentColor = themeButtonColor,
            onDismiss = { showHoldSendMenu = false },
            onSelectViewOnce = {
                if (!hasSentVideos) {
                    hasSentVideos = true
                    val finalPairs = orderedVideos.toList().map { vid ->
                        vid to captionsByVideo[vid.id].orEmpty().trim()
                    }
                    onSendViewOnceVideos?.invoke(finalPairs)
                }
            },
            onSelectSchedule = {
                focusManager.clearFocus(force = true)
                showScheduleBottomSheet = true
            }
        )
        }

        ScheduleMessageBottomSheet(
            visible = showScheduleBottomSheet && supportsHoldSendMenu,
            isDarkMode = isDarkMode,
            themeButtonColor = themeButtonColor,
            onDismiss = { showScheduleBottomSheet = false },
            onConfirmSchedule = { scheduledIso, _ ->
                showScheduleBottomSheet = false
                if (!hasSentVideos) {
                    hasSentVideos = true
                    val finalPairs = orderedVideos.toList().map { vid ->
                        vid to captionsByVideo[vid.id].orEmpty().trim()
                    }
                    onScheduleVideos?.invoke(finalPairs, scheduledIso)
                }
            }
        )
    }
}

/**
 * Saves a drawable or URI image to the device Gallery (MediaStore) and returns true on success.
 */
fun saveDrawableImageToGallery(context: Context, drawableName: String, title: String): Boolean {
    if (drawableName.isBlank() || drawableName == "NONE") return false
    return runCatching {
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            val resolver = context.contentResolver
            val cleanTitle = if (title.endsWith(".jpg") || title.endsWith(".png")) title else "$title.jpg"
            val clean = drawableName.removePrefix("drawable://").trim()

            val bitmap: Bitmap? = when {
                clean.startsWith("http://") || clean.startsWith("https://") -> {
                    try {
                        val connection = java.net.URL(clean).openConnection() as java.net.HttpURLConnection
                        connection.connectTimeout = 8000
                        connection.readTimeout = 8000
                        connection.doInput = true
                        connection.connect()
                        connection.inputStream.use { input ->
                            BitmapFactory.decodeStream(input)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("SaveImage", "Failed to download image from URL '$clean': ${e.message}")
                        null
                    }
                }
                clean.startsWith("data:image/") -> {
                    try {
                        val base64Data = clean.substringAfter(",")
                        val bytes = android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } catch (e: Exception) {
                        null
                    }
                }
                clean.startsWith("content://") || clean.startsWith("file://") -> {
                    try {
                        resolver.openInputStream(Uri.parse(clean))?.use { input ->
                            BitmapFactory.decodeStream(input)
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
                clean.startsWith("/") -> {
                    try {
                        val file = java.io.File(clean)
                        if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                    } catch (e: Exception) {
                        null
                    }
                }
                else -> {
                    val resId = resolveDrawableId(clean)
                    if (resId != null) {
                        BitmapFactory.decodeResource(context.resources, resId)
                    } else null
                }
            }

            if (bitmap == null) return@runBlocking false

            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, cleanTitle)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Lyno")
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues) ?: return@runBlocking false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            true
        }
    }.getOrDefault(false)
}

/**
 * Saves a video from URL, drawable, or URI to the device Gallery (MediaStore/Movies) and returns true on success.
 */
suspend fun saveVideoToGallery(
    context: Context,
    videoUrl: String,
    title: String,
    onProgress: (Int) -> Unit = {}
): Boolean {
    if (videoUrl.isBlank() || videoUrl == "NONE") return false
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        var insertedUri: Uri? = null
        try {
            val resolver = context.contentResolver
            val cleanTitle = if (title.endsWith(".mp4", ignoreCase = true)) title else "$title.mp4"
            val clean = videoUrl.removePrefix("drawable://").trim()
            val resolvedLocalOrRemote = com.example.network.CloudinaryHelper.getLocalOrRemoteMediaUrl(context, clean)
            val sourceUri = if (resolvedLocalOrRemote.isNotBlank()) resolvedLocalOrRemote else clean

            val contentValues = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, cleanTitle)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/MegaChat")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, contentValues) ?: return@withContext false
            insertedUri = uri

            val inputStream: java.io.InputStream? = when {
                sourceUri.startsWith("/") -> {
                    val file = java.io.File(sourceUri)
                    if (file.exists()) file.inputStream() else null
                }
                sourceUri.startsWith("file://") -> {
                    val path = Uri.parse(sourceUri).path
                    if (!path.isNullOrBlank() && java.io.File(path).exists()) java.io.File(path).inputStream() else null
                }
                sourceUri.startsWith("content://") -> {
                    resolver.openInputStream(Uri.parse(sourceUri))
                }
                sourceUri.startsWith("http://") || sourceUri.startsWith("https://") -> {
                    val connection = java.net.URL(sourceUri).openConnection() as java.net.HttpURLConnection
                    connection.connectTimeout = 12000
                    connection.readTimeout = 20000
                    connection.connect()
                    if (connection.responseCode in 200..299) connection.inputStream else null
                }
                else -> {
                    val resId = resolveDrawableId(sourceUri)
                    if (resId != null) context.resources.openRawResource(resId) else null
                }
            }

            if (inputStream == null) {
                runCatching { resolver.delete(uri, null, null) }
                return@withContext false
            }

            var totalRead = 0
            resolver.openOutputStream(uri)?.use { out ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                onProgress(10)
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    out.write(buffer, 0, bytesRead)
                    totalRead += bytesRead
                    val pct = (10 + (totalRead / 1024 / 20)).coerceIn(10, 95)
                    onProgress(pct)
                }
                onProgress(100)
            }
            inputStream.close()

            if (totalRead <= 0) {
                runCatching { resolver.delete(uri, null, null) }
                return@withContext false
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val updateValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, updateValues, null, null)
            }
            true
        } catch (e: Exception) {
            android.util.Log.e("SaveVideo", "Failed to save video '$videoUrl': ${e.message}")
            if (insertedUri != null) {
                runCatching { context.contentResolver.delete(insertedUri, null, null) }
            }
            false
        }
    }
}

/**
 * Saves a voice note audio file to the device MediaStore Audio collection (Music/MegaChatGo),
 * detecting the true audio container/codec (.m4a, .mp3, .aac, .ogg) and never saving to Movies/Video.
 */
suspend fun saveVoiceNoteAudioToGallery(
    context: Context,
    audioUrl: String
): Boolean {
    if (audioUrl.isBlank() || audioUrl == "NONE") return false
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        var insertedUri: Uri? = null
        val tempFile = runCatching {
            File.createTempFile("megachat_voice_dl_", ".tmp", context.cacheDir)
        }.getOrNull() ?: return@withContext false
        try {
            val resolver = context.contentResolver
            val clean = audioUrl.removePrefix("drawable://").trim()
            val resolvedLocalOrRemote = com.example.network.CloudinaryHelper.getLocalOrRemoteMediaUrl(context, clean)
            val sourceUri = if (resolvedLocalOrRemote.isNotBlank()) resolvedLocalOrRemote else clean

            var headerContentType: String? = null
            var connection: java.net.HttpURLConnection? = null
            val inputStream: java.io.InputStream? = when {
                sourceUri.startsWith("/") -> {
                    val file = File(sourceUri)
                    if (file.exists()) file.inputStream() else null
                }
                sourceUri.startsWith("file://") -> {
                    val path = Uri.parse(sourceUri).path
                    if (!path.isNullOrBlank() && File(path).exists()) File(path).inputStream() else null
                }
                sourceUri.startsWith("content://") -> {
                    val parsed = Uri.parse(sourceUri)
                    headerContentType = runCatching { resolver.getType(parsed) }.getOrNull()
                    resolver.openInputStream(parsed)
                }
                sourceUri.startsWith("http://") || sourceUri.startsWith("https://") -> {
                    val conn = java.net.URL(sourceUri).openConnection() as java.net.HttpURLConnection
                    connection = conn
                    conn.connectTimeout = 12000
                    conn.readTimeout = 20000
                    conn.connect()
                    headerContentType = conn.contentType
                    if (conn.responseCode in 200..299) conn.inputStream else null
                }
                else -> {
                    val resId = resolveDrawableId(sourceUri)
                    if (resId != null) context.resources.openRawResource(resId) else null
                }
            }

            if (inputStream == null) {
                runCatching { connection?.disconnect() }
                return@withContext false
            }

            var totalBytes = 0L
            inputStream.use { input ->
                FileOutputStream(tempFile).use { out ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        out.write(buffer, 0, read)
                        totalBytes += read
                    }
                    out.flush()
                }
            }
            runCatching { connection?.disconnect() }

            if (totalBytes <= 0L || !tempFile.exists() || tempFile.length() <= 0L) {
                return@withContext false
            }

            val header = ByteArray(16)
            val headerRead = tempFile.inputStream().use { it.read(header) }

            fun resolveAudioExtAndMime(): Pair<String, String> {
                if (headerRead >= 4) {
                    // Ogg container ("OggS")
                    if (header[0] == 0x4F.toByte() && header[1] == 0x67.toByte() &&
                        header[2] == 0x67.toByte() && header[3] == 0x53.toByte()
                    ) {
                        return "ogg" to "audio/ogg"
                    }
                    // MP3 with ID3 tag ("ID3")
                    if (header[0] == 0x49.toByte() && header[1] == 0x44.toByte() && header[2] == 0x33.toByte()) {
                        return "mp3" to "audio/mpeg"
                    }
                    // ISO BMFF / MP4 / M4A container ("ftyp" at offset 4) -> audio-only MP4 saved as .m4a audio/mp4
                    if (headerRead >= 8 &&
                        header[4] == 0x66.toByte() && header[5] == 0x74.toByte() &&
                        header[6] == 0x79.toByte() && header[7] == 0x70.toByte()
                    ) {
                        return "m4a" to "audio/mp4"
                    }
                    // Raw sync frame (ADTS AAC vs MPEG MP3)
                    if (header[0] == 0xFF.toByte() && (header[1].toInt() and 0xF0) == 0xF0) {
                        val layerBits = header[1].toInt() and 0x06
                        return if (layerBits == 0x00) {
                            "aac" to "audio/aac"
                        } else {
                            "mp3" to "audio/mpeg"
                        }
                    }
                }

                val mimeLower = headerContentType.orEmpty().substringBefore(";").trim().lowercase(java.util.Locale.US)
                when {
                    mimeLower == "audio/mpeg" || mimeLower == "audio/mp3" -> return "mp3" to "audio/mpeg"
                    mimeLower == "audio/aac" || mimeLower == "audio/x-aac" || mimeLower == "audio/adts" -> return "aac" to "audio/aac"
                    mimeLower == "audio/ogg" || mimeLower == "application/ogg" || mimeLower == "audio/opus" -> return "ogg" to "audio/ogg"
                    mimeLower == "audio/mp4" || mimeLower == "audio/x-m4a" || mimeLower == "audio/m4a" || mimeLower == "video/mp4" ->
                        return "m4a" to "audio/mp4"
                }

                val pathOnly = sourceUri.substringBefore("?").substringBefore("#").trim().lowercase(java.util.Locale.US)
                return when {
                    pathOnly.endsWith(".mp3") -> "mp3" to "audio/mpeg"
                    pathOnly.endsWith(".aac") -> "aac" to "audio/aac"
                    pathOnly.endsWith(".ogg") || pathOnly.endsWith(".oga") -> "ogg" to "audio/ogg"
                    pathOnly.endsWith(".m4a") || pathOnly.endsWith(".mp4") -> "m4a" to "audio/mp4"
                    else -> "m4a" to "audio/mp4"
                }
            }

            val (ext, mimeType) = resolveAudioExtAndMime()
            val timestamp = System.currentTimeMillis()
            val displayTitle = "MegaChatGo_voice_$timestamp"
            val fileName = "$displayTitle.$ext"

            val contentValues = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, displayTitle)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Audio.Media.RELATIVE_PATH,
                        "${android.os.Environment.DIRECTORY_MUSIC}/MegaChatGo"
                    )
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                } else {
                    @Suppress("DEPRECATION")
                    val targetDir = File(
                        android.os.Environment.getExternalStoragePublicDirectory(
                            android.os.Environment.DIRECTORY_MUSIC
                        ),
                        "MegaChatGo"
                    ).apply { mkdirs() }
                    @Suppress("DEPRECATION")
                    put(MediaStore.Audio.Media.DATA, File(targetDir, fileName).absolutePath)
                }
            }

            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return@withContext false
            insertedUri = uri

            val copied = tempFile.inputStream().use { src ->
                resolver.openOutputStream(uri)?.use { out ->
                    src.copyTo(out)
                    out.flush()
                    true
                } ?: false
            }

            if (!copied) {
                runCatching { resolver.delete(uri, null, null) }
                return@withContext false
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val updateValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                resolver.update(uri, updateValues, null, null)
            }
            true
        } catch (e: Exception) {
            android.util.Log.e("SaveVoiceAudio", "Failed to save voice note '$audioUrl': ${e.message}", e)
            if (insertedUri != null) {
                runCatching { context.contentResolver.delete(insertedUri, null, null) }
            }
            false
        } finally {
            runCatching { tempFile.delete() }
        }
    }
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
    onDeleteActivePhoto: ((String) -> Unit)? = null,
    onDeleteActiveMessage: ((ChatMessageEntity, String) -> Unit)? = null
) {
    BackHandler(onBack = onClose)
    var showMoreMenu by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val allPhotosList = remember(allChatMessages, message, initialPhotoUri) {
        val targetMessages = (if (allChatMessages.isNotEmpty()) allChatMessages else listOf(message))
            .filter { msg -> !msg.isViewOnce && !msg.isScheduled && (isSharedPhotoOrVideoMessage(msg) || msg.id == message.id) }
        val items = mutableListOf<FullScreenChatPhotoItem>()
        targetMessages.forEach { msg ->
            if (isSharedPhotoOrVideoMessage(msg)) {
                val parts = msg.getChatMediaUrls().filter { !isAudioFileOrVoiceNoteUrl(it) }
                if (parts.isNotEmpty()) {
                    parts.forEachIndexed { idx, p ->
                        items.add(FullScreenChatPhotoItem(msg, p, idx, parts.size))
                    }
                }
            }
        }
        if (items.isEmpty() && isSharedPhotoOrVideoMessage(message)) {
            val parts = message.getChatMediaUrls().filter { !isAudioFileOrVoiceNoteUrl(it) }
            if (parts.isNotEmpty()) {
                parts.forEachIndexed { idx, p ->
                    items.add(FullScreenChatPhotoItem(message, p, idx, parts.size))
                }
            } else if (message.mediaDrawableName.isNotBlank() && !isAudioFileOrVoiceNoteUrl(message.mediaDrawableName)) {
                items.add(FullScreenChatPhotoItem(message, message.mediaDrawableName, 0, 1))
            }
        }
        items
    }

    val targetInitialUri = initialPhotoUri ?: message.getChatMediaUrls().firstOrNull() ?: message.mediaDrawableName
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
                        val isCurrentVideo = activePhotoUri.endsWith(".mp4", ignoreCase = true) ||
                            activePhotoUri.endsWith(".mov", ignoreCase = true) ||
                            activePhotoUri.contains("megachat_videos", ignoreCase = true) ||
                            currentMsg.mediaType.equals("VIDEO", ignoreCase = true) ||
                            currentMsg.mediaType.equals("VIDEO_NOTE", ignoreCase = true) ||
                            isVideoUrlString(activePhotoUri)

                        DropdownMenuItem(
                            text = { Text(if (isCurrentVideo) "Save video" else "Save image") },
                            leadingIcon = {
                                Icon(Icons.Filled.Download, contentDescription = null, tint = DeepPurplePrimary)
                            },
                            onClick = {
                                showMoreMenu = false
                                if (isCurrentVideo) {
                                    Toast.makeText(context, "Saving video...", Toast.LENGTH_SHORT).show()
                                    coroutineScope.launch {
                                        val ok = saveVideoToGallery(context, activePhotoUri, currentMsg.mediaTitle.ifBlank { "MegaChat_Video" })
                                        Toast.makeText(context, if (ok) "Video saved to gallery! ✅" else "Could not save video", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    if (onSaveActivePhoto != null) {
                                        onSaveActivePhoto(activePhotoUri)
                                    } else {
                                        onSaveToGallery()
                                    }
                                }
                            },
                            modifier = Modifier.testTag("photo_viewer_menu_save")
                        )
                        if (currentMsg.isFromMe) {
                            DropdownMenuItem(
                                text = { Text("Delete", color = MissedCallRed) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MissedCallRed)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    if (onDeleteActiveMessage != null) {
                                        onDeleteActiveMessage(currentMsg, activePhotoUri)
                                    } else if (onDeleteActivePhoto != null) {
                                        onDeleteActivePhoto(activePhotoUri)
                                    } else {
                                        onRequestDelete()
                                    }
                                },
                                modifier = Modifier.testTag("photo_viewer_menu_delete")
                            )
                        }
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

                    val isVideo = !isAudioFileOrVoiceNoteUrl(uri) && (
                        isVideoUrlString(uri) ||
                            uri.contains("megachat_videos", ignoreCase = true) ||
                            uri.endsWith(".mp4", ignoreCase = true) ||
                            uri.endsWith(".mov", ignoreCase = true) ||
                            item.message.mediaType.equals("VIDEO", ignoreCase = true)
                        )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {
                        if (isVideo) {
                            com.example.ui.components.VideoPlayer(
                                videoUrl = uri,
                                thumbnailUrl = null,
                                autoPlay = (page == pagerState.currentPage),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        } else if (isExternal || resolvedId == null) {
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
 * Cleanly displays the current user's Followers and Following with a search bar
 * and All / Followers / Following filter tabs.
 */
private enum class ForwardFollowFilter(val label: String) {
    ALL("All"),
    FOLLOWERS("Followers"),
    FOLLOWING("Following")
}

private data class ForwardFollowTarget(
    val chat: ChatThreadEntity,
    val isFollower: Boolean,
    val isFollowing: Boolean
) {
    val relationLabel: String
        get() = when {
            isFollower && isFollowing -> "Mutual"
            isFollower -> "Follower"
            else -> "Following"
        }
}

@Composable
fun FullScreenForwardPhotoScreen(
    messageToForward: ChatMessageEntity,
    allChats: List<ChatThreadEntity>,
    isDarkMode: Boolean,
    deletedAccountIds: Set<String> = emptySet(),
    onClose: () -> Unit,
    onForwardToChats: (List<ChatThreadEntity>) -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ForwardFollowFilter.ALL) }
    val selectedTargetIds = remember { mutableStateListOf<String>() }
    var followTargets by remember { mutableStateOf<List<ForwardFollowTarget>>(emptyList()) }
    var isLoadingFollows by remember { mutableStateOf(true) }

    fun isMegaAiChatTarget(chat: ChatThreadEntity): Boolean {
        val lowerName = chat.name.lowercase()
        val lowerHandle = chat.handle.lowercase()
        val lowerId = chat.id.lowercase()
        return chat.isAiBot ||
            chat.id == com.example.network.OFFICIAL_CHAT_ID ||
            com.example.network.OfficialChannelApi.isOfficialUsername(chat.handle) ||
            lowerId == "chat_mega_ai" ||
            lowerId.contains("mega_ai") ||
            lowerId.contains("copilot") ||
            lowerHandle == "@mega_ai" ||
            lowerHandle.contains("mega_ai") ||
            lowerHandle.contains("copilot") ||
            lowerName.contains("megaai") ||
            lowerName.contains("mega ai") ||
            lowerName.contains("copilot")
    }

    fun isDeletedTarget(chat: ChatThreadEntity): Boolean {
        return !chat.isGroup && deletedAccountIds.any { del ->
            val clean = del.removePrefix("peep_").trim()
            clean.isNotBlank() && (
                chat.id == clean ||
                    chat.id == "chat_$clean" ||
                    chat.id.contains(clean, ignoreCase = true)
                )
        }
    }

    val currentUserId = remember(context) {
        com.example.network.SupabaseClient.currentAuthUserId()
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: runCatching { com.megachatgo.data.EncryptedPrefs(context).get("current_uid")?.trim() }
                .getOrNull()
                ?.takeIf { !it.isNullOrBlank() }
                .orEmpty()
    }

    LaunchedEffect(currentUserId, allChats) {
        if (currentUserId.isBlank()) {
            isLoadingFollows = false
            return@LaunchedEffect
        }
        isLoadingFollows = followTargets.isEmpty()
        val loaded = withContext(Dispatchers.IO) {
            val followerIds = runCatching {
                com.example.network.SupabaseClient.from("follows").select("follower_id") {
                    filter { eq("following_id", currentUserId) }
                }.decodeList<kotlinx.serialization.json.JsonObject>()
                    .mapNotNull { row ->
                        val el = row["follower_id"]
                        if (el is kotlinx.serialization.json.JsonPrimitive) el.content.trim() else null
                    }
                    .filter { it.isNotBlank() && !it.equals(currentUserId, ignoreCase = true) }
                    .toSet()
            }.getOrDefault(emptySet())

            val followingIds = runCatching {
                com.example.network.SupabaseClient.from("follows").select("following_id") {
                    filter { eq("follower_id", currentUserId) }
                }.decodeList<kotlinx.serialization.json.JsonObject>()
                    .mapNotNull { row ->
                        val el = row["following_id"]
                        if (el is kotlinx.serialization.json.JsonPrimitive) el.content.trim() else null
                    }
                    .filter { it.isNotBlank() && !it.equals(currentUserId, ignoreCase = true) }
                    .toSet()
            }.getOrDefault(emptySet())

            val combinedIds = (followingIds + followerIds).distinct()
            val safeExistingChats = allChats.filterNot { it.isGroup || isMegaAiChatTarget(it) || isDeletedTarget(it) }

            val results = mutableListOf<ForwardFollowTarget>()
            for (peerId in combinedIds) {
                val sortedChatId = "chat_${listOf(currentUserId.trim(), peerId.trim()).sorted().joinToString("_")}"
                val existingChat = safeExistingChats.firstOrNull { c ->
                    c.id == sortedChatId ||
                        c.id == "chat_$peerId" ||
                        c.id.contains(peerId, ignoreCase = true)
                }
                val resolvedChat = if (existingChat != null) {
                    existingChat
                } else {
                    val profile = runCatching { com.example.network.SupabaseClient.fetchProfileById(peerId) }.getOrNull()
                    if (profile == null) continue
                    val rawUsername = profile.username?.trim().orEmpty().removePrefix("@").ifBlank { "user_${peerId.take(5)}" }
                    val displayName = profile.display_name?.takeIf { it.isNotBlank() }
                        ?: profile.full_name?.takeIf { it.isNotBlank() }
                        ?: rawUsername
                    val handle = "@$rawUsername"
                    val candidate = ChatThreadEntity(
                        id = sortedChatId,
                        name = displayName,
                        handle = handle,
                        avatarResName = profile.avatar_url?.takeIf { it.isNotBlank() } ?: "MC",
                        isGroup = false,
                        isOnline = profile.is_online,
                        hasStory = false,
                        lastSeenText = "",
                        lastMessagePreview = "",
                        previewType = "TEXT",
                        timestampText = "",
                        sortOrder = 0L,
                        unreadCount = 0
                    )
                    if (isMegaAiChatTarget(candidate) || isDeletedTarget(candidate)) continue
                    candidate
                }
                results.add(
                    ForwardFollowTarget(
                        chat = resolvedChat,
                        isFollower = peerId in followerIds,
                        isFollowing = peerId in followingIds
                    )
                )
            }
            results.sortedWith(
                compareByDescending<ForwardFollowTarget> { it.isFollower && it.isFollowing }
                    .thenByDescending { it.isFollowing }
                    .thenBy { it.chat.name.lowercase() }
            )
        }
        followTargets = loaded
        isLoadingFollows = false
    }

    val filteredTargets = remember(followTargets, activeFilter, searchQuery, deletedAccountIds) {
        val byRelation = followTargets.filter { target ->
            !isMegaAiChatTarget(target.chat) &&
                !isDeletedTarget(target.chat) &&
                when (activeFilter) {
                    ForwardFollowFilter.ALL -> true
                    ForwardFollowFilter.FOLLOWERS -> target.isFollower
                    ForwardFollowFilter.FOLLOWING -> target.isFollowing
                }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            byRelation
        } else {
            byRelation.filter {
                it.chat.name.lowercase().contains(q) || it.chat.handle.lowercase().contains(q)
            }
        }
    }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else MaterialTheme.colorScheme.background
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val mutedColor = if (isDarkMode) Color.White.copy(alpha = 0.65f) else Color(0xFF6B6580)
    val accentColor = DeepPurplePrimary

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
                        tint = accentColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Forward to",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "Followers & Following",
                        fontSize = 12.sp,
                        color = mutedColor
                    )
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search followers & following...", color = mutedColor) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = accentColor)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = mutedColor)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = accentColor.copy(alpha = 0.28f),
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("chat_forward_search_input")
            )

            // Filter Pills: All / Followers / Following
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                ForwardFollowFilter.entries.forEach { filter ->
                    val isActive = activeFilter == filter
                    val count = when (filter) {
                        ForwardFollowFilter.ALL -> followTargets.size
                        ForwardFollowFilter.FOLLOWERS -> followTargets.count { it.isFollower }
                        ForwardFollowFilter.FOLLOWING -> followTargets.count { it.isFollowing }
                    }
                    Surface(
                        onClick = { activeFilter = filter },
                        color = if (isActive) accentColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDarkMode) 0.28f else 0.55f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chat_forward_filter_${filter.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (count > 0 && !isLoadingFollows) "${filter.label} ($count)" else filter.label,
                                fontSize = 12.5.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isActive) Color.White else textColor
                            )
                        }
                    }
                }
            }

            if (isLoadingFollows) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = accentColor,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Loading followers & following...",
                            fontSize = 13.sp,
                            color = mutedColor
                        )
                    }
                }
            } else if (filteredTargets.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "No matching followers or following found."
                        } else {
                            when (activeFilter) {
                                ForwardFollowFilter.ALL -> "You don't have any followers or following yet."
                                ForwardFollowFilter.FOLLOWERS -> "No followers yet."
                                ForwardFollowFilter.FOLLOWING -> "You're not following anyone yet."
                            }
                        },
                        fontSize = 14.sp,
                        color = mutedColor
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("chat_forward_peeps_list")
                ) {
                    itemsIndexed(filteredTargets, key = { _, it -> it.chat.id }) { index, item ->
                        val target = item.chat
                        val isSelected = target.id in selectedTargetIds
                        Surface(
                            onClick = {
                                if (isSelected) {
                                    selectedTargetIds.remove(target.id)
                                } else {
                                    selectedTargetIds.add(target.id)
                                }
                            },
                            color = if (isSelected) {
                                accentColor.copy(alpha = if (isDarkMode) 0.22f else 0.10f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDarkMode) 0.22f else 0.42f)
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) accentColor else Color.Transparent,
                                    shape = RoundedCornerShape(16.dp)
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
                                    isGroup = target.isGroup,
                                    ownerId = if (!target.isGroup) com.example.network.ProfilePicturePrivacyRegistry.extractPeerUuidFromChatId(target.id) else null
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = target.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${target.handle} • ${item.relationLabel}",
                                        fontSize = 12.sp,
                                        color = mutedColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = accentColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    TextButton(
                                        onClick = { onForwardToChats(listOf(target)) },
                                        modifier = Modifier.testTag("chat_forward_quick_send_$index")
                                    ) {
                                        Text("Send", color = accentColor, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Forward Send Bar when 1+ peeps are selected
            if (selectedTargetIds.isNotEmpty()) {
                val selectedTargets = followTargets
                    .map { it.chat }
                    .filter { it.id in selectedTargetIds }
                Surface(
                    color = if (isDarkMode) Color(0xFF1C1333) else SoftPurpleTint,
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
                        Text(
                            text = selectedTargets.joinToString(", ") { it.name },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDarkMode) Color.White else accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { onForwardToChats(selectedTargets) },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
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

internal fun isAudioFileOrVoiceNoteUrl(url: String): Boolean {
    val clean = url.trim().lowercase().substringBefore("?")
    return clean.endsWith(".m4a") ||
        clean.endsWith(".mp3") ||
        clean.endsWith(".aac") ||
        clean.endsWith(".ogg") ||
        clean.endsWith(".wav") ||
        clean.endsWith(".opus") ||
        clean.contains("voice_note") ||
        clean.contains("voicenote")
}

internal fun isSharedPhotoOrVideoMessage(msg: ChatMessageEntity): Boolean {
    if (msg.isDeleted) return false
    val type = runCatching { MessageMediaType.valueOf(msg.mediaType.uppercase()) }.getOrDefault(MessageMediaType.NONE)
    if (type != MessageMediaType.IMAGE && type != MessageMediaType.CAROUSEL && type != MessageMediaType.VIDEO) {
        return false
    }
    val raw = msg.mediaDrawableName.trim()
    return raw.isNotBlank() &&
        raw != "NONE" &&
        !isAudioFileOrVoiceNoteUrl(raw) &&
        !raw.contains("img_avatar_", ignoreCase = true) &&
        !raw.contains("botswana_woman", ignoreCase = true) &&
        !raw.contains("img_botswana_sunset", ignoreCase = true)
}

/**
 * Full-Screen Media Screen (WhatsApp style) showing photos and videos shared across the conversation.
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
        messages.filter { !it.isViewOnce && !it.isScheduled && isSharedPhotoOrVideoMessage(it) }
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
                        text = "Shared Media (${sharedPhotoMessages.size} items)",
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
                        val mediaEntry = msg.allMedia().firstOrNull { !isAudioFileOrVoiceNoteUrl(it.url) }
                        val targetMedia = mediaEntry?.url ?: (msg.mediaDrawableName.split(",").firstOrNull()?.trim() ?: msg.mediaDrawableName)
                        val isVideoItem = mediaEntry?.type == "video" ||
                            msg.mediaType.equals(MessageMediaType.VIDEO.name, ignoreCase = true) ||
                            isVideoUrlString(targetMedia)
                        val previewModel = if (isVideoItem) (mediaEntry?.thumbnail ?: targetMedia) else targetMedia
                        val isMediaExternal = previewModel.startsWith("content://") ||
                            previewModel.startsWith("file://") ||
                            previewModel.startsWith("http://") ||
                            previewModel.startsWith("https://") ||
                            previewModel.contains("/")
                        val resId = resolveDrawableId(previewModel.removePrefix("drawable://"))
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
                                        text = "${if (isVideoItem) "Video" else "Photo"} ${idx + 1} of ${sharedPhotoMessages.size}",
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
                                    if (isMediaExternal || resId == null) {
                                        AsyncImage(
                                            model = previewModel,
                                            contentDescription = msg.mediaTitle.ifBlank { if (isVideoItem) "Shared video" else "Shared photo" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = resId),
                                            contentDescription = msg.mediaTitle.ifBlank { if (isVideoItem) "Shared video" else "Shared photo" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    if (isVideoItem) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.55f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Play video",
                                                tint = Color.White,
                                                modifier = Modifier.size(28.dp)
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
                                isOnline = member.isOnline,
                                ownerId = com.example.network.ProfilePicturePrivacyRegistry.extractPeerUuidFromChatId(member.id)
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
                                isOnline = peepChat.isOnline,
                                ownerId = com.example.network.ProfilePicturePrivacyRegistry.extractPeerUuidFromChatId(peepChat.id)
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
    onUploadFromGallery: () -> Unit = {},
    onSelectTheme: (String) -> Unit,
    currentChatBubbleId: String = "default",
    currentCommentBubbleId: String = "default",
    isPremium: Boolean = false,
    isOwner: Boolean = false,
    launchGiftClaimed: Boolean = false,
    launchGiftSettings: com.example.network.LaunchGiftSettings? = null,
    isOfficialAccount: Boolean = false,
    onOpenLaunchGift: () -> Unit = {},
    onSelectChatBubble: (String) -> Unit = {},
    onSelectCommentBubble: (String) -> Unit = {},
    onOpenBenefits: () -> Unit = {},
    onApplyAll: ((themeId: String, chatBubbleId: String, commentBubbleId: String) -> Unit)? = null,
    canApplySharedTheme: Boolean = false,
    onApplySharedThemeForEveryone: ((themeId: String, onResult: (Boolean, String?) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val handleLockedLaunchGiftTap: () -> Unit = {
        when {
            isOfficialAccount -> {
                Toast.makeText(context, "Official account cannot claim Launch Gift", Toast.LENGTH_SHORT).show()
            }
            isOwner || launchGiftSettings?.isInsideWindow() == true -> {
                onOpenLaunchGift()
            }
            launchGiftSettings?.isAfterEndDate() == true -> {
                Toast.makeText(context, "Launch Gift has ended", Toast.LENGTH_SHORT).show()
            }
            launchGiftSettings?.isBeforeStartDate() == true -> {
                Toast.makeText(
                    context,
                    launchGiftSettings.formattedPickerRangeLabel(),
                    Toast.LENGTH_SHORT
                ).show()
            }
            else -> {
                Toast.makeText(context, "Launch Gift is currently unavailable", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val launchGiftLockedLabel = remember(launchGiftSettings) {
        launchGiftSettings?.formattedPickerRangeLabel() ?: "Launch Gift"
    }
    val showLaunchGiftBanner = !launchGiftClaimed &&
        !isOfficialAccount &&
        ((launchGiftSettings != null && launchGiftSettings.isInsideWindow()) || isOwner)
    val initialThemeId = remember(currentThemeId) {
        com.example.ui.theme.MegaAppearanceCatalog.findThemeById(currentThemeId).id
    }
    var selectedPreviewTheme by remember(initialThemeId) {
        mutableStateOf(initialThemeId)
    }
    var selectedChatBubble by remember(currentChatBubbleId) {
        mutableStateOf(
            com.example.ui.theme.MegaAppearanceCatalog.findChatBubbleById(currentChatBubbleId).id
        )
    }
    var selectedCommentBubble by remember(currentCommentBubbleId) {
        mutableStateOf(
            com.example.ui.theme.MegaAppearanceCatalog.findCommentBubbleById(currentCommentBubbleId).id
        )
    }
    var unlockSheetTitle by remember { mutableStateOf<String?>(null) }
    var unlockSheetTheme by remember { mutableStateOf<com.example.ui.theme.MegaChatThemeSpec?>(null) }
    var unlockSheetChatBubble by remember { mutableStateOf<com.example.ui.theme.MegaBubbleStyleSpec?>(null) }
    var unlockSheetCommentBubble by remember { mutableStateOf<com.example.ui.theme.MegaBubbleStyleSpec?>(null) }
    var activePreview by remember { mutableStateOf<AppearancePreviewRequest?>(null) }

    val uniqueColorWallpapers = remember { com.example.ui.theme.MegaAppearanceCatalog.uniqueColorThemes }
    val landscapeWallpapers = remember { com.example.ui.theme.MegaAppearanceCatalog.landscapeThemes }
    val premiumThemes = remember { com.example.ui.theme.MegaAppearanceCatalog.premiumThemes }
    val ownerThemes = remember(isOwner) {
        if (isOwner) com.example.ui.theme.MegaAppearanceCatalog.ownerThemes else emptyList()
    }
    val premiumChatBubbles = remember { com.example.ui.theme.MegaAppearanceCatalog.premiumChatBubbles }
    val ownerChatBubbles = remember(isOwner) {
        if (isOwner) com.example.ui.theme.MegaAppearanceCatalog.ownerChatBubbles else emptyList()
    }
    val premiumCommentBubbles = remember { com.example.ui.theme.MegaAppearanceCatalog.premiumCommentBubbles }
    val ownerCommentBubbles = remember(isOwner) {
        if (isOwner) com.example.ui.theme.MegaAppearanceCatalog.ownerCommentBubbles else emptyList()
    }

    val previewChatBubbleSpec = remember(selectedChatBubble, isOwner, isPremium) {
        com.example.ui.theme.MegaAppearanceCatalog.findChatBubbleById(selectedChatBubble)
    }
    val previewCommentBubbleSpec = remember(selectedCommentBubble, isOwner, isPremium) {
        com.example.ui.theme.MegaAppearanceCatalog.findCommentBubbleById(selectedCommentBubble)
    }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val subTextColor = if (isDarkMode) Color(0xFFBDAEE0) else Color(0xFF6B5E86)
    val isGlobalAppearance = remember(chatName) {
        chatName.isBlank() ||
            chatName.equals("Appearance", ignoreCase = true) ||
            chatName.equals("MegaChat", ignoreCase = true)
    }

    val previewReq = activePreview
    if (previewReq != null) {
        var showThemeScopeSheet by remember { mutableStateOf(false) }
        var pendingScopeThemeId by remember { mutableStateOf("") }
        var pendingScopeThemeName by remember { mutableStateOf("") }
        var isApplyingEveryone by remember { mutableStateOf(false) }

        AppearancePreviewScreen(
            request = previewReq,
            savedThemeId = selectedPreviewTheme,
            initialDarkMode = isDarkMode,
            isPremium = isPremium,
            isOwner = isOwner,
            isLaunchGiftClaimed = launchGiftClaimed,
            onOpenLaunchGift = {
                activePreview = null
                handleLockedLaunchGiftTap()
            },
            onBack = { activePreview = null },
            onApplyTheme = { chosenThemeId ->
                selectedPreviewTheme = chosenThemeId
                onSelectTheme(chosenThemeId)
            },
            onApplyChatBubble = { chosenBubbleId ->
                selectedChatBubble = chosenBubbleId
                onSelectChatBubble(chosenBubbleId)
            },
            onApplyCommentBubble = { chosenBubbleId ->
                selectedCommentBubble = chosenBubbleId
                onSelectCommentBubble(chosenBubbleId)
            },
            onOpenBenefits = onOpenBenefits,
            canApplySharedTheme = canApplySharedTheme && onApplySharedThemeForEveryone != null,
            onRequestApplyThemeScope = { themeId, themeName ->
                pendingScopeThemeId = themeId
                pendingScopeThemeName = themeName
                showThemeScopeSheet = true
            }
        )

        ChatThemeScopeBottomSheet(
            isOpen = showThemeScopeSheet,
            onDismiss = { showThemeScopeSheet = false },
            themeName = pendingScopeThemeName,
            onApplyForMe = {
                selectedPreviewTheme = pendingScopeThemeId
                onSelectTheme(pendingScopeThemeId)
                showThemeScopeSheet = false
                activePreview = null
                onClose()
            },
            onApplyForEveryone = {
                if (onApplySharedThemeForEveryone != null) {
                    isApplyingEveryone = true
                    onApplySharedThemeForEveryone(pendingScopeThemeId) { success, err ->
                        isApplyingEveryone = false
                        if (success) {
                            selectedPreviewTheme = pendingScopeThemeId
                            showThemeScopeSheet = false
                            activePreview = null
                            onClose()
                        } else {
                            Toast.makeText(context, err ?: "Failed to apply shared theme", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    selectedPreviewTheme = pendingScopeThemeId
                    onSelectTheme(pendingScopeThemeId)
                    showThemeScopeSheet = false
                    activePreview = null
                    onClose()
                }
            },
            isApplyingEveryone = isApplyingEveryone,
            isDarkMode = isDarkMode
        )
        return
    }

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    var chatThemesOffsetY by remember { mutableIntStateOf(0) }
    var chatBubblesOffsetY by remember { mutableIntStateOf(0) }
    var commentBubblesOffsetY by remember { mutableIntStateOf(0) }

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
                .verticalScroll(scrollState)
                .padding(bottom = 24.dp)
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
                        text = if (isGlobalAppearance) {
                            "Appearance"
                        } else {
                            "Theme for $chatName"
                        },
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = if (isGlobalAppearance) "Default theme for all chats" else "Theme & bubble for $chatName",
                        fontSize = 12.sp,
                        color = DeepPurplePrimary
                    )
                }
            }

            if (isGlobalAppearance && showLaunchGiftBanner) {
                Surface(
                    onClick = { handleLockedLaunchGiftTap() },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("appearance_launch_gift_banner")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF340B63), Color(0xFF4A0E8A), Color(0xFF6D28D9))
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = "Launch Gift",
                                tint = Color(0xFFFDE047),
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "\uD83C\uDF81 Launch Gift",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = launchGiftSettings?.formattedRange()?.takeIf { it.isNotBlank() }
                                        ?.let { "Claim free bubbles & live themes • $it" }
                                        ?: "Claim your free Christmas Launch Gift",
                                    fontSize = 11.sp,
                                    color = Color(0xFFE9D5FF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = Color(0xFFFDE047),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Open",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E0959),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isGlobalAppearance) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("appearance_shortcut_row")
                ) {
                    listOf(
                        Triple("Chat themes", chatThemesOffsetY, "appearance_shortcut_chat_themes"),
                        Triple("Chat bubbles", chatBubblesOffsetY, "appearance_shortcut_chat_bubbles"),
                        Triple("Comment bubbles", commentBubblesOffsetY, "appearance_shortcut_comment_bubbles")
                    ).forEach { (label, targetY, tag) ->
                        Surface(
                            onClick = {
                                coroutineScope.launch {
                                    val clamped = if (tag == "appearance_shortcut_comment_bubbles") {
                                        targetY.coerceAtLeast(scrollState.maxValue)
                                    } else {
                                        targetY
                                    }
                                    scrollState.animateScrollTo(clamped.coerceIn(0, scrollState.maxValue))
                                }
                            },
                            color = DeepPurplePrimary.copy(alpha = if (isDarkMode) 0.28f else 0.11f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(tag)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkMode) Color(0xFFE9D5FF) else DeepPurplePrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Live Wallpaper + Chat Bubble Preview Box
            ChatWallpaperBackground(
                chatBackgroundId = selectedPreviewTheme,
                isDarkMode = isDarkMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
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

                    Box(
                        modifier = Modifier
                            .align(Alignment.End)
                            .then(
                                if (previewChatBubbleSpec.tier == com.example.ui.theme.AppearanceTier.FREE) {
                                    Modifier.background(DeepPurplePrimary, RoundedCornerShape(14.dp))
                                } else Modifier
                            )
                            .megaStyledChatBubble(
                                spec = previewChatBubbleSpec,
                                isMine = true,
                                isDarkMode = isDarkMode
                            )
                            .padding(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Looks amazing for our chat! 💜✨",
                            fontSize = 12.5.sp,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Unique Colors (Deep Turquoise to Classic Clean)",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        chatThemesOffsetY = coords.positionInParent().y.toInt()
                    }
                    .padding(horizontal = 16.dp, vertical = 6.dp)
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
                        rowItems.forEachIndexed { colIdx, themeSpec ->
                            val globalIdx = rowIdx * 3 + colIdx
                            val isSelected = selectedPreviewTheme == themeSpec.id
                            val swatch = if (themeSpec.id == "classic_clean") Color(0xFF8B5CF6) else themeSpec.accentStart
                            Surface(
                                onClick = {
                                    activePreview = AppearancePreviewRequest(
                                        kind = AppearancePreviewKind.THEME,
                                        initialIndex = globalIdx,
                                        themes = uniqueColorWallpapers
                                    )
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
                                                colors = listOf(swatch, swatch.copy(alpha = 0.78f))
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
                                        text = themeSpec.name,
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
                        rowItems.forEachIndexed { colIdx, themeSpec ->
                            val globalIdx = rowIdx * 3 + colIdx
                            val isSelected = selectedPreviewTheme == themeSpec.id
                            Surface(
                                onClick = {
                                    activePreview = AppearancePreviewRequest(
                                        kind = AppearancePreviewKind.THEME,
                                        initialIndex = globalIdx,
                                        themes = landscapeWallpapers
                                    )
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
                                        chatBackgroundId = themeSpec.id,
                                        isDarkMode = isDarkMode,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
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
                                            text = themeSpec.name,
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

            Spacer(modifier = Modifier.height(18.dp))

            // PREMIUM THEMES (20)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Premium Themes",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = DeepPurplePrimary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (isPremium) "Unlocked • 20" else "Premium • 20",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("chat_theme_premium_grid")
            ) {
                premiumThemes.chunked(3).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEachIndexed { colIdx, themeSpec ->
                            val globalIdx = rowIdx * 3 + colIdx
                            val isSelected = selectedPreviewTheme == themeSpec.id
                            val locked = !isPremium
                            Surface(
                                onClick = {
                                    activePreview = AppearancePreviewRequest(
                                        kind = AppearancePreviewKind.THEME,
                                        initialIndex = globalIdx,
                                        themes = premiumThemes
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(86.dp)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) DeepPurplePrimary else themeSpec.accentStart.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .testTag("chat_theme_premium_wallpaper_$globalIdx")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    ChatWallpaperBackground(
                                        chatBackgroundId = themeSpec.id,
                                        isDarkMode = isDarkMode,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = if (locked) 0.18f else 0.05f),
                                                        Color.Black.copy(alpha = 0.65f)
                                                    )
                                                )
                                            )
                                            .padding(6.dp)
                                    ) {
                                        if (locked) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = "Premium locked",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(15.dp)
                                                    .align(Alignment.TopEnd)
                                            )
                                        } else if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .align(Alignment.TopEnd)
                                            )
                                        }
                                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                            if (locked) {
                                                Text(
                                                    text = "Premium",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFE9D5FF)
                                                )
                                            }
                                            Text(
                                                text = themeSpec.name,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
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

            // LAUNCH GIFT LIVE THEMES (2)
            val launchGiftThemes = remember { com.example.ui.theme.MegaAppearanceCatalog.launchGiftThemes }
            if (launchGiftThemes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "\uD83C\uDF81 Launch Gift",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = if (launchGiftClaimed) Color(0xFFD4AF37).copy(alpha = 0.22f) else DeepPurplePrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (launchGiftClaimed) "\uD83C\uDF81 Launch Gift" else launchGiftLockedLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (launchGiftClaimed && isDarkMode) Color(0xFFFDE047) else DeepPurplePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("chat_theme_launch_gift_grid")
                ) {
                    launchGiftThemes.forEachIndexed { idx, themeSpec ->
                        val isSelected = selectedPreviewTheme == themeSpec.id
                        val locked = !launchGiftClaimed
                        Surface(
                            onClick = {
                                if (locked) {
                                    handleLockedLaunchGiftTap()
                                } else {
                                    activePreview = AppearancePreviewRequest(
                                        kind = AppearancePreviewKind.THEME,
                                        initialIndex = idx,
                                        themes = launchGiftThemes
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(92.dp)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.2.dp,
                                    color = if (isSelected) DeepPurplePrimary else Color(0xFFD4AF37).copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .testTag("chat_theme_launch_gift_${themeSpec.id}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ChatWallpaperBackground(
                                    chatBackgroundId = themeSpec.id,
                                    isDarkMode = isDarkMode,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Black.copy(alpha = if (locked) 0.20f else 0.05f),
                                                    Color.Black.copy(alpha = 0.68f)
                                                )
                                            )
                                        )
                                        .padding(8.dp)
                                ) {
                                    if (locked) {
                                        Icon(
                                            imageVector = Icons.Filled.CardGiftcard,
                                            contentDescription = "Launch Gift locked",
                                            tint = Color(0xFFFDE047),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .align(Alignment.TopEnd)
                                        )
                                    } else if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .align(Alignment.TopEnd)
                                        )
                                    }
                                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                        Text(
                                            text = if (locked) launchGiftLockedLabel else "\uD83C\uDF81 Launch Gift",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFFDE68A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = themeSpec.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat((2 - launchGiftThemes.size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            if (isOwner && ownerThemes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Owner Live Chat Themes",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = DeepPurplePrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Owner • ${ownerThemes.size}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("chat_theme_owner_grid")
                ) {
                    ownerThemes.chunked(3).forEachIndexed { rowIdx, rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEachIndexed { colIdx, themeSpec ->
                                val globalIdx = rowIdx * 3 + colIdx
                                val isSelected = selectedPreviewTheme == themeSpec.id
                                Surface(
                                    onClick = {
                                        activePreview = AppearancePreviewRequest(
                                            kind = AppearancePreviewKind.THEME,
                                            initialIndex = globalIdx,
                                            themes = ownerThemes
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(86.dp)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) DeepPurplePrimary else themeSpec.accentStart.copy(alpha = 0.65f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .testTag("chat_theme_owner_wallpaper_$globalIdx")
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        ChatWallpaperBackground(
                                            chatBackgroundId = themeSpec.id,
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
                                                        .size(18.dp)
                                                        .align(Alignment.TopEnd)
                                                )
                                            }
                                            Text(
                                                text = themeSpec.name,
                                                fontSize = 10.5.sp,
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
            }

            Spacer(modifier = Modifier.height(22.dp))

            // CHAT BUBBLES SECTION
            Text(
                text = "Chat bubbles",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        chatBubblesOffsetY = coords.positionInParent().y.toInt()
                    }
                    .padding(horizontal = 16.dp)
            )
            Text(
                text = if (isGlobalAppearance) "Default bubble for all chats" else "Bubble style for this chat",
                fontSize = 11.5.sp,
                color = subTextColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            val launchGiftChatBubbles = remember { com.example.ui.theme.MegaAppearanceCatalog.launchGiftChatBubbles }
            val chatBubbleRows = buildList {
                add(com.example.ui.theme.MegaAppearanceCatalog.defaultChatBubble)
                addAll(launchGiftChatBubbles)
                addAll(premiumChatBubbles)
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("chat_bubbles_picker_grid")
            ) {
                chatBubbleRows.chunked(2).forEach { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEach { bubbleSpec ->
                            val isSelected = selectedChatBubble == bubbleSpec.id
                            val isGiftBubble = bubbleSpec.tier == com.example.ui.theme.AppearanceTier.LAUNCH_GIFT
                            val locked = (bubbleSpec.tier == com.example.ui.theme.AppearanceTier.PREMIUM && !isPremium) ||
                                (isGiftBubble && !launchGiftClaimed)
                            Surface(
                                onClick = {
                                    if (isGiftBubble && !launchGiftClaimed) {
                                        handleLockedLaunchGiftTap()
                                    } else {
                                        val idx = chatBubbleRows.indexOfFirst { it.id == bubbleSpec.id }.coerceAtLeast(0)
                                        activePreview = AppearancePreviewRequest(
                                            kind = AppearancePreviewKind.CHAT_BUBBLE,
                                            initialIndex = idx,
                                            bubbles = chatBubbleRows
                                        )
                                    }
                                },
                                color = if (isDarkMode) Color(0xFF1A1230) else Color(0xFFF6F3FD),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = when {
                                        isSelected -> DeepPurplePrimary
                                        isGiftBubble -> Color(0xFFD4AF37).copy(alpha = 0.55f)
                                        else -> DeepPurplePrimary.copy(alpha = 0.22f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_bubble_option_${bubbleSpec.id}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(38.dp)
                                            .then(
                                                if (bubbleSpec.tier == com.example.ui.theme.AppearanceTier.FREE) {
                                                    Modifier.background(DeepPurplePrimary, RoundedCornerShape(14.dp))
                                                } else Modifier
                                            )
                                            .megaStyledChatBubble(
                                                spec = bubbleSpec,
                                                isMine = true,
                                                isDarkMode = isDarkMode
                                            )
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = "Hey! \uD83D\uDC9C",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        if (locked) {
                                            Icon(
                                                imageVector = if (isGiftBubble) Icons.Filled.CardGiftcard else Icons.Filled.Lock,
                                                contentDescription = "Locked",
                                                tint = if (isGiftBubble) Color(0xFFFDE047) else Color.White.copy(alpha = 0.92f),
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .align(Alignment.TopEnd)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = bubbleSpec.name,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isGiftBubble) {
                                        Text(
                                            text = if (locked) launchGiftLockedLabel else "\uD83C\uDF81 Launch Gift",
                                            fontSize = 9.sp,
                                            color = if (isDarkMode) Color(0xFFFDE047) else DeepPurplePrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (locked) {
                                        Text(
                                            text = "Premium",
                                            fontSize = 9.5.sp,
                                            color = DeepPurplePrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        repeat(2 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (isOwner && ownerChatBubbles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Owner Live Chat Bubbles (50)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("owner_chat_bubbles_picker_grid")
                ) {
                    ownerChatBubbles.chunked(2).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { bubbleSpec ->
                                val isSelected = selectedChatBubble == bubbleSpec.id
                                Surface(
                                    onClick = {
                                        val idx = ownerChatBubbles.indexOfFirst { it.id == bubbleSpec.id }.coerceAtLeast(0)
                                        activePreview = AppearancePreviewRequest(
                                            kind = AppearancePreviewKind.CHAT_BUBBLE,
                                            initialIndex = idx,
                                            bubbles = ownerChatBubbles
                                        )
                                    },
                                    color = if (isDarkMode) Color(0xFF1A1230) else Color(0xFFF6F3FD),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.2.dp else 1.dp,
                                        color = if (isSelected) DeepPurplePrimary else bubbleSpec.borderColors.firstOrNull() ?: DeepPurplePrimary.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("owner_chat_bubble_${bubbleSpec.id}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(40.dp)
                                                .megaStyledChatBubble(
                                                    spec = bubbleSpec,
                                                    isMine = true,
                                                    isDarkMode = isDarkMode
                                                )
                                                .padding(horizontal = 8.dp)
                                        ) {
                                            Text(
                                                text = "Owner ✨",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = bubbleSpec.name,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(2 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (isGlobalAppearance) {
            Spacer(modifier = Modifier.height(22.dp))

            // COMMENT BUBBLES SECTION (Global Appearance only)
            Text(
                text = "Comment bubbles",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        commentBubblesOffsetY = coords.positionInParent().y.toInt()
                    }
                    .padding(horizontal = 16.dp)
            )
            Text(
                text = "Unique animated shapes for post & live comments.",
                fontSize = 11.5.sp,
                color = subTextColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Live Comment Preview
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(DeepPurplePrimary)
                ) {
                    Text("M", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .megaStyledCommentBubble(
                            spec = previewCommentBubbleSpec,
                            isDarkMode = isDarkMode
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    val onCommentColor = if (previewCommentBubbleSpec.tier == com.example.ui.theme.AppearanceTier.FREE && !isDarkMode) {
                        Color(0xFF1F2937)
                    } else Color.White
                    Text(
                        text = "Love this post! 🔥",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = onCommentColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val launchGiftCommentBubbles = remember { com.example.ui.theme.MegaAppearanceCatalog.launchGiftCommentBubbles }
            val commentBubbleRows = buildList {
                add(com.example.ui.theme.MegaAppearanceCatalog.defaultCommentBubble)
                addAll(launchGiftCommentBubbles)
                addAll(premiumCommentBubbles)
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("comment_bubbles_picker_grid")
            ) {
                commentBubbleRows.chunked(2).forEach { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEach { bubbleSpec ->
                            val isSelected = selectedCommentBubble == bubbleSpec.id
                            val isGiftBubble = bubbleSpec.tier == com.example.ui.theme.AppearanceTier.LAUNCH_GIFT
                            val locked = (bubbleSpec.tier == com.example.ui.theme.AppearanceTier.PREMIUM && !isPremium) ||
                                (isGiftBubble && !launchGiftClaimed)
                            Surface(
                                onClick = {
                                    if (isGiftBubble && !launchGiftClaimed) {
                                        handleLockedLaunchGiftTap()
                                    } else {
                                        val idx = commentBubbleRows.indexOfFirst { it.id == bubbleSpec.id }.coerceAtLeast(0)
                                        activePreview = AppearancePreviewRequest(
                                            kind = AppearancePreviewKind.COMMENT_BUBBLE,
                                            initialIndex = idx,
                                            bubbles = commentBubbleRows
                                        )
                                    }
                                },
                                color = if (isDarkMode) Color(0xFF1A1230) else Color(0xFFF6F3FD),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = when {
                                        isSelected -> DeepPurplePrimary
                                        isGiftBubble -> Color(0xFFD4AF37).copy(alpha = 0.55f)
                                        else -> DeepPurplePrimary.copy(alpha = 0.22f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("comment_bubble_option_${bubbleSpec.id}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .megaStyledCommentBubble(
                                                spec = bubbleSpec,
                                                isDarkMode = isDarkMode
                                            )
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = "Nice! ✨",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (bubbleSpec.tier == com.example.ui.theme.AppearanceTier.FREE && !isDarkMode) Color(0xFF1F2937) else Color.White,
                                            maxLines = 1
                                        )
                                        if (locked) {
                                            Icon(
                                                imageVector = if (isGiftBubble) Icons.Filled.CardGiftcard else Icons.Filled.Lock,
                                                contentDescription = "Locked",
                                                tint = if (isGiftBubble) Color(0xFFFDE047) else Color.White,
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .align(Alignment.TopEnd)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = bubbleSpec.name,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isGiftBubble) {
                                        Text(
                                            text = if (locked) launchGiftLockedLabel else "\uD83C\uDF81 Launch Gift",
                                            fontSize = 9.sp,
                                            color = if (isDarkMode) Color(0xFFFDE047) else DeepPurplePrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (locked) {
                                        Text(
                                            text = "Premium",
                                            fontSize = 9.5.sp,
                                            color = DeepPurplePrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        repeat(2 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (isOwner && ownerCommentBubbles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Owner Live Comment Bubbles (50)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("owner_comment_bubbles_picker_grid")
                ) {
                    ownerCommentBubbles.chunked(2).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { bubbleSpec ->
                                val isSelected = selectedCommentBubble == bubbleSpec.id
                                Surface(
                                    onClick = {
                                        val idx = ownerCommentBubbles.indexOfFirst { it.id == bubbleSpec.id }.coerceAtLeast(0)
                                        activePreview = AppearancePreviewRequest(
                                            kind = AppearancePreviewKind.COMMENT_BUBBLE,
                                            initialIndex = idx,
                                            bubbles = ownerCommentBubbles
                                        )
                                    },
                                    color = if (isDarkMode) Color(0xFF1A1230) else Color(0xFFF6F3FD),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.2.dp else 1.dp,
                                        color = if (isSelected) DeepPurplePrimary else bubbleSpec.borderColors.firstOrNull() ?: DeepPurplePrimary.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("owner_comment_bubble_${bubbleSpec.id}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(42.dp)
                                                .megaStyledCommentBubble(
                                                    spec = bubbleSpec,
                                                    isDarkMode = isDarkMode
                                                )
                                                .padding(horizontal = 8.dp)
                                        ) {
                                            Text(
                                                text = "Owner 🔥",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = bubbleSpec.name,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(2 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            } // end if (isGlobalAppearance) for Comment bubbles

            Spacer(modifier = Modifier.height(20.dp))

            // Apply theme button: saves theme + chat bubble (and comment bubble when Global Appearance) and returns
            Button(
                onClick = {
                    val applyAll = onApplyAll
                    if (applyAll != null) {
                        applyAll(selectedPreviewTheme, selectedChatBubble, selectedCommentBubble)
                    } else {
                        onSelectTheme(selectedPreviewTheme)
                        onSelectChatBubble(selectedChatBubble)
                        if (isGlobalAppearance) {
                            onSelectCommentBubble(selectedCommentBubble)
                        }
                    }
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

    val sheetTitle = unlockSheetTitle
    if (sheetTitle != null) {
        val capturedTheme = unlockSheetTheme
        val capturedChatBubble = unlockSheetChatBubble
        val capturedCommentBubble = unlockSheetCommentBubble
        com.example.ui.components.MegaPremiumUnlockBottomSheet(
            title = sheetTitle,
            isDarkMode = isDarkMode,
            previewContent = {
                when {
                    capturedTheme != null -> {
                        ChatWallpaperBackground(
                            chatBackgroundId = capturedTheme.id,
                            isDarkMode = isDarkMode,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.5.dp, DeepPurplePrimary, RoundedCornerShape(18.dp))
                        ) {
                            Text(
                                text = capturedTheme.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            )
                        }
                    }
                    capturedChatBubble != null -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(54.dp)
                                .megaStyledChatBubble(
                                    spec = capturedChatBubble,
                                    isMine = true,
                                    isDarkMode = isDarkMode
                                )
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = capturedChatBubble.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    capturedCommentBubble != null -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(56.dp)
                                .megaStyledCommentBubble(
                                    spec = capturedCommentBubble,
                                    isDarkMode = isDarkMode
                                )
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = capturedCommentBubble.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            },
            onDismiss = {
                unlockSheetTitle = null
                unlockSheetTheme = null
                unlockSheetChatBubble = null
                unlockSheetCommentBubble = null
            },
            onExploreBenefits = {
                unlockSheetTitle = null
                unlockSheetTheme = null
                unlockSheetChatBubble = null
                unlockSheetCommentBubble = null
                onOpenBenefits()
            }
        )
    }
}

/**
 * Full-screen Chat Info / Peep Profile screen with cover photo fade, circular story-ring avatar,
 * collapsing sticky header, themed action buttons (Chat, Search, Voice, Video), Mega Vibe,
 * Streaks, Media, privacy/chat settings, and Report/Block/Delete actions.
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
    onSendSystemMessage: ((String) -> Unit)? = null,
    isChatLocked: Boolean = false,
    isChatHidden: Boolean = false,
    isMediaLocked: Boolean = false,
    onToggleChatLock: ((Boolean) -> Unit)? = null,
    onToggleHideFromChats: ((Boolean) -> Unit)? = null,
    isChatMuted: Boolean = false,
    muteSubtitle: String = "None",
    onMuteClick: (() -> Unit)? = null,
    disappearingDurationSeconds: Int? = null,
    keptMessagesCount: Int = 0,
    onDisappearingClick: (() -> Unit)? = null,
    onKeptMessagesClick: (() -> Unit)? = null,
    scheduledMessagesCount: Int = 0,
    onScheduledMessagesClick: (() -> Unit)? = null,
    remindersCount: Int = 0,
    nextReminderLabel: String? = null,
    onRemindersClick: (() -> Unit)? = null,
    themeSpec: com.example.ui.theme.MegaChatThemeSpec? = null,
    peerUserId: String = "",
    activeStories: List<StoryEntity> = emptyList(),
    onSearchInChat: (() -> Unit)? = null,
    onStartVoiceCall: (() -> Unit)? = null,
    onStartVideoCall: (() -> Unit)? = null,
    onViewStory: ((StoryEntity) -> Unit)? = null,
    onRequireUnlockBeforeAction: ((() -> Unit) -> Unit)? = null,
    isBlocked: Boolean = false,
    isBlockedByMe: Boolean = false,
    onDeleteChat: (() -> Unit)? = null,
    onOpenStreakSettings: (() -> Unit)? = null,
    deletedAtMs: Long = 0L,
    onStartOrbit: (() -> Unit)? = null,
    ongoingPrivateOrbits: List<com.example.orbit.OrbitLivePrivateEntry> = emptyList(),
    onGoToOngoingOrbit: ((List<com.example.orbit.OrbitLivePrivateEntry>) -> Unit)? = null,
    hasSeenOrbitRingBubble: Boolean = true,
    onMarkOrbitRingBubbleSeen: (() -> Unit)? = null,
    isAppForegrounded: Boolean = true,
    isInsideOrbitRoom: Boolean = false
) {
    BackHandler(onBack = onClose)
    var showOptionsMenu by remember { mutableStateOf(false) }
    var editedPeepName by remember(chat.name) { mutableStateOf(chat.name) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var draftNameInput by remember(editedPeepName) { mutableStateOf(editedPeepName) }
    var showSharePeepFullScreen by remember { mutableStateOf(false) }
    var activeFullScreenMediaDrawable by remember { mutableStateOf<String?>(null) }
    var showAllMediaScreen by remember { mutableStateOf(false) }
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
    val isSelfAccount = chat.id == "chat_self" ||
        chat.id == "chat_saved_messages" ||
        chat.id == "saved_messages" ||
        (userProfile.id.isNotBlank() && chat.id == "chat_${userProfile.id}_${userProfile.id}") ||
        editedPeepName.equals("You", ignoreCase = true) ||
        editedPeepName.contains("(You)", ignoreCase = true) ||
        chat.name.equals("You", ignoreCase = true) ||
        chat.name.contains("(You)", ignoreCase = true) ||
        (userProfile.name.isNotBlank() && editedPeepName.equals(userProfile.name, ignoreCase = true)) ||
        (userProfile.fullName.isNotBlank() && editedPeepName.equals(userProfile.fullName, ignoreCase = true)) ||
        (userProfile.handle.isNotBlank() && chat.handle.removePrefix("@").equals(userProfile.handle.removePrefix("@"), ignoreCase = true))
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
                                    onSendSystemMessage?.invoke("You promoted $name to group admin ")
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
                                        text = if (isAdmin) "Admin " else "Promote",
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
                                        isOnline = peep.isOnline,
                                        ownerId = peep.id,
                                        isConnectedPeep = peep.isAdded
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
                                    onSendSystemMessage?.invoke("You promoted $mName to group admin ")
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

    if (showAllMediaScreen && !isMegaAi) {
        ChatAllMediaScreen(
            chatId = chat.id,
            chatName = editedPeepName,
            messages = chatMessages,
            deletedAtMs = deletedAtMs,
            isDarkMode = isDarkMode,
            onClose = { showAllMediaScreen = false }
        )
        return
    }

    if (activeFullScreenMediaDrawable != null) {
        val mediaDrawable = activeFullScreenMediaDrawable!!
        val context = LocalContext.current
        val mediaViewerScope = rememberCoroutineScope()
        val matchingMsg = chatMessages.find { msg ->
            isSharedPhotoOrVideoMessage(msg) &&
                msg.mediaDrawableName.split(",").map { it.trim() }.contains(mediaDrawable)
        } ?: run {
            val isVid = isVideoUrlString(mediaDrawable)
            ChatMessageEntity(
                id = "msg_peep_media_${System.currentTimeMillis()}",
                chatId = chat.id,
                senderName = editedPeepName,
                isFromMe = false,
                text = "",
                mediaType = if (isVid) MessageMediaType.VIDEO.name else MessageMediaType.IMAGE.name,
                mediaTitle = if (isVid) "Video" else "Photo",
                mediaSubtitle = "",
                mediaDrawableName = mediaDrawable,
                timestampText = "12:00",
                createdAt = System.currentTimeMillis()
            )
        }
        FullScreenChatPhotoViewer(
            message = matchingMsg,
            initialPhotoUri = mediaDrawable,
            allChatMessages = chatMessages.filter { isSharedPhotoOrVideoMessage(it) },
            onClose = {
                activeFullScreenMediaDrawable = null
            },
            onSaveToGallery = {
                mediaViewerScope.launch {
                    com.example.ui.components.saveMediaToGallery(
                        context = context,
                        title = "Shared_Media",
                        imageUri = mediaDrawable
                    )
                }
            },
            onSaveActivePhoto = { uri ->
                mediaViewerScope.launch {
                    com.example.ui.components.saveMediaToGallery(
                        context = context,
                        title = "Shared_Media",
                        imageUri = uri
                    )
                }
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
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val scrollState = rememberScrollState()
        val density = LocalDensity.current
        val palette = com.example.ui.components.rememberChatInfoPalette(
            themeSpec = themeSpec,
            isDarkMode = isDarkMode
        )

        val matchedPeep = remember(peeps, chat.id, chat.handle) {
            peeps.find {
                it.linkedChatId == chat.id ||
                    it.id == chat.id ||
                    (chat.handle.isNotBlank() && it.handle.equals(chat.handle, ignoreCase = true))
            }
        }
        val resolvedPeerUuid = remember(isSelfAccount, userProfile.id, peerUserId, chat.id, matchedPeep?.id) {
            when {
                isSelfAccount -> userProfile.id.trim()
                peerUserId.isNotBlank() -> peerUserId.trim().removePrefix("peep_")
                else -> com.example.network.ProfilePicturePrivacyRegistry.extractPeerUuidFromChatId(chat.id)
                    ?.takeIf { it.isNotBlank() }
                    ?: matchedPeep?.id?.removePrefix("peep_").orEmpty()
            }
        }

        // Fresh per-peer header fields fetched from Supabase profiles (NEVER shows current user's cover/Mega Vibe on peer!)
        var freshPeerHeader by remember(resolvedPeerUuid) {
            mutableStateOf<com.example.network.ChatInfoPeerHeaderData?>(null)
        }
        var chatStreak by remember(userProfile.id, resolvedPeerUuid) {
            mutableStateOf<com.example.network.ChatStreakRow?>(null)
        }
        var isStreakMuted by remember(userProfile.id, resolvedPeerUuid) {
            mutableStateOf(
                com.example.network.MutedStreaksCache.loadPeerIds(context, userProfile.id)
                    .contains(resolvedPeerUuid.lowercase())
            )
        }
        var showStoryOptionsSheet by remember { mutableStateOf(false) }
        var showOrbitAndStoryChooserSheet by remember { mutableStateOf(false) }
        var showStreakDetailsSheet by remember { mutableStateOf(false) }
        val chatInfoOrbitAnchorRegistry = remember { com.example.orbit.components.OrbitRingAnchorRegistry() }
        var activeProfilePicViewerItem by remember { mutableStateOf<com.example.ui.components.ViewableMediaItem?>(null) }
        var profilePicLikesCount by remember(resolvedPeerUuid) { mutableStateOf(0) }
        var profilePicLikedByMe by remember(resolvedPeerUuid) { mutableStateOf(false) }

        LaunchedEffect(resolvedPeerUuid, userProfile.id, isMegaAi, chat.isGroup) {
            if (chat.isGroup || isMegaAi) return@LaunchedEffect
            if (com.example.network.SupabaseClient.isValidUuid(resolvedPeerUuid)) {
                val hdr = com.example.network.ChatStreaksApi.fetchFreshPeerHeader(resolvedPeerUuid)
                if (hdr != null) freshPeerHeader = hdr
            }
            if (!isSelfAccount &&
                com.example.network.SupabaseClient.isValidUuid(userProfile.id) &&
                com.example.network.SupabaseClient.isValidUuid(resolvedPeerUuid)
            ) {
                chatStreak = com.example.network.ChatStreaksApi.fetchChatStreak(userProfile.id, resolvedPeerUuid)
                val mutedRemote = com.example.network.ChatStreaksApi.isStreakMuted(userProfile.id, resolvedPeerUuid)
                isStreakMuted = mutedRemote
                val cached = com.example.network.MutedStreaksCache.loadPeerIds(context, userProfile.id).toMutableSet()
                if (mutedRemote) cached.add(resolvedPeerUuid.lowercase()) else cached.remove(resolvedPeerUuid.lowercase())
                com.example.network.MutedStreaksCache.savePeerIds(context, userProfile.id, cached)
            }
        }

        val effectiveCoverUrl = remember(isSelfAccount, userProfile.coverUrl, freshPeerHeader?.coverUrl, matchedPeep?.coverUrl) {
            when {
                isSelfAccount -> freshPeerHeader?.coverUrl?.ifBlank { userProfile.coverUrl } ?: userProfile.coverUrl
                else -> freshPeerHeader?.coverUrl?.ifBlank { matchedPeep?.coverUrl.orEmpty() }
                    ?: matchedPeep?.coverUrl.orEmpty()
            }
        }
        val effectiveMegaVibe = remember(isSelfAccount, userProfile.megaVibe, freshPeerHeader?.megaVibe, isMegaAi) {
            when {
                isMegaAi -> ""
                isSelfAccount -> freshPeerHeader?.megaVibe ?: userProfile.megaVibe
                else -> freshPeerHeader?.megaVibe.orEmpty()
            }
        }
        val effectiveShowStreaks = remember(isSelfAccount, userProfile.showStreaks, freshPeerHeader?.showStreaks) {
            when {
                isSelfAccount -> freshPeerHeader?.showStreaks ?: userProfile.showStreaks
                else -> (freshPeerHeader?.showStreaks ?: true) && userProfile.showStreaks
            }
        }

        val effectiveAvatar = remember(chat.avatarResName, freshPeerHeader?.avatarUrl) {
            val remote = freshPeerHeader?.avatarUrl?.trim().orEmpty()
            val base = chat.avatarResName.takeIf { it.isNotBlank() && it != "GROUP" && it != "AI" }.orEmpty()
            remote.ifBlank { base }
        }

        val handle = if (chat.handle.isNotBlank()) {
            if (chat.handle.startsWith("@")) chat.handle else "@${chat.handle}"
        } else {
            "@${chat.name.lowercase().replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }}"
        }
        val normHandle = handle.removePrefix("@").trim().lowercase()
        val normName = editedPeepName.trim().lowercase()
        val myNormId = userProfile.id.trim()
        val myNormHandle = userProfile.handle.removePrefix("@").trim().lowercase()

        // Live active stories for THIS exact user (matches Chats list ring rule)
        val matchingStories = remember(activeStories, resolvedPeerUuid, normHandle, normName, isSelfAccount, myNormId, myNormHandle, chat.isGroup) {
            if (chat.isGroup || isMegaAi) emptyList()
            else {
                val nowMs = System.currentTimeMillis()
                activeStories.filter { st ->
                    st.isActive && !com.example.data.isStoryExpired(st.expiresAt, nowMs) && run {
                        if (isSelfAccount) {
                            com.example.data.isSelfStoryEntity(st, myNormId, myNormHandle, userProfile.name)
                        } else {
                            val stUid = st.userId.removePrefix("peep_").trim()
                            val stHandle = st.userHandle.removePrefix("@").trim().lowercase()
                            val stName = st.userName.replace("(You)", "").replace("Your Story", "").trim().lowercase()
                            (resolvedPeerUuid.isNotBlank() && stUid.equals(resolvedPeerUuid, ignoreCase = true)) ||
                                (normHandle.isNotBlank() && stHandle == normHandle) ||
                                (normName.isNotBlank() && stName == normName)
                        }
                    }
                }
            }
        }
        val hasActiveStory = !chat.isGroup && !isMegaAi && matchingStories.isNotEmpty()
        val isStoryViewed = matchingStories.isNotEmpty() && matchingStories.all { it.isViewed }
        val hasOngoingOrbit = !chat.isGroup && !isMegaAi && !isSelfAccount && ongoingPrivateOrbits.isNotEmpty()
        val isAccountVerified = !chat.isGroup && (
            matchedPeep?.isVerified == true ||
                freshPeerHeader?.isVerified == true ||
                isMegaAi ||
                chat.isVerified
            )
        val isOwnerOverride: Boolean? = when {
            chat.isGroup -> false
            freshPeerHeader?.isOwner == true -> true
            matchedPeep?.isOwner == true -> true
            isSelfAccount && userProfile.isOwner -> true
            else -> null
        }

        val runGuarded: (() -> Unit) -> Unit = { action ->
            if (onRequireUnlockBeforeAction != null) {
                onRequireUnlockBeforeAction(action)
            } else {
                action()
            }
        }

        val openDirectProfilePictureViewer: () -> Unit = {
            if (effectiveAvatar.isNotBlank()) {
                val resolvedDrawable = resolveDrawableId(effectiveAvatar.removePrefix("drawable://"))
                val isUri = effectiveAvatar.startsWith("http://") ||
                    effectiveAvatar.startsWith("https://") ||
                    effectiveAvatar.startsWith("content://") ||
                    effectiveAvatar.startsWith("file://") ||
                    effectiveAvatar.startsWith("drawable://")
                val ownerIdForLikes = resolvedPeerUuid
                if (com.example.network.SupabaseClient.isValidUuid(ownerIdForLikes)) {
                    scope.launch {
                        com.example.network.ProfilePrivacyAndLikesApi.fetchProfilePictureLikes(
                            profileId = ownerIdForLikes,
                            viewerId = userProfile.id
                        ).onSuccess { snap ->
                            profilePicLikesCount = snap.count
                            profilePicLikedByMe = snap.likedByMe
                        }
                    }
                }
                activeProfilePicViewerItem = com.example.ui.components.ViewableMediaItem(
                    id = "avatar_${ownerIdForLikes.ifBlank { chat.id }}",
                    title = editedPeepName,
                    caption = "",
                    authorName = editedPeepName,
                    authorHandle = handle,
                    authorAvatarResName = effectiveAvatar,
                    locationOrSubtitle = "",
                    drawableResId = resolvedDrawable,
                    imageUri = if (isUri) effectiveAvatar else "",
                    initialLikesCount = profilePicLikesCount,
                    isProfilePicture = true,
                    isVerified = isAccountVerified
                )
            }
        }

        val handleAvatarTap: () -> Unit = {
            runGuarded {
                if (chat.isGroup) {
                    openDirectProfilePictureViewer()
                } else if (hasActiveStory && hasOngoingOrbit && onGoToOngoingOrbit != null) {
                    onMarkOrbitRingBubbleSeen?.invoke()
                    showOrbitAndStoryChooserSheet = true
                } else if (hasOngoingOrbit && onGoToOngoingOrbit != null) {
                    onMarkOrbitRingBubbleSeen?.invoke()
                    onGoToOngoingOrbit(ongoingPrivateOrbits)
                } else if (hasActiveStory) {
                    showStoryOptionsSheet = true
                } else {
                    openDirectProfilePictureViewer()
                }
            }
        }

        // Collapse calculation driven smoothly by scrollState
        val collapseRangePx = with(density) { 150.dp.toPx() }
        val collapseFraction = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
        val expandedAvatarScale = (1f - (collapseFraction * 0.42f)).coerceIn(0.58f, 1f)
        val expandedAvatarAlpha = (1f - ((collapseFraction - 0.35f) / 0.35f)).coerceIn(0f, 1f)

        Surface(
            color = palette.background,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("peep_profile_detail_screen")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                ) {
                    // 1. Cover Photo (184dp full width) + Smooth Blurry Fade into Mode Background + Overlapping Perfect Circle Avatar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(248.dp)
                    ) {
                        com.example.ui.components.ChatInfoCoverBanner(
                            coverUrl = effectiveCoverUrl,
                            updatedAt = freshPeerHeader?.updatedAt,
                            palette = palette,
                            height = 188.dp,
                            parallaxOffsetPx = -(scrollState.value * 0.32f),
                            coverAlpha = (1f - (collapseFraction * 0.65f)).coerceIn(0.25f, 1f),
                            modifier = Modifier.align(Alignment.TopCenter)
                        )

                        // Centered large circular avatar overlapping blurred cover bottom
                        com.example.ui.components.ChatInfoCircularAvatar(
                            avatarResName = effectiveAvatar,
                            name = editedPeepName,
                            outerSize = 126.dp,
                            ringWidth = 3.5.dp,
                            separationPadding = 3.5.dp,
                            hasActiveStory = hasActiveStory,
                            isStoryViewed = isStoryViewed,
                            isAiBot = isMegaAi,
                            isGroup = chat.isGroup,
                            groupInitials = chat.groupMemberInitials,
                            ownerId = if (!chat.isGroup && !isMegaAi) resolvedPeerUuid.ifBlank { null } else null,
                            isOwnProfileMedia = isSelfAccount,
                            updatedAt = freshPeerHeader?.updatedAt,
                            palette = palette,
                            onClick = handleAvatarTap,
                            hasOngoingOrbit = hasOngoingOrbit,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            showOrbitLiveBadge = true,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .orbitLiveRingAnchor(
                                    registry = chatInfoOrbitAnchorRegistry,
                                    anchorKey = "chat_info_${resolvedPeerUuid.ifBlank { chat.id }}",
                                    active = hasOngoingOrbit && collapseFraction < 0.55f && !isMediaLocked,
                                    peerUserId = resolvedPeerUuid,
                                    displayName = editedPeepName,
                                    hasStoryAndOrbit = hasActiveStory && hasOngoingOrbit,
                                    surfacePriority = com.example.orbit.components.OrbitRingSurfacePriority.CHAT_INFO_AVATAR,
                                    entries = ongoingPrivateOrbits,
                                    isLocked = isMediaLocked
                                )
                                .graphicsLayer {
                                    scaleX = expandedAvatarScale
                                    scaleY = expandedAvatarScale
                                    alpha = expandedAvatarAlpha
                                    translationY = collapseFraction * 12f
                                }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. Centered Name + Verified / Owner Badge
                    com.example.ui.components.OwnerNameBadge(
                        name = editedPeepName,
                        isVerified = isAccountVerified,
                        handle = handle,
                        isOwnerOverride = isOwnerOverride,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        badgeSize = 20.dp,
                        badgeLeadingSpacing = 6.dp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        horizontalArrangement = Arrangement.Center,
                        textTestTag = "peep_profile_name",
                        verifiedTestTag = "peep_profile_verified_badge",
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 24.dp)
                    )

                    // 3. @username centered under name (or member count for groups)
                    if (!chat.isGroup) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = handle,
                            fontSize = 14.5.sp,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(horizontal = 24.dp)
                                .testTag("peep_profile_handle")
                        )
                    } else {
                        val totalGroupMembers = actualGroupMembers.size
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (totalGroupMembers == 1) "1 member" else "$totalGroupMembers members",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.secondaryText,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("peep_profile_status")
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 4. 4 Equal Circular Actions: Chat, Search, Voice (phone icon), Video (camera)
                    // Replaces big purple Message button for 1:1 chats!
                    val primaryOrbitEntry = ongoingPrivateOrbits.firstOrNull()
                    val orbitActionLabel = when {
                        !hasOngoingOrbit -> "Orbit"
                        primaryOrbitEntry?.isUserHost == true || primaryOrbitEntry?.selfStatus == "left" -> "Rejoin Orbit"
                        else -> "Join Orbit"
                    }
                    com.example.ui.components.ChatInfoActionsRow(
                        palette = palette,
                        showCallButtons = !isMegaAi && !isSelfAccount,
                        onOrbit = if (!isMegaAi && !isSelfAccount && !chat.isGroup && (onStartOrbit != null || (hasOngoingOrbit && onGoToOngoingOrbit != null))) {
                            {
                                runGuarded {
                                    if (hasOngoingOrbit && onGoToOngoingOrbit != null) {
                                        onMarkOrbitRingBubbleSeen?.invoke()
                                        onGoToOngoingOrbit(ongoingPrivateOrbits)
                                    } else {
                                        onStartOrbit?.invoke()
                                    }
                                }
                            }
                        } else null,
                        orbitLabel = orbitActionLabel,
                        hasLiveOrbit = hasOngoingOrbit,
                        isDataSaverEnabled = userProfile.isDataSaverEnabled,
                        onChat = {
                            runGuarded { onMessage() }
                        },
                        onSearch = {
                            runGuarded {
                                if (onSearchInChat != null) {
                                    onSearchInChat()
                                } else {
                                    onMessage()
                                }
                            }
                        },
                        onVoiceCall = {
                            runGuarded {
                                if (isBlockedByMe) {
                                    Toast.makeText(context, "You blocked this user. Unblock to call.", Toast.LENGTH_SHORT).show()
                                } else if (isBlocked) {
                                    Toast.makeText(context, "You can't call this user.", Toast.LENGTH_SHORT).show()
                                } else if (onStartVoiceCall != null) {
                                    onStartVoiceCall()
                                } else {
                                    onMessage()
                                }
                            }
                        },
                        onVideoCall = {
                            runGuarded {
                                if (isBlockedByMe) {
                                    Toast.makeText(context, "You blocked this user. Unblock to call.", Toast.LENGTH_SHORT).show()
                                } else if (isBlocked) {
                                    Toast.makeText(context, "You can't call this user.", Toast.LENGTH_SHORT).show()
                                } else if (onStartVideoCall != null) {
                                    onStartVideoCall()
                                } else {
                                    onMessage()
                                }
                            }
                        }
                    )

                    if (chat.isGroup) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showAddMembersFullScreen = true },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.themeAccent),
                                shape = RoundedCornerShape(26.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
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
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            OutlinedButton(
                                onClick = { showGroupInviteLinkModal = true },
                                shape = RoundedCornerShape(26.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.actionIconTint),
                                border = BorderStroke(1.2.dp, palette.actionIconTint.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("group_invite_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    tint = palette.actionIconTint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Invite",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.actionIconTint
                                )
                            }
                        }
                    }

                    // 5. Mega Vibe (ONLY in Chat info, completely separate from Bio; hidden if empty!)
                    if (!chat.isGroup && !isMegaAi && effectiveMegaVibe.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        com.example.ui.components.ChatInfoMegaVibeSection(
                            megaVibe = effectiveMegaVibe,
                            palette = palette
                        )
                    } else if (isMegaAi) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = "About",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.secondaryText,
                                modifier = Modifier.testTag("peep_profile_about_title")
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Ask MegaAI Copilot anything",
                                fontSize = 15.sp,
                                color = palette.primaryText,
                                lineHeight = 21.sp,
                                modifier = Modifier.testTag("peep_profile_about_text")
                            )
                        }
                    } else if (chat.isGroup && chat.groupAbout.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = "Description",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.secondaryText
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = remember(chat.groupAbout) {
                                    com.example.ui.components.formatMegaRichText(chat.groupAbout)
                                },
                                fontSize = 15.sp,
                                color = palette.primaryText,
                                lineHeight = 21.sp
                            )
                        }
                    }

                    if (!isMegaAi) {
                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(thickness = 0.6.dp, color = palette.divider)
                    Spacer(modifier = Modifier.height(14.dp))

                    // Rest of content padded cleanly at 20dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {

            // 8. Media Section: Photos, Videos, Voice notes, Links strictly filtered for this user & chat
            val chatAllMediaData = remember(chat.id, chatMessages, deletedAtMs) {
                buildChatAllMediaData(chatMessages, chat.id, deletedAtMs)
            }
            val openAllMediaGuarded: () -> Unit = {
                if (isMediaLocked && onRequireUnlockBeforeAction != null) {
                    onRequireUnlockBeforeAction { showAllMediaScreen = true }
                } else {
                    showAllMediaScreen = true
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { openAllMediaGuarded() }
                        .padding(vertical = 4.dp)
                        .testTag("peep_profile_media_header_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Media",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText,
                        modifier = Modifier.testTag("peep_profile_media_title")
                    )
                    Text(
                        text = if (isMediaLocked) ">" else "${chatAllMediaData.totalCount} ${if (chatAllMediaData.totalCount == 1) "item" else "items"} >",
                        fontSize = 13.5.sp,
                        color = palette.secondaryText,
                        modifier = Modifier.testTag("peep_profile_media_count")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isMediaLocked) {
                    Surface(
                        color = palette.actionCircleBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { openAllMediaGuarded() }
                            .testTag("peep_profile_media_locked_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Locked media",
                                tint = palette.actionIconTint,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Unlock to view media",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.actionIconTint
                            )
                        }
                    }
                } else if (chatAllMediaData.previewPhotosAndVideos.isEmpty()) {
                    Surface(
                        color = if (isDarkMode) Color(0xFF1A1230) else Color(0xFFF5F3FF),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { openAllMediaGuarded() }
                    ) {
                        Text(
                            text = if (chatAllMediaData.totalCount > 0) {
                                "Tap to view ${chatAllMediaData.totalCount} shared ${if (chatAllMediaData.totalCount == 1) "item" else "items"}"
                            } else {
                                "No media shared in this chat yet"
                            },
                            fontSize = 13.sp,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    val previewItems = chatAllMediaData.previewPhotosAndVideos
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("peep_profile_media_scrollable_row")
                    ) {
                        previewItems.forEach { entry ->
                            val isVid = entry.isVideo
                            val thumbSource = if (isVid) (entry.thumbnailUrl ?: entry.url) else entry.url
                            val resId = resolveDrawableId(thumbSource.removePrefix("drawable://"))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.1f))
                                    .clickable {
                                        if (isMediaLocked && onRequireUnlockBeforeAction != null) {
                                            onRequireUnlockBeforeAction { activeFullScreenMediaDrawable = entry.url }
                                        } else {
                                            activeFullScreenMediaDrawable = entry.url
                                        }
                                    }
                                    .testTag("peep_profile_media_${entry.id}")
                            ) {
                                if (resId != null) {
                                    Image(
                                        painter = painterResource(id = resId),
                                        contentDescription = if (isVid) "Shared video" else "Shared photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    AsyncImage(
                                        model = thumbSource,
                                        contentDescription = if (isVid) "Shared video" else "Shared photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (isVid) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.55f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Play video",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                        repeat(3 - previewItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } // End Media section Column
            } // Close padded Column around Media
            } // End !isMegaAi Media guard

            if (chat.isGroup) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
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
                            text = "Exit group",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.destructiveRed
                        )
                    }
                }
                } // End group padded Column
            } else if (!isMegaAi && !isSelfAccount) {
                Spacer(modifier = Modifier.height(10.dp))
                // Streak section (below Media, above Mute notifications; hidden when show_streaks=false or no row)
                com.example.ui.components.ChatInfoStreakSection(
                    streak = chatStreak,
                    showStreaks = effectiveShowStreaks,
                    currentUserId = userProfile.id,
                    peerName = editedPeepName,
                    isStreakMuted = isStreakMuted,
                    palette = palette,
                    onOpenDetails = { showStreakDetailsSheet = true },
                    onToggleMuteStreak = { desiredMute ->
                        isStreakMuted = desiredMute
                        val targetPeer = resolvedPeerUuid
                        scope.launch {
                            val ok = com.example.network.ChatStreaksApi.setStreakMuted(
                                userId = userProfile.id,
                                peerId = targetPeer,
                                muted = desiredMute
                            )
                            if (ok) {
                                val cached = com.example.network.MutedStreaksCache.loadPeerIds(context, userProfile.id).toMutableSet()
                                if (desiredMute) cached.add(targetPeer.lowercase()) else cached.remove(targetPeer.lowercase())
                                com.example.network.MutedStreaksCache.savePeerIds(context, userProfile.id, cached)
                                com.example.network.MutedStreaksEventBus.emit(targetPeer)
                                Toast.makeText(
                                    context,
                                    if (desiredMute) "Streak reminders muted for $editedPeepName" else "Streak reminders turned on for $editedPeepName",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                isStreakMuted = !desiredMute
                                Toast.makeText(context, "Could not update streak reminders", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                Spacer(modifier = Modifier.height(10.dp))

                // Mute notifications row
                if (onMuteClick != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMuteClick() }
                            .padding(vertical = 10.dp)
                            .testTag("chat_info_mute_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isChatMuted) Icons.Filled.NotificationsOff else Icons.Filled.Notifications,
                            contentDescription = "Mute notifications",
                            tint = palette.actionIconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mute notifications",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primaryText
                            )
                            Text(
                                text = muteSubtitle.ifBlank { "None" },
                                fontSize = 12.5.sp,
                                color = palette.secondaryText
                            )
                        }
                    }
                }

                // Chat Lock toggle (exact order after Media — NO Groups in common, NO gap)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("chat_info_lock_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = palette.actionIconTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chat Lock",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText
                        )
                        Text(
                            text = "Lock this chat with fingerprint or PIN",
                            fontSize = 12.5.sp,
                            color = palette.secondaryText
                        )
                    }
                    Switch(
                        checked = isChatLocked,
                        onCheckedChange = { desired -> onToggleChatLock?.invoke(desired) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.themeAccent,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = palette.toggleOffTrack
                        ),
                        modifier = Modifier.testTag("chat_info_lock_toggle")
                    )
                }

                // Hide from Chats toggle (disabled grey when Chat Lock OFF)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("chat_info_hide_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = if (isChatLocked) palette.actionIconTint else palette.secondaryText.copy(alpha = 0.5f),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hide from Chats",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isChatLocked) palette.primaryText else palette.secondaryText.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Only show after typing secret code in search",
                            fontSize = 12.5.sp,
                            color = if (isChatLocked) palette.secondaryText else palette.secondaryText.copy(alpha = 0.5f)
                        )
                    }
                    Switch(
                        checked = isChatLocked && isChatHidden,
                        enabled = isChatLocked,
                        onCheckedChange = { desired -> onToggleHideFromChats?.invoke(desired) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.themeAccent,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = palette.toggleOffTrack
                        ),
                        modifier = Modifier.testTag("chat_info_hide_toggle")
                    )
                }

                // Disappearing messages row (exact order after Hide from Chats — theme Timer vector icon)
                if (onDisappearingClick != null) {
                    val disappLabel = com.example.network.formatDisappearingShort(disappearingDurationSeconds)
                    val isDisappOn = disappearingDurationSeconds != null && disappearingDurationSeconds > 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDisappearingClick() }
                            .padding(vertical = 12.dp)
                            .testTag("chat_info_disappearing_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.Timer,
                            contentDescription = "Disappearing messages",
                            tint = palette.actionIconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Disappearing messages",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = disappLabel,
                            fontSize = 13.5.sp,
                            fontWeight = if (isDisappOn) FontWeight.Bold else FontWeight.Medium,
                            color = if (isDisappOn) palette.actionIconTint else palette.secondaryText
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Kept messages row (exact order after Disappearing messages — theme Bookmark outline vector icon)
                if (onKeptMessagesClick != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onKeptMessagesClick() }
                            .padding(vertical = 12.dp)
                            .testTag("chat_info_kept_messages_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.BookmarkBorder,
                            contentDescription = "Kept messages",
                            tint = palette.actionIconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Kept messages",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        if (keptMessagesCount > 0) {
                            Text(
                                text = keptMessagesCount.toString(),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.secondaryText
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Scheduled messages row (shows count and opens full screen scheduled messages)
                if (onScheduledMessagesClick != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onScheduledMessagesClick() }
                            .padding(vertical = 12.dp)
                            .testTag("chat_info_scheduled_messages_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.Schedule,
                            contentDescription = "Scheduled messages",
                            tint = palette.actionIconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Scheduled messages",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        if (scheduledMessagesCount > 0) {
                            Text(
                                text = scheduledMessagesCount.toString(),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.secondaryText
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Reminders row (exact existing row style, purple pending count badge + next time subtitle)
                if (onRemindersClick != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isMediaLocked && onRequireUnlockBeforeAction != null) {
                                    onRequireUnlockBeforeAction { onRemindersClick() }
                                } else {
                                    onRemindersClick()
                                }
                            }
                            .padding(vertical = 12.dp)
                            .testTag("chat_info_reminders_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.NotificationsActive,
                            contentDescription = "Reminders",
                            tint = palette.actionIconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reminders",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primaryText
                            )
                            Text(
                                text = if (remindersCount > 0 && !nextReminderLabel.isNullOrBlank()) nextReminderLabel else "None",
                                fontSize = 12.5.sp,
                                color = palette.secondaryText
                            )
                        }
                        if (remindersCount > 0) {
                            Surface(
                                color = DeepPurplePrimary,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = remindersCount.toString(),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Report & Block Actions (hidden for MegaAI Copilot and self account)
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
                            tint = palette.destructiveRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Report $editedPeepName",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.destructiveRed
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
                            tint = palette.destructiveRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Block $editedPeepName",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.destructiveRed
                        )
                    }
                }

                if (onDeleteChat != null) {
                    Surface(
                        onClick = onDeleteChat,
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("peep_profile_delete_chat_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                tint = palette.destructiveRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Delete chat",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.destructiveRed
                            )
                        }
                    }
                }
    }
            Spacer(modifier = Modifier.height(24.dp))
                } // End else-if padded Column
            }

                } // End verticalScroll Column

                // Sticky Collapsing Header overlay (top-left back arrow ONLY + compact avatar + name + @username on scroll)
                com.example.ui.components.ChatInfoStickyCollapsedHeader(
                    collapseFraction = collapseFraction,
                    displayName = editedPeepName,
                    handle = handle,
                    avatarResName = effectiveAvatar,
                    hasActiveStory = hasActiveStory,
                    isStoryViewed = isStoryViewed,
                    isVerified = isAccountVerified,
                    isOwnerOverride = isOwnerOverride,
                    isAiBot = isMegaAi,
                    isGroup = chat.isGroup,
                    groupInitials = chat.groupMemberInitials,
                    ownerId = if (!chat.isGroup && !isMegaAi) resolvedPeerUuid.ifBlank { null } else null,
                    isOwnProfileMedia = isSelfAccount,
                    updatedAt = freshPeerHeader?.updatedAt,
                    palette = palette,
                    onBack = onClose,
                    onAvatarClick = handleAvatarTap,
                    onTitleClick = {
                        scope.launch { scrollState.animateScrollTo(0) }
                    },
                    hasOngoingOrbit = hasOngoingOrbit,
                    isDataSaverEnabled = userProfile.isDataSaverEnabled,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                val showChatInfoBubble = !hasSeenOrbitRingBubble &&
                    isAppForegrounded &&
                    !isInsideOrbitRoom &&
                    hasOngoingOrbit &&
                    !isMediaLocked &&
                    !showStoryOptionsSheet &&
                    !showOrbitAndStoryChooserSheet &&
                    activeProfilePicViewerItem == null &&
                    !showStreakDetailsSheet &&
                    onGoToOngoingOrbit != null
                if (showChatInfoBubble) {
                    val chatInfoBubbleTarget = chatInfoOrbitAnchorRegistry.pickBestVisibleTarget(null)
                    com.example.orbit.components.OrbitFirstTimeLearningBubbleHost(
                        visible = true,
                        target = chatInfoBubbleTarget,
                        fallbackPeerName = editedPeepName,
                        fallbackHasStoryAndOrbit = hasActiveStory && hasOngoingOrbit,
                        isDarkMode = isDarkMode,
                        isDataSaverEnabled = userProfile.isDataSaverEnabled,
                        containerWindowRect = null,
                        bottomInsetForFallback = 24.dp,
                        onDismissMarkSeen = { onMarkOrbitRingBubbleSeen?.invoke() },
                        onTapTarget = {
                            if (hasActiveStory && hasOngoingOrbit) {
                                showOrbitAndStoryChooserSheet = true
                            } else {
                                onGoToOngoingOrbit?.invoke(ongoingPrivateOrbits)
                            }
                        }
                    )
                }
            }
        }

        // Story + Orbit 2-option chooser sheet when BOTH exist
        if (showOrbitAndStoryChooserSheet && onGoToOngoingOrbit != null) {
            com.example.orbit.components.OrbitStoryAndRoomChooserSheet(
                peerName = editedPeepName,
                isDarkMode = isDarkMode,
                onViewStory = {
                    val target = matchingStories.firstOrNull { !it.isViewed } ?: matchingStories.firstOrNull()
                    if (target != null) {
                        onViewStory?.invoke(target)
                    }
                },
                onGoToOrbit = {
                    onGoToOngoingOrbit(ongoingPrivateOrbits)
                },
                onDismiss = { showOrbitAndStoryChooserSheet = false }
            )
        }

        // Story options bottom sheet (View story / View profile picture / Cancel)
        if (showStoryOptionsSheet) {
            com.example.ui.components.ChatInfoStoryOptionsSheet(
                palette = palette,
                onViewStory = {
                    val target = matchingStories.firstOrNull { !it.isViewed } ?: matchingStories.firstOrNull()
                    if (target != null) {
                        onViewStory?.invoke(target)
                    }
                },
                onViewProfilePicture = {
                    openDirectProfilePictureViewer()
                },
                onDismiss = { showStoryOptionsSheet = false }
            )
        }

        // Streak details bottom sheet
        var showShareStreakFromChatInfo by remember { mutableStateOf(false) }
        if (showStreakDetailsSheet) {
            com.example.ui.components.StreakDetailsModalSheet(
                streak = chatStreak,
                currentUserId = userProfile.id,
                myName = userProfile.name,
                myAvatar = userProfile.avatarResName,
                peerName = editedPeepName,
                peerAvatar = chat.avatarResName,
                peerUserId = resolvedPeerUuid,
                peerIsVerified = chat.isVerified || matchedPeep?.isVerified == true,
                peerIsOwner = matchedPeep?.isOwner == true,
                isDarkMode = isDarkMode,
                isStreakMuted = isStreakMuted,
                onSendMessage = {
                    showStreakDetailsSheet = false
                    onMessage()
                },
                onShareStreak = {
                    if (chatStreak != null) {
                        showStreakDetailsSheet = false
                        showShareStreakFromChatInfo = true
                    }
                },
                onToggleMuteStreak = {
                    val desiredMute = !isStreakMuted
                    isStreakMuted = desiredMute
                    val targetPeer = resolvedPeerUuid
                    scope.launch {
                        val ok = com.example.network.ChatStreaksApi.setStreakMuted(
                            userId = userProfile.id,
                            peerId = targetPeer,
                            muted = desiredMute
                        )
                        if (ok) {
                            val cached = com.example.network.MutedStreaksCache.loadPeerIds(context, userProfile.id).toMutableSet()
                            if (desiredMute) cached.add(targetPeer.lowercase()) else cached.remove(targetPeer.lowercase())
                            com.example.network.MutedStreaksCache.savePeerIds(context, userProfile.id, cached)
                            com.example.network.MutedStreaksEventBus.emit(targetPeer)
                            Toast.makeText(
                                context,
                                if (desiredMute) "Streak reminders muted for $editedPeepName" else "Streak reminders turned on for $editedPeepName",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            isStreakMuted = !desiredMute
                            Toast.makeText(context, "Could not update streak reminders", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onOpenStreakSettings = {
                    showStreakDetailsSheet = false
                    onOpenStreakSettings?.invoke()
                },
                onDismiss = { showStreakDetailsSheet = false }
            )
        }
        if (showShareStreakFromChatInfo && chatStreak != null) {
            val s = chatStreak!!
            com.example.ui.components.ShareStreakOrBadgeModalSheet(
                title = "${s.streak_count} day streak with $editedPeepName",
                subtitle = "Keep the flame alive on MegaChat Go",
                shareText = "${s.streak_count} day streak with $editedPeepName on MegaChat Go",
                isDarkMode = isDarkMode,
                myAvatar = userProfile.avatarResName,
                myName = userProfile.name,
                peerAvatar = chat.avatarResName,
                peerName = editedPeepName,
                streakCount = s.streak_count,
                onDismiss = { showShareStreakFromChatInfo = false }
            )
        }

        // Full-screen profile picture viewer with real Supabase likes
        activeProfilePicViewerItem?.let { picItem ->
            com.example.ui.components.FullScreenMediaViewerModal(
                item = picItem,
                isLiked = profilePicLikedByMe,
                likesCount = profilePicLikesCount,
                onToggleLike = {
                    val ownerIdForLikes = resolvedPeerUuid
                    if (com.example.network.SupabaseClient.isValidUuid(ownerIdForLikes)) {
                        val prevLiked = profilePicLikedByMe
                        val prevCount = profilePicLikesCount
                        val nowLiked = !prevLiked
                        profilePicLikedByMe = nowLiked
                        profilePicLikesCount = (if (nowLiked) prevCount + 1 else prevCount - 1).coerceAtLeast(0)
                        scope.launch {
                            val res = if (nowLiked) {
                                com.example.network.ProfilePrivacyAndLikesApi.likeProfilePicture(
                                    profileId = ownerIdForLikes,
                                    likerId = userProfile.id
                                )
                            } else {
                                com.example.network.ProfilePrivacyAndLikesApi.unlikeProfilePicture(
                                    profileId = ownerIdForLikes,
                                    likerId = userProfile.id
                                )
                            }
                            res.onFailure {
                                profilePicLikedByMe = prevLiked
                                profilePicLikesCount = prevCount
                                Toast.makeText(context, "Could not update like", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                onDismiss = { activeProfilePicViewerItem = null },
                isOwnProfilePicture = isSelfAccount
            )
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
            },
            title = {
                Text(
                    text = "Submit report for review?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = DeepPurplePrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "The last 5 messages from this chat will be attached as evidence to help review this report.",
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
                    Text("Send Report", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLynoReviewAlert = false }) {
                    Text("Cancel")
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
                .verticalScroll(rememberScrollState())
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
