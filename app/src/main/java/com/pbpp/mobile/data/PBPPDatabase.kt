package com.pbpp.mobile.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PBPPDatabase(context: Context) :
    SQLiteOpenHelper(context, "pbpp_local.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE app_settings (
                setting_key TEXT PRIMARY KEY,
                setting_value TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE sync_queue (
                id TEXT PRIMARY KEY,
                entity_type TEXT NOT NULL,
                operation TEXT NOT NULL,
                payload_json TEXT NOT NULL,
                created_at TEXT NOT NULL,
                sync_status TEXT NOT NULL DEFAULT 'PENDING'
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO app_settings (setting_key, setting_value)
            VALUES ('primary_currency', 'PHP')
        """.trimIndent())
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // Future migrations will preserve existing user data.
    }
}
