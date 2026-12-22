package com.example.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Serializable
data class OwnerInsightsResponse(
    val total_peeps: Int = 0,
    val new_peeps: Int = 0,
    val online_now: Int = 0,
    val premium_users: Int = 0,
    val posts_period: Int = 0,
    val stories_active: Int = 0,
    val waves_period: Int = 0,
    val wave_followers: Int = 0,
    val messages_period: Int = 0,
    val calls_period: Int = 0,
    val missed_calls_period: Int = 0,
    val live_now: Int = 0,
    val reports_pending: Int = 0,
    val banned_users: Int = 0,
    val deleted_users: Int = 0,
    val mega_ai_chats_period: Int = 0,
    val revenue_period: Double = 0.0,
    val revenue_total: Double = 0.0,
    val payments_verified_period: Int = 0,
    val payments_pending: Int = 0,
    val payments_pending_amount: Double = 0.0,
    val countries_count: Int = 0,
    val peeps_by_country: List<CountryPeepStat> = emptyList(),
    val top_locations: List<LocationPeepStat> = emptyList(),
    val signups_by_day: List<SignupDayStat> = emptyList(),
    val activity_by_day: List<ActivityDayStat> = emptyList()
)

@Serializable
data class CountryPeepStat(
    val country: String = "",
    val peeps: Int = 0
)

@Serializable
data class LocationPeepStat(
    val location: String = "",
    val peeps: Int = 0
)

@Serializable
data class SignupDayStat(
    val date: String = "",
    val count: Int = 0
)

@Serializable
data class ActivityDayStat(
    val date: String = "",
    val signups: Int = 0,
    val posts: Int = 0,
    val stories: Int = 0,
    val waves: Int = 0,
    val messages: Int = 0,
    val calls: Int = 0,
    val missed_calls: Int = 0,
    val mega_ai_chats: Int = 0,
    val reports: Int = 0,
    val wave_followers: Int = 0,
    val revenue: Double = 0.0,
    val payments: Int = 0
)

@Serializable
data class UniversalReportRow(
    val id: String = "",
    val reporter_id: String? = null,
    val reported_user_id: String? = null,
    val report_type: String = "",
    val post_id: String? = null,
    val story_id: String? = null,
    val wave_id: String? = null,
    val wave_post_id: String? = null,
    val comment_id: String? = null,
    val live_stream_id: String? = null,
    val chat_id: String? = null,
    val reason: String = "",
    val details: String? = null,
    val evidence: JsonElement? = null,
    val status: String = "pending",
    val created_at: String? = null,
    val resolved_at: String? = null,
    val resolved_by: String? = null
)

@Serializable
data class ReportEvidenceMessage(
    val sender_id: String = "",
    val sender_name: String = "",
    val text: String = "",
    val type: String = "text",
    val created_at: String = ""
)

@Serializable
data class WarningAppealRow(
    val id: String = "",
    val warning_id: String = "",
    val user_id: String = "",
    val message: String = "",
    val status: String = "pending",
    val owner_reply: String? = null,
    val created_at: String? = null,
    val reviewed_at: String? = null,
    val reviewed_by: String? = null
)

