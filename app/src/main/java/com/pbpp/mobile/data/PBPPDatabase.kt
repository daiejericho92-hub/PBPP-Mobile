package com.pbpp.mobile.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PBPPDatabase(context: Context) :
    SQLiteOpenHelper(context, "pbpp_local.db", null, 2) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        createFinancialSchema(db)
        insertDefaultCurrency(db)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 2) {
            createFinancialSchema(db)
            insertDefaultCurrency(db)
        }
    }

    private fun insertDefaultCurrency(db: SQLiteDatabase) {
        db.execSQL("""
            INSERT OR IGNORE INTO app_settings
                (setting_key, setting_value)
            VALUES ('primary_currency', 'PHP')
        """.trimIndent())

        db.execSQL("""
            INSERT OR IGNORE INTO currencies
                (code, symbol, decimal_precision, display_format, is_active)
            VALUES ('PHP', '₱', 2, 'SYMBOL_BEFORE', 1)
        """.trimIndent())
    }

    private fun createFinancialSchema(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS app_settings (
                setting_key TEXT PRIMARY KEY,
                setting_value TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS sync_queue (
                id TEXT PRIMARY KEY,
                entity_type TEXT NOT NULL,
                operation TEXT NOT NULL,
                payload_json TEXT NOT NULL,
                created_at TEXT NOT NULL,
                sync_status TEXT NOT NULL DEFAULT 'PENDING'
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS currencies (
                code TEXT PRIMARY KEY,
                symbol TEXT NOT NULL,
                decimal_precision INTEGER NOT NULL DEFAULT 2,
                display_format TEXT NOT NULL DEFAULT 'SYMBOL_BEFORE',
                is_active INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS employment_profiles (
                id TEXT PRIMARY KEY,
                employer_name TEXT NOT NULL,
                job_title TEXT,
                work_location TEXT,
                employment_status TEXT NOT NULL DEFAULT 'ACTIVE',
                start_date TEXT,
                end_date TEXT,
                basic_salary TEXT NOT NULL DEFAULT '0',
                salary_type TEXT,
                payroll_frequency TEXT,
                cutoff_schedule TEXT,
                payday_schedule TEXT,
                primary_currency TEXT NOT NULL DEFAULT 'PHP',
                allowances_json TEXT,
                benefits_json TEXT,
                notes TEXT,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                FOREIGN KEY(primary_currency) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS relocation_costs (
                id TEXT PRIMARY KEY,
                employment_id TEXT,
                cost_name TEXT NOT NULL,
                category TEXT,
                estimated_amount TEXT NOT NULL DEFAULT '0',
                actual_amount TEXT,
                currency_code TEXT NOT NULL DEFAULT 'PHP',
                due_date TEXT,
                paid_date TEXT,
                payment_status TEXT NOT NULL DEFAULT 'UNPAID',
                notes TEXT,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                FOREIGN KEY(employment_id) REFERENCES employment_profiles(id),
                FOREIGN KEY(currency_code) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS payroll_records (
                id TEXT PRIMARY KEY,
                employment_id TEXT NOT NULL,
                period_start TEXT NOT NULL,
                period_end TEXT NOT NULL,
                cutoff_number TEXT,
                payday TEXT,
                currency_code TEXT NOT NULL DEFAULT 'PHP',
                earnings_json TEXT NOT NULL DEFAULT '{}',
                deductions_json TEXT NOT NULL DEFAULT '{}',
                gross_pay TEXT NOT NULL DEFAULT '0',
                total_deductions TEXT NOT NULL DEFAULT '0',
                net_pay TEXT NOT NULL DEFAULT '0',
                bonus_amount TEXT NOT NULL DEFAULT '0',
                final_take_home TEXT NOT NULL DEFAULT '0',
                record_status TEXT NOT NULL DEFAULT 'DRAFT',
                verified_at TEXT,
                finalized_at TEXT,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                FOREIGN KEY(employment_id) REFERENCES employment_profiles(id),
                FOREIGN KEY(currency_code) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS payroll_archive (
                id TEXT PRIMARY KEY,
                original_payroll_id TEXT NOT NULL,
                employment_id TEXT NOT NULL,
                snapshot_json TEXT NOT NULL,
                snapshot_hash TEXT NOT NULL,
                currency_code TEXT NOT NULL,
                finalized_at TEXT NOT NULL,
                archived_at TEXT NOT NULL,
                correction_reference TEXT,
                FOREIGN KEY(employment_id) REFERENCES employment_profiles(id)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS bonuses (
                id TEXT PRIMARY KEY,
                employment_id TEXT,
                payroll_id TEXT,
                bonus_name TEXT NOT NULL,
                bonus_type TEXT,
                bonus_date TEXT,
                expected_amount TEXT NOT NULL DEFAULT '0',
                actual_amount TEXT,
                currency_code TEXT NOT NULL DEFAULT 'PHP',
                bonus_status TEXT NOT NULL DEFAULT 'EXPECTED',
                notes TEXT,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                FOREIGN KEY(employment_id) REFERENCES employment_profiles(id),
                FOREIGN KEY(payroll_id) REFERENCES payroll_records(id),
                FOREIGN KEY(currency_code) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS budget_categories (
                id TEXT PRIMARY KEY,
                category_name TEXT NOT NULL UNIQUE,
                category_type TEXT NOT NULL DEFAULT 'EXPENSE',
                is_active INTEGER NOT NULL DEFAULT 1,
                created_at TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS budget_allocations (
                id TEXT PRIMARY KEY,
                employment_id TEXT,
                category_id TEXT NOT NULL,
                allocation_period TEXT NOT NULL,
                allocation_type TEXT NOT NULL,
                allocation_value TEXT NOT NULL,
                currency_code TEXT NOT NULL DEFAULT 'PHP',
                priority INTEGER NOT NULL DEFAULT 0,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                FOREIGN KEY(employment_id) REFERENCES employment_profiles(id),
                FOREIGN KEY(category_id) REFERENCES budget_categories(id),
                FOREIGN KEY(currency_code) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS recurring_obligations (
                id TEXT PRIMARY KEY,
                obligation_name TEXT NOT NULL,
                category_id TEXT,
                amount TEXT NOT NULL DEFAULT '0',
                currency_code TEXT NOT NULL DEFAULT 'PHP',
                frequency TEXT NOT NULL,
                due_date TEXT,
                start_date TEXT,
                end_date TEXT,
                payment_method TEXT,
                employment_id TEXT,
                reminder_enabled INTEGER NOT NULL DEFAULT 1,
                obligation_status TEXT NOT NULL DEFAULT 'ACTIVE',
                notes TEXT,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                FOREIGN KEY(category_id) REFERENCES budget_categories(id),
                FOREIGN KEY(employment_id) REFERENCES employment_profiles(id),
                FOREIGN KEY(currency_code) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS funds (
                id TEXT PRIMARY KEY,
                fund_name TEXT NOT NULL,
                currency_code TEXT NOT NULL DEFAULT 'PHP',
                opening_balance TEXT NOT NULL DEFAULT '0',
                fund_status TEXT NOT NULL DEFAULT 'ACTIVE',
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                FOREIGN KEY(currency_code) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS fund_transactions (
                id TEXT PRIMARY KEY,
                fund_id TEXT NOT NULL,
                transaction_type TEXT NOT NULL,
                amount TEXT NOT NULL,
                currency_code TEXT NOT NULL DEFAULT 'PHP',
                transaction_date TEXT NOT NULL,
                related_fund_transaction_id TEXT,
                related_payroll_id TEXT,
                category_id TEXT,
                notes TEXT,
                created_at TEXT NOT NULL,
                FOREIGN KEY(fund_id) REFERENCES funds(id),
                FOREIGN KEY(related_fund_transaction_id)
                    REFERENCES fund_transactions(id),
                FOREIGN KEY(related_payroll_id) REFERENCES payroll_records(id),
                FOREIGN KEY(category_id) REFERENCES budget_categories(id),
                FOREIGN KEY(currency_code) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS expenses (
                id TEXT PRIMARY KEY,
                expense_date TEXT NOT NULL,
                description TEXT NOT NULL,
                category_id TEXT,
                amount TEXT NOT NULL,
                currency_code TEXT NOT NULL DEFAULT 'PHP',
                payment_method TEXT,
                fund_id TEXT,
                obligation_id TEXT,
                receipt_uri TEXT,
                notes TEXT,
                record_status TEXT NOT NULL DEFAULT 'ACTIVE',
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                FOREIGN KEY(category_id) REFERENCES budget_categories(id),
                FOREIGN KEY(fund_id) REFERENCES funds(id),
                FOREIGN KEY(obligation_id) REFERENCES recurring_obligations(id),
                FOREIGN KEY(currency_code) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS exchange_rates (
                id TEXT PRIMARY KEY,
                base_currency TEXT NOT NULL,
                target_currency TEXT NOT NULL,
                exchange_rate TEXT NOT NULL,
                rate_date TEXT NOT NULL,
                source TEXT,
                created_at TEXT NOT NULL,
                FOREIGN KEY(base_currency) REFERENCES currencies(code),
                FOREIGN KEY(target_currency) REFERENCES currencies(code)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS audit_log (
                id TEXT PRIMARY KEY,
                entity_type TEXT NOT NULL,
                entity_id TEXT NOT NULL,
                action TEXT NOT NULL,
                old_value_json TEXT,
                new_value_json TEXT,
                actor TEXT NOT NULL DEFAULT 'USER',
                occurred_at TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_payroll_employment
            ON payroll_records(employment_id, period_start)
        """.trimIndent())

        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_expenses_date
            ON expenses(expense_date)
        """.trimIndent())

        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_fund_transactions_fund
            ON fund_transactions(fund_id, transaction_date)
        """.trimIndent())

        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_sync_queue_status
            ON sync_queue(sync_status, created_at)
        """.trimIndent())

        db.execSQL("""
            CREATE TRIGGER IF NOT EXISTS payroll_archive_no_update
            BEFORE UPDATE ON payroll_archive
            BEGIN
                SELECT RAISE(ABORT, 'Payroll archive snapshots are append-only');
            END
        """.trimIndent())

        db.execSQL("""
            CREATE TRIGGER IF NOT EXISTS payroll_archive_no_delete
            BEFORE DELETE ON payroll_archive
            BEGIN
                SELECT RAISE(ABORT, 'Payroll archive snapshots are append-only');
            END
        """.trimIndent())
    }
}
