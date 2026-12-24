package fr.meltech.aerofiles

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Environment
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import fr.meltech.aerofiles.data.SortKey
import fr.meltech.aerofiles.data.SortSpec
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.DialogUi
import fr.meltech.aerofiles.ui.Location
import fr.meltech.aerofiles.ui.ViewMode
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.robolectric.shadows.ShadowEnvironment
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowStatFs
import java.io.File

/**
 * Captures d'écran de l'app, rendues sur ordinateur avec un faux stockage.
 * Les images sont écrites dans docs/screenshots-android/.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var root: File

    /** Prépare le faux stockage avant le lancement de l'activité. */
    @get:Rule
    val chain: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            val dir = java.nio.file.Files.createTempDirectory("sdcard")
            ShadowEnvironment.setExternalStorageDirectory(dir)
            fr.meltech.aerofiles.data.FileRepository.accessOverride = true
            root = seed()
        }
    }).around(compose)

    private val outDir = File(System.getProperty("aero.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }

    private fun shot(name: String) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(600)
        captureScreenRoboImage(File(outDir, "$name.png").absolutePath)
    }

    private fun photo(file: File, hue: Int) {
        val bmp = Bitmap.createBitmap(480, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val colors = intArrayOf(
            android.graphics.Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.55f, 0.95f)),
            android.graphics.Color.HSVToColor(floatArrayOf((hue + 40f) % 360, 0.75f, 0.45f)),
        )
        canvas.drawRect(0f, 0f, 480f, 320f, Paint().apply { shader = LinearGradient(0f, 0f, 0f, 320f, colors, null, Shader.TileMode.CLAMP) })
        canvas.drawCircle(360f, 90f, 40f, Paint().apply { color = android.graphics.Color.argb(220, 255, 245, 200) })
        canvas.drawRect(0f, 230f, 480f, 320f, Paint().apply { color = android.graphics.Color.HSVToColor(floatArrayOf((hue + 90f) % 360, 0.6f, 0.35f)) })
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
    }

    private fun seed(): File {
        val root = Environment.getExternalStorageDirectory()
        fun dir(path: String) = File(root, path).apply { mkdirs() }
        fun file(path: String, size: Int) = File(root, path).apply { parentFile?.mkdirs(); writeBytes(ByteArray(size)) }
        listOf("Alarms", "Android", "Audiobooks", "DCIM/Camera", "Documents/Factures", "Documents/Projets", "Download",
            "Movies", "Music/Albums", "Pictures/Screenshots", "Podcasts", "Recordings").forEach { dir(it) }
        file("Download/Rapport annuel 2026.pdf", 2_480_000)
        file("Download/AERO-Files-presentation.pptx", 5_900_000)
        file("Download/budget-noel.xlsx", 48_000)
        file("Download/photos-vacances.zip", 84_000_000)
        file("Download/notes.txt", 2_300)
        file("Download/AeroFiles.apk", 19_200_000)
        file("Download/podcast-episode-12.mp3", 38_000_000)
        file("Download/video-anniversaire.mp4", 154_000_000)
        file("Documents/Contrat location.docx", 120_000)
        file("Documents/CV Meltech.pdf", 340_000)
        listOf(12, 200, 35, 160, 280, 90, 320, 60).forEachIndexed { i, hue ->
            photo(File(root, "DCIM/Camera/IMG_2026120${i}_1${i}4512.jpg"), hue)
        }
        photo(File(root, "Download/fond-ecran-aurore.jpg"), 150)
        // 128 Go dont 41 Go libres.
        ShadowStatFs.registerStats(root, 31_250_000, 10_000_000, 10_000_000)
        return root
    }

    private fun vm(): AppViewModel = ViewModelProvider(compose.activity)[AppViewModel::class.java]

    private fun skipSplash() {
        compose.mainClock.advanceTimeBy(3500)
        compose.waitForIdle()
    }

    @Test
    fun screenshots() {
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1200)
        captureScreenRoboImage(File(outDir, "01-demarrage.png").absolutePath)
        skipSplash()

        val model = vm()
        compose.runOnUiThread { model.recheckAccess(); model.refreshVolumes(); model.reloadAll() }
        Thread.sleep(400)
        compose.mainClock.advanceTimeBy(500)
        shot("02-stockage-interne")

        val window = model.activeWindow!!
        compose.runOnUiThread { model.navigate(window, Location.Folder(File(root, "Download").absolutePath)) }
        Thread.sleep(400)
        compose.mainClock.advanceTimeBy(300)
        compose.runOnUiThread {
            window.sort = SortSpec(SortKey.NAME)
            window.entries.firstOrNull { it.name.startsWith("Rapport") }?.let { model.select(window, it) }
        }
        shot("03-telechargements-details")

        compose.runOnUiThread {
            model.clearSelection(window)
            model.navigate(window, Location.Folder(File(root, "DCIM/Camera").absolutePath))
            model.updateViewMode(window, ViewMode.LARGE_ICONS)
        }
        Thread.sleep(800)
        compose.mainClock.advanceTimeBy(300)
        Thread.sleep(800)
        shot("04-photos-grandes-icones")

        compose.runOnUiThread {
            model.updateViewMode(window, ViewMode.DETAILS)
            model.navigate(window, Location.Computer)
        }
        Thread.sleep(300)
        shot("05-ordinateur")

        compose.runOnUiThread { model.startMenuOpen = true }
        shot("06-menu-demarrer")

        compose.runOnUiThread {
            model.startMenuOpen = false
            model.navigate(window, Location.Folder(File(root, "Download").absolutePath))
        }
        Thread.sleep(400)
        compose.mainClock.advanceTimeBy(300)
        compose.runOnUiThread {
            window.entries.firstOrNull { it.name.endsWith(".pdf") }?.let { model.dialog = DialogUi.Properties(it) }
        }
        Thread.sleep(300)
        shot("07-proprietes")

        compose.runOnUiThread {
            model.dialog = DialogUi.Personalization
        }
        shot("08-couleur-des-fenetres")

        compose.runOnUiThread {
            model.dialog = null
            model.updateGlassColor(2)
            model.updateViewMode(window, ViewMode.TILES)
        }
        Thread.sleep(500)
        shot("09-mosaiques-couleur-ciel")

        compose.runOnUiThread {
            model.updateGlassColor(0)
            model.updateViewMode(window, ViewMode.DETAILS)
            model.navigationPaneOpen = true
        }
        shot("10-volet-navigation")
    }
}
