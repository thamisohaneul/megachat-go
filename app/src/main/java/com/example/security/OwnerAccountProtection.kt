package com.example.security

import kotlinx.serialization.Serializable

/**
 * Owner Account Protection & Anti-Impersonation System
 *
 * Rules:
 * 1. profiles.is_owner == true is the sole source of truth for owner authority.
 *    Never use full_name, email, or hardcoded IDs to check ownership.
 * 2. Reserved usernames ("tebogo_seroke", etc.) are locked exclusively to the owner.
 * 3. The combination of full name "Tebogo Thamiso Seroke" with owner claim keywords in bio
 *    is blocked for non-owners. Real names without owner claims are allowed without owner badges.
 * 4. Only 1 account can be owner; owner cannot delete account or rename away from tebogo_seroke.
 * 5. Impersonator auto-flagging creates pending review reports for owner decision.
 */
object OwnerAccountProtection {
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
        val keywords = listOf("owner of megachat", "ceo of megachat", "founder of megachat")
        return keywords.any { cleanBio.contains(it) }
    }

    const val OWNER_USERNAME = "tebogo_seroke"
    const val OWNER_FULL_NAME = "Tebogo Thamiso Seroke"

    val RESERVED_USERNAMES = setOf(
        "tebogoseroke",
        "tebogoserokeofficial",
        "realtebogoseroke",
        "tebogoserekereal",
        "officialtebogoseroke",
        "megachatgo"
    )

    private val OWNER_CLAIM_BIO_KEYWORDS = listOf(
        "owner", "ceo", "founder", "megachat", "lyno"
    )

    private val AUTO_FLAG_BIO_PHRASES = listOf(
        "i am owner",
        "i am tebogo",
        "i am ceo of megachat",
        "i am founder"
    )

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
        if (isOwner) return false
        val cleanName = fullName.trim().lowercase()
        if (cleanName != OWNER_FULL_NAME.lowercase()) return false
        val cleanBio = bio.lowercase()
        return OWNER_CLAIM_BIO_KEYWORDS.any { cleanBio.contains(it) }
    }

    fun isImpersonatorBioPhrase(bio: String): Boolean {
        val cleanBio = bio.lowercase()
        return AUTO_FLAG_BIO_PHRASES.any { cleanBio.contains(it) }
    }

    data class PremiumImpersonationMatch(
        val targetUserId: String,
        val targetName: String,
        val targetUsername: String,
        val isBlocked: Boolean,
        val reason: String
    )

    fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
            }
            curr.copyInto(prev)
        }
        return prev[b.length]
    }

    fun isVerySimilarUsername(candidate: String, target: String): Boolean {
        val c = normalizeUsername(candidate)
        val t = normalizeUsername(target)
        if (c.isBlank() || t.length < 4) return false
        if (c == t) return true
        val maxLen = maxOf(c.length, t.length)
        val dist = levenshteinDistance(c, t)
        val threshold = when {
            maxLen <= 5 -> 1
            maxLen <= 10 -> 2
            else -> 2
        }
        return dist <= threshold || (c.contains(t) && c.length - t.length <= 4)
    }

    fun isVerySimilarName(candidate: String, target: String): Boolean {
        val c = normalizeFullName(candidate)
        val t = normalizeFullName(target)
        if (c.isBlank() || t.length < 4) return false
        if (c == t) return true
        return levenshteinDistance(c, t) <= 2
    }

    /**
     * Checks whether a candidate name/username impersonates any actively premium account.
     * Exact premium full name + similar username is hard-blocked; very similar username/name
     * alone produces a non-blocking flagged match so an impersonation report can be created.
     */
    fun checkPremiumImpersonation(
        currentUserId: String,
        attemptedFullName: String,
        attemptedUsername: String,
        premiumUsers: List<com.example.data.PeepEntity>
    ): PremiumImpersonationMatch? {
        val normName = normalizeFullName(attemptedFullName)
        val normUser = normalizeUsername(attemptedUsername)
        val cleanSelfId = currentUserId.trim().removePrefix("peep_")
        var softFlag: PremiumImpersonationMatch? = null

        for (target in premiumUsers) {
            val targetId = target.id.trim().removePrefix("peep_")
            if (cleanSelfId.isNotBlank() && targetId == cleanSelfId) continue
            val isTargetPremium = com.example.ui.theme.MegaPremiumHelper.isPremium(target)
            if (!isTargetPremium) continue

            val targetNameNorm = normalizeFullName(target.name)
            val targetUserNorm = normalizeUsername(target.handle)
            if (targetNameNorm.isBlank() && targetUserNorm.isBlank()) continue

            val exactNameMatch = normName.isNotBlank() && targetNameNorm.isNotBlank() && normName == targetNameNorm
            val similarUserMatch = normUser.isNotBlank() && targetUserNorm.isNotBlank() && isVerySimilarUsername(normUser, targetUserNorm)
            val similarNameMatch = normName.isNotBlank() && targetNameNorm.length >= 5 && isVerySimilarName(normName, targetNameNorm)

            if (exactNameMatch && similarUserMatch) {
                return PremiumImpersonationMatch(
                    targetUserId = targetId,
                    targetName = target.name,
                    targetUsername = target.handle,
                    isBlocked = true,
                    reason = "[PRIORITY] Blocked exact premium name + similar username impersonation of ${target.name} (@${target.handle.trimStart('@')}) | Tried name: $attemptedFullName / username: $attemptedUsername"
                )
            }
            if (softFlag == null && (exactNameMatch || similarUserMatch || similarNameMatch)) {
                softFlag = PremiumImpersonationMatch(
                    targetUserId = targetId,
                    targetName = target.name,
                    targetUsername = target.handle,
                    isBlocked = false,
                    reason = "[PRIORITY] Possible premium impersonation of ${target.name} (@${target.handle.trimStart('@')}) | Tried name: $attemptedFullName / username: $attemptedUsername"
                )
            }
        }
        return softFlag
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
    val reporter_id: String? = null,
    val reported_id: String? = null,
    val reason: String = "",
    val status: String = "pending",
    val created_at: String? = null
) {
    fun hasValidReportedAccount(): Boolean {
        val clean = reported_id?.trim().orEmpty()
        return clean.isNotBlank() &&
            !clean.equals("null", ignoreCase = true) &&
            UUID_REGEX.matches(clean)
    }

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

    companion object {
        private val UUID_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    }
}

