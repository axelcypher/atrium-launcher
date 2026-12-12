package de.axelcypher.atrium.core

/**
 * Was ein Icon-Pack für eine App vorsieht (docs/architecture.md, Abschnitt „Symbole“).
 */
public sealed interface IconPackSymbol {
    /** Name des Drawables im Pack am Tag [dayOfMonth] (1–31); feste Symbole hängen nicht vom Tag ab. */
    public fun drawableName(dayOfMonth: Int): String

    /** Festes Symbol aus `<item drawable="…">`. */
    public data class Fixed(val drawable: String) : IconPackSymbol {
        override fun drawableName(dayOfMonth: Int): String = drawable
    }

    /** Kalendersymbol aus `<calendar prefix="…">`: je Tag ein eigenes Drawable, Name = [prefix] + Tag. */
    public data class Calendar(val prefix: String) : IconPackSymbol {
        override fun drawableName(dayOfMonth: Int): String {
            require(dayOfMonth in 1..31) { "Ungültiger Tag: $dayOfMonth" }
            return prefix + dayOfMonth
        }
    }
}

/**
 * Zuordnung App → Symbol eines Icon-Packs im Format von ADW/Nova (`appfilter.xml`), ohne Android-Typen.
 *
 * Gesucht wird zuerst genau die Activity, sonst der erste Eintrag desselben Pakets in Reihenfolge der Datei
 * (Apps mit anderer Start-Activity bekommen so trotzdem ihr Symbol), sonst nichts. Bei mehreren Einträgen
 * für dieselbe Activity gilt der erste. Gebaut wird über [Builder], der kaputte Einträge überspringt.
 */
public class IconPackFilter private constructor(
    private val exact: Map<Component, IconPackSymbol>,
    private val byPackage: Map<String, IconPackSymbol>,
    /**
     * Namen der festen Zeichnungen (`<item>`) in Reihenfolge der Datei, ohne Doppel; Rückfall für die Symbol-Auswahl der
     * Bereiche, wenn das Pack keine eigene Liste (`drawable.xml`) hat. Kalendersymbole zählen nicht (je Tag eine eigene).
     */
    public val drawables: List<String>,
) {
    /** Anzahl der Activities mit eigenem Eintrag. */
    public val size: Int get() = exact.size

    /** Symbol für die Activity [className] in [packageName]; `null`, wenn das Pack keins vorsieht. */
    public fun find(packageName: String, className: String): IconPackSymbol? =
        exact[Component(packageName, className)] ?: byPackage[packageName]

    /**
     * Sammelt die Einträge einer `appfilter.xml` in Reihenfolge der Datei. Die Werte kommen ungeprüft aus
     * fremden Dateien: fehlende Attribute (`null`), falsches Format und unzulässige Drawable-Namen führen
     * nur dazu, dass dieser eine Eintrag fehlt.
     */
    public class Builder {
        private val exact = HashMap<Component, IconPackSymbol>()
        private val byPackage = HashMap<String, IconPackSymbol>()
        private val drawables = LinkedHashSet<String>()

        /** Eintrag `<item component="…" drawable="…">`; `false`, wenn er kaputt ist und übersprungen wurde. */
        public fun item(component: String?, drawable: String?): Boolean {
            val symbol = resourceName(drawable)?.let(IconPackSymbol::Fixed)
            val added = add(component, symbol)
            if (added && symbol != null) drawables += symbol.drawable
            return added
        }

        /** Eintrag `<calendar component="…" prefix="…">`; `false`, wenn er kaputt ist und übersprungen wurde. */
        public fun calendar(component: String?, prefix: String?): Boolean =
            add(component, resourceName(prefix)?.let(IconPackSymbol::Calendar))

        public fun build(): IconPackFilter = IconPackFilter(HashMap(exact), HashMap(byPackage), drawables.toList())

        private fun add(component: String?, symbol: IconPackSymbol?): Boolean {
            val parsed = component?.let(::parseComponent) ?: return false
            if (symbol == null) return false
            exact.putIfAbsent(parsed, symbol)
            byPackage.putIfAbsent(parsed.packageName, symbol)
            return true
        }
    }

    internal data class Component(val packageName: String, val className: String)

    internal companion object {
        private const val PREFIX = "ComponentInfo{"
        private val PACKAGE = Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)*")
        private val CLASS = Regex("[\\p{L}\\p{N}_$]+(\\.[\\p{L}\\p{N}_$]+)*")

        /**
         * Nur Buchstaben, Ziffern und Unterstrich: So kann ein Name aus dem Pack beim Nachschlagen nach Name
         * nie auf einen anderen Typ oder ein anderes Paket zeigen (`android:drawable/…`).
         */
        private val RESOURCE = Regex("[A-Za-z0-9_]+")

        /**
         * Liest `ComponentInfo{paket/klasse}`; Leerzeichen am Rand werden ignoriert, eine Klasse mit führendem
         * Punkt ist relativ zum Paket. `null` bei jedem anderen Format.
         */
        fun parseComponent(text: String): Component? {
            val trimmed = text.trim()
            if (!trimmed.startsWith(PREFIX, ignoreCase = true) || !trimmed.endsWith('}')) return null
            val parts = trimmed.substring(PREFIX.length, trimmed.length - 1).split('/')
            if (parts.size != 2) return null
            val packageName = parts[0].trim()
            val relative = parts[1].trim()
            val className = if (relative.startsWith('.')) packageName + relative else relative
            if (!PACKAGE.matches(packageName) || !CLASS.matches(className)) return null
            return Component(packageName, className)
        }

        private fun resourceName(text: String?): String? = text?.trim()?.takeIf(RESOURCE::matches)
    }
}
