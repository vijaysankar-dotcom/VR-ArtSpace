package vrartspace;

import org.junit.jupiter.api.Test;
import vrartspace.artwork.ArtworkProximityDetector;
import vrartspace.artwork.Painting;
import vrartspace.audio.VoiceLanguage;
import vrartspace.museum.MuseumSceneManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProximityDetectorTest {

    @Test
    void selectsClosestPaintingAndPreventsDuplicateNarration() {
        Painting p1 = new Painting(1, "Mona Lisa", "Leonardo da Vinci", "1503", "Renaissance",
                "Desc", "Hist", "Fact", "a.jpg", 1, true);
        Painting p2 = new Painting(2, "The Last Supper", "Leonardo da Vinci", "1495", "Renaissance",
                "Desc", "Hist", "Fact", "b.jpg", 1, true);

        List<ArtworkProximityDetector.ExhibitAnchor> anchors = List.of(
                new ArtworkProximityDetector.ExhibitAnchor(p1, 0f, 2f, 0f),
                new ArtworkProximityDetector.ExhibitAnchor(p2, 3f, 2f, 0f)
        );

        ArtworkProximityDetector detector = new ArtworkProximityDetector();

        // Enter p1 zone
        var r1 = detector.update(0.5f, 1.75f, 0.5f, anchors, 4.0f, 10_000L, true, false, 1000L);
        assertEquals(p1, r1.nearbyPainting());
        assertTrue(r1.newlyEntered());
        assertTrue(r1.shouldAutoNarrate());

        // Stand in same spot -> no duplicate auto-narration
        var r2 = detector.update(0.6f, 1.75f, 0.5f, anchors, 4.0f, 10_000L, true, false, 2000L);
        assertEquals(p1, r2.nearbyPainting());
        assertFalse(r2.newlyEntered());
        assertFalse(r2.shouldAutoNarrate());
        assertFalse(r2.exitedZone());

        // Move directly toward next painting (p2) while p1 was active -> exitedZone is true so previous voice stops
        var rSwitch = detector.update(2.8f, 1.75f, 0.0f, anchors, 4.0f, 10_000L, true, true, 2500L);
        assertEquals(p2, rSwitch.nearbyPainting());
        assertTrue(rSwitch.newlyEntered());
        assertTrue(rSwitch.exitedZone());
        assertTrue(rSwitch.shouldAutoNarrate());

        // Walk out of range -> exitedZone is true
        var rExit = detector.update(20f, 1.75f, 20f, anchors, 4.0f, 10_000L, true, false, 3000L);
        assertNull(rExit.nearbyPainting());
        assertTrue(rExit.exitedZone());

        // Re-enter p1 before cooldown -> no auto-narration
        var r3 = detector.update(0.5f, 1.75f, 0.5f, anchors, 4.0f, 10_000L, true, false, 5000L);
        assertTrue(r3.newlyEntered());
        assertFalse(r3.shouldAutoNarrate());

        // Re-enter p1 after cooldown -> triggers auto-narration
        detector.update(20f, 1.75f, 20f, anchors, 4.0f, 10_000L, true, false, 12000L);
        var r4 = detector.update(0.5f, 1.75f, 0.5f, anchors, 4.0f, 10_000L, true, false, 15000L);
        assertTrue(r4.shouldAutoNarrate());
    }

    @Test
    void bitmapSanitizerPreservesHyphenInYearRangesAndNarrationAdaptsToLanguage() {
        assertEquals("c. 1914-1926", MuseumSceneManager.sanitizeBitmapText("c. 1914\u20131926"));
        assertEquals("1435-1521", MuseumSceneManager.sanitizeBitmapText("1435\u20141521"));

        Painting mona = new Painting(1, "Mona Lisa", "Leonardo da Vinci", "c. 1503-1519", "High Renaissance",
                "Portrait.", "History.", "Fact.", "a.jpg", 1, true);
        String eraUs = mona.buildNarrationScript(VoiceLanguage.EN_US, true, "Florence, Italy");
        assertTrue(eraUs.contains("Florence, Italy"));
        assertTrue(eraUs.contains("Right before your eyes"));
        String eraGb = mona.buildNarrationScript(VoiceLanguage.EN_GB, true, "Florence, Italy");
        assertTrue(eraGb.contains("Welcome to Florence, Italy"));
        assertTrue(eraGb.contains("Before you"));
    }
}
