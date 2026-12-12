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
 * Belegung der Plätze der Startseite ([HomeSlot]), unveränderlich: je Platz ein [AppKey] oder leer. Dieselbe App darf auf
 * mehreren Plätzen liegen. Plätze, die es nicht gibt ([HomeSlot.exists]), sind leer; Setzen und Leeren ändern dort
 * nichts, statt zu werfen.
 *
 * Eine App, die gerade fehlt (deinstalliert, Profil entfernt), bleibt auf ihrem Platz; erst [set], [clear] oder [move]
 * ändern ihn. [resolve] zeigt sie als leer, kommt sie zurück, steht sie wieder da.
 */
public class HomeSlots private constructor(private val keys: Map<HomeSlot, AppKey>) {
    /** App auf [slot]; `null`, wenn der Platz leer ist oder es ihn nicht gibt. */
    public operator fun get(slot: HomeSlot): AppKey? = keys[slot]

    /** Belegt [slot] mit [app]; für einen Platz, den es nicht gibt, unverändert. */
    public fun set(slot: HomeSlot, app: AppKey): HomeSlots =
        if (!slot.exists || keys[slot] == app) this else HomeSlots(keys + (slot to app))

    /** Leert [slot]; für einen leeren Platz oder einen, den es nicht gibt, unverändert. */
    public fun clear(slot: HomeSlot): HomeSlots = if (slot !in keys) this else HomeSlots(keys - slot)

    /**
     * Verschiebt die App von [from] nach [to] (Ziehen auf der Startseite, Schritt 12); ist [to] belegt, tauschen beide,
     * auch mit einer App, die gerade fehlt. Für einen leeren [from], [from] gleich [to] oder einen Platz, den es nicht
     * gibt, unverändert.
     */
    public fun move(from: HomeSlot, to: HomeSlot): HomeSlots {
        val app = keys[from]
        if (app == null || from == to || !to.exists) return this
        val other = keys[to]
        return HomeSlots(if (other == null) keys - from + (to to app) else keys + (to to app) + (from to other))
    }

    /** Löst die Plätze gegen [apps] auf (Schlüssel über [key]): Eine App, die in [apps] fehlt, zeigt der Platz als leer. */
    public fun <T> resolve(apps: Collection<T>, key: (T) -> AppKey): HomeApps<T> {
        if (keys.isEmpty()) return HomeApps(this, emptyMap())
        val byKey = apps.associateBy(key)
        return HomeApps(this, keys.mapNotNull { (slot, app) -> byKey[app]?.let { slot to it } }.toMap())
    }

    override fun equals(other: Any?): Boolean = other is HomeSlots && other.keys == keys

    override fun hashCode(): Int = keys.hashCode()

    override fun toString(): String = "HomeSlots($keys)"

    public companion object {
        /** Alle Plätze leer. */
        public val EMPTY: HomeSlots = HomeSlots(emptyMap())

        /** Belegung aus [keys]; Plätze, die es nicht gibt, fallen weg. */
        public fun of(keys: Map<HomeSlot, AppKey>): HomeSlots = HomeSlots(keys.filterKeys { it.exists })
    }
}

/**
 * Plätze der Startseite, aufgelöst gegen die App-Liste ([HomeSlots.resolve]).
 *
 * @property slots die Belegung, auch mit Apps, die gerade fehlen
 * @property apps die Apps der Plätze, deren App es gibt
 */
public data class HomeApps<T>(val slots: HomeSlots, val apps: Map<HomeSlot, T>) {
    /** App auf [slot]; `null`, wenn der Platz leer ist oder seine App gerade fehlt (er sieht dann leer aus). */
    public operator fun get(slot: HomeSlot): T? = apps[slot]

    /** `true`, wenn [slot] belegt ist, auch wenn seine App gerade fehlt. */
    public fun isAssigned(slot: HomeSlot): Boolean = slots[slot] != null

    /**
     * Die Plätze nach [HomeSlots.move] von [from] nach [to], ohne neu aufzulösen: Die Apps der beiden Plätze wandern
     * mit (eine fehlende bleibt fehlend). Ergibt dasselbe wie [HomeSlots.resolve] der verschobenen Belegung gegen
     * dieselben Apps; ändert die Verschiebung nichts, `this`. Für [PendingMove] (Schritt 12).
     */
    public fun moved(from: HomeSlot, to: HomeSlot): HomeApps<T> {
        val next = slots.move(from, to)
        if (next == slots) return this
        val swapped = listOfNotNull(apps[from]?.let { to to it }, apps[to]?.let { from to it })
        return HomeApps(next, apps - from - to + swapped)
    }

    /**
     * Die Plätze, nachdem [app] mit dem Schlüssel [key] auf [slot] gelegt wurde ([HomeSlots.set]; ein belegter Platz
     * wird ersetzt), ohne neu aufzulösen: Ergibt dasselbe wie [HomeSlots.resolve] der neuen Belegung, wenn [app] zur
     * App-Liste gehört. Für einen Platz, den es nicht gibt, `this`. Für [PendingPlace] (Schritt 16).
     */
    public fun placed(slot: HomeSlot, key: AppKey, app: T): HomeApps<T> {
        if (!slot.exists) return this
        return HomeApps(slots.set(slot, key), apps + (slot to app))
    }
}
