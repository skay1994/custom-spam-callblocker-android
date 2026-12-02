package dev.skay1994.callblocker.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import dev.skay1994.callblocker.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BlockLogActionsTest {

    @Test
    fun `dial intent opens the dialer with the e164 number and no extras`() {
        val intent = requireNotNull(dialIntent("5511988887777"))

        assertEquals(Intent.ACTION_DIAL, intent.action)
        assertEquals(Uri.parse("tel:5511988887777"), intent.data)
        assertNull(intent.extras)
        assertNull(intent.component)
    }

    @Test
    fun `foreign number goes to the dialer with a plus sign`() {
        val intent = requireNotNull(dialIntent("14155550100"))

        assertEquals(Intent.ACTION_DIAL, intent.action)
        assertEquals(Uri.parse("tel:+14155550100"), intent.data)
    }

    @Test
    fun `dial intent strips formatting and is null without digits`() {
        assertEquals(
            Uri.parse("tel:5511988887777"),
            dialIntent("+55 (11) 98888-7777")?.data,
        )
        assertNull(dialIntent(""))
        assertNull(dialIntent("sem número"))
    }

    @Test
    fun `allow label follows the state`() {
        assertEquals(R.string.action_allow_number, allowActionLabel(AllowActionState.ALLOW))
        assertEquals(
            R.string.action_block_number,
            allowActionLabel(AllowActionState.ALREADY_ALLOWED),
        )
        assertEquals(
            R.string.action_allow_number,
            allowActionLabel(AllowActionState.UNAVAILABLE),
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Permitir número", context.getString(R.string.action_allow_number))
        assertEquals("Bloquear número", context.getString(R.string.action_block_number))
    }

    @Test
    fun `brazilian number can be allowed and called`() {
        val actions = blockLogActions("5511988887777", alreadyAllowed = false)

        assertEquals(AllowActionState.ALLOW, actions.allow)
        assertTrue(actions.canCall)
    }

    @Test
    fun `already allowed number disables the allow action but keeps the call`() {
        val actions = blockLogActions("5511988887777", alreadyAllowed = true)

        assertEquals(AllowActionState.ALREADY_ALLOWED, actions.allow)
        assertTrue(actions.canCall)
    }

    @Test
    fun `foreign number cannot be allowed but can be called`() {
        val actions = blockLogActions("14155550100", alreadyAllowed = false)

        assertEquals(AllowActionState.UNAVAILABLE, actions.allow)
        assertTrue(actions.canCall)
    }

    @Test
    fun `number without digits disables both actions`() {
        val actions = blockLogActions("sem número", alreadyAllowed = false)

        assertEquals(AllowActionState.UNAVAILABLE, actions.allow)
        assertFalse(actions.canCall)
    }
}