@Serializable
data class UserWarningRow(
    val id: String = "",
    val user_id: String = "",
    val warned_by: String? = null,
    val warning_text: String = "",
    val report_id: String? = null,
    val is_read: Boolean = false,
    val created_at: String? = null,
    val context_type: String? = null,
    val context_id: String? = null,
    val wave_id: String? = null,
    val severity: String? = "warning"
)

data class BanUserEdgeResult(
    val ok: Boolean,
    val error: String? = null,
    val message: String? = null
)

data class BannedAccountState(
    val bannedUntil: String? = null,
    val reason: String? = null,
    val userId: String? = null,
    val email: String? = null
)

object ModerationConstants {
    val SUGGESTED_WARNINGS: List<String> = listOf(
        "Stop impersonating the owner",
        "Stop using fake name / fake profile",
        "Stop spamming",
        "Stop harassment / insults",
        "Stop posting inappropriate content",
        "Next time you will be banned"
    )

    val BAN_DURATION_OPTIONS: List<Pair<String, String>> = listOf(
        "1 Hour" to "1h",
        "24 Hours" to "24h",
        "7 Days" to "168h",
        "30 Days" to "720h",
        "Forever" to "forever"
    )

    fun parseIsoEpochMs(raw: String?): Long? {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) return null
        clean.toLongOrNull()?.let { numeric ->
            return if (kotlin.math.abs(numeric) < 10_000_000_000L) numeric * 1000L else numeric
        }
        runCatching { return java.time.Instant.parse(clean).toEpochMilli() }
        runCatching { return java.time.OffsetDateTime.parse(clean).toInstant().toEpochMilli() }
        val normalized = buildString {
            var s = clean.replace(' ', 'T')
            if (s.endsWith("z")) {
                s = s.dropLast(1) + "Z"
            }
            // Convert trailing +00 / -05 to +00:00 / -05:00 and +0200 / -0500 to +02:00 / -05:00
            s = s.replace(Regex("([+-]\\d{2})$"), "$1:00")
            s = s.replace(Regex("([+-]\\d{2})(\\d{2})$"), "$1:$2")
            append(s)
        }
        runCatching { return java.time.Instant.parse(normalized).toEpochMilli() }
        runCatching { return java.time.OffsetDateTime.parse(normalized).toInstant().toEpochMilli() }
        runCatching { return java.time.ZonedDateTime.parse(normalized).toInstant().toEpochMilli() }
        runCatching {
            return java.time.LocalDateTime.parse(normalized)
                .atZone(java.time.ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
        runCatching {
            return java.time.LocalDate.parse(clean)
                .atStartOfDay(java.time.ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
        return null
    }

    fun isUserActivelyBanned(
        isBanned: Boolean?,
        bannedUntil: String?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (isBanned != true) return false
        val cleanUntil = bannedUntil?.trim().orEmpty()
        if (cleanUntil.isBlank() ||
            cleanUntil.equals("null", ignoreCase = true) ||
            cleanUntil.equals("forever", ignoreCase = true) ||
            cleanUntil.equals("permanent", ignoreCase = true)
        ) {
            // Forever ban
            return true
        }
        val untilMs = parseIsoEpochMs(cleanUntil) ?: return false
        return untilMs > nowMs
    }

    fun isPermanentBan(isBanned: Boolean?, bannedUntil: String?): Boolean {
        if (isBanned != true) return false
        val cleanUntil = bannedUntil?.trim().orEmpty()
        return cleanUntil.isBlank() ||
            cleanUntil.equals("null", ignoreCase = true) ||
            cleanUntil.equals("forever", ignoreCase = true) ||
            cleanUntil.equals("permanent", ignoreCase = true)
    }

    fun formatDurationPhrase(
        bannedUntil: String?,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val clean = bannedUntil?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) {
            return "permanently"
        }
        val epochMs = parseIsoEpochMs(clean) ?: return "temporarily"
        val diffMs = (epochMs - nowMs).coerceAtLeast(0L)
        if (diffMs <= 0L) return "temporarily"
        val totalMinutes = (diffMs + 59_999L) / 60_000L
        return when {
            totalMinutes in 55L..65L -> "1 hour"
            totalMinutes >= 23L * 60L -> {
                val days = ((totalMinutes + (12L * 60L)) / (24L * 60L)).coerceAtLeast(1L)
                "$days ${if (days == 1L) "day" else "days"}"
            }
            totalMinutes >= 60L -> {
                val hours = ((totalMinutes + 30L) / 60L).coerceAtLeast(1L)
                "$hours ${if (hours == 1L) "hour" else "hours"}"
            }
            else -> {
                val mins = totalMinutes.coerceAtLeast(1L)
                "$mins ${if (mins == 1L) "minute" else "minutes"}"
            }
        }
    }

    fun formatShortSuspendedStatus(
        isBanned: Boolean?,
        bannedUntil: String?,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        if (!isUserActivelyBanned(isBanned, bannedUntil, nowMs)) return null
        val clean = bannedUntil?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) {
            return "Suspended permanently"
        }
        val epochMs = parseIsoEpochMs(clean) ?: return "Suspended"
        val diffMs = (epochMs - nowMs).coerceAtLeast(0L)
        if (diffMs <= 0L) return null
        return "Suspended for ${formatDurationPhrase(bannedUntil, nowMs)}"
    }

    fun formatLoginAgainDateTime(bannedUntil: String?): String? {
        val clean = bannedUntil?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) return null
        val epochMs = parseIsoEpochMs(clean) ?: return clean
        return runCatching {
            val zdt = java.time.Instant.ofEpochMilli(epochMs).atZone(java.time.ZoneId.systemDefault())
            java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy 'at' HH:mm").format(zdt)
        }.getOrElse { clean }
    }

