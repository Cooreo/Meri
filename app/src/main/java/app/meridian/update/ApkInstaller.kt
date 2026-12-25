package app.meridian.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File

sealed class InstallResult {
    data object Success : InstallResult()
    data class Error(val message: String) : InstallResult()
}

object ApkInstaller {
    fun install(context: Context, apk: File): InstallResult {
        val packageManager = context.packageManager
        val archive = try {
            if (Build.VERSION.SDK_INT >= 28) {
                packageManager.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_SIGNATURES)
            }
        } catch (error: Exception) {
            return InstallResult.Error("The downloaded APK could not be read.")
        }
        if (archive == null) return InstallResult.Error("The downloaded APK is not valid.")
        if (archive.packageName != context.packageName) {
            return InstallResult.Error("Package name does not match this installation.")
        }
        val archiveVersion = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        val currentVersion = try {
            if (Build.VERSION.SDK_INT >= 33) {
                packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0)).longVersionCode
            } else if (Build.VERSION.SDK_INT >= 28) {
                packageManager.getPackageInfo(context.packageName, 0).longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
            }
        } catch (error: Exception) {
            return InstallResult.Error("The installed version could not be read.")
        }
        if (archiveVersion <= currentVersion) {
            return InstallResult.Error("The APK version is not newer than this installation.")
        }
        if (!sameSignature(context, packageManager, archive, apk)) {
            return InstallResult.Error("The APK signature does not match this installation.")
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            InstallResult.Success
        } catch (error: Exception) {
            InstallResult.Error("No installer is available. Export a backup before changing settings.")
        }
    }

    private fun sameSignature(
        context: Context,
        packageManager: PackageManager,
        archive: android.content.pm.PackageInfo,
        apk: File
    ): Boolean {
        val installed = if (Build.VERSION.SDK_INT >= 28) {
            packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        }
        val installedSignatures = signatures(installed)
        val archiveSignatures = signatures(archive)
        return installedSignatures != null && archiveSignatures != null &&
            installedSignatures.contentDeepEquals(archiveSignatures)
    }

    private fun signatures(info: android.content.pm.PackageInfo): Array<ByteArray>? {
        if (Build.VERSION.SDK_INT >= 28) {
            return info.signingInfo?.apkContentsSigners?.map { it.toByteArray() }?.toTypedArray()
        }
        @Suppress("DEPRECATION")
        return info.signatures?.map { it.toByteArray() }?.toTypedArray()
    }
}
