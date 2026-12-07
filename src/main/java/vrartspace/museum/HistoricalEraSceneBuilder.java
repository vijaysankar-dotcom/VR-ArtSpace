package vrartspace.museum;

import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.light.PointLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Cylinder;
import com.jme3.scene.shape.Sphere;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import com.jme3.texture.plugins.AWTLoader;
import vrartspace.artwork.Painting;
import vrartspace.artwork.PaintingManager;

import java.awt.image.BufferedImage;

/**
 * Builds an immersive 3D Historical Era & Place scene for any selected painting,
 * complete with era-matched environment, sky/lighting, wooden easel with the artwork,
 * a 3D artist figure actively painting it, and era signage.
 */
public class HistoricalEraSceneBuilder {

    public record EraInfo(
            String place,
            String eraLabel,
            ColorRGBA skyColor,
            ColorRGBA groundColor,
            ColorRGBA accentColor,
            ColorRGBA artistCoatColor,
            boolean outdoor
    ) {
    }

    public static class BuiltEraScene {
        public final Node eraNode = new Node("HistoricalEraScene");
        public final EraInfo eraInfo;
        public Node paintingArmPivot;
        public float animTime = 0f;

        public BuiltEraScene(EraInfo eraInfo) {
            this.eraInfo = eraInfo;
        }

        public void update(float tpf) {
            if (paintingArmPivot != null) {
                animTime += tpf;
                float swing = FastMath.sin(animTime * 2.4f) * 0.14f;
                float lift = FastMath.cos(animTime * 1.6f) * 0.08f;
                paintingArmPivot.setLocalRotation(new Quaternion().fromAngles(-0.95f + lift, swing, 0.15f));
            }
        }
    }

    private final AssetManager assetManager;
    private final BitmapFont font;

    public HistoricalEraSceneBuilder(AssetManager assetManager) {
        this.assetManager = assetManager;
        this.font = assetManager.loadFont("Interface/Fonts/Default.fnt");
    }

    public BuiltEraScene buildEraScene(Painting painting, CollisionManager collisionManager) {
        EraInfo era = resolveEraInfo(painting);
        BuiltEraScene scene = new BuiltEraScene(era);
        collisionManager.clear();

        // Lighting for the historical era
        AmbientLight ambient = new AmbientLight();
        ambient.setColor(era.outdoor()
                ? new ColorRGBA(0.55f, 0.55f, 0.58f, 1f)
                : new ColorRGBA(0.48f, 0.43f, 0.36f, 1f));
        scene.eraNode.addLight(ambient);

        DirectionalLight sun = new DirectionalLight();
        sun.setDirection(new Vector3f(-0.4f, -0.85f, -0.45f).normalizeLocal());
        sun.setColor(era.outdoor()
                ? new ColorRGBA(0.95f, 0.90f, 0.80f, 1f)
                : new ColorRGBA(1.0f, 0.88f, 0.68f, 1f));
        scene.eraNode.addLight(sun);

        PointLight studioLamp = new PointLight();
        studioLamp.setPosition(new Vector3f(0f, 4.2f, -1.5f));
        studioLamp.setRadius(18f);
        studioLamp.setColor(new ColorRGBA(1.0f, 0.92f, 0.78f, 1f));
        scene.eraNode.addLight(studioLamp);

        // Ground / Floor
        Material groundMat = createLitMaterial(era.groundColor(), 0.15f);
        Geometry ground = new Geometry("EraGround", new Box(16f, 0.1f, 16f));
        ground.setMaterial(groundMat);
        ground.setLocalTranslation(0, -0.1f, 0);
        scene.eraNode.attachChild(ground);

        // Perimeter boundaries so the visitor stays inside the era stage
        collisionManager.addWallBox(0, -14.5f, 15f, 0.5f);
        collisionManager.addWallBox(0, 14.5f, 15f, 0.5f);
        collisionManager.addWallBox(-14.5f, 0, 0.5f, 15f);
        collisionManager.addWallBox(14.5f, 0, 0.5f, 15f);

        if (era.outdoor()) {
            buildOutdoorEraProps(scene.eraNode, era, painting);
        } else {
            buildStudioEraProps(scene.eraNode, era);
        }

        // Easel + Painting + Artist Figure at (0, 0, -3.5)
        buildEaselAndArtwork(scene.eraNode, painting, new Vector3f(0f, 0f, -3.5f));
        scene.paintingArmPivot = buildArtistFigure(scene.eraNode, painting, era, new Vector3f(-1.05f, 0f, -2.55f));
        buildEraSignage(scene.eraNode, painting, era, new Vector3f(2.4f, 0f, -3.1f));

        // Paint palette table beside the artist
        buildPaletteTable(scene.eraNode, new Vector3f(-2.1f, 0f, -3.1f), collisionManager);

        return scene;
    }

