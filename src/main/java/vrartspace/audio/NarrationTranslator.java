package vrartspace.audio;

import vrartspace.artwork.Painting;

/**
 * Builds natural spoken narration scripts in American or British English,
 * adapting the opening when the visitor has time-traveled into a painting's historical era.
 */
public final class NarrationTranslator {

    private NarrationTranslator() {
    }

    public static String buildScript(Painting painting,
                                     VoiceLanguage language,
                                     boolean inHistoricalEra,
                                     String eraPlace,
                                     boolean nativeVoiceAvailable) {
        VoiceLanguage lang = language == null ? VoiceLanguage.EN_US : language;
        StringBuilder sb = new StringBuilder();
        if (inHistoricalEra) {
            sb.append("Welcome to ").append(safe(eraPlace)).append(" in ").append(safe(painting.getYear())).append(". ");
            if (lang == VoiceLanguage.EN_GB) {
                sb.append("Before you, ").append(safe(painting.getArtist())).append(" is at work painting ")
                        .append(safe(painting.getTitle())).append(". ");
            } else {
                sb.append("Right before your eyes, ").append(safe(painting.getArtist())).append(" is painting ")
                        .append(safe(painting.getTitle())).append(". ");
            }
        } else {
            sb.append(lang == VoiceLanguage.EN_GB ? "You are admiring " : "You are looking at ")
                    .append(safe(painting.getTitle())).append(", ");
            if (painting.getArtist() != null && !painting.getArtist().isBlank()) {
                sb.append(lang == VoiceLanguage.EN_GB ? "painted by " : "created by ").append(painting.getArtist());
                if (painting.getYear() != null && !painting.getYear().isBlank()) {
                    sb.append(" in ").append(painting.getYear());
                }
                sb.append(". ");
            }
        }

        if (painting.getArtMovement() != null && !painting.getArtMovement().isBlank()) {
            sb.append("It belongs to the ").append(painting.getArtMovement()).append(" movement. ");
        }
        if (painting.getDescription() != null && !painting.getDescription().isBlank()) {
            sb.append(ensureSentence(painting.getDescription())).append(" ");
        }
        if (painting.getHistoricalInfo() != null && !painting.getHistoricalInfo().isBlank()) {
            sb.append(ensureSentence(painting.getHistoricalInfo())).append(" ");
        }
        if (painting.getInterestingFacts() != null && !painting.getInterestingFacts().isBlank()) {
            sb.append("An interesting detail: ").append(ensureSentence(painting.getInterestingFacts()));
        }
        return sb.toString().trim();
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static String ensureSentence(String text) {
        String t = text.trim();
        if (t.isEmpty()) {
            return "";
        }
        char last = t.charAt(t.length() - 1);
        return (last == '.' || last == '!' || last == '?') ? t : t + ".";
    }
}
