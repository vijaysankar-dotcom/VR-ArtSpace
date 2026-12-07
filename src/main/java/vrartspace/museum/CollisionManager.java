package vrartspace.museum;

import com.jme3.math.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Axis-Aligned Bounding Box (AABB) collision manager for museum walls and exhibits.
 * Resolves X and Z axes independently to provide smooth sliding along walls.
 */
public class CollisionManager {

    public record Box2D(float minX, float maxX, float minZ, float maxZ) {
        public boolean intersectsCircle(float cx, float cz, float radius) {
            float closestX = Math.max(minX, Math.min(cx, maxX));
            float closestZ = Math.max(minZ, Math.min(cz, maxZ));
            float dx = cx - closestX;
            float dz = cz - closestZ;
            return (dx * dx + dz * dz) < (radius * radius);
        }
    }

    private final List<Box2D> colliders = new ArrayList<>();
    private final float playerRadius = 0.45f;

    public void clear() {
        colliders.clear();
    }

    public void addWallBox(float centerX, float centerZ, float halfExtentX, float halfExtentZ) {
        colliders.add(new Box2D(
                centerX - halfExtentX,
                centerX + halfExtentX,
                centerZ - halfExtentZ,
                centerZ + halfExtentZ
        ));
    }

    /**
     * Resolves desired movement from currentPos to targetPos with wall sliding.
     */
    public Vector3f resolveMovement(Vector3f currentPos, Vector3f desiredPos) {
        float nextX = desiredPos.x;
        float nextZ = desiredPos.z;

        // Test X movement
        if (collides(nextX, currentPos.z)) {
            nextX = currentPos.x;
        }
        // Test Z movement
        if (collides(nextX, nextZ)) {
            nextZ = currentPos.z;
        }
        return new Vector3f(nextX, currentPos.y, nextZ);
    }

    private boolean collides(float x, float z) {
        for (Box2D box : colliders) {
            if (box.intersectsCircle(x, z, playerRadius)) {
                return true;
            }
        }
        return false;
    }
}