    private void buildStudioEraProps(Node root, EraInfo era) {
        Material stoneWall = createLitMaterial(era.accentColor(), 0.08f);
        Material beamMat = createLitMaterial(new ColorRGBA(0.24f, 0.16f, 0.10f, 1f), 0.25f);

        // Back Atelier Wall with a warm arched-style window opening
        Geometry backLeft = new Geometry("AtelierBackL", new Box(5.5f, 3.0f, 0.25f));
        backLeft.setMaterial(stoneWall);
        backLeft.setLocalTranslation(-6.5f, 3.0f, -8.5f);
        root.attachChild(backLeft);

        Geometry backRight = new Geometry("AtelierBackR", new Box(5.5f, 3.0f, 0.25f));
        backRight.setMaterial(stoneWall);
        backRight.setLocalTranslation(6.5f, 3.0f, -8.5f);
        root.attachChild(backRight);

        Geometry backTop = new Geometry("AtelierTop", new Box(3.0f, 1.1f, 0.25f));
        backTop.setMaterial(stoneWall);
        backTop.setLocalTranslation(0f, 4.9f, -8.5f);
        root.attachChild(backTop);

        Geometry backSill = new Geometry("AtelierSill", new Box(3.0f, 0.6f, 0.25f));
        backSill.setMaterial(stoneWall);
        backSill.setLocalTranslation(0f, 0.6f, -8.5f);
        root.attachChild(backSill);

        // Side stone walls & wooden ceiling beams
        Geometry sideL = new Geometry("AtelierSideL", new Box(0.25f, 3.0f, 8.5f));
        sideL.setMaterial(stoneWall);
        sideL.setLocalTranslation(-11.8f, 3.0f, 0f);
        root.attachChild(sideL);

        Geometry sideR = new Geometry("AtelierSideR", new Box(0.25f, 3.0f, 8.5f));
        sideR.setMaterial(stoneWall);
        sideR.setLocalTranslation(11.8f, 3.0f, 0f);
        root.attachChild(sideR);

        for (int z = -6; z <= 6; z += 4) {
            Geometry beam = new Geometry("Beam_" + z, new Box(11.8f, 0.18f, 0.22f));
            beam.setMaterial(beamMat);
            beam.setLocalTranslation(0f, 5.6f, z);
            root.attachChild(beam);
        }
    }

