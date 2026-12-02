package spaceinc.render;

import spaceinc.combat.hostiles.HostileSpawner;

import java.util.ArrayList;
import java.util.List;

/**
 * Low-poly meshes for the hostile hulls, built like the drone meshes. UV.x picks the
 * material: 0.1 hull, 0.5 dark frame, 0.9 glowing engine.
 */
final class HostileMeshFactory {
    private HostileMeshFactory() {}

    static Mesh createFor(String hullKey) {
        return HostileSpawner.RAIDER.equals(hullKey) ? createRaider() : createSkiff();
    }

    /** Skiff: a scrap-built wedge with a cargo grab slung under it and one ragged engine. */
    static Mesh createSkiff() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();
        DroneMeshFactory.addBox(v, idx, new float[]{0f, 0f, 0f}, new float[]{0.22f, 0.10f, 0.46f}, 0.1f);
        for (int side = -1; side <= 1; side += 2) {
            float[] a = {side * 0.20f, 0f, 0.30f};
            float[] b = {side * 0.58f, -0.06f, -0.34f};
            float[] c = {side * 0.20f, 0f, -0.40f};
            Mesh.addTri(v, idx, new float[][]{a, b, c}, 0.5f);
            Mesh.addTri(v, idx, new float[][]{a, c, b}, 0.5f);
        }
        DroneMeshFactory.addBox(v, idx, new float[]{0f, -0.18f, 0.18f}, new float[]{0.10f, 0.08f, 0.16f}, 0.5f);
        DroneMeshFactory.addBox(v, idx, new float[]{0f, 0.02f, -0.50f}, new float[]{0.12f, 0.08f, 0.06f}, 0.9f);
        return Mesh.buildFromLists(v, idx);
    }

    /** Raider: a heavier brawler with a gun on each shoulder and twin engines. */
    static Mesh createRaider() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();
        DroneMeshFactory.addBox(v, idx, new float[]{0f, 0f, 0f}, new float[]{0.30f, 0.16f, 0.56f}, 0.1f);
        DroneMeshFactory.addBox(v, idx, new float[]{0f, 0.18f, 0.10f}, new float[]{0.14f, 0.08f, 0.22f}, 0.5f);
        for (int side = -1; side <= 1; side += 2) {
            DroneMeshFactory.addBox(v, idx, new float[]{side * 0.42f, 0.04f, 0.06f}, new float[]{0.12f, 0.08f, 0.30f}, 0.1f);
            DroneMeshFactory.addBox(v, idx, new float[]{side * 0.42f, 0.08f, 0.46f}, new float[]{0.03f, 0.03f, 0.16f}, 0.5f);
            DroneMeshFactory.addBox(v, idx, new float[]{side * 0.16f, 0f, -0.62f}, new float[]{0.08f, 0.08f, 0.06f}, 0.9f);
        }
        return Mesh.buildFromLists(v, idx);
    }
}
