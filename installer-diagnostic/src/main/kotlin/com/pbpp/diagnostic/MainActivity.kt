
package com.pbpp.diagnostic

import android.app.Activity
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.security.MessageDigest

class MainActivity : Activity() {

    private lateinit var output: TextView
    private var selectedApk: File? = null
    private var installAllowed = false
    private var currentReport = ""

    companion object {
        private const val PICK_APK = 1001
        private const val PBPP_PACKAGE = "com.pbpp.mobile"
        private const val PREFS = "diagnostic_results"
        private const val RESULT_KEY = "last_result"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 32, 28, 24)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(this).apply {
            text = "PBPP INSTALLER DIAGNOSTIC"
            textSize = 21f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 18)
        }

        val description = TextView(this).apply {
            text = "Diagnostic tool para sa PBPP Mobile APK installation. Hindi nito awtomatikong ina-uninstall o binabago ang existing PBPP app."
            textSize = 14f
            setPadding(0, 0, 0, 20)
        }

        output = TextView(this).apply {
            textSize = 13f
            setTextIsSelectable(true)
            setPadding(14, 16, 14, 16)
            text = "Wala pang napipiling APK.\n\nPumili muna ng PBPP APK para masuri."
        }

        content.addView(title)
        content.addView(description)

        addButton(content, "1. PUMILI NG PBPP APK") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/vnd.android.package-archive"
            }
            startActivityForResult(intent, PICK_APK)
        }

        addButton(content, "2. SURIIN ANG APK") {
            inspectSelectedApk()
        }

        addButton(content, "3. SUBUKAN ANG ANDROID INSTALLER") {
            runInstallerTest()
        }

        addButton(content, "KOPYAHIN ANG DIAGNOSTIC REPORT") {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(
                ClipData.newPlainText("PBPP Diagnostic Report", currentReport)
            )
            output.text = currentReport + "\n\nReport copied."
        }

        content.addView(output)
        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        setContentView(root)

        val previous = getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(RESULT_KEY, null)

        if (!previous.isNullOrBlank()) {
            currentReport = previous
            output.text = previous
        }
    }

    private fun addButton(parent: LinearLayout, label: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }
        parent.addView(
            button,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 10
            }
        )
    }

    @Deprecated("Uses document picker result callback")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != PICK_APK || resultCode != RESULT_OK) return

        val uri = data?.data ?: return

        try {
            val destination = File(cacheDir, "selected-pbpp.apk")
            contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Hindi mabuksan ang napiling file." }
                destination.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            selectedApk = destination
            installAllowed = false
            output.text =
                "Napiling file:\n${destination.name}\n" +
                "Size: ${destination.length()} bytes\n\n" +
                "Pindutin ang SURIIN ANG APK."
        } catch (e: Exception) {
            showReport("APK selection error: ${e.message}")
        }
    }

    private fun sha256(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    private fun certificateHashes(info: PackageInfo): List<String> {
        val signers = info.signingInfo?.apkContentsSigners ?: return emptyList()
        return signers.map { sha256(it.toByteArray()) }.sorted()
    }

    @Suppress("DEPRECATION")
    private fun inspectSelectedApk(): Boolean {
        installAllowed = false
        val file = selectedApk

        if (file == null || !file.exists()) {
            showReport("ERROR: Pumili muna ng APK.")
            return false
        }

        val report = StringBuilder()
        report.appendLine("PBPP INSTALLER DIAGNOSTIC")
        report.appendLine("========================")
        report.appendLine("File: ${file.name}")
        report.appendLine("Size: ${file.length()} bytes")
        report.appendLine()

        val archive = packageManager.getPackageArchiveInfo(
            file.absolutePath,
            PackageManager.GET_SIGNING_CERTIFICATES
        )

        if (archive == null) {
            report.appendLine("APK PARSER: FAILED")
            report.appendLine("Android PackageManager returned no package information.")
            report.appendLine("Posibleng invalid, damaged, o unreadable ang APK.")
            showReport(report.toString())
            return false
        }

        report.appendLine("APK PARSER: PASSED")
        report.appendLine("Package: ${archive.packageName}")
        report.appendLine("Version: ${archive.versionName}")
        report.appendLine("Version code: ${archive.longVersionCode}")
        report.appendLine()

        if (archive.packageName != PBPP_PACKAGE) {
            report.appendLine("PACKAGE CHECK: FAILED")
            report.appendLine("Expected: $PBPP_PACKAGE")
            report.appendLine("Actual: ${archive.packageName}")
            showReport(report.toString())
            return false
        }

        report.appendLine("PACKAGE CHECK: PASSED")

        val archiveCerts = certificateHashes(archive)
        report.appendLine("APK certificate SHA-256:")
        if (archiveCerts.isEmpty()) {
            report.appendLine("Not available")
        } else {
            archiveCerts.forEach { report.appendLine(it) }
        }

        val installed = try {
            packageManager.getPackageInfo(
                PBPP_PACKAGE,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

        report.appendLine()

        if (installed == null) {
            report.appendLine("INSTALLED PBPP: NOT FOUND")
            report.appendLine("Walang existing installation na nakita.")
            installAllowed = archiveCerts.isNotEmpty()
        } else {
            report.appendLine("INSTALLED PBPP: FOUND")
            report.appendLine("Installed version: ${installed.versionName}")
            report.appendLine("Installed version code: ${installed.longVersionCode}")

            val installedCerts = certificateHashes(installed)
            report.appendLine("Installed certificate SHA-256:")
            if (installedCerts.isEmpty()) {
                report.appendLine("Not available")
            } else {
                installedCerts.forEach { report.appendLine(it) }
            }

            val sameSignature =
                archiveCerts.isNotEmpty() &&
                installedCerts.isNotEmpty() &&
                archiveCerts == installedCerts

            report.appendLine()
            report.appendLine(
                "SIGNATURE MATCH: ${if (sameSignature) "YES" else "NO"}"
            )

            val newerVersion =
                archive.longVersionCode > installed.longVersionCode

            report.appendLine(
                "VERSION CHECK: ${if (newerVersion) "NEWER APK" else "NOT NEWER"}"
            )

            installAllowed = sameSignature && newerVersion

            if (!sameSignature) {
                report.appendLine()
                report.appendLine(
                    "INSTALL TEST BLOCKED: Magkaiba o hindi mabasa ang signing certificate."
                )
                report.appendLine(
                    "Hindi susubukang palitan ang existing PBPP installation."
                )
            } else if (!newerVersion) {
                report.appendLine()
                report.appendLine(
                    "INSTALL TEST BLOCKED: Hindi mas mataas ang APK version code."
                )
            }
        }

        report.appendLine()
        report.appendLine(
            "INSTALL TEST AVAILABLE: ${if (installAllowed) "YES" else "NO"}"
        )
        report.appendLine(
            "Note: Ang inspection ay hindi pa installation."
        )

        showReport(report.toString())
        return installAllowed
    }

    private fun runInstallerTest() {
        if (!inspectSelectedApk()) return

        if (!packageManager.canRequestPackageInstalls()) {
            output.text = currentReport +
                "\n\nKailangan munang payagan ang installation permission ng diagnostic app."

            val settingsIntent = Intent(
                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:$packageName")
            )
            startActivity(settingsIntent)
            return
        }

        val file = selectedApk ?: return

        try {
            val installer = packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                setAppPackageName(PBPP_PACKAGE)
                setSize(file.length())
            }

            val sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)

            try {
                file.inputStream().use { input ->
                    session.openWrite("base.apk", 0, file.length()).use { outputStream ->
                        input.copyTo(outputStream)
                        session.fsync(outputStream)
                    }
                }

                val callbackIntent = Intent(
                    this,
                    InstallResultReceiver::class.java
                ).apply {
                    action = InstallResultReceiver.ACTION_INSTALL_RESULT
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    this,
                    sessionId,
                    callbackIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )

                session.commit(pendingIntent.intentSender)
            } finally {
                session.close()
            }

            showReport(
                currentReport +
                "\n\nINSTALLER SESSION SUBMITTED\n" +
                "Session ID: $sessionId\n\n" +
                "Hintayin ang Android installation confirmation.\n" +
                "Ikaw ang pipili kung Install o Cancel."
            )

        } catch (e: Exception) {
            showReport(
                currentReport +
                "\n\nINSTALLER SESSION ERROR\n" +
                "${e.javaClass.simpleName}: ${e.message}"
            )
        }
    }

    private fun showReport(report: String) {
        currentReport = report
        output.text = report
    }

    override fun onResume() {
        super.onResume()
        val result = getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(RESULT_KEY, null)

        if (!result.isNullOrBlank()) {
            currentReport = result
            output.text = result
        }
    }
}