    private void buildOutdoorEraProps(Node root, EraInfo era, Painting painting) {
        Material stoneMat = createLitMaterial(new ColorRGBA(0.68f, 0.65f, 0.60f, 1f), 0.15f);
        Material woodMat = createLitMaterial(new ColorRGBA(0.32f, 0.21f, 0.13f, 1f), 0.2f);
        Material foliageMat = createLitMaterial(new ColorRGBA(0.18f, 0.34f, 0.20f, 1f), 0.1f);

        // Low stone balustrade / terrace railing
        Geometry rail = new Geometry("TerraceRail", new Box(8.0f, 0.45f, 0.25f));
        rail.setMaterial(stoneMat);
        rail.setLocalTranslation(0f, 0.45f, -7.8f);
        root.attachChild(rail);

        String titleLower = painting.getTitle() == null ? "" : painting.getTitle().toLowerCase();
        if (titleLower.contains("water lilies") || titleLower.contains("sunrise") || titleLower.contains("wave")) {
            // Shimmering water horizon plane beyond the terrace
            Material waterMat = createLitMaterial(new ColorRGBA(0.15f, 0.34f, 0.48f, 1f), 0.7f);
            Geometry water = new Geometry("EraWater", new Box(26f, 0.05f, 10f));
            water.setMaterial(waterMat);
            water.setLocalTranslation(0f, -0.05f, -18f);
            root.attachChild(water);
        }

        if (titleLower.contains("scream")) {
            // Iconic Oslo fjord wooden bridge railing
            Geometry bridgeRail = new Geometry("BridgeRail", new Box(9f, 0.08f, 0.12f));
            bridgeRail.setMaterial(woodMat);
            bridgeRail.setLocalTranslation(0f, 1.05f, -7.8f);
            root.attachChild(bridgeRail);
        } else {
            // Cypress / garden trees framing the landscape
            for (float x : new float[]{-6.5f, 6.5f, -9.0f, 9.0f}) {
                Geometry trunk = new Geometry("Trunk_" + x, new Cylinder(8, 12, 0.18f, 1.8f, true));
                trunk.setMaterial(woodMat);
                trunk.setLocalRotation(new Quaternion().fromAngleAxis(FastMath.HALF_PI, Vector3f.UNIT_X));
                trunk.setLocalTranslation(x, 0.9f, -9.5f);
                root.attachChild(trunk);

                Geometry canopy = new Geometry("Canopy_" + x, new Sphere(12, 12, 1.1f));
                canopy.setMaterial(foliageMat);
                canopy.setLocalTranslation(x, 2.5f, -9.5f);
                root.attachChild(canopy);
            }
        }
    }

    private void buildEaselAndArtwork(Node root, Painting painting, Vector3f pos) {
        Node easel = new Node("ArtistEasel");
        easel.setLocalTranslation(pos);

        Material woodMat = createLitMaterial(new ColorRGBA(0.35f, 0.22f, 0.12f, 1f), 0.25f);
        // Easel legs
        Geometry legL = new Geometry("EaselLegL", new Box(0.05f, 1.35f, 0.05f));
        legL.setMaterial(woodMat);
        legL.setLocalTranslation(-0.65f, 1.3f, 0f);
        legL.setLocalRotation(new Quaternion().fromAngles(0.08f, 0f, -0.12f));
        easel.attachChild(legL);

        Geometry legR = new Geometry("EaselLegR", new Box(0.05f, 1.35f, 0.05f));
        legR.setMaterial(woodMat);
        legR.setLocalTranslation(0.65f, 1.3f, 0f);
        legR.setLocalRotation(new Quaternion().fromAngles(0.08f, 0f, 0.12f));
        easel.attachChild(legR);

        Geometry legBack = new Geometry("EaselLegBack", new Box(0.05f, 1.4f, 0.05f));
        legBack.setMaterial(woodMat);
        legBack.setLocalTranslation(0f, 1.25f, -0.65f);
        legBack.setLocalRotation(new Quaternion().fromAngles(-0.35f, 0f, 0f));
        easel.attachChild(legBack);

        Geometry shelf = new Geometry("EaselShelf", new Box(0.95f, 0.04f, 0.12f));
        shelf.setMaterial(woodMat);
        shelf.setLocalTranslation(0f, 1.05f, 0.12f);
        easel.attachChild(shelf);

        // Painting canvas on easel
        PaintingManager.LoadedArtworkImage loaded = PaintingManager.loadOrFallbackImage(painting);
        BufferedImage img = loaded.image();
        float aspect = (float) img.getWidth() / Math.max(1, img.getHeight());
        float ch = 1.45f;
        float cw = Math.min(2.1f, ch * aspect);
        ch = cw / aspect;

        AWTLoader loader = new AWTLoader();
        Image jmeImg = loader.load(img, true);
        Texture2D tex = new Texture2D(jmeImg);
        tex.setMinFilter(Texture.MinFilter.Trilinear);
        tex.setMagFilter(Texture.MagFilter.Bilinear);
        Material canvasMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        canvasMat.setTexture("ColorMap", tex);

        Geometry canvas = new Geometry("EraCanvas", new Box(cw / 2f, ch / 2f, 0.02f));
        canvas.setMaterial(canvasMat);
        canvas.setLocalTranslation(0f, 1.08f + ch / 2f, 0.10f);
        easel.attachChild(canvas);

        root.attachChild(easel);
    }

