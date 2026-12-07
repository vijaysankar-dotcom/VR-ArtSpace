package vrartspace.audio;

import vrartspace.artwork.Painting;
import vrartspace.database.MusicDAO;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Centralized AudioManager coordinating background music, voice narration,
 * and the Smart Audio Priority System (automatic music ducking and smooth restoration).
 */
public class AudioManager {

    private final AudioSettings settings;
    private final MusicManager musicManager;
    private final VoiceAssistant voiceAssistant;
    private final AudioPriorityManager priorityManager;
    private final List<Runnable> stateListeners = new CopyOnWriteArrayList<>();

    public AudioManager(AudioSettings settings) {
        this.settings = settings;
        this.musicManager = new MusicManager(settings);
        this.voiceAssistant = new VoiceAssistant(settings);
        this.priorityManager = new AudioPriorityManager(settings, musicManager::applyEffectiveVolume);

        this.musicManager.setOnStateChanged(this::notifyStateListeners);
        this.voiceAssistant.setListener(new VoiceAssistant.Listener() {
            @Override
            public void onStarted(Painting painting) {
                priorityManager.onNarrationStarted();
                notifyStateListeners();
            }

            @Override
            public void onPaused(Painting painting) {
                priorityManager.onNarrationPaused();
                notifyStateListeners();
            }

            @Override
            public void onResumed(Painting painting) {
                priorityManager.onNarrationResumed();
                notifyStateListeners();
            }

            @Override
            public void onFinishedOrStopped(Painting painting) {
                priorityManager.onNarrationFinishedOrStopped();
                notifyStateListeners();
            }

            @Override
            public void onError(String message) {
                System.err.println(message);
                priorityManager.onNarrationFinishedOrStopped();
                notifyStateListeners();
            }
        });
    }

    public void initializeMusic(List<MusicDAO.MusicTrack> tracks) {
        musicManager.loadTracks(tracks);
        musicManager.applyEffectiveVolume(priorityManager.computeTargetMusicVolume());
    }

    public void addStateListener(Runnable listener) {
        stateListeners.add(listener);
    }

    public void removeStateListener(Runnable listener) {
        stateListeners.remove(listener);
    }

    private void notifyStateListeners() {
        for (Runnable r : stateListeners) {
            try {
                r.run();
            } catch (Exception ignored) {
            }
        }
    }

    // --- Music Controls ---

    public void playMusic() {
        musicManager.play();
    }

    public void pauseMusic() {
        musicManager.pause();
    }

    public void resumeMusic() {
        musicManager.resume();
    }

    public void stopMusic() {
        musicManager.stop();
    }

    public void nextTrack() {
        musicManager.nextTrack();
    }

    public void previousTrack() {
        musicManager.previousTrack();
    }

    public void onRoomEntered(int roomId) {
        // Only switch room track if user hasn't manually paused/stopped, or keep playing smoothly
        // Here we leave music uninterrupted unless room-specific switching is desired
        notifyStateListeners();
    }

    public void setMusicVolume(double volume) {
        settings.setMusicVolume(volume);
        priorityManager.onUserMusicVolumeChanged();
        notifyStateListeners();
    }

    public void setMusicMuted(boolean muted) {
        settings.setMusicMuted(muted);
        priorityManager.onMusicMuteChanged();
        notifyStateListeners();
    }

    public void setMusicLooping(boolean looping) {
        settings.setMusicLooping(looping);
        notifyStateListeners();
    }

    // --- Voice Assistant Controls ---

    public void narratePainting(Painting painting) {
        if (!settings.isVoiceEnabled()) {
            return;
        }
        voiceAssistant.narrate(painting);
    }

    public void narratePaintingInEra(Painting painting, String eraPlace) {
        if (!settings.isVoiceEnabled()) {
            return;
        }
        voiceAssistant.narrate(painting, true, eraPlace);
    }

    public void setVoiceLanguage(VoiceLanguage language) {
        settings.setVoiceLanguage(language);
        notifyStateListeners();
    }

    public void pauseNarration() {
        voiceAssistant.pause();
    }

    public void resumeNarration() {
        voiceAssistant.resume();
    }

    public void stopNarration() {
        voiceAssistant.stop();
    }

    public void replayNarration() {
        if (settings.isVoiceEnabled()) {
            voiceAssistant.replay();
        }
    }

    public void setVoiceEnabled(boolean enabled) {
        settings.setVoiceEnabled(enabled);
        if (!enabled) {
            voiceAssistant.stop();
        }
        notifyStateListeners();
    }

    public void setAutoNarrationEnabled(boolean enabled) {
        settings.setAutoNarrationEnabled(enabled);
        notifyStateListeners();
    }

    public void setVoiceVolume(double volume) {
        settings.setVoiceVolume(volume);
        voiceAssistant.updateVolume();
        notifyStateListeners();
    }

    // --- Accessors ---

    public AudioSettings getSettings() {
        return settings;
    }

    public MusicManager getMusicManager() {
        return musicManager;
    }

    public VoiceAssistant getVoiceAssistant() {
        return voiceAssistant;
    }

    public AudioPriorityManager getPriorityManager() {
        return priorityManager;
    }

    public void shutdown() {
        voiceAssistant.shutdown();
        musicManager.shutdown();
        priorityManager.shutdown();
    }
}
