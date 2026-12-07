package vrartspace.museum;

import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.light.PointLight;
import com.jme3.light.SpotLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Cylinder;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import com.jme3.texture.plugins.AWTLoader;
import vrartspace.artwork.ArtworkProximityDetector;
import vrartspace.artwork.Painting;
import vrartspace.artwork.PaintingManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Builds an immersive, museum-grade 3D architecture with procedural marble/parquet/plaster
 * textures, baseboards, crown molding, classical columns, gallery benches, velvet stanchions,
 * ceiling track lights, and dynamically mounted framed paintings.
 */
public class MuseumSceneManager {

    private static final float WALL_HEIGHT = 5.5f;
    private static final float WALL_THICKNESS = 0.4f;

    private final AssetManager assetManager;
    private final CollisionManager collisionManager;
    private final Node architectureNode = new Node("MuseumArchitecture");
    private final Node exhibitsNode = new Node("MuseumExhibits");
    private final List<ArtworkProximityDetector.ExhibitAnchor> exhibitAnchors = new ArrayList<>();
    private final Map<Integer, Painting> paintingById = new HashMap<>();
    private final List<SpotLight> paintingSpotlights = new ArrayList<>();

    private Node rootNodeRef;
    private BitmapFont labelFont;

    public MuseumSceneManager(AssetManager assetManager, CollisionManager collisionManager) {
        this.assetManager = assetManager;
        this.collisionManager = collisionManager;
    }

    public void buildMuseum(Node rootNode, List<GalleryRoom> rooms) {
        this.rootNodeRef = rootNode;
        labelFont = assetManager.loadFont("Interface/Fonts/Default.fnt");
        architectureNode.detachAllChildren();
        collisionManager.clear();

        setupLighting(rootNode);
        buildFloorsAndCeilings();
        buildWallsAndDoorways();
        buildArchitecturalDetails();
        buildRoomSigns(rooms);

        rootNode.attachChild(architectureNode);
        rootNode.attachChild(exhibitsNode);
    }

    public void refreshExhibits(List<Painting> paintings) {
        exhibitsNode.detachAllChildren();
        exhibitAnchors.clear();
        paintingById.clear();

        if (rootNodeRef != null) {
            for (SpotLight sl : paintingSpotlights) {
                rootNodeRef.removeLight(sl);
            }
        }
        paintingSpotlights.clear();

        Map<Integer, List<Painting>> byRoom = new HashMap<>();
        for (Painting p : paintings) {
            paintingById.put(p.getId(), p);
            byRoom.computeIfAbsent(p.getRoomId(), k -> new ArrayList<>()).add(p);
        }

        for (int roomId = 1; roomId <= 4; roomId++) {
            List<Painting> roomPaintings = byRoom.getOrDefault(roomId, List.of());
            placePaintingsInRoom(roomId, roomPaintings);
        }
    }

    public List<ArtworkProximityDetector.ExhibitAnchor> getExhibitAnchors() {
        return exhibitAnchors;
    }

    public Painting getPaintingById(int id) {
        return paintingById.get(id);
    }

    public Node getExhibitsNode() {
        return exhibitsNode;
    }

    public int detectCurrentRoomId(Vector3f pos) {
        float x = pos.x;
        float z = pos.z;
        if (x < -4.0f && z >= 0f) return 1;
        if (x > 4.0f && z >= 0f) return 2;
        if (x < -4.0f && z < 0f) return 3;
        if (x > 4.0f && z < 0f) return 4;
        return 0;
    }

    private void setupLighting(Node rootNode) {
        AmbientLight ambient = new AmbientLight();
        ambient.setColor(new ColorRGBA(0.46f, 0.44f, 0.40f, 1.0f));
        rootNode.addLight(ambient);

        DirectionalLight sun = new DirectionalLight();
        sun.setDirection(new Vector3f(-0.25f, -1.0f, -0.35f).normalizeLocal());
        sun.setColor(new ColorRGBA(0.32f, 0.30f, 0.27f, 1.0f));
        rootNode.addLight(sun);

        Vector3f[] lightPositions = {
                new Vector3f(0, 4.9f, 10),
                new Vector3f(0, 4.9f, 0),
                new Vector3f(0, 4.9f, -10),
                new Vector3f(-12, 4.9f, 8),
                new Vector3f(12, 4.9f, 8),
                new Vector3f(-12, 4.9f, -8),
                new Vector3f(12, 4.9f, -8)
        };
        for (Vector3f pos : lightPositions) {
            PointLight pl = new PointLight();
            pl.setPosition(pos);
            pl.setRadius(20f);
            pl.setColor(new ColorRGBA(0.95f, 0.89f, 0.78f, 1.0f));
            rootNode.addLight(pl);
        }
    }

