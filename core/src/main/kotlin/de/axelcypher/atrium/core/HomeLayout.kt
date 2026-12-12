package de.axelcypher.atrium.core

/**
 * Plätze der Startseite und Ordner zusammen (Schritt 18, docs/architecture.md, „Ordner“; Review 18 R1 und R3): Jeder
 * Übergang zwischen Plätzen und Ordnern ändert beide in einem Zug und stellt danach die Regel her, die zwischen ihnen gilt
 * ([settled]): Ein Ordner der Startseite besteht, solange ein Platz ihn trägt, und kein Platz verweist auf einen Ordner,
 * den es nicht gibt (oder auf einen des App-Menüs). Vorher liefen die Übergänge über Zwischenstände, in denen ein eben
 * angelegter Ordner noch auf keinem Platz lag und deshalb gleich wieder verschwand, sobald ein anderer Ordner dabei leer
 * wurde (R1).
 *
 * Unveränderlich und ohne Android; das [de.axelcypher.atrium.LauncherViewModel] speichert nur das Ergebnis. Ein
 * Übergang, der nicht geht (Platz inzwischen anders belegt, Ordner unbekannt), liefert `null`; dann ändert sich nichts.
 */
public data class HomeLayout(val slots: HomeSlots, val folders: Folders) {
    /**
     * Die Regel hergestellt: Ordner der Startseite, die auf keinem Platz liegen, verschwinden ([Folders.keepHome]), und ein
     * Platz, dessen Ordner es nicht (mehr) gibt oder im App-Menü liegt, wird leer. Danach gilt sie ohne weiteren Durchgang:
     * Ein geleerter Platz trug ja keinen Ordner, der bleibt. Ohne Änderung derselbe Wert.
     */
    public fun settled(): HomeLayout {
        val kept = folders.keepHome(slots.folders)
        val dangling = slots.items.filterValues { it is HomeItem.Folder && kept.find(it.id)?.inMenu != false }.keys
        val cleared = dangling.fold(slots, HomeSlots::clear)
        return if (kept == folders && cleared == slots) this else HomeLayout(cleared, kept)
    }

    /** Neue Belegung [next] (Ziehen, Wählen, Leeren); ein Ordner, den danach kein Platz mehr trägt, verschwindet. */
    public fun withSlots(next: HomeSlots): HomeLayout = HomeLayout(next, folders).settled()

    /** Neue Ordner [next] (Umbenennen, Umordnen, Herausnehmen); ein Platz, dessen Ordner es nicht mehr gibt, wird leer. */
    public fun withFolders(next: Folders): HomeLayout = HomeLayout(slots, next).settled()

    /**
     * „In Ordner …“ im Popup von [app]: legt sie in den Ordner [id] (aus einem anderen Ordner desselben Orts wandert sie
     * hinüber, [Folders.add]). Aus dem Popup des Platzes [slot] wird der Platz leer, wenn die App dort liegt; sie ist ja
     * in den Ordner gewandert. Ob die App in den Bereich eines Ordners im App-Menü passt, prüft der Aufrufer. `null`:
     * Ordner unbekannt.
     */
    public fun moveToFolder(app: AppKey, id: String, slot: HomeSlot?): HomeLayout? {
        val edit = folders.add(id, app)
        if (edit.error != null) return null
        val next = if (slot != null && slots[slot] == HomeItem.App(app)) slots.clear(slot) else slots
        return HomeLayout(next, edit.folders).settled()
    }

    /**
     * „Neuer Ordner …“: legt den Ordner [name] mit [app] an. Ohne [slot] im App-Menü im Bereich [area] (die App verlässt
     * ihren bisherigen Ordner dort); mit [slot] auf diesem Platz der Startseite an der Stelle der App, die dann einen
     * anderen Ordner der Startseite verlässt, auch wenn der dabei leer wird. Liegt [app] nicht (mehr) auf [slot], ändert
     * sich nichts, ebenso bei ungültigem Namen ([HomeLayoutEdit.error]).
     */
    public fun createFolder(app: AppKey, name: String, area: String?, slot: HomeSlot?): HomeLayoutEdit {
        if (slot != null && slots[slot] != HomeItem.App(app)) return HomeLayoutEdit(this)
        val edit = folders.create(name, listOf(app), if (slot == null) area else null)
        val created = edit.created ?: return HomeLayoutEdit(this, edit.error)
        val next = if (slot != null) slots.set(slot, HomeItem.Folder(created.id)) else slots
        return HomeLayoutEdit(HomeLayout(next, edit.folders).settled(), created = created)
    }

