package vrartspace.audio;

import vrartspace.config.AppConfig;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generates gentle, calming instrumental WAV tracks on first startup if the music folders
 * do not yet contain audio files, ensuring peaceful background music works out of the box.
 */
public final class AmbientMusicSynthesizer {

    private static final float SAMPLE_RATE = 44100f;

    private AmbientMusicSynthesizer() {
    }

    public static void ensureDefaultTracksExist() {
        AppConfig.ensureDirectories();
        generateIfMissing(AppConfig.MUSIC_PIANO_DIR.resolve("morning_mist.wav"),
                new double[]{261.63, 329.63, 392.00, 493.88, 523.25, 392.00, 329.63, 293.66}, 18);
        generateIfMissing(AppConfig.MUSIC_AMBIENT_DIR.resolve("gentle_water_reflections.wav"),
                new double[]{220.00, 261.63, 329.63, 392.00, 440.00, 392.00, 329.63, 261.63}, 18);
        generateIfMissing(AppConfig.MUSIC_CLASSICAL_DIR.resolve("soft_nocturne.wav"),
                new double[]{196.00, 246.94, 293.66, 392.00, 329.63, 293.66, 246.94, 220.00}, 18);
    }

    private static void generateIfMissing(Path path, double[] notesHz, int durationSeconds) {
        if (Files.exists(path)) {
            return;
        }
        try {
            Files.createDirectories(path.getParent());
            int totalSamples = (int) (SAMPLE_RATE * durationSeconds);
            byte[] pcm = new byte[totalSamples * 2]; // 16-bit mono
            double noteDuration = (double) durationSeconds / notesHz.length;

            for (int i = 0; i < totalSamples; i++) {
                double t = i / SAMPLE_RATE;
                int noteIndex = Math.min(notesHz.length - 1, (int) (t / noteDuration));
                double noteLocalT = t - (noteIndex * noteDuration);
                double freq = notesHz[noteIndex];

                // Gentle piano-like envelope: soft attack, warm exponential decay
                double attack = Math.min(1.0, noteLocalT / 0.12);
                double decay = Math.exp(-noteLocalT * 1.15);
                double env = attack * decay;

                // Fundamental + subtle 2nd harmonic + gentle pad undertone
                double wave = 0.65 * Math.sin(2.0 * Math.PI * freq * t)
                        + 0.20 * Math.sin(2.0 * Math.PI * (freq * 2.0) * t) * Math.exp(-noteLocalT * 2.0)
                        + 0.15 * Math.sin(2.0 * Math.PI * (freq * 0.5) * t);

                // Smooth global fade-in/fade-out at loop boundaries
                double loopEnv = 1.0;
                if (t < 0.8) loopEnv = t / 0.8;
                else if (t > durationSeconds - 0.8) loopEnv = (durationSeconds - t) / 0.8;

                double sample = wave * env * loopEnv * 0.35;
                short s = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, sample * Short.MAX_VALUE));
                pcm[2 * i] = (byte) (s & 0xFF);
                pcm[2 * i + 1] = (byte) ((s >> 8) & 0xFF);
            }

            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            try (ByteArrayInputStream bais = new ByteArrayInputStream(pcm);
                 AudioInputStream ais = new AudioInputStream(bais, format, totalSamples)) {
                AudioSystem.write(ais, AudioFileFormat.Type.WAVE, path.toFile());
            }
        } catch (IOException e) {
            System.err.println("Could not generate default ambient track " + path + ": " + e.getMessage());
        }
    }
}
