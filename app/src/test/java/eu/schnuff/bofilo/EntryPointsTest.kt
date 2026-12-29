package eu.schnuff.bofilo

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class EntryPointsTest {
    private val manifest = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
    }.newDocumentBuilder().parse(File("src/main/AndroidManifest.xml")).documentElement

    private fun Element.attr(key: String) =
        getAttributeNS("http://schemas.android.com/apk/res/android", key)

    private fun Element.children(tag: String) = (0 until childNodes.length)
        .map { childNodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tag }

    private fun accepts(name: String, action: String, category: String, mime: String? = null) =
        manifest.children("application").single().let { app ->
            (app.children("activity") + app.children("activity-alias")).any { activity ->
                activity.attr("name") in setOf(".$name", "eu.schnuff.bofilo.$name") &&
                    activity.attr("exported") == "true" &&
                    activity.children("intent-filter").any { filter ->
                        filter.children("action").any { it.attr("name") == action } &&
                            filter.children("category").any { it.attr("name") == "android.intent.category.$category" } &&
                            if (mime == null) filter.children("data").isEmpty()
                            else filter.children("data").any { it.attr("mimeType") == mime }
                    }
            }
        }

    @Test fun launcherRetainsOriginalComponent() =
        assertTrue(accepts("MainActivity", "android.intent.action.MAIN", "LAUNCHER"))

    @Test fun browserCanSharePlainText() =
        assertTrue(accepts("ShareUpdateActivity", "android.intent.action.SEND", "DEFAULT", "text/plain"))

    @Test fun legacyDownloadActionRemainsAvailable() =
        assertTrue(accepts("ShareUpdateActivity", "eu.schnuff.bofilo.action.download", "DEFAULT", "text/plain"))

    @Test fun legacyUnnewAcceptsUriExtraWithoutMimeType() =
        assertTrue(accepts("ShareUnNewActivity", "eu.schnuff.bofilo.action.unnew", "DEFAULT"))
}