@Serializable
data class OwnerWaveRow(
    val wave_id: String = "",
    val wave_name: String = "",
    val wave_info: String? = null,
    val wave_category: String? = null,
    val wave_url: String? = null,
    val is_verified: Boolean? = false,
    val is_public: Boolean? = true,
    val subscribers_count: Int? = 0,
    val admin_id: String? = null,
    val admin_full_name: String? = null,
    val admin_username: String? = null,
    val posts_count: Int? = 0,
    val is_deleted: Boolean? = false,
    val created_at: String? = null,
    val suspended_until: String? = null,
    val suspension_message: String? = null,
    val suspended_at: String? = null,
    val suspended_by: String? = null,
    val appeal_message: String? = null,
    val appeal_at: String? = null,
    val appeal_status: String? = null,
    val appeal_reply: String? = null
) {
    fun isPermanentlySuspended(): Boolean {
        val raw = suspended_until?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("null", true)) return false
        if (raw.equals("forever", true) || raw.equals("permanent", true)) return true
        val ms = com.example.security.ModerationConstants.parseIsoEpochMs(raw) ?: return false
        return ms >= 4_000_000_000_000L // Year 2096+
    }

    fun isEffectivelySuspended(nowMs: Long = System.currentTimeMillis()): Boolean {
        val raw = suspended_until?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("null", true)) return false
        if (raw.equals("forever", true) || raw.equals("permanent", true)) return true
        val untilMs = com.example.security.ModerationConstants.parseIsoEpochMs(raw) ?: return false
        return untilMs > nowMs
    }

    fun hasPendingAppeal(nowMs: Long = System.currentTimeMillis()): Boolean =
        isEffectivelySuspended(nowMs) && appeal_status.equals("pending", ignoreCase = true)

    fun formatSuspendedUntil(): String {
        val raw = suspended_until?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("null", true)) return ""
        if (isPermanentlySuspended()) return "Forever (Permanent)"
        return DobAgeHelper.formatTimestamp(raw)
    }
}

@Serializable
data class OwnerCommentRow(
    val id: String = "",
    val post_id: String? = null,
    val user_id: String? = null,
    val content: String = "",
    val created_at: String? = null,
    val parent_comment_id: String? = null,
    val likes_count: Int? = 0,
    val wave_id: String? = null,
    val media_url: String? = null
)

@Serializable
data class OwnerP39PaymentRow(
    val id: String = "",
    val user_id: String = "",
    val user_email: String? = null,
    val phone: String = "",
    val amount: Double = 39.0,
    val status: String = "pending",
    val created_at: String? = null,
    val verified_at: String? = null
)

@Serializable
data class OwnerPostRow(
    val id: String = "",
    val user_id: String? = null,
    val author_id: String? = null,
    val content: String? = null,
    val caption: String? = null,
    val media_url: String? = null,
    val media_type: String? = null,
    val created_at: String? = null,
    val likes_count: Int? = 0,
    val comments_count: Int? = 0,
    val is_deleted: Boolean? = false
)

@Serializable
data class OwnerStoryRow(
    val id: String = "",
    val user_id: String? = null,
    val caption: String? = null,
    val media_url: String? = null,
    val media_type: String? = null,
    val created_at: String? = null,
    val expires_at: String? = null
)

@Serializable
data class OwnerLiveStreamRow(
    val id: String = "",
    val host_id: String? = null,
    val user_id: String? = null,
    val title: String? = null,
    val status: String? = null,
    val viewer_count: Int? = 0,
    val started_at: String? = null,
    val created_at: String? = null
)

data class UniversalReportSubmitResult(
    val ok: Boolean,
    val isDuplicate: Boolean = false,
    val error: String? = null
)

object ReportConstants {
    val STORY_POST_REASONS = listOf(
        "Spam",
        "Harassment / Bullying",
        "Hate speech",
        "Nudity / Sexual content",
        "Violence",
        "False information",
        "Other"
    )

    val WAVE_REASONS = listOf(
        "Spam, scams or misleading content",
        "Harassment, hate speech or violent content",
        "Intellectual property infringement",
        "False information, conspiracy or scams",
        "Other reasons"
    )

    val CHAT_SUGGESTIONS = listOf(
        "Spam or unwanted commercial messages",
        "Harassment, bullying, or threats",
        "Fake account or impersonation",
        "Inappropriate or offensive media",
        "Scam, fraud, or suspicious links"
    )
}

object WarningConstants {
    val REASON_CHIPS = listOf(
        "Spam",
        "Harassment",
        "Hate",
        "Nudity",
        "Violence",
        "Scam",
        "Impersonation",
        "Wave not moderated",
        "Other"
    )

