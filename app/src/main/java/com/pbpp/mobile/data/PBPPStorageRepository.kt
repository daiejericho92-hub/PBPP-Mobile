package com.pbpp.mobile.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Base64
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

data class StorageTestResult(
    val success: Boolean,
    val message: String
)

data class SyncQueueItem(
    val id: String,
    val entityType: String,
    val operation: String,
    val payloadJson: String,
    val createdAt: String
)

class PBPPStorageRepository(context: Context) {
    private val appContext = context.applicationContext
    private val helper = PBPPDatabase(appContext)

    private val allowedTables = setOf(
        "app_settings",
        "sync_queue",
        "currencies",
        "employment_profiles",
        "relocation_costs",
        "payroll_records",
        "payroll_archive",
        "bonuses",
        "budget_categories",
        "budget_allocations",
        "recurring_obligations",
        "funds",
        "fund_transactions",
        "expenses",
        "exchange_rates",
        "audit_log"
    )

    private fun nowUtc(): String = Instant.now().toString()

    private fun validateTable(table: String) {
        require(table in allowedTables) {
            "Unsupported database table: $table"
        }
        require(table != "sync_queue") {
            "The sync queue is an internal system table."
        }
    }

    private fun keyColumn(table: String): String {
        return when (table) {
            "app_settings" -> "setting_key"
            "currencies" -> "code"
            else -> "id"
        }
    }

