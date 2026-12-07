package vrartspace;

import org.junit.jupiter.api.Test;
import vrartspace.audio.AudioPriorityManager;
import vrartspace.audio.AudioSettings;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AudioPriorityManagerTest {

    @Test
    void musicDucksDuringNarrationAndRestoresAfterward() throws InterruptedException {
        AudioSettings settings = new AudioSettings();
        settings.setMusicVolume(0.40);
        settings.setDuckedMusicRatio(0.05);
        settings.setDuckFadeMs(60);
        settings.setRestoreFadeMs(60);

        AtomicReference<Double> lastApplied = new AtomicReference<>(0.40);
        AudioPriorityManager pm = new AudioPriorityManager(settings, lastApplied::set);

        assertEquals(0.40, pm.computeTargetMusicVolume(), 0.001);
        assertFalse(pm.isDuckingActive());

        // Start narration -> music must duck to 5% of 0.40 = 0.02
        pm.onNarrationStarted();
        assertTrue(pm.isDuckingActive());
        assertEquals(0.02, pm.computeTargetMusicVolume(), 0.001);
        Thread.sleep(150);
        assertTrue(lastApplied.get() <= 0.03, "Expected ducked volume <= 0.03, got " + lastApplied.get());

        // Pause narration -> music must remain ducked
        pm.onNarrationPaused();
        assertEquals(0.02, pm.computeTargetMusicVolume(), 0.001);

        // Finish narration -> music must restore to 0.40
        pm.onNarrationFinishedOrStopped();
        assertFalse(pm.isDuckingActive());
        assertEquals(0.40, pm.computeTargetMusicVolume(), 0.001);
        Thread.sleep(160);
        assertEquals(0.40, lastApplied.get(), 0.01);

        pm.shutdown();
    }

    @Test
    void musicMuteIsAlwaysRespectedEvenAfterNarration() {
        AudioSettings settings = new AudioSettings();
        settings.setMusicVolume(0.30);
        settings.setMusicMuted(true);

        AtomicReference<Double> lastApplied = new AtomicReference<>(0.0);
        AudioPriorityManager pm = new AudioPriorityManager(settings, lastApplied::set);

        pm.onMusicMuteChanged();
        assertEquals(0.0, pm.computeTargetMusicVolume(), 0.0001);

        pm.onNarrationStarted();
        assertEquals(0.0, pm.computeTargetMusicVolume(), 0.0001);

        pm.onNarrationFinishedOrStopped();
        assertEquals(0.0, pm.computeTargetMusicVolume(), 0.0001);

        pm.shutdown();
    }
}
