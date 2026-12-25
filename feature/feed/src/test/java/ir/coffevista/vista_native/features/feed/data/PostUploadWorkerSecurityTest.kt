package ir.coffevista.vista_native.features.feed.data

import ir.coffevista.vista_native.core.model.session.AuthenticatedContext
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostUploadWorkerSecurityTest {

    private fun signedIn(userId: String) = AuthenticationState.SignedIn(
        context = AuthenticatedContext(
            userId = userId,
            profileCompleted = true,
            passwordRequired = false,
            offline = false,
        ),
    )

    @Test
    fun ownerActiveOnlyWhenSignedInAsExactSameUser() {
        assertTrue(isPostUploadOwnerActive(signedIn("user-a"), "user-a"))
        assertFalse(isPostUploadOwnerActive(signedIn("user-b"), "user-a"))
        assertFalse(isPostUploadOwnerActive(AuthenticationState.SignedOut, "user-a"))
        assertFalse(isPostUploadOwnerActive(AuthenticationState.Unknown, "user-a"))
        assertFalse(isPostUploadOwnerActive(signedIn(""), ""))
        assertFalse(isPostUploadOwnerActive(signedIn("user-a"), ""))
    }
}