    private fun validateColumns(
        db: SQLiteDatabase,
        table: String,
        values: ContentValues
    ) {
        val existingColumns = mutableSetOf<String>()

        db.rawQuery("PRAGMA table_info(`$table`)", null).use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                existingColumns.add(cursor.getString(nameIndex))
            }
        }

        require(existingColumns.isNotEmpty()) {
            "Database table does not exist: $table"
        }

        val invalidColumns = values.keySet().filter {
            it !in existingColumns
        }

        require(invalidColumns.isEmpty()) {
            "Invalid columns: ${invalidColumns.joinToString()}"
        }
    }

    private fun cursorRowToJson(cursor: Cursor): JSONObject {
        val json = JSONObject()

        for (index in cursor.columnNames.indices) {
            val name = cursor.getColumnName(index)

            val value: Any = when (cursor.getType(index)) {
                Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index)
                Cursor.FIELD_TYPE_BLOB -> Base64.encodeToString(
                    cursor.getBlob(index),
                    Base64.NO_WRAP
                )
                else -> cursor.getString(index)
            }

            json.put(name, value)
        }

        return json
    }

    private fun readRecordJson(
        db: SQLiteDatabase,
        table: String,
        recordId: String
    ): JSONObject? {
        db.query(
            table,
            null,
            "${keyColumn(table)} = ?",
            arrayOf(recordId),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            return if (cursor.moveToFirst()) {
                cursorRowToJson(cursor)
            } else {
                null
            }
        }
    }

    private fun enqueueSync(
        db: SQLiteDatabase,
        table: String,
        operation: String,
        recordId: String,
        recordData: JSONObject
    ) {
        // Keep all app settings local until a reviewed cloud-sync
        // allowlist is implemented. This prevents accidental exposure
        // of credentials or other private configuration values.
        if (table == "app_settings") {
            return
        }

        val createdAt = nowUtc()

        val payload = JSONObject().apply {
            put("schema_version", 1)
            put("entity_type", table)
            put("operation", operation)
            put("record_id", recordId)
            put("data", recordData)
            put("created_at", createdAt)
        }

        val queueValues = ContentValues().apply {
            put("id", UUID.randomUUID().toString())
            put("entity_type", table)
            put("operation", operation)
            put("payload_json", payload.toString())
            put("created_at", createdAt)
            put("sync_status", "PENDING")
        }

        db.insertOrThrow("sync_queue", null, queueValues)
    }

    @Synchronized
    fun insertRecord(
        table: String,
        values: ContentValues
    ): Long {
        validateTable(table)

        require(table != "payroll_archive" || values.containsKey("id")) {
            "Payroll archive insert requires a record ID."
        }

        val db = helper.writableDatabase
        validateColumns(db, table, values)

        val key = keyColumn(table)
        val recordId = values.get(key)?.toString()
            ?: throw IllegalArgumentException("Missing record key: $key")

        db.beginTransaction()
        try {
            val rowId = db.insertOrThrow(table, null, values)
            val savedRecord = readRecordJson(db, table, recordId)
                ?: throw IllegalStateException("Inserted record could not be read.")

            enqueueSync(db, table, "INSERT", recordId, savedRecord)
            db.setTransactionSuccessful()
            return rowId
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun updateRecord(
        table: String,
        recordId: String,
        values: ContentValues
    ): Int {
        validateTable(table)

        require(table != "payroll_archive") {
            "Payroll archive records cannot be modified."
        }

        val db = helper.writableDatabase
        validateColumns(db, table, values)

        require(keyColumn(table) !in values.keySet()) {
            "Record key cannot be changed."
        }

        db.beginTransaction()
        try {
            val affected = db.update(
                table,
                values,
                "${keyColumn(table)} = ?",
                arrayOf(recordId)
            )

            if (affected > 0) {
                val updatedRecord = readRecordJson(db, table, recordId)
                    ?: throw IllegalStateException("Updated record could not be read.")

                enqueueSync(db, table, "UPDATE", recordId, updatedRecord)
            }

            db.setTransactionSuccessful()
            return affected
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun deleteRecord(
        table: String,
        recordId: String
    ): Int {
        validateTable(table)

        require(table != "payroll_archive") {
            "Payroll archive records cannot be deleted."
        }

        val db = helper.writableDatabase

        db.beginTransaction()
        try {
            val existingRecord = readRecordJson(db, table, recordId)

            if (existingRecord == null) {
                db.setTransactionSuccessful()
                return 0
            }

            val deleted = db.delete(
                table,
                "${keyColumn(table)} = ?",
                arrayOf(recordId)
            )

            if (deleted > 0) {
                enqueueSync(
                    db,
                    table,
                    "DELETE",
                    recordId,
                    existingRecord
                )
            }

            db.setTransactionSuccessful()
            return deleted
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun readRecords(
        table: String,
        recordId: String? = null
    ): List<Map<String, String?>> {
        validateTable(table)

        val db = helper.readableDatabase
        val key = keyColumn(table)

        val selection = if (recordId != null) "$key = ?" else null
        val selectionArgs = if (recordId != null) {
            arrayOf(recordId)
        } else {
            null
        }

        val records = mutableListOf<Map<String, String?>>()

        db.query(
            table,
            null,
            selection,
            selectionArgs,
            null,
            null,
            null,
            "500"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val record = mutableMapOf<String, String?>()

                for (index in cursor.columnNames.indices) {
                    val column = cursor.getColumnName(index)
                    record[column] = if (cursor.isNull(index)) {
                        null
                    } else {
                        cursor.getString(index)
                    }
                }

                records.add(record)
            }
        }

        return records
    }

    @Synchronized
    fun getPendingSyncItems(limit: Int = 50): List<SyncQueueItem> {
        require(limit in 1..500) {
            "Sync batch limit must be between 1 and 500."
        }

        val items = mutableListOf<SyncQueueItem>()

        helper.readableDatabase.query(
            "sync_queue",
            arrayOf(
                "id",
                "entity_type",
                "operation",
                "payload_json",
                "created_at"
            ),
            "sync_status = ?",
            arrayOf("PENDING"),
            null,
            null,
            "created_at ASC",
            limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                items.add(
                    SyncQueueItem(
                        id = cursor.getString(0),
                        entityType = cursor.getString(1),
                        operation = cursor.getString(2),
                        payloadJson = cursor.getString(3),
                        createdAt = cursor.getString(4)
                    )
                )
            }
        }

        return items
    }

    @Synchronized
    fun claimPendingSyncItems(limit: Int = 50): List<SyncQueueItem> {
        require(limit in 1..500) {
            "Sync batch limit must be between 1 and 500."
        }

        val db = helper.writableDatabase
        val claimed = mutableListOf<SyncQueueItem>()

        db.beginTransaction()
        try {
            val pending = getPendingSyncItems(limit)

            for (item in pending) {
                val values = ContentValues().apply {
                    put("sync_status", "IN_PROGRESS")
                }

                val updated = db.update(
                    "sync_queue",
                    values,
                    "id = ? AND sync_status = ?",
                    arrayOf(item.id, "PENDING")
                )

                if (updated == 1) {
                    claimed.add(item)
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        return claimed
    }

    @Synchronized
    fun markSyncCompleted(queueId: String): Boolean {
        val values = ContentValues().apply {
            put("sync_status", "SYNCED")
        }

        return helper.writableDatabase.update(
            "sync_queue",
            values,
            "id = ? AND sync_status = ?",
            arrayOf(queueId, "IN_PROGRESS")
        ) == 1
    }

    @Synchronized
    fun markSyncFailed(queueId: String): Boolean {
        val values = ContentValues().apply {
            put("sync_status", "FAILED")
        }

        return helper.writableDatabase.update(
            "sync_queue",
            values,
            "id = ? AND sync_status = ?",
            arrayOf(queueId, "IN_PROGRESS")
        ) == 1
    }

    @Synchronized
    fun retryFailedSyncItems(): Int {
        val values = ContentValues().apply {
            put("sync_status", "PENDING")
        }

        return helper.writableDatabase.update(
            "sync_queue",
            values,
            "sync_status = ?",
            arrayOf("FAILED")
        )
    }

    @Synchronized
    fun recoverInterruptedSyncItems(): Int {
        val values = ContentValues().apply {
            put("sync_status", "PENDING")
        }

        return helper.writableDatabase.update(
            "sync_queue",
            values,
            "sync_status = ?",
            arrayOf("IN_PROGRESS")
        )
    }

    @Synchronized
    fun saveSetting(key: String, value: String) {
        val db = helper.writableDatabase

        db.beginTransaction()
        try {
            val existing = readRecordJson(db, "app_settings", key)

            val values = ContentValues().apply {
                put("setting_key", key)
                put("setting_value", value)
            }

            db.insertWithOnConflict(
                "app_settings",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )

            val saved = readRecordJson(db, "app_settings", key)
                ?: throw IllegalStateException("Saved setting could not be read.")

            enqueueSync(
                db,
                "app_settings",
                if (existing == null) "INSERT" else "UPDATE",
                key,
                saved
            )

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun getSetting(key: String): String? {
        helper.readableDatabase.query(
            "app_settings",
            arrayOf("setting_value"),
            "setting_key = ?",
            arrayOf(key),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) {
                cursor.getString(0)
            } else {
                null
            }
        }
    }

    @Synchronized
    fun runPersistenceSelfTest(): StorageTestResult {
        val testKey = "__milestone1_test_${UUID.randomUUID()}"
        val testValue = "PBPP_STORAGE_OK"

        try {
            val firstHelper = PBPPDatabase(appContext)
            try {
                val values = ContentValues().apply {
                    put("setting_key", testKey)
                    put("setting_value", testValue)
                }

                firstHelper.writableDatabase.insertOrThrow(
                    "app_settings",
                    null,
                    values
                )
            } finally {
                firstHelper.close()
            }

            val secondHelper = PBPPDatabase(appContext)
            try {
                val persisted = secondHelper.readableDatabase.query(
                    "app_settings",
                    arrayOf("setting_value"),
                    "setting_key = ?",
                    arrayOf(testKey),
                    null,
                    null,
                    null
                ).use { cursor ->
                    cursor.moveToFirst() && cursor.getString(0) == testValue
                }

                secondHelper.writableDatabase.delete(
                    "app_settings",
                    "setting_key = ?",
                    arrayOf(testKey)
                )

                if (!persisted) {
                    return StorageTestResult(
                        false,
                        "Persistence test failed: saved data was not recovered."
                    )
                }

                val integrity = secondHelper.readableDatabase
                    .rawQuery("PRAGMA integrity_check", null)
                    .use {
                        it.moveToFirst() && it.getString(0) == "ok"
                    }

                if (!integrity) {
                    return StorageTestResult(
                        false,
                        "Persistence passed, but database integrity check failed."
                    )
                }

                return StorageTestResult(
                    true,
                    "SQLite persistence and database integrity checks passed."
                )
            } finally {
                secondHelper.close()
            }
        } catch (error: Exception) {
            return StorageTestResult(
                false,
                "Storage test failed: ${error.message ?: "Unknown error"}"
            )
        }
    }

    fun close() {
        helper.close()
    }
}