    /**
     * „Auflösen“: Der Ordner [id] verschwindet. Im App-Menü stehen seine Apps danach einzeln in ihrem Bereich; auf der
     * Startseite liegt die erste seiner Apps aus [present] (die es gibt) auf seinem Platz, die übrigen auf freien Plätzen
     * ([HomeSlots.spread]), was keinen Platz findet, bleibt nur im App-Menü. `null`: Ordner unbekannt.
     */
    public fun dissolveFolder(id: String, present: Set<AppKey>): HomeLayout? {
        val folder = folders.find(id) ?: return null
        val slot = if (folder.inMenu) null else slots.slotOf(id)
        val next = slot?.let { slots.spread(it, folder.apps.filter(present::contains).map(HomeItem::App)) } ?: slots
        return HomeLayout(next, folders.dissolve(id).folders).settled()
    }

    /** Ziehen auf der Startseite: Die App auf [from] wandert in den Ordner auf [to], [from] wird leer. */
    public fun moveIntoFolder(from: HomeSlot, to: HomeSlot): HomeLayout? {
        val app = slots[from] as? HomeItem.App ?: return null
        val folder = slots[to] as? HomeItem.Folder ?: return null
        val edit = folders.add(folder.id, app.key)
        if (edit.error != null) return null
        return HomeLayout(slots.clear(from), edit.folders).settled()
    }

    /**
     * Ziehen auf der Startseite, über der App auf [to] kurz gehalten ([HomeDrag.FOLDER_HOLD_MILLIS]): Beide Apps kommen in
     * einen neuen Ordner [name] auf [to], [from] wird leer. `null`, wenn dort nicht zwei verschiedene Apps liegen.
     */
    public fun mergeIntoFolder(from: HomeSlot, to: HomeSlot, name: String): HomeLayout? {
        val moving = slots[from] as? HomeItem.App ?: return null
        val target = slots[to] as? HomeItem.App ?: return null
        if (!HomeDrag.makesFolder(moving, target)) return null
        return newFolder(to, listOf(target.key, moving.key), name, slots.clear(from))
    }

    /**
     * Die App [app] von außen (aus App-Menü oder Ordner gezogen) über der App auf [slot] kurz gehalten: Beide kommen in
     * einen neuen Ordner [name] auf [slot]. `null`, wenn dort keine andere App liegt.
     */
    public fun placeAsFolder(app: AppKey, slot: HomeSlot, name: String): HomeLayout? {
        val target = slots[slot] as? HomeItem.App ?: return null
        if (!HomeDrag.makesFolder(HomeItem.App(app), target)) return null
        return newFolder(slot, listOf(target.key, app), name, slots)
    }

    /**
     * Aus dem offenen Ordner [id] der Startseite auf den Platz [slot] gezogen: [app] verlässt den Ordner und liegt danach
     * auf [slot]. Liegt dort ein anderer Ordner, wandert sie in ihn; mit [asFolder] (über einer anderen App kurz gehalten)
     * kommt sie mit dieser App in einen neuen Ordner [name]. Wird der Ordner [id] dabei leer, verschwindet er mit seinem
     * Platz. `null` auf dem Platz des Ordners selbst und auf einem Platz, den es nicht gibt.
     */
    public fun takeOutOfFolder(id: String, app: AppKey, slot: HomeSlot, asFolder: Boolean, name: String): HomeLayout? {
        val here = slots[slot]
        if (!slot.exists || here == HomeItem.Folder(id)) return null
        val placed = when {
            here is HomeItem.Folder -> folders.add(here.id, app).takeIf { it.error == null }?.let { withFolders(it.folders) }
            asFolder && HomeDrag.makesFolder(HomeItem.App(app), here) -> placeAsFolder(app, slot, name)
            else -> withSlots(slots.set(slot, HomeItem.App(app)))
        } ?: return null
        // Aus einem Ordner gezogen und in einen anderen der Startseite gelegt, ist sie schon heraus (dann ändert sich nichts).
        return placed.withFolders(placed.folders.remove(id, app).folders)
    }

    /** Neuer Ordner der Startseite [name] mit [apps] auf [slot], von der Belegung [base] aus; Plätze und Ordner in einem Zug. */
    private fun newFolder(slot: HomeSlot, apps: List<AppKey>, name: String, base: HomeSlots): HomeLayout? {
        val edit = folders.create(name, apps)
        val created = edit.created ?: return null
        return HomeLayout(base.set(slot, HomeItem.Folder(created.id)), edit.folders).settled()
    }
}

/**
 * Ergebnis von [HomeLayout.createFolder]: der neue Stand [layout]; bei einem [error] (ungültiger Name) unverändert der
 * alte.
 *
 * @property created der neu angelegte Ordner; `null`, wenn keiner entstand
 */
public data class HomeLayoutEdit(val layout: HomeLayout, val error: FolderError? = null, val created: AppFolder? = null)
