package com.galynte.nassync.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UploadPolicyTest {
    @Test
    fun mediaFilterKeepsPhotosAndDropsDocuments() {
        assertTrue(UploadPolicy.shouldInclude("IMG_1.JPG", "image/jpeg", mediaOnly = true, skipHidden = true))
        assertTrue(UploadPolicy.shouldInclude("clip.mp4", null, mediaOnly = true, skipHidden = true))
        assertFalse(UploadPolicy.shouldInclude("notes.txt", "text/plain", mediaOnly = true, skipHidden = true))
        assertTrue(UploadPolicy.shouldInclude("notes.txt", "text/plain", mediaOnly = false, skipHidden = true))
    }

    @Test
    fun hiddenFilesAreSkippedWhenRequested() {
        assertFalse(UploadPolicy.shouldInclude(".nomedia", null, mediaOnly = false, skipHidden = true))
        assertTrue(UploadPolicy.shouldInclude(".nomedia", null, mediaOnly = false, skipHidden = false))
    }

    @Test
    fun uploadWhenMissingDifferentSizeOrNewer() {
        val local = LocalSnapshot(size = 100, lastModifiedMillis = 10_000)
        assertTrue(UploadPolicy.shouldUpload(local, remote = null))
        assertTrue(UploadPolicy.shouldUpload(local, RemoteSnapshot(size = 90, lastModifiedMillis = 10_000)))
        assertTrue(UploadPolicy.shouldUpload(local, RemoteSnapshot(size = 100, lastModifiedMillis = 1_000)))
        assertFalse(UploadPolicy.shouldUpload(local, RemoteSnapshot(size = 100, lastModifiedMillis = 10_000)))
        assertFalse(UploadPolicy.shouldUpload(local, RemoteSnapshot(size = 100, lastModifiedMillis = 12_000)))
    }
}
