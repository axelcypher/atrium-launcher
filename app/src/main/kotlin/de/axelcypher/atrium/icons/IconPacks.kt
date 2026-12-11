package de.axelcypher.atrium.icons

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Log
import android.util.Xml
import androidx.core.content.res.ResourcesCompat
import de.axelcypher.atrium.core.IconPackFilter
import org.xmlpull.v1.XmlPullParser
import java.io.IOException

/** Ein gelesenes Icon-Pack: seine Ressourcen und die Zuordnung aus `appfilter.xml`. */
class IconPack(
    val packageName: String,
    private val resources: Resources,
    val filter: IconPackFilter,
) {
    /**
     * Drawable [name] aus dem Pack in der Dichte [density]; `null`, wenn es fehlt. Wirft bei kaputten
     * Ressourcen; der Aufrufer fällt dann auf die nächste Stufe zurück.
     */
    // Fremde Ressourcen lassen sich nur über ihren Namen aus appfilter.xml finden; die Namen prüft IconPackFilter.
    @SuppressLint("DiscouragedApi")
    fun drawable(name: String, density: Int): Drawable? {
        val id = resources.getIdentifier(name, "drawable", packageName)
        if (id == 0) return null
        return ResourcesCompat.getDrawableForDensity(resources, id, density, null)
    }
}

/**
 * Icon-Packs im Format von ADW/Nova finden und lesen (docs/architecture.md, Abschnitt „Symbole“).
 *
 * Packs melden sich mit Activities für [PACK_ACTIONS]; das Manifest macht sie über `<queries>` sichtbar.
 * Alle Aufrufe dürfen nur im Hintergrund laufen (eine `appfilter.xml` hat schnell einige tausend Einträge).
 */
class IconPacks(context: Context) {
    private val packageManager = context.applicationContext.packageManager

    /** Paketnamen aller installierten Icon-Packs. */
    fun installed(): Set<String> = PACK_ACTIONS.flatMapTo(HashSet()) { action ->
        runCatching { packageManager.queryIntentActivities(Intent(action), PackageManager.ResolveInfoFlags.of(0)) }
            .getOrElse { emptyList() }
            .mapNotNull { it.activityInfo?.packageName }
    }

    /**
     * Liest das Pack [packageName]; `null`, wenn es nicht installiert ist oder sich gar nicht öffnen lässt.
     * Eine kaputte `appfilter.xml` kostet nur die Einträge ab der kaputten Stelle, nie den Ladevorgang.
     */
    fun load(packageName: String): IconPack? {
        if (packageName !in installed()) return null
        val resources = try {
            packageManager.getResourcesForApplication(packageName)
        } catch (e: PackageManager.NameNotFoundException) {
            Log.i(TAG, "Icon-Pack gerade entfernt", e)
            return null
        }
        val builder = IconPackFilter.Builder()
        try {
            readAppFilter(resources, packageName, builder)
        } catch (e: Exception) {
            // Fremde Datei: Was bis hierher gelesen wurde, bleibt; der Rest der Apps wird weiß.
            Log.w(TAG, "appfilter.xml nur teilweise lesbar", e)
        }
        val filter = builder.build()
        Log.i(TAG, "Icon-Pack gelesen: ${filter.size} Einträge")
        return IconPack(packageName, resources, filter)
    }

    /**
     * Übergibt jedes `<item>` und jedes `<calendar>` in Reihenfolge der Datei an [builder], der kaputte
     * Einträge selbst verwirft. Erst `res/xml/appfilter.xml`, sonst `assets/appfilter.xml`; fehlt beides, gibt es keine
     * Einträge. Andere Elemente (`iconback`, `iconmask`, `scale` …) nutzt Atrium nicht.
     */
    // Die Ressource des fremden Packs lässt sich nur über ihren festen Namen finden.
    @SuppressLint("DiscouragedApi")
    private fun readAppFilter(resources: Resources, packageName: String, builder: IconPackFilter.Builder) {
        val id = resources.getIdentifier("appfilter", "xml", packageName)
        if (id != 0) {
            resources.getXml(id).use { readEntries(it, builder) }
            return
        }
        val stream = try {
            resources.assets.open("appfilter.xml")
        } catch (_: IOException) {
            return
        }
        stream.use { input ->
            val parser = Xml.newPullParser()
            parser.setInput(input, null)
            readEntries(parser, builder)
        }
    }

    private fun readEntries(parser: XmlPullParser, builder: IconPackFilter.Builder) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "item" -> builder.item(parser.getAttributeValue(null, "component"), parser.getAttributeValue(null, "drawable"))
                    "calendar" -> builder.calendar(parser.getAttributeValue(null, "component"), parser.getAttributeValue(null, "prefix"))
                }
            }
            event = parser.next()
        }
    }

    companion object {
        /** Vorerst fest gewähltes Pack (Vorgabe: Whicons); die Auswahl in den Einstellungen folgt in Schritt 08. */
        const val WHICONS = "com.whicons.iconpack"

        /** Intent-Aktionen, mit denen sich Icon-Packs melden; dieselben stehen in `<queries>` im Manifest. */
        val PACK_ACTIONS = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")

        private const val TAG = "Atrium"
    }
}
