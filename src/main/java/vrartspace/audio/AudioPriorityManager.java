package vrartspace.audio;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleConsumer;

/**
 * Modular Smart Audio Priority Manager.
 * Enforces the strict rule that voice narration always takes priority over background music
 * via smooth audio ducking and smooth volume restoration.
 */
public class AudioPriorityManager {

    public enum NarrationState {
        IDLE,
        SPEAKING,
        PAUSED
    }

    private static final long STEP_INTERVAL_MS = 30L;

    private final AudioSettings settings;
    private final DoubleConsumer musicVolumeApplier;
    private final ScheduledExecutorService faderExecutor;

    private volatile NarrationState narrationState = NarrationState.IDLE;
    private volatile double currentEffectiveMusicVolume;
    private volatile boolean duckingActive = false;

    private ScheduledFuture<?> activeFadeTask;

    public AudioPriorityManager(AudioSettings settings, DoubleConsumer musicVolumeApplier) {
        this.settings = settings;
        this.musicVolumeApplier = musicVolumeApplier;
        this.currentEffectiveMusicVolume = settings.isMusicMuted() ? 0.0 : settings.getMusicVolume();
        this.faderExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "vrartspace-audio-fader");
            t.setDaemon(true);
            return t;
        });
    }

    public synchronized void onNarrationStarted() {
        narrationState = NarrationState.SPEAKING;
        duckingActive = true;
        fadeToTarget(computeTargetMusicVolume(), settings.getDuckFadeMs());
    }

    public synchronized void onNarrationPaused() {
        if (narrationState == NarrationState.SPEAKING) {
            narrationState = NarrationState.PAUSED;
            duckingActive = true;
            // Keep background music low while narration is paused
            fadeToTarget(computeTargetMusicVolume(), settings.getDuckFadeMs());
        }
    }

    public synchronized void onNarrationResumed() {
        if (narrationState == NarrationState.PAUSED) {
            narrationState = NarrationState.SPEAKING;
            duckingActive = true;
            fadeToTarget(computeTargetMusicVolume(), settings.getDuckFadeMs());
        }
    }

    public synchronized void onNarrationFinishedOrStopped() {
        narrationState = NarrationState.IDLE;
        duckingActive = false;
        fadeToTarget(computeTargetMusicVolume(), settings.getRestoreFadeMs());
    }

    public synchronized void onUserMusicVolumeChanged() {
        // Immediately update smoothly toward the appropriate target (ducked if speaking/paused, normal if idle)
        fadeToTarget(computeTargetMusicVolume(), 120L);
    }

    public synchronized void onMusicMuteChanged() {
        if (settings.isMusicMuted()) {
            cancelFade();
            currentEffectiveMusicVolume = 0.0;
            musicVolumeApplier.accept(0.0);
        } else {
            fadeToTarget(computeTargetMusicVolume(), 250L);
        }
    }

    /**
     * Computes the target music volume based on mute state, narration state, and user preference.
     */
    public double computeTargetMusicVolume() {
        if (settings.isMusicMuted()) {
            return 0.0;
        }
        double base = settings.getMusicVolume();
        if (narrationState == NarrationState.SPEAKING || narrationState == NarrationState.PAUSED) {
            return base * settings.getDuckedMusicRatio();
        }
        return base;
    }

    public NarrationState getNarrationState() {
        return narrationState;
    }

    public boolean isDuckingActive() {
        return duckingActive;
    }

    public double getCurrentEffectiveMusicVolume() {
        return currentEffectiveMusicVolume;
    }

    private void fadeToTarget(double targetVolume, long durationMs) {
        cancelFade();
        final double startVolume = currentEffectiveMusicVolume;
        if (Math.abs(targetVolume - startVolume) < 0.001) {
            currentEffectiveMusicVolume = targetVolume;
            musicVolumeApplier.accept(targetVolume);
            return;
        }
        final int steps = Math.max(1, (int) (durationMs / STEP_INTERVAL_MS));
        final int[] stepCounter = {0};

        activeFadeTask = faderExecutor.scheduleAtFixedRate(() -> {
            int step = ++stepCounter[0];
            double t = Math.min(1.0, (double) step / steps);
            // Smooth ease-in-out curve
            double eased = t * t * (3.0 - 2.0 * t);
            double nextVol = startVolume + (targetVolume - startVolume) * eased;
            currentEffectiveMusicVolume = nextVol;
            musicVolumeApplier.accept(nextVol);
            if (step >= steps) {
                currentEffectiveMusicVolume = targetVolume;
                musicVolumeApplier.accept(targetVolume);
                cancelFade();
            }
        }, 0, STEP_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    private void cancelFade() {
        if (activeFadeTask != null && !activeFadeTask.isDone()) {
            activeFadeTask.cancel(false);
        }
    }

    public void shutdown() {
        cancelFade();
        faderExecutor.shutdownNow();
    }
}
