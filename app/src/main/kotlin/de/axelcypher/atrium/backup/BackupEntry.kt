package de.axelcypher.atrium.backup

import de.axelcypher.atrium.core.BackupPart
import de.axelcypher.atrium.core.BackupRead
import de.axelcypher.atrium.core.BackupSection
import java.time.Instant

/**
 * Ein Abschnitt der Sicherung (Schritt 13, docs/architecture.md, „Sicherung“), angebunden an den Zustand des
 * [de.axelcypher.atrium.LauncherViewModel]. [section] kommt vom Store und kennt dessen Speicherform; [current] liefert den
 * jetzigen Zustand und wartet dafür, bis der Store gelesen ist; [apply] setzt einen eingespielten Zustand wie eine Änderung
 * in der Oberfläche (gilt sofort und wird gespeichert). [prepare] passt ihn vorher an das Gerät an (Kalender-IDs); es darf
 * lesen, aber nichts ändern.
 *
 * @property name String-Ressource mit dem Namen des Abschnitts, für die Übersicht, wenn er fehlt oder nicht lesbar ist
 * @property summary was die Übersicht vor dem Einspielen zu seinem Inhalt nennt, z. B. „9 Bereiche“
 */
class BackupEntry<T : Any>(
    val section: BackupSection<T>,
    val name: Int,
    private val summary: (T) -> List<BackupText>,
    private val current: suspend () -> T,
    private val prepare: suspend (T) -> T = { it },
    private val apply: (T) -> Unit,
) {
    /** Der jetzige Zustand als Teil der Sicherung. */
    suspend fun part(): BackupPart<T> = BackupPart(section, current())

    /** Was die Übersicht zu diesem Abschnitt der gelesenen Datei [read] nennt; leer, wenn er dort fehlt. */
    fun summarize(read: BackupRead.Restorable): List<BackupText> = read[section]?.let(summary).orEmpty()

    /**
     * Bereitet das Einspielen aus [read] vor, ohne etwas zu ändern: wartet, bis der Store gelesen ist, merkt sich den
     * jetzigen Zustand und passt den eingespielten an das Gerät an. Rückgabe: setzt ihn bzw. den vorigen wieder, ohne zu
     * warten ([PreparedSection]); `null`, wenn der Abschnitt in [read] fehlt.
     */
    suspend fun prepared(read: BackupRead.Restorable): PreparedSection? {
        val value = read[section] ?: return null
        val before = current()
        val ready = prepare(value)
        return PreparedSection(apply = { apply(ready) }, undo = { apply(before) })
    }
}

/**
 * Ein vorbereiteter Abschnitt der Sicherung ([BackupEntry.prepared]): [apply] setzt den eingespielten Zustand, [undo] den
 * Zustand beim Vorbereiten (wenn ein späterer Abschnitt scheitert, [applyAll]).
 */
class PreparedSection(val apply: () -> Unit, val undo: () -> Unit)

/**
 * Setzt [sections] nacheinander in einem Zug (Review 13 R3). Wirft einer beim Setzen, setzt es ihn und alle schon
 * gesetzten in umgekehrter Reihenfolge auf den Zustand beim Vorbereiten zurück, damit nichts halb übernommen bleibt; ein
 * Fehler dabei hält das Zurücksetzen der übrigen nicht auf. Wirft nie (außer `Error`). Rückgabe: der erste Fehler, `null`,
 * wenn alles gesetzt ist. Ohne Android, deshalb ohne Gerät getestet.
 */
fun applyAll(sections: List<PreparedSection>): RuntimeException? {
    val touched = ArrayList<PreparedSection>(sections.size)
    for (section in sections) {
        touched += section
        try {
            section.apply()
        } catch (e: RuntimeException) {
            for (done in touched.asReversed()) {
                try {
                    done.undo()
                } catch (_: RuntimeException) {
                    // Weiter mit den übrigen: Je mehr zurückgesetzt ist, desto weniger bleibt halb.
                }
            }
            return e
        }
    }
    return null
}

