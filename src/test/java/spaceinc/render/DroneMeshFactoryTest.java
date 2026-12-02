package spaceinc.render;

import spaceinc.drones.DroneType;
import spaceinc.testsupport.GraphicsTest;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shapes of the four kinds of drone. */
@GraphicsTest
class DroneMeshFactoryTest {
    private static ScreenMeshData shape(DroneType.Model model) {
        Mesh mesh = DroneMeshFactory.createFor(model);
        ScreenMeshData data = ScreenMeshData.read(mesh);
        mesh.dispose();
        return data;
    }

    @ParameterizedTest
    @CsvSource({ "MINING, 60", "COMBAT, 28", "BUILDER, 60", "LOGISTICS, 204" })
    void eachModelHasItsOwnPartsWithTheShipsMaterials(DroneType.Model model, int triangles) {
        ScreenMeshData data = shape(model);

        assertEquals(triangles, data.triangles().size());
        assertTrue(data.vertices().stream().allMatch(v -> Math.abs(v.normal().length() - 1f) < 1e-4f));
        assertTrue(data.vertices().stream().anyMatch(v -> v.u() == 0.9f), "a glowing part");
        assertTrue(data.vertices().stream().allMatch(v -> v.u() == 0.1f || v.u() == 0.5f || v.u() == 0.9f));
    }

    private static double extent(DroneType.Model model, ToDoubleFunction<Vector3f> axis) {
        return shape(model).vertices().stream().mapToDouble(v -> axis.applyAsDouble(v.position())).max()
            .orElseThrow();
    }

    @ParameterizedTest
    @CsvSource({ "MINING, 0.34, 0.60", "COMBAT, 0.62, 0.56", "BUILDER, 0.43, 0.52", "LOGISTICS, 0.56, 0.755" })
    void eachModelHasItsOwnOutline(DroneType.Model model, double halfWidth, double nose) {
        assertEquals(halfWidth, extent(model, p -> p.x), 1e-4);
        assertEquals(nose, extent(model, p -> p.z), 1e-4);
    }

    @ParameterizedTest
    @EnumSource(DroneType.Model.class)
    void eachModelIsTheSameLeftAndRight(DroneType.Model model) {
        List<Vector3f> points = shape(model).vertices().stream().map(ScreenMeshData.Vertex::position).toList();

        for (Vector3f p : points) {
            Vector3f mirrored = new Vector3f(p).mul(-1f, 1f, 1f);
            assertTrue(points.stream().anyMatch(o -> o.distance(mirrored) < 1e-4f), p.toString());
        }
    }

    /** The boxes a drone is built from: twelve triangles each, in the order they were added. */
    private static List<List<ScreenMeshData.Triangle>> boxes(DroneType.Model model) {
        List<ScreenMeshData.Triangle> all = shape(model).triangles();
        List<List<ScreenMeshData.Triangle>> boxes = new ArrayList<>();
        for (int i = 0; i + 12 <= all.size(); i += 12) boxes.add(all.subList(i, i + 12));
        return boxes;
    }

    private static Vector3f middleOf(List<ScreenMeshData.Triangle> box) {
        Vector3f sum = new Vector3f();
        box.forEach(t -> sum.add(t.middle()));
        return sum.div(box.size());
    }

    /** Triangles of the boxes that face into their own box, judged along the given axis. */
    private static long inward(DroneType.Model model, ToDoubleFunction<Vector3f> axis) {
        long count = 0;
        for (List<ScreenMeshData.Triangle> box : boxes(model)) {
            Vector3f centre = middleOf(box);
            count += box.stream().filter(t -> axis.applyAsDouble(t.facing()) != 0.0
                && t.facing().dot(t.middle().sub(centre)) < 0f).count();
        }
        return count;
    }

    @ParameterizedTest
    @EnumSource(value = DroneType.Model.class, names = { "MINING", "BUILDER", "LOGISTICS" })
    void theTopBottomFrontAndBackOfEveryBoxFaceOutward(DroneType.Model model) {
        assertEquals(0, inward(model, f -> f.y));
        assertEquals(0, inward(model, f -> f.z));
    }

    @Test
    void theSidesOfEveryBoxFaceOutward() {
        assertEquals(0, inward(DroneType.Model.MINING, f -> f.x));
        assertEquals(0, inward(DroneType.Model.BUILDER, f -> f.x));
        assertEquals(0, inward(DroneType.Model.LOGISTICS, f -> f.x));
    }

    @Test
    void theHaulerIsTheBulkiestDrone() {
        for (DroneType.Model other : List.of(DroneType.Model.MINING, DroneType.Model.BUILDER)) {
            assertTrue(extent(DroneType.Model.LOGISTICS, p -> p.x) > extent(other, p -> p.x), other.name());
            assertTrue(extent(DroneType.Model.LOGISTICS, p -> -p.z) > extent(other, p -> -p.z), other.name());
        }
    }

    @Test
    void theCombatDronesWingsCanBeSeenFromBothSides() {
        List<ScreenMeshData.Triangle> wings = shape(DroneType.Model.COMBAT).triangles().subList(12, 16);

        assertEquals(2, wings.stream().filter(t -> t.facing().y > 0f).count());
        assertEquals(2, wings.stream().filter(t -> t.facing().y < 0f).count());
    }
}
