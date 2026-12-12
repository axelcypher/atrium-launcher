package de.axelcypher.atrium.core

import java.util.UUID

/**
 * Übergabe eines Werts innerhalb des Prozesses (Schritt 17, docs/architecture.md, „Startseite“, „Anfragen anderer
 * Apps“): Wer ihn ablegt ([put]), reicht nur die Marke weiter; nur wer genau diese Marke vorzeigt, bekommt ihn, und das
 * einmal ([take]). So kommt der Wert selbst nie durch einen Intent, den eine andere App fälschen könnte, und eine fremde
 * oder alte Marke bewirkt nichts.
 *
 * Es liegt höchstens ein Wert bereit: Ein neuer ersetzt den vorigen, dessen Marke dann nichts mehr gilt. Marken sind
 * zufällig ([newToken], Standard: `UUID.randomUUID`, kryptografisch zufällig) und deshalb nicht zu erraten. Sicher für
 * Aufrufe aus mehreren Threads.
 */
public class Handoff<T : Any>(private val newToken: () -> String = { UUID.randomUUID().toString() }) {
    private var token: String? = null
    private var value: T? = null

    /** Legt [value] ab (ein vorher abgelegter Wert verfällt) und gibt die Marke zurück, mit der [take] ihn liefert. */
    @Synchronized
    public fun put(value: T): String {
        val next = newToken()
        token = next
        this.value = value
        return next
    }

    /**
     * Der Wert zu [token] und gibt ihn frei; `null` für eine fremde, alte oder schon eingelöste Marke und für `null`. Eine
     * falsche Marke lässt einen bereitliegenden Wert liegen.
     */
    @Synchronized
    public fun take(token: String?): T? {
        if (token == null || token != this.token) return null
        val taken = value
        this.token = null
        value = null
        return taken
    }
}
