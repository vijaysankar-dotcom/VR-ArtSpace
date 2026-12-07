package vrartspace.museum;

import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import vrartspace.config.AppConfig;

/**
 * Handles smooth WASD first-person visitor movement and collision resolution.
 */
public class PlayerController {

    private final Camera camera;
    private final CameraController cameraController;
    private CollisionManager collisionManager;

    private boolean forward;
    private boolean backward;
    private boolean left;
    private boolean right;
    private float moveSpeed = AppConfig.PLAYER_MOVE_SPEED;

    public PlayerController(Camera camera, CameraController cameraController, CollisionManager collisionManager) {
        this.camera = camera;
        this.cameraController = cameraController;
        this.collisionManager = collisionManager;
    }

    public void setForward(boolean forward) {
        this.forward = forward;
    }

    public void setBackward(boolean backward) {
        this.backward = backward;
    }

    public void setLeft(boolean left) {
        this.left = left;
    }

    public void setRight(boolean right) {
        this.right = right;
    }

    public void clearMovement() {
        forward = false;
        backward = false;
        left = false;
        right = false;
    }

    public void setMoveSpeed(float moveSpeed) {
        this.moveSpeed = moveSpeed;
    }

    public void setCollisionManager(CollisionManager collisionManager) {
        this.collisionManager = collisionManager;
    }

    public void update(float tpf) {
        Vector3f moveDir = new Vector3f();
        if (forward) moveDir.addLocal(cameraController.getFlatForward());
        if (backward) moveDir.subtractLocal(cameraController.getFlatForward());
        if (left) moveDir.subtractLocal(cameraController.getFlatRight());
        if (right) moveDir.addLocal(cameraController.getFlatRight());

        if (moveDir.lengthSquared() > 0.0001f) {
            moveDir.normalizeLocal().multLocal(moveSpeed * tpf);
            Vector3f current = camera.getLocation();
            Vector3f desired = current.add(moveDir);
            desired.y = AppConfig.PLAYER_EYE_HEIGHT;
            Vector3f resolved = collisionManager.resolveMovement(current, desired);
            resolved.y = AppConfig.PLAYER_EYE_HEIGHT;
            camera.setLocation(resolved);
        }
    }
}
