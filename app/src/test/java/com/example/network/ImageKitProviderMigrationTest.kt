package com.example.network

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageKitProviderMigrationTest {

    @After
    fun tearDown() {
        CloudinaryHelper.MEDIA_PROVIDER = CloudinaryHelper.MEDIA_PROVIDER_IMAGEKIT
    }

    @Test
    fun defaultProviderIsImageKitAndSwitchIsReversible() {
        assertEquals("imagekit", CloudinaryHelper.MEDIA_PROVIDER)
        assertTrue(CloudinaryHelper.useImageKit())
        assertEquals("https://ik.imagekit.io/0j6mxvpf7o", CloudinaryHelper.IMAGEKIT_URL_ENDPOINT)
        assertEquals("public_lC44y9Q7ZVjLbeUK+6P4k7ygSxw=", CloudinaryHelper.IMAGEKIT_PUBLIC_KEY)

        CloudinaryHelper.MEDIA_PROVIDER = CloudinaryHelper.MEDIA_PROVIDER_CLOUDINARY
        assertFalse(CloudinaryHelper.useImageKit())
    }

    @Test
    fun fileNameFormatUsesUserTimestampRandomWithoutSpaces() {
        val fileName = CloudinaryHelper.buildImageKitFileName(
            userId = "user 123-abc/xyz",
            originalExtension = ".JPG",
            timestampMs = 1700000000000L,
            randomToken = "a1b2c3d4"
        )
        assertEquals("user123-abcxyz_1700000000000_a1b2c3d4.jpg", fileName)
        assertFalse(fileName.contains(" "))
    }

    @Test
    fun folderRoutingMapsSurfacesAndLegacyPresetsCorrectly() {
        assertEquals("chats", CloudinaryHelper.resolveImageKitFolder("chats", "image"))
        assertEquals("chats/voice", CloudinaryHelper.resolveImageKitFolder("chats", "voice_note"))
        assertEquals("chats/voice", CloudinaryHelper.resolveImageKitFolder(CloudinaryHelper.PRESET_VOICE_MESSAGES, "voice_note"))
        assertEquals("chats", CloudinaryHelper.resolveImageKitFolder("megachat_chat_media", "video"))
        assertEquals("chats/voice", CloudinaryHelper.resolveImageKitFolder("megachat_chat_media", "voice_note"))
        assertEquals("waves", CloudinaryHelper.resolveImageKitFolder("waves", "video"))
        assertEquals("waves", CloudinaryHelper.resolveImageKitFolder("waves", "voice_note"))
        assertEquals("stories", CloudinaryHelper.resolveImageKitFolder("stories", "image"))
        assertEquals("profiles", CloudinaryHelper.resolveImageKitFolder("profiles", "image"))
        assertEquals("posts", CloudinaryHelper.resolveImageKitFolder(CloudinaryHelper.PRESET_IMAGES, "image"))
        assertEquals("posts", CloudinaryHelper.resolveImageKitFolder(CloudinaryHelper.PRESET_VIDEOS, "video"))
    }

    @Test
    fun audioMimeAndExtensionMatchRecordedVoiceNote() {
        assertEquals("audio/mp4" to "m4a", CloudinaryHelper.resolveAudioMimeAndExt("/cache/voice_1.m4a"))
        assertEquals("audio/mpeg" to "mp3", CloudinaryHelper.resolveAudioMimeAndExt("/cache/voice_2.mp3"))
        assertEquals("audio/ogg" to "ogg", CloudinaryHelper.resolveAudioMimeAndExt("/cache/voice_3.opus"))
        assertEquals("audio/aac" to "aac", CloudinaryHelper.resolveAudioMimeAndExt("/cache/voice_4.aac"))
        assertEquals("audio/wav" to "wav", CloudinaryHelper.resolveAudioMimeAndExt("/cache/voice_5.wav"))
    }

    @Test
    fun deleteTargetRoutesByProviderAndThumbnailSupportsImageKitAndCloudinary() {
        assertEquals(
            CloudinaryHelper.MediaDeleteTarget.IMAGEKIT,
            CloudinaryHelper.resolveDeleteTarget("imagekit")
        )
        assertEquals(
            CloudinaryHelper.MediaDeleteTarget.CLOUDINARY,
            CloudinaryHelper.resolveDeleteTarget("cloudinary")
        )
        assertEquals(
            CloudinaryHelper.MediaDeleteTarget.CLOUDINARY,
            CloudinaryHelper.resolveDeleteTarget(null)
        )
        assertEquals(
            "https://ik.imagekit.io/0j6mxvpf7o/waves/vid.mp4/ik-thumbnail.jpg",
            CloudinaryHelper.buildVideoThumbnailUrl("https://ik.imagekit.io/0j6mxvpf7o/waves/vid.mp4")
        )
        assertEquals(
            "https://res.cloudinary.com/bwcsftpt/video/upload/v1/demo.jpg",
            CloudinaryHelper.buildVideoThumbnailUrl("https://res.cloudinary.com/bwcsftpt/video/upload/v1/demo.mp4")
        )
    }

    @Test
    fun officialAnnouncementPayloadWritesImageKitProviderAndNullsCloudinaryId() {
        val payload = OfficialChannelApi.buildAnnouncementInsertPayload(
            body = "Hello MegaChat",
            uploadedMedia = OfficialUploadedMedia(
                mediaUrl = "https://ik.imagekit.io/0j6mxvpf7o/chats/u1_1_ab.jpg",
                mediaType = "photo",
                cloudinaryPublicId = "should_be_ignored_for_imagekit",
                mediaProvider = CloudinaryHelper.MEDIA_PROVIDER_IMAGEKIT,
                providerFileId = "ik_file_123456"
            ),
            createdBy = "11111111-1111-1111-1111-111111111111"
        )
        assertTrue(payload.contains("\"media_provider\":\"imagekit\""))
        assertTrue(payload.contains("\"provider_file_id\":\"ik_file_123456\""))
        assertTrue(payload.contains("\"cloudinary_public_id\":null"))
    }
}
