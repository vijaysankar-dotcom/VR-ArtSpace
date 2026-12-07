package vrartspace.artwork;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Tracks visitor proximity to paintings in 3D space, selects the closest exhibit,
 * enforces cooldowns, and prevents duplicate or overlapping automatic narrations.
 */
public class ArtworkProximityDetector {

    public record ExhibitAnchor(Painting painting, float x, float y, float z) {
    }

    public record DetectionResult(Painting nearbyPainting, boolean newlyEntered,
                                  boolean shouldAutoNarrate, boolean exitedZone) {
    }

    private final Map<Integer, Long> lastNarratedTimestamp = new HashMap<>();
    private Integer activeZonePaintingId = null;

    /**
     * Evaluates the visitor's current position against all exhibit anchors.
     */
    public DetectionResult update(float playerX, float playerY, float playerZ,
                                  Collection<ExhibitAnchor> exhibits,
                                  float maxDistance,
                                  long cooldownMs,
                                  boolean autoNarrationEnabled,
                                  boolean voiceBusy,
                                  long nowMs) {
        ExhibitAnchor closest = null;
        float closestDistSq = maxDistance * maxDistance;

        for (ExhibitAnchor anchor : exhibits) {
            float dx = playerX - anchor.x();
            float dz = playerZ - anchor.z();
            float dy = (playerY - anchor.y()) * 0.5f;
            float distSq = dx * dx + dy * dy + dz * dz;
            if (distSq <= closestDistSq) {
                closestDistSq = distSq;
                closest = anchor;
            }
        }

        if (closest == null) {
            boolean exited = activeZonePaintingId != null;
            activeZonePaintingId = null;
            return new DetectionResult(null, false, false, exited);
        }

        Painting nearby = closest.painting();
        int pid = nearby.getId();
        boolean switchedPainting = activeZonePaintingId != null && activeZonePaintingId != pid;
        boolean newlyEntered = activeZonePaintingId == null || switchedPainting;
        activeZonePaintingId = pid;

        boolean shouldAutoNarrate = false;
        if (newlyEntered && autoNarrationEnabled && (!voiceBusy || switchedPainting)) {
            Long last = lastNarratedTimestamp.get(pid);
            if (last == null || nowMs - last >= cooldownMs) {
                lastNarratedTimestamp.put(pid, nowMs);
                shouldAutoNarrate = true;
            }
        }

        return new DetectionResult(nearby, newlyEntered, shouldAutoNarrate, switchedPainting);
    }

    public void markManuallyNarrated(int paintingId, long nowMs) {
        lastNarratedTimestamp.put(paintingId, nowMs);
    }

    public void reset() {
        activeZonePaintingId = null;
        lastNarratedTimestamp.clear();
    }
}
