package vrartspace.audio;

import vrartspace.config.AppConfig;

/**
 * Holds user-configurable audio, narration, and proximity settings.
 */
public class AudioSettings {

    private volatile double musicVolume = AppConfig.DEFAULT_MUSIC_VOLUME;
    private volatile boolean musicMuted = false;
    private volatile boolean musicLooping = true;

    private volatile boolean voiceEnabled = true;
    private volatile boolean autoNarrationEnabled = true;
    private volatile double voiceVolume = AppConfig.DEFAULT_VOICE_VOLUME;
    private volatile VoiceLanguage voiceLanguage = VoiceLanguage.EN_US;

    private volatile double duckedMusicRatio = AppConfig.DUCKED_MUSIC_RATIO;
    private volatile long duckFadeMs = AppConfig.DUCK_FADE_MS;
    private volatile long restoreFadeMs = AppConfig.RESTORE_FADE_MS;

    private volatile float proximityDistance = AppConfig.DEFAULT_PROXIMITY_DISTANCE;
    private volatile long proximityCooldownMs = AppConfig.PROXIMITY_COOLDOWN_MS;

    public double getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(double musicVolume) {
        this.musicVolume = clamp01(musicVolume);
    }

    public boolean isMusicMuted() {
        return musicMuted;
    }

    public void setMusicMuted(boolean musicMuted) {
        this.musicMuted = musicMuted;
    }

    public boolean isMusicLooping() {
        return musicLooping;
    }

    public void setMusicLooping(boolean musicLooping) {
        this.musicLooping = musicLooping;
    }

    public boolean isVoiceEnabled() {
        return voiceEnabled;
    }

    public void setVoiceEnabled(boolean voiceEnabled) {
        this.voiceEnabled = voiceEnabled;
    }

    public boolean isAutoNarrationEnabled() {
        return autoNarrationEnabled;
    }

    public void setAutoNarrationEnabled(boolean autoNarrationEnabled) {
        this.autoNarrationEnabled = autoNarrationEnabled;
    }

    public double getVoiceVolume() {
        return voiceVolume;
    }

    public void setVoiceVolume(double voiceVolume) {
        this.voiceVolume = clamp01(voiceVolume);
    }

    public VoiceLanguage getVoiceLanguage() {
        return voiceLanguage;
    }

    public void setVoiceLanguage(VoiceLanguage voiceLanguage) {
        if (voiceLanguage != null) {
            this.voiceLanguage = voiceLanguage;
        }
    }

    public double getDuckedMusicRatio() {
        return duckedMusicRatio;
    }

    public void setDuckedMusicRatio(double duckedMusicRatio) {
        this.duckedMusicRatio = clamp01(duckedMusicRatio);
    }

    public long getDuckFadeMs() {
        return duckFadeMs;
    }

    public void setDuckFadeMs(long duckFadeMs) {
        this.duckFadeMs = Math.max(50L, duckFadeMs);
    }

    public long getRestoreFadeMs() {
        return restoreFadeMs;
    }

    public void setRestoreFadeMs(long restoreFadeMs) {
        this.restoreFadeMs = Math.max(50L, restoreFadeMs);
    }

    public float getProximityDistance() {
        return proximityDistance;
    }

    public void setProximityDistance(float proximityDistance) {
        this.proximityDistance = Math.max(1.5f, Math.min(10.0f, proximityDistance));
    }

    public long getProximityCooldownMs() {
        return proximityCooldownMs;
    }

    public void setProximityCooldownMs(long proximityCooldownMs) {
        this.proximityCooldownMs = Math.max(2000L, proximityCooldownMs);
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
