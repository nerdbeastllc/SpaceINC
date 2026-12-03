package spaceinc.render;

import spaceinc.drones.DroneType;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds distinct low-poly 3D placeholder meshes for each drone model.
 * UV.x maps to shipShader surface materials: 0.1 = hull, 0.5 = dark frame, 0.9 = emissive core/thruster.
 */
public final class DroneMeshFactory {
    private DroneMeshFactory() {}

    public static Mesh createFor(DroneType.Model model) {
        if (model == DroneType.Model.COMBAT) return createCombatDrone();
        if (model == DroneType.Model.BUILDER) return createBuilderDrone();
        if (model == DroneType.Model.LOGISTICS) return createLogisticsDrone();
        if (model == DroneType.Model.REPAIR) return createRepairDrone();
        return createMiningDrone();
    }

    /** Mining drone: compact industrial core + twin forward drill/laser prongs + amber core. */
    public static Mesh createMiningDrone() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();

        addBox(v, idx, new float[]{0f, 0f, 0f}, new float[]{0.32f, 0.22f, 0.36f}, 0.1f);
        addBox(v, idx, new float[]{-0.26f, -0.02f, 0.34f}, new float[]{0.08f, 0.08f, 0.26f}, 0.5f);
        addBox(v, idx, new float[]{0.26f, -0.02f, 0.34f}, new float[]{0.08f, 0.08f, 0.26f}, 0.5f);
        addBox(v, idx, new float[]{0f, 0.02f, 0.40f}, new float[]{0.12f, 0.10f, 0.12f}, 0.9f);
        addBox(v, idx, new float[]{0f, 0f, -0.38f}, new float[]{0.16f, 0.10f, 0.08f}, 0.9f);
        return Mesh.buildFromLists(v, idx);
    }

    /** Combat drone: sleek dart nose + swept interceptor wings + glowing engine core. */
    public static Mesh createCombatDrone() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();

        addBox(v, idx, new float[]{0f, 0f, 0.12f}, new float[]{0.16f, 0.11f, 0.44f}, 0.5f);
        for (int s = -1; s <= 1; s += 2) {
            float[] a = { s * 0.14f, 0.04f, 0.18f };
            float[] b = { s * 0.62f, -0.04f, -0.26f };
            float[] c = { s * 0.16f, -0.02f, -0.28f };
            Mesh.addTri(v, idx, new float[][]{a, b, c}, 0.1f);
            Mesh.addTri(v, idx, new float[][]{a, c, b}, 0.1f);
        }
        addBox(v, idx, new float[]{0f, 0.02f, -0.36f}, new float[]{0.12f, 0.08f, 0.08f}, 0.9f);
        return Mesh.buildFromLists(v, idx);
    }

    /** Builder drone: wide utility frame + twin crane arms + bright beacon mast. */
    public static Mesh createBuilderDrone() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();

        addBox(v, idx, new float[]{0f, 0f, 0f}, new float[]{0.42f, 0.20f, 0.28f}, 0.1f);
        addBox(v, idx, new float[]{-0.36f, 0.14f, 0.24f}, new float[]{0.07f, 0.12f, 0.28f}, 0.5f);
        addBox(v, idx, new float[]{0.36f, 0.14f, 0.24f}, new float[]{0.07f, 0.12f, 0.28f}, 0.5f);
        addBox(v, idx, new float[]{0f, 0.26f, -0.04f}, new float[]{0.10f, 0.14f, 0.10f}, 0.9f);
        addBox(v, idx, new float[]{0f, 0f, -0.32f}, new float[]{0.18f, 0.10f, 0.08f}, 0.9f);
        return Mesh.buildFromLists(v, idx);
    }

    /**
     * Logistics drone: a bulky hauler. A long cargo container with frame rails, a small cab with a
     * glowing window up front, cargo pods clamped to both flanks, four heavy thrusters at the back
     * and docking clamps under the belly.
     */
    public static Mesh createLogisticsDrone() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();

        addBox(v, idx, new float[]{0f, 0f, -0.05f}, new float[]{0.30f, 0.26f, 0.52f}, 0.1f);
        addBox(v, idx, new float[]{0f, 0.06f, 0.62f}, new float[]{0.20f, 0.16f, 0.12f}, 0.1f);
        addBox(v, idx, new float[]{0f, 0.14f, 0.745f}, new float[]{0.15f, 0.04f, 0.01f}, 0.9f);
        for (int side = -1; side <= 1; side += 2) {
            addHaulerFlank(v, idx, side);
        }
        return Mesh.buildFromLists(v, idx);
    }

    /** Repair drone: a rounded tender with a forward mending emitter, side tool pods and a lit cross on top. */
    public static Mesh createRepairDrone() {
        List<Float> v = new ArrayList<>();
        List<Integer> idx = new ArrayList<>();

        addBox(v, idx, new float[]{0f, 0f, 0f}, new float[]{0.28f, 0.20f, 0.34f}, 0.1f);
        addBox(v, idx, new float[]{0f, -0.04f, 0.40f}, new float[]{0.06f, 0.06f, 0.12f}, 0.5f);
        addBox(v, idx, new float[]{0f, -0.04f, 0.54f}, new float[]{0.08f, 0.08f, 0.03f}, 0.9f);
        for (int side = -1; side <= 1; side += 2) {
            addBox(v, idx, new float[]{side * 0.36f, -0.02f, 0.04f}, new float[]{0.08f, 0.10f, 0.20f}, 0.5f);
        }
        addBox(v, idx, new float[]{0f, 0.24f, 0f}, new float[]{0.16f, 0.03f, 0.05f}, 0.9f);
        addBox(v, idx, new float[]{0f, 0.24f, 0f}, new float[]{0.05f, 0.03f, 0.16f}, 0.9f);
        addBox(v, idx, new float[]{0f, 0f, -0.38f}, new float[]{0.14f, 0.09f, 0.06f}, 0.9f);
        return Mesh.buildFromLists(v, idx);
    }

    /** One side of the hauler; the other side is its mirror image. */
    private static void addHaulerFlank(List<Float> v, List<Integer> idx, float side) {
        addBox(v, idx, new float[]{side * 0.24f, 0.28f, -0.05f}, new float[]{0.04f, 0.03f, 0.54f}, 0.5f);
        addBox(v, idx, new float[]{side * 0.33f, 0.10f, -0.09f}, new float[]{0.03f, 0.05f, 0.44f}, 0.5f);
        addBox(v, idx, new float[]{side * 0.44f, 0.10f, 0.12f}, new float[]{0.12f, 0.11f, 0.20f}, 0.1f);
        addBox(v, idx, new float[]{side * 0.44f, 0.10f, -0.30f}, new float[]{0.12f, 0.11f, 0.20f}, 0.1f);
        addBox(v, idx, new float[]{side * 0.24f, 0.15f, -0.62f}, new float[]{0.07f, 0.07f, 0.06f}, 0.9f);
        addBox(v, idx, new float[]{side * 0.24f, -0.15f, -0.62f}, new float[]{0.07f, 0.07f, 0.06f}, 0.9f);
        addBox(v, idx, new float[]{side * 0.18f, -0.30f, -0.05f}, new float[]{0.05f, 0.04f, 0.30f}, 0.5f);
    }

    static void addBox(List<Float> v, List<Integer> idx, float[] c, float[] h, float matUv) {
        float x0 = c[0] - h[0], x1 = c[0] + h[0];
        float y0 = c[1] - h[1], y1 = c[1] + h[1];
        float z0 = c[2] - h[2], z1 = c[2] + h[2];

        float[] p000 = {x0, y0, z0}, p100 = {x1, y0, z0}, p110 = {x1, y1, z0}, p010 = {x0, y1, z0};
        float[] p001 = {x0, y0, z1}, p101 = {x1, y0, z1}, p111 = {x1, y1, z1}, p011 = {x0, y1, z1};

        Mesh.addQuad(v, idx, new float[][]{p001, p101, p111, p011}, matUv);
        Mesh.addQuad(v, idx, new float[][]{p100, p000, p010, p110}, matUv);
        Mesh.addQuad(v, idx, new float[][]{p010, p011, p111, p110}, matUv);
        Mesh.addQuad(v, idx, new float[][]{p000, p100, p101, p001}, matUv);
        Mesh.addQuad(v, idx, new float[][]{p100, p110, p111, p101}, matUv);
        Mesh.addQuad(v, idx, new float[][]{p000, p001, p011, p010}, matUv);
    }
}
