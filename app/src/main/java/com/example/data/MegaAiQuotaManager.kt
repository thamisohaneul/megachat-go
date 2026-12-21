package com.example.data

import android.content.Context
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class MegaAiQuotaState(
    val used: Int = 0,
    val limit: Int = 15,
    val remaining: Int = 15,
    val isOwner: Boolean = false,
    val isVerified: Boolean = false,
    val quotaExceeded: Boolean = false,
    val googleQuotaExceeded: Boolean = false,
    val date: String = "",
    val hasServerValuesForToday: Boolean = false
)

object MegaAiQuotaManager {
    private const val PREFS_NAME = "mega_ai_quota_prefs"
    private const val KEY_GOOGLE_EXCEEDED = "google_quota_exceeded"
    private const val KEY_GOOGLE_DATE = "google_quota_date"

    const val DEFAULT_FREE_LIMIT = 15
    const val DEFAULT_PREMIUM_LIMIT = 50

    fun todayBotswanaDate(nowMillis: Long = System.currentTimeMillis()): String {
        return Instant.ofEpochMilli(nowMillis)
            .atOffset(ZoneOffset.ofHours(2))
            .toLocalDate()
            .format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    private fun userPrefix(userId: String): String {
        val clean = userId.trim()
        return if (clean.isNotBlank()) "u_${clean}_" else "u_anon_"
    }

    fun defaultForProfile(
        isOwner: Boolean,
        isVerified: Boolean,
        googleQuotaExceeded: Boolean = false,
        todayDate: String = todayBotswanaDate()
    ): MegaAiQuotaState {
        return when {
            isOwner -> MegaAiQuotaState(
                used = 0,
                limit = Int.MAX_VALUE,
                remaining = Int.MAX_VALUE,
                isOwner = true,
                isVerified = isVerified,
                quotaExceeded = false,
                googleQuotaExceeded = googleQuotaExceeded,
                date = todayDate,
                hasServerValuesForToday = false
            )
            isVerified -> MegaAiQuotaState(
                used = 0,
                limit = DEFAULT_PREMIUM_LIMIT,
                remaining = DEFAULT_PREMIUM_LIMIT,
                isOwner = false,
                isVerified = true,
                quotaExceeded = false,
                googleQuotaExceeded = googleQuotaExceeded,
                date = todayDate,
                hasServerValuesForToday = false
            )
            else -> MegaAiQuotaState(
                used = 0,
                limit = DEFAULT_FREE_LIMIT,
                remaining = DEFAULT_FREE_LIMIT,
                isOwner = false,
                isVerified = false,
                quotaExceeded = false,
                googleQuotaExceeded = googleQuotaExceeded,
                date = todayDate,
                hasServerValuesForToday = false
            )
        }
    }

    fun loadQuotaState(
        context: Context,
        userId: String,
        isOwner: Boolean,
        isVerified: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): MegaAiQuotaState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayBotswanaDate(nowMillis)

        // Check global Google quota flag and clear automatically on a new Botswana day
        val savedGoogleDate = prefs.getString(KEY_GOOGLE_DATE, null)
        val googleExceeded = if (savedGoogleDate == today) {
            prefs.getBoolean(KEY_GOOGLE_EXCEEDED, false)
        } else {
            if (savedGoogleDate != null || prefs.getBoolean(KEY_GOOGLE_EXCEEDED, false)) {
                prefs.edit()
                    .remove(KEY_GOOGLE_EXCEEDED)
                    .remove(KEY_GOOGLE_DATE)
                    .apply()
            }
            false
        }

        // Owner is always Unlimited for user quota (only global Google quota can block Owner)
        if (isOwner) {
            return defaultForProfile(
                isOwner = true,
                isVerified = isVerified,
                googleQuotaExceeded = googleExceeded,
                todayDate = today
            )
        }

        val prefix = userPrefix(userId)
        val savedDate = prefs.getString("${prefix}date", null)
        if (savedDate != today) {
            if (savedDate != null) {
                prefs.edit()
                    .remove("${prefix}used")
                    .remove("${prefix}limit")
                    .remove("${prefix}remaining")
                    .remove("${prefix}quota_exceeded")
                    .remove("${prefix}date")
                    .apply()
            }
            return defaultForProfile(
                isOwner = false,
                isVerified = isVerified,
                googleQuotaExceeded = googleExceeded,
                todayDate = today
            )
        }

        val defaultLimit = if (isVerified) DEFAULT_PREMIUM_LIMIT else DEFAULT_FREE_LIMIT
        val savedLimit = prefs.getInt("${prefix}limit", defaultLimit).coerceAtLeast(1)
        val savedUsed = prefs.getInt("${prefix}used", 0).coerceAtLeast(0)
        val savedRemaining = prefs.getInt("${prefix}remaining", (savedLimit - savedUsed).coerceAtLeast(0)).coerceAtLeast(0)
        val savedExceeded = prefs.getBoolean("${prefix}quota_exceeded", savedRemaining <= 0) || savedRemaining <= 0

        return MegaAiQuotaState(
            used = savedUsed,
            limit = savedLimit,
            remaining = savedRemaining,
            isOwner = false,
            isVerified = isVerified || savedLimit >= DEFAULT_PREMIUM_LIMIT,
            quotaExceeded = savedExceeded,
            googleQuotaExceeded = googleExceeded,
            date = today,
            hasServerValuesForToday = true
        )
    }

