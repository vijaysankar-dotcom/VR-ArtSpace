package vrartspace.audio;

import vrartspace.artwork.Painting;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Offline-capable Voice Assistant using Windows SAPI SpeechSynthesizer rendered to WAV
 * and played via Java Sound Clip for exact pause, resume, stop, volume, and end-detection control.
 * Falls back gracefully if SAPI is unavailable.
 */
public class VoiceAssistant {

    public interface Listener {
        void onStarted(Painting painting);
        void onPaused(Painting painting);
        void onResumed(Painting painting);
        void onFinishedOrStopped(Painting painting);
        void onError(String message);
    }

    private final AudioSettings settings;
    private final ExecutorService synthesisExecutor;

    private volatile Clip voiceClip;
    private volatile Painting currentPainting;
    private volatile Painting lastPainting;
    private volatile boolean speaking = false;
    private volatile boolean paused = false;
    private volatile long generationId = 0;
    private volatile Set<String> installedCultures;
    private Listener listener;

    public VoiceAssistant(AudioSettings settings) {
        this.settings = settings;
        this.synthesisExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "vrartspace-tts");
            t.setDaemon(true);
            return t;
        });
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public synchronized void narrate(Painting painting) {
        narrate(painting, false, "");
    }

    public synchronized void narrate(Painting painting, boolean inHistoricalEra, String eraPlace) {
        if (painting == null || !settings.isVoiceEnabled()) {
            return;
        }
        stop(); // Prevent overlapping narrations
        final long myGen = ++generationId;
        this.currentPainting = painting;
        this.lastPainting = painting;
        this.speaking = true;
        this.paused = false;

        if (listener != null) {
            listener.onStarted(painting);
        }

        final VoiceLanguage lang = settings.getVoiceLanguage();
        synthesisExecutor.submit(() -> {
            boolean nativeAvail = isCultureInstalled(lang.getCultureTag());
            String script = painting.buildNarrationScript(lang, inHistoricalEra, eraPlace, nativeAvail);
            synthesizeAndPlay(painting, script, lang.getCultureTag(), myGen);
        });
    }

    public synchronized void pause() {
        if (!speaking || paused) {
            return;
        }
        paused = true;
        if (voiceClip != null && voiceClip.isRunning()) {
            voiceClip.stop();
        }
        if (listener != null) {
            listener.onPaused(currentPainting);
        }
    }

    public synchronized void resume() {
        if (!speaking || !paused) {
            return;
        }
        paused = false;
        if (voiceClip != null) {
            applyVoiceVolume(voiceClip, settings.getVoiceVolume());
            voiceClip.start();
        }
        if (listener != null) {
            listener.onResumed(currentPainting);
        }
    }

    public synchronized void stop() {
        generationId++;
        boolean wasActive = speaking || paused;
        Painting finished = currentPainting;
        speaking = false;
        paused = false;
        currentPainting = null;

        if (voiceClip != null) {
            try {
                voiceClip.stop();
                voiceClip.close();
            } catch (Exception ignored) {
            }
            voiceClip = null;
        }
        if (wasActive && listener != null) {
            listener.onFinishedOrStopped(finished);
        }
    }

    public synchronized void replay() {
        if (lastPainting != null) {
            narrate(lastPainting);
        }
    }

    public void updateVolume() {
        if (voiceClip != null) {
            applyVoiceVolume(voiceClip, settings.getVoiceVolume());
        }
    }

    public boolean isSpeaking() {
        return speaking && !paused;
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isActive() {
        return speaking || paused;
    }

    public Painting getCurrentPainting() {
        return currentPainting;
    }

    public Painting getLastPainting() {
        return lastPainting;
    }

    private void synthesizeAndPlay(Painting painting, String script, String cultureTag, long myGen) {
        Path tempWav = null;
        try {
            tempWav = Files.createTempFile("vrartspace_tts_", ".wav");
            boolean synthesized = synthesizeWithWindowsSapi(script, cultureTag, tempWav);
            if (myGen != generationId) {
                Files.deleteIfExists(tempWav);
                return;
            }
            if (!synthesized || !Files.exists(tempWav) || Files.size(tempWav) <= 44) {
                // Graceful fallback: timed narration hold so audio ducking & restoration still work cleanly
                Thread.sleep(3500);
                finishNaturally(painting, myGen);
                return;
            }

            AudioInputStream ais = AudioSystem.getAudioInputStream(tempWav.toFile());
            Clip clip = AudioSystem.getClip();
            clip.open(ais);
            applyVoiceVolume(clip, settings.getVoiceVolume());

            final Path wavToDelete = tempWav;
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    if (myGen == generationId && !paused && clip.getFramePosition() >= clip.getFrameLength() - 1) {
                        try {
                            clip.close();
                            ais.close();
                            Files.deleteIfExists(wavToDelete);
                        } catch (Exception ignored) {
                        }
                        finishNaturally(painting, myGen);
                    }
                }
            });

            if (myGen != generationId) {
                clip.close();
                ais.close();
                Files.deleteIfExists(tempWav);
                return;
            }
            this.voiceClip = clip;
            clip.start();
        } catch (Exception e) {
            if (tempWav != null) {
                try {
                    Files.deleteIfExists(tempWav);
                } catch (Exception ignored) {
                }
            }
            if (listener != null) {
                listener.onError("Voice assistant fallback: " + e.getMessage());
            }
            finishNaturally(painting, myGen);
        }
    }

    private synchronized void finishNaturally(Painting painting, long myGen) {
        if (myGen != generationId) {
            return;
        }
        speaking = false;
        paused = false;
        currentPainting = null;
        voiceClip = null;
        if (listener != null) {
            listener.onFinishedOrStopped(painting);
        }
    }

    public boolean isCultureInstalled(String cultureTag) {
        if (cultureTag == null || cultureTag.isBlank()) {
            return false;
        }
        Set<String> cultures = getInstalledCultures();
        return cultures.contains(cultureTag.toLowerCase());
    }

    private Set<String> getInstalledCultures() {
        if (installedCultures != null) {
            return installedCultures;
        }
        Set<String> found = new HashSet<>();
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            try {
                String ps = "Add-Type -AssemblyName System.Speech; " +
                        "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                        "$s.GetInstalledVoices() | Where-Object { $_.Enabled } | ForEach-Object { $_.VoiceInfo.Culture.Name }; " +
                        "$s.Dispose()";
                String encoded = Base64.getEncoder().encodeToString(ps.getBytes(StandardCharsets.UTF_16LE));
                Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-EncodedCommand", encoded)
                        .redirectErrorStream(true)
                        .start();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        String trimmed = line.trim().toLowerCase();
                        if (!trimmed.isEmpty()) {
                            found.add(trimmed);
                        }
                    }
                }
                p.waitFor(10, TimeUnit.SECONDS);
            } catch (Exception ignored) {
            }
        }
        installedCultures = found;
        return found;
    }

    private boolean synthesizeWithWindowsSapi(String text, String cultureTag, Path outputWav) {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win")) {
            return false;
        }
        try {
            String safeText = text.replace("'", "''");
            String safePath = outputWav.toAbsolutePath().toString().replace("'", "''");
            String safeCulture = (cultureTag == null || cultureTag.isBlank()) ? "en-US" : cultureTag.replace("'", "");
            String psScript =
                    "Add-Type -AssemblyName System.Speech; " +
                    "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                    "try { " +
                    "  $ci = [System.Globalization.CultureInfo]::GetCultureInfo('" + safeCulture + "'); " +
                    "  $match = $s.GetInstalledVoices($ci) | Where-Object { $_.Enabled } | Select-Object -First 1; " +
                    "  if ($match) { $s.SelectVoice($match.VoiceInfo.Name) } " +
                    "  else { $s.SelectVoiceByHints([System.Speech.Synthesis.VoiceGender]::NotSet, [System.Speech.Synthesis.VoiceAge]::NotSet, 0, $ci) } " +
                    "} catch { } " +
                    "$s.Rate = -1; " +
                    "$s.SetOutputToWaveFile('" + safePath + "'); " +
                    "$s.Speak('" + safeText + "'); " +
                    "$s.Dispose();";
            String encoded = Base64.getEncoder().encodeToString(psScript.getBytes(StandardCharsets.UTF_16LE));
            Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                    "-EncodedCommand", encoded)
                    .redirectErrorStream(true)
                    .start();
            boolean completed = process.waitFor(25, TimeUnit.SECONDS);
            if (!completed) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void applyVoiceVolume(Clip clip, double linearVolume) {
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

    public void shutdown() {
        stop();
        synthesisExecutor.shutdownNow();
    }
}
