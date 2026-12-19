package com.galynte.nassync.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RemotePathTest {
    @Test
    fun normalizeCollapsesSlashesAndDots() {
        assertEquals("Photos/Phone", RemotePath.normalize("\\Photos\\Phone\\"))
        assertEquals("Photos/Phone", RemotePath.normalize("/Photos/./Phone/"))
        assertEquals("", RemotePath.normalize(" / "))
    }

    @Test
    fun normalizeRejectsParentSegments() {
        assertThrows(IllegalArgumentException::class.java) {
            RemotePath.normalize("Photos/../secret")
        }
    }

    @Test
    fun joinAndParent() {
        assertEquals("Photos/Phone/IMG_1.jpg", RemotePath.join("Photos/Phone", "IMG_1.jpg"))
        assertEquals("Photos/Phone", RemotePath.parent("Photos/Phone/IMG_1.jpg"))
        assertEquals("", RemotePath.parent("IMG_1.jpg"))
        assertEquals("Photos\\Phone", RemotePath.toSmb("Photos/Phone"))
    }
}