    private void buildFloorsAndCeilings() {
        // Polished travertine marble tile floor
        Texture2D marbleTex = createMarbleFloorTexture();
        marbleTex.setWrap(Texture.WrapMode.Repeat);
        Material floorMat = createTexturedLitMaterial(marbleTex, new ColorRGBA(0.95f, 0.92f, 0.86f, 1f), 0.55f);

        Box floorBox = new Box(21f, 0.1f, 19f);
        floorBox.scaleTextureCoordinates(new Vector2f(14f, 13f));
        Geometry floor = new Geometry("MuseumFloor", floorBox);
        floor.setMaterial(floorMat);
        floor.setLocalTranslation(0, -0.1f, 0);
        architectureNode.attachChild(floor);

        // Rich herringbone-style walnut & gold runner down the grand corridor
        Texture2D runnerTex = createCarpetRunnerTexture();
        runnerTex.setWrap(Texture.WrapMode.Repeat);
        Material runnerMat = createTexturedLitMaterial(runnerTex, new ColorRGBA(0.85f, 0.78f, 0.70f, 1f), 0.15f);
        Box runnerBox = new Box(1.85f, 0.01f, 15.2f);
        runnerBox.scaleTextureCoordinates(new Vector2f(2f, 14f));
        Geometry runner = new Geometry("CorridorRunner", runnerBox);
        runner.setMaterial(runnerMat);
        runner.setLocalTranslation(0, 0.008f, 0);
        architectureNode.attachChild(runner);

        // Coffered architectural ceiling
        Texture2D ceilingTex = createCofferedCeilingTexture();
        ceilingTex.setWrap(Texture.WrapMode.Repeat);
        Material ceilingMat = createTexturedLitMaterial(ceilingTex, new ColorRGBA(0.96f, 0.94f, 0.90f, 1f), 0.1f);
        Box ceilingBox = new Box(21f, 0.1f, 19f);
        ceilingBox.scaleTextureCoordinates(new Vector2f(12f, 11f));
        Geometry ceiling = new Geometry("MuseumCeiling", ceilingBox);
        ceiling.setMaterial(ceilingMat);
        ceiling.setLocalTranslation(0, WALL_HEIGHT + 0.1f, 0);
        architectureNode.attachChild(ceiling);
    }

