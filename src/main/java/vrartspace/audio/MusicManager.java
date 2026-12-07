package vrartspace.audio;

import javafx.application.Platform;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import vrartspace.config.AppConfig;
import vrartspace.database.MusicDAO;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages peaceful background music playlist playback, track switching, looping,
 * and real-time volume application (supporting both WAV via Java Sound and MP3/M4A via JavaFX MediaPlayer).
 */
public class MusicManager {

    private final AudioSettings settings;
    private final List<MusicDAO.MusicTrack> playlist = new ArrayList<>();
    private int currentIndex = 0;

    private Clip wavClip;
    private MediaPlayer fxMediaPlayer;
    private volatile boolean playing = false;
    private volatile boolean paused = false;
    private volatile double appliedVolume;
    private Runnable onStateChanged;

    public MusicManager(AudioSettings settings) {
        this.settings = settings;
        this.appliedVolume = settings.isMusicMuted() ? 0.0 : settings.getMusicVolume();
    }

    public void setOnStateChanged(Runnable onStateChanged) {
        this.onStateChanged = onStateChanged;
    }

    public synchronized void loadTracks(List<MusicDAO.MusicTrack> tracks) {
        playlist.clear();
        if (tracks != null) {
            playlist.addAll(tracks);
        }
        currentIndex = 0;
    }

    public synchronized void play() {
        if (playlist.isEmpty()) {
            return;
        }
        if (paused) {
            resume();
            return;
        }
        stopInternal();
        playTrackAt(currentIndex);
    }

    public synchronized void pause() {
        if (!playing || paused) {
            return;
        }
        paused = true;
        playing = false;
        if (wavClip != null && wavClip.isRunning()) {
            wavClip.stop();
        }
        if (fxMediaPlayer != null) {
            Platform.runLater(() -> fxMediaPlayer.pause());
        }
        notifyChanged();
    }

    public synchronized void resume() {
        if (!paused) {
            if (!playing) {
                play();
            }
            return;
        }
        paused = false;
        playing = true;
        if (wavClip != null) {
            applyVolumeToClip(wavClip, appliedVolume);
            wavClip.start();
        }
        if (fxMediaPlayer != null) {
            Platform.runLater(() -> {
                fxMediaPlayer.setVolume(appliedVolume);
                fxMediaPlayer.play();
            });
        }
        notifyChanged();
    }

    public synchronized void stop() {
        stopInternal();
        paused = false;
        playing = false;
        notifyChanged();
    }

    public synchronized void nextTrack() {
        if (playlist.isEmpty()) {
            return;
        }
        currentIndex = (currentIndex + 1) % playlist.size();
        paused = false;
        stopInternal();
        playTrackAt(currentIndex);
    }

    public synchronized void previousTrack() {
        if (playlist.isEmpty()) {
            return;
        }
        currentIndex = (currentIndex - 1 + playlist.size()) % playlist.size();
        paused = false;
        stopInternal();
        playTrackAt(currentIndex);
    }

    public synchronized void selectTrackForRoom(int roomId) {
        for (int i = 0; i < playlist.size(); i++) {
            Integer trackRoom = playlist.get(i).roomId();
            if (trackRoom != null && trackRoom == roomId) {
                if (i != currentIndex) {
                    currentIndex = i;
                    if (playing) {
                        stopInternal();
                        playTrackAt(currentIndex);
                    }
                }
                return;
            }
        }
    }

    public void applyEffectiveVolume(double volume) {
        this.appliedVolume = Math.max(0.0, Math.min(1.0, volume));
        if (wavClip != null) {
            applyVolumeToClip(wavClip, this.appliedVolume);
        }
        if (fxMediaPlayer != null) {
            final double v = this.appliedVolume;
            Platform.runLater(() -> {
                if (fxMediaPlayer != null) {
                    fxMediaPlayer.setVolume(v);
                }
            });
        }
    }

