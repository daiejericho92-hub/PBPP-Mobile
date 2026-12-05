package com.pbpp.mobile.data

import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

data class BackupResult(
    val success: Boolean,
    val message: String
)

class PBPPBackupManager(context: Context) {

    private val appContext = context.applicationContext
    private val databaseName = "pbpp_local.db"

    @Synchronized
    fun exportBackup(destination: Uri): BackupResult {
        return try {
            val databaseFile = appContext.getDatabasePath(databaseName)

            if (!databaseFile.exists()) {
                return BackupResult(false, "Local database does not exist.")
            }

            val helper = PBPPDatabase(appContext)
            helper.writableDatabase
            helper.close()

            appContext.contentResolver.openOutputStream(destination, "w").use { output ->
                if (output == null) {
                    throw IOException("Unable to open backup destination.")
                }

                FileInputStream(databaseFile).use { input ->
                    input.copyTo(output)
                }
            }

            BackupResult(true, "Database backup exported successfully.")
        } catch (error: Exception) {
            BackupResult(
                false,
                "Backup failed: ${error.message ?: "Unknown error"}"
            )
        }
    }

    @Synchronized
    fun restoreBackup(source: Uri): BackupResult {
        val databaseFile = appContext.getDatabasePath(databaseName)
        val databaseDirectory = databaseFile.parentFile
            ?: return BackupResult(false, "Database directory is unavailable.")

        val temporaryFile = File(databaseDirectory, "pbpp_restore_temp.db")
        val rollbackFile = File(databaseDirectory, "pbpp_restore_rollback.db")
        val walFile = File(databaseDirectory, "$databaseName-wal")
        val shmFile = File(databaseDirectory, "$databaseName-shm")

        var replacementStarted = false

        return try {
            if (!databaseDirectory.exists()) {
                databaseDirectory.mkdirs()
            }

            val helper = PBPPDatabase(appContext)
            helper.writableDatabase
            helper.close()

            temporaryFile.delete()
            rollbackFile.delete()

            appContext.contentResolver.openInputStream(source).use { input ->
                if (input == null) {
                    throw IOException("Unable to read selected backup.")
                }

                FileOutputStream(temporaryFile).use { output ->
                    input.copyTo(output)
                }
            }

            validateBackup(temporaryFile)

            if (databaseFile.exists()) {
                databaseFile.copyTo(rollbackFile, overwrite = true)
            }

            walFile.delete()
            shmFile.delete()

            replacementStarted = true
            temporaryFile.copyTo(databaseFile, overwrite = true)

            val restoredHelper = PBPPDatabase(appContext)
            try {
                restoredHelper.writableDatabase
            } finally {
                restoredHelper.close()
            }

            rollbackFile.delete()
            temporaryFile.delete()

            BackupResult(true, "Backup restored and validated successfully.")
        } catch (error: Exception) {
            var rollbackSucceeded = true

            if (replacementStarted) {
                try {
                    if (rollbackFile.exists()) {
                        rollbackFile.copyTo(databaseFile, overwrite = true)
                    } else {
                        databaseFile.delete()
                    }

                    walFile.delete()
                    shmFile.delete()

                    val rollbackHelper = PBPPDatabase(appContext)
                    try {
                        rollbackHelper.writableDatabase
                    } finally {
                        rollbackHelper.close()
                    }
                } catch (_: Exception) {
                    rollbackSucceeded = false
                }
            }

            temporaryFile.delete()
            rollbackFile.delete()

            val message = if (rollbackSucceeded) {
                "Restore failed. Previous database was preserved: ${error.message}"
            } else {
                "Restore failed and automatic rollback needs attention. Do not continue using the app until recovery is checked."
            }

            BackupResult(false, message)
        }
    }

    private fun validateBackup(file: File) {
        if (!file.exists() || file.length() <= 0L) {
            throw IOException("Backup file is empty or missing.")
        }

        val db = SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )

        try {
            val integrityOk = db.rawQuery(
                "PRAGMA integrity_check",
                null
            ).use { cursor ->
                cursor.moveToFirst() && cursor.getString(0) == "ok"
            }

            if (!integrityOk) {
                throw IOException("Backup failed SQLite integrity validation.")
            }

            val requiredTables = setOf(
                "app_settings",
                "sync_queue",
                "currencies",
                "employment_profiles",
                "payroll_records",
                "payroll_archive",
                "expenses",
                "funds",
                "fund_transactions",
                "audit_log"
            )

            val actualTables = mutableSetOf<String>()

            db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table'",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    actualTables.add(cursor.getString(0))
                }
            }

            val missingTables = requiredTables - actualTables

            if (missingTables.isNotEmpty()) {
                throw IOException(
                    "Backup is missing required tables: ${missingTables.joinToString()}"
                )
            }

            val version = db.version

            if (version != 2) {
                throw IOException("Unsupported database version: $version")
            }
        } finally {
            db.close()
        }
    }
}
