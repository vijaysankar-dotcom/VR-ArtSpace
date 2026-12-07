package vrartspace.museum;

import com.jme3.app.SimpleApplication;
import com.jme3.collision.CollisionResult;
import com.jme3.collision.CollisionResults;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.AnalogListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Quaternion;
import com.jme3.math.Ray;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.system.AppSettings;
import vrartspace.app.ApplicationManager;
import vrartspace.artwork.ArtworkProximityDetector;
import vrartspace.artwork.Painting;
import vrartspace.artwork.PaintingManager;
import vrartspace.audio.AudioManager;
import vrartspace.config.AppConfig;

import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Main jMonkeyEngine 3D Museum Application.
 * Handles first-person exploration, collision detection, painting raycast interaction,
 * proximity-based voice narration, and dynamic artwork refreshes.
 */
public class Museum3D extends SimpleApplication {

    private final ApplicationManager appManager;
    private final PaintingManager paintingManager;
    private final AudioManager audioManager;
    private final List<GalleryRoom> rooms;
    private final Map<Integer, String> roomNames = new HashMap<>();

    private CollisionManager collisionManager;
    private CollisionManager eraCollisionManager;
    private CameraController cameraController;
    private PlayerController playerController;
    private MuseumSceneManager sceneManager;
    private HistoricalEraSceneBuilder eraSceneBuilder;
    private ArtworkProximityDetector proximityDetector;

    private final Node museumContainerNode = new Node("MuseumContainer");
    private HistoricalEraSceneBuilder.BuiltEraScene activeEraScene = null;
    private Painting activeEraPainting = null;
    private Vector3f savedMuseumLocation = new Vector3f(0f, AppConfig.PLAYER_EYE_HEIGHT, 14f);
    private Quaternion savedMuseumRotation = new Quaternion();

    private BitmapText crosshairText;
    private BitmapText roomBannerText;
    private BitmapText navGuideText;
    private BitmapText proximityBannerText;
    private BitmapText audioStatusText;
    private Geometry topBarBg;
    private Geometry navGuideBg;

    private boolean paused = false;
    private boolean showNavGuide = true;
    private Painting currentNearbyPainting = null;
    private int lastRoomId = -1;
    private long notificationDismissedUntil = 0L;

    private final Runnable paintingRefreshListener;

    public Museum3D(ApplicationManager appManager,
                    PaintingManager paintingManager,
                    AudioManager audioManager,
                    List<GalleryRoom> rooms) {
        this.appManager = appManager;
        this.paintingManager = paintingManager;
        this.audioManager = audioManager;
        this.rooms = rooms;
        this.paintingRefreshListener = () -> enqueue(() -> {
            if (sceneManager != null) {
                sceneManager.refreshExhibits(this.paintingManager.getAllPaintings());
            }
        });
        for (GalleryRoom r : rooms) {
            roomNames.put(r.getRoomId(), r.getRoomName());
        }
        setShowSettings(false);
        AppSettings settings = new AppSettings(true);
        settings.setTitle("VR ArtSpace — 3D Virtual Art Museum");
        int initW = 1440;
        int initH = 860;
        try {
            Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            initW = Math.max(1024, bounds.width);
            initH = Math.max(700, bounds.height - 32);
        } catch (Exception ignored) {
        }
        settings.setResolution(initW, initH);
        settings.setResizable(true);
        settings.setSamples(4);
        settings.setVSync(true);
        setSettings(settings);
    }

    @Override
    public void simpleInitApp() {
        // Disable default flyCam so our custom collision-aware PlayerController + CameraController take over
        if (flyCam != null) {
            flyCam.setEnabled(false);
        }
        setDisplayStatView(false);
        setDisplayFps(false);
        viewPort.setBackgroundColor(new ColorRGBA(0.08f, 0.07f, 0.06f, 1f));

        collisionManager = new CollisionManager();
        eraCollisionManager = new CollisionManager();
        cameraController = new CameraController(cam);
        playerController = new PlayerController(cam, cameraController, collisionManager);
        sceneManager = new MuseumSceneManager(assetManager, collisionManager);
        eraSceneBuilder = new HistoricalEraSceneBuilder(assetManager);
        proximityDetector = new ArtworkProximityDetector();

        sceneManager.buildMuseum(museumContainerNode, rooms);
        sceneManager.refreshExhibits(paintingManager.getAllPaintings());
        rootNode.attachChild(museumContainerNode);
        paintingManager.addChangeListener(paintingRefreshListener);

        // Start visitor in the Grand Foyer looking north into the museum
        cam.setLocation(new Vector3f(0f, AppConfig.PLAYER_EYE_HEIGHT, 14f));
        cameraController.setLookAngles(0f, 0f);

        initHud();
        initInputs();
        setCursorCaptured(true);

        // Start peaceful background music when entering the museum
        audioManager.playMusic();
    }

