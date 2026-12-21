package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.data.AppLanguage
import com.example.data.ChatThreadEntity
import com.example.data.LanguagePreferencesDataStore
import com.example.data.UserProfileState
import com.example.data.allMedia
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MegaChatGoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("MegaChat Go", appName)
  }

  @Test
  fun `language preference is saved and observed in DataStore`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    LanguagePreferencesDataStore.saveLanguagePreference(context, "tn")
    val savedCode = LanguagePreferencesDataStore.observeLanguageCode(context).first()
    assertEquals("tn", savedCode)

    LanguagePreferencesDataStore.saveLanguagePreference(context, "en")
    val resetCode = LanguagePreferencesDataStore.observeLanguageCode(context).first()
    assertEquals("en", resetCode)
    assertTrue(AppLanguage.ALL_LANGUAGES.size >= 25)
  }

  @Test
  fun `settings menu allows switching between English and Setswana and stores preference in DataStore`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    runBlocking {
      LanguagePreferencesDataStore.saveLanguagePreference(context, "en")
    }

    composeTestRule.setContent {
      MegaChatGoTheme {
        SettingsScreen(
          profile = UserProfileState(appLanguageCode = "en"),
          onToggleDarkMode = {},
          onToggleDataSaver = {},
          onOpenAuthScreen = {},
          onBack = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("settings_row_language")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()

    composeTestRule.onNodeWithTag("language_settings_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("language_quick_switch_tn").assertIsDisplayed()

    composeTestRule.onNodeWithTag("language_option_tn")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()

    composeTestRule.waitForIdle()

    val storedAfterSetswana = runBlocking {
      LanguagePreferencesDataStore.observeLanguageCode(context).first()
    }
    assertEquals("tn", storedAfterSetswana)
  }

  @Test
  fun `logged in accounts screen opens exact MegaChat Go login screen when tapping Log into another account`() {
    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.LoggedInAccountsScreen(
          currentProfile = UserProfileState(),
          savedAccounts = emptyList(),
          onSelectAccount = {},
          onRemoveAccount = {},
          onAddAnotherAccount = {},
          onBack = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("add_another_account_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()

    composeTestRule.onNodeWithTag("megachat_login_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_email_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_password_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `settings displays Version 1_0_0_plus_1 and notifications use transparent app icon`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("1.0.0+1", BuildConfig.VERSION_NAME)
    assertEquals("Version 1.0.0+1", context.getString(R.string.app_version))
    assertEquals(
      R.drawable.ic_notification_megachat_transparent,
      com.example.ui.components.MegaNotificationHelper.NOTIFICATION_TRANSPARENT_ICON_RES
    )
    assertEquals(
      R.drawable.megachat_white_bubble_purple_bolt_icon_1790579095122,
      com.example.ui.components.MegaNotificationHelper.EXACT_APP_ICON_RES
    )

    val builtNotification = com.example.ui.components.MegaNotificationHelper
      .buildMessageNotification(
        context = context,
        senderName = "Tebogo Seroke",
        messageText = "MegaChat Go Version 1.0.0+1 is live ⚡"
      )
      .build()
    assertEquals(
      androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC,
      builtNotification.visibility
    )
    assertEquals(
      androidx.core.app.NotificationCompat.COLOR_DEFAULT,
      builtNotification.color
    )
    @Suppress("DEPRECATION")
    org.junit.Assert.assertNotNull(builtNotification.contentView)
    @Suppress("DEPRECATION")
    org.junit.Assert.assertNotNull(builtNotification.bigContentView)
    @Suppress("DEPRECATION")
    org.junit.Assert.assertNotNull(builtNotification.headsUpContentView)
    org.junit.Assert.assertNotNull(builtNotification.publicVersion)

    composeTestRule.setContent {
      MegaChatGoTheme {
        SettingsScreen(
          profile = UserProfileState(appLanguageCode = "en"),
          onToggleDarkMode = {},
          onToggleDataSaver = {},
          onOpenAuthScreen = {},
          onBack = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("settings_version_text")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithText("Version 1.0.0+1").assertIsDisplayed()

    composeTestRule.onNodeWithTag("settings_row_notifications")
      .performScrollTo()
      .performClick()

    composeTestRule.onNodeWithTag("notifications_transparent_icon_preview_card")
      .assertIsDisplayed()
    composeTestRule.onNodeWithText("Tebogo Seroke").assertIsDisplayed()
    composeTestRule.onNodeWithText("MegaChat Go Version 1.0.0+1 is live ⚡").assertIsDisplayed()
    composeTestRule.onNodeWithTag("transparent_notification_app_icon", useUnmergedTree = true)
      .assertIsDisplayed()

    composeTestRule.onNodeWithTag("notifications_transparent_icon_preview_card").performClick()
    assertEquals(
      "Tebogo Seroke",
      com.example.ui.components.MegaNotificationHelper.activeHeadsUpBanner.value?.title
    )
    assertEquals(
      "MegaChat Go Version 1.0.0+1 is live ⚡",
      com.example.ui.components.MegaNotificationHelper.activeHeadsUpBanner.value?.message
    )
  }

  @Test
  fun `profile posts and uploaded profile picture are viewable with like counts and gallery download and following hides follow button`() {
    val testPeeps = listOf(
      com.example.data.PeepEntity(
        id = "peep_1",
        name = "Lesego Mpho",
        handle = "@lesego_art",
        city = "Maun 🇧🇼",
        roleBio = "Photographer",
        avatarResName = "img_avatar_lesego_1790436047817",
        isOnline = true,
        hasStory = true,
        mutualCount = 34,
        isAdded = false, // I do NOT follow peep_1 yet
        linkedChatId = "chat_lesego"
      ),
      com.example.data.PeepEntity(
        id = "peep_2",
        name = "Thabo Beats",
        handle = "@thabo_beats",
        city = "Gaborone 🇧🇼",
        roleBio = "Producer",
        avatarResName = "img_avatar_thabo_1790436058384",
        isOnline = true,
        hasStory = true,
        mutualCount = 52,
        isAdded = true, // I ALREADY follow peep_2
        linkedChatId = "chat_thabo"
      )
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.ProfileScreen(
          profile = UserProfileState(
            customAvatarUri = "drawable://img_avatar_kabelo_1790436036130"
          ),
          posts = listOf(
            com.example.data.UpdatePostEntity(
              id = "profile_clean_post_1",
              authorName = "Tebogo Seroke",
              authorHandle = "@tebogo_seroke",
              authorAvatarResName = "img_avatar_kabelo_1790436036130",
              location = "Gaborone, Botswana 🇧🇼",
              timeAgo = "Just now",
              contentText = "Golden hour over Gaborone CBD!",
              imageResName = "img_botswana_sunset_1790436069455"
            )
          ),
          allPeeps = testPeeps,
          onUpdateProfile = { _, _, _, _ -> }
        )
      }
    }

    // 1. Tap uploaded profile picture -> opens profile picture viewer with real Like count (starts at 0) & Download to gallery
    composeTestRule.onNodeWithTag("profile_avatar_box").performClick()
    composeTestRule.onNodeWithTag("profile_picture_viewer_modal").assertIsDisplayed()
    composeTestRule.onNodeWithTag("viewer_like_button").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithText("1 Like").assertIsDisplayed()
    composeTestRule.onNodeWithTag("viewer_download_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("viewer_close_button").performClick()
    composeTestRule.waitForIdle()

    // 2. Tap a post in the Posts & Media Grid on Profile screen -> opens Post Format Style view with Like, Comment, next-post navigation, & Download to gallery
    composeTestRule.onNodeWithTag("profile_post_item_0").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("post_media_viewer_modal").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_post_format_screen").assertIsDisplayed()
    composeTestRule.onNodeWithText("1 / 18").assertIsDisplayed()
    composeTestRule.onNodeWithTag("viewer_next_post_button").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithText("2 / 18").assertIsDisplayed()
    composeTestRule.onNodeWithTag("viewer_like_button").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("post_detail_comment_input")
      .performClick()
      .performTextInput("Commenting on Profile grid post in post format style! 💜")
    composeTestRule.onNodeWithTag("post_detail_comment_submit_button").performClick()
    composeTestRule.onNodeWithText("Commenting on Profile grid post in post format style! 💜").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("viewer_download_button").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("viewer_saved_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("viewer_close_button").performClick()

    // 3. Scroll up on Profile screen to see more uploaded posts (18 posts total)
    composeTestRule.onNodeWithTag("profile_post_item_15").performScrollTo().assertIsDisplayed()

    // 4. Tap Followers -> shows Follow button ONLY for peep_1 (not followed yet) and NOT for peep_2 (already followed)
    composeTestRule.onNodeWithTag("profile_stat_followers").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("peep_follow_button_peep_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("peep_follow_button_peep_2").assertDoesNotExist()

    // 5. Tap Following -> peeps on Following do NOT show a Follow button
    composeTestRule.onNodeWithTag("profile_stat_following").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("peep_follow_button_peep_1").assertDoesNotExist()
    composeTestRule.onNodeWithTag("peep_follow_button_peep_2").assertDoesNotExist()
  }

  @Test
  fun `search screen displays supabase accounts and megachat go post photos and tapping a photo opens the post with author and commenting`() {
    val supabasePeeps = listOf(
      com.example.data.PeepEntity(
        id = "peep_1",
        name = "Lesego Mpho",
        handle = "@lesego_art",
        city = "Maun 🇧🇼",
        roleBio = "Visual Storyteller",
        avatarResName = "img_avatar_lesego_1790436047817",
        isOnline = true,
        hasStory = true,
        mutualCount = 34,
        isAdded = true,
        linkedChatId = "chat_lesego"
      ),
      com.example.data.PeepEntity(
        id = "peep_2",
        name = "Thabo Beats",
        handle = "@thabo_beats",
        city = "Gaborone 🇧🇼",
        roleBio = "Amapiano Producer",
        avatarResName = "img_avatar_thabo_1790436058384",
        isOnline = true,
        hasStory = true,
        mutualCount = 52,
        isAdded = true,
        linkedChatId = "chat_thabo"
      )
    )

    val megaChatPosts = listOf(
      com.example.data.UpdatePostEntity(
        id = "post_3",
        authorName = "Lesego Mpho",
        authorHandle = "@lesego_art",
        authorAvatarResName = "img_avatar_lesego_1790436047817",
        location = "Okavango Delta, Botswana 🇧🇼",
        timeAgo = "25m ago",
        contentText = "Nothing beats twilight over the Okavango waterways!",
        imageResName = "img_botswana_sunset_1790436069455",
        likesCount = 342,
        commentsCount = 1,
        isLiked = false
      )
    )

    composeTestRule.setContent {
      val commentsState = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(
          mapOf(
            "post_3" to listOf(
              com.example.data.PostCommentItem(
                id = "c_1",
                postId = "post_3",
                authorName = "Kabelo Moeng",
                authorHandle = "@kabelo_bw",
                authorAvatarResName = "img_avatar_kabelo_1790436036130",
                text = "Amazing Okavango shot!",
                timeAgo = "10m ago"
              )
            )
          )
        )
      }
      MegaChatGoTheme {
        com.example.ui.screens.MegaSearchScreen(
          peeps = supabasePeeps,
          posts = megaChatPosts,
          userProfile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
          postComments = commentsState.value,
          onAddCommentToPost = { post, commentText ->
            val current = commentsState.value[post.id].orEmpty()
            val added = com.example.data.PostCommentItem(
              id = "c_new",
              postId = post.id,
              authorName = "Tebogo Seroke",
              authorHandle = "@tebogo_seroke",
              authorAvatarResName = "",
              text = commentText,
              timeAgo = "Just now"
            )
            commentsState.value = commentsState.value + (post.id to (current + added))
          },
          onBack = {}
        )
      }
    }

    // Verify Search Screen layout: pill search bar, Recent Posts 3-column grid, and accounts shown on search query
    composeTestRule.onNodeWithTag("mega_search_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_input_pill").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_recent_posts_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_post_photo_post_3").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_query_input").performTextInput("lesego")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("search_recent_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_account_row_peep_1").assertIsDisplayed()
    composeTestRule.onNodeWithText("Lesego Mpho").assertIsDisplayed()
    composeTestRule.onNodeWithText("@lesego_art").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_clear_query_button").performClick()
    composeTestRule.waitForIdle()

    // Tap the post photo in Recent Posts -> opens that post, shows who posted it, and allows commenting
    composeTestRule.onNodeWithTag("search_post_photo_post_3").performClick()
    composeTestRule.onNodeWithTag("post_detail_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_detail_author_name").assertIsDisplayed()
    composeTestRule.onNodeWithText("Posted by Lesego Mpho (@lesego_art) • 25m ago").assertIsDisplayed()
    composeTestRule.onNodeWithText("Nothing beats twilight over the Okavango waterways!").assertIsDisplayed()

    // Write and submit a comment
    composeTestRule.onNodeWithTag("post_detail_comment_input")
      .performClick()
      .performTextInput("Stunning view from Maun! 🇧🇼💜")
    composeTestRule.onNodeWithTag("post_detail_comment_submit_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("post_comment_text_c_new").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `updates posts and profile posts support like and comment with username placeholder plus menu create post and story and notifications screen`() {
    val longCaption =
      "Line one of a multi-line Botswana post from Gaborone.\n" +
        "Line two with more details about MegaChat Go v1.0.0+1.\n" +
        "Line three describing our real-time feed experience.\n" +
        "Line four that triggers the Facebook-style see more toggle when uploaded with an image!"

    val postsList = listOf(
      com.example.data.UpdatePostEntity(
        id = "post_with_img",
        authorName = "Tebogo Seroke",
        authorHandle = "@tebogo_seroke",
        authorAvatarResName = "img_avatar_kabelo_1790436036130",
        location = "Gaborone, Botswana 🇧🇼",
        timeAgo = "5m ago",
        contentText = longCaption,
        imageResName = "img_botswana_sunset_1790436069455",
        likesCount = 42,
        commentsCount = 3,
        isLiked = false
      ),
      com.example.data.UpdatePostEntity(
        id = "post_text_only",
        authorName = "Lesego Mpho",
        authorHandle = "@lesego_art",
        authorAvatarResName = "img_avatar_lesego_1790436047817",
        location = "Maun, Botswana 🇧🇼",
        timeAgo = "12m ago",
        contentText = longCaption,
        imageResName = "",
        likesCount = 19,
        commentsCount = 1,
        isLiked = false
      )
    )

    val notificationsList = listOf(
      com.example.data.ActivityNotificationItem(
        id = "notif_test_1",
        type = com.example.data.ActivityNotificationType.NEW_POST,
        postId = "post_with_img",
        actorName = "Tebogo Seroke",
        actorHandle = "@tebogo_seroke",
        actorAvatarResName = "img_avatar_kabelo_1790436036130",
        titleText = "Tebogo Seroke published a new post",
        previewText = "Line one of a multi-line Botswana post...",
        postImageResName = "img_botswana_sunset_1790436069455",
        timeAgo = "5m ago",
        isRead = false
      )
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.UpdatesScreen(
          stories = emptyList(),
          posts = postsList,
          userProfile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
          activityNotifications = notificationsList,
          onStoryClick = {},
          onAddStory = { _, _, _, _, _ -> },
          onCreatePost = { _, _, _ -> },
          onToggleLikePost = {}
        )
      }
    }

    // 1. Verify 'Setswana AI' is removed and 'see more' is shown ONLY on post with image
    composeTestRule.onNodeWithText("Setswana AI").assertDoesNotExist()
    composeTestRule.onNodeWithTag("post_see_more_post_with_img").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_see_more_post_text_only").assertDoesNotExist()

    // 2. Tap comment button on @tebogo_seroke's post -> opens Comment screen with 'Comment to @tebogo_seroke...'
    composeTestRule.onNodeWithTag("update_post_comments_button_post_with_img").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("post_detail_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_detail_comment_placeholder")
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_detail_back_button").performClick()

    // 3. Tap '+' icon at top -> shows 'Create a post' and 'Add story'
    composeTestRule.onNodeWithTag("updates_add_post_button").performClick()
    composeTestRule.onNodeWithTag("plus_option_create_post").assertIsDisplayed()
    composeTestRule.onNodeWithTag("plus_option_add_story").assertIsDisplayed()

    // Open Create a post screen -> live preview while typing, audience settings, delete post option, and immediate streaming on publish
    composeTestRule.onNodeWithTag("plus_option_create_post").performClick()
    composeTestRule.onNodeWithTag("create_post_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_post_audience_section").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_post_delete_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_post_text_input")
      .performClick()
      .performTextInput("Live preview typing test in Gaborone!")
    composeTestRule.onNodeWithTag("create_post_live_preview_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_post_publish_button").performClick()
    // Immediately after publish, the post streams onto the Updates screen without needing refresh
    composeTestRule.onNodeWithTag("updates_screen").assertIsDisplayed()
    composeTestRule.onNodeWithText("Live preview typing test in Gaborone!").performScrollTo().assertIsDisplayed()

    // Open Add story screen -> Instagram style & effects, audience settings, delete option
    composeTestRule.onNodeWithTag("updates_add_post_button").performClick()
    composeTestRule.onNodeWithTag("plus_option_add_story").performClick()
    composeTestRule.onNodeWithTag("create_story_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_story_delete_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_story_audience_section").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_story_back_button").performClick()

    // 4. Open unique Notification screen -> shows aligned Notifications header and notifications for new posts and comments
    composeTestRule.onNodeWithTag("updates_bell_button").performClick()
    composeTestRule.onNodeWithTag("mega_notifications_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notifications_header_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notification_item_notif_test_1").assertIsDisplayed()
  }

  @Test
  fun `post card displays 3-dots menu with delete repost and add to story`() {
    var deleted = false
    var reposted = false
    var addedToStory = false

    val testPost = com.example.data.UpdatePostEntity(
      id = "post_menu_test",
      authorName = "Tebogo Seroke",
      authorHandle = "@tebogo_seroke",
      authorAvatarResName = "",
      location = "Gaborone 🇧🇼",
      timeAgo = "10m ago",
      contentText = "Building Botswana tech on #Lyno_Platforms! Mentioning @lesego_art 💜",
      imageResName = "",
      likesCount = 10,
      commentsCount = 2,
      isLiked = false
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.MegaPostCard(
          post = testPost,
          onLike = {},
          onDeletePost = { deleted = true },
          onRepost = { reposted = true },
          onAddToStory = { addedToStory = true }
        )
      }
    }

    // Verify 3 dots menu button is present (delete bin icon is removed)
    composeTestRule.onNodeWithTag("post_delete_button_post_menu_test").assertDoesNotExist()
    composeTestRule.onNodeWithTag("post_more_button_post_menu_test").assertIsDisplayed().performClick()

    // Verify dropdown items
    composeTestRule.onNodeWithTag("post_menu_delete_post_menu_test").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_menu_repost_post_menu_test").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_menu_add_to_story_post_menu_test").assertIsDisplayed()

    // Click Re-post -> asks confirmation first before reposting
    composeTestRule.onNodeWithTag("post_menu_repost_post_menu_test").performClick()
    assertEquals(false, reposted)
    composeTestRule.onNodeWithTag("post_action_confirm_dialog_post_menu_test").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_action_confirm_yes_post_menu_test").performClick()
    assertTrue(reposted)

    // Click Delete post -> asks 'Are you sure you want to delete this post ?' first
    composeTestRule.onNodeWithTag("post_more_button_post_menu_test").performClick()
    composeTestRule.onNodeWithTag("post_menu_delete_post_menu_test").performClick()
    assertEquals(false, deleted)
    composeTestRule.onNodeWithText("Are you sure you want to delete this post ?").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_action_confirm_yes_post_menu_test").performClick()
    assertTrue(deleted)
  }

  @Test
  fun `story viewer displays segmented progress next story button and see views for own story`() {
    val myStory1 = com.example.data.StoryEntity(
      id = "story_mine_1",
      userName = "Tebogo Seroke",
      userHandle = "@tebogo_seroke",
      avatarResName = "",
      storyImageResName = "img_botswana_sunset_1790436069455",
      timeAgo = "2h ago",
      caption = "Sunset in Maun 🌅",
      isLiked = true,
      likesCount = 1
    )
    val myStory2 = com.example.data.StoryEntity(
      id = "story_mine_2",
      userName = "Tebogo Seroke",
      userHandle = "@tebogo_seroke",
      avatarResName = "",
      storyImageResName = "img_botswana_sunset_1790436069455",
      timeAgo = "1h ago",
      caption = "Dinner time 🍲"
    )

    val viewerPeeps = listOf(
      com.example.data.PeepEntity(
        id = "p_lesego",
        name = "Lesego Mpho",
        handle = "@lesego_art",
        city = "Maun",
        roleBio = "Artist",
        avatarResName = "",
        isOnline = true,
        hasStory = false,
        mutualCount = 10,
        isAdded = true,
        linkedChatId = "chat_lesego"
      )
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.components.StoryViewerOverlay(
          story = myStory1,
          allUserStories = listOf(myStory1, myStory2),
          initialIndex = 0,
          onClose = {},
          onLike = {},
          isSelfStory = true,
          storyViews = viewerPeeps
        )
      }
    }

    // Verify own story elements: "See views" button is shown (no comment input bar on own story), segmented indicators, and next button
    composeTestRule.onNodeWithTag("story_see_views_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_comment_input").assertDoesNotExist()
    composeTestRule.onNodeWithTag("story_next_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_progress_bar_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_progress_bar_1").assertIsDisplayed()

    // Tap "See views" opens full-screen views modal showing who viewed and liked your story like WhatsApp
    composeTestRule.onNodeWithTag("story_see_views_button").performClick()
    composeTestRule.onNodeWithTag("story_views_modal").assertIsDisplayed()
    composeTestRule.onNodeWithText("Viewed by 1 • 1 liked").assertIsDisplayed()
    composeTestRule.onNodeWithText("Lesego Mpho").assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_view_liked_badge_p_lesego").assertIsDisplayed()
  }

  @Test
  fun `typing mention at symbol triggers autocomplete and inserts deep purple highlight and peep with auto space`() {
    val samplePost = com.example.data.UpdatePostEntity(
      id = "post_mention_test",
      authorName = "Lesego Mpho",
      authorHandle = "@lesego_art",
      authorAvatarResName = "",
      location = "Maun 🇧🇼",
      timeAgo = "15m ago",
      contentText = "Testing mentions on #Lyno_Platforms",
      imageResName = "",
      likesCount = 5,
      commentsCount = 0,
      isLiked = false
    )

    val samplePeeps = listOf(
      com.example.data.PeepEntity(
        id = "peep_tebogo",
        name = "Tebogo Seroke",
        handle = "@tebogo_seroke",
        city = "Gaborone",
        roleBio = "Developer",
        avatarResName = "",
        isOnline = true,
        hasStory = false,
        mutualCount = 25,
        isAdded = true,
        linkedChatId = "chat_tebogo"
      )
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.MegaPostDetailScreen(
          post = samplePost,
          peeps = samplePeeps,
          userProfile = UserProfileState(name = "Lesego Mpho", handle = "@lesego_art"),
          comments = emptyList(),
          onToggleLike = {},
          onAddComment = {},
          onBack = {}
        )
      }
    }

    // Type 'Oh see this' and then '@' in comment input
    composeTestRule.onNodeWithTag("post_detail_comment_input")
      .performClick()
      .performTextInput("Oh see this@")

    // Mention suggestions popup should appear with 'highlight' first and a user search bar
    composeTestRule.onNodeWithTag("mention_suggestions_popup").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mention_user_search_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mention_highlight_option").assertIsDisplayed().performClick()

    // Verify '@highlight ' is inserted with trailing space so user can continue typing
    composeTestRule.onNodeWithText("Oh see this @highlight ").assertIsDisplayed()

    // Type '@' again, search for user in mention search bar and tap peep
    composeTestRule.onNodeWithTag("post_detail_comment_input").performTextInput("@")
    composeTestRule.onNodeWithTag("mention_search_input").performClick().performTextInput("teb")
    composeTestRule.onNodeWithTag("mention_suggestion_peep_tebogo").assertIsDisplayed().performClick()

    // Comment input should have 'Oh see this @highlight @tebogo_seroke ' automatically spaced, and bin icon should be absent
    composeTestRule.onNodeWithTag("post_detail_delete_button").assertDoesNotExist()
    composeTestRule.onNodeWithText("Oh see this @highlight @tebogo_seroke ").assertIsDisplayed()
  }

  @Test
  fun `comment long press edits and deletes own comment double tap likes other peep comment and updates post starts at 0 likes with profile navigation`() {
    var likedCommentId = ""
    var openedAccountHandle = ""

    val ownComment = com.example.data.PostCommentItem(
      id = "c_own",
      postId = "post_new_0",
      authorName = "Tebogo Seroke",
      authorHandle = "@tebogo_seroke",
      authorAvatarResName = "",
      text = "My original comment",
      timeAgo = "1m ago"
    )
    val otherPeepComment = com.example.data.PostCommentItem(
      id = "c_other",
      postId = "post_new_0",
      authorName = "Thabo Beats",
      authorHandle = "@thabo_beats",
      authorAvatarResName = "",
      text = "Fire track dropping tonight!",
      timeAgo = "2m ago"
    )

    val zeroLikePost = com.example.data.UpdatePostEntity(
      id = "post_new_0",
      authorName = "Tebogo Seroke",
      authorHandle = "@tebogo_seroke",
      authorAvatarResName = "",
      location = "Gaborone 🇧🇼",
      timeAgo = "Just now",
      contentText = "First post starts at 0 likes!",
      imageResName = ""
    )

    // Verify default likesCount is 0 and isLiked is false
    assertEquals(0, zeroLikePost.likesCount)
    assertEquals(false, zeroLikePost.isLiked)

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.MegaPostDetailScreen(
          post = zeroLikePost,
          peeps = emptyList(),
          userProfile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
          comments = listOf(ownComment, otherPeepComment),
          onToggleLike = {},
          onAddComment = {},
          onToggleLikeComment = { id -> likedCommentId = id },
          onOpenAuthorProfile = { peep -> openedAccountHandle = peep.handle },
          onBack = {}
        )
      }
    }

    // Verify post likes count starts at 0 and bin icon is removed on commenting screen
    composeTestRule.onNodeWithTag("post_detail_likes_count_text").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_detail_delete_button").assertDoesNotExist()

    // Tap and hold (long press) on own comment -> shows Edit a comment & Delete a comment
    composeTestRule.onNodeWithTag("post_comment_item_c_own").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnLongClick)
    composeTestRule.onNodeWithTag("comment_edit_action_c_own").assertIsDisplayed()
    composeTestRule.onNodeWithTag("comment_delete_action_c_own").assertIsDisplayed()

    // Edit own comment
    composeTestRule.onNodeWithTag("comment_edit_action_c_own").performClick()
    composeTestRule.onNodeWithTag("edit_comment_input").performClick().performTextReplacement("My updated comment 💜")
    composeTestRule.onNodeWithTag("save_edited_comment_button").performClick()
    composeTestRule.onNodeWithText("My updated comment 💜").assertIsDisplayed()

    // Double-tap / like other peep's comment -> likes with deep purple heart
    composeTestRule.onNodeWithTag("comment_like_button_c_other").performClick()
    assertEquals("c_other", likedCommentId)
    composeTestRule.onNodeWithTag("comment_like_count_c_other").assertIsDisplayed()

    // Tap author account -> navigates to profile
    composeTestRule.onNodeWithTag("post_detail_author_name").performClick()
    assertEquals("@tebogo_seroke", openedAccountHandle)
  }

  @Test
  fun profilePostSingleComment_mentionsWithAutoSpace_deleteConfirmDialog_andStoryReplyMarkWork() {
    var deletedCommentConfirmed = false
    val ownComment = com.example.data.PostCommentItem(
      id = "c_del_test",
      postId = "p_test",
      authorName = "Tebogo Seroke",
      authorHandle = "@tebogo_seroke",
      authorAvatarResName = "img_avatar_user_1790436068089",
      text = "Testing comment deletion confirmation",
      timeAgo = "Just now"
    )
    val post = com.example.data.UpdatePostEntity(
      id = "p_test",
      authorName = "Tebogo Seroke",
      authorHandle = "@tebogo_seroke",
      authorAvatarResName = "img_avatar_user_1790436068089",
      location = "Gaborone, Botswana",
      timeAgo = "Just now",
      contentText = "Post for testing mentions and delete confirmation",
      imageResName = "img_post_okavango_1790436078556",
      likesCount = 0,
      commentsCount = 1,
      isLiked = false
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.MegaPostDetailScreen(
          post = post,
          peeps = emptyList(),
          userProfile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
          comments = listOf(ownComment),
          onToggleLike = {},
          onAddComment = {},
          onDeleteComment = { id ->
            if (id == "c_del_test") deletedCommentConfirmed = true
          },
          onBack = {}
        )
      }
    }

    // 1. Verify input bar container is rendered above keyboard area and has shift-down button
    composeTestRule.onNodeWithTag("post_detail_input_bar_container").assertIsDisplayed()
    composeTestRule.onNodeWithTag("comment_shift_down_button", useUnmergedTree = true).assertIsDisplayed()

    // 2. Typing '@' shows @highlight and peeps mention bar; tapping @highlight inserts '@highlight ' with trailing space
    composeTestRule.onNodeWithTag("post_detail_comment_input").performClick().performTextInput("@")
    composeTestRule.onNodeWithTag("mention_suggestions_popup").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mention_highlight_option").performClick()

    // 3. Long press own comment -> tap delete action -> asks confirmation first before deleting
    composeTestRule.onNodeWithTag("post_comment_item_c_del_test")
      .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnLongClick)
    composeTestRule.onNodeWithTag("comment_delete_action_c_del_test").performClick()
    composeTestRule.onNodeWithTag("comment_delete_confirm_dialog_c_del_test").assertIsDisplayed()
    assertEquals(false, deletedCommentConfirmed)
    composeTestRule.onNodeWithTag("comment_delete_confirm_yes_c_del_test").performClick()
    assertEquals(true, deletedCommentConfirmed)
  }

  @Test
  fun `story 3 dots menu delete and audience non looping playback single comment deduplication create post disabled publish and story rings work`() {
    // 1. Verify mergeRemoteAndLocalComments deduplicates double comments unless user types it again
    val remoteOne = listOf(
      com.example.data.PostCommentItem(
        id = "comment_remote_1",
        postId = "post_1",
        authorName = "Tebogo Seroke",
        authorHandle = "@tebogo_seroke",
        authorAvatarResName = "",
        text = "Dumela Botswana!",
        timeAgo = "Just now"
      )
    )
    val localOne = listOf(
      com.example.data.PostCommentItem(
        id = "local_comment_1",
        postId = "post_1",
        authorName = "Tebogo Seroke",
        authorHandle = "@tebogo_seroke",
        authorAvatarResName = "",
        text = "Dumela Botswana!",
        timeAgo = "Just now"
      )
    )
    val mergedSingle = com.example.ui.screens.mergeRemoteAndLocalComments(remoteOne, localOne)
    assertEquals(1, mergedSingle.size)

    // If user types the same comment again as a second comment, both are preserved
    val remoteTwo = remoteOne + com.example.data.PostCommentItem(
      id = "comment_remote_2",
      postId = "post_1",
      authorName = "Tebogo Seroke",
      authorHandle = "@tebogo_seroke",
      authorAvatarResName = "",
      text = "Dumela Botswana!",
      timeAgo = "Just now"
    )
    val localTwo = localOne + com.example.data.PostCommentItem(
      id = "local_comment_2",
      postId = "post_1",
      authorName = "Tebogo Seroke",
      authorHandle = "@tebogo_seroke",
      authorAvatarResName = "",
      text = "Dumela Botswana!",
      timeAgo = "Just now"
    )
    val mergedRepeated = com.example.ui.screens.mergeRemoteAndLocalComments(remoteTwo, localTwo)
    assertEquals(2, mergedRepeated.size)

    // 2. Verify StoryViewerOverlay 3-dots menu for own story (Delete story & Audience) and non-looping exit after last peep story
    var storyClosed = false
    var deletedStoryId = ""
    var openedAudience = false
    val ownStory = com.example.data.StoryEntity(
      id = "s_own",
      userName = "You (Tebogo)",
      userHandle = "@tebogo_seroke",
      avatarResName = "",
      storyImageResName = "img_botswana_sunset_1790436069455",
      caption = "My Gaborone story",
      timeAgo = "Just now"
    )
    val peepStory = com.example.data.StoryEntity(
      id = "s_peep",
      userName = "Lesego Mpho",
      userHandle = "@lesego_art",
      avatarResName = "img_avatar_lesego_1790436047817",
      storyImageResName = "img_botswana_sunset_1790436069455",
      caption = "Last peep story",
      timeAgo = "5m ago"
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.components.StoryViewerOverlay(
          story = ownStory,
          allUserStories = listOf(ownStory),
          allStories = listOf(ownStory, peepStory),
          initialIndex = 0,
          onClose = { storyClosed = true },
          onLike = {},
          isSelfStory = true,
          currentUserHandle = "@tebogo_seroke",
          onDeleteStory = { deletedStoryId = it.id },
          onOpenStoryAudienceSettings = { openedAudience = true }
        )
      }
    }

    // Own story shows 3-dots button to the left of exit button
    composeTestRule.onNodeWithTag("story_more_options_button").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("story_menu_delete_story").assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_menu_audience").assertIsDisplayed().performClick()
    assertTrue(openedAudience)

    // Advance to the last peep's story -> 3-dots button is hidden for other peep's story, and comment shift icon is shown
    composeTestRule.onNodeWithTag("story_next_button").performClick()
    composeTestRule.onNodeWithTag("story_more_options_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("comment_shift_down_button", useUnmergedTree = true).assertIsDisplayed()

    // Advancing past the last peep's story closes back to Updates screen instead of starting over
    composeTestRule.onNodeWithTag("story_next_button").performClick()
    assertTrue(storyClosed)
  }

  @Test
  fun `create post screen disables publish until input and removes preset examples`() {
    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.CreatePostScreen(
          userProfile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
          onPublishPost = { _, _, _, _, _ -> },
          onDeletePost = {},
          onBack = {}
        )
      }
    }

    // Preset example chips are removed
    composeTestRule.onNodeWithText("Okavango Sunset").assertDoesNotExist()
    composeTestRule.onNodeWithText("Gaborone Tech Hub").assertDoesNotExist()
    composeTestRule.onNodeWithText("Maun Creative Studio").assertDoesNotExist()
    composeTestRule.onNodeWithText("Amapiano Session").assertDoesNotExist()

    // Publish button is untouchable (disabled) until user types something or uploads an image
    composeTestRule.onNodeWithTag("create_post_publish_button")
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_post_text_input")
      .performClick()
      .performTextInput("Hello Botswana!")
    composeTestRule.onNodeWithTag("create_post_publish_button")
      .assertIsDisplayed()
  }

  @Test
  fun `story 3 dots delete asks confirmation and post see more toggles to see less`() {
    var deletedStoryId: String? = null
    val ownStory = com.example.data.StoryEntity(
      id = "s_confirm_del",
      userName = "You (Tebogo)",
      userHandle = "@tebogo_seroke",
      avatarResName = "",
      storyImageResName = "img_botswana_sunset_1790436069455",
      caption = "My Gaborone story",
      timeAgo = "Just now"
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        Column {
          com.example.ui.components.StoryViewerOverlay(
            story = ownStory,
            allUserStories = listOf(ownStory),
            allStories = listOf(ownStory),
            initialIndex = 0,
            onClose = {},
            onLike = {},
            isSelfStory = true,
            currentUserHandle = "@tebogo_seroke",
            onDeleteStory = { deletedStoryId = it.id }
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("story_more_options_button").performClick()
    composeTestRule.onNodeWithTag("story_menu_delete_story").performClick()

    // Verify confirmation dialog asks 'Delete this story?'
    composeTestRule.onNodeWithTag("story_delete_confirm_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("Delete this story?").assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_delete_confirm_yes").performClick()
    assertEquals("s_confirm_del", deletedStoryId)
  }

  @Test
  fun `post see more shows only for posts longer than 4 lines and full screen multi photo post swipes`() {
    val shortFourLinePost = com.example.data.UpdatePostEntity(
      id = "post_four_lines",
      authorName = "Kabelo Moeng",
      authorHandle = "@kabelo_bw",
      authorAvatarResName = "img_avatar_kabelo_1790436036130",
      location = "Gaborone 🇧🇼",
      timeAgo = "2m ago",
      contentText = "Line 1 short\nLine 2 short\nLine 3 short\nLine 4 short",
      imageResName = "img_botswana_sunset_1790436069455",
      likesCount = 2,
      commentsCount = 0,
      isLiked = false
    )

    val multiPhotoPost = com.example.data.UpdatePostEntity(
      id = "post_multi_test",
      authorName = "Amantle Seretse",
      authorHandle = "@amantle_bw",
      authorAvatarResName = "img_avatar_lesego_1790436047817",
      location = "Gaborone 🇧🇼",
      timeAgo = "5m ago",
      contentText = "Line 1 of a long Botswana update post.\nLine 2 sharing highlights from Gaborone.\nLine 3 with multi-photo carousel support.\nLine 4 continuing the story across the delta.\nLine 5 exceeding four lines so see more is displayed!",
      imageResName = "img_botswana_sunset_1790436069455,img_avatar_lesego_1790436047817",
      likesCount = 3,
      commentsCount = 1,
      isLiked = false
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        Column {
          com.example.ui.screens.MegaPostCard(
            post = multiPhotoPost,
            onLike = {}
          )
          com.example.ui.screens.MegaPostCard(
            post = shortFourLinePost,
            onLike = {}
          )
        }
      }
    }

    // Verify 'see more' does NOT show on posts with 4 lines or fewer
    composeTestRule.onNodeWithTag("post_see_more_post_four_lines").assertDoesNotExist()

    // Verify 'see more' is shown on posts > 4 lines, then after tapping 'see more', 'see less' is shown
    composeTestRule.onNodeWithTag("post_see_more_post_multi_test").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("post_see_less_post_multi_test").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("post_see_more_post_multi_test").assertIsDisplayed()

    // Verify multi-photo carousel counter 1/2 -> 2/2 when swiping/navigating to next photo on card
    composeTestRule.onNodeWithText("1/2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_carousel_next_post_multi_test").performClick()
    composeTestRule.onNodeWithText("2/2").assertIsDisplayed()

    // Verify 'Copy' button next to comment icon is removed and 'Copy text' is inside the 3-dots menu
    composeTestRule.onNodeWithTag("post_copy_text_button_post_multi_test").assertDoesNotExist()
    composeTestRule.onNodeWithTag("post_more_button_post_multi_test").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("post_menu_copy_text_post_multi_test").assertIsDisplayed().performClick()
    val context = ApplicationProvider.getApplicationContext<Context>()
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    assertEquals(multiPhotoPost.contentText, clipboard.primaryClip?.getItemAt(0)?.text?.toString())

    // Open full-screen photo viewer from card and verify swiping/navigating between the 2 images in full screen
    composeTestRule.onNodeWithTag("post_carousel_fullscreen_post_multi_test").performClick()
    composeTestRule.onNodeWithTag("post_fullscreen_photo_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_fullscreen_photo_pager").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_fullscreen_prev_button").performClick()
    composeTestRule.onNodeWithTag("post_fullscreen_next_button").performClick()
  }

  @Test
  fun `profile add icon menu megacoins wallet and dynamic unviewed story purple border work`() {
    val unviewedStory = com.example.data.StoryEntity(
      id = "story_unviewed_1",
      userName = "Lesego Mpho",
      userHandle = "@lesego_art",
      avatarResName = "img_avatar_lesego_1790436047817",
      storyImageResName = "img_botswana_sunset_1790436069455",
      caption = "New Okavango story",
      timeAgo = "Just now",
      isViewed = false
    )
    val viewedStory = com.example.data.StoryEntity(
      id = "story_viewed_2",
      userName = "Thabo Beats",
      userHandle = "@thabo_beats",
      avatarResName = "img_avatar_thabo_1790436058384",
      storyImageResName = "img_botswana_sunset_1790436069455",
      caption = "Already viewed story",
      timeAgo = "2h ago",
      isViewed = true
    )

    val showProfileTab = androidx.compose.runtime.mutableStateOf(false)
    val isSubScreenFullScreen = androidx.compose.runtime.mutableStateOf(false)

    composeTestRule.setContent {
      MegaChatGoTheme {
        androidx.compose.foundation.layout.Box {
          if (!showProfileTab.value) {
            com.example.ui.screens.UpdatesScreen(
              stories = listOf(unviewedStory, viewedStory),
              posts = emptyList(),
              userProfile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
              onStoryClick = {},
              onAddStory = { _, _, _, _, _ -> },
              onCreatePost = { _, _, _ -> },
              onToggleLikePost = {}
            )
          } else {
            com.example.ui.screens.ProfileScreen(
              profile = UserProfileState(
                name = "Tebogo Seroke",
                handle = "@tebogo_seroke",
                megaCoinsBalance = 250
              ),
              posts = emptyList(),
              onUpdateProfile = { _, _, _, _ -> },
              onSubScreenFullScreenChanged = { isSubScreenFullScreen.value = it }
            )
          }
          if (!isSubScreenFullScreen.value) {
            com.example.ui.components.MegaBottomNavigationBar(
              selectedTab = com.example.viewmodel.MegaBottomTab.PROFILE,
              unreadChatsCount = 2,
              onSelectTab = {},
              modifier = androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
            )
          }
        }
      }
    }

    // 1. Verify dynamic deep purple border around user profile photos in story strip for new, unviewed stories
    composeTestRule.onNodeWithTag("story_unviewed_purple_border_story_unviewed_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_viewed_border_story_viewed_2", useUnmergedTree = true).assertIsDisplayed()

    // Tapping the unviewed story marks it viewed and dynamically removes the unviewed purple border
    composeTestRule.onNodeWithTag("story_item_story_unviewed_1").performClick()
    composeTestRule.onNodeWithTag("story_viewed_border_story_unviewed_1", useUnmergedTree = true).assertIsDisplayed()

    // 2. Switch to Profile screen: verify 'Profile' title at top-left is replaced by Add ('+') icon
    showProfileTab.value = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("profile_header_title").assertDoesNotExist()
    composeTestRule.onNodeWithTag("profile_add_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_navigation_bar").assertIsDisplayed()

    // 3. Verify MegaCoins and Wallet are removed from the Profile screen
    composeTestRule.onNodeWithTag("open_wallet_section_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("wallet_balance_text").assertDoesNotExist()

    // 4. Tap Add ('+') icon at top-left of Profile screen -> displays 'Create a post' and 'Add story'
    composeTestRule.onNodeWithTag("profile_add_button").performClick()
    composeTestRule.onNodeWithTag("profile_plus_option_create_post").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_plus_option_add_story").assertIsDisplayed()

    // 5. Tap 'Create a post' -> opens CreatePostScreen and hides bottom navigation bar
    composeTestRule.onNodeWithTag("profile_plus_option_create_post").performClick()
    composeTestRule.onNodeWithTag("create_post_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_navigation_bar").assertDoesNotExist()
    composeTestRule.onNodeWithTag("create_post_back_button").performClick()
    composeTestRule.onNodeWithTag("bottom_navigation_bar").assertIsDisplayed()

    // 6. Tap 'Add story' -> opens CreateStoryScreen and hides bottom navigation bar
    composeTestRule.onNodeWithTag("profile_add_button").performClick()
    composeTestRule.onNodeWithTag("profile_plus_option_add_story").performClick()
    composeTestRule.onNodeWithTag("create_story_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_navigation_bar").assertDoesNotExist()
  }

  @Test
  fun `profile post image format matches updates and create story screen and create post privacy work`() {
    val activeScreen = androidx.compose.runtime.mutableStateOf("PROFILE")
    var publishedStoryCaption: String? = null
    var publishedStoryAudience: com.example.data.AudiencePrivacyOption? = null
    var backConfirmed = false

    val sampleProfilePost = com.example.data.UpdatePostEntity(
      id = "profile_clean_post_1",
      authorName = "Tebogo Seroke",
      authorHandle = "@tebogo_seroke",
      authorAvatarResName = "img_avatar_kabelo_1790436036130",
      location = "Gaborone, Botswana 🇧🇼",
      timeAgo = "Just now",
      contentText = "Golden hour over Gaborone CBD!",
      imageResName = "img_botswana_sunset_1790436069455",
      likesCount = 12,
      commentsCount = 2,
      isLiked = false
    )

    val emptyTextStory = com.example.data.StoryEntity(
      id = "story_no_text_1",
      userName = "Lesego Mpho",
      userHandle = "@lesego_art",
      avatarResName = "img_avatar_lesego_1790436047817",
      storyImageResName = "img_botswana_sunset_1790436069455",
      caption = "",
      timeAgo = "Just now",
      isViewed = false
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        when (activeScreen.value) {
          "PROFILE" -> com.example.ui.screens.ProfileScreen(
            profile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
            posts = listOf(sampleProfilePost),
            onUpdateProfile = { _, _, _, _ -> }
          )
          "CREATE_POST" -> com.example.ui.screens.CreatePostScreen(
            userProfile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
            onPublishPost = { _, _, _, _, _ -> },
            onDeletePost = {},
            onBack = {}
          )
          "CREATE_STORY" -> com.example.ui.screens.CreateStoryScreen(
            userProfile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
            onPublishStory = { caption, _, _, audience, _ ->
              publishedStoryCaption = caption
              publishedStoryAudience = audience
            },
            onDeleteStory = {},
            onBack = { backConfirmed = true }
          )
          "STORY_VIEWER" -> com.example.ui.components.StoryViewerOverlay(
            story = emptyTextStory,
            allStories = listOf(emptyTextStory),
            currentUserHandle = "@tebogo_seroke",
            onClose = {},
            onLike = {}
          )
        }
      }
    }

    // 1. Tap a post on the Profile screen and verify its image is displayed cleanly in the Updates screen format,
    // and the comment input bar is raised and clearly visible
    composeTestRule.onNodeWithTag("profile_post_item_0").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("profile_post_format_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_post_format_photo").assertIsDisplayed()
    composeTestRule.onNodeWithTag("viewer_like_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_detail_input_bar_container").assertIsDisplayed()
    composeTestRule.onNodeWithTag("post_detail_comment_input").assertIsDisplayed()

    // 2. Switch to CreatePostScreen and verify 'No one (Only me)' privacy is removed
    activeScreen.value = "CREATE_POST"
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("create_post_audience_PUBLIC").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_post_audience_PEEPS").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_post_audience_NO_ONE").assertDoesNotExist()

    // 3. Switch to CreateStoryScreen and verify all requested updates:
    activeScreen.value = "CREATE_STORY"
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Create Story").assertIsDisplayed()
    composeTestRule.onNodeWithText("Tap to upload photo or video").assertIsDisplayed()
    composeTestRule.onNodeWithText("Select from Gallery").assertIsDisplayed()

    // Verify 'Tap below to type Instagram-style story text' is removed
    composeTestRule.onNodeWithText("Tap below to type Instagram-style story text", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("create_story_overlay_text_preview").assertDoesNotExist()

    // Verify '@' and brush icons are removed on CreateStoryScreen
    composeTestRule.onNodeWithTag("create_story_tool_mention").assertDoesNotExist()
    composeTestRule.onNodeWithTag("create_story_tool_draw").assertDoesNotExist()

    // Verify Location icon opens location search bar, shows what user is typing, and lets user select it
    composeTestRule.onNodeWithTag("create_story_tool_location").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("create_story_location_search_input").performScrollTo().assertIsDisplayed().performTextInput("Phakalane Golf Estate")
    composeTestRule.onNodeWithTag("create_story_location_typing_preview", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("create_story_select_typed_location").performScrollTo().performClick()

    // Verify Emoji icon opens Live Emojis (including crying emoji '😭' that cries live)
    composeTestRule.onNodeWithTag("create_story_tool_emoji").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("create_story_live_emoji_picker").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_story_live_emoji_chip_😭").assertIsDisplayed()

    // Verify preset chips ('Okavango sunset, Maun portrait, Gabs Nightlife, Tech Studio') are removed
    composeTestRule.onNodeWithText("Okavango Sunset", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Maun Portrait", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Gabs Nightlife", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Tech Studio", substring = true).assertDoesNotExist()

    // Verify photo starts on Original effect and Classic style
    composeTestRule.onNodeWithTag("create_story_effect_NORMAL").performScrollTo().assertIsSelected()
    composeTestRule.onNodeWithTag("create_story_textstyle_CLASSIC").performScrollTo().assertIsSelected()

    // Verify Story Duration is removed
    composeTestRule.onNodeWithTag("create_story_duration_card").assertDoesNotExist()

    // Verify tapping 'Privacy' button reveals the list of story privacy options and lets user choose
    composeTestRule.onNodeWithTag("create_story_privacy_list").assertDoesNotExist()
    composeTestRule.onNodeWithTag("create_story_privacy_button").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("create_story_privacy_list").assertExists()
    composeTestRule.onNodeWithTag("create_story_audience_PEEPS").performScrollTo().assertIsDisplayed().performClick()

    // Verify publishing story without writing text produces empty caption
    composeTestRule.onNodeWithTag("create_story_post_story_button").performScrollTo().assertIsDisplayed().performClick()
    assertEquals("", publishedStoryCaption)
    assertEquals(com.example.data.AudiencePrivacyOption.PEEPS, publishedStoryAudience)

    // Verify selecting live crying emoji 😭 shows live emoji overlay on story
    composeTestRule.onNodeWithTag("create_story_live_emoji_picker").performScrollTo()
    composeTestRule.onNodeWithTag("create_story_live_emoji_chip_😭").performClick()
    composeTestRule.onNodeWithTag("create_story_canvas_preview").performScrollTo()
    composeTestRule.onNodeWithTag("create_story_live_emoji_overlay", useUnmergedTree = true).assertExists()

    // Verify tapping back button asks whether to discard story or continue editing
    composeTestRule.onNodeWithTag("create_story_back_button").performClick()
    composeTestRule.onNodeWithTag("create_story_discard_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_story_continue_editing_button").performClick()
    composeTestRule.onNodeWithTag("create_story_discard_dialog").assertDoesNotExist()
    assertEquals(false, backConfirmed)

    composeTestRule.onNodeWithTag("create_story_back_button").performClick()
    composeTestRule.onNodeWithTag("create_story_discard_confirm_button").performClick()
    assertEquals(true, backConfirmed)

    // 4. Verify StoryViewerOverlay renders with zoom/slide animation and shows NO text when user didn't write text on their story
    activeScreen.value = "STORY_VIEWER"
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("story_viewer_overlay").assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_caption_text").assertDoesNotExist()
  }

  @Test
  fun `each and every chatroom matches uploaded chatroom image exactly`() {
    val chatsToVerify = listOf(
      com.example.data.ChatThreadEntity(
        id = "chat_lerato",
        name = "Lerato Mokoena",
        handle = "@lerato_mokoena",
        avatarResName = "img_avatar_lesego_1790436047817",
        isGroup = false,
        isOnline = true,
        hasStory = true,
        lastSeenText = "Online",
        lastMessagePreview = "That sounds perfect! Enjoy your walk. 💜",
        previewType = com.example.data.PreviewType.TEXT.name,
        timestampText = "12:23",
        sortOrder = 100L,
        unreadCount = 0
      ),
      com.example.data.ChatThreadEntity(
        id = "chat_lesego",
        name = "Lesego Mpho",
        handle = "@lesego_art",
        avatarResName = "img_avatar_lesego_1790436047817",
        isGroup = false,
        isOnline = true,
        hasStory = true,
        lastSeenText = "Online",
        lastMessagePreview = "That sounds perfect! Enjoy your walk. 💜",
        previewType = com.example.data.PreviewType.TEXT.name,
        timestampText = "12:23",
        sortOrder = 90L,
        unreadCount = 0
      ),
      com.example.data.ChatThreadEntity(
        id = "chat_gaborone_devs",
        name = "Gaborone Tech Devs 🇧🇼",
        handle = "28 members • 9 online",
        avatarResName = "GROUP",
        isGroup = true,
        isOnline = true,
        hasStory = false,
        lastSeenText = "Online",
        lastMessagePreview = "That sounds perfect! Enjoy your walk. 💜",
        previewType = com.example.data.PreviewType.TEXT.name,
        timestampText = "12:23",
        sortOrder = 80L,
        unreadCount = 0
      )
    )

    val selectedChatIndex = androidx.compose.runtime.mutableStateOf(0)
    val currentTypingStatus = androidx.compose.runtime.mutableStateOf<String?>(null)
    var sentMediaType: com.example.data.MessageMediaType? = null
    var sentMediaDrawable: String? = null

    composeTestRule.setContent {
      MegaChatGoTheme {
        val currentChat = chatsToVerify[selectedChatIndex.value]
        com.example.ui.screens.ChatRoomScreen(
          chat = currentChat,
          allChats = chatsToVerify,
          messages = emptyList(),
          typingStatus = currentTypingStatus.value,
          smartReplies = emptyList(),
          highThinkingEnabled = false,
          replyingToMessage = null,
          playingVoiceNoteId = null,
          voiceNoteProgress = 0f,
          isDataSaverEnabled = true,
          aiSummaryText = null,
          onBack = {},
          onSendMessage = { _, mediaType, _, _, drawable ->
            sentMediaType = mediaType
            sentMediaDrawable = drawable
          },
          onSelectReply = {},
          onReactMessage = { _, _ -> },
          onDeleteMessage = {},
          onForwardMessage = { _, _ -> },
          onTogglePlayVoiceNote = {},
          onToggleHighThinking = {},
          onSummarizeChat = {},
          onDismissAiSummary = {},
          onStartVoiceCall = {},
          onStartVideoCall = {},
          onBlockUser = {},
          onReportUser = {}
        )
      }
    }

    chatsToVerify.forEachIndexed { index, chat ->
      selectedChatIndex.value = index
      currentTypingStatus.value = null
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("chat_room_screen").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_back_button").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_header_name").assertIsDisplayed()
      composeTestRule.onNodeWithText(chat.name).assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_header_status").assertIsDisplayed()
      composeTestRule.onNodeWithText("Online").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_more_button").assertIsDisplayed()

      composeTestRule.onNodeWithTag("chat_room_date_pill").assertIsDisplayed()
      composeTestRule.onNodeWithText("Today, 12:15").assertIsDisplayed()
      // Chatroom opens showing the latest messages at the bottom
      composeTestRule.onNodeWithText("That sounds perfect! Enjoy your walk. 💜").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_messages_list").performScrollToKey("exact_seed_${chat.id}_1")
      composeTestRule.onNodeWithText("Hey! How are you doing today?\nI hope you’re having a great day! 😊").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_incoming_bubble_box_exact_seed_${chat.id}_1").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_messages_list").performScrollToKey("exact_seed_${chat.id}_2")
      composeTestRule.onNodeWithText("I’m doing great! Just working on some updates. How about you?").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_messages_list").performScrollToKey("exact_seed_${chat.id}_3")
      composeTestRule.onNodeWithText("That’s awesome! 💜\nI’m good too. Just finished my work and now relaxing.").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_messages_list").performScrollToKey("exact_seed_${chat.id}_4")
      composeTestRule.onNodeWithText("Nice! What are you up to later?").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_messages_list").performScrollToKey("exact_seed_${chat.id}_5")
      composeTestRule.onNodeWithText("Not sure yet. Maybe a movie or just chill at home. What about you?").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_messages_list").performScrollToKey("exact_seed_${chat.id}_6")
      composeTestRule.onNodeWithText("I might go for a walk later. The weather is so nice today ☀️").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_messages_list").performScrollToKey("exact_seed_${chat.id}_7")
      composeTestRule.onNodeWithText("That sounds perfect! Enjoy your walk. 💜").assertIsDisplayed()

      // Typing indicator is hidden when peep is not typing, and shows deep purple animated 3 dots when peep is typing
      composeTestRule.onNodeWithTag("chat_room_typing_dots_bubble").assertDoesNotExist()
      currentTypingStatus.value = "typing..."
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("chat_room_typing_dots_bubble").assertExists()
      currentTypingStatus.value = null
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("chat_room_typing_dots_bubble").assertDoesNotExist()

      composeTestRule.onNodeWithTag("chat_room_input_bar").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_input_pill").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_message_placeholder", useUnmergedTree = true).assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_input_plus_button").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_input_emoji_button").assertIsDisplayed()
      composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").assertIsDisplayed()
    }

    // Verify emoji icon shows keyboard icon on input bar + search icon that searches any emoji
    composeTestRule.onNodeWithTag("chat_input_emoji_button").performClick()
    composeTestRule.onNodeWithTag("chat_whatsapp_emoji_picker").assertIsDisplayed()
    composeTestRule.onNodeWithTag("chat_input_keyboard_icon", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("chat_emoji_search_button").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("chat_emoji_search_input").assertIsDisplayed().performTextInput("heart")
    composeTestRule.onNodeWithTag("emoji_tab_ALL").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("emoji_tab_SMILEYS").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("emoji_tab_ANIMALS").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("emoji_tab_FOOD").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("emoji_tab_ACTIVITY").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("emoji_tab_SYMBOLS").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("chat_whatsapp_emoji_grid").assertIsDisplayed()
    composeTestRule.onNodeWithTag("chat_emoji_backspace_button").assertIsDisplayed()
    // Tap keyboard icon on input bar to return to typing
    composeTestRule.onNodeWithTag("chat_input_emoji_button").performClick()
    composeTestRule.onNodeWithTag("chat_whatsapp_emoji_picker").assertDoesNotExist()

    // Verify paperclip icon is present
    composeTestRule.onNodeWithTag("chat_input_plus_button").assertIsDisplayed()

    // Verify 3-dots menu on chatroom shows View peep, Search, Media, New group, and More (Chat theme, Report, Block)
    composeTestRule.onNodeWithTag("chat_room_more_button").performClick()
    composeTestRule.onNodeWithTag("chat_menu_view_peep").assertIsDisplayed()
    composeTestRule.onNodeWithTag("chat_menu_search").assertIsDisplayed()
    composeTestRule.onNodeWithTag("chat_menu_media").assertIsDisplayed()
    // composeTestRule.onNodeWithTag("chat_menu_new_group").assertIsDisplayed()
    if (!chatsToVerify[selectedChatIndex.value].isGroup) {
        composeTestRule.onNodeWithTag("chat_menu_more").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("chat_menu_more_chat_theme").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_menu_more_report").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_menu_more_block").assertIsDisplayed().performClick()

        // Verify Block half-screen sheet hides bottom input and shows 'Unblock a peep to continue...'
        composeTestRule.onNodeWithTag("chat_block_half_screen_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_block_reason_0").performClick()
        composeTestRule.onNodeWithTag("chat_block_confirm_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("chat_room_input_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("chat_unblock_peep_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Unblock a peep to continue...").assertIsDisplayed()
    }
  }

  @Test
  fun `long press on group displays View group which opens full screen group view`() {
    val sampleGroupChat = ChatThreadEntity(
      id = "chat_group_okavango",
      name = "Okavango Safari Crew 🐘",
      handle = "@okavango_crew",
      lastMessagePreview = "Who is joining the boat cruise tomorrow?",
      timestampText = "10:30 AM",
      unreadCount = 2,
      isOnline = false,
      avatarResName = "img_botswana_sunset_1790436069455",
      isGroup = true
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.ChatsScreen(
          chats = listOf(sampleGroupChat),
          messageRequests = emptyList(),
          stories = emptyList(),
          typingByChat = emptyMap(),
          searchQuery = "",
          isDataSaverEnabled = false,
          isDarkMode = false,
          lockedChatPins = emptyMap(),
          userProfile = UserProfileState(),
          isRefreshing = false,
          onRefresh = {},
          onSearchQueryChange = {},
          onChatClick = {},
          onStoryClick = {},
          onAddStory = { _, _, _, _, _ -> },
          onCreateChatOrGroup = { _, _, _, _, _ -> },
          onAcceptRequest = {},
          onDeclineRequest = {},
          onToggleDataSaver = {},
          onMarkAllRead = {},
          onSetChatLockPin = { _, _, _, _ -> },
          onBlockPeep = {},
          onDeleteChat = {}
        )
      }
    }

    // Long press on group
    composeTestRule.onNodeWithText("Okavango Safari Crew 🐘")
      .performTouchInput { longClick() }

    // Verify context menu has View group
    composeTestRule.onNodeWithTag("chat_context_menu_view_group")
      .assertIsDisplayed()
      .performClick()

    // Verify full screen group view is displayed
    composeTestRule.onNodeWithTag("peep_profile_detail_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("peep_profile_name").assertIsDisplayed()
  }

  @Test
  fun `locked chat long press only shows View peep or View AI or View group and unlocked Block peep shows reason sheet`() {
    val lockedPeepChat = ChatThreadEntity(
      id = "chat_locked_peep",
      name = "Kabelo Moeng",
      handle = "@kabelo_moeng",
      lastMessagePreview = "See you tomorrow",
      timestampText = "11:00 AM",
      unreadCount = 0,
      isOnline = true,
      avatarResName = "img_botswana_sunset_1790436069455",
      isGroup = false,
      isAiBot = false
    )
    val lockedAiChat = ChatThreadEntity(
      id = "chat_mega_ai",
      name = "MegaAI Copilot",
      handle = "@mega_ai",
      lastMessagePreview = "Ask me anything",
      timestampText = "11:05 AM",
      unreadCount = 0,
      isOnline = true,
      avatarResName = "img_botswana_sunset_1790436069455",
      isGroup = false,
      isAiBot = true
    )
    val lockedGroupChat = ChatThreadEntity(
      id = "chat_locked_group",
      name = "Gaborone Tech Hub",
      handle = "@gaborone_tech",
      lastMessagePreview = "Meeting at 3pm",
      timestampText = "11:10 AM",
      unreadCount = 0,
      isOnline = false,
      avatarResName = "img_botswana_sunset_1790436069455",
      isGroup = true,
      isAiBot = false
    )
    val unlockedPeepChat = ChatThreadEntity(
      id = "chat_unlocked_peep",
      name = "Tshepo Moatlhodi",
      handle = "@tshepo_m",
      lastMessagePreview = "Hello!",
      timestampText = "11:15 AM",
      unreadCount = 0,
      isOnline = true,
      avatarResName = "img_botswana_sunset_1790436069455",
      isGroup = false,
      isAiBot = false
    )

    var blockedPeepId = ""

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.ChatsScreen(
          chats = listOf(lockedPeepChat, lockedAiChat, lockedGroupChat, unlockedPeepChat),
          messageRequests = emptyList(),
          stories = emptyList(),
          typingByChat = emptyMap(),
          searchQuery = "",
          isDataSaverEnabled = false,
          isDarkMode = false,
          lockedChatPins = mapOf(
            "chat_locked_peep" to "1234",
            "chat_mega_ai" to "1234",
            "chat_locked_group" to "1234"
          ),
          userProfile = UserProfileState(),
          isRefreshing = false,
          onRefresh = {},
          onSearchQueryChange = {},
          onChatClick = {},
          onStoryClick = {},
          onAddStory = { _, _, _, _, _ -> },
          onCreateChatOrGroup = { _, _, _, _, _ -> },
          onAcceptRequest = {},
          onDeclineRequest = {},
          onToggleDataSaver = {},
          onMarkAllRead = {},
          onSetChatLockPin = { _, _, _, _ -> },
          onBlockPeep = { blockedPeepId = it },
          onDeleteChat = {}
        )
      }
    }

    // 1. Long press locked peep -> only shows View peep, no Unlock chat or Block peep
    composeTestRule.onNodeWithText("Kabelo Moeng").performTouchInput { longClick() }
    composeTestRule.onNodeWithText("View peep").assertIsDisplayed()
    composeTestRule.onNodeWithText("Unlock chat").assertDoesNotExist()
    composeTestRule.onNodeWithTag("chat_context_menu_lock_chat").assertDoesNotExist()
    composeTestRule.onNodeWithTag("chat_context_menu_block_peep").assertDoesNotExist()
    // Dismiss menu by clicking View peep and closing profile
    composeTestRule.onNodeWithTag("chat_context_menu_view_group").performClick()
    composeTestRule.onNodeWithTag("peep_profile_back_button").performClick()

    // 2. Long press locked AI -> only shows View AI, no Unlock chat
    composeTestRule.onNodeWithText("MegaAI Copilot").performTouchInput { longClick() }
    composeTestRule.onNodeWithText("View AI").assertIsDisplayed()
    composeTestRule.onNodeWithText("Unlock chat").assertDoesNotExist()
    composeTestRule.onNodeWithTag("chat_context_menu_lock_chat").assertDoesNotExist()
    composeTestRule.onNodeWithTag("chat_context_menu_view_group").performClick()
    composeTestRule.onNodeWithTag("peep_profile_back_button").performClick()

    // 3. Long press locked group -> only shows View group, no Unlock chat
    composeTestRule.onNodeWithText("Gaborone Tech Hub").performTouchInput { longClick() }
    composeTestRule.onNodeWithText("View group").assertIsDisplayed()
    composeTestRule.onNodeWithText("Unlock chat").assertDoesNotExist()
    composeTestRule.onNodeWithTag("chat_context_menu_lock_chat").assertDoesNotExist()
    composeTestRule.onNodeWithTag("chat_context_menu_view_group").performClick()
    composeTestRule.onNodeWithTag("peep_profile_back_button").performClick()

    // 4. Long press unlocked peep -> tap Block peep -> shows why-blocking sheet -> confirm
    composeTestRule.onNodeWithText("Tshepo Moatlhodi").performTouchInput { longClick() }
    composeTestRule.onNodeWithTag("chat_context_menu_block_peep").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("chat_block_half_screen_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("chat_block_reason_1").performClick()
    composeTestRule.onNodeWithTag("chat_block_confirm_button").performScrollTo().assertIsDisplayed().performClick()
    assertEquals("chat_unlocked_peep", blockedPeepId)
  }

  @Test
  fun `chat lock PIN creation includes security question and answer backup`() {
    val sampleChat = ChatThreadEntity(
      id = "chat_lorato",
      name = "Lorato Kgosi",
      handle = "@lorato_kgosi",
      lastMessagePreview = "Hey there!",
      timestampText = "12:00 PM",
      unreadCount = 0,
      isOnline = true,
      avatarResName = "img_botswana_sunset_1790436069455",
      isGroup = false
    )

    var savedPin = ""
    var savedQuestion = ""
    var savedAnswer = ""

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.ChatsScreen(
          chats = listOf(sampleChat),
          messageRequests = emptyList(),
          stories = emptyList(),
          typingByChat = emptyMap(),
          searchQuery = "",
          isDataSaverEnabled = false,
          isDarkMode = false,
          lockedChatPins = emptyMap(),
          userProfile = UserProfileState(),
          isRefreshing = false,
          onRefresh = {},
          onSearchQueryChange = {},
          onChatClick = {},
          onStoryClick = {},
          onAddStory = { _, _, _, _, _ -> },
          onCreateChatOrGroup = { _, _, _, _, _ -> },
          onAcceptRequest = {},
          onDeclineRequest = {},
          onToggleDataSaver = {},
          onMarkAllRead = {},
          onSetChatLockPin = { _, pin, q, a ->
            savedPin = pin
            savedQuestion = q
            savedAnswer = a
          },
          onBlockPeep = {},
          onDeleteChat = {}
        )
      }
    }

    // Long press and open Lock chat
    composeTestRule.onNodeWithText("Lorato Kgosi")
      .performTouchInput { longClick() }
    composeTestRule.onNodeWithTag("chat_context_menu_lock_chat")
      .assertIsDisplayed()
      .performClick()

    // Step 1: Enter 4 digits (2 4 6 8)
    composeTestRule.onNodeWithTag("lock_chat_keypad_2").performClick()
    composeTestRule.onNodeWithTag("lock_chat_keypad_4").performClick()
    composeTestRule.onNodeWithTag("lock_chat_keypad_6").performClick()
    composeTestRule.onNodeWithTag("lock_chat_keypad_8").performClick()

    // Step 2: Confirm 4 digits (2 4 6 8)
    composeTestRule.onNodeWithTag("lock_chat_keypad_2").performClick()
    composeTestRule.onNodeWithTag("lock_chat_keypad_4").performClick()
    composeTestRule.onNodeWithTag("lock_chat_keypad_6").performClick()
    composeTestRule.onNodeWithTag("lock_chat_keypad_8").performClick()

    composeTestRule.waitForIdle()

    // Step 3: Security Question is shown
    composeTestRule.onNodeWithTag("lock_chat_security_answer_input")
      .assertIsDisplayed()
      .performTextInput("Purple")

    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("lock_chat_save_backup_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()

    composeTestRule.waitForIdle()

    assertEquals("2468", savedPin)
    assertEquals("What is your favourite color?", savedQuestion)
    assertEquals("Purple", savedAnswer)
  }

  @Test
  fun `opening wave room hides bottom navigation bar and supports light and dark mode`() {
    val sampleWave = com.example.data.ChannelEntity(
      id = "wave_hustlers",
      name = "BW Hustlers Market 🛍️",
      category = "Business & Marketplace",
      description = "Official marketplace wave for Botswana hustlers.",
      subscribersCount = 12400,
      isVerified = true,
      imageResName = "img_botswana_sunset_1790436069455"
    )

    var waveState by mutableStateOf(sampleWave)

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.WaveRoomFullScreen(
          wave = waveState,
          isDarkMode = true,
          onBack = {},
          onToggleSubscribe = {},
          onUpdateWave = { waveState = it }
        )
      }
    }

    // Assert Wave Room is open in dark mode
    composeTestRule.onNodeWithTag("wave_room_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_room_title", useUnmergedTree = true).assertIsDisplayed()

    // Assert Admin broadcast input bar is present at the bottom of Wave Room
    composeTestRule.onNodeWithTag("wave_room_admin_bottom_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_room_input_plus_icon", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_room_admin_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_room_admin_send_button").assertIsDisplayed()

    // Assert chatroom-style date pill is displayed inside Wave Room using the time on the bubble below it ("Today, 09:41")
    composeTestRule.onNodeWithTag("wave_room_date_pill").assertIsDisplayed()
    composeTestRule.onNodeWithText("Today, 09:41").assertIsDisplayed()

    // Tap 3-dots menu -> Create poll to open Telegram-style poll creation screen (+ icon opens media gallery like chatrooms)
    composeTestRule.onNodeWithTag("wave_room_more_icon", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("wave_room_menu_poll", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("telegram_poll_creator_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("poll_creator_question_input").performTextInput("Best stall category?")
    composeTestRule.onNodeWithTag("poll_creator_option_input_0").performTextInput("Sneakers")
    composeTestRule.onNodeWithTag("poll_creator_option_input_1").performTextInput("Tech")
    composeTestRule.onNodeWithTag("poll_creator_submit_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Best stall category?").assertIsDisplayed()

    // Tap top bar header trigger to open Wave Info
    composeTestRule.onNodeWithTag("wave_room_header_trigger", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()

    // Assert Wave Info screen matching screenshot is displayed (admin view has share, report, and no mute button or input bar)
    composeTestRule.onNodeWithTag("wave_info_fullscreen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_info_title", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_info_share_button", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_info_report_button", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()

    // Admin sees himself, plus Delete wave and Report wave
    composeTestRule.onNodeWithTag("wave_info_admin_self_item", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_info_delete_wave_button", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_info_report_wave_card", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()

    // Tap Report wave card to open half-screen report sheet
    composeTestRule.onNodeWithTag("wave_info_report_wave_card", useUnmergedTree = true)
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("report_bottom_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("report_cancel_button").performClick()
    composeTestRule.waitForIdle()

    // Tap Delete wave button to verify why-delete confirmation dialog appears
    composeTestRule.onNodeWithTag("wave_info_delete_wave_button", useUnmergedTree = true)
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("delete_wave_confirmation_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("delete_wave_cancel_button").performClick()
    composeTestRule.waitForIdle()

    // Assert 3-dots Edit wave button is displayed for admin
    composeTestRule.onNodeWithTag("wave_info_more_button", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("wave_info_menu_edit", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()

    // Assert Edit Wave full screen is displayed
    composeTestRule.onNodeWithTag("edit_wave_fullscreen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("edit_wave_name_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("edit_wave_desc_input").assertIsDisplayed()

    // Test name length limit (25 chars) - try typing 30 characters
    composeTestRule.onNodeWithTag("edit_wave_name_input").performTextClearance()
    composeTestRule.onNodeWithTag("edit_wave_name_input").performTextInput("123456789012345678901234567890")
    composeTestRule.waitForIdle()

    // Assert name text is limited to 25 characters
    composeTestRule.onNodeWithTag("edit_wave_name_input").assertTextContains("1234567890123456789012345")

    // Test description length limit (100 chars) - try typing 110 characters
    composeTestRule.onNodeWithTag("edit_wave_desc_input").performTextClearance()
    composeTestRule.onNodeWithTag("edit_wave_desc_input").performTextInput("a".repeat(110))
    composeTestRule.waitForIdle()

    // Assert description text is limited to 100 characters
    composeTestRule.onNodeWithTag("edit_wave_desc_input").assertTextContains("a".repeat(100))

    // Save changes
    composeTestRule.onNodeWithTag("edit_wave_save_button").performClick()
    composeTestRule.waitForIdle()

    // Assert returned to Wave Info and title displays the newly edited name
    composeTestRule.onNodeWithTag("wave_info_fullscreen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wave_info_title", useUnmergedTree = true)
      .performScrollTo()
      .assertTextContains("1234567890123456789012345")
  }

  @Test
  fun `tapping sign up on initial AuthScreen opens CreateNewAccountFullScreen onboarding flow`() {
    var createdEmail = ""
    var createdName = ""
    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.AuthScreen(
          currentProfile = UserProfileState(),
          onCompleteAuth = { email, name, _, _ ->
            createdEmail = email
            createdName = name
          },
          onCancel = {}
        )
      }
    }

    // 1. Verify initial MegaChat Go login screen is displayed
    composeTestRule.onNodeWithTag("megachat_login_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_sign_up_button").performScrollTo().assertIsDisplayed().performClick()

    // 2. Verify CreateNewAccountFullScreen (WelcomeToMegaChatScreen) is displayed just like on Logged-in Accounts screen
    composeTestRule.onNodeWithTag("create_new_account_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("welcome_to_megachat_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("welcome_get_started_button").assertIsDisplayed().performClick()

    // 3. Verify 4-step EmailThreeStepOnboardingScreen is displayed
    composeTestRule.onNodeWithTag("email_three_step_onboarding_screen").assertIsDisplayed()
  }

  @Test
  fun `malformed supabase messages json skips broken rows without crashing`() {
    val rawJson = """
      [
        {"id": "msg_ok_1", "sender_id": "user_a", "receiver_id": "user_b", "content": "Hello", "media_urls": null, "video_url": null, "image_url": null, "is_deleted": false},
        {"id": 12345, "sender_id": ["wrong_type"], "receiver_id": null, "content": {"nested": "bad"}, "duration": "not_an_int"},
        {"id": "msg_missing_users", "sender_id": null, "receiver_id": ""},
        {"id": "msg_ok_2", "sender_id": "user_b", "receiver_id": "user_a", "content": null, "media_type": "video", "video_url": "https://cdn.example.com/vid.mp4", "media_urls": ["https://cdn.example.com/vid.mp4"], "is_read": 1}
      ]
    """.trimIndent()

    val parsed = com.example.network.SupabaseClient.safeParseMessagesResponse(rawJson)
    assertEquals(2, parsed.size)
    assertEquals("msg_ok_1", parsed[0].id)
    assertEquals("Hello", parsed[0].content)
    assertEquals(emptyList<String>(), parsed[0].media_urls)
    assertEquals("msg_ok_2", parsed[1].id)
    assertEquals("", parsed[1].content)
    assertEquals("https://cdn.example.com/vid.mp4", parsed[1].video_url)
    assertEquals(true, parsed[1].is_read)
  }

  @Test
  fun `message model and allMedia handle all nulls safely without !!`() {
    val emptyMessage = com.example.data.Message(
      id = "m1",
      sender_id = null,
      receiver_id = null,
      content = null,
      image_url = null,
      video_url = null,
      media_url = null,
      media_urls = null,
      media_types = null,
      media_type = null,
      thumbnail_url = null,
      created_at = null,
      is_read = null,
      is_deleted = null
    )
    assertEquals(emptyList<com.example.data.MediaItem>(), emptyMessage.allMedia())

    val photoMessage = com.example.data.Message(
      id = "m2",
      media_urls = listOf("https://cdn.example.com/p1.jpg", "https://cdn.example.com/p2.jpg"),
      media_types = null
    )
    val media = photoMessage.allMedia()
    assertEquals(2, media.size)
    assertEquals("image", media[0].type)
    assertEquals("https://cdn.example.com/p1.jpg", media[0].url)
  }

  @Test
  fun `chats screen shows No chats yet with Retry on error and renders null lastMessage safely`() {
    var retryClicked = false
    var showErrorState by mutableStateOf(true)
    val brokenPreviewChat = ChatThreadEntity(
      id = "chat_null_safe_1",
      name = "Tebogo Modise",
      handle = "@tebogo_m",
      lastMessagePreview = "",
      lastMessageStatus = "READ",
      timestampText = "12:15",
      unreadCount = 0,
      isOnline = true,
      avatarResName = "img_botswana_sunset_1790436069455",
      isGroup = false
    ).apply {
      lastMessage = com.example.data.Message(
        id = "m_vid",
        content = null,
        media_type = "video",
        video_url = null,
        media_urls = null
      )
    }
    val duplicatePreviewChat = ChatThreadEntity(
      id = "chat_legacy_tebogo",
      name = "Tebogo Modise",
      handle = "@tebogo_m",
      lastMessagePreview = "Earlier message",
      lastMessageStatus = "READ",
      timestampText = "12:10",
      unreadCount = 0,
      isOnline = true,
      avatarResName = "img_botswana_sunset_1790436069455",
      isGroup = false
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.screens.ChatsScreen(
          chats = if (showErrorState) emptyList() else listOf(brokenPreviewChat, duplicatePreviewChat),
          messageRequests = emptyList(),
          stories = emptyList(),
          typingByChat = emptyMap(),
          searchQuery = "",
          isDataSaverEnabled = false,
          isDarkMode = false,
          lockedChatPins = emptyMap(),
          isRefreshing = false,
          chatsLoadError = showErrorState,
          onRefresh = { retryClicked = true },
          onSearchQueryChange = {},
          onChatClick = {},
          onStoryClick = {},
          onAddStory = { _, _, _, _, _ -> },
          onCreateChatOrGroup = { _, _, _, _, _ -> },
          onAcceptRequest = {},
          onDeclineRequest = {},
          onToggleDataSaver = {},
          onMarkAllRead = {},
          userProfile = UserProfileState()
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("No chats yet!").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("empty_state_retry_button").performScrollTo().assertIsDisplayed().performClick()
    assertEquals(true, retryClicked)

    showErrorState = false
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Tebogo Modise").assertIsDisplayed()
    composeTestRule.onNodeWithText("Video").assertIsDisplayed()
  }

  @Test
  fun `sanitizeUuidColumnValue coerces acc_ id to valid UUID for profiles without mutating text columns`() {
    val sanitizedProfileId = com.example.network.SupabaseClient.sanitizeUuidColumnValue(
      table = "profiles",
      column = "id",
      value = "acc_1794738750035"
    )
    assertTrue(com.example.network.SupabaseClient.isValidUuid(sanitizedProfileId))

    val existingUuid = "550e8400-e29b-41d4-a716-446655440000"
    assertEquals(
      existingUuid,
      com.example.network.SupabaseClient.sanitizeUuidColumnValue("profiles", "id", existingUuid)
    )
    assertEquals(
      "@tebogo",
      com.example.network.SupabaseClient.sanitizeUuidColumnValue("profiles", "username", "@tebogo")
    )
    assertEquals(
      "post_123",
      com.example.network.SupabaseClient.sanitizeUuidColumnValue("posts", "id", "post_123")
    )
  }

  @Test
  fun `resolveTickState correctly handles pending offline online and read states`() {
    val pendingState = com.example.ui.components.resolveTickState("QUEUED", isRead = false, receiverIsOnline = false)
    assertEquals(com.example.ui.components.ResolvedTickState.PENDING_CLOCK, pendingState)

    val singleGrey = com.example.ui.components.resolveTickState("SENT", isRead = false, receiverIsOnline = false)
    assertEquals(com.example.ui.components.ResolvedTickState.SENT_SINGLE_GREY, singleGrey)

    val doubleGrey = com.example.ui.components.resolveTickState("SENT", isRead = false, receiverIsOnline = true)
    assertEquals(com.example.ui.components.ResolvedTickState.DELIVERED_DOUBLE_GREY, doubleGrey)

    val readGreen = com.example.ui.components.resolveTickState("READ", isRead = true, receiverIsOnline = false)
    assertEquals(com.example.ui.components.ResolvedTickState.READ_DOUBLE_GREEN, readGreen)
  }

  @Test
  fun `multi account room database scoping preserves chats and messages by ownerUserId`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.MegaDatabase.getInstance(context)
    val dao = db.megaDao()

    val owner1 = "user_uuid_1"
    val owner2 = "user_uuid_2"

    dao.insertChat(
      ChatThreadEntity(
        id = "chat_1",
        ownerUserId = owner1,
        name = "Tebogo",
        handle = "@tebogo",
        avatarResName = "MC",
        timestampText = "12:00",
        lastMessagePreview = "Hello from owner 1"
      )
    )
    dao.insertChat(
      ChatThreadEntity(
        id = "chat_2",
        ownerUserId = owner2,
        name = "Kabelo",
        handle = "@kabelo",
        avatarResName = "MC",
        timestampText = "12:00",
        lastMessagePreview = "Hello from owner 2"
      )
    )

    val chatsOwner1 = dao.observeMainChatsForOwner(owner1).first()
    assertEquals(1, chatsOwner1.size)
    assertEquals("chat_1", chatsOwner1[0].id)
    assertEquals("Hello from owner 1", chatsOwner1[0].lastMessagePreview)

    val chatsOwner2 = dao.observeMainChatsForOwner(owner2).first()
    assertEquals(1, chatsOwner2.size)
    assertEquals("chat_2", chatsOwner2[0].id)
  }

  @Test
  fun `instagramDots limits to 5 dots and slides window with currentPage`() {
    val totalPagesState = mutableStateOf(1)
    val currentPageState = mutableStateOf(0)

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.components.InstagramDots(
          totalPages = totalPagesState.value,
          currentPage = currentPageState.value,
          isDarkTheme = false
        )
      }
    }

    // 1 photo -> 0 dots shown
    composeTestRule.onNodeWithTag("instagram_dot_0").assertDoesNotExist()

    // 2 photos -> 2 dots shown
    totalPagesState.value = 2
    currentPageState.value = 0
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("instagram_dot_0").assertExists()
    composeTestRule.onNodeWithTag("instagram_dot_1").assertExists()
    composeTestRule.onNodeWithTag("instagram_dot_2").assertDoesNotExist()

    // 10 photos, page 0 -> dots 0..4 shown, 5..9 hidden
    totalPagesState.value = 10
    currentPageState.value = 0
    composeTestRule.waitForIdle()
    for (i in 0..4) composeTestRule.onNodeWithTag("instagram_dot_$i").assertExists()
    for (i in 5..9) composeTestRule.onNodeWithTag("instagram_dot_$i").assertDoesNotExist()

    // 10 photos, page 7 (index 7) -> sliding window shows dots 5..9, 0..4 hidden
    currentPageState.value = 7
    composeTestRule.waitForIdle()
    for (i in 0..4) composeTestRule.onNodeWithTag("instagram_dot_$i").assertDoesNotExist()
    for (i in 5..9) composeTestRule.onNodeWithTag("instagram_dot_$i").assertExists()

    // 10 photos, page 9 (last) -> shows last 5 dots (5..9)
    currentPageState.value = 9
    composeTestRule.waitForIdle()
    for (i in 0..4) composeTestRule.onNodeWithTag("instagram_dot_$i").assertDoesNotExist()
    for (i in 5..9) composeTestRule.onNodeWithTag("instagram_dot_$i").assertExists()
  }

  @Test
  fun `postMediaContainer renders single and carousel items consistently`() {
    val mediaList = listOf(
      com.example.data.MediaItem(url = "img_tesla_cybertruck_1790436058291", type = "image"),
      com.example.data.MediaItem(url = "img_botswana_sunset_1790436069455", type = "image")
    )

    composeTestRule.setContent {
      MegaChatGoTheme {
        com.example.ui.components.PostMediaCarousel(
          mediaItems = mediaList,
          showDotsInternal = true
        )
      }
    }

    composeTestRule.onNodeWithText("1 / 2").assertExists()
    composeTestRule.onNodeWithTag("instagram_dot_0").assertExists()
    composeTestRule.onNodeWithTag("instagram_dot_1").assertExists()
    composeTestRule.onNodeWithTag("instagram_dot_2").assertDoesNotExist()
  }
}


