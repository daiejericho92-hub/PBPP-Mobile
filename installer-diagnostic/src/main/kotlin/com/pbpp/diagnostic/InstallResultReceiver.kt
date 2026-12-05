package com.pbpp.diagnostic

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

class InstallResultReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_INSTALL_RESULT =
            "com.pbpp.installerdiagnostic.INSTALL_RESULT"
        private const val PREFS = "diagnostic_results"
        private const val RESULT_KEY = "last_result"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirmation = getConfirmationIntent(intent)
            if (confirmation != null) {
                confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(confirmation)
            }
            return
        }

        val message = intent.getStringExtra(
            PackageInstaller.EXTRA_STATUS_MESSAGE
        ) ?: "(Walang ibinigay na karagdagang message.)"

        val statusName = when (status) {
            PackageInstaller.STATUS_SUCCESS -> "SUCCESS"
            PackageInstaller.STATUS_FAILURE -> "FAILURE"
            PackageInstaller.STATUS_FAILURE_ABORTED -> "FAILURE_ABORTED"
            PackageInstaller.STATUS_FAILURE_BLOCKED -> "FAILURE_BLOCKED"
            PackageInstaller.STATUS_FAILURE_CONFLICT -> "FAILURE_CONFLICT"
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "FAILURE_INCOMPATIBLE"
            PackageInstaller.STATUS_FAILURE_INVALID -> "FAILURE_INVALID"
            PackageInstaller.STATUS_FAILURE_STORAGE -> "FAILURE_STORAGE"
            PackageInstaller.STATUS_FAILURE_TIMEOUT -> "FAILURE_TIMEOUT"
            else -> "UNKNOWN_STATUS"
        }

        val result = buildString {
            appendLine("PBPP ANDROID INSTALLER RESULT")
            appendLine("============================")
            appendLine("Status code: $status")
            appendLine("Status name: $statusName")
            appendLine("Android message: $message")
            appendLine()
            appendLine(
                if (status == PackageInstaller.STATUS_SUCCESS)
                    "Installation reported successful."
                else
                    "Installation did not complete successfully."
            )
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(RESULT_KEY, result)
            .apply()
    }

    @Suppress("DEPRECATION")
    private fun getConfirmationIntent(intent: Intent): Intent? {
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_INTENT) as? Intent
        }
    }
}
