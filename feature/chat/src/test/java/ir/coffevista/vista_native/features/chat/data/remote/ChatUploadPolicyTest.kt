package ir.coffevista.vista_native.features.chat.data.remote

import ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class ChatUploadPolicyTest {
    private val policy = ChatUploadPolicy(now = { 1_000L })

    @Test
    fun `normal premium and blue badge limits match tier policy`() {
        assertEquals(ChatUploadPolicy.NORMAL_MAX_BYTES, policy.maxBytes(null))
        assertEquals(
            ChatUploadPolicy.PREMIUM_MAX_BYTES,
            policy.maxBytes(profile(role = "premium", days = 1)),
        )
        assertEquals(
            ChatUploadPolicy.BLUE_MAX_BYTES,
            policy.maxBytes(
                profile(
                    verified = true,
                    verificationType = "blueTick",
                ),
            ),
        )
        assertEquals(
            ChatUploadPolicy.PREMIUM_MAX_BYTES,
            policy.maxBytes(profile(verified = true, verificationType = "goldTick")),
        )
        assertEquals(
            ChatUploadPolicy.PREMIUM_MAX_BYTES,
            policy.maxBytes(profile(verified = true, verificationType = "blackTick")),
        )
        assertEquals(
            ChatUploadPolicy.NORMAL_MAX_BYTES,
            policy.maxBytes(profile(role = "premium", days = 0)),
        )
    }

    @Test
    fun `normal account cannot cross 10MB while gold or black reach 50MB and blue reaches 100MB`() {
        assertRejects {
            validatePdf(size = ChatUploadPolicy.NORMAL_MAX_BYTES + 1, profile = null)
        }
        assertEquals(
            AttachmentKind.DOCUMENT,
            validatePdf(
                size = ChatUploadPolicy.PREMIUM_MAX_BYTES,
                profile = profile(role = "premium", days = 2),
            ).kind,
        )
        assertRejects {
            validatePdf(
                size = ChatUploadPolicy.PREMIUM_MAX_BYTES + 1,
                profile = profile(role = "premium", days = 2),
            )
        }
        assertEquals(
            AttachmentKind.DOCUMENT,
            validatePdf(
                size = ChatUploadPolicy.BLUE_MAX_BYTES,
                profile = profile(verified = true, verificationType = "blueTick"),
            ).kind,
        )
    }

    @Test
    fun `content signature defeats extension and mime spoofing`() {
        assertRejects {
            policy.validate(
                fileName = "fake.jpg",
                declaredMimeType = "image/jpeg",
                declaredKind = AttachmentKind.IMAGE,
                sizeBytes = 100,
                header = "%PDF-1.7".encodeToByteArray(),
                profile = null,
            )
        }
        assertRejects {
            policy.validate(
                fileName = "real.pdf",
                declaredMimeType = "image/jpeg",
                declaredKind = AttachmentKind.DOCUMENT,
                sizeBytes = 100,
                header = "%PDF-1.7".encodeToByteArray(),
                profile = null,
            )
        }
    }

    @Test
    fun `image gif video audio voice and pdf signatures are canonicalized`() {
        assertEquals(
            AttachmentKind.IMAGE,
            validate("image.png", "image/png", AttachmentKind.IMAGE, png()).kind,
        )
        assertEquals(
            AttachmentKind.GIF,
            validate("animation.gif", "image/gif", AttachmentKind.IMAGE, "GIF89a".encodeToByteArray()).kind,
        )
        assertEquals(
            AttachmentKind.VIDEO,
            validate("clip.mp4", "video/mp4", AttachmentKind.VIDEO, ftyp("isom")).kind,
        )
        assertEquals(
            AttachmentKind.AUDIO,
            validate("song.mp3", "audio/mpeg", AttachmentKind.AUDIO, "ID3".encodeToByteArray()).kind,
        )
        assertEquals(
            AttachmentKind.VOICE,
            validate("voice.m4a", "audio/mp4", AttachmentKind.VOICE, ftyp("M4A ")).kind,
        )
        assertEquals(AttachmentKind.DOCUMENT, validatePdf(100, null).kind)
    }

    private fun validatePdf(size: Long, profile: ChatUploadProfile?) = policy.validate(
        fileName = "document.pdf",
        declaredMimeType = "application/pdf",
        declaredKind = AttachmentKind.DOCUMENT,
        sizeBytes = size,
        header = "%PDF-1.7".encodeToByteArray(),
        profile = profile,
    )

    private fun validate(
        name: String,
        mime: String,
        kind: AttachmentKind,
        header: ByteArray,
    ) = policy.validate(name, mime, kind, 100, header, null)

    private fun profile(
        role: String? = null,
        days: Int? = null,
        verified: Boolean = false,
        verificationType: String? = null,
    ) = ChatUploadProfile(
        role = role,
        accountType = null,
        isVerified = verified,
        verificationType = verificationType,
        premiumDaysRemaining = days,
        subscriptionExpiresAtEpochMillis = null,
    )

    private fun png() = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    )

    private fun ftyp(brand: String): ByteArray = byteArrayOf(0, 0, 0, 20) +
        "ftyp".encodeToByteArray() + brand.padEnd(4).take(4).encodeToByteArray()

    private fun assertRejects(block: () -> Unit) {
        try {
            block()
            fail("Expected upload validation to reject the file")
        } catch (_: IllegalArgumentException) {
            Unit
        } catch (_: SecurityException) {
            Unit
        }
    }

    @Test
    fun `encrypted VE2F secret media bypasses plaintext magic check while still enforcing header and size`() {
        val ve2fHeader = "VE2F".encodeToByteArray() + ByteArray(28)
        val validated = policy.validate(
            fileName = "secret_photo.jpg",
            declaredMimeType = "image/jpeg",
            declaredKind = AttachmentKind.IMAGE,
            sizeBytes = 4096L,
            header = ve2fHeader,
            profile = null,
            validateContent = false,
        )
        assertEquals(AttachmentKind.IMAGE, validated.kind)
        assertEquals("image/jpeg", validated.mimeType)
        assertEquals("jpg", validated.extension)

        assertRejects {
            policy.validate(
                fileName = "secret_photo.jpg",
                declaredMimeType = "image/jpeg",
                declaredKind = AttachmentKind.IMAGE,
                sizeBytes = 4096L,
                header = png(),
                profile = null,
                validateContent = false,
            )
        }
        assertRejects {
            policy.validate(
                fileName = "secret_photo.jpg",
                declaredMimeType = "image/jpeg",
                declaredKind = AttachmentKind.IMAGE,
                sizeBytes = ChatUploadPolicy.NORMAL_MAX_BYTES + 1,
                header = ve2fHeader,
                profile = null,
                validateContent = false,
            )
        }
    }

    @Test
    fun `unsupported backend extensions are rejected and allowed chat formats pass`() {
        val rejectedCases = listOf(
            Triple("photo.heic", "image/heic", AttachmentKind.IMAGE) to ftyp("heic"),
            Triple("photo.bmp", "image/bmp", AttachmentKind.IMAGE) to byteArrayOf(0x42, 0x4D, 0, 0),
            Triple("video.mkv", "video/webm", AttachmentKind.VIDEO) to byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()),
            Triple("video.3gp", "video/3gpp", AttachmentKind.VIDEO) to ftyp("3gp4"),
            Triple("video.m4v", "video/x-m4v", AttachmentKind.VIDEO) to ftyp("mp42"),
            Triple("track.flac", "audio/flac", AttachmentKind.AUDIO) to "fLaC".encodeToByteArray(),
            Triple("archive.zip", "application/zip", AttachmentKind.DOCUMENT) to byteArrayOf(0x50, 0x4B, 0x03, 0x04),
            Triple("note.txt", "text/plain", AttachmentKind.DOCUMENT) to "hello".encodeToByteArray(),
        )
        rejectedCases.forEach { (meta, header) ->
            assertRejects {
                policy.validate(meta.first, meta.second, meta.third, 128L, header, null)
            }
        }

        assertEquals(
            AttachmentKind.AUDIO,
            validate("voice.opus", "audio/ogg", AttachmentKind.AUDIO, "OggS".encodeToByteArray()).kind,
        )
        assertEquals(
            AttachmentKind.AUDIO,
            validate("voice.weba", "audio/webm", AttachmentKind.AUDIO, byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte())).kind,
        )
    }
}
