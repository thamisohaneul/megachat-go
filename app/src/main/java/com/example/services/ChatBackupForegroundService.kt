package com.example.services

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.backup.BackupRestoreSummary
import com.example.backup.ChatBackupEngine
import com.example.backup.DriveAuthExpiredException
import com.example.backup.DriveQuotaExceededException
import com.example.backup.GoogleDriveAppDataClient
import com.example.data.UserProfileState
import com.example.network.AutoBackupFrequency
import com.example.network.BackupDestination
import com.example.network.BackupLocalPrefs
import com.example.network.ChatBackupApi
import com.example.network.ChatBackupRow
import com.example.network.InterruptedBackupRecord
import com.example.ui.components.MegaNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale

enum class BackupOperationMode {
    IDLE,
    BACKING_UP,
    RESTORING
}

data class BackupServiceUiState(
    val mode: BackupOperationMode = BackupOperationMode.IDLE,
    val destination: BackupDestination = BackupDestination.MEGACHAT,
    val stageLabel: String = "",
    val percent: Int = 0,
    val processedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val isFinished: Boolean = false,
    val isCancelled: Boolean = false,
    val errorMessage: String? = null,
    val isDriveQuotaFull: Boolean = false,
    val isDriveAuthExpired: Boolean = false,
    val isWrongPassword: Boolean = false,
    val isInterruptedBySystem: Boolean = false,
    val completedRow: ChatBackupRow? = null,
    val restoreSummary: BackupRestoreSummary? = null,
    val pendingMobileDataPrompt: Boolean = false
) {
    val isRunning: Boolean
        get() = mode != BackupOperationMode.IDLE && !isFinished && errorMessage == null && !isCancelled
}

class ChatBackupForegroundService : Service() {

