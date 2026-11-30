package dev.serephus.everlock

import dev.serephus.everlock.data.md5Hex
import org.junit.Assert.assertEquals
import org.junit.Test

class Md5Test {
    @Test
    fun knownDigests() {
        assertEquals("5f4dcc3b5aa765d61d8327deb882cf99", md5Hex("password"))
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", md5Hex(""))
        assertEquals("900150983cd24fb0d6963f7d28e17f72", md5Hex("abc"))
    }
}