    private void buildWallsAndDoorways() {
        Texture2D plasterTex = createPlasterWallTexture();
        plasterTex.setWrap(Texture.WrapMode.Repeat);

        Material creamWall = createTexturedLitMaterial(plasterTex, new ColorRGBA(0.94f, 0.91f, 0.85f, 1f), 0.08f);
        Material warmWall = createTexturedLitMaterial(plasterTex, new ColorRGBA(0.88f, 0.84f, 0.77f, 1f), 0.08f);
        Material trimMat = createLitMaterial(new ColorRGBA(0.24f, 0.18f, 0.13f, 1f), 0.35f);
        Material goldTrimMat = createLitMaterial(new ColorRGBA(0.76f, 0.62f, 0.30f, 1f), 0.6f);

        // Outer Perimeter Walls
        addWallWithTrim("NorthWall", 0, -16.2f, 20.4f, WALL_THICKNESS / 2f, warmWall, trimMat, goldTrimMat);
        addWallWithTrim("SouthWall", 0, 16.2f, 20.4f, WALL_THICKNESS / 2f, warmWall, trimMat, goldTrimMat);
        addWallWithTrim("WestOuterWall", -20.2f, 0, WALL_THICKNESS / 2f, 16.4f, creamWall, trimMat, goldTrimMat);
        addWallWithTrim("EastOuterWall", 20.2f, 0, WALL_THICKNESS / 2f, 16.4f, creamWall, trimMat, goldTrimMat);

        // Wing Dividers
        addWallWithTrim("WestWingDivider", -12f, 0f, 8.0f, WALL_THICKNESS / 2f, warmWall, trimMat, goldTrimMat);
        addWallWithTrim("EastWingDivider", 12f, 0f, 8.0f, WALL_THICKNESS / 2f, warmWall, trimMat, goldTrimMat);

        // Corridor West Wall (X = -4) with doorways at Z=[7..11] and Z=[-11..-7]
        addWallWithTrim("CorrWest_NorthEnd", -4f, -13.5f, WALL_THICKNESS / 2f, 2.5f, creamWall, trimMat, goldTrimMat);
        addWallWithTrim("CorrWest_Mid", -4f, 0f, WALL_THICKNESS / 2f, 7.0f, creamWall, trimMat, goldTrimMat);
        addWallWithTrim("CorrWest_SouthEnd", -4f, 13.5f, WALL_THICKNESS / 2f, 2.5f, creamWall, trimMat, goldTrimMat);
        addDoorwayFrame(-4f, 9f, trimMat, goldTrimMat);
        addDoorwayFrame(-4f, -9f, trimMat, goldTrimMat);

        // Corridor East Wall (X = +4) with doorways at Z=[7..11] and Z=[-11..-7]
        addWallWithTrim("CorrEast_NorthEnd", 4f, -13.5f, WALL_THICKNESS / 2f, 2.5f, creamWall, trimMat, goldTrimMat);
        addWallWithTrim("CorrEast_Mid", 4f, 0f, WALL_THICKNESS / 2f, 7.0f, creamWall, trimMat, goldTrimMat);
        addWallWithTrim("CorrEast_SouthEnd", 4f, 13.5f, WALL_THICKNESS / 2f, 2.5f, creamWall, trimMat, goldTrimMat);
        addDoorwayFrame(4f, 9f, trimMat, goldTrimMat);
        addDoorwayFrame(4f, -9f, trimMat, goldTrimMat);
    }

    private void addWallWithTrim(String name, float x, float z, float halfX, float halfZ,
                                 Material wallMat, Material trimMat, Material goldTrimMat) {
        Box wallBox = new Box(halfX, WALL_HEIGHT / 2f, halfZ);
        wallBox.scaleTextureCoordinates(new Vector2f(Math.max(1f, Math.max(halfX, halfZ) * 0.5f), 2f));
        Geometry wall = new Geometry(name, wallBox);
        wall.setMaterial(wallMat);
        wall.setLocalTranslation(x, WALL_HEIGHT / 2f, z);
        architectureNode.attachChild(wall);
        collisionManager.addWallBox(x, z, halfX, halfZ);

        // Dark walnut baseboard
        Geometry baseboard = new Geometry(name + "_Base", new Box(halfX + 0.03f, 0.14f, halfZ + 0.03f));
        baseboard.setMaterial(trimMat);
        baseboard.setLocalTranslation(x, 0.14f, z);
        architectureNode.attachChild(baseboard);

        // Subtle gold dado rail at waist height
        Geometry dado = new Geometry(name + "_Dado", new Box(halfX + 0.02f, 0.03f, halfZ + 0.02f));
        dado.setMaterial(goldTrimMat);
        dado.setLocalTranslation(x, 1.05f, z);
        architectureNode.attachChild(dado);

        // Crown molding at ceiling
        Geometry crown = new Geometry(name + "_Crown", new Box(halfX + 0.05f, 0.14f, halfZ + 0.05f));
        crown.setMaterial(trimMat);
        crown.setLocalTranslation(x, WALL_HEIGHT - 0.14f, z);
        architectureNode.attachChild(crown);
    }

    private void addDoorwayFrame(float x, float z, Material trimMat, Material goldTrimMat) {
        Geometry lintel = new Geometry("Lintel_" + x + "_" + z, new Box(WALL_THICKNESS / 2f + 0.06f, 1.05f, 2.05f));
        lintel.setMaterial(trimMat);
        lintel.setLocalTranslation(x, WALL_HEIGHT - 1.05f, z);
        architectureNode.attachChild(lintel);

        Geometry goldAccent = new Geometry("LintelGold_" + x + "_" + z, new Box(WALL_THICKNESS / 2f + 0.08f, 0.05f, 2.08f));
        goldAccent.setMaterial(goldTrimMat);
        goldAccent.setLocalTranslation(x, WALL_HEIGHT - 2.1f, z);
        architectureNode.attachChild(goldAccent);
    }

