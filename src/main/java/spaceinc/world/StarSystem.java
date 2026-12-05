package spaceinc.world;

import spaceinc.config.ReputationRules;
import spaceinc.config.StationRules;

import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.render.Mesh;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class StarSystem {
    public enum StarType {
        O_HYPERGIANT,
        B_BLUE_SUPERGIANT,
        A_WHITE_BLUE,
        F_YELLOW_WHITE,
        G_SOL_YELLOW,
        K_ORANGE_DWARF,
        M_RED_DWARF,
        M_RED_GIANT,
        L_BROWN_DWARF,
        WOLF_RAYET,
        WHITE_DWARF,
        NEUTRON_MAGNETAR;

        public String displayName = "";
        public float radius;
        public float granulationScale;
        public float hdrIntensity;
        public final Vector3f hotColor = new Vector3f();
        public final Vector3f midColor = new Vector3f();
        public final Vector3f coolColor = new Vector3f();
        public final Vector3f coronaColor = new Vector3f();
        public final Vector3f lightColor = new Vector3f();

        static {
            for (StarType t : values()) StarSystemConfig.applyStarType(t);
        }
    }

    public static class BodyPalette {
        public final Vector3f colorA;
        public final Vector3f colorB;
        public final Vector3f colorC;

        public BodyPalette(Vector3f colorA, Vector3f colorB, Vector3f colorC) {
            this.colorA = saturate(colorA);
            this.colorB = saturate(colorB);
            this.colorC = saturate(colorC);
        }

        private static Vector3f saturate(Vector3f c) {
            float luma = 0.299f * c.x + 0.587f * c.y + 0.114f * c.z;
            float r = clampColor((luma + (c.x - luma) * 1.48f) * 1.08f);
            float g = clampColor((luma + (c.y - luma) * 1.48f) * 1.08f);
            float b = clampColor((luma + (c.z - luma) * 1.48f) * 1.08f);
            return new Vector3f(r, g, b);
        }

        private static float clampColor(float v) {
            return Math.max(0.0f, Math.min(1.35f, v));
        }
    }

    public static class OrbitSpec {
        public final float orbitRadius;
        public final float startAngle;
        public final float orbitSpeed;
        public final float inclinationOrTilt;

        public OrbitSpec(float orbitRadius, float startAngle, float orbitSpeed, float inclinationOrTilt) {
            this.orbitRadius = orbitRadius;
            this.startAngle = startAngle;
            this.orbitSpeed = orbitSpeed;
            this.inclinationOrTilt = inclinationOrTilt;
        }
    }

    public static class Moon {
        public final String name;
        public final int planetType;
        public final float orbitRadius;
        public double angle;
        public final float orbitSpeed;
        public final float inclination;
        public final float radius;
        public final Vector3f colorA;
        public final Vector3f colorB;
        public final Vector3f colorC;
        public final Vector3f position = new Vector3f();
        public final String category;
        public List<MineralRegistry.OreDeposit> deposits;
        /** Ores a survey found, already in deposits. */
        public List<MineralRegistry.OreDeposit> surveyed = List.of();
        public Mesh orbitMesh;

        public Moon(String name, int planetType, float radius, OrbitSpec orbit, BodyPalette palette) {
            this.name = name;
            this.planetType = planetType;
            this.radius = radius;
            this.orbitRadius = orbit.orbitRadius;
            this.angle = orbit.startAngle;
            this.orbitSpeed = orbit.orbitSpeed;
            this.inclination = orbit.inclinationOrTilt;
            this.colorA = palette.colorA;
            this.colorB = palette.colorB;
            this.colorC = palette.colorC;
            this.category = resolveMoonCategory(name, planetType);
            this.deposits = MineralRegistry.forMoon(name, planetType, true);
        }

        private static String resolveMoonCategory(String name, int planetType) {
            if (planetType == 6) return "VOLCANIC MOON";
            if ("TITAN".equals(name)) return "HAZY HYDROCARBON MOON";
            if (planetType == 7) return "ICY OCEAN MOON";
            return "ROCKY / CRATERED MOON";
        }
    }

    public static class Planet {
        public final String name;
        public final int planetType;
        public final float orbitRadius;
        public double angle;
        public final float orbitSpeed;
        public final float radius;
        public final float axialTilt;
        public final float spinSpeed;
        public final boolean hasRings;
        public final boolean isBinaryPluto;
        public final float binaryOffset;
        public final Vector3f colorA;
        public final Vector3f colorB;
        public final Vector3f colorC;
        public final Vector3f barycenter = new Vector3f();
        public final Vector3f position = new Vector3f();
        public String parentStarId = null;
        public final List<Moon> moons = new ArrayList<>();
        /** Ores a survey found, added to the usual ones. */
        public List<MineralRegistry.OreDeposit> surveyed = List.of();
        public Mesh orbitMesh;
        public Mesh ringMesh;

        public Planet(String name, int planetType, float radius, OrbitSpec orbit,
                      float spinSpeed, boolean hasRings, BodyPalette palette) {
            this(name, planetType, radius, orbit, spinSpeed, hasRings, false, 0f, palette);
        }

        public Planet(String name, int planetType, float radius, OrbitSpec orbit,
                      float spinSpeed, boolean hasRings, boolean isBinaryPluto,
                      float binaryOffset, BodyPalette palette) {
            this.name = name;
            this.planetType = planetType;
            this.radius = radius;
            this.orbitRadius = orbit.orbitRadius;
            this.angle = orbit.startAngle;
            this.orbitSpeed = orbit.orbitSpeed;
            this.axialTilt = orbit.inclinationOrTilt;
            this.spinSpeed = spinSpeed;
            this.hasRings = hasRings;
            this.isBinaryPluto = isBinaryPluto;
            this.binaryOffset = binaryOffset;
            this.colorA = palette.colorA;
            this.colorB = palette.colorB;
            this.colorC = palette.colorC;
        }

        public Planet addMoon(Moon m) {
            moons.add(m);
            return this;
        }

        public String getCategory() {
            if (isBinaryPluto) return "BINARY DWARF PLANET";
            return switch (planetType) {
                case 0 -> "TERRAN WORLD";
                case 1 -> "GAS GIANT";
                case 3 -> "VENUSIAN WORLD";
                case 4 -> "MARTIAN TERRESTRIAL";
                case 5 -> "ICE GIANT";
                default -> "ROCKY TERRESTRIAL";
            };
        }

        public List<MineralRegistry.OreDeposit> getDeposits(boolean isCoreFederation) {
            List<MineralRegistry.OreDeposit> found = MineralRegistry.forPlanet(name, planetType, isCoreFederation);
            return surveyed.isEmpty() ? found : Bodies.join(found, surveyed);
        }
    }

    public static class JumpGate {
        public final String targetSystemId;
        public final String targetSystemName;
        public final boolean isFrontier;
        public final Vector3f position = new Vector3f();
        public final float radius = StarSystemConfig.jumpGateStyle().radius();
        /** True for a gate the player built on a well; false for the core's own gates. */
        public final boolean isPlayerBuilt;

        public JumpGate(String targetSystemId, String targetSystemName, boolean isFrontier, Vector3f pos) {
            this(targetSystemId, targetSystemName, isFrontier, pos, false);
        }

        public JumpGate(String targetSystemId, String targetSystemName, boolean isFrontier, Vector3f pos, boolean isPlayerBuilt) {
            this.targetSystemId = targetSystemId;
            this.targetSystemName = targetSystemName;
            this.isFrontier = isFrontier;
            this.position.set(pos);
            this.isPlayerBuilt = isPlayerBuilt;
        }
    }

    public static class MarketStation {
        public final String id;
        public final String name;
        public final Planet hostPlanet;
        public final float orbitRadius;
        public double angle;
        public final float orbitSpeed = 0.045f;
        public final float radius = STATION_RADIUS;
        public final boolean isFactory;
        public final Vector3f position = new Vector3f();

        public MarketStation(String id, String name, Planet hostPlanet, float orbitRadius, float startAngle) {
            this(id, name, hostPlanet, orbitRadius, startAngle, false);
        }

        public MarketStation(String id, String name, Planet hostPlanet, float orbitRadius, float startAngle,
                             boolean isFactory) {
            this.id = id;
            this.name = name;
            this.hostPlanet = hostPlanet;
            this.orbitRadius = orbitRadius;
            this.angle = startAngle;
            this.isFactory = isFactory;
        }
    }

    public static class StarBody {
        public final String id;
        public final String name;
        public final StarType starType;
        public final float orbitRadius;
        public double angle;
        public final float orbitSpeed;
        public final float inclination;
        public final Vector3f position = new Vector3f();

        public StarBody(String id, String name, StarType starType, OrbitSpec orbit) {
            this.id = id;
            this.name = name;
            this.starType = starType;
            this.orbitRadius = orbit.orbitRadius;
            this.angle = orbit.startAngle;
            this.orbitSpeed = orbit.orbitSpeed;
            this.inclination = orbit.inclinationOrTilt;
            updatePosition(0f);
        }

        public void updatePosition(float orbitDt) {
            angle += orbitDt * orbitSpeed;
            if (orbitRadius <= 0.1f) { position.set(0f, 0f, 0f); return; }
            position.set(
                (float) Math.cos(angle) * orbitRadius,
                (float) Math.sin(angle) * orbitRadius * (float) Math.sin(inclination),
                (float) Math.sin(angle) * orbitRadius * (float) Math.cos(inclination)
            );
        }
    }

    private static final float STATION_RADIUS = 2.4f;

    /** How fast stars, planets, moons and asteroids orbit, relative to their listed speeds. */
    public static final float ORBIT_TIME_SCALE = 0.2f;

    public String systemName = "SOL SYSTEM";
    public boolean isCoreFederation = true;
    public StarType starType = StarType.G_SOL_YELLOW;
    public final Vector3f starPos = new Vector3f(0f, 0f, 0f);
    public final List<StarBody> stars = new ArrayList<>();
    public final List<Planet> planets = new ArrayList<>();
    public final List<JumpGate> jumpGates = new ArrayList<>();
    public final List<MarketStation> marketStations = new ArrayList<>();

    /**
     * Seconds the heavens have been moving. With each body's start angle and speed it
     * says where everything is, in whichever system is loaded.
     */
    private double orbitSeconds = 0.0;

    public double orbitSeconds() {
        return orbitSeconds;
    }

    /** The same time as asteroids and their shader take it. */
    public float orbitTime() {
        return (float) orbitSeconds;
    }

    /** Sets the time for the next system loaded, as when a saved game is restored. */
    public void setOrbitSeconds(double seconds) {
        orbitSeconds = seconds;
    }

    public StarSystem() {
        stars.addAll(StarSystemConfig.loadSystemStars("SOL", "SOL", StarType.G_SOL_YELLOW));
        planets.addAll(StarSystemConfig.loadSystemPlanets("SOL"));
    }

    public StarBody findStar(String id) {
        if (id == null) return null;
        for (StarBody sb : stars) {
            if (sb.id.equals(id)) return sb;
        }
        return null;
    }

    public void loadSystem(GalaxyMap.SystemNode node, GalaxyMap map) {
        dispose();
        stars.clear();
        planets.clear();
        jumpGates.clear();
        marketStations.clear();

        this.systemName = node.name;
        this.isCoreFederation = node.isCoreFederation;
        stars.addAll(StarSystemConfig.loadSystemStars(node.id, node.name, node.starType));
        this.starType = stars.isEmpty() ? node.starType : stars.get(0).starType;
        if (!stars.isEmpty()) starPos.set(stars.get(0).position);

        planets.addAll(StarSystemConfig.loadSystemPlanets(node.id, stars));
        refreshMoonDeposits();
        if (node.isCoreFederation) {
            spawnCoreInfrastructure(node, map);
        }
        spawnAddedStations(node.id);
        // The bodies are built at their start angles, so bring them up to the present.
        moveBodies((float) orbitSeconds);
    }

    private void refreshMoonDeposits() {
        for (Planet p : planets) {
            for (Moon m : p.moons) {
                m.deposits = Bodies.join(MineralRegistry.forMoon(m.name, m.planetType, isCoreFederation), m.surveyed);
            }
        }
    }

    private void spawnCoreInfrastructure(GalaxyMap.SystemNode node, GalaxyMap map) {
        if (!planets.isEmpty()) {
            Planet host = ("SOL".equals(node.id) && planets.size() > 2) ? planets.get(2) : planets.get(0);
            String marketId = node.id + "_MARKET";
            marketStations.add(new MarketStation(
                marketId, StationRules.get().name(marketId, node.id + " TRADE EXCHANGE"), host, stationOrbit(host), 2.2f, false));
            if ("SOL".equals(node.id)) {
                Planet factoryHost = (planets.size() > 3) ? planets.get(3) : host;
                marketStations.add(new MarketStation("SOL_FACTORY", StationRules.get().name("SOL_FACTORY", "SOL FABRICATION YARD"),
                    factoryHost, stationOrbit(factoryHost), 5.0f, true));
            }
        }
        float spread = StarSystemConfig.distanceScale();
        float lastPlanetOrbit = planets.isEmpty() ? 100.0f * spread : planets.get(planets.size() - 1).orbitRadius;
        float maxStarOrbit = 0f;
        for (StarBody sb : stars) maxStarOrbit = Math.max(maxStarOrbit, sb.orbitRadius + 40f * spread);
        float minGateR = Math.max(lastPlanetOrbit, maxStarOrbit) + 35.0f * spread;
        float maxGateR = Math.max(minGateR + 30.0f * spread, 880.0f * spread);

        int n = node.gateLinks.size();
        for (int i = 0; i < n; i++) {
            GalaxyMap.SystemNode dest = map.findById(node.gateLinks.get(i));
            float angle = 0.8f + (float) (i * (2.0 * Math.PI / Math.max(1, n)));
            float dist = minGateR + (maxGateR - minGateR) * ((i + 1.0f) / (n + 1.0f));
            jumpGates.add(new JumpGate(dest.id, dest.name, !dest.isCoreFederation,
                new Vector3f((float) Math.cos(angle) * dist, 0f, (float) Math.sin(angle) * dist)));
        }
    }

    /** Stations config/stations.yaml adds to this system, such as the Holdouts' market. */
    private void spawnAddedStations(String systemId) {
        if (planets.isEmpty()) return;
        for (StationRules.Station st : StationRules.get().addedIn(systemId)) {
            Planet host = planets.get(Math.min(st.place().planet(), planets.size()) - 1);
            marketStations.add(new MarketStation(st.id(), st.name(), host, stationOrbit(host), (float) st.place().angle(), false));
        }
    }

    /** Centre-to-centre distance of a station from its planet, worked out from the base radius. */
    private static float stationOrbit(Planet host) {
        float baseRadius = host.radius / StarSystemConfig.bodyScale();
        return OrbitClearance.station((baseRadius * 3.8f + 3.5f) * StarSystemConfig.distanceScale(),
            host.radius, STATION_RADIUS);
    }

    /**
     * Builds the meshes any planet still lacks. The renderer calls this before drawing,
     * so that a system can be loaded and moved without a graphics card.
     */
    public void ensureMeshes() {
        for (Planet p : planets) {
            if (p.orbitMesh == null) buildMeshes(p);
        }
    }

    private static void buildMeshes(Planet p) {
        p.orbitMesh = Mesh.createOrbitCircle(720, p.orbitRadius);
        if (p.hasRings) {
            p.ringMesh = "URANUS".equals(p.name)
                ? Mesh.createRing(128, 1.45f, 1.95f)
                : Mesh.createRing(140, 1.32f, 2.38f);
        }
        for (Moon m : p.moons) {
            m.orbitMesh = Mesh.createOrbitCircle(96, m.orbitRadius);
        }
    }

    public void update(float dt) {
        orbitSeconds += dt;
        moveBodies(dt);
    }

    private void moveBodies(float dt) {
        float stationDt = dt / 3.0f;
        float orbitDt = stationDt * ORBIT_TIME_SCALE;
        for (StarBody sb : stars) sb.updatePosition(orbitDt);
        if (!stars.isEmpty()) starPos.set(stars.get(0).position);
        for (Planet p : planets) updatePlanet(p, orbitDt, resolvePlanetCenter(p));
        for (MarketStation ms : marketStations) {
            ms.angle += stationDt * ms.orbitSpeed;
            ms.position.set(
                ms.hostPlanet.position.x + (float) Math.cos(ms.angle) * ms.orbitRadius,
                0.8f,
                ms.hostPlanet.position.z + (float) Math.sin(ms.angle) * ms.orbitRadius
            );
        }
    }

    private Vector3f resolvePlanetCenter(Planet p) {
        StarBody parent = findStar(p.parentStarId);
        return (parent != null) ? parent.position : new Vector3f(0f, 0f, 0f);
    }

    private static void updatePlanet(Planet p, float orbitDt, Vector3f center) {
        p.angle += orbitDt * p.orbitSpeed;
        p.barycenter.set(
            center.x + (float) Math.cos(p.angle) * p.orbitRadius,
            center.y,
            center.z + (float) Math.sin(p.angle) * p.orbitRadius
        );

        if (p.isBinaryPluto && !p.moons.isEmpty()) {
            Moon charon = p.moons.get(0);
            charon.angle += orbitDt * charon.orbitSpeed;
            float cosA = (float) Math.cos(charon.angle);
            float sinA = (float) Math.sin(charon.angle);
            p.position.set(p.barycenter.x - cosA * p.binaryOffset, p.barycenter.y - sinA * p.binaryOffset * 0.12f, p.barycenter.z - sinA * p.binaryOffset);
            charon.position.set(p.barycenter.x + cosA * charon.orbitRadius, p.barycenter.y + sinA * charon.orbitRadius * 0.12f, p.barycenter.z + sinA * charon.orbitRadius);
            return;
        }

        p.position.set(p.barycenter);
        Matrix4f tiltMat = new Matrix4f().rotateZ(p.axialTilt);
        Vector3f localOffset = new Vector3f();
        for (Moon m : p.moons) {
            m.angle += orbitDt * m.orbitSpeed;
            localOffset.set(
                (float) Math.cos(m.angle) * m.orbitRadius,
                (float) Math.sin(m.angle) * m.orbitRadius * (float) Math.sin(m.inclination),
                (float) Math.sin(m.angle) * m.orbitRadius * (float) Math.cos(m.inclination)
            );
            tiltMat.transformPosition(localOffset);
            m.position.set(p.position).add(localOffset);
        }
    }

    private static class PickCandidate {
        TargetInfo info;
        float bestT = Float.MAX_VALUE;
    }

    public TargetInfo pickCelestial(Vector3f rayOrigin, Vector3f rayDir) {
        PickCandidate best = new PickCandidate();
        pickStar(rayOrigin, rayDir, best);
        pickJumpGates(rayOrigin, rayDir, best);
        pickMarketStations(rayOrigin, rayDir, best);
        pickPlanetsAndMoons(rayOrigin, rayDir, best);
        return best.info;
    }

    private void pickStar(Vector3f rayOrigin, Vector3f rayDir, PickCandidate best) {
        for (StarBody sb : stars) {
            float t = raySphereHitT(rayOrigin, rayDir, sb.position, sb.starType.radius);
            if (t < best.bestT) {
                best.bestT = t;
                best.info = describe(sb);
            }
        }
    }

    private void pickJumpGates(Vector3f rayOrigin, Vector3f rayDir, PickCandidate best) {
        for (JumpGate g : jumpGates) {
            float gr = Math.max(g.radius * 1.6f, g.position.distance(rayOrigin) * 0.018f);
            float t = raySphereHitT(rayOrigin, rayDir, g.position, gr);
            if (t < best.bestT) {
                best.bestT = t;
                String gName = gateKind(g) + " GATE -> " + g.targetSystemName;
                String gCat = g.isPlayerBuilt ? "COMPANY JUMP GATE" : g.isFrontier ? "LONG-RANGE JUMP GATE" : "STARGATE CONDUIT";
                best.info = new TargetInfo(gName, gCat, Collections.emptyList(),
                    g.isFrontier ? "FRONTIER LINK" : "FEDERATION", g.radius, g.targetSystemId, () -> g.position);
            }
        }
    }

    private static String gateKind(JumpGate g) {
        if (g.isPlayerBuilt) return "COMPANY";
        return g.isFrontier ? "FRONTIER" : "FEDERATION";
    }

        private void pickMarketStations(Vector3f rayOrigin, Vector3f rayDir, PickCandidate best) {
        for (MarketStation ms : marketStations) {
            float sr = Math.max(ms.radius * 1.5f, ms.position.distance(rayOrigin) * 0.018f);
            float t = raySphereHitT(rayOrigin, rayDir, ms.position, sr);
            if (t < best.bestT) {
                best.bestT = t;
                best.info = describe(ms);
            }
        }
    }

    private void pickPlanetsAndMoons(Vector3f rayOrigin, Vector3f rayDir, PickCandidate best) {
        String faction = isCoreFederation ? "FEDERATION CORE" : "UNCLAIMED";
        for (Planet p : planets) {
            pickSinglePlanet(p, best, rayOrigin, rayDir);
            pickPlanetMoons(p, best, rayOrigin, rayDir);
        }
    }

    private void pickSinglePlanet(Planet p, PickCandidate best, Vector3f rayOrigin, Vector3f rayDir) {
        float pr = Math.max(p.radius * 1.25f, p.position.distance(rayOrigin) * 0.015f);
        float t = raySphereHitT(rayOrigin, rayDir, p.position, pr);
        if (t < best.bestT) {
            best.bestT = t;
            best.info = describe(p);
        }
    }

    private void pickPlanetMoons(Planet p, PickCandidate best, Vector3f rayOrigin, Vector3f rayDir) {
        for (Moon m : p.moons) {
            float mr = Math.max(m.radius * 1.8f, m.position.distance(rayOrigin) * 0.013f);
            float mt = raySphereHitT(rayOrigin, rayDir, m.position, mr);
            if (mt < best.bestT) {
                best.bestT = mt;
                best.info = describe(m);
            }
        }
    }

    public TargetInfo describe(StarBody sb) {
        String faction = isCoreFederation ? "FEDERATION CORE" : "UNCLAIMED";
        return new TargetInfo(sb.name, sb.starType.displayName,
            MineralRegistry.forStar(isCoreFederation), faction, sb.starType.radius, () -> sb.position);
    }

    public TargetInfo describe(Planet p) {
        TargetInfo info = new TargetInfo(p.name, p.getCategory(), p.getDeposits(isCoreFederation), factionName(), p.radius,
            () -> p.position);
        info.body = true;
        return info;
    }

    public TargetInfo describe(Moon m) {
        TargetInfo info = new TargetInfo(m.name, m.category, m.deposits, factionName(), m.radius, () -> m.position);
        info.body = true;
        return info;
    }

    public TargetInfo describe(MarketStation ms) {
        String owner = StationRules.get().owner(ms.id);
        String ownerName = owner == null ? "FEDERATION COMMERCE" : ReputationRules.get().factions().get(owner).name();
        String kind = ms.isFactory ? "FABRICATION YARD" : "TRADE EXCHANGE";
        return new TargetInfo(ms.name, kind + " · " + ownerName + ", " + systemName, Collections.emptyList(),
            ownerName, ms.radius, null, ms, () -> ms.position);
    }

    private String factionName() {
        return isCoreFederation ? "SOLAR FEDERATION" : "FRONTIER INDEPENDENT";
    }

    private static float raySphereHitT(Vector3f rayOrigin, Vector3f rayDir, Vector3f center, float radius) {
        Vector3f oc = new Vector3f(center).sub(rayOrigin);
        float proj = oc.dot(rayDir);
        if (proj <= 0f) return Float.MAX_VALUE;
        float d2 = oc.lengthSquared() - proj * proj;
        return (d2 <= radius * radius) ? proj : Float.MAX_VALUE;
    }

    public void dispose() {
        for (Planet p : planets) {
            disposePlanet(p);
        }
    }

    private static void disposePlanet(Planet p) {
        if (p.orbitMesh != null) p.orbitMesh.dispose();
        if (p.ringMesh != null) p.ringMesh.dispose();
        for (Moon m : p.moons) {
            if (m.orbitMesh != null) m.orbitMesh.dispose();
        }
    }
}