    fun formatBannedUntilDisplay(bannedUntil: String?): String {
        val clean = bannedUntil?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) {
            return "banned forever"
        }
        val epochMs = parseIsoEpochMs(clean) ?: return "until $clean"
        val formatted = runCatching {
            val zdt = java.time.Instant.ofEpochMilli(epochMs).atZone(java.time.ZoneId.systemDefault())
            java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' HH:mm").format(zdt)
        }.getOrElse { clean }
        return "until $formatted"
    }

    fun formatAccountSuspendedMessage(
        bannedUntil: String?,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val clean = bannedUntil?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) {
            return "This account is currently suspended indefinitely."
        }
        val epochMs = parseIsoEpochMs(clean)
            ?: return "This account is currently suspended ($clean)."
        val diffMs = (epochMs - nowMs).coerceAtLeast(0L)
        val durationPart = if (diffMs <= 0L) {
            "temporarily"
        } else {
            "for ${formatDurationPhrase(bannedUntil, nowMs)}"
        }
        val formattedUntil = runCatching {
            val zdt = java.time.Instant.ofEpochMilli(epochMs).atZone(java.time.ZoneId.systemDefault())
            java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' HH:mm").format(zdt)
        }.getOrNull()
        return if (!formattedUntil.isNullOrBlank() && diffMs > 0L) {
            "This account is currently suspended $durationPart (until $formattedUntil)."
        } else {
            "This account is currently suspended $durationPart."
        }
    }

    fun estimateBannedUntilIsoFromDuration(duration: String, nowMs: Long = System.currentTimeMillis()): String? {
        val hours = when (duration.trim().lowercase()) {
            "1h" -> 1L
            "24h" -> 24L
            "168h" -> 168L
            "720h" -> 720L
            else -> return null
        }
        return runCatching {
            java.time.Instant.ofEpochMilli(nowMs + hours * 3_600_000L).toString()
        }.getOrNull()
    }
}

