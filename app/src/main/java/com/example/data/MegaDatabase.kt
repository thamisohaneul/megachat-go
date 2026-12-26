package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class MegaTypeConverters {
    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        return runCatching { Json.encodeToString(value.orEmpty()) }.getOrDefault("[]")
    }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()
        return runCatching { Json.decodeFromString<List<String>>(value) }.getOrDefault(emptyList())
    }
}

@Database(
    entities = [
        ChatThreadEntity::class,
        ChatMessageEntity::class,
        StoryEntity::class,
        ChannelEntity::class,
        PeepEntity::class,
        UpdatePostEntity::class,
        RepostEntity::class,
        UserAppearanceEntity::class,
        PostCommentEntity::class
    ],
    version = 38,
    exportSchema = false
)
@TypeConverters(MegaTypeConverters::class)
abstract class MegaDatabase : RoomDatabase() {
    abstract fun megaDao(): MegaDao

    companion object {
        @Volatile
        private var INSTANCE: MegaDatabase? = null

        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_threads ADD COLUMN ownerUserId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN ownerUserId TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN isForwarded INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN forwardedFrom TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stories ADD COLUMN userId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN mediaType TEXT NOT NULL DEFAULT 'photo'")
                db.execSQL("ALTER TABLE stories ADD COLUMN mediaUrlsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN mediaCount INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE stories ADD COLUMN isCollage INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stories ADD COLUMN visibility TEXT NOT NULL DEFAULT 'Public'")
                db.execSQL("ALTER TABLE stories ADD COLUMN viewCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stories ADD COLUMN shareLinkId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN createdAt TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN expiresAt TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN voiceWaveform TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chat_messages_chatId_ownerUserId_createdAt` " +
                        "ON `chat_messages` (`chatId`, `ownerUserId`, `createdAt`)"
                )
            }
        }

        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stories ADD COLUMN wallpaperColor TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN textX REAL NOT NULL DEFAULT 0.5")
                db.execSQL("ALTER TABLE stories ADD COLUMN textY REAL NOT NULL DEFAULT 0.5")
            }
        }

        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN messageType TEXT NOT NULL DEFAULT 'user'")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN replyToStoryId TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN storyMediaUrl TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN storyMediaType TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN replyText TEXT")
            }
        }

        val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE update_posts ADD COLUMN thumbnailUrl TEXT")
            }
        }

        val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stories ADD COLUMN musicTrackName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN musicArtistName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN musicArtworkUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN musicPreviewUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN musicStartSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stories ADD COLUMN musicEndSeconds INTEGER NOT NULL DEFAULT 15")
            }
        }

        val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE update_posts ADD COLUMN repostCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN isRepostedByMe INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN originalPostId TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN repostedByUserId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN repostedByName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN repostedByAvatar TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN repostedAt TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reposts` (" +
                        "`userId` TEXT NOT NULL, " +
                        "`postId` TEXT NOT NULL, " +
                        "`reposterName` TEXT NOT NULL DEFAULT '', " +
                        "`reposterAvatar` TEXT NOT NULL DEFAULT '', " +
                        "`createdAt` TEXT NOT NULL DEFAULT '', " +
                        "PRIMARY KEY(`userId`, `postId`))"
                )
            }
        }

        val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE channels ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE peeps ADD COLUMN coverUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE update_posts ADD COLUMN photoUrl TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN videoUrl TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN voiceNoteUrl TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN videoNoteUrl TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN audioUrl TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN mediaUrlsCsv TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN cloudinaryPublicId TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN cloudinaryPublicIdsCsv TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN waveformData TEXT")
            }
        }

        val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN forwardedWaveId TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN forwardedWaveThumbnail TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN forwardedWaveText TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN forwardedWaveType TEXT")
            }
        }

        val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stories ADD COLUMN storyType TEXT NOT NULL DEFAULT 'standard'")
                db.execSQL("ALTER TABLE stories ADD COLUMN sharedPostId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN sharedPostImage TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stories ADD COLUMN sharedPostUsername TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_31_32 = object : Migration(31, 32) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE update_posts ADD COLUMN hashtags TEXT NOT NULL DEFAULT '[]'")
            }
        }

        val MIGRATION_32_33 = object : Migration(32, 33) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN bubbleStyle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE peeps ADD COLUMN verifiedUntil TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_33_34 = object : Migration(33, 34) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN forwardedWaveName TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `user_appearance` (" +
                        "`ownerUserId` TEXT NOT NULL PRIMARY KEY, " +
                        "`chatTheme` TEXT NOT NULL DEFAULT 'classic_clean', " +
                        "`chatBubble` TEXT NOT NULL DEFAULT 'default', " +
                        "`commentBubble` TEXT NOT NULL DEFAULT 'default', " +
                        "`updatedAt` INTEGER NOT NULL DEFAULT 0)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `post_comments` (" +
                        "`id` TEXT NOT NULL PRIMARY KEY, " +
                        "`postId` TEXT NOT NULL, " +
                        "`authorName` TEXT NOT NULL DEFAULT '', " +
                        "`authorHandle` TEXT NOT NULL DEFAULT '', " +
                        "`authorAvatarResName` TEXT NOT NULL DEFAULT '', " +
                        "`text` TEXT NOT NULL DEFAULT '', " +
                        "`timeAgo` TEXT NOT NULL DEFAULT 'Just now', " +
                        "`createdAt` INTEGER NOT NULL DEFAULT 0, " +
                        "`isLiked` INTEGER NOT NULL DEFAULT 0, " +
                        "`likesCount` INTEGER NOT NULL DEFAULT 0, " +
                        "`isEdited` INTEGER NOT NULL DEFAULT 0, " +
                        "`isDeleted` INTEGER NOT NULL DEFAULT 0, " +
                        "`isHighlighted` INTEGER NOT NULL DEFAULT 0, " +
                        "`mentions` TEXT NOT NULL DEFAULT '', " +
                        "`shareLinkId` TEXT NOT NULL DEFAULT '', " +
                        "`isVerified` INTEGER NOT NULL DEFAULT 0, " +
                        "`userId` TEXT NOT NULL DEFAULT '', " +
                        "`bubbleStyle` TEXT NOT NULL DEFAULT '')"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_post_comments_postId_createdAt` " +
                        "ON `post_comments` (`postId`, `createdAt`)"
                )
            }
        }

        val MIGRATION_35_36 = object : Migration(35, 36) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE update_posts ADD COLUMN mediaProvider TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN providerFileId TEXT")
                db.execSQL("ALTER TABLE update_posts ADD COLUMN providerFileIdsCsv TEXT")
            }
        }

        val MIGRATION_36_37 = object : Migration(36, 37) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN isViewOnce INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN viewOnceOpenedAt TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN viewOnceOpenedBy TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN isScheduled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN scheduledFor TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN scheduledSentAt TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN providerFileIdsCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_37_38 = object : Migration(37, 38) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN expiresAt TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN keptAt TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN keptBy TEXT")
            }
        }

        fun getInstance(context: Context): MegaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MegaDatabase::class.java,
                    "megachat_go.db"
                )
                    .addMigrations(
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21,
                        MIGRATION_21_22,
                        MIGRATION_22_23,
                        MIGRATION_23_24,
                        MIGRATION_24_25,
                        MIGRATION_25_26,
                        MIGRATION_26_27,
                        MIGRATION_27_28,
                        MIGRATION_28_29,
                        MIGRATION_29_30,
                        MIGRATION_30_31,
                        MIGRATION_31_32,
                        MIGRATION_32_33,
                        MIGRATION_33_34,
                        MIGRATION_35_36,
                        MIGRATION_36_37,
                        MIGRATION_37_38
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
