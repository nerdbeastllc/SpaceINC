package spaceinc.render;

import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.lang.reflect.Field;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL15.*;

/**
 * The shape a mesh holds, read back from the graphics card.
 */
record ScreenMeshData(List<Vertex> vertices, int[] indices) {
    /** One corner: position, normal and the two texture coordinates. */
    record Vertex(Vector3f position, Vector3f normal, float u, float v) {}

    /** Three corners in the order they are drawn. */
    record Triangle(Vertex a, Vertex b, Vertex c) {
        Vector3f middle() {
            return new Vector3f(a.position()).add(b.position()).add(c.position()).div(3f);
        }

        /** The way the front of the triangle faces, going by the order of its corners. */
        Vector3f facing() {
            Vector3f first = new Vector3f(b.position()).sub(a.position());
            return first.cross(new Vector3f(c.position()).sub(a.position()));
        }

        boolean isEveryCorner(java.util.function.Predicate<Vertex> test) {
            return test.test(a) && test.test(b) && test.test(c);
        }
    }

    static ScreenMeshData read(Mesh mesh) {
        glBindBuffer(GL_ARRAY_BUFFER, intField(mesh, "vbo"));
        FloatBuffer floats = MemoryUtil.memAllocFloat(glGetBufferParameteri(GL_ARRAY_BUFFER, GL_BUFFER_SIZE) / 4);
        glGetBufferSubData(GL_ARRAY_BUFFER, 0, floats);
        List<Vertex> vertices = new ArrayList<>();
        for (int i = 0; i < floats.capacity(); i += 8) vertices.add(vertex(floats, i));
        MemoryUtil.memFree(floats);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        return new ScreenMeshData(vertices, indicesOf(mesh));
    }

    private static Vertex vertex(FloatBuffer f, int i) {
        return new Vertex(new Vector3f(f.get(i), f.get(i + 1), f.get(i + 2)),
            new Vector3f(f.get(i + 3), f.get(i + 4), f.get(i + 5)), f.get(i + 6), f.get(i + 7));
    }

    private static int[] indicesOf(Mesh mesh) {
        glBindBuffer(GL_ARRAY_BUFFER, intField(mesh, "ebo"));
        IntBuffer ints = MemoryUtil.memAllocInt(intField(mesh, "vertexCount"));
        glGetBufferSubData(GL_ARRAY_BUFFER, 0, ints);
        int[] indices = new int[ints.capacity()];
        ints.get(indices);
        MemoryUtil.memFree(ints);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        return indices;
    }

    static int intField(Object owner, String name) {
        try {
            Field field = owner.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(owner);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    List<Triangle> triangles() {
        List<Triangle> triangles = new ArrayList<>();
        for (int i = 0; i + 2 < indices.length; i += 3) {
            triangles.add(new Triangle(vertices.get(indices[i]), vertices.get(indices[i + 1]),
                vertices.get(indices[i + 2])));
        }
        return triangles;
    }
}
