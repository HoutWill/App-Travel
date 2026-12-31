package com.example.travelapp

import com.example.travelapp.data.local.security.PasswordHasher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {
    private val hasher = PasswordHasher()

    @Test
    fun pbkdf2Hash_verifiesCorrectAndRejectsWrongPassword() {
        val salt = hasher.generateSalt()
        val hashed = hasher.hash("cambodia2026", salt)

        assertTrue(hashed.startsWith("pbkdf2_sha256$100000$"))
        assertTrue(hasher.verify("cambodia2026", salt, hashed))
        assertFalse(hasher.verify("wrong-pass", salt, hashed))
        assertNotEquals(hashed, hasher.hash("cambodia2026", hasher.generateSalt()))
    }

    @Test
    fun legacySha256Hash_remainsVerifiableForExistingAccounts() {
        val salt = hasher.generateSalt()
        val legacy = hasher.legacySha256("oldPass99", salt)

        assertTrue(hasher.verify("oldPass99", salt, legacy))
        assertFalse(hasher.verify("otherPass", salt, legacy))
    }

    @Test
    fun pbkdf2Sha1Hash_verifiesCorrectAndRejectsWrongPassword() {
        val salt = hasher.generateSalt()
        val sha1Hash = hasher.hashWithSha1("api24Pass!", salt)

        assertTrue(sha1Hash.startsWith("pbkdf2_sha1$100000$"))
        assertTrue(hasher.verify("api24Pass!", salt, sha1Hash))
        assertFalse(hasher.verify("wrongPass!", salt, sha1Hash))
    }

    @Test
    fun malformedPbkdf2Hash_returnsFalseWithoutThrowing() {
        val salt = hasher.generateSalt()

        assertFalse(hasher.verify("pass", salt, "pbkdf2_sha256\$notanumber\$deadbeef"))
        assertFalse(hasher.verify("pass", salt, "pbkdf2_sha256$0\$deadbeef"))
        assertFalse(hasher.verify("pass", salt, "pbkdf2_sha1\$100000"))
        assertFalse(hasher.verify("pass", salt, "pbkdf2_sha1\$-5\$deadbeef"))
    }
}
