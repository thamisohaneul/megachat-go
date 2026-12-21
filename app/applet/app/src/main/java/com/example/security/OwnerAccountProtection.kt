package com.example.security

import kotlinx.serialization.Serializable

object OwnerAccountProtection {
    const val OWNER_USERNAME = "tebogo_seroke"
    const val OWNER_FULL_NAME = "Tebogo Thamiso Seroke"
    val RESERVED_USERNAMES = setOf(
        "tebogoseroke",
        "tebogoserokeofficial",
        "realtebogoseroke",
        "tebogoserekereal",
        "officialtebogoseroke"
    )
    private val OWNER_CLAIM_BIO_KEYWORDS = listOf(
        "owner of megachat", "ceo of megachat", "founder of megachat"
    )
    private val AUTO_FLAG_BIO_PHRASES = listOf(
        "i am owner",
        "i am tebogo",
        "i am ceo of megachat",
        "i am founder"
    )

    fun normalizeFullName(fullName: String): String {
        return fullName.lowercase().trim().replace(Regex("\\s+"), " ")
    }

    fun isBlockedExactName(fullName: String, isOwner: Boolean): Boolean {
        if (isOwner) return false
        return normalizeFullName(fullName) == OWNER_FULL_NAME.lowercase()
    }

    fun isBlockedBioClaim(bio: String, isOwner: Boolean): Boolean {
        if (isOwner) return false
        val cleanBio = bio.lowercase()
        return OWNER_CLAIM_BIO_KEYWORDS.any { cleanBio.contains(it) }
    }

    fun normalizeUsername(u: String): String {
        return u.lowercase()
            .replace("@", "")
            .replace("_", "")
            .replace(".", "")
            .replace("-", "")
            .trim()
    }

    fun isReservedUsername(username: String): Boolean {
        val norm = normalizeUsername(username)
        return norm in RESERVED_USERNAMES
    }

    fun validateUsername(newUsername: String, isOwner: Boolean): String? {
        val norm = normalizeUsername(newUsername)
        if (!isOwner && norm in RESERVED_USERNAMES) {
            return "Username reserved!"
        }
        if (isOwner && norm != "tebogoseroke") {
            return "Owner username is locked to tebogo_seroke"
        }
        return null
    }

    fun isFakeOwnerClaim(fullName: String, bio: String, isOwner: Boolean): Boolean {
        return isBlockedExactName(fullName, isOwner) || isBlockedBioClaim(bio, isOwner)
    }

    fun isImpersonatorBioPhrase(bio: String): Boolean {
        val cleanBio = bio.lowercase()
        return AUTO_FLAG_BIO_PHRASES.any { cleanBio.contains(it) }
    }
}

enum class UserBadge {
    NONE,
    VERIFIED_BADGE,
    OWNER_BADGE
}

fun getBadge(isOwner: Boolean, isVerified: Boolean): UserBadge {
    return if (isOwner) {
        UserBadge.OWNER_BADGE
    } else if (isVerified) {
        UserBadge.VERIFIED_BADGE
    } else {
        UserBadge.NONE
    }
}

@Serializable
data class ImpersonationReportRow(
    val id: String = "",
    val reporter_id: String = "",
    val reported_id: String = "",
    val reason: String = "",
    val status: String = "pending",
    val created_at: String? = null
) {
    fun triedName(): String {
        val clean = reason.trim()
        if (clean.contains("Tried name:", ignoreCase = true)) {
            return clean.substringAfter("Tried name:", "")
                .substringBefore("/")
                .substringBefore("|")
                .trim()
        }
        return ""
    }

    fun triedUsername(): String {
        val clean = reason.trim()
        if (clean.contains("username:", ignoreCase = true)) {
            return clean.substringAfter("username:", "")
                .substringBefore("|")
                .trim()
        }
        return ""
    }

    fun formattedTime(): String {
        return created_at?.take(19)?.replace("T", " ")?.ifBlank { null } ?: "Just now"
    }
}