    fun applyServerResponse(
        context: Context,
        userId: String,
        isOwnerProfile: Boolean,
        isVerifiedProfile: Boolean,
        used: Int?,
        limit: Int?,
        remaining: Int?,
        quotaExceeded: Boolean,
        googleQuotaExceeded: Boolean,
        serverIsOwner: Boolean? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): MegaAiQuotaState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayBotswanaDate(nowMillis)
        val editor = prefs.edit()

        val effectiveGoogleExceeded = if (googleQuotaExceeded) {
            editor.putBoolean(KEY_GOOGLE_EXCEEDED, true)
                .putString(KEY_GOOGLE_DATE, today)
            true
        } else {
            val savedGoogleDate = prefs.getString(KEY_GOOGLE_DATE, null)
            savedGoogleDate == today && prefs.getBoolean(KEY_GOOGLE_EXCEEDED, false)
        }

        val effectiveOwner = isOwnerProfile || (serverIsOwner == true)
        if (effectiveOwner) {
            editor.apply()
            return defaultForProfile(
                isOwner = true,
                isVerified = isVerifiedProfile,
                googleQuotaExceeded = effectiveGoogleExceeded,
                todayDate = today
            )
        }

        val current = loadQuotaState(
            context = context,
            userId = userId,
            isOwner = false,
            isVerified = isVerifiedProfile,
            nowMillis = nowMillis
        )
        val resolvedLimit = (limit ?: current.limit).coerceAtLeast(1)
        val resolvedUsed = when {
            used != null -> used.coerceAtLeast(0)
            quotaExceeded -> resolvedLimit
            else -> current.used
        }
        val resolvedRemaining = when {
            remaining != null -> remaining.coerceAtLeast(0)
            quotaExceeded -> 0
            used != null -> (resolvedLimit - resolvedUsed).coerceAtLeast(0)
            else -> current.remaining
        }
        val resolvedQuotaExceeded = quotaExceeded || resolvedRemaining <= 0

        if (used != null || limit != null || remaining != null || quotaExceeded) {
            val prefix = userPrefix(userId)
            editor.putInt("${prefix}used", resolvedUsed)
                .putInt("${prefix}limit", resolvedLimit)
                .putInt("${prefix}remaining", resolvedRemaining)
                .putBoolean("${prefix}quota_exceeded", resolvedQuotaExceeded)
                .putString("${prefix}date", today)
        }
        editor.apply()

        return MegaAiQuotaState(
            used = resolvedUsed,
            limit = resolvedLimit,
            remaining = resolvedRemaining,
            isOwner = false,
            isVerified = isVerifiedProfile || resolvedLimit >= DEFAULT_PREMIUM_LIMIT,
            quotaExceeded = resolvedQuotaExceeded,
            googleQuotaExceeded = effectiveGoogleExceeded,
            date = today,
            hasServerValuesForToday = current.hasServerValuesForToday || used != null || limit != null || remaining != null || quotaExceeded
        )
    }

    fun canSend(state: MegaAiQuotaState): Boolean {
        if (state.googleQuotaExceeded) return false
        if (state.isOwner) return true
        return !state.quotaExceeded && state.remaining > 0
    }

    fun clearAll(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }
}