    public boolean isPlaying() {
        return playing;
    }

    public boolean isPaused() {
        return paused;
    }

    public String getCurrentTrackName() {
        if (playlist.isEmpty() || currentIndex < 0 || currentIndex >= playlist.size()) {
            return "No music tracks available";
        }
        return playlist.get(currentIndex).trackName();
    }

    private void playTrackAt(int index) {
        if (index < 0 || index >= playlist.size()) {
            return;
        }
        MusicDAO.MusicTrack track = playlist.get(index);
        Path resolved = AppConfig.resolvePath(track.filePath());
        if (resolved == null || !Files.exists(resolved)) {
            System.err.println("Music file missing (handled gracefully): " + track.filePath());
            playing = false;
            notifyChanged();
            return;
        }

        String lower = resolved.getFileName().toString().toLowerCase();
        if (lower.endsWith(".wav") || lower.endsWith(".aiff")) {
            playWav(resolved);
        } else {
            playWithJavaFx(resolved);
        }
    }

    private void playWav(Path file) {
        try {
            AudioInputStream ais = AudioSystem.getAudioInputStream(file.toFile());
            wavClip = AudioSystem.getClip();
            wavClip.open(ais);
            applyVolumeToClip(wavClip, appliedVolume);
            wavClip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP && playing && !paused) {
                    if (wavClip != null && wavClip.getFramePosition() >= wavClip.getFrameLength() - 1) {
                        if (settings.isMusicLooping() && playlist.size() == 1) {
                            wavClip.setFramePosition(0);
                            wavClip.start();
                        } else if (settings.isMusicLooping() || currentIndex < playlist.size() - 1) {
                            nextTrack();
                        } else {
                            playing = false;
                            notifyChanged();
                        }
                    }
                }
            });
            playing = true;
            paused = false;
            wavClip.start();
            notifyChanged();
        } catch (Exception e) {
            System.err.println("Failed to play WAV track " + file + ": " + e.getMessage());
            playing = false;
            notifyChanged();
        }
    }

    private void playWithJavaFx(Path file) {
        Platform.runLater(() -> {
            try {
                Media media = new Media(file.toUri().toString());
                fxMediaPlayer = new MediaPlayer(media);
                fxMediaPlayer.setVolume(appliedVolume);
                fxMediaPlayer.setOnEndOfMedia(() -> {
                    if (settings.isMusicLooping() || currentIndex < playlist.size() - 1) {
                        nextTrack();
                    } else {
                        playing = false;
                        notifyChanged();
                    }
                });
                fxMediaPlayer.setOnError(() -> {
                    System.err.println("MediaPlayer error for " + file);
                    playing = false;
                    notifyChanged();
                });
                playing = true;
                paused = false;
                fxMediaPlayer.play();
                notifyChanged();
            } catch (Exception e) {
                System.err.println("Failed to play media track " + file + ": " + e.getMessage());
                playing = false;
                notifyChanged();
            }
        });
    }

    private void stopInternal() {
        if (wavClip != null) {
            try {
                wavClip.stop();
                wavClip.close();
            } catch (Exception ignored) {
            }
            wavClip = null;
        }
        if (fxMediaPlayer != null) {
            MediaPlayer old = fxMediaPlayer;
            fxMediaPlayer = null;
            Platform.runLater(() -> {
                try {
                    old.stop();
                    old.dispose();
                } catch (Exception ignored) {
                }
            });
        }
    }

    private void applyVolumeToClip(Clip clip, double linearVolume) {
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            if (linearVolume <= 0.0001) {
                gain.setValue(gain.getMinimum());
            } else {
                float db = (float) (20.0 * Math.log10(linearVolume));
                db = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db));
                gain.setValue(db);
            }
        }
    }

    private void notifyChanged() {
        if (onStateChanged != null) {
            onStateChanged.run();
        }
    }

    public void shutdown() {
        stopInternal();
    }
}