    private Node buildArtistFigure(Node root, Painting painting, EraInfo era, Vector3f pos) {
        Node artist = new Node("ArtistFigure");
        artist.setLocalTranslation(pos);
        // Face slightly toward the easel at (0, 0, -3.5)
        artist.setLocalRotation(new Quaternion().fromAngleAxis(0.65f, Vector3f.UNIT_Y));

        Material skinMat = createLitMaterial(new ColorRGBA(0.86f, 0.70f, 0.57f, 1f), 0.15f);
        Material coatMat = createLitMaterial(era.artistCoatColor(), 0.12f);
        Material pantsMat = createLitMaterial(new ColorRGBA(0.18f, 0.16f, 0.15f, 1f), 0.1f);
        Material hatMat = createLitMaterial(new ColorRGBA(0.16f, 0.12f, 0.10f, 1f), 0.2f);
        Material brushWood = createLitMaterial(new ColorRGBA(0.45f, 0.28f, 0.15f, 1f), 0.2f);

        // Legs
        Geometry legL = new Geometry("ArtLegL", new Box(0.11f, 0.42f, 0.11f));
        legL.setMaterial(pantsMat);
        legL.setLocalTranslation(-0.13f, 0.42f, 0f);
        artist.attachChild(legL);

        Geometry legR = new Geometry("ArtLegR", new Box(0.11f, 0.42f, 0.11f));
        legR.setMaterial(pantsMat);
        legR.setLocalTranslation(0.13f, 0.42f, 0f);
        artist.attachChild(legR);

        // Torso / Artist Smock
        Geometry torso = new Geometry("ArtTorso", new Box(0.25f, 0.38f, 0.16f));
        torso.setMaterial(coatMat);
        torso.setLocalTranslation(0f, 1.18f, 0f);
        artist.attachChild(torso);

        // Head + Beret/Hair
        Geometry head = new Geometry("ArtHead", new Sphere(14, 14, 0.18f));
        head.setMaterial(skinMat);
        head.setLocalTranslation(0f, 1.74f, 0f);
        artist.attachChild(head);

        Geometry beret = new Geometry("ArtBeret", new Cylinder(12, 16, 0.20f, 0.08f, true));
        beret.setMaterial(hatMat);
        beret.setLocalRotation(new Quaternion().fromAngles(FastMath.HALF_PI - 0.18f, 0f, 0.12f));
        beret.setLocalTranslation(0.02f, 1.88f, -0.02f);
        artist.attachChild(beret);

        // Left arm (holding palette)
        Geometry armL = new Geometry("ArtArmL", new Box(0.07f, 0.28f, 0.07f));
        armL.setMaterial(coatMat);
        armL.setLocalTranslation(-0.31f, 1.24f, 0.14f);
        armL.setLocalRotation(new Quaternion().fromAngles(-0.55f, 0f, 0.15f));
        artist.attachChild(armL);

        // Right arm pivot (animated painting arm + paintbrush)
        Node armRPivot = new Node("ArtArmRPivot");
        armRPivot.setLocalTranslation(0.30f, 1.45f, 0.04f);

        Geometry armR = new Geometry("ArtArmR", new Box(0.07f, 0.30f, 0.07f));
        armR.setMaterial(coatMat);
        armR.setLocalTranslation(0f, -0.22f, 0f);
        armRPivot.attachChild(armR);

        Geometry brush = new Geometry("Paintbrush", new Box(0.015f, 0.015f, 0.24f));
        brush.setMaterial(brushWood);
        brush.setLocalTranslation(0f, -0.44f, 0.16f);
        armRPivot.attachChild(brush);

        artist.attachChild(armRPivot);

        // Floating label above the artist
        BitmapText label = new BitmapText(font);
        label.setSize(0.16f);
        label.setColor(new ColorRGBA(1f, 0.92f, 0.65f, 1f));
        label.setText(MuseumSceneManager.sanitizeBitmapText(painting.getArtist() + "\n(" + era.place() + ", " + painting.getYear() + ")"));
        label.setQueueBucket(RenderQueue.Bucket.Transparent);
        label.setLocalTranslation(-0.8f, 2.35f, 0f);
        artist.attachChild(label);

        root.attachChild(artist);
        return armRPivot;
    }