    private void buildArchitecturalDetails() {
        Material columnMat = createLitMaterial(new ColorRGBA(0.90f, 0.86f, 0.78f, 1f), 0.3f);
        Material baseMat = createLitMaterial(new ColorRGBA(0.24f, 0.19f, 0.15f, 1f), 0.35f);
        Material goldMat = createLitMaterial(new ColorRGBA(0.80f, 0.65f, 0.28f, 1f), 0.7f);
        Material leatherMat = createLitMaterial(new ColorRGBA(0.26f, 0.15f, 0.11f, 1f), 0.25f);

        // Classical columns flanking gallery entrances along the Grand Corridor
        float[][] columnCoords = {
                {-3.45f, 6.7f}, {-3.45f, 11.3f},
                {3.45f, 6.7f}, {3.45f, 11.3f},
                {-3.45f, -6.7f}, {-3.45f, -11.3f},
                {3.45f, -6.7f}, {3.45f, -11.3f}
        };
        for (int i = 0; i < columnCoords.length; i++) {
            createClassicalColumn("Col_" + i, columnCoords[i][0], columnCoords[i][1], columnMat, baseMat, goldMat);
        }

        // Central Foyer Sculptural Pedestal at (0, 0, 0)
        createSculpturePedestal(0f, 0f, baseMat, goldMat);

        // Museum Gallery Benches in each of the 4 wings
        createGalleryBench("Bench_R1", -12f, 8.5f, leatherMat, baseMat);
        createGalleryBench("Bench_R2", 12f, 8.5f, leatherMat, baseMat);
        createGalleryBench("Bench_R3", -12f, -8.5f, leatherMat, baseMat);
        createGalleryBench("Bench_R4", 12f, -8.5f, leatherMat, baseMat);
    }

    private void createClassicalColumn(String name, float x, float z,
                                       Material shaftMat, Material baseMat, Material goldMat) {
        Node col = new Node(name);
        col.setLocalTranslation(x, 0, z);

        Geometry plinth = new Geometry("Plinth", new Box(0.34f, 0.22f, 0.34f));
        plinth.setMaterial(baseMat);
        plinth.setLocalTranslation(0, 0.22f, 0);
        col.attachChild(plinth);

        Cylinder shaftGeom = new Cylinder(12, 20, 0.22f, WALL_HEIGHT - 0.7f, true);
        Geometry shaft = new Geometry("Shaft", shaftGeom);
        shaft.setMaterial(shaftMat);
        shaft.setLocalRotation(new Quaternion().fromAngleAxis(FastMath.HALF_PI, Vector3f.UNIT_X));
        shaft.setLocalTranslation(0, WALL_HEIGHT / 2f, 0);
        col.attachChild(shaft);

        Geometry capital = new Geometry("Capital", new Box(0.34f, 0.16f, 0.34f));
        capital.setMaterial(goldMat);
        capital.setLocalTranslation(0, WALL_HEIGHT - 0.22f, 0);
        col.attachChild(capital);

        architectureNode.attachChild(col);
        collisionManager.addWallBox(x, z, 0.35f, 0.35f);
    }

    private void createSculpturePedestal(float x, float z, Material baseMat, Material goldMat) {
        Node ped = new Node("FoyerSculpture");
        ped.setLocalTranslation(x, 0, z);

        Geometry plinth = new Geometry("PedestalBase", new Box(0.65f, 0.55f, 0.65f));
        plinth.setMaterial(baseMat);
        plinth.setLocalTranslation(0, 0.55f, 0);
        ped.attachChild(plinth);

        Geometry trim = new Geometry("PedestalTrim", new Box(0.70f, 0.04f, 0.70f));
        trim.setMaterial(goldMat);
        trim.setLocalTranslation(0, 1.12f, 0);
        ped.attachChild(trim);

        // Abstract golden museum sculpture
        Geometry ring1 = new Geometry("SculptureCore", new Box(0.28f, 0.28f, 0.28f));
        ring1.setMaterial(goldMat);
        ring1.setLocalTranslation(0, 1.55f, 0);
        ring1.setLocalRotation(new Quaternion().fromAngles(0.6f, 0.7f, 0.4f));
        ped.attachChild(ring1);

        architectureNode.attachChild(ped);
        collisionManager.addWallBox(x, z, 0.72f, 0.72f);
    }

