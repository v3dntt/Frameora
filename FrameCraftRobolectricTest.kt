package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CompositionGuideType
import com.example.data.model.FilterCategory
import com.example.data.model.PhotoAdjustmentValues
import com.example.data.repository.ChallengeCatalog
import com.example.data.repository.FilterCatalog
import com.example.engine.CompositionAnalyzer
import com.example.engine.PhotoFilterEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FrameCraftRobolectricTest {

    @Test
    fun `app name matches FRAMEORA`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("FRAMEORA", context.getString(R.string.app_name))
    }

    @Test
    fun `filter catalog contains all 25 presets across 5 categories`() {
        assertEquals(25, FilterCatalog.allBuiltInPresets.size)
        assertEquals(5, FilterCatalog.presetsByCategory(FilterCategory.CINEMATIC).size)
        assertEquals(5, FilterCatalog.presetsByCategory(FilterCategory.FILM).size)
        assertEquals(6, FilterCatalog.presetsByCategory(FilterCategory.AESTHETIC).size)
        assertEquals(5, FilterCatalog.presetsByCategory(FilterCategory.STREET).size)
        assertEquals(4, FilterCatalog.presetsByCategory(FilterCategory.NATURAL).size)
    }

    @Test
    fun `challenge catalog has 12 unique complete assignments`() {
        val challenges = ChallengeCatalog.challenges
        assertEquals(12, challenges.size)
        assertEquals(12, challenges.map { it.id }.toSet().size)
        challenges.forEach { c ->
            assertTrue("Title blank for ${c.id}", c.title.isNotBlank())
            assertTrue("Subject blank for ${c.id}", c.subjectToPhotograph.isNotBlank())
            assertTrue("Angle blank for ${c.id}", c.cameraAngle.isNotBlank())
            assertTrue("Zoom blank for ${c.id}", c.suggestedZoom.isNotBlank())
            assertTrue("Lighting blank for ${c.id}", c.lightingSuggestion.isNotBlank())
            assertTrue("Instructions blank for ${c.id}", c.compositionInstructions.isNotBlank())
            assertNotNull("Missing recommended filter ${c.recommendedFilterId}", FilterCatalog.findById(c.recommendedFilterId))
        }
    }

    @Test
    fun `intensity scaling interpolates adjustments accurately`() {
        val base = PhotoAdjustmentValues(contrast = 0.4f, temperature = 0.2f, grain = 0.6f)
        val half = base.scaledBy(0.5f)
        assertEquals(0.2f, half.contrast, 0.001f)
        assertEquals(0.1f, half.temperature, 0.001f)
        assertEquals(0.3f, half.grain, 0.001f)
        assertTrue(base.scaledBy(0f).isNeutral())
    }

    @Test
    fun `monochrome filter removes color saturation`() {
        val source = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(220, 80, 40))
        }
        val noir = FilterCatalog.findById("monochrome")!!
        val out = PhotoFilterEngine.applyFilterSync(source, noir.adjustments, applyExpensivePixelEffects = false)
        val p = out.getPixel(8, 8)
        val r = Color.red(p)
        val g = Color.green(p)
        val b = Color.blue(p)
        assertTrue("Expected grayscale channels R=$r G=$g B=$b", abs(r - g) <= 2 && abs(g - b) <= 2)
    }

    @Test
    fun `cinematic warm shifts warm tone and vignette darkens corners`() {
        val source = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(140, 140, 140))
        }
        val warm = FilterCatalog.findById("cinematic_warm")!!
        val out = PhotoFilterEngine.applyFilterSync(source, warm.adjustments, applyExpensivePixelEffects = true)
        val center = out.getPixel(32, 32)
        val corner = out.getPixel(1, 1)
        assertTrue("Expected warm center R > B", Color.red(center) > Color.blue(center))
        assertTrue("Expected vignette corner darker than center", Color.red(corner) < Color.red(center))
        assertNotEquals(source.getPixel(32, 32), center)
    }

    @Test
    fun `composition analyzer returns honest framing and tilt guidance`() {
        val tiltHint = CompositionAnalyzer.evaluateComposition(
            guide = CompositionGuideType.RULE_OF_THIRDS,
            meanLum = 0.5f,
            clippedHighRatio = 0.02f,
            clippedLowRatio = 0.02f,
            horizBalance = 0.0f,
            topAvgLum = 0.5f,
            bottomAvgLum = 0.5f,
            tiltDegrees = 7.5f
        )
        assertFalse(tiltHint.isOptimal)
        assertTrue(tiltHint.message.contains("Straighten", ignoreCase = true))

        val highlightHint = CompositionAnalyzer.evaluateComposition(
            guide = CompositionGuideType.RULE_OF_THIRDS,
            meanLum = 0.72f,
            clippedHighRatio = 0.25f,
            clippedLowRatio = 0.0f,
            horizBalance = 0.0f,
            topAvgLum = 0.75f,
            bottomAvgLum = 0.65f,
            tiltDegrees = 0.5f
        )
        assertFalse(highlightHint.isOptimal)
        assertTrue(highlightHint.message.contains("EV", ignoreCase = true))

        val balanced = CompositionAnalyzer.evaluateComposition(
            guide = CompositionGuideType.SYMMETRY,
            meanLum = 0.48f,
            clippedHighRatio = 0.02f,
            clippedLowRatio = 0.02f,
            horizBalance = 0.04f,
            topAvgLum = 0.5f,
            bottomAvgLum = 0.46f,
            tiltDegrees = 0.4f
        )
        assertTrue(balanced.isOptimal)
    }

    @Test
    fun `ai scene json parser clamps boxes, zoom, and guards full-frame target`() {
        val raw = """
            {
              "sceneType": "Mountains",
              "primarySubject": "Snowy Ridge Peak",
              "foregroundElements": "Pine ridge silhouette",
              "backgroundElements": "Open amber sky",
              "whatToPhotograph": "Frame the lit ridge above the misty valley.",
              "compositionReason": "Shifts weight to the upper third for stronger depth.",
              "positioningAdvice": "Place the peak along the upper-right third.",
              "compositionRule": "Rule of Thirds",
              "cameraAngle": "Eye level with straight horizon",
              "distanceAdvice": "Hold current distance",
              "lightingNote": "Soft golden cross-light.",
              "recommendedZoom": 4.8,
              "suggestedFilterId": "golden_cinema",
              "subjectLeft": -0.2,
              "subjectTop": 0.2,
              "subjectRight": 0.6,
              "subjectBottom": 0.7,
              "targetLeft": 0.25,
              "targetTop": 0.15,
              "targetRight": 0.85,
              "targetBottom": 0.75
            }
        """.trimIndent()

        val parsed = com.example.ai.SceneCompositionAiRepository.parseRecommendationJson(raw)
        assertEquals("Mountains", parsed.sceneType)
        assertEquals("Snowy Ridge Peak", parsed.primarySubject)
        assertEquals("Pine ridge silhouette", parsed.foregroundElements)
        assertEquals("Open amber sky", parsed.backgroundElements)
        assertEquals("Shifts weight to the upper third for stronger depth.", parsed.compositionReason)
        assertEquals("Hold current distance", parsed.distanceAdvice)
        assertEquals(2.5f, parsed.recommendedZoom, 0.001f)
        assertEquals(0.0f, parsed.detectedSubjectBox.left, 0.001f)
        assertEquals(0.25f, parsed.targetFrame.left, 0.001f)
        assertNotNull(FilterCatalog.findById(parsed.suggestedFilterId))

        val fullFrameRaw = """
            {
              "sceneType": "Landscape",
              "primarySubject": "Valley",
              "targetLeft": 0.0,
              "targetTop": 0.0,
              "targetRight": 1.0,
              "targetBottom": 1.0
            }
        """.trimIndent()
        val guarded = com.example.ai.SceneCompositionAiRepository.parseRecommendationJson(fullFrameRaw)
        assertTrue("Expected degenerate full-frame target to be inset", guarded.targetFrame.width < 0.94f)
    }

    @Test
    fun `template tracker locates real shifted subject inside dual-channel visual grid`() {
        val w = 48
        val h = 64
        fun makeScene(cx: Int, cy: Int): com.example.engine.VisualGrid {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.rgb(38, 38, 38))
            // Draw a distinctive high-contrast asymmetric pattern centered at (cx, cy)
            for (y in (cy - 5)..(cy + 5)) {
                for (x in (cx - 4)..(cx + 4)) {
                    if (x in 0 until w && y in 0 until h) {
                        val lum = when {
                            x < cx && y < cy -> 242
                            x >= cx && y >= cy -> 192
                            else -> 92
                        }
                        bitmap.setPixel(x, y, Color.rgb(lum, lum, lum))
                    }
                }
            }
            return com.example.engine.CompositionTracker.buildGridFromBitmap(bitmap, w, h).also {
                bitmap.recycle()
            }
        }

        val initialGrid = makeScene(cx = 16, cy = 22)
        val initialBox = com.example.ai.NormalizedRect(
            left = 11f / w,
            top = 16f / h,
            right = 21f / w,
            bottom = 28f / h
        )
        val template = com.example.engine.CompositionTracker.extractTemplateFromGrid(
            grid = initialGrid,
            box = initialBox,
            subjectLabel = "Peak"
        )

        val movedGrid = makeScene(cx = 30, cy = 36)
        val match = com.example.engine.CompositionTracker.matchTemplateInGrid(movedGrid, template)
        assertTrue("Expected high dual-channel NCC confidence, got ${match.confidence}", match.confidence > 0.65f)
        assertTrue(
            "Expected tracked X near ${30f / w}, got ${match.box.centerX}",
            abs(match.box.centerX - 30f / w) < 0.10f
        )
        assertTrue(
            "Expected tracked Y near ${36f / h}, got ${match.box.centerY}",
            abs(match.box.centerY - 36f / h) < 0.10f
        )
    }

    @Test
    fun `composition tracker produces accurate directional guidance and perfect framing`() {
        val target = com.example.ai.NormalizedRect(0.25f, 0.25f, 0.75f, 0.75f)

        val aligned = com.example.engine.CompositionTracker.evaluateTrackingMatch(
            trackedBox = com.example.ai.NormalizedRect(0.32f, 0.32f, 0.68f, 0.68f),
            targetFrame = target,
            confidence = 0.85f,
            visualSimilarity = 0.88f,
            currentZoom = 1.5f,
            recommendedZoom = 1.5f,
            horizonRollDegrees = 0.3f,
            subjectLabel = "Flower"
        )
        assertTrue("Expected >= 82%, got ${aligned.matchPercent}", aligned.matchPercent >= 82)
        assertTrue(aligned.isPerfectFraming)
        assertEquals("PERFECT FRAME. READY TO CAPTURE.", aligned.guidance)

        val offLeft = com.example.engine.CompositionTracker.evaluateTrackingMatch(
            trackedBox = com.example.ai.NormalizedRect(0.05f, 0.32f, 0.35f, 0.68f),
            targetFrame = target,
            confidence = 0.80f,
            visualSimilarity = 0.55f,
            currentZoom = 1.0f,
            recommendedZoom = 1.0f,
            horizonRollDegrees = 0.0f,
            subjectLabel = "Building"
        )
        assertFalse(offLeft.isPerfectFraming)
        assertEquals("Move slightly to the left.", offLeft.guidance)

        val needsZoom = com.example.engine.CompositionTracker.evaluateTrackingMatch(
            trackedBox = com.example.ai.NormalizedRect(0.35f, 0.35f, 0.65f, 0.65f),
            targetFrame = target,
            confidence = 0.80f,
            visualSimilarity = 0.70f,
            currentZoom = 1.0f,
            recommendedZoom = 2.0f,
            horizonRollDegrees = 0.0f,
            subjectLabel = "Tree"
        )
        assertEquals("Zoom in.", needsZoom.guidance)

        val tooClose = com.example.engine.CompositionTracker.evaluateTrackingMatch(
            trackedBox = com.example.ai.NormalizedRect(0.05f, 0.05f, 0.95f, 0.95f),
            targetFrame = target,
            confidence = 0.80f,
            visualSimilarity = 0.45f,
            currentZoom = 1.0f,
            recommendedZoom = 1.0f,
            horizonRollDegrees = 0.0f,
            subjectLabel = "Monument"
        )
        assertFalse(tooClose.isPerfectFraming)
        assertEquals("Move farther from the subject.", tooClose.guidance)
    }
}
