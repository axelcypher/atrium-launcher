package de.axelcypher.atrium.core

/**
 * Ein Platz der Startseite (docs/architecture.md, „Startseite“): einer der drei Schnellzugriffe oben links oder einer
 * der zehn Plätze des Docks (Reihe 1 von links nach rechts, dann Reihe 2).
 *
 * @property index Nummer innerhalb der Gruppe, ab 0; nur `0 until group.size` ist ein Platz ([exists]).
 */
public data class HomeSlot(val group: Group, val index: Int) {
    /** Gruppe von Plätzen mit ihrer Zahl an Plätzen. */
    public enum class Group(public val size: Int) {
        /** Schnellzugriffe oben links, untereinander. */
        SHORTCUT(3),

        /** Dock unten, zwei Reihen mit je [DOCK_COLUMNS] Plätzen. */
        DOCK(10),
    }

    /** `true`, wenn es den Platz gibt; sonst lesen [HomeSlots] ihn als leer und ändern ihn nie. */
    public val exists: Boolean get() = index in 0 until group.size

    /** Platz davor in [ALL] („Nach vorn verschieben“); `null` am ersten Platz und für einen, den es nicht gibt. */
    public val previous: HomeSlot? get() = if (exists) ALL.getOrNull(ALL.indexOf(this) - 1) else null

    /** Platz danach in [ALL] („Nach hinten verschieben“); `null` am letzten Platz und für einen, den es nicht gibt. */
    public val next: HomeSlot? get() = if (exists) ALL.getOrNull(ALL.indexOf(this) + 1) else null

    public companion object {
        /** Plätze je Reihe des Docks. */
        public const val DOCK_COLUMNS: Int = 5

        /** Alle Plätze: Schnellzugriffe von oben nach unten, dann das Dock. */
        public val ALL: List<HomeSlot> = Group.entries.flatMap { group -> (0 until group.size).map { HomeSlot(group, it) } }

        public fun shortcut(index: Int): HomeSlot = HomeSlot(Group.SHORTCUT, index)

        public fun dock(index: Int): HomeSlot = HomeSlot(Group.DOCK, index)
    }
}

/**
 * Was auf einem Platz der Startseite liegt (Schritt 17, docs/architecture.md, „Startseite“): eine App, eine angeheftete
 * Verknüpfung oder (Schritt 18) ein Ordner. Versiegelt, damit jede Stelle, die Plätze zeigt, speichert oder auflöst, alle
 * Arten behandelt. Gespeichert wird nur der Verweis, nie Name oder Symbol.
 */
public sealed interface HomeItem {
    /** Die App mit dem Schlüssel [key]. */
    public data class App(val key: AppKey) : HomeItem

    /**
     * Eine angeheftete Verknüpfung (`ShortcutInfo`) der App [packageName] mit der Kennung [id] im Profil [userSerial]
     * (Seriennummer wie bei [AppKey]). Die Kennung vergibt die App; sie darf jedes Zeichen enthalten, aber nicht leer sein.
     */
    public data class Shortcut(val packageName: String, val id: String, val userSerial: Long) : HomeItem {
        init {
            require(packageName.isNotBlank()) { "Ungültiger Paketname: '$packageName'" }
            require(id.isNotEmpty()) { "Leere Kennung einer Verknüpfung" }
            require(userSerial >= 0) { "Ungültige Profilnummer: $userSerial" }
        }

        // Ohne die Kennung: Sie kann persönliche Daten tragen (etwa die eines Kontakts) und gehört nicht in Logs.
        override fun toString(): String = "Shortcut($packageName#$userSerial)"
    }

    /**
     * Der Ordner der Startseite mit der Kennung [id] (Schritt 18; Inhalt in [Folders], Form der Kennung wie bei
     * [Folders.isId]).
     */
    public data class Folder(val id: String) : HomeItem {
        init {
            require(Folders.isId(id)) { "Ungültige Kennung eines Ordners" }
        }
    }
}

/**
 * Belegung der Plätze der Startseite ([HomeSlot]), unveränderlich: je Platz ein [HomeItem] oder leer. Dieselbe App oder
 * Verknüpfung darf auf mehreren Plätzen liegen. Plätze, die es nicht gibt ([HomeSlot.exists]), sind leer; Setzen und
 * Leeren ändern dort nichts, statt zu werfen.
 *
 * Was gerade fehlt (App deinstalliert, Profil entfernt, Verknüpfung entfernt oder deaktiviert), bleibt auf seinem Platz;
 * erst [set], [clear] oder [move] ändern ihn. [resolve] zeigt es als leer, kommt es zurück, steht es wieder da.
 */