    private void initHud() {
        BitmapFont font = assetManager.loadFont("Interface/Fonts/Default.fnt");
        int w = cam.getWidth();
        int h = cam.getHeight();

        crosshairText = new BitmapText(font);
        crosshairText.setSize(font.getCharSet().getRenderedSize() * 1.4f);
        crosshairText.setColor(new ColorRGBA(1f, 0.96f, 0.85f, 0.85f));
        crosshairText.setText("+");
        crosshairText.setLocalTranslation(w / 2f - 6f, h / 2f + 10f, 0);
        guiNode.attachChild(crosshairText);

        roomBannerText = new BitmapText(font);
        roomBannerText.setSize(font.getCharSet().getRenderedSize() * 1.25f);
        roomBannerText.setColor(new ColorRGBA(0.96f, 0.88f, 0.65f, 1f));
        roomBannerText.setText("Grand Gallery Foyer");
        roomBannerText.setLocalTranslation(w / 2f - 110f, h - 18f, 0);
        guiNode.attachChild(roomBannerText);

        audioStatusText = new BitmapText(font);
        audioStatusText.setSize(font.getCharSet().getRenderedSize() * 0.95f);
        audioStatusText.setColor(new ColorRGBA(0.85f, 0.88f, 0.85f, 0.9f));
        audioStatusText.setLocalTranslation(w - 330f, h - 18f, 0);
        guiNode.attachChild(audioStatusText);

        navGuideText = new BitmapText(font);
        navGuideText.setSize(font.getCharSet().getRenderedSize() * 0.95f);
        navGuideText.setColor(new ColorRGBA(0.95f, 0.93f, 0.88f, 0.95f));
        navGuideText.setText(
                "Navigation Guide (H to hide)\n" +
                "W / A / S / D : Walk\n" +
                "Mouse : Look around\n" +
                "Left Click / E : Enter Painting Era\n" +
                "R : Return to Museum (from Era)\n" +
                "I : Info Card | M : Audio/Voice | ESC : Menu"
        );
        navGuideText.setLocalTranslation(18f, h - 18f, 1f);

        // Sleek translucent HUD backing cards for crisp readability
        topBarBg = attachHudBackdrop("TopBarBg", 0f, h - 44f, w, 44f, 0.55f);
        navGuideBg = attachHudBackdrop("NavGuideBg", 10f, h - 156f, 305f, 146f, 0.48f);

        layoutHud(w, h);
        guiNode.attachChild(navGuideText);

        proximityBannerText = new BitmapText(font);
        proximityBannerText.setSize(font.getCharSet().getRenderedSize() * 1.15f);
        proximityBannerText.setColor(new ColorRGBA(1f, 0.95f, 0.78f, 1f));
        proximityBannerText.setText("");
        proximityBannerText.setLocalTranslation(w / 2f - 250f, 52f, 1f);
        guiNode.attachChild(proximityBannerText);
    }

    private void layoutHud(int w, int h) {
        if (crosshairText != null) {
            crosshairText.setLocalTranslation(w / 2f - 6f, h / 2f + 10f, 1f);
        }
        if (roomBannerText != null) {
            roomBannerText.setLocalTranslation(w / 2f - 140f, h - 14f, 1f);
        }
        if (audioStatusText != null) {
            audioStatusText.setLocalTranslation(w - 340f, h - 14f, 1f);
        }
        if (navGuideText != null) {
            navGuideText.setLocalTranslation(18f, h - 18f, 1f);
        }
        if (proximityBannerText != null) {
            proximityBannerText.setLocalTranslation(w / 2f - 250f, 52f, 1f);
        }
        if (topBarBg != null) {
            topBarBg.setMesh(new Quad(w, 44f));
            topBarBg.setLocalTranslation(0f, h - 44f, 0f);
        }
        if (navGuideBg != null) {
            navGuideBg.setLocalTranslation(10f, h - 156f, 0f);
        }
    }

