package com.example.emailmanager.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.emailmanager.domain.model.EmailMessage

/** Stores the bounded message window and app-owned follow-up state locally for up to 30 days. */
class EmailCacheStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE $TABLE_MESSAGES (
                account_id TEXT NOT NULL,
                message_id TEXT NOT NULL,
                sender_name TEXT NOT NULL,
                sender_address TEXT NOT NULL,
                subject TEXT NOT NULL,
                snippet TEXT NOT NULL,
                body_text TEXT NOT NULL,
                received_at TEXT NOT NULL,
                is_unread INTEGER NOT NULL,
                is_follow_up INTEGER NOT NULL DEFAULT 0,
                cached_at INTEGER NOT NULL,
                PRIMARY KEY (account_id, message_id)
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE $TABLE_SYNC (
                account_id TEXT PRIMARY KEY NOT NULL,
                last_successful_sync INTEGER NOT NULL
            )""".trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_MESSAGES ADD COLUMN is_follow_up INTEGER NOT NULL DEFAULT 0")
            db.execSQL("CREATE TABLE $TABLE_SYNC (account_id TEXT PRIMARY KEY NOT NULL, last_successful_sync INTEGER NOT NULL)")
        }
    }

    @Synchronized
    fun getMessages(accountId: String): List<EmailMessage> {
        val db = readableDatabase
        purgeExpired(db)
        val result = mutableListOf<EmailMessage>()
        db.query(
            TABLE_MESSAGES,
            MESSAGE_COLUMNS,
            "account_id = ?",
            arrayOf(accountId),
            null,
            null,
            "cached_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += EmailMessage(
                    accountId = cursor.getString(0),
                    id = cursor.getString(1),
                    senderName = cursor.getString(2),
                    senderAddress = cursor.getString(3),
                    subject = cursor.getString(4),
                    snippet = cursor.getString(5),
                    bodyText = cursor.getString(6),
                    receivedAt = cursor.getString(7),
                    isUnread = cursor.getInt(8) != 0,
                    isFollowUp = cursor.getInt(9) != 0
                )
            }
        }
        return result
    }

    @Synchronized
    fun replaceMessages(accountId: String, messages: List<EmailMessage>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val followUps = mutableSetOf<String>()
            db.query(
                TABLE_MESSAGES,
                arrayOf("message_id"),
                "account_id = ? AND is_follow_up = 1",
                arrayOf(accountId),
                null,
                null,
                null
            ).use { cursor ->
                while (cursor.moveToNext()) followUps += cursor.getString(0)
            }
            db.delete(TABLE_MESSAGES, "account_id = ?", arrayOf(accountId))
            val now = System.currentTimeMillis()
            messages.filter { it.accountId == accountId }.forEach { message ->
                val values = ContentValues().apply {
                    put("account_id", message.accountId)
                    put("message_id", message.id)
                    put("sender_name", message.senderName)
                    put("sender_address", message.senderAddress)
                    put("subject", message.subject)
                    put("snippet", message.snippet)
                    put("body_text", message.bodyText)
                    put("received_at", message.receivedAt)
                    put("is_unread", if (message.isUnread) 1 else 0)
                    put("is_follow_up", if (message.isFollowUp || message.id in followUps) 1 else 0)
                    put("cached_at", now)
                }
                db.insertWithOnConflict(TABLE_MESSAGES, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun markSyncSucceeded(accountId: String, timestamp: Long = System.currentTimeMillis()) {
        val values = ContentValues().apply {
            put("account_id", accountId)
            put("last_successful_sync", timestamp)
        }
        writableDatabase.insertWithOnConflict(TABLE_SYNC, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized
    fun setFollowUp(accountId: String, messageId: String, isFollowUp: Boolean): Boolean {
        val values = ContentValues().apply { put("is_follow_up", if (isFollowUp) 1 else 0) }
        return writableDatabase.update(
            TABLE_MESSAGES,
            values,
            "account_id = ? AND message_id = ?",
            arrayOf(accountId, messageId)
        ) == 1
    }

    @Synchronized
    fun clearAccount(accountId: String) {
        writableDatabase.delete(TABLE_MESSAGES, "account_id = ?", arrayOf(accountId))
        writableDatabase.delete(TABLE_SYNC, "account_id = ?", arrayOf(accountId))
    }

    @Synchronized
    fun clearAll() {
        writableDatabase.delete(TABLE_MESSAGES, null, null)
        writableDatabase.delete(TABLE_SYNC, null, null)
    }

    @Synchronized
    fun lastSuccessfulSync(accountId: String): Long? {
        val db = readableDatabase
        purgeExpired(db)
        db.rawQuery(
            "SELECT last_successful_sync FROM $TABLE_SYNC WHERE account_id = ?",
            arrayOf(accountId)
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getLong(0) else null
        }
    }

    private fun purgeExpired(db: SQLiteDatabase) {
        db.delete(
            TABLE_MESSAGES,
            "cached_at < ?",
            arrayOf((System.currentTimeMillis() - CACHE_RETENTION_MS).toString())
        )
    }

    companion object {
        private const val DATABASE_NAME = "email_cache.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_MESSAGES = "cached_messages"
        private const val TABLE_SYNC = "sync_metadata"
        private const val CACHE_RETENTION_MS = 30L * 24 * 60 * 60 * 1000
        private val MESSAGE_COLUMNS = arrayOf(
            "account_id", "message_id", "sender_name", "sender_address", "subject",
            "snippet", "body_text", "received_at", "is_unread", "is_follow_up"
        )
    }
}