public class HomeSlots private constructor(
    /** Alle belegten Plätze mit ihrem Inhalt (für die Speicherform, [HomeSlotsJson]). */
    public val items: Map<HomeSlot, HomeItem>,
) {
    /** Inhalt von [slot]; `null`, wenn der Platz leer ist oder es ihn nicht gibt. */
    public operator fun get(slot: HomeSlot): HomeItem? = items[slot]

    /** Alle Verknüpfungen auf den Plätzen, jede einmal (Schritt 17: angeheftet, solange ein Platz sie trägt). */
    public val shortcuts: Set<HomeItem.Shortcut> by lazy { items.values.filterIsInstance<HomeItem.Shortcut>().toSet() }

    /** Kennungen aller Ordner auf den Plätzen (Schritt 18: ein Ordner der Startseite besteht, solange ein Platz ihn trägt). */
    public val folders: Set<String> by lazy { items.values.filterIsInstance<HomeItem.Folder>().mapTo(HashSet()) { it.id } }

    /** Platz, auf dem der Ordner [id] liegt; `null`, wenn auf keinem. */
    public fun slotOf(folder: String): HomeSlot? = HomeSlot.ALL.firstOrNull { (items[it] as? HomeItem.Folder)?.id == folder }

    /** Belegt [slot] mit [item]; für einen Platz, den es nicht gibt, unverändert. */
    public fun set(slot: HomeSlot, item: HomeItem): HomeSlots =
        if (!slot.exists || items[slot] == item) this else HomeSlots(items + (slot to item))

    /** Belegt [slot] mit der App [app] ([HomeItem.App]). */
    public fun set(slot: HomeSlot, app: AppKey): HomeSlots = set(slot, HomeItem.App(app))

    /** Leert [slot]; für einen leeren Platz oder einen, den es nicht gibt, unverändert. */
    public fun clear(slot: HomeSlot): HomeSlots = if (slot !in items) this else HomeSlots(items - slot)

    /**
     * Verschiebt den Inhalt von [from] nach [to] (Ziehen auf der Startseite, Schritt 12); ist [to] belegt, tauschen beide,
     * auch mit etwas, das gerade fehlt. Für einen leeren [from], [from] gleich [to] oder einen Platz, den es nicht gibt,
     * unverändert.
     */
    public fun move(from: HomeSlot, to: HomeSlot): HomeSlots {
        val item = items[from]
        if (item == null || from == to || !to.exists) return this
        val other = items[to]
        return HomeSlots(if (other == null) items - from + (to to item) else items + (to to item) + (from to other))
    }

    /**
     * Verteilt [contents] auf die Plätze (Schritt 18, „Auflösen“ eines Ordners auf [slot]): der erste auf [slot], die
     * übrigen der Reihe nach auf leere Plätze in der Reihenfolge von [HomeSlot.ALL]; was keinen Platz findet, liegt danach
     * auf keinem. Ohne [contents] wird [slot] leer; für einen Platz, den es nicht gibt, unverändert.
     */
    public fun spread(slot: HomeSlot, contents: List<HomeItem>): HomeSlots {
        if (!slot.exists) return this
        val first = contents.firstOrNull() ?: return clear(slot)
        val next = LinkedHashMap(items)
        next[slot] = first
        val free = HomeSlot.ALL.filter { it !in next }.iterator()
        for (item in contents.drop(1)) {
            if (!free.hasNext()) break
            next[free.next()] = item
        }
        return HomeSlots(next)
    }

    /**
     * Verknüpfungen, die nach dem Wechsel zu [next] auf keinem Platz mehr liegen (Schritt 17): Atrium heftet sie ab.
     * Verschieben und Tauschen verlieren keine; eine, die noch auf einem anderen Platz liegt, bleibt.
     */
    public fun droppedShortcuts(next: HomeSlots): Set<HomeItem.Shortcut> = shortcuts - next.shortcuts

    /**
     * Löst die Plätze auf: [find] liefert zu jedem Inhalt, was der Platz zeigt, oder `null`, wenn es gerade fehlt (dann
     * sieht der Platz leer aus, bleibt aber belegt).
     */
    public fun <T : Any> resolve(find: (HomeItem) -> T?): HomeApps<T> {
        if (items.isEmpty()) return HomeApps(this, emptyMap())
        return HomeApps(this, items.mapNotNull { (slot, item) -> find(item)?.let { slot to it } }.toMap())
    }

    /**
     * Löst nur die Apps der Plätze gegen [apps] auf (Schlüssel über [key]); Verknüpfungen und Apps, die in [apps] fehlen,
     * zeigt der Platz als leer.
     */
    public fun <T : Any> resolve(apps: Collection<T>, key: (T) -> AppKey): HomeApps<T> {
        if (items.isEmpty()) return HomeApps(this, emptyMap())
        val byKey = apps.associateBy(key)
        return resolve { item -> (item as? HomeItem.App)?.let { byKey[it.key] } }
    }

    override fun equals(other: Any?): Boolean = other is HomeSlots && other.items == items

    override fun hashCode(): Int = items.hashCode()

    override fun toString(): String = "HomeSlots($items)"

    public companion object {
        /** Alle Plätze leer. */
        public val EMPTY: HomeSlots = HomeSlots(emptyMap())

        /** Belegung aus [items]; Plätze, die es nicht gibt, fallen weg. */
        public fun of(items: Map<HomeSlot, HomeItem>): HomeSlots = HomeSlots(items.filterKeys { it.exists })
    }
}