    fun buildPrefilledMessage(
        contextType: String,
        waveName: String? = null,
        reason: String
    ): String {
        val cleanReason = reason.ifBlank { "a rule violation" }
        return if (contextType.equals("wave_admin", ignoreCase = true) ||
            (contextType.equals("wave", ignoreCase = true) && !waveName.isNullOrBlank())
        ) {
            val wn = waveName?.trim().takeIf { !it.isNullOrBlank() } ?: "your wave"
            "Your wave $wn has reported content ($cleanReason). Please moderate your wave. Repeated reports may lead to suspension."
        } else {
            val label = when (contextType.lowercase(Locale.US)) {
                "post" -> "post"
                "story" -> "story"
                "wave_post" -> "wave post"
                "comment" -> "comment"
                "chat" -> "chat message"
                "live" -> "live stream"
                "live_comment" -> "live comment"
                "profile" -> "profile"
                else -> "content"
            }
            "Your $label was reported for $cleanReason. Please follow MegaChat Go rules. Repeated violations may lead to suspension."
        }
    }

    fun buildWaveWarnMessage(waveName: String, message: String): String {
        val wn = waveName.trim().ifBlank { "Your wave" }
        val cleanMsg = message.trim()
        val prefix = "Warning for $wn:"
        return if (cleanMsg.startsWith(prefix, ignoreCase = true)) {
            cleanMsg
        } else {
            "$prefix $cleanMsg".trim()
        }
    }

    fun buildWaveSuspendMessage(waveName: String, durationLabel: String): String {
        val wn = waveName.trim().ifBlank { "This wave" }
        val dur = durationLabel.trim().ifBlank { "a temporary period" }
        return "$wn has been suspended for $dur as it violated our community standards."
    }

    fun buildWaveUnsuspendMessage(waveName: String, message: String = ""): String {
        val wn = waveName.trim().ifBlank { "Your wave" }
        val cleanMsg = message.trim()
        val prefix = "$wn has been unsuspended."
        return when {
            cleanMsg.isBlank() -> prefix
            cleanMsg.startsWith(prefix, ignoreCase = true) -> cleanMsg
            else -> "$prefix $cleanMsg"
        }
    }

    fun buildWaveAppealRejectedMessage(waveName: String, reply: String): String {
        val wn = waveName.trim().ifBlank { "your wave" }
        val cleanReply = reply.trim()
        val prefix = "Appeal for $wn was rejected."
        return when {
            cleanReply.isBlank() -> prefix
            cleanReply.startsWith(prefix, ignoreCase = true) -> cleanReply
            else -> "$prefix $cleanReply"
        }
    }

    fun buildWaveAppealApprovedMessage(waveName: String, extraReply: String = ""): String {
        val wn = waveName.trim().ifBlank { "your wave" }
        val base = "Appeal for $wn was approved. $wn has been unsuspended."
        val cleanExtra = extraReply.trim()
        return if (cleanExtra.isBlank() ||
            cleanExtra.equals("Your wave has been unsuspended", ignoreCase = true) ||
            cleanExtra.equals(base, ignoreCase = true) ||
            cleanExtra.equals("$wn has been unsuspended.", ignoreCase = true)
        ) {
            base
        } else {
            "$base $cleanExtra"
        }
    }

    private val WAVE_NAME_PATTERNS = listOf(
        Regex("""^Warning for (.+?):""", RegexOption.IGNORE_CASE),
        Regex("""^Appeal for (.+?) was (?:rejected|approved)\.""", RegexOption.IGNORE_CASE),
        Regex("""^Appeal rejected for (.+?):""", RegexOption.IGNORE_CASE),
        Regex("""^(.+?) has been suspended(?:\s+for\b|\.)""", RegexOption.IGNORE_CASE),
        Regex("""^(.+?) has been unsuspended\.""", RegexOption.IGNORE_CASE)
    )

    fun extractWaveNameFromWarningText(warningText: String?): String? {
        val clean = warningText?.trim().orEmpty()
        if (clean.isBlank()) return null
        for (regex in WAVE_NAME_PATTERNS) {
            val match = regex.find(clean)?.groupValues?.getOrNull(1)?.trim()
            if (!match.isNullOrBlank() &&
                !match.equals("This wave", ignoreCase = true) &&
                !match.equals("Your wave", ignoreCase = true)
            ) {
                return match
            }
        }
        return null
    }

