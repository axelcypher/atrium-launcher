package de.axelcypher.atrium.core

/**
 * Eigener Name und eigenes Symbol einer App (Schritt 20, docs/architecture.md, „Apps“). Mindestens eins von beiden ist
 * gesetzt; einen Eintrag ohne beides lässt [AppOverrides] weg.
 *
 * @property name eigener Name, schon bereinigt ([Areas.cleanName]), 1–[AppOverrides.MAX_NAME_LENGTH] Zeichen; `null`: der
 *   Name aus dem System
 * @property icon eigenes Symbol wie bei Bereichen: eine Zeichnung aus einem Icon-Pack oder das Symbol einer anderen App,
 *   nur als Verweis; `null`: das normale Symbol
 */
public data class AppOverride(val name: String? = null, val icon: AreaIcon? = null)

/** Warum eine Änderung an [AppOverrides] abgewiesen wurde. */
public enum class AppOverrideError {
    /** Der Name ist länger als [AppOverrides.MAX_NAME_LENGTH] Zeichen (Unicode-Codepunkte). */
    NAME_TOO_LONG,

    /** Es gibt schon [AppOverrides.MAX_ENTRIES] Einträge; einer für eine weitere App wird abgewiesen. */
    TOO_MANY,
}

/** Ergebnis einer Änderung an [AppOverrides]. Bei einem [error] ist [overrides] unverändert der vorige Zustand. */
public data class AppOverrideEdit(val overrides: AppOverrides, val error: AppOverrideError? = null)

/**
 * Ergebnis von [AppOverrides.sweep]: die Einträge ohne die verschwundenen Apps und, seit wann die übrigen fehlenden Apps
 * fehlen (für den nächsten Aufruf).
 */
public data class AppOverrideSweep(val overrides: AppOverrides, val missingSince: Map<AppKey, Long>)

/**
 * Eigene Namen und Symbole der Apps, je [AppKey] ein [AppOverride] (Schritt 20, docs/architecture.md, „Apps“).
 *
 * Unveränderlich: Jede Änderung liefert einen neuen Wert. Ein zu langer Name oder ein Eintrag über [MAX_ENTRIES] hinaus
 * wird mit einem [AppOverrideError] abgewiesen, der Zustand bleibt dann gleich. Es gilt immer: Jeder Eintrag hat einen
 * gültigen Namen oder ein Symbol, kein Symbol zeigt auf die App selbst, und es sind höchstens [MAX_ENTRIES].
 *
 * Einträge dürfen Apps nennen, die es gerade nicht gibt (Profil gerade weg, App wird aktualisiert, aus einer Sicherung
 * und noch nicht installiert); erst [sweep] lässt sie weg, wenn ihre App in dieser Sitzung schon einmal geladen war und
 * dann aus einem vollständig gelesenen Profil länger als [MISSING_GRACE_MILLIS] fehlt.
 */
