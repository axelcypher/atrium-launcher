package de.axelcypher.atrium.core

import kotlin.math.roundToInt

/**
 * Hintergrund der Ebenen über der Startseite (App-Menü, „Versteckte Apps“, Einstellungen, „App wählen …“;
 * docs/architecture.md, „Hintergrund des App-Menüs“): Unschärfe des Hintergrundbilds [blurDp] in dp (0 = aus) und
 * Deckkraft [dimPercent] der Fläche in der Farbe [DIM_RGB] darüber. Werte außerhalb der Grenzen werden auf die Grenzen
 * gezogen, Werte zwischen zwei Schritten auf den nächsten Schritt (genau in der Mitte nach oben); jede Instanz ist also
 * gültig. Ohne Angaben gelten die Werte des Benachrichtigungsfelds von One UI (gemessen, [DEFAULT]: 48 dp, 55 %).
 */
public class MenuBackdrop(blurDp: Int = DEFAULT_BLUR_DP, dimPercent: Int = DEFAULT_DIM_PERCENT) {
    /** Radius der Unschärfe in dp; [MIN_BLUR_DP] bis [MAX_BLUR_DP] in Schritten von [BLUR_STEP_DP], 0 heißt aus. */
    public val blurDp: Int = snap(blurDp, BLUR_STEPS)

    /** Deckkraft der Fläche in Prozent; [MIN_DIM_PERCENT] bis [MAX_DIM_PERCENT] in Schritten von [DIM_STEP_PERCENT]. */
    public val dimPercent: Int = snap(dimPercent, DIM_STEPS)

    /** Deckkraft der Fläche von 0 bis 1. */
    public val dimAlpha: Float get() = dimPercent / 100f

    /** Beide Werte sind die Standardwerte („Standard“ hätte keine Wirkung). */
    public val isDefault: Boolean get() = this == DEFAULT

    /** Kopie mit geänderten Werten, ebenfalls auf Grenzen und Schritte gezogen. */
    public fun copy(blurDp: Int = this.blurDp, dimPercent: Int = this.dimPercent): MenuBackdrop =
        MenuBackdrop(blurDp, dimPercent)

    /**
     * Radius der Unschärfe in Pixeln bei der Dichte [density] (Pixel je dp), während die Ebene zu [progress] eingeblendet
     * ist (0 geschlossen, 1 offen; außerhalb wird gezogen, NaN gilt als geschlossen). Geschlossen ist der Radius immer 0,
     * offen der volle Wert, höchstens [MAX_BLUR_PX]; dazwischen anteilig vom gekappten Wert, auf ganze Pixel gerundet.
     * So läuft die Unschärfe auch bei hoher Dichte über die ganze Animation und steht nicht vorher an der Grenze.
     */
    public fun blurRadiusPx(density: Float, progress: Float): Int {
        if (progress.isNaN() || !(density > 0f)) return 0
        val full = (blurDp * density).coerceAtMost(MAX_BLUR_PX.toFloat())
        return (full * progress.coerceIn(0f, 1f)).roundToInt()
    }

    override fun equals(other: Any?): Boolean =
        other is MenuBackdrop && blurDp == other.blurDp && dimPercent == other.dimPercent

    override fun hashCode(): Int = blurDp * 31 + dimPercent

    override fun toString(): String = "MenuBackdrop(blurDp=$blurDp, dimPercent=$dimPercent)"

    public companion object {
        /** Keine Unschärfe. */
        public const val MIN_BLUR_DP: Int = 0

        /** Stärkste Unschärfe in dp. */
        public const val MAX_BLUR_DP: Int = 64

        /**
         * Größter Radius der Unschärfe in Pixeln, unabhängig von der Dichte: Die Android-Doku („Window blurs“) rät von
         * mehr ab, weil die Last der Grafik danach deutlich steigt. Bei hoher Dichte erreichen große Werte in dp ihn
         * schon vor dem Höchstwert (bei 3.5 Pixeln je dp ab 44 dp).
         */
        public const val MAX_BLUR_PX: Int = 150

        /** Schritt der Unschärfe in dp („−“ und „+“). */
        public const val BLUR_STEP_DP: Int = 4

        /** Standard-Unschärfe wie das Benachrichtigungsfeld von One UI (gemessen). */
        public const val DEFAULT_BLUR_DP: Int = 48

        /** Keine Fläche. */
        public const val MIN_DIM_PERCENT: Int = 0

        /** Höchste Deckkraft der Fläche; ganz deckend würde das Hintergrundbild verschwinden. */
        public const val MAX_DIM_PERCENT: Int = 90

        /** Schritt der Deckkraft in Prozent („−“ und „+“). */
        public const val DIM_STEP_PERCENT: Int = 5

        /** Standard-Deckkraft wie das Benachrichtigungsfeld von One UI (gemessen). */
        public const val DEFAULT_DIM_PERCENT: Int = 55

        /** Farbe der Fläche als RGB ohne Deckkraft (`#383838`), wie das Benachrichtigungsfeld von One UI (gemessen). */
        public const val DIM_RGB: Int = 0x383838

        /** Erlaubte Werte der Unschärfe in dp: 0, 4, … 64. */
        public val BLUR_STEPS: IntProgression = MIN_BLUR_DP..MAX_BLUR_DP step BLUR_STEP_DP

        /** Erlaubte Werte der Deckkraft in Prozent: 0, 5, … 90. */
        public val DIM_STEPS: IntProgression = MIN_DIM_PERCENT..MAX_DIM_PERCENT step DIM_STEP_PERCENT

        /** Die Standardwerte (48 dp, 55 %). */
        public val DEFAULT: MenuBackdrop = MenuBackdrop()

        /** [value] auf die Grenzen von [steps] gezogen und auf den nächsten Schritt gerundet (in der Mitte nach oben). */
        private fun snap(value: Int, steps: IntProgression): Int {
            val offset = value.coerceIn(steps.first, steps.last) - steps.first
            val below = offset / steps.step * steps.step
            val rounded = if ((offset - below) * 2 >= steps.step) below + steps.step else below
            return (steps.first + rounded).coerceAtMost(steps.last)
        }
    }
}
