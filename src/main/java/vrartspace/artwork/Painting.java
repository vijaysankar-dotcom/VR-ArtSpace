package vrartspace.artwork;

import vrartspace.audio.NarrationTranslator;
import vrartspace.audio.VoiceLanguage;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain model representing a painting exhibit in VR ArtSpace.
 */
public class Painting {

    private int id;
    private String title;
    private String artist;
    private String year;
    private String artMovement;
    private String description;
    private String historicalInfo;
    private String interestingFacts;
    private String imagePath;
    private int roomId;
    private boolean preloaded;
    private String createdAt;
    private String updatedAt;

    public Painting() {
    }

    public Painting(int id, String title, String artist, String year, String artMovement,
                    String description, String historicalInfo, String interestingFacts,
                    String imagePath, int roomId, boolean preloaded) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.year = year;
        this.artMovement = artMovement;
        this.description = description;
        this.historicalInfo = historicalInfo;
        this.interestingFacts = interestingFacts;
        this.imagePath = imagePath;
        this.roomId = roomId;
        this.preloaded = preloaded;
        String now = LocalDateTime.now().toString();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getYear() {
        return year;
    }

    public void setYear(String year) {
        this.year = year;
    }

    public String getArtMovement() {
        return artMovement;
    }

    public void setArtMovement(String artMovement) {
        this.artMovement = artMovement;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getHistoricalInfo() {
        return historicalInfo;
    }

    public void setHistoricalInfo(String historicalInfo) {
        this.historicalInfo = historicalInfo;
    }

    public String getInterestingFacts() {
        return interestingFacts;
    }

    public void setInterestingFacts(String interestingFacts) {
        this.interestingFacts = interestingFacts;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public int getRoomId() {
        return roomId;
    }

    public void setRoomId(int roomId) {
        this.roomId = roomId;
    }

    public boolean isPreloaded() {
        return preloaded;
    }

    public void setPreloaded(boolean preloaded) {
        this.preloaded = preloaded;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Generates a natural, conversational spoken script for the Voice Assistant using
     * the same structured artwork data displayed in the information panel.
     */
    public String buildNarrationScript() {
        return buildNarrationScript(VoiceLanguage.EN_US, false, "");
    }

    /**
     * Generates a localized narration script, adapting the opening when the visitor
     * has time-traveled into the painting's historical era and place.
     */
    public String buildNarrationScript(VoiceLanguage language, boolean inHistoricalEra, String eraPlace) {
        return NarrationTranslator.buildScript(this, language, inHistoricalEra, eraPlace, false);
    }

    public String buildNarrationScript(VoiceLanguage language, boolean inHistoricalEra,
                                       String eraPlace, boolean nativeVoiceAvailable) {
        return NarrationTranslator.buildScript(this, language, inHistoricalEra, eraPlace, nativeVoiceAvailable);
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Painting painting)) return false;
        return id == painting.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return title + " — " + artist;
    }
}