public class AppOverrides private constructor(
    /** Alle Einträge, in der Reihenfolge, in der sie dazukamen bzw. gelesen wurden. */
    public val entries: Map<AppKey, AppOverride>,
) {
    /** Eintrag von [app]; `null` ohne eigenen Namen und ohne eigenes Symbol. */
    public operator fun get(app: AppKey): AppOverride? = entries[app]

    /** Keine App hat einen eigenen Namen oder ein eigenes Symbol. */
    public fun isEmpty(): Boolean = entries.isEmpty()

    /**
     * [entry] mit dem eigenen Namen als [AppEntry.label]; [AppEntry.systemLabel] bleibt der Name aus dem System (Suche,
     * Hinweis im Dialog). Ohne eigenen Namen [entry] selbst.
     */
    public fun apply(entry: AppEntry): AppEntry {
        val name = entries[entry.key]?.name ?: return entry
        return if (name == entry.label) entry else entry.copy(label = name)
    }

    /**
     * Die gezeigte App-Liste (docs/architecture.md, „Apps“): [apps] mit eigenen Namen ([apply]) und Symbolen, danach
     * alphabetisch nach dem angezeigten Namen ([AppSearch.sorted]). [entryOf] liefert den Eintrag eines Elements;
     * [withOverride] baut daraus das Element mit dem Eintrag samt eigenem Namen und dem eigenen Symbol (`null`: das normale)
     * und wird nur für Apps mit Eintrag aufgerufen, die übrigen bleiben dieselben. Ohne Einträge [apps] selbst, in seiner
     * Reihenfolge.
     */
    public fun <T> applyTo(
        apps: List<T>,
        search: AppSearch,
        entryOf: (T) -> AppEntry,
        withOverride: (app: T, entry: AppEntry, icon: AreaIcon?) -> T,
    ): List<T> {
        if (isEmpty()) return apps
        val shown = apps.map { app ->
            val entry = entryOf(app)
            val override = entries[entry.key] ?: return@map app
            withOverride(app, apply(entry), override.icon)
        }
        val byKey = shown.associateBy { entryOf(it).key }
        return search.sorted(shown.map(entryOf)).mapNotNull { byKey[it.key] }
    }

    /**
     * Gibt [app] den Namen [name], bereinigt wie bei Bereichen ([Areas.cleanName]). Ein leerer Name (auch nur Leer- oder
     * unsichtbare Zeichen) und der Name aus dem System ([AppEntry.systemLabel]) setzen zurück; dann gilt wieder der Name
     * aus dem System, ein eigenes Symbol bleibt.
     */
    public fun rename(app: AppEntry, name: String): AppOverrideEdit {
        val clean = Areas.cleanName(name)
        val reset = clean.codePoints().noneMatch { Areas.isVisible(it) } || clean == Areas.cleanName(app.systemLabel)
        if (!reset && clean.codePointCount(0, clean.length) > MAX_NAME_LENGTH) return reject(AppOverrideError.NAME_TOO_LONG)
        return change(app.key) { it.copy(name = if (reset) null else clean) }
    }

    /**
     * Setzt das Symbol von [app] auf [icon] oder nimmt es mit `null` weg („Originalsymbol“); der Name bleibt. Das Symbol der
     * App selbst gilt als „Originalsymbol“.
     */
    public fun setIcon(app: AppKey, icon: AreaIcon?): AppOverrideEdit =
        change(app) { it.copy(icon = icon?.takeUnless { own -> own == AreaIcon.App(app) }) }

    /**
     * Lässt Einträge weg, deren App verschwunden ist. [present] sind die Apps der eben vollständig geladenen Liste,
     * [seen] alle Apps, die in dieser Sitzung schon in einer solchen Liste standen (Review 13 R1). Verschwunden ist nur
     * eine App aus [seen]: Der Eintrag einer App, die es hier noch nie gab (aus einer Sicherung auf einem neuen Gerät,
     * noch nicht installiert), bleibt, bis sie einmal erscheint. Als gelesen gilt nur ein Profil, aus dem in [present]
     * mindestens eine App steht: Ein Profil, das gerade fehlt, gesperrt oder pausiert ohne Apps ist, kostet so keinen
     * Eintrag. Eine verschwundene App aus einem gelesenen Profil fällt erst weg, wenn sie seit [missingSince] (aus dem
     * vorigen Aufruf, sonst ab [now]) mindestens [MISSING_GRACE_MILLIS] fehlt: Während eines Updates ist eine App kurz
     * nicht in der Liste, ihr Name soll dabei nicht verloren gehen. [now] ist eine Uhr, die nicht zurückspringt (Zeit seit
     * dem Einschalten).
     */
    public fun sweep(
        present: Collection<AppKey>,
        missingSince: Map<AppKey, Long>,
        now: Long,
        seen: Set<AppKey>,
    ): AppOverrideSweep {
        val installed = present.toHashSet()
        val profiles = installed.mapTo(HashSet()) { it.userSerial }
        val since = entries.keys
            .filter { it in seen && it.userSerial in profiles && it !in installed }
            .associateWith { missingSince[it] ?: now }
        val gone = since.filterValues { now - it >= MISSING_GRACE_MILLIS }.keys
        val kept = if (gone.isEmpty()) this else AppOverrides(entries - gone)
        return AppOverrideSweep(kept, since - gone)
    }

    private fun change(app: AppKey, edit: (AppOverride) -> AppOverride): AppOverrideEdit {
        val old = entries[app] ?: AppOverride()
        val next = edit(old)
        return when {
            next == old -> AppOverrideEdit(this)
            next.name == null && next.icon == null -> AppOverrideEdit(AppOverrides(entries - app))
            app !in entries && entries.size >= MAX_ENTRIES -> reject(AppOverrideError.TOO_MANY)
            else -> AppOverrideEdit(AppOverrides(entries + (app to next)))
        }
    }

    private fun reject(error: AppOverrideError) = AppOverrideEdit(this, error)

    override fun equals(other: Any?): Boolean = other is AppOverrides && entries == other.entries

    override fun hashCode(): Int = entries.hashCode()

    override fun toString(): String = "AppOverrides(entries=${entries.size})"

    public companion object {
        /** Höchstlänge eines eigenen Namens in Zeichen (Unicode-Codepunkten). */
        public const val MAX_NAME_LENGTH: Int = 50

        /** Höchstzahl der Einträge; weit mehr als die Apps eines Geräts in allen Profilen, begrenzt fremde Dateien. */
        public const val MAX_ENTRIES: Int = 1_000

        /** So lange darf eine App aus einem gelesenen Profil fehlen, bevor ihr Eintrag wegfällt ([sweep]): eine Minute. */
        public const val MISSING_GRACE_MILLIS: Long = 60_000L

        /** Keine eigenen Namen und Symbole. */
        public val EMPTY: AppOverrides = AppOverrides(emptyMap())

        /**
         * Zustand aus gelesenen Daten (Datei, später die Sicherung aus Schritt 13); was nicht passt, fällt einzeln weg: Ein
         * Name wird bereinigt und fällt weg, wenn er leer oder zu lang ist; ein Symbol, das auf die App selbst zeigt, fällt
         * weg; ein Eintrag ohne Name und Symbol fällt ganz weg. Über [MAX_ENTRIES] hinaus zählen nur die ersten.
         */
        public fun of(entries: Map<AppKey, AppOverride>): AppOverrides {
            val kept = LinkedHashMap<AppKey, AppOverride>()
            for ((app, entry) in entries) {
                if (kept.size >= MAX_ENTRIES) break
                val name = entry.name?.let(Areas::cleanName)?.takeIf { clean ->
                    clean.codePoints().anyMatch { Areas.isVisible(it) } && clean.codePointCount(0, clean.length) <= MAX_NAME_LENGTH
                }
                val icon = entry.icon?.takeUnless { it == AreaIcon.App(app) }
                if (name != null || icon != null) kept[app] = AppOverride(name, icon)
            }
            return AppOverrides(kept)
        }
    }
}