    @Override
    public void reshape(int w, int h) {
        super.reshape(w, h);
        enqueue(() -> layoutHud(w, h));
    }

    private Geometry attachHudBackdrop(String name, float x, float y, float width, float height, float alpha) {
        Geometry bg = new Geometry(name, new Quad(width, height));
        Material mat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setColor("Color", new ColorRGBA(0.08f, 0.07f, 0.06f, alpha));
        mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        bg.setMaterial(mat);
        bg.setQueueBucket(RenderQueue.Bucket.Gui);
        bg.setLocalTranslation(x, y, 0f);
        guiNode.attachChild(bg);
        return bg;
    }

    private void initInputs() {
        inputManager.deleteMapping(INPUT_MAPPING_EXIT);

        inputManager.addMapping("MoveForward", new KeyTrigger(KeyInput.KEY_W));
        inputManager.addMapping("MoveBackward", new KeyTrigger(KeyInput.KEY_S));
        inputManager.addMapping("MoveLeft", new KeyTrigger(KeyInput.KEY_A));
        inputManager.addMapping("MoveRight", new KeyTrigger(KeyInput.KEY_D));

        inputManager.addMapping("LookLeft", new MouseAxisTrigger(MouseInput.AXIS_X, true));
        inputManager.addMapping("LookRight", new MouseAxisTrigger(MouseInput.AXIS_X, false));
        inputManager.addMapping("LookUp", new MouseAxisTrigger(MouseInput.AXIS_Y, false));
        inputManager.addMapping("LookDown", new MouseAxisTrigger(MouseInput.AXIS_Y, true));

        inputManager.addMapping("Interact", new MouseButtonTrigger(MouseInput.BUTTON_LEFT), new KeyTrigger(KeyInput.KEY_E));
        inputManager.addMapping("ReturnMuseum", new KeyTrigger(KeyInput.KEY_R), new KeyTrigger(KeyInput.KEY_BACK));
        inputManager.addMapping("OpenInfoCard", new KeyTrigger(KeyInput.KEY_I));
        inputManager.addMapping("TogglePause", new KeyTrigger(KeyInput.KEY_ESCAPE));
        inputManager.addMapping("ToggleGuide", new KeyTrigger(KeyInput.KEY_H));
        inputManager.addMapping("OpenAudioPanel", new KeyTrigger(KeyInput.KEY_M));
        inputManager.addMapping("DismissNotification", new KeyTrigger(KeyInput.KEY_X));
        inputManager.addMapping("ToggleFullscreen", new KeyTrigger(KeyInput.KEY_F11));

        inputManager.addListener(createActionListener(),
                "MoveForward", "MoveBackward", "MoveLeft", "MoveRight",
                "Interact", "ReturnMuseum", "OpenInfoCard",
                "TogglePause", "ToggleGuide", "OpenAudioPanel", "DismissNotification", "ToggleFullscreen");
        inputManager.addListener(createAnalogListener(),
                "LookLeft", "LookRight", "LookUp", "LookDown");
    }

    private ActionListener createActionListener() {
        return (name, isPressed, tpf) -> {
            switch (name) {
                case "MoveForward" -> playerController.setForward(isPressed && !paused);
                case "MoveBackward" -> playerController.setBackward(isPressed && !paused);
                case "MoveLeft" -> playerController.setLeft(isPressed && !paused);
                case "MoveRight" -> playerController.setRight(isPressed && !paused);
                case "Interact" -> {
                    if (isPressed && !paused) {
                        handleInteract();
                    }
                }
                case "ReturnMuseum" -> {
                    if (isPressed && !paused && isInHistoricalEra()) {
                        returnToMuseum();
                    }
                }
                case "OpenInfoCard" -> {
                    if (isPressed && !paused) {
                        Painting target = activeEraPainting != null ? activeEraPainting : currentNearbyPainting;
                        if (target != null) {
                            setMuseumPaused(true);
                            appManager.showArtworkInformation(target, this);
                        }
                    }
                }
                case "TogglePause" -> {
                    if (isPressed) {
                        setMuseumPaused(!paused);
                        if (paused) {
                            appManager.showPauseMenu(this);
                        }
                    }
                }
                case "ToggleGuide" -> {
                    if (isPressed) {
                        showNavGuide = !showNavGuide;
                        navGuideText.setText(showNavGuide
                                ? "Navigation Guide (H to hide)\nW / A / S / D : Walk\nMouse : Look around\nLeft Click / E : Enter Painting Era\nR : Return to Museum (from Era)\nI : Info Card | M : Audio/Voice | ESC : Menu"
                                : "Press H for Navigation Guide");
                    }
                }
                case "OpenAudioPanel" -> {
                    if (isPressed) {
                        setMuseumPaused(true);
                        appManager.showAudioControlPanel(this);
                    }
                }
                case "DismissNotification" -> {
                    if (isPressed) {
                        notificationDismissedUntil = System.currentTimeMillis() + 8000L;
                        proximityBannerText.setText("");
                    }
                }
                case "ToggleFullscreen" -> {
                    if (isPressed) {
                        boolean nextFs = !settings.isFullscreen();
                        settings.setFullscreen(nextFs);
                        if (nextFs) {
                            var dm = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                    .getDefaultScreenDevice().getDisplayMode();
                            settings.setResolution(dm.getWidth(), dm.getHeight());
                        } else {
                            Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                            settings.setResolution(Math.max(1024, bounds.width), Math.max(700, bounds.height - 32));
                        }
                        restart();
                    }
                }
            }
        };
    }