    fun formatWarningContextChip(contextType: String?, waveName: String?): String {
        val base = contextType?.trim().orEmpty()
            .replace("_", " ")
            .replaceFirstChar { it.uppercase() }
        val wn = waveName?.trim().orEmpty()
        return when {
            base.isBlank() && wn.isNotBlank() -> "Wave admin • $wn"
            base.equals("Wave admin", ignoreCase = true) && wn.isNotBlank() -> "Wave admin • $wn"
            base.equals("Wave", ignoreCase = true) && wn.isNotBlank() -> "Wave • $wn"
            base.equals("Wave post", ignoreCase = true) && wn.isNotBlank() -> "Wave post • $wn"
            else -> base
        }
    }
}

object DobAgeHelper {
    private val displayDobFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val verifiedLongFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH)

    fun parseLocalDate(raw: String?): LocalDate? {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) return null
        runCatching { return Instant.parse(clean).atZone(ZoneId.systemDefault()).toLocalDate() }
        runCatching { return OffsetDateTime.parse(clean).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate() }
        runCatching {
            val normalized = if (clean.contains(" ") && !clean.contains("T")) clean.replace(" ", "T") else clean
            val shortOffsetFixed = normalized.replace(Regex("([+-]\\d{2})$"), "$1:00")
            if (shortOffsetFixed.contains("T")) {
                return OffsetDateTime.parse(shortOffsetFixed).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate()
            }
        }
        runCatching {
            if (clean.length >= 10 && clean[4] == '-' && clean[7] == '-') {
                return LocalDate.parse(clean.substring(0, 10))
            }
        }
        return null
    }

    fun formatBirthdateWithAge(rawDob: String?, today: LocalDate = LocalDate.now()): String {
        val dob = parseLocalDate(rawDob) ?: return "DOB not set"
        val age = Period.between(dob, today).years.coerceAtLeast(0)
        return "Born ${dob.format(displayDobFormatter)} ($age)"
    }

    fun formatShortDate(rawDob: String?): String {
        val dob = parseLocalDate(rawDob) ?: return "Not set"
        return dob.format(displayDobFormatter)
    }

    fun formatVerifiedSinceText(
        isOwner: Boolean,
        isVerified: Boolean,
        verifiedAt: String?
    ): String {
        if (isOwner) return "Since launch"
        if (!isVerified) return "—"
        val d = parseLocalDate(verifiedAt) ?: return "Verified"
        return "Verified since ${d.format(verifiedLongFormatter)}"
    }

    fun formatTimestamp(rawIso: String?): String {
        val clean = rawIso?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) return "Just now"
        runCatching {
            val zdt = Instant.parse(clean).atZone(ZoneId.systemDefault())
            return zdt.format(dateTimeFormatter)
        }
        runCatching {
            val zdt = OffsetDateTime.parse(clean).atZoneSameInstant(ZoneId.systemDefault())
            return zdt.format(dateTimeFormatter)
        }
        return clean.take(16).replace("T", " ")
    }

    fun formatPula(amount: Double): String {
        return String.format(Locale.US, "P%.2f", amount)
    }

    fun nextBirthdayInfo(rawDob: String?, today: LocalDate = LocalDate.now()): Pair<Int, Long>? {
        val dob = parseLocalDate(rawDob) ?: return null
        val safeMonth = dob.monthValue
        val safeDay = dob.dayOfMonth
        var next = runCatching { LocalDate.of(today.year, safeMonth, safeDay) }
            .getOrElse { LocalDate.of(today.year, 2, 28) }
        if (next.isBefore(today)) {
            next = runCatching { LocalDate.of(today.year + 1, safeMonth, safeDay) }
                .getOrElse { LocalDate.of(today.year + 1, 2, 28) }
        }
        val turningAge = (next.year - dob.year).coerceAtLeast(1)
        val daysUntil = ChronoUnit.DAYS.between(today, next).coerceAtLeast(0)
        return turningAge to daysUntil
    }

    fun isValidSignupDob(raw: String?): Boolean {
        val d = parseLocalDate(raw) ?: return false
        return d.year in 1905..(LocalDate.now().year - 10)
    }
}

fun JsonObject.str(key: String): String =
    this[key]?.toString()?.trim('"')?.takeIf { !it.equals("null", ignoreCase = true) }.orEmpty()
