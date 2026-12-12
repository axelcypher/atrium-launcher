package de.axelcypher.atrium.core

/**
 * Angeheftete Verknüpfungen der Startseite (Schritt 17, docs/architecture.md, „Startseite“), ohne Android: welche
 * Kennungen eines Pakets Atrium angeheftet hält ([pin], [unpin]) und wie ein Lesen der angehefteten Verknüpfungen mit
 * dem Stand im Speicher zusammengeht ([readGroup], [merge]). `V` ist, was der Speicher je Verknüpfung hält (in der App
 * Name und Symbol).
 */
public object ShortcutPins {
    /**
     * Kennungen nach dem Anheften von [id] zu [pinned]; `null`, wenn [id] schon dabei ist (nichts zu tun).
     * `LauncherApps.pinShortcuts` ersetzt alle angehefteten Kennungen des Pakets auf einmal; die übrigen müssen also
     * mitgegeben werden.
     */
    public fun pin(pinned: Collection<String>, id: String): List<String>? =
        if (id in pinned) null else pinned.distinct() + id

    /** Kennungen nach dem Abheften von [id] aus [pinned]; `null`, wenn [id] nicht dabei ist (nichts zu tun). */
    public fun unpin(pinned: Collection<String>, id: String): List<String>? =
        if (id !in pinned) null else pinned.distinct() - id

    /**
     * Ergebnis des Lesens einer Gruppe (ein Paket in einem Profil) mit den Verknüpfungen [items] der Plätze: [read] ist,
     * was das System als angeheftet und aktiv meldet, `null`, wenn es sich gerade nicht lesen ließ (Profil pausiert oder
     * gesperrt, Atrium nicht Standard-Startbildschirm). Dann bleibt, was [before] zu [items] hatte; sonst gilt nur das
     * Gelesene, soweit es zu [items] gehört (was fehlt, zeigt sein Platz leer).
     */
    public fun <V> readGroup(
        items: Collection<HomeItem.Shortcut>,
        read: Map<HomeItem.Shortcut, V>?,
        before: Map<HomeItem.Shortcut, V>,
    ): Map<HomeItem.Shortcut, V> {
        val wanted = items.toSet()
        return (read ?: before).filterKeys { it in wanted }
    }

    /**
     * Neuer Stand im Speicher nach einem Lesen: [read] (alle Gruppen, [readGroup]) für die Verknüpfungen [wanted], die zu
     * Beginn des Lesens auf den Plätzen lagen; [current] ist der Stand jetzt, [now] die Verknüpfungen der Plätze jetzt.
     * Aus [current] bleibt, was das Lesen nicht kannte (während des Lesens gelegt) und was gerade angeheftet wird
     * ([pinning]; das Lesen fand es womöglich noch nicht); Gelesenes ersetzt es. Was auf keinem Platz mehr liegt, fällt
     * weg.
     */
    public fun <V> merge(
        current: Map<HomeItem.Shortcut, V>,
        read: Map<HomeItem.Shortcut, V>,
        wanted: Set<HomeItem.Shortcut>,
        pinning: Set<HomeItem.Shortcut>,
        now: Set<HomeItem.Shortcut>,
    ): Map<HomeItem.Shortcut, V> = (current.filterKeys { it !in wanted || it in pinning } + read).filterKeys { it in now }
}