    private void buildEraSignage(Node root, Painting painting, EraInfo era, Vector3f pos) {
        Node sign = new Node("EraSign");
        sign.setLocalTranslation(pos);
        sign.setLocalRotation(new Quaternion().fromAngleAxis(-0.35f, Vector3f.UNIT_Y));

        Material postMat = createLitMaterial(new ColorRGBA(0.20f, 0.15f, 0.11f, 1f), 0.3f);
        Geometry post = new Geometry("SignPost", new Box(0.06f, 0.75f, 0.06f));
        post.setMaterial(postMat);
        post.setLocalTranslation(0f, 0.75f, 0f);
        sign.attachChild(post);

        Geometry board = new Geometry("SignBoard", new Box(1.35f, 0.45f, 0.04f));
        board.setMaterial(postMat);
        board.setLocalTranslation(0f, 1.55f, 0f);
        sign.attachChild(board);

        BitmapText bt = new BitmapText(font);
        bt.setSize(0.13f);
        bt.setColor(new ColorRGBA(0.98f, 0.91f, 0.70f, 1f));
        bt.setText(MuseumSceneManager.sanitizeBitmapText(
                painting.getTitle() + "\n" +
                "Year: " + painting.getYear() + "\n" +
                "Location: " + era.place() + "\n" +
                "Press [R] to Return to Museum"
        ));
        bt.setQueueBucket(RenderQueue.Bucket.Transparent);
        bt.setLocalTranslation(-1.20f, 1.88f, 0.05f);
        sign.attachChild(bt);

        root.attachChild(sign);
    }

    private void buildPaletteTable(Node root, Vector3f pos, CollisionManager collisionManager) {
        Material woodMat = createLitMaterial(new ColorRGBA(0.32f, 0.21f, 0.13f, 1f), 0.25f);
        Geometry table = new Geometry("PaletteTable", new Box(0.5f, 0.42f, 0.4f));
        table.setMaterial(woodMat);
        table.setLocalTranslation(pos.x, 0.42f, pos.z);
        root.attachChild(table);
        collisionManager.addWallBox(pos.x, pos.z, 0.55f, 0.45f);
    }