/**
 * Plätze der Startseite, aufgelöst ([HomeSlots.resolve]).
 *
 * @property slots die Belegung, auch mit dem, was gerade fehlt
 * @property apps was die Plätze zeigen (App oder Verknüpfung), nur für Plätze, deren Inhalt es gibt
 */
public data class HomeApps<T>(val slots: HomeSlots, val apps: Map<HomeSlot, T>) {
    /** Was [slot] zeigt; `null`, wenn der Platz leer ist oder sein Inhalt gerade fehlt (er sieht dann leer aus). */
    public operator fun get(slot: HomeSlot): T? = apps[slot]

    /** `true`, wenn [slot] belegt ist, auch wenn sein Inhalt gerade fehlt. */
    public fun isAssigned(slot: HomeSlot): Boolean = slots[slot] != null

    /**
     * Die Plätze nach [HomeSlots.move] von [from] nach [to], ohne neu aufzulösen: Der Inhalt der beiden Plätze wandert
     * mit (was fehlt, bleibt fehlend). Ergibt dasselbe wie [HomeSlots.resolve] der verschobenen Belegung mit derselben
     * Auflösung; ändert die Verschiebung nichts, `this`. Für [PendingMove] (Schritt 12).
     */
    public fun moved(from: HomeSlot, to: HomeSlot): HomeApps<T> {
        val next = slots.move(from, to)
        if (next == slots) return this
        val swapped = listOfNotNull(apps[from]?.let { to to it }, apps[to]?.let { from to it })
        return HomeApps(next, apps - from - to + swapped)
    }

    /**
     * Die Plätze, nachdem [slot] geleert wurde ([HomeSlots.clear]), ohne neu aufzulösen; für [PendingClear] (Schritt 18:
     * eine App wandert in einen Ordner).
     */
    public fun cleared(slot: HomeSlot): HomeApps<T> {
        val next = slots.clear(slot)
        return if (next == slots) this else HomeApps(next, apps - slot)
    }

    /**
     * Die Plätze, nachdem [shown] mit dem Inhalt [item] auf [slot] gelegt wurde ([HomeSlots.set]; ein belegter Platz wird
     * ersetzt), ohne neu aufzulösen: Ergibt dasselbe wie [HomeSlots.resolve] der neuen Belegung, wenn die Auflösung [item]
     * zu [shown] auflöst. Für einen Platz, den es nicht gibt, `this`. Für [PendingPlace] (Schritt 16, seit Schritt 17 für
     * Apps und Verknüpfungen).
     */
    public fun placed(slot: HomeSlot, item: HomeItem, shown: T): HomeApps<T> {
        if (!slot.exists) return this
        return HomeApps(slots.set(slot, item), apps + (slot to shown))
    }
}
