package vrartspace.museum;

import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import vrartspace.config.AppConfig;

/**
 * Manages first-person camera yaw/pitch rotation with vertical clamping and sensitivity control.
 */
public class CameraController {

    private final Camera camera;
    private float yaw = 0f;
    private float pitch = 0f;
    private float sensitivity = AppConfig.DEFAULT_MOUSE_SENSITIVITY;

    public CameraController(Camera camera) {
        this.camera = camera;
        applyRotation();
    }

    public void rotate(float deltaYaw, float deltaPitch) {
        yaw += deltaYaw * sensitivity;
        pitch += deltaPitch * sensitivity;
        float maxPitch = FastMath.HALF_PI - 0.08f;
        pitch = Math.max(-maxPitch, Math.min(maxPitch, pitch));
        applyRotation();
    }

    public void setLookAngles(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
        applyRotation();
    }

    public void setSensitivity(float sensitivity) {
        this.sensitivity = Math.max(0.2f, Math.min(3.0f, sensitivity));
    }

    public float getSensitivity() {
        return sensitivity;
    }

    public Vector3f getFlatForward() {
        Vector3f dir = camera.getDirection().clone();
        dir.y = 0;
        if (dir.lengthSquared() < 0.0001f) {
            return new Vector3f(0, 0, -1);
        }
        return dir.normalizeLocal();
    }

    public Vector3f getFlatRight() {
        Vector3f left = camera.getLeft().clone();
        left.y = 0;
        if (left.lengthSquared() < 0.0001f) {
            return new Vector3f(1, 0, 0);
        }
        return left.normalizeLocal().negateLocal();
    }

    private void applyRotation() {
        Quaternion q = new Quaternion();
        q.fromAngles(pitch, yaw, 0f);
        camera.setRotation(q);
    }
}
