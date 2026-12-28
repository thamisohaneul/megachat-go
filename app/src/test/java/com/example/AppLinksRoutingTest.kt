package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.orbit.OrbitInviteCodeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppLinksRoutingTest {

    private fun viewIntent(url: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url))

    @Test
    fun `manifest resolves https app links on both domains and preserves megachat-go schemes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val expectedActivity = MainActivity::class.java.name

        val handledUrls = listOf(
            "https://megachat-go.vercel.app/@alice",
            "https://megachat-go.vercel.app/p/post_123",
            "https://megachat-go.vercel.app/wave/wave_123",
            "https://thamisohaneul.github.io/megachat-go/orbit/?code=orb_p_abc123",
            "https://thamisohaneul.github.io/megachat-go/",
            "megachat-go://orbit?code=orb_p_abc123",
            "megachat-go://reset-password"
        )

        handledUrls.forEach { url ->
            val resolved = pm.queryIntentActivities(viewIntent(url), PackageManager.MATCH_DEFAULT_ONLY)
            assertTrue(
                "Expected MainActivity to resolve $url, found=${resolved.map { it.activityInfo.name }}",
                resolved.any { it.activityInfo.name == expectedActivity }
            )
        }

        val unrelatedGithubUrl = "https://thamisohaneul.github.io/other-repo/page"
        val unrelatedResolved = pm.queryIntentActivities(viewIntent(unrelatedGithubUrl), PackageManager.MATCH_DEFAULT_ONLY)
        assertFalse(
            "Expected $unrelatedGithubUrl not to resolve MainActivity due to pathPrefix=/megachat-go/",
            unrelatedResolved.any { it.activityInfo.name == expectedActivity }
        )
    }

    @Test
    fun `https and megachat-go links resolve to expected internal routes`() {
        assertEquals(
            "profile/alice",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/@alice"))
        )
        assertEquals(
            "profile/alice",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://thamisohaneul.github.io/megachat-go/@alice"))
        )
        assertEquals(
            "profile/alice",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/user/alice"))
        )
        assertEquals(
            "profile/alice",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/profile/alice"))
        )
        assertEquals(
            "self_profile",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/profile"))
        )
        assertEquals(
            "orbit/orb_p_abc123",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://thamisohaneul.github.io/megachat-go/orbit/?code=orb_p_abc123"))
        )
        assertEquals(
            "orb_p_abc123",
            OrbitInviteCodeHelper.extractCode("https://thamisohaneul.github.io/megachat-go/orbit/?code=orb_p_abc123")
        )
        assertEquals(
            "orbit",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://thamisohaneul.github.io/megachat-go/orbit/"))
        )
        assertEquals(
            "orbit/orb_o_xyz",
            MainActivity.resolveIntentToInternalLink(viewIntent("megachat-go://orbit?code=orb_o_xyz"))
        )
        assertEquals(
            "post/post42",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/p/post42"))
        )
        assertEquals(
            "post/post42",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/post/post42"))
        )
        assertEquals(
            "post/share42",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/s/share42"))
        )
        assertEquals(
            "/wave/wave9#post=p55",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/wave/wave9?post_id=p55"))
        )
        assertEquals(
            "/live/live12",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/live/live12"))
        )
        assertEquals(
            "/story/story7",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/story/story7"))
        )
        assertEquals(
            "/chat/chat88",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/chat/chat88"))
        )
        assertEquals(
            "messages",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/messages"))
        )
    }

    @Test
    fun `unhandled https paths report unhandled_path instead of crashing`() {
        assertEquals(
            "unhandled_path:/unknown-feature/test",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/unknown-feature/test"))
        )
        assertEquals(
            "unhandled_path:/megachat-go/unknown-feature",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://thamisohaneul.github.io/megachat-go/unknown-feature"))
        )
        assertEquals(
            "unhandled_path:/",
            MainActivity.resolveIntentToInternalLink(viewIntent("https://megachat-go.vercel.app/"))
        )
    }
}