    private void createGalleryBench(String name, float x, float z, Material leatherMat, Material woodMat) {
        Node bench = new Node(name);
        bench.setLocalTranslation(x, 0, z);

        Geometry seat = new Geometry("Seat", new Box(1.3f, 0.09f, 0.48f));
        seat.setMaterial(leatherMat);
        seat.setLocalTranslation(0, 0.46f, 0);
        bench.attachChild(seat);

        Geometry legL = new Geometry("LegL", new Box(0.08f, 0.21f, 0.42f));
        legL.setMaterial(woodMat);
        legL.setLocalTranslation(-1.05f, 0.21f, 0);
        bench.attachChild(legL);

        Geometry legR = new Geometry("LegR", new Box(0.08f, 0.21f, 0.42f));
        legR.setMaterial(woodMat);
        legR.setLocalTranslation(1.05f, 0.21f, 0);
        bench.attachChild(legR);

        architectureNode.attachChild(bench);
        collisionManager.addWallBox(x, z, 1.35f, 0.52f);
    }

    private void buildRoomSigns(List<GalleryRoom> rooms) {
        Map<Integer, String> names = new HashMap<>();
        for (GalleryRoom r : rooms) {
            names.put(r.getRoomId(), r.getRoomName());
        }
        createSignPlaque(names.getOrDefault(1, "Renaissance Gallery"), -3.72f, 3.85f, 9f, FastMath.HALF_PI);
        createSignPlaque(names.getOrDefault(2, "Impressionist Gallery"), 3.72f, 3.85f, 9f, -FastMath.HALF_PI);
        createSignPlaque(names.getOrDefault(3, "Modern Art Gallery"), -3.72f, 3.85f, -9f, FastMath.HALF_PI);
        createSignPlaque(names.getOrDefault(4, "Custom Exhibition Gallery"), 3.72f, 3.85f, -9f, -FastMath.HALF_PI);
    }

    private void createSignPlaque(String text, float x, float y, float z, float yaw) {
        Node signNode = new Node("Sign_" + text);
        signNode.setLocalTranslation(x, y, z);
        signNode.setLocalRotation(new Quaternion().fromAngleAxis(yaw, Vector3f.UNIT_Y));

        Material plaqueMat = createLitMaterial(new ColorRGBA(0.16f, 0.13f, 0.10f, 1f), 0.35f);
        Geometry board = new Geometry("SignBoard", new Box(1.85f, 0.28f, 0.04f));
        board.setMaterial(plaqueMat);
        signNode.attachChild(board);

        BitmapText bt = new BitmapText(labelFont);
        bt.setSize(0.20f);
        bt.setColor(new ColorRGBA(0.95f, 0.85f, 0.55f, 1f));
        bt.setText(sanitizeBitmapText(text));
        float textWidth = bt.getLineWidth();
        bt.setLocalTranslation(-textWidth / 2f, 0.10f, 0.05f);
        signNode.attachChild(bt);

        architectureNode.attachChild(signNode);
    }

    private void placePaintingsInRoom(int roomId, List<Painting> paintings) {
        if (paintings.isEmpty()) {
            return;
        }
        List<WallSlot> slots = buildRoomSlots(roomId);
        for (int i = 0; i < paintings.size() && i < slots.size(); i++) {
            mountPainting(paintings.get(i), slots.get(i));
        }
    }

    private record WallSlot(float x, float y, float z, float yawRadians) {
    }