    public static EraInfo resolveEraInfo(Painting painting) {
        String title = painting.getTitle() == null ? "" : painting.getTitle().toLowerCase();
        if (title.contains("mona lisa")) {
            return new EraInfo("Florence, Italy", "High Renaissance Atelier",
                    new ColorRGBA(0.45f, 0.38f, 0.28f, 1f), new ColorRGBA(0.48f, 0.40f, 0.32f, 1f),
                    new ColorRGBA(0.76f, 0.68f, 0.56f, 1f), new ColorRGBA(0.36f, 0.16f, 0.14f, 1f), false);
        }
        if (title.contains("last supper")) {
            return new EraInfo("Milan, Italy (Santa Maria delle Grazie)", "Renaissance Refectory",
                    new ColorRGBA(0.38f, 0.34f, 0.30f, 1f), new ColorRGBA(0.42f, 0.37f, 0.32f, 1f),
                    new ColorRGBA(0.72f, 0.66f, 0.58f, 1f), new ColorRGBA(0.30f, 0.18f, 0.14f, 1f), false);
        }
        if (title.contains("venus")) {
            return new EraInfo("Florence, Italy (Medici Villa)", "Early Renaissance Studio",
                    new ColorRGBA(0.55f, 0.65f, 0.78f, 1f), new ColorRGBA(0.62f, 0.56f, 0.46f, 1f),
                    new ColorRGBA(0.84f, 0.78f, 0.68f, 1f), new ColorRGBA(0.44f, 0.26f, 0.18f, 1f), false);
        }
        if (title.contains("pearl earring")) {
            return new EraInfo("Delft, Netherlands", "Dutch Golden Age Studio",
                    new ColorRGBA(0.24f, 0.26f, 0.30f, 1f), new ColorRGBA(0.38f, 0.32f, 0.26f, 1f),
                    new ColorRGBA(0.66f, 0.64f, 0.58f, 1f), new ColorRGBA(0.18f, 0.22f, 0.32f, 1f), false);
        }
        if (title.contains("starry night")) {
            return new EraInfo("Saint-Remy-de-Provence, France", "Starry Night Terrace",
                    new ColorRGBA(0.08f, 0.13f, 0.28f, 1f), new ColorRGBA(0.26f, 0.30f, 0.24f, 1f),
                    new ColorRGBA(0.20f, 0.26f, 0.40f, 1f), new ColorRGBA(0.20f, 0.30f, 0.48f, 1f), true);
        }
        if (title.contains("water lilies")) {
            return new EraInfo("Giverny, France (Monet's Garden)", "Impressionist Lily Pond",
                    new ColorRGBA(0.58f, 0.74f, 0.86f, 1f), new ColorRGBA(0.34f, 0.46f, 0.30f, 1f),
                    new ColorRGBA(0.42f, 0.56f, 0.44f, 1f), new ColorRGBA(0.34f, 0.32f, 0.28f, 1f), true);
        }
        if (title.contains("sunrise")) {
            return new EraInfo("Port of Le Havre, France", "Misty Dawn Harbor",
                    new ColorRGBA(0.76f, 0.56f, 0.44f, 1f), new ColorRGBA(0.38f, 0.38f, 0.36f, 1f),
                    new ColorRGBA(0.62f, 0.56f, 0.52f, 1f), new ColorRGBA(0.24f, 0.24f, 0.28f, 1f), true);
        }
        if (title.contains("scream")) {
            return new EraInfo("Oslo Fjord, Norway (Ekeberg Hill)", "Crimson Sunset Overlook",
                    new ColorRGBA(0.72f, 0.28f, 0.16f, 1f), new ColorRGBA(0.30f, 0.22f, 0.18f, 1f),
                    new ColorRGBA(0.45f, 0.24f, 0.18f, 1f), new ColorRGBA(0.18f, 0.18f, 0.22f, 1f), true);
        }
        if (title.contains("persistence")) {
            return new EraInfo("Port Lligat, Catalonia, Spain", "Surrealist Coastal Studio",
                    new ColorRGBA(0.74f, 0.64f, 0.46f, 1f), new ColorRGBA(0.66f, 0.55f, 0.38f, 1f),
                    new ColorRGBA(0.78f, 0.72f, 0.60f, 1f), new ColorRGBA(0.26f, 0.16f, 0.16f, 1f), true);
        }
        if (title.contains("great wave")) {
            return new EraInfo("Edo Bay, Japan (View of Mt. Fuji)", "Ukiyo-e Harbor Terrace",
                    new ColorRGBA(0.68f, 0.76f, 0.82f, 1f), new ColorRGBA(0.42f, 0.38f, 0.32f, 1f),
                    new ColorRGBA(0.32f, 0.44f, 0.56f, 1f), new ColorRGBA(0.16f, 0.24f, 0.38f, 1f), true);
        }
        return new EraInfo("Artist's Historical Studio", "Master's Atelier",
                new ColorRGBA(0.34f, 0.30f, 0.26f, 1f), new ColorRGBA(0.44f, 0.38f, 0.32f, 1f),
                new ColorRGBA(0.72f, 0.68f, 0.60f, 1f), new ColorRGBA(0.28f, 0.22f, 0.18f, 1f), false);
    }

    private Material createLitMaterial(ColorRGBA color, float shininess) {
        Material mat = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        mat.setBoolean("UseMaterialColors", true);
        mat.setColor("Diffuse", color);
        mat.setColor("Ambient", color.mult(0.8f));
        mat.setColor("Specular", new ColorRGBA(0.25f, 0.25f, 0.25f, 1f));
        mat.setFloat("Shininess", Math.max(1f, shininess * 64f));
        return mat;
    }
}
