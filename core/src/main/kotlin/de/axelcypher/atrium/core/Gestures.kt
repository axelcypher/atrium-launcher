package de.axelcypher.atrium.core

/**
 * Gesten der Startseite (Schritt 19, docs/architecture.md, „Gesten“): ob Nach-unten-Wischen die Benachrichtigungen öffnet
 * ([swipeDown]) und ob Doppeltippen auf eine freie Stelle den Bildschirm sperrt ([doubleTap]). Ohne Angaben ist beides an.
 */
public data class GestureSettings(val swipeDown: Boolean = true, val doubleTap: Boolean = true) {
    /** Ist [gesture] eingeschaltet? */
    public fun isOn(gesture: HomeGesture): Boolean = when (gesture) {
        HomeGesture.SWIPE_DOWN -> swipeDown
        HomeGesture.DOUBLE_TAP -> doubleTap
    }

    /** Die zu schreibenden Werte (SharedPreferences `settings`), beide als [Boolean]. */
    public fun encode(): Map<String, Boolean> = mapOf(KEY_SWIPE_DOWN to swipeDown, KEY_DOUBLE_TAP to doubleTap)

    public companion object {
        /** Schlüssel für [swipeDown]. */
        public const val KEY_SWIPE_DOWN: String = "gesture_swipe_down"

        /** Schlüssel für [doubleTap]. */
        public const val KEY_DOUBLE_TAP: String = "gesture_double_tap"

        /** Beides an. */
        public val DEFAULT: GestureSettings = GestureSettings()

        /**
         * Werte aus den gespeicherten Werten [values] (`SharedPreferences.getAll`). Fehlt ein Wert oder ist er nicht
         * lesbar (anderer Typ, auch Text wie „false“ oder eine Zahl), gilt für ihn der Standard (an); nie eine Ausnahme.
         */
        public fun decode(values: Map<String, *>): GestureSettings = GestureSettings(
            swipeDown = values[KEY_SWIPE_DOWN] as? Boolean ?: DEFAULT.swipeDown,
            doubleTap = values[KEY_DOUBLE_TAP] as? Boolean ?: DEFAULT.doubleTap,
        )
    }
}

/** Eine Geste der Startseite. */
public enum class HomeGesture {
    /** Nach unten wischen: Benachrichtigungsfeld öffnen. */
    SWIPE_DOWN,

    /** Doppeltippen auf eine freie Stelle: Bildschirm sperren. */
    DOUBLE_TAP,
}

/** Ein Weg, auf dem Atrium eine Geste ausführt ([GestureRoute]). */
public enum class GestureWay {
    /** Über den Bedienungshilfe-Dienst von Atrium (globale Aktion); nur, wenn er verbunden ist. */
    SERVICE,

    /** `StatusBarManager.expandNotificationsPanel` per Reflection; nur für das Benachrichtigungsfeld. */
    STATUS_BAR,

    /** Hinweis „Bedienungshilfe für Gesten einschalten“ mit Sprung in die Einstellung; nur, wenn der Dienst aus ist. */
    HINT,

    /** Kurze Meldung, dass es gerade nicht geht: Der Dienst ist an, aber kein Weg hat gewirkt. */
    FAILED,
}

/**
 * Welcher Weg eine Geste ausführt (Schritt 19, docs/plan.md, „Annahmen“). Nichts geschieht heimlich: Jede eingeschaltete
 * Geste endet in ihrer Wirkung, im Hinweis auf die Bedienungshilfe oder in einer kurzen Meldung, nie wirkungslos.
 *
 * - Nach unten wischen: zuerst der Dienst (wenn verbunden), sonst bzw. danach die Reflection auf `StatusBarManager`;
 *   scheitert beides, ohne Dienst der Hinweis, mit Dienst die Meldung.
 * - Doppeltippen: nur über den Dienst (`GLOBAL_ACTION_LOCK_SCREEN`); ohne Dienst der Hinweis, mit Dienst, der nicht
 *   sperren kann, die Meldung.
 * - Ausgeschaltete Gesten: kein Weg.
 */
public object GestureRoute {
    /** Die Wege für [gesture] in der Reihenfolge, in der sie versucht werden; der letzte wirkt immer (Hinweis, Meldung). */
    public fun ways(gesture: HomeGesture, settings: GestureSettings, serviceOn: Boolean): List<GestureWay> {
        if (!settings.isOn(gesture)) return emptyList()
        val last = if (serviceOn) GestureWay.FAILED else GestureWay.HINT
        return when (gesture) {
            HomeGesture.SWIPE_DOWN ->
                if (serviceOn) listOf(GestureWay.SERVICE, GestureWay.STATUS_BAR, last) else listOf(GestureWay.STATUS_BAR, last)
            HomeGesture.DOUBLE_TAP -> if (serviceOn) listOf(GestureWay.SERVICE, last) else listOf(last)
        }
    }

    /**
     * Versucht die [ways] für [gesture] der Reihe nach mit [attempt] (`true`: hat gewirkt) und hört beim ersten auf, der
     * wirkt. Ergebnis ist dieser Weg; `null`, wenn die Geste aus ist (dann wird nichts versucht).
     */
    public fun perform(
        gesture: HomeGesture,
        settings: GestureSettings,
        serviceOn: Boolean,
        attempt: (GestureWay) -> Boolean,
    ): GestureWay? = ways(gesture, settings, serviceOn).firstOrNull(attempt)
}

/**
 * Senkrechtes Wischen auf der Startseite (Schritt 05, nach unten seit Schritt 19), ohne Android: zählt die Zugstrecke
 * einer Geste in Pixeln (nach oben negativ) und meldet höchstens einmal je Geste eine Richtung, sobald sie die Schwelle
 * [threshold] (positiv) in eine Richtung erreicht. Nach unten zählt nur, wenn [downEnabled]; sonst bleibt eine Geste,
 * die erst nach unten und dann nach oben geht, ein Wischen nach oben. Jede Geste beginnt mit [start].
 */
public class HomeSwipe(private val threshold: Float, private val downEnabled: Boolean = true) {
    private var dragged = 0f
    private var fired = false

    /** Beginn einer neuen Geste: Strecke 0, noch nichts gemeldet. */
    public fun start() {
        dragged = 0f
        fired = false
    }

    /** Der Finger hat sich um [dy] bewegt; die erreichte Richtung, aber nur beim ersten Mal je Geste, sonst `null`. */
    public fun drag(dy: Float): Direction? {
        if (fired || dy.isNaN()) return null
        dragged += dy
        val direction = when {
            dragged <= -threshold -> Direction.UP
            downEnabled && dragged >= threshold -> Direction.DOWN
            else -> return null
        }
        fired = true
        return direction
    }

    /** Richtung eines Wischens. */
    public enum class Direction {
        /** Nach oben: App-Menü. */
        UP,

        /** Nach unten: Benachrichtigungsfeld. */
        DOWN,
    }
}
