package com.example

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.UserProfileState
import com.example.ui.components.ProfileQrCodeHelper
import com.example.ui.screens.ThreadsStyleProfileQrBottomSheetContent
import com.example.ui.theme.MegaChatGoTheme
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class ProfileQrCodeRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `profile qr links always use single at symbol and never double at`() {
        val expected = "https://megachat-go.vercel.app/@tebogo_seroke"

        assertEquals("@tebogo_seroke", ProfileQrCodeHelper.normalizeSingleAtHandle("@tebogo_seroke"))
        assertEquals("@tebogo_seroke", ProfileQrCodeHelper.normalizeSingleAtHandle("tebogo_seroke"))
        assertEquals("@tebogo_seroke", ProfileQrCodeHelper.normalizeSingleAtHandle("@@tebogo_seroke"))

        assertEquals(expected, ProfileQrCodeHelper.buildProfileQrLink("@tebogo_seroke"))
        assertEquals(expected, ProfileQrCodeHelper.buildProfileQrLink("tebogo_seroke"))
        assertEquals(expected, ProfileQrCodeHelper.buildProfileQrLink("@@tebogo_seroke"))

        assertEquals(
            expected,
            ProfileQrCodeHelper.normalizeProfileQrLink(
                dbLink = "https://megachat-go.vercel.app/@tebogo_seroke",
                fallbackUsername = "@tebogo_seroke"
            )
        )
        assertEquals(
            expected,
            ProfileQrCodeHelper.normalizeProfileQrLink(
                dbLink = "https://megachat-go.vercel.app/@@tebogo_seroke",
                fallbackUsername = "@tebogo_seroke"
            )
        )
        assertEquals(
            expected,
            ProfileQrCodeHelper.normalizeProfileQrLink(
                dbLink = null,
                fallbackUsername = "@tebogo_seroke"
            )
        )
        assertFalse(expected.contains("@@"))
    }

    @Test
    fun `scanned target parser resolves valid profile urls and rejects invalid urls`() {
        val parsedUrl = ProfileQrCodeHelper.parseScannedProfileTarget(
            "https://megachat-go.vercel.app/@tebogo_seroke"
        )
        assertEquals("tebogo_seroke", parsedUrl.username)

        val parsedDoubleAt = ProfileQrCodeHelper.parseScannedProfileUsername(
            "https://megachat-go.vercel.app/@@tebogo_seroke"
        )
        assertEquals("tebogo_seroke", parsedDoubleAt)

        val parsedHandle = ProfileQrCodeHelper.parseScannedProfileUsername("@sarah_m")
        assertEquals("sarah_m", parsedHandle)

        val invalidExternalUrl = ProfileQrCodeHelper.parseScannedProfileTarget("https://example.com/unknown")
        assertEquals(null, invalidExternalUrl.username)
        assertEquals(null, invalidExternalUrl.userId)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `threads style qr png bitmap is black and white and scannable`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val qrLink = "https://megachat-go.vercel.app/@tebogo_seroke"

        val svg = ProfileQrCodeHelper.buildQrCodePayloadString(qrLink)
        assertTrue(svg.contains("fill=\"#000000\""))
        assertTrue(svg.contains("fill=\"#FFFFFF\""))

        val bitmap = ProfileQrCodeHelper.generateThreadsStyleQrPngBitmap(
            context = context,
            qrLink = qrLink,
            username = "@tebogo_seroke",
            avatarSource = "",
            displayName = "Tebogo Seroke",
            sizePx = 720
        )

        assertEquals(720, bitmap.width)
        assertTrue(bitmap.height > bitmap.width)
        // Corner pixel must be pure black (Threads style black background)
        assertEquals(AndroidColor.BLACK, bitmap.getPixel(4, 4))

        // Verify white QR modules are present
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        assertTrue(pixels.any { it == AndroidColor.WHITE })

        // Verify the inverted White-on-Black QR bitmap decodes back to the exact profile link
        val invertedPixels = IntArray(pixels.size) { i ->
            val p = pixels[i]
            val r = 255 - AndroidColor.red(p)
            val g = 255 - AndroidColor.green(p)
            val b = 255 - AndroidColor.blue(p)
            AndroidColor.rgb(r, g, b)
        }
        val qrCropSize = (width * 0.80f).toInt()
        val cropLeft = (width - qrCropSize) / 2
        val cropTop = ((width * 0.14f) - (width * 0.04f)).toInt().coerceAtLeast(0)
        val source = RGBLuminanceSource(width, height, invertedPixels)
            .crop(cropLeft, cropTop, qrCropSize, qrCropSize)
        val decoded = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)))
        assertNotNull(decoded)
        assertEquals(qrLink, decoded.text)
    }

    @Test
    fun `threads style qr bottom sheet displays username actions and triggers callbacks`() {
        val profile = UserProfileState(
            id = "user_123",
            name = "Tebogo Seroke",
            handle = "@tebogo_seroke",
            profileQrLink = "https://megachat-go.vercel.app/@tebogo_seroke"
        )
        var downloadClicks = 0
        var scanClicks = 0
        var copyClicks = 0
        var shareClicks = 0

        composeTestRule.setContent {
            MegaChatGoTheme {
                ThreadsStyleProfileQrBottomSheetContent(
                    profile = profile,
                    displayedName = "Tebogo Seroke",
                    onDownloadQr = { downloadClicks++ },
                    onScanQr = { scanClicks++ },
                    onCopyLink = { copyClicks++ },
                    onShareTo = { shareClicks++ }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("threads_style_qr_card_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_genuine_qr_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_qr_center_avatar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_qr_username_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("@tebogo_seroke").assertIsDisplayed()
        composeTestRule.onNodeWithText("https://megachat-go.vercel.app/@tebogo_seroke").assertIsDisplayed()

        composeTestRule.onNodeWithTag("download_profile_qr_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("scan_qr_camera_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("copy_profile_link_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("share_profile_external_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, downloadClicks)
        assertEquals(1, scanClicks)
        assertEquals(1, copyClicks)
        assertEquals(1, shareClicks)
    }
}
