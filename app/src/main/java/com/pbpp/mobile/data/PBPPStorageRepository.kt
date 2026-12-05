package com.pbpp.mobile.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.util.UUID

data class StorageTestResult(
    val success: Boolean,
    val message: String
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

    private fun validateTable(table: String) {
        require(table in allowedTables) {
            "Unsupported database table: $table"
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

    @Synchronized
    fun insertRecord(
        table: String,
        values: ContentValues
    ): Long {
        validateTable(table)
        val db = helper.writableDatabase
        validateColumns(db, table, values)

        return db.insertOrThrow(table, null, values)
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

        return db.update(
            table,
            values,
            "${keyColumn(table)} = ?",
            arrayOf(recordId)
        )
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

        return helper.writableDatabase.delete(
            table,
            "${keyColumn(table)} = ?",
            arrayOf(recordId)
        )
    }

    @Synchronized
    fun readRecords(
        table: String,
        recordId: String? = null
    ): List<Map<String, String?>> {
        validateTable(table)

        val db = helper.readableDatabase
        val key = keyColumn(table)

        val selection = if (recordId != null) {
            "$key = ?"
        } else {
            null
        }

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
    fun saveSetting(key: String, value: String) {
        val values = ContentValues().apply {
            put("setting_key", key)
            put("setting_value", value)
        }

        helper.writableDatabase.insertWithOnConflict(
            "app_settings",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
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
                val cursor = secondHelper.readableDatabase.query(
                    "app_settings",
                    arrayOf("setting_value"),
                    "setting_key = ?",
                    arrayOf(testKey),
                    null,
                    null,
                    null
                )

                val persisted = cursor.use {
                    it.moveToFirst() && it.getString(0) == testValue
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