    private List<WallSlot> buildRoomSlots(int roomId) {
        List<WallSlot> slots = new ArrayList<>();
        boolean isWest = (roomId == 1 || roomId == 3);
        boolean isNorthWing = (roomId == 1 || roomId == 2);

        float minX = isWest ? -19.75f : 4.25f;
        float maxX = isWest ? -4.25f : 19.75f;
        float minZ = isNorthWing ? 0.25f : -15.75f;
        float maxZ = isNorthWing ? 15.75f : -0.25f;

        float centerX = (minX + maxX) / 2f;
        float centerZ = (minZ + maxZ) / 2f;
        float wallY = 2.55f;

        float farWallX = isWest ? minX : maxX;
        float farYaw = isWest ? FastMath.HALF_PI : -FastMath.HALF_PI;
        slots.add(new WallSlot(farWallX, wallY, centerZ - 4.4f, farYaw));
        slots.add(new WallSlot(farWallX, wallY, centerZ, farYaw));
        slots.add(new WallSlot(farWallX, wallY, centerZ + 4.4f, farYaw));

        slots.add(new WallSlot(centerX - 4.2f, wallY, minZ, 0f));
        slots.add(new WallSlot(centerX, wallY, minZ, 0f));
        slots.add(new WallSlot(centerX + 4.2f, wallY, minZ, 0f));

        slots.add(new WallSlot(centerX - 4.2f, wallY, maxZ, FastMath.PI));
        slots.add(new WallSlot(centerX, wallY, maxZ, FastMath.PI));
        slots.add(new WallSlot(centerX + 4.2f, wallY, maxZ, FastMath.PI));

        slots.add(new WallSlot(centerX - 2.6f, wallY, centerZ - 1.6f, 0f));
        slots.add(new WallSlot(centerX + 2.6f, wallY, centerZ - 1.6f, 0f));
        slots.add(new WallSlot(centerX - 2.6f, wallY, centerZ + 1.6f, FastMath.PI));
        slots.add(new WallSlot(centerX + 2.6f, wallY, centerZ + 1.6f, FastMath.PI));

        return slots;
    }

