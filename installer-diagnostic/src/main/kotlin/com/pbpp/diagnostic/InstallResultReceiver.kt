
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

        private const val EXTRA_LEGACY_STATUS =
            "android.content.pm.extra.LEGACY_STATUS"
        private const val EXTRA_OTHER_PACKAGE =
            "android.content.pm.extra.OTHER_PACKAGE_NAME"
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

        val legacyStatus = intent.getIntExtra(
            EXTRA_LEGACY_STATUS,
            Int.MIN_VALUE
        )

        val otherPackage = intent.getStringExtra(EXTRA_OTHER_PACKAGE)
            ?: "(Wala)"

        val sessionId = intent.getIntExtra(
            PackageInstaller.EXTRA_SESSION_ID,
            -1
        )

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

        val legacyName = when (legacyStatus) {
            Int.MIN_VALUE -> "NOT_PROVIDED"
            1 -> "INSTALL_SUCCEEDED"
            -1 -> "INSTALL_FAILED_ALREADY_EXISTS"
            -2 -> "INSTALL_FAILED_INVALID_APK"
            -3 -> "INSTALL_FAILED_INVALID_URI"
            -4 -> "INSTALL_FAILED_INSUFFICIENT_STORAGE"
            -5 -> "INSTALL_FAILED_DUPLICATE_PACKAGE"
            -6 -> "INSTALL_FAILED_NO_SHARED_USER"
            -7 -> "INSTALL_FAILED_UPDATE_INCOMPATIBLE"
            -8 -> "INSTALL_FAILED_SHARED_USER_INCOMPATIBLE"
            -9 -> "INSTALL_FAILED_MISSING_SHARED_LIBRARY"
            -10 -> "INSTALL_FAILED_REPLACE_COULDNT_DELETE"
            -11 -> "INSTALL_FAILED_DEXOPT"
            -12 -> "INSTALL_FAILED_OLDER_SDK"
            -13 -> "INSTALL_FAILED_CONFLICTING_PROVIDER"
            -14 -> "INSTALL_FAILED_NEWER_SDK"
            -15 -> "INSTALL_FAILED_TEST_ONLY"
            -16 -> "INSTALL_FAILED_CPU_ABI_INCOMPATIBLE"
            -17 -> "INSTALL_FAILED_MISSING_FEATURE"
            -18 -> "INSTALL_FAILED_CONTAINER_ERROR"
            -19 -> "INSTALL_FAILED_INVALID_INSTALL_LOCATION"
            -20 -> "INSTALL_FAILED_MEDIA_UNAVAILABLE"
            -21 -> "INSTALL_FAILED_VERIFICATION_TIMEOUT"
            -22 -> "INSTALL_FAILED_VERIFICATION_FAILURE"
            -23 -> "INSTALL_FAILED_PACKAGE_CHANGED"
            -24 -> "INSTALL_FAILED_UID_CHANGED"
            -25 -> "INSTALL_FAILED_VERSION_DOWNGRADE"
            -26 -> "INSTALL_FAILED_PERMISSION_MODEL_DOWNGRADE"
            -100 -> "INSTALL_PARSE_FAILED_NOT_APK"
            -101 -> "INSTALL_PARSE_FAILED_BAD_MANIFEST"
            -102 -> "INSTALL_PARSE_FAILED_UNEXPECTED_EXCEPTION"
            -103 -> "INSTALL_PARSE_FAILED_NO_CERTIFICATES"
            -104 -> "INSTALL_PARSE_FAILED_INCONSISTENT_CERTIFICATES"
            -105 -> "INSTALL_PARSE_FAILED_CERTIFICATE_ENCODING"
            -106 -> "INSTALL_PARSE_FAILED_BAD_PACKAGE_NAME"
            -107 -> "INSTALL_PARSE_FAILED_BAD_SHARED_USER_ID"
            -108 -> "INSTALL_PARSE_FAILED_MANIFEST_MALFORMED"
            -109 -> "INSTALL_PARSE_FAILED_MANIFEST_EMPTY"
            else -> "UNKNOWN_LEGACY_STATUS"
        }

        val result = buildString {
            appendLine("PBPP ANDROID INSTALLER RESULT")
            appendLine("============================")
            appendLine("Status code: $status")
            appendLine("Status name: $statusName")
            appendLine("Legacy status code: $legacyStatus")
            appendLine("Legacy status name: $legacyName")
            appendLine("Android message: $message")
            appendLine("Other package: $otherPackage")
            appendLine("Session ID: $sessionId")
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