    companion object {
        private const val TAG = "ChatBackupFgService"
        const val CHANNEL_CHAT_BACKUP = "megachat_chat_backup_channel"
        const val ONGOING_NOTIFICATION_ID = 4401
        const val TERMINAL_NOTIFICATION_ID = 4402

        const val ACTION_START_BACKUP = "com.example.action.START_CHAT_BACKUP"
        const val ACTION_START_RESTORE = "com.example.action.START_CHAT_RESTORE"
        const val ACTION_CANCEL_BACKUP = "com.example.action.CANCEL_CHAT_BACKUP"
        const val ACTION_RETRY_LAST = "com.example.action.RETRY_CHAT_BACKUP"
        const val ACTION_DISMISS_BACKUP_NOTIF = "com.example.action.DISMISS_BACKUP_NOTIF"

        private const val EXTRA_USER_ID = "extra_user_id"
        private const val EXTRA_DESTINATION = "extra_destination"
        private const val EXTRA_INCLUDE_VIDEOS = "extra_include_videos"
        private const val EXTRA_AUTO_FREQ = "extra_auto_freq"

        private val _uiState = MutableStateFlow(BackupServiceUiState())
        val uiState: StateFlow<BackupServiceUiState> = _uiState.asStateFlow()

        @Volatile
        private var pendingPassword: String? = null

        @Volatile
        private var pendingProfileSnapshot: UserProfileState? = null

        @Volatile
        private var pendingFolders: List<String> = emptyList()

        @Volatile
        private var pendingFolderAssignments: Map<String, String> = emptyMap()

        @Volatile
        private var lastRequestArgs: LastJobRequest? = null

        @Volatile
        var onBackupMetadataUpdated: ((ChatBackupRow) -> Unit)? = null

        @Volatile
        var onRestoreDataMerged: (() -> Unit)? = null

        data class LastJobRequest(
            val isRestore: Boolean,
            val userId: String,
            val destination: BackupDestination,
            val includeVideos: Boolean,
            val autoFreq: AutoBackupFrequency,
            val password: String?,
            val profile: UserProfileState,
            val folders: List<String>,
            val folderAssignments: Map<String, String>
        )

        fun ensureBackupChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                val ch = NotificationChannel(
                    CHANNEL_CHAT_BACKUP,
                    "Chat backup",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ongoing encrypted chat backup and restore progress"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun isOnWifiOrUnmetered(context: Context): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        }

        fun hasAnyInternet(context: Context): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }

        fun startBackup(
            context: Context,
            userId: String,
            profile: UserProfileState,
            destination: BackupDestination,
            includeVideos: Boolean,
            autoBackup: AutoBackupFrequency,
            backupPassword: String?,
            customFolders: List<String>,
            folderAssignments: Map<String, String>
        ) {
            val appCtx = context.applicationContext
            pendingPassword = backupPassword
            pendingProfileSnapshot = profile
            pendingFolders = customFolders
            pendingFolderAssignments = folderAssignments
            lastRequestArgs = LastJobRequest(
                isRestore = false,
                userId = userId,
                destination = destination,
                includeVideos = includeVideos,
                autoFreq = autoBackup,
                password = backupPassword,
                profile = profile,
                folders = customFolders,
                folderAssignments = folderAssignments
            )

            _uiState.value = BackupServiceUiState(
                mode = BackupOperationMode.BACKING_UP,
                destination = destination,
                stageLabel = "Preparing chats",
                percent = 5
            )
            BackupLocalPrefs.saveInterruptedBackup(
                appCtx,
                userId,
                InterruptedBackupRecord(
                    mode = BackupOperationMode.BACKING_UP.name,
                    destination = destination.dbValue,
                    stage = "Preparing chats",
                    percent = 5,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            val intent = Intent(appCtx, ChatBackupForegroundService::class.java).apply {
                action = ACTION_START_BACKUP
                putExtra(EXTRA_USER_ID, userId)
                putExtra(EXTRA_DESTINATION, destination.dbValue)
                putExtra(EXTRA_INCLUDE_VIDEOS, includeVideos)
                putExtra(EXTRA_AUTO_FREQ, autoBackup.dbValue)
            }
            launchService(appCtx, intent)
        }

        fun startRestore(
            context: Context,
            userId: String,
            profile: UserProfileState,
            destination: BackupDestination,
            backupPassword: String?
        ) {
            val appCtx = context.applicationContext
            pendingPassword = backupPassword
            pendingProfileSnapshot = profile
            lastRequestArgs = LastJobRequest(
                isRestore = true,
                userId = userId,
                destination = destination,
                includeVideos = false,
                autoFreq = AutoBackupFrequency.NEVER,
                password = backupPassword,
                profile = profile,
                folders = emptyList(),
                folderAssignments = emptyMap()
            )
            _uiState.value = BackupServiceUiState(
                mode = BackupOperationMode.RESTORING,
                destination = destination,
                stageLabel = "Downloading backup",
                percent = 8
            )
            BackupLocalPrefs.saveInterruptedBackup(
                appCtx,
                userId,
                InterruptedBackupRecord(
                    mode = BackupOperationMode.RESTORING.name,
                    destination = destination.dbValue,
                    stage = "Downloading backup",
                    percent = 8,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            val intent = Intent(appCtx, ChatBackupForegroundService::class.java).apply {
                action = ACTION_START_RESTORE
                putExtra(EXTRA_USER_ID, userId)
                putExtra(EXTRA_DESTINATION, destination.dbValue)
            }
            launchService(appCtx, intent)
        }

        fun cancelActiveJob(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, ChatBackupForegroundService::class.java).apply {
                action = ACTION_CANCEL_BACKUP
            }
            runCatching { appCtx.startService(intent) }
        }

        fun clearTerminalOrIdleState() {
            if (!_uiState.value.isRunning) {
                _uiState.value = BackupServiceUiState()
            }
        }

        fun checkInterruptedJobOnStartup(context: Context, userId: String) {
            if (_uiState.value.isRunning) return
            val interrupted = BackupLocalPrefs.loadInterruptedBackup(context, userId) ?: return
            val mode = runCatching { BackupOperationMode.valueOf(interrupted.mode) }
                .getOrDefault(BackupOperationMode.BACKING_UP)
            _uiState.value = BackupServiceUiState(
                mode = mode,
                destination = BackupDestination.fromDb(interrupted.destination),
                stageLabel = "Backup interrupted",
                percent = interrupted.percent.coerceIn(0, 99),
                processedBytes = interrupted.processedBytes,
                totalBytes = interrupted.totalBytes,
                errorMessage = "Paused when app closed or battery restricted background sync.",
                isInterruptedBySystem = true
            )
        }

        fun dismissInterruptedBanner(context: Context, userId: String) {
            BackupLocalPrefs.saveInterruptedBackup(context, userId, null)
            _uiState.value = BackupServiceUiState()
        }

        fun triggerMobileDataPromptFlag(show: Boolean) {
            _uiState.update { it.copy(pendingMobileDataPrompt = show) }
        }

        private fun launchService(appCtx: Context, intent: Intent) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appCtx.startForegroundService(intent)
                } else {
                    appCtx.startService(intent)
                }
            }.onFailure { e ->
                Log.e(TAG, "Failed to launch ChatBackupForegroundService: ${e.message}", e)
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null
    private var lastNotificationUpdateMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        ensureBackupChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_BACKUP -> {
                val userId = intent.getStringExtra(EXTRA_USER_ID).orEmpty()
                val destination = BackupDestination.fromDb(intent.getStringExtra(EXTRA_DESTINATION))
                val includeVideos = intent.getBooleanExtra(EXTRA_INCLUDE_VIDEOS, false)
                val autoFreq = AutoBackupFrequency.fromDb(intent.getStringExtra(EXTRA_AUTO_FREQ))
                val password = pendingPassword
                val profile = pendingProfileSnapshot ?: UserProfileState(id = userId)
                val folders = pendingFolders
                val folderAssign = pendingFolderAssignments
                promoteAsForeground("Preparing chats", 5, 0L, 0L, isRestore = false)
                runBackupJob(userId, profile, destination, includeVideos, autoFreq, password, folders, folderAssign)
                return START_STICKY
            }
            ACTION_START_RESTORE -> {
                val userId = intent.getStringExtra(EXTRA_USER_ID).orEmpty()
                val destination = BackupDestination.fromDb(intent.getStringExtra(EXTRA_DESTINATION))
                val password = pendingPassword
                promoteAsForeground("Downloading backup", 8, 0L, 0L, isRestore = true)
                runRestoreJob(userId, destination, password)
                return START_STICKY
            }
            ACTION_CANCEL_BACKUP -> {
                activeJob?.cancel()
                activeJob = null
                val cur = _uiState.value
                val uid = lastRequestArgs?.userId.orEmpty()
                if (uid.isNotBlank()) BackupLocalPrefs.saveInterruptedBackup(applicationContext, uid, null)
                _uiState.value = cur.copy(
                    mode = BackupOperationMode.IDLE,
                    isCancelled = true,
                    isFinished = false,
                    stageLabel = "Backup cancelled"
                )
                stopForegroundCompat()
                showTerminalNotification(
                    title = "Backup cancelled",
                    body = "Existing backup was kept safely untouched.",
                    autoCancelMs = 5_000L,
                    showRetry = false
                )
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RETRY_LAST -> {
                val prev = lastRequestArgs
                if (prev != null) {
                    if (prev.isRestore) {
                        startRestore(this, prev.userId, prev.profile, prev.destination, prev.password)
                    } else {
                        startBackup(
                            this, prev.userId, prev.profile, prev.destination,
                            prev.includeVideos, prev.autoFreq, prev.password,
                            prev.folders, prev.folderAssignments
                        )
                    }
                    return START_STICKY
                }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_DISMISS_BACKUP_NOTIF -> {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(TERMINAL_NOTIFICATION_ID)
                stopSelf()
                return START_NOT_STICKY
            }
            null -> {
                // System restarted STICKY service after unexpected kill -> mark interrupted so user can retry
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_NOT_STICKY
    }

    private fun runBackupJob(
        userId: String,
        profile: UserProfileState,
        destination: BackupDestination,
        includeVideos: Boolean,
        autoFreq: AutoBackupFrequency,
        backupPassword: String?,
        customFolders: List<String>,
        folderAssignments: Map<String, String>
    ) {
        activeJob?.cancel()
        activeJob = scope.launch {
            try {
                if (!hasAnyInternet(applicationContext)) {
                    throw IllegalStateException("No internet connection. Your previous backup is safe.")
                }

                updateProgress(BackupOperationMode.BACKING_UP, destination, "Preparing chats", 12, 0L, 0L, userId)
                val artifact = ChatBackupEngine.buildBackupArtifact(
                    context = applicationContext,
                    userId = userId,
                    profile = profile,
                    includeVideos = includeVideos,
                    backupPassword = backupPassword,
                    customFolders = customFolders,
                    folderAssignments = folderAssignments
                )

                updateProgress(
                    BackupOperationMode.BACKING_UP,
                    destination,
                    "Encrypting backup",
                    36,
                    0L,
                    artifact.sizeBytes,
                    userId
                )

                val totalBytes = artifact.sizeBytes.coerceAtLeast(1L)
                var connectedDriveEmail: String? = null
                val storagePath: String

                if (destination == BackupDestination.GOOGLE_DRIVE) {
                    val driveToken = BackupLocalPrefs.getGoogleDriveAccessToken(applicationContext, userId)
                    if (driveToken.isBlank()) {
                        throw DriveAuthExpiredException("Connect a Google account for Google Drive backup.")
                    }
                    connectedDriveEmail = BackupLocalPrefs.getGoogleDriveEmail(applicationContext, userId)
                        .ifBlank {
                            GoogleDriveAppDataClient.fetchDriveUserProfile(driveToken).getOrNull()?.email.orEmpty()
                        }
                    updateProgress(
                        BackupOperationMode.BACKING_UP,
                        destination,
                        "Uploading to Google Drive",
                        44,
                        0L,
                        totalBytes,
                        userId
                    )
                    val uploadRes = GoogleDriveAppDataClient.uploadAppDataBackup(
                        accessToken = driveToken,
                        encryptedBytes = artifact.encryptedBytes
                    ) { uploaded, total ->
                        val frac = if (total > 0L) (uploaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0.5f
                        val pct = 44 + (frac * 46f).toInt()
                        updateProgress(
                            BackupOperationMode.BACKING_UP,
                            destination,
                            "Uploading to Google Drive",
                            pct,
                            uploaded,
                            total,
                            userId
                        )
                    }
                    uploadRes.getOrThrow()
                    storagePath = "appDataFolder/backup.enc"
                } else {
                    updateProgress(
                        BackupOperationMode.BACKING_UP,
                        destination,
                        "Uploading to MegaChat Cloud",
                        52,
                        totalBytes / 4L,
                        totalBytes,
                        userId
                    )
                    storagePath = ChatBackupApi.uploadBackupToSupabaseStorage(
                        userId = userId,
                        encryptedBytes = artifact.encryptedBytes
                    ).getOrThrow()
                }

                updateProgress(
                    BackupOperationMode.BACKING_UP,
                    destination,
                    "Finishing up",
                    95,
                    totalBytes,
                    totalBytes,
                    userId
                )

                val existingMeta = ChatBackupApi.fetchChatBackup(userId).getOrNull()
                val nowIso = Instant.now().toString()
                val rowToSave = ChatBackupRow(
                    user_id = userId,
                    storage_path = storagePath,
                    size_bytes = artifact.sizeBytes,
                    chat_count = artifact.chatCount,
                    message_count = artifact.messageCount,
                    is_encrypted = !backupPassword.isNullOrBlank() || (existingMeta?.is_encrypted == true && backupPassword != null),
                    auto_backup = autoFreq.dbValue,
                    include_videos = includeVideos,
                    destination = destination.dbValue,
                    google_account_email = if (destination == BackupDestination.GOOGLE_DRIVE) {
                        connectedDriveEmail?.takeIf { it.isNotBlank() } ?: existingMeta?.google_account_email
                    } else {
                        existingMeta?.google_account_email
                    },
                    last_backup_at = nowIso,
                    updated_at = nowIso
                )
                val savedRow = ChatBackupApi.upsertChatBackup(rowToSave).getOrElse { rowToSave }
                BackupLocalPrefs.saveInterruptedBackup(applicationContext, userId, null)
                BackupLocalPrefs.markDeviceInitializedForBackup(applicationContext, userId)
                BackupLocalPrefs.markRestoreVaultHandled(applicationContext, userId, nowIso, skipped = false)

                _uiState.value = BackupServiceUiState(
                    mode = BackupOperationMode.BACKING_UP,
                    destination = destination,
                    stageLabel = "Backup complete",
                    percent = 100,
                    processedBytes = artifact.sizeBytes,
                    totalBytes = artifact.sizeBytes,
                    isFinished = true,
                    completedRow = savedRow
                )
                onBackupMetadataUpdated?.invoke(savedRow)

                stopForegroundCompat()
                showTerminalNotification(
                    title = "Backup complete",
                    body = "${destination.label} • ${formatCompactMb(artifact.sizeBytes)} • Just now",
                    autoCancelMs = 10_000L,
                    showRetry = false
                )
                stopSelf()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "Backup failed: ${e.message}", e)
                BackupLocalPrefs.saveInterruptedBackup(applicationContext, userId, null)
                val isQuota = e is DriveQuotaExceededException
                val isAuth = e is DriveAuthExpiredException
                val msg = when {
                    isQuota -> "Google Drive storage is full. Free space or switch to MegaChat Cloud."
                    isAuth -> "Google Drive sign-in expired. Reconnect your Google account."
                    else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Backup failed. Please try again."
                }
                _uiState.value = _uiState.value.copy(
                    mode = BackupOperationMode.BACKING_UP,
                    isFinished = false,
                    errorMessage = msg,
                    isDriveQuotaFull = isQuota,
                    isDriveAuthExpired = isAuth
                )
                stopForegroundCompat()
                showTerminalNotification(
                    title = "Backup failed",
                    body = msg,
                    autoCancelMs = null,
                    showRetry = true
                )
                stopSelf()
            }
        }
    }

    private fun runRestoreJob(
        userId: String,
        destination: BackupDestination,
        backupPassword: String?
    ) {
        activeJob?.cancel()
        activeJob = scope.launch {
            try {
                if (!hasAnyInternet(applicationContext)) {
                    throw IllegalStateException("No internet connection. Try again when back online.")
                }

                updateProgress(BackupOperationMode.RESTORING, destination, "Downloading backup", 12, 0L, 0L, userId)
                val remoteMeta = ChatBackupApi.fetchChatBackup(userId).getOrNull()
                val totalKnown = remoteMeta?.size_bytes ?: 0L

                val encryptedBytes = if (destination == BackupDestination.GOOGLE_DRIVE) {
                    val driveToken = BackupLocalPrefs.getGoogleDriveAccessToken(applicationContext, userId)
                    if (driveToken.isBlank()) {
                        throw DriveAuthExpiredException("Sign in to Google Drive (${remoteMeta?.google_account_email.orEmpty()}) to restore.")
                    }
                    val expectedEmail = remoteMeta?.google_account_email?.trim().orEmpty()
                    if (expectedEmail.isNotBlank()) {
                        val profileRes = GoogleDriveAppDataClient.fetchDriveUserProfile(driveToken).getOrThrow()
                        if (!profileRes.email.equals(expectedEmail, ignoreCase = true)) {
                            throw DriveAuthExpiredException("Signed in as ${profileRes.email}. Switch to $expectedEmail to restore this backup.")
                        }
                    }
                    GoogleDriveAppDataClient.downloadAppDataBackup(driveToken) { downloaded, total ->
                        val effectiveTotal = if (total > 0L) total else totalKnown
                        val frac = if (effectiveTotal > 0L) (downloaded.toFloat() / effectiveTotal.toFloat()).coerceIn(0f, 1f) else 0.5f
                        updateProgress(
                            BackupOperationMode.RESTORING,
                            destination,
                            "Downloading backup",
                            12 + (frac * 32f).toInt(),
                            downloaded,
                            effectiveTotal,
                            userId
                        )
                    }.getOrThrow()
                } else {
                    ChatBackupApi.downloadBackupFromSupabaseStorage(
                        userId = userId,
                        storagePath = remoteMeta?.storage_path
                    ) { downloaded, total ->
                        val effectiveTotal = if (total > 0L) total else totalKnown
                        val frac = if (effectiveTotal > 0L) (downloaded.toFloat() / effectiveTotal.toFloat()).coerceIn(0f, 1f) else 0.5f
                        updateProgress(
                            BackupOperationMode.RESTORING,
                            destination,
                            "Downloading backup",
                            12 + (frac * 32f).toInt(),
                            downloaded,
                            effectiveTotal,
                            userId
                        )
                    }.getOrThrow()
                }

                val (_, summary) = ChatBackupEngine.restoreFromEncryptedBytes(
                    context = applicationContext,
                    userId = userId,
                    encryptedBytes = encryptedBytes,
                    backupPassword = backupPassword
                ) { stage, pct ->
                    updateProgress(
                        BackupOperationMode.RESTORING,
                        destination,
                        stage,
                        pct,
                        encryptedBytes.size.toLong(),
                        encryptedBytes.size.toLong(),
                        userId
                    )
                }.getOrThrow()

                BackupLocalPrefs.saveInterruptedBackup(applicationContext, userId, null)
                BackupLocalPrefs.markDeviceInitializedForBackup(applicationContext, userId)
                remoteMeta?.last_backup_at?.let { ts ->
                    BackupLocalPrefs.markRestoreVaultHandled(applicationContext, userId, ts, skipped = false)
                }

                _uiState.value = BackupServiceUiState(
                    mode = BackupOperationMode.RESTORING,
                    destination = destination,
                    stageLabel = "Restore complete",
                    percent = 100,
                    processedBytes = encryptedBytes.size.toLong(),
                    totalBytes = encryptedBytes.size.toLong(),
                    isFinished = true,
                    restoreSummary = summary,
                    completedRow = remoteMeta
                )
                onRestoreDataMerged?.invoke()

                stopForegroundCompat()
                showTerminalNotification(
                    title = "Restore complete",
                    body = "${summary.chatsRestored} chats • ${summary.messagesRestored} messages restored",
                    autoCancelMs = 10_000L,
                    showRetry = false
                )
                stopSelf()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "Restore failed: ${e.message}", e)
                BackupLocalPrefs.saveInterruptedBackup(applicationContext, userId, null)
                val isAuth = e is DriveAuthExpiredException
                val isWrongPw = e is com.example.backup.BackupWrongPasswordException
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Restore failed"
                _uiState.value = _uiState.value.copy(
                    mode = BackupOperationMode.RESTORING,
                    isFinished = false,
                    errorMessage = msg,
                    isDriveAuthExpired = isAuth,
                    isWrongPassword = isWrongPw
                )
                stopForegroundCompat()
                showTerminalNotification(
                    title = "Restore failed",
                    body = msg,
                    autoCancelMs = null,
                    showRetry = !isWrongPw
                )
                stopSelf()
            }
        }
    }

    private fun updateProgress(
        mode: BackupOperationMode,
        destination: BackupDestination,
        stage: String,
        percent: Int,
        processedBytes: Long,
        totalBytes: Long,
        userId: String
    ) {
        val clamped = percent.coerceIn(0, 99)
        _uiState.value = BackupServiceUiState(
            mode = mode,
            destination = destination,
            stageLabel = stage,
            percent = clamped,
            processedBytes = processedBytes,
            totalBytes = totalBytes
        )
        BackupLocalPrefs.saveInterruptedBackup(
            applicationContext,
            userId,
            InterruptedBackupRecord(
                mode = mode.name,
                destination = destination.dbValue,
                stage = stage,
                percent = clamped,
                processedBytes = processedBytes,
                totalBytes = totalBytes,
                updatedAtMs = System.currentTimeMillis()
            )
        )
        val now = System.currentTimeMillis()
        if (now - lastNotificationUpdateMs >= 1000L || clamped >= 95) {
            lastNotificationUpdateMs = now
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val notif = buildOngoingNotification(
                stage = stage,
                percent = clamped,
                processedBytes = processedBytes,
                totalBytes = totalBytes,
                isRestore = mode == BackupOperationMode.RESTORING
            )
            nm?.notify(ONGOING_NOTIFICATION_ID, notif)
        }
    }

    private fun promoteAsForeground(
        stage: String,
        percent: Int,
        processedBytes: Long,
        totalBytes: Long,
        isRestore: Boolean
    ) {
        val notif = buildOngoingNotification(stage, percent, processedBytes, totalBytes, isRestore)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                startForeground(ONGOING_NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            }.onFailure {
                startForeground(ONGOING_NOTIFICATION_ID, notif)
            }
        } else {
            startForeground(ONGOING_NOTIFICATION_ID, notif)
        }
    }

    private fun buildOngoingNotification(
        stage: String,
        percent: Int,
        processedBytes: Long,
        totalBytes: Long,
        isRestore: Boolean
    ): Notification {
        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("megachat_deep_link", "backup_progress")
        }
        val tapPending = PendingIntent.getActivity(
            this,
            9101,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, ChatBackupForegroundService::class.java).apply {
            action = ACTION_CANCEL_BACKUP
        }
        val cancelPending = PendingIntent.getService(
            this,
            9102,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isRestore) "Restoring backup" else "Backup in progress"
        val sizePart = if (totalBytes > 0L) {
            "${formatCompactMb(processedBytes)} of ${formatCompactMb(totalBytes)}"
        } else {
            stage
        }
        val collapsedContent = "$stage • $percent%"
        val expandedText = "$stage ($percent%) • $sizePart"

        return NotificationCompat.Builder(this, CHANNEL_CHAT_BACKUP)
            .setSmallIcon(MegaNotificationHelper.NOTIFICATION_TRANSPARENT_ICON_RES)
            .setColor(MegaNotificationHelper.DEEP_PURPLE_COLOR)
            .setContentTitle(title)
            .setContentText(collapsedContent)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
            .setProgress(100, percent.coerceIn(0, 100), percent <= 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(tapPending)
            .addAction(0, "Cancel", cancelPending)
            .build()
    }

    private fun showTerminalNotification(
        title: String,
        body: String,
        autoCancelMs: Long?,
        showRetry: Boolean
    ) {
        if (!hasNotificationPermission(this)) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("megachat_deep_link", "backup_progress")
        }
        val tapPending = PendingIntent.getActivity(
            this,
            9103,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_CHAT_BACKUP)
            .setSmallIcon(MegaNotificationHelper.NOTIFICATION_TRANSPARENT_ICON_RES)
            .setColor(MegaNotificationHelper.DEEP_PURPLE_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(tapPending)

        if (autoCancelMs != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setTimeoutAfter(autoCancelMs)
        }
        if (showRetry) {
            val retryPending = PendingIntent.getService(
                this,
                9104,
                Intent(this, ChatBackupForegroundService::class.java).apply { action = ACTION_RETRY_LAST },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val dismissPending = PendingIntent.getService(
                this,
                9105,
                Intent(this, ChatBackupForegroundService::class.java).apply { action = ACTION_DISMISS_BACKUP_NOTIF },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Retry", retryPending)
            builder.addAction(0, "Dismiss", dismissPending)
        }
        nm.notify(TERMINAL_NOTIFICATION_ID, builder.build())
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    override fun onDestroy() {
        activeJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

fun formatCompactMb(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) {
        return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
    val mb = kb / 1024.0
    if (mb < 1024.0) {
        return String.format(Locale.US, "%.1f MB", mb)
    }
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}