    private void mountPainting(Painting painting, WallSlot slot) {
        PaintingManager.LoadedArtworkImage loaded = PaintingManager.loadOrFallbackImage(painting);
        BufferedImage img = loaded.image();

        float aspect = (float) img.getWidth() / Math.max(1, img.getHeight());
        float maxHeight = 2.15f;
        float maxWidth = 2.95f;
        float canvasHeight = maxHeight;
        float canvasWidth = canvasHeight * aspect;
        if (canvasWidth > maxWidth) {
            canvasWidth = maxWidth;
            canvasHeight = canvasWidth / aspect;
        }

        Node exhibit = new Node("Exhibit_" + painting.getId());
        exhibit.setLocalTranslation(slot.x(), slot.y(), slot.z());
        Quaternion rot = new Quaternion().fromAngleAxis(slot.yawRadians(), Vector3f.UNIT_Y);
        exhibit.setLocalRotation(rot);

        // Ornate museum frame (dark walnut + champagne gold inner fillet)
        float frameBorder = 0.12f;
        Material outerFrameMat = createLitMaterial(new ColorRGBA(0.20f, 0.14f, 0.09f, 1f), 0.4f);
        Geometry outerFrame = new Geometry("Frame_" + painting.getId(),
                new Box(canvasWidth / 2f + frameBorder, canvasHeight / 2f + frameBorder, 0.045f));
        outerFrame.setMaterial(outerFrameMat);
        outerFrame.setLocalTranslation(0, 0, 0.045f);
        outerFrame.setUserData("paintingId", painting.getId());
        exhibit.attachChild(outerFrame);

        Material goldTrimMat = createLitMaterial(new ColorRGBA(0.80f, 0.65f, 0.28f, 1f), 0.65f);
        Geometry goldTrim = new Geometry("GoldTrim_" + painting.getId(),
                new Box(canvasWidth / 2f + 0.035f, canvasHeight / 2f + 0.035f, 0.05f));
        goldTrim.setMaterial(goldTrimMat);
        goldTrim.setLocalTranslation(0, 0, 0.052f);
        goldTrim.setUserData("paintingId", painting.getId());
        exhibit.attachChild(goldTrim);

        // Painting canvas
        AWTLoader loader = new AWTLoader();
        Image jmeImage = loader.load(img, true);
        Texture2D tex = new Texture2D(jmeImage);
        tex.setMinFilter(Texture.MinFilter.Trilinear);
        tex.setMagFilter(Texture.MagFilter.Bilinear);
        Material canvasMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        canvasMat.setTexture("ColorMap", tex);

        Geometry canvas = new Geometry("Canvas_" + painting.getId(),
                new Box(canvasWidth / 2f, canvasHeight / 2f, 0.01f));
        canvas.setMaterial(canvasMat);
        canvas.setLocalTranslation(0, 0, 0.105f);
        canvas.setUserData("paintingId", painting.getId());
        exhibit.attachChild(canvas);

        // Gallery Picture Light Bar mounted just above the frame
        Geometry lightBar = new Geometry("PicLight_" + painting.getId(), new Box(0.45f, 0.03f, 0.12f));
        lightBar.setMaterial(goldTrimMat);
        lightBar.setLocalTranslation(0, canvasHeight / 2f + frameBorder + 0.16f, 0.22f);
        exhibit.attachChild(lightBar);

        // Velvet rope stanchions in front of the artwork
        Material brassMat = goldTrimMat;
        Material velvetMat = createLitMaterial(new ColorRGBA(0.48f, 0.08f, 0.10f, 1f), 0.15f);
        float stanchionZ = 0.85f;
        float stanchionHalfW = Math.max(0.95f, canvasWidth / 2f);
        addStanchionPost(exhibit, -stanchionHalfW, -slot.y() + 0.45f, stanchionZ, brassMat);
        addStanchionPost(exhibit, stanchionHalfW, -slot.y() + 0.45f, stanchionZ, brassMat);
        Geometry rope = new Geometry("VelvetRope_" + painting.getId(), new Box(stanchionHalfW, 0.022f, 0.022f));
        rope.setMaterial(velvetMat);
        rope.setLocalTranslation(0, -slot.y() + 0.78f, stanchionZ);
        exhibit.attachChild(rope);

        // Museum wall label plaque underneath the frame
        float labelY = -(canvasHeight / 2f + frameBorder + 0.28f);
        Material plaqueMat = createLitMaterial(new ColorRGBA(0.14f, 0.12f, 0.11f, 1f), 0.25f);
        Geometry plaque = new Geometry("Plaque_" + painting.getId(), new Box(1.0f, 0.16f, 0.02f));
        plaque.setMaterial(plaqueMat);
        plaque.setLocalTranslation(0, labelY, 0.02f);
        plaque.setUserData("paintingId", painting.getId());
        exhibit.attachChild(plaque);

        BitmapText bt = new BitmapText(labelFont);
        bt.setSize(0.11f);
        bt.setColor(new ColorRGBA(0.96f, 0.92f, 0.84f, 1f));
        String yearPart = (painting.getYear() != null && !painting.getYear().isBlank())
                ? " (" + painting.getYear() + ")" : "";
        bt.setText(sanitizeBitmapText(painting.getTitle() + "\n" + painting.getArtist() + yearPart));
        bt.setQueueBucket(RenderQueue.Bucket.Transparent);
        bt.setLocalTranslation(-0.90f, labelY + 0.11f, 0.045f);
        exhibit.attachChild(bt);

        exhibitsNode.attachChild(exhibit);

        // Warm gallery spotlight illuminating the artwork
        if (rootNodeRef != null) {
            Vector3f lightOffset = rot.mult(new Vector3f(0, 1.6f, 1.8f));
            Vector3f targetDir = rot.mult(new Vector3f(0, -0.55f, -1.0f)).normalizeLocal();
            SpotLight spot = new SpotLight();
            spot.setPosition(new Vector3f(slot.x() + lightOffset.x, slot.y() + lightOffset.y, slot.z() + lightOffset.z));
            spot.setDirection(targetDir);
            spot.setSpotRange(8.5f);
            spot.setSpotInnerAngle(16f * FastMath.DEG_TO_RAD);
            spot.setSpotOuterAngle(34f * FastMath.DEG_TO_RAD);
            spot.setColor(new ColorRGBA(1.0f, 0.94f, 0.82f, 1f).mult(1.15f));
            rootNodeRef.addLight(spot);
            paintingSpotlights.add(spot);
        }

        // Anchor for proximity detection
        Vector3f forwardOffset = rot.mult(new Vector3f(0, 0, 1.65f));
        exhibitAnchors.add(new ArtworkProximityDetector.ExhibitAnchor(
                painting,
                slot.x() + forwardOffset.x,
                slot.y(),
                slot.z() + forwardOffset.z
        ));
    }

    private void addStanchionPost(Node parent, float x, float yCenter, float z, Material brassMat) {
        Geometry base = new Geometry("StanchionBase", new Box(0.11f, 0.025f, 0.11f));
        base.setMaterial(brassMat);
        base.setLocalTranslation(x, yCenter - 0.425f, z);
        parent.attachChild(base);

        Geometry post = new Geometry("StanchionPost", new Box(0.025f, 0.42f, 0.025f));
        post.setMaterial(brassMat);
        post.setLocalTranslation(x, yCenter, z);
        parent.attachChild(post);
    }

