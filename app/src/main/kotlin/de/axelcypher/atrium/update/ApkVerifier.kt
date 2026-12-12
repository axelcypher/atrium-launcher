package de.axelcypher.atrium.update

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import de.axelcypher.atrium.core.UpdateCandidate
import de.axelcypher.atrium.core.UpdateException
import java.io.File
import java.security.MessageDigest

/**
 * Prüft eine geladene APK vor der Installation: gleiche App, erwarteter und höherer Versionscode, gleicher
 * Signierschlüssel. Android lehnt ein Update mit anderem Schlüssel ohnehin ab; die Prüfung hier liefert eine klare
 * Meldung und installiert gar nicht erst. Alle Fehler sind dauerhaft ([UpdateException.permanent]); nur eine unlesbare
 * Datei ohne Prüfsumme im Release kann ein Übertragungsfehler sein.
 */
class ApkVerifier(private val context: Context) {
    fun verify(apk: File, candidate: UpdateCandidate) {
        val pm = context.packageManager
        val archive = archiveInfo(pm, apk)
            ?: throw UpdateException("Update-Datei ist keine lesbare App", permanent = candidate.sha256 != null)
        if (archive.packageName != context.packageName) reject("Update gehört zu einer anderen App")
        val code = archive.longVersionCode
        if (code != candidate.versionCode) reject("Versionscode der Datei passt nicht zum Release")
        val installed = installedInfo(pm)
        if (code <= installed.longVersionCode) reject("Update ist nicht neuer als die installierte Version")
        val archiveSigners = signerDigests(archive)
        val installedSigners = signerDigests(installed)
        if (archiveSigners.isEmpty() || archiveSigners.intersect(installedSigners).isEmpty()) {
            reject("Update ist mit einem anderen Schlüssel signiert")
        }
    }

    private fun reject(message: String): Nothing = throw UpdateException(message, permanent = true)

    @SuppressLint("PackageManagerGetSignatures") // Nur zum Vergleich von Datei und installierter App.
    private fun archiveInfo(pm: PackageManager, apk: File): PackageInfo? =
        pm.getPackageArchiveInfo(apk.absolutePath, PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))

    @SuppressLint("PackageManagerGetSignatures") // Siehe archiveInfo.
    private fun installedInfo(pm: PackageManager): PackageInfo =
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))

    private fun signerDigests(info: PackageInfo): Set<String> {
        val signing = info.signingInfo ?: return emptySet()
        val certificates = if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
        return certificates.orEmpty().map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}

/** Versionscode der installierten App (für `UpdateSelector.select`). */
fun Context.installedVersionCode(): Long =
    packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0)).longVersionCode
