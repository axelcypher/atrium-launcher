package de.axelcypher.atrium.update

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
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
        if (!sameSigner(archive, installed)) reject("Update ist mit einem anderen Schlüssel signiert")
    }

    /**
     * Wie Android: Bei mehreren Signierern muss die Menge gleich sein; bei einem Signierer genügt ein gemeinsames Zertifikat
     * in der Historie (Schlüsselrotation).
     */
    private fun sameSigner(archive: PackageInfo, installed: PackageInfo): Boolean {
        val archiveSigning = archive.signingInfo ?: return false
        val installedSigning = installed.signingInfo ?: return false
        if (archiveSigning.hasMultipleSigners() || installedSigning.hasMultipleSigners()) {
            val archiveSigners = digests(archiveSigning.apkContentsSigners)
            return archiveSigners.isNotEmpty() && archiveSigners == digests(installedSigning.apkContentsSigners)
        }
        val archiveHistory = digests(archiveSigning.signingCertificateHistory)
        return archiveHistory.intersect(digests(installedSigning.signingCertificateHistory)).isNotEmpty()
    }

    private fun reject(message: String): Nothing = throw UpdateException(message, permanent = true)

    @SuppressLint("PackageManagerGetSignatures") // Nur zum Vergleich von Datei und installierter App.
    private fun archiveInfo(pm: PackageManager, apk: File): PackageInfo? =
        pm.getPackageArchiveInfo(apk.absolutePath, PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))

    @SuppressLint("PackageManagerGetSignatures") // Siehe archiveInfo.
    private fun installedInfo(pm: PackageManager): PackageInfo =
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))

    private fun digests(signatures: Array<Signature>?): Set<String> =
        signatures.orEmpty().map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
}

/** Versionscode der installierten App (für `UpdateSelector.select`). */
fun Context.installedVersionCode(): Long =
    packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0)).longVersionCode
