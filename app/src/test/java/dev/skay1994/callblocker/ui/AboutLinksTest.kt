package dev.skay1994.callblocker.ui

import android.content.Intent
import org.junit.Assert.assertEquals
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
    fun `browser intent opens the url without extras or category`() {
        val url = releaseTagUrl("0.1.2")

        val intent = browserIntent(url)

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(url, intent.data.toString())
        assertNull(intent.extras)
        assertNull(intent.categories)
    }
}