/**
 * Übersicht vor dem Einspielen von [read] mit den Abschnitten [entries] (Dialog „Einrichtung wiederherstellen?“): was
 * die Datei je Abschnitt enthält, welche bekannten Abschnitte nicht lesbar sind oder fehlen (Namen der [entries]) und ob
 * sie Teile aus einer neueren Version trägt. Ohne Android, deshalb ohne Gerät getestet.
 */
fun previewOf(entries: List<BackupEntry<*>>, read: BackupRead.Restorable): BackupPreview {
    val names = entries.associate { it.section.key to it.name }
    return BackupPreview(
        created = read.info.created,
        appVersion = read.info.appVersion,
        contents = entries.flatMap { it.summarize(read) },
        broken = read.broken.mapNotNull(names::get),
        missing = read.missing.mapNotNull(names::get),
        newer = read.unknown.isNotEmpty(),
    )
}

/** Ein Stück der Übersicht vor dem Einspielen. */
sealed interface BackupText {
    /** Eine Anzahl, z. B. „9 Bereiche“: [res] ist eine Plural-Ressource mit der Zahl als einzigem Argument. */
    data class Count(val res: Int, val count: Int) : BackupText

    /** Ein Name, z. B. „Gesten“: [res] ist eine String-Ressource. */
    data class Name(val res: Int) : BackupText
}

/**
 * Übersicht vor dem Einspielen (Dialog „Einrichtung wiederherstellen?“): Zeitpunkt und App-Version der Sicherung, was sie
 * enthält ([contents]) und welche Abschnitte bleiben, wie sie sind, weil sie nicht lesbar sind ([broken]) oder in der Datei
 * fehlen ([missing], Namen als String-Ressourcen); [newer]: Teile aus einer neueren Version werden übersprungen.
 */
data class BackupPreview(
    val created: Instant?,
    val appVersion: String?,
    val contents: List<BackupText>,
    val broken: List<Int>,
    val missing: List<Int>,
    val newer: Boolean,
)

/** Was der Dialog der Sicherung zeigt. */
sealed interface BackupDialog {
    /** Rückfrage vor dem Einspielen mit Übersicht. */
    data class Confirm(val preview: BackupPreview) : BackupDialog

    /** Sichern oder Wiederherstellen ging nicht; nichts wurde übernommen. */
    data class Failed(val problem: BackupProblem) : BackupDialog
}

/** Warum Sichern oder Wiederherstellen nicht ging. */
enum class BackupProblem {
    /** Sichern: Die Datei ließ sich nicht schreiben. */
    WRITE_FAILED,

    /** Sichern: Die Einrichtung ist größer als eine Sicherung sein darf. */
    SAVE_TOO_LARGE,

    /** Wiederherstellen: Die Datei ließ sich nicht lesen. */
    READ_FAILED,

    /** Wiederherstellen: Die Datei ist größer als eine Sicherung sein darf. */
    TOO_LARGE,

    /** Wiederherstellen: keine Sicherung von Atrium. */
    NOT_A_BACKUP,

    /** Wiederherstellen: aus einer neueren Version von Atrium (Formatversion). */
    NEWER_VERSION,

    /** Wiederherstellen: nichts, was diese Version übernehmen kann. */
    NOTHING_TO_RESTORE,

    /** Wiederherstellen: Einspielen ging gerade nicht (Fehler beim Vorbereiten). */
    APPLY_FAILED;

    /** Beim Sichern (sonst beim Wiederherstellen). */
    val saving: Boolean get() = this == WRITE_FAILED || this == SAVE_TOO_LARGE
}

/** Kurze Meldung nach einem gelungenen Schritt oder einem abgewiesenen Auftrag. */
enum class BackupNotice {
    SAVED,
    RESTORED,

    /** Sichern oder Wiederherstellen kam nicht dran: Ein anderer Auftrag lief noch (Code-Review). */
    BUSY,
}
