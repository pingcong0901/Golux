package com.golux.app.core

import java.security.SecureRandom

/**
 * Golux unique ID — identical algorithm on iOS (GoluxID.swift). See docs/ID-SPEC.md.
 *
 *   PREFIX-TTTTTTTRRRC     e.g. DRV-0B7KQ2M9XAF
 *
 *   PREFIX  CUS customer · DRV driver · COM company · ADM platform admin · ORD order
 *   T (7)   seconds since 2025-01-01T00:00:00Z, Crockford Base32 (good for ~1000 years)
 *   R (3)   secure random, Crockford Base32 (32,768 values per second per prefix)
 *   C (1)   check character over PREFIX + body (catches typos when searching by ID)
 *
 * The client never treats a locally generated ID as final: the backend's PRIMARY KEY /
 * UNIQUE constraint is the source of truth, and the in-memory registry below only avoids
 * collisions inside one app session (offline drafts, demo data).
 */
object GoluxId {
    enum class Kind(val prefix: String) {
        CUSTOMER("CUS"), DRIVER("DRV"), COMPANY("COM"), ADMIN("ADM"), ORDER("ORD")
    }

    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ" // Crockford, no I L O U
    private const val EPOCH_SECONDS = 1_735_689_600L // 2025-01-01T00:00:00Z
    private val random = SecureRandom()
    private val issued = HashSet<String>()

    @Synchronized
    fun generate(kind: Kind, nowMillis: Long = System.currentTimeMillis()): String {
        while (true) {
            val seconds = (nowMillis / 1000 - EPOCH_SECONDS).coerceAtLeast(0)
            val body = encode(seconds, 7) + encode(random.nextInt(32 * 32 * 32).toLong(), 3)
            val id = "${kind.prefix}-$body${checkChar(kind.prefix + body)}"
            if (issued.add(id)) return id
        }
    }

    /**
     * Fixed, reproducible ID for built-in demo data (same on iOS: GoluxID.demo).
     * Same format and check character as [generate]; the time part is pinned to
     * 2026-01-01T00:00:00Z and the random part is replaced by [seq], so demo accounts
     * and orders keep the same IDs on every launch and after "Reset demo data".
     */
    fun demo(kind: Kind, seq: Int): String {
        val body = encode(DEMO_SECONDS, 7) + encode(seq.toLong() and 0x7FFF, 3)
        return "${kind.prefix}-$body${checkChar(kind.prefix + body)}"
    }

    private const val DEMO_SECONDS = 31_536_000L // 2026-01-01T00:00:00Z - EPOCH_SECONDS

    /** Returns true if [id] has a known prefix, correct length, alphabet and check character. */
    fun isValid(id: String): Boolean {
        val normalized = normalize(id)
        val parts = normalized.split("-")
        if (parts.size != 2) return false
        val (prefix, rest) = parts
        if (Kind.entries.none { it.prefix == prefix }) return false
        if (rest.length != 11 || rest.any { it !in ALPHABET }) return false
        return checkChar(prefix + rest.dropLast(1)) == rest.last()
    }

    fun kindOf(id: String): Kind? =
        Kind.entries.firstOrNull { normalize(id).startsWith(it.prefix + "-") }

    /** Upper-cases and maps commonly mistyped characters (O→0, I/L→1). */
    fun normalize(id: String): String {
        val up = id.trim().uppercase()
        val dash = up.indexOf('-')
        if (dash < 0) return up
        val body = up.substring(dash + 1).map {
            when (it) { 'O' -> '0'; 'I', 'L' -> '1'; else -> it }
        }.joinToString("")
        return up.substring(0, dash + 1) + body
    }

    private fun encode(value: Long, length: Int): String {
        var v = value
        val chars = CharArray(length)
        for (i in length - 1 downTo 0) {
            chars[i] = ALPHABET[(v % 32).toInt()]
            v /= 32
        }
        return String(chars)
    }

    private fun checkChar(payload: String): Char {
        var sum = 0
        payload.forEachIndexed { i, c ->
            val v = ALPHABET.indexOf(c).let { if (it >= 0) it else c.code % 32 }
            sum += v * (i + 1)
        }
        return ALPHABET[sum % 32]
    }
}