    private AnalogListener createAnalogListener() {
        return (name, value, tpf) -> {
            if (paused) {
                return;
            }
            float rotSpeed = 1.8f;
            switch (name) {
                case "LookLeft" -> cameraController.rotate(value * rotSpeed, 0);
                case "LookRight" -> cameraController.rotate(-value * rotSpeed, 0);
                case "LookUp" -> cameraController.rotate(0, -value * rotSpeed);
                case "LookDown" -> cameraController.rotate(0, value * rotSpeed);
            }
        };
    }

    private void handleInteract() {
        if (isInHistoricalEra()) {
            // Clicking inside the era opens the detailed Artwork Information Card
            if (activeEraPainting != null) {
                setMuseumPaused(true);
                appManager.showArtworkInformation(activeEraPainting, this);
            }
            return;
        }
        // 1. Try raycasting directly at the painting under the crosshair
        CollisionResults results = new CollisionResults();
        Ray ray = new Ray(cam.getLocation(), cam.getDirection());
        sceneManager.getExhibitsNode().collideWith(ray, results);
        if (results.size() > 0) {
            CollisionResult closest = results.getClosestCollision();
            if (closest.getDistance() <= 8.0f) {
                Geometry geom = closest.getGeometry();
                Integer paintingId = geom.getUserData("paintingId");
                if (paintingId != null) {
                    Painting p = sceneManager.getPaintingById(paintingId);
                    if (p != null) {
                        enterHistoricalEra(p);
                        return;
                    }
                }
            }
        }
        // 2. Fallback: if standing near a painting, enter that painting's era
        if (currentNearbyPainting != null) {
            enterHistoricalEra(currentNearbyPainting);
        }
    }

    public boolean isInHistoricalEra() {
        return activeEraScene != null;
    }

    public void enterHistoricalEra(Painting painting) {
        if (painting == null) {
            return;
        }
        enqueue(() -> {
            // Save museum position & orientation before time-traveling
            if (!isInHistoricalEra()) {
                savedMuseumLocation = cam.getLocation().clone();
                savedMuseumRotation = cam.getRotation().clone();
                rootNode.detachChild(museumContainerNode);
            } else if (activeEraScene != null) {
                rootNode.detachChild(activeEraScene.eraNode);
            }

            audioManager.stopNarration();
            activeEraPainting = painting;
            activeEraScene = eraSceneBuilder.buildEraScene(painting, eraCollisionManager);
            rootNode.attachChild(activeEraScene.eraNode);
            playerController.setCollisionManager(eraCollisionManager);
            viewPort.setBackgroundColor(activeEraScene.eraInfo.skyColor());

            // Position visitor facing the artist & easel
            cam.setLocation(new Vector3f(0.4f, AppConfig.PLAYER_EYE_HEIGHT, 2.8f));
            cameraController.setLookAngles(0.08f, -0.03f);

            String eraTitle = MuseumSceneManager.sanitizeBitmapText(
                    "Era: " + activeEraScene.eraInfo.place() + " (" + painting.getYear() + ")");
            roomBannerText.setText(eraTitle);
            proximityBannerText.setText(MuseumSceneManager.sanitizeBitmapText(
                    painting.getArtist() + " painting \"" + painting.getTitle() + "\"  |  R: Return to Museum  |  I: Info"));

            if (audioManager.getSettings().isVoiceEnabled()) {
                audioManager.narratePaintingInEra(painting, activeEraScene.eraInfo.place());
            }
        });
    }