    private Material createLitMaterial(ColorRGBA color, float shininess) {
        Material mat = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        mat.setBoolean("UseMaterialColors", true);
        mat.setColor("Diffuse", color);
        mat.setColor("Ambient", color.mult(0.8f));
        mat.setColor("Specular", new ColorRGBA(0.30f, 0.28f, 0.24f, 1f));
        mat.setFloat("Shininess", Math.max(1f, shininess * 64f));
        return mat;
    }

    private Material createTexturedLitMaterial(Texture2D tex, ColorRGBA tint, float shininess) {
        Material mat = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        mat.setTexture("DiffuseMap", tex);
        mat.setBoolean("UseMaterialColors", true);
        mat.setColor("Diffuse", tint);
        mat.setColor("Ambient", tint.mult(0.85f));
        mat.setColor("Specular", new ColorRGBA(0.28f, 0.26f, 0.22f, 1f));
        mat.setFloat("Shininess", Math.max(1f, shininess * 64f));
        return mat;
    }

    // --- Procedural Architectural Texture Generators ---

    private Texture2D createMarbleFloorTexture() {
        int size = 512;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(new Color(224, 214, 196));
        g.fillRect(0, 0, size, size);

        Random rng = new Random(42);
        // Subtle marble veining
        g.setStroke(new BasicStroke(1.6f));
        for (int i = 0; i < 28; i++) {
            g.setColor(new Color(196, 184, 165, 95));
            int x1 = rng.nextInt(size);
            int y1 = rng.nextInt(size);
            int x2 = x1 + rng.nextInt(180) - 90;
            int y2 = y1 + rng.nextInt(180) - 90;
            g.drawLine(x1, y1, x2, y2);
        }

        // Tile grid grout lines (2x2 tiles per texture)
        g.setColor(new Color(172, 160, 142));
        g.setStroke(new BasicStroke(3f));
        g.drawRect(0, 0, size - 1, size - 1);
        g.drawLine(size / 2, 0, size / 2, size);
        g.drawLine(0, size / 2, size, size / 2);

        g.dispose();
        return new Texture2D(new AWTLoader().load(img, true));
    }

    private Texture2D createCarpetRunnerTexture() {
        int size = 256;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setPaint(new GradientPaint(0, 0, new Color(102, 28, 30), size, 0, new Color(84, 22, 24)));
        g.fillRect(0, 0, size, size);

        // Gold border stripes
        g.setColor(new Color(196, 158, 76));
        g.fillRect(10, 0, 8, size);
        g.fillRect(size - 18, 0, 8, size);
        g.dispose();
        return new Texture2D(new AWTLoader().load(img, true));
    }

    private Texture2D createPlasterWallTexture() {
        int size = 256;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(238, 232, 220));
        g.fillRect(0, 0, size, size);

        Random rng = new Random(7);
        for (int i = 0; i < 650; i++) {
            int shade = 225 + rng.nextInt(22);
            g.setColor(new Color(shade, shade - 5, shade - 12, 70));
            int x = rng.nextInt(size);
            int y = rng.nextInt(size);
            g.fillRect(x, y, 4, 4);
        }
        g.dispose();
        return new Texture2D(new AWTLoader().load(img, true));
    }

    private Texture2D createCofferedCeilingTexture() {
        int size = 256;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(238, 234, 226));
        g.fillRect(0, 0, size, size);
        g.setColor(new Color(208, 200, 186));
        g.setStroke(new BasicStroke(8f));
        g.drawRect(8, 8, size - 16, size - 16);
        g.setColor(new Color(225, 219, 208));
        g.setStroke(new BasicStroke(3f));
        g.drawRect(24, 24, size - 48, size - 48);
        g.dispose();
        return new Texture2D(new AWTLoader().load(img, true));
    }

    /**
     * Converts Unicode dashes and special characters into ASCII equivalents so jMonkeyEngine's
     * Default.fnt bitmap font never drops hyphens in year ranges like "1435-1521".
     */
    public static String sanitizeBitmapText(String text) {
        if (text == null) {
            return "";
        }
        return text
                .replace('\u2013', '-') // en-dash
                .replace('\u2014', '-') // em-dash
                .replace('\u2212', '-') // minus sign
                .replace('\u2018', '\'')
                .replace('\u2019', '\'')
                .replace('\u201C', '"')
                .replace('\u201D', '"')
                .replace("é", "e")
                .replace("è", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("á", "a");
    }
}
