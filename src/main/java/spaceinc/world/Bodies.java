package spaceinc.world;

import spaceinc.items.MineralRegistry;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** The planets and moons of a system, seen the same way: for surveys and outposts. */
public final class Bodies {
    static final int GAS_GIANT = 1;
    static final int ICE_GIANT = 5;

    private Bodies() {}

    /** A planet or a moon; exactly one of the two is set. */
    public record Body(StarSystem.Planet planet, StarSystem.Moon moon) {
        public String name() {
            return planet != null ? planet.name : moon.name;
        }

        public String category() {
            return planet != null ? planet.getCategory() : moon.category;
        }

        public float radius() {
            return planet != null ? planet.radius : moon.radius;
        }

        /** Its live position, which moves as it orbits. */
        public Vector3f position() {
            return planet != null ? planet.position : moon.position;
        }

        /** A gas or ice giant: harvesters work it, mines cannot. */
        public boolean isGiant() {
            return planet != null && (planet.planetType == GAS_GIANT || planet.planetType == ICE_GIANT);
        }

        /** Ores a survey found here. */
        public List<MineralRegistry.OreDeposit> surveyed() {
            return planet != null ? planet.surveyed : moon.surveyed;
        }

        /** Adds an ore a survey found, once. */
        public void addSurveyed(MineralRegistry.OreDeposit deposit) {
            if (surveyed().stream().anyMatch(d -> d.ore == deposit.ore)) return;
            List<MineralRegistry.OreDeposit> found = join(surveyed(), List.of(deposit));
            if (planet != null) {
                planet.surveyed = found;
            } else {
                moon.surveyed = found;
                moon.deposits = join(moon.deposits, List.of(deposit));
            }
        }
    }

    /** Every planet, each followed by its moons. */
    public static List<Body> all(StarSystem sys) {
        List<Body> bodies = new ArrayList<>();
        for (StarSystem.Planet p : sys.planets) {
            bodies.add(new Body(p, null));
            for (StarSystem.Moon m : p.moons) bodies.add(new Body(null, m));
        }
        return bodies;
    }

    /** The planet or moon with this name, or null. */
    public static Body find(StarSystem sys, String name) {
        if (name == null) return null;
        for (Body b : all(sys)) {
            if (b.name().equals(name)) return b;
        }
        return null;
    }

    /** How many planets and moons a list of planets holds. */
    public static int count(List<StarSystem.Planet> planets) {
        int n = planets.size();
        for (StarSystem.Planet p : planets) n += p.moons.size();
        return n;
    }

    static List<MineralRegistry.OreDeposit> join(List<MineralRegistry.OreDeposit> a, List<MineralRegistry.OreDeposit> b) {
        if (b.isEmpty()) return a;
        List<MineralRegistry.OreDeposit> all = new ArrayList<>(a);
        all.addAll(b);
        return List.copyOf(all);
    }
}
