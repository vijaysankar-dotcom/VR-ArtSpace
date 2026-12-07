package vrartspace.audio;

/**
 * Supported Voice Assistant English accents.
 */
public enum VoiceLanguage {
    EN_US("English (American)", "en-US"),
    EN_GB("English (British)", "en-GB");

    private final String displayName;
    private final String cultureTag;

    VoiceLanguage(String displayName, String cultureTag) {
        this.displayName = displayName;
        this.cultureTag = cultureTag;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCultureTag() {
        return cultureTag;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