    public void returnToMuseum() {
        enqueue(() -> {
            if (!isInHistoricalEra()) {
                return;
            }
            audioManager.stopNarration();
            rootNode.detachChild(activeEraScene.eraNode);
            activeEraScene = null;
            activeEraPainting = null;

            rootNode.attachChild(museumContainerNode);
            playerController.setCollisionManager(collisionManager);
            viewPort.setBackgroundColor(new ColorRGBA(0.08f, 0.07f, 0.06f, 1f));

            cam.setLocation(savedMuseumLocation.clone());
            cam.setRotation(savedMuseumRotation.clone());
            float[] angles = savedMuseumRotation.toAngles(null);
            cameraController.setLookAngles(angles[1], angles[0]);

            lastRoomId = -1; // Force room banner refresh
            proximityBannerText.setText("");
            proximityDetector.reset();
        });
    }

    public void setMuseumPaused(boolean pause) {
        enqueue(() -> {
            this.paused = pause;
            if (pause) {
                playerController.clearMovement();
            }
            setCursorCaptured(!pause);
        });
    }

    public void setMouseSensitivity(float sensitivity) {
        enqueue(() -> {
            if (cameraController != null) {
                cameraController.setSensitivity(sensitivity);
            }
        });
    }

    private void setCursorCaptured(boolean captured) {
        inputManager.setCursorVisible(!captured);
    }

    @Override
    public void simpleUpdate(float tpf) {
        if (!paused) {
            playerController.update(tpf);
            if (isInHistoricalEra()) {
                activeEraScene.update(tpf);
            } else {
                updateRoomAndProximity();
            }
        }
        updateAudioHud();
    }

    private void updateRoomAndProximity() {
        Vector3f pos = cam.getLocation();
        int roomId = sceneManager.detectCurrentRoomId(pos);
        if (roomId != lastRoomId) {
            lastRoomId = roomId;
            String name = roomId == 0 ? "Grand Gallery Foyer" : roomNames.getOrDefault(roomId, "Gallery Room");
            roomBannerText.setText(name);
            audioManager.onRoomEntered(roomId);
        }

        long now = System.currentTimeMillis();
        ArtworkProximityDetector.DetectionResult result = proximityDetector.update(
                pos.x, pos.y, pos.z,
                sceneManager.getExhibitAnchors(),
                audioManager.getSettings().getProximityDistance(),
                audioManager.getSettings().getProximityCooldownMs(),
                audioManager.getSettings().isAutoNarrationEnabled() && audioManager.getSettings().isVoiceEnabled(),
                audioManager.getVoiceAssistant().isActive(),
                now
        );

        currentNearbyPainting = result.nearbyPainting();

        // Stop previous painting's voice explanation when leaving a zone or moving toward the next painting
        if (result.exitedZone()) {
            audioManager.stopNarration();
        }

        if (currentNearbyPainting != null && now >= notificationDismissedUntil) {
            proximityBannerText.setText(MuseumSceneManager.sanitizeBitmapText(
                    "Nearby: " + currentNearbyPainting.getTitle() + " (" + currentNearbyPainting.getArtist() + ")" +
                    "  |  Click / E: Enter Era  |  I: Info  |  X: Dismiss"
            ));
        } else if (currentNearbyPainting == null) {
            proximityBannerText.setText("");
        }

        if (result.shouldAutoNarrate() && currentNearbyPainting != null) {
            audioManager.narratePainting(currentNearbyPainting);
        }
    }

    private void updateAudioHud() {
        String voiceState = audioManager.getVoiceAssistant().isSpeaking() ? "Voice: Speaking (Music Ducked)"
                : audioManager.getVoiceAssistant().isPaused() ? "Voice: Paused"
                : "Voice: Ready";
        String musicState = audioManager.getSettings().isMusicMuted() ? "Music: Muted"
                : audioManager.getMusicManager().isPlaying() ? "Music: Playing"
                : "Music: Paused";
        audioStatusText.setText(musicState + "  |  " + voiceState);
    }

    @Override
    public void destroy() {
        paintingManager.removeChangeListener(paintingRefreshListener);
        super.destroy();
    }
}
