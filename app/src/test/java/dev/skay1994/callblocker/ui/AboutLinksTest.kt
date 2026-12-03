package dev.skay1994.callblocker.ui

import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AboutLinksTest {

    private val repository = "https://github.com/skay1994/custom-spam-callblocker-android"

    @Test
    fun `repository and latest release urls are the published ones`() {
        assertEquals(repository, repositoryUrl)
        assertEquals("$repository/releases/latest", latestReleaseUrl)
    }

    @Test
    fun `release tag url points at the given version`() {
        assertEquals("$repository/releases/tag/v0.1.2", releaseTagUrl("0.1.2"))
        assertEquals("$repository/releases/tag/v0.1.2", releaseTagUrl("v0.1.2"))
        assertEquals("$repository/releases/tag/v0.1.2", releaseTagUrl(" 0.1.2 "))
    }

    @Test
    fun `blank versions fall back to the latest release`() {
        assertEquals(latestReleaseUrl, releaseTagUrl(""))
        assertEquals(latestReleaseUrl, releaseTagUrl("   "))
        assertEquals(latestReleaseUrl, releaseTagUrl("v"))
    }

    @Test
    fun `browser intent opens the url without extras, category or flags`() {
        val url = releaseTagUrl("0.1.2")

        val intent = browserIntent(url)

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(url, intent.data.toString())
        assertNull(intent.extras)
        assertNull(intent.categories)
        assertEquals(0, intent.flags)
    }

    @Test
    fun `openBrowser reports false when no app handles the link`() {
        val context = object : ContextWrapper(null) {
            override fun startActivity(intent: Intent) {
                throw ActivityNotFoundException("sem navegador")
            }
        }

        assertFalse(openBrowser(context, latestReleaseUrl))
    }

    @Test(expected = IllegalStateException::class)
    fun `openBrowser lets unexpected failures propagate`() {
        val context = object : ContextWrapper(null) {
            override fun startActivity(intent: Intent) {
                throw IllegalStateException("erro de programação")
            }
        }

        openBrowser(context, latestReleaseUrl)
    }
}
