package eu.schnuff.bofilo

import android.content.Intent
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

/** Run on a clean English or German phone. Each journey starts with a fresh task. */
@RunWith(AndroidJUnit4::class)
class UiJourneyTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)

    private fun launch() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        assertNotNull("Missing BoFiLo launcher", intent)
        context.startActivity(intent!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        assertTrue(device.wait(Until.hasObject(By.pkg(context.packageName)), 5000))
    }

    private fun find(label: String): UiObject2? {
        val pattern = Pattern.compile(label)
        return device.findObject(By.text(pattern)) ?: device.findObject(By.desc(pattern))
    }

    private fun visible(label: String): UiObject2 {
        device.waitForIdle(1500)
        return find(label) ?: throw AssertionError("Missing accessible label: $label")
    }

    private fun settings() {
        launch()
        visible("Settings|Einstellungen").click()
    }

    @Test fun emptyLibraryOffersFolderSetup() {
        launch()
        visible("Choose folder|Ordner auswählen")
        visible("No downloads yet|Noch keine Downloads")
    }

    @Test fun primaryActionHasAccessibleTouchTarget() {
        launch()
        val bounds = visible("Add story|Geschichte hinzufügen").visibleBounds
        val minimum = 48 * context.resources.displayMetrics.density
        assertTrue("Expected at least 48 dp", bounds.width() >= minimum && bounds.height() >= minimum)
    }

    @Test fun addSheetSeparatesUrlFromInPlaceUpdate() {
        launch()
        visible("Add story|Geschichte hinzufügen").click()
        visible("Story URL|Story-URL")
        visible("Update EPUB|EPUB aktualisieren")
        device.pressBack()
        visible("Add story|Geschichte hinzufügen")
    }

    @Test fun historyFilterCanReturnToAll() {
        launch()
        visible("History|Verlauf").click()
        assertTrue(visible("History|Verlauf").isSelected)
        visible("All|Alle").click()
        assertTrue(visible("All|Alle").isSelected)
    }

    @Test fun appearanceOffersSystemLightAndDark() {
        settings()
        visible("Appearance|Darstellung").click()
        visible("System")
        visible("Light|Hell")
        visible("Dark|Dunkel")
    }

    @Test fun dynamicColorDefaultsToEnabledOnSupportedDevices() {
        settings()
        visible("Appearance|Darstellung").click()
        device.waitForIdle(1500)
        val toggle = find("Dynamic colors|Dynamische Farben")
        if (Build.VERSION.SDK_INT >= 31) {
            assertNotNull(toggle)
            assertTrue(toggle!!.isChecked)
        } else {
            assertTrue(toggle == null || !toggle.isEnabled)
        }
    }

    @Test fun siteRoutingDoesNotExposeEngineSelection() {
        settings()
        visible("Site rules|Website-Regeln").click()
        visible("Add rule|Regel hinzufügen").click()
        visible("Standard")
        visible("Browser")
        assertNull(find("GeckoView|WebView"))
    }

    @Test fun settingsExposeCentralLibraryAndVersion() {
        settings()
        visible("Library folder|Bibliotheksordner")
        visible("FanFicFare [0-9]+[.][0-9]+.*")
    }
}
