package spaceinc.render;

import spaceinc.testsupport.GraphicsTest;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL20.*;

/** Building the game's shader programs and giving them their values. */
@GraphicsTest
class ShaderTest {
    private Shader shader;

    @AfterEach
    void dispose() {
        glUseProgram(0);
        if (shader != null) shader.dispose();
    }

    @ParameterizedTest
    @CsvSource({
        "skybox, skybox", "star, star", "prominence, prominence", "corona, corona", "planet, planet",
        "ring, ring", "asteroid, asteroid", "ship, ship", "shield, shield", "shield, proto", "line, line",
        "hud, hud", "screen, bloom_bright", "screen, bloom_blur", "screen, bloom_composite",
        "screen, jump_gate_lens"
    })
    void everyShaderTheGameUsesBuilds(String vertex, String fragment) {
        shader = new Shader("shaders/" + vertex + ".vert", "shaders/" + fragment + ".frag");

        shader.use();

        assertTrue(glIsProgram(glGetInteger(GL_CURRENT_PROGRAM)));
    }

    private int lineShader() {
        shader = new Shader("shaders/line.vert", "shaders/line.frag");
        shader.use();
        return glGetInteger(GL_CURRENT_PROGRAM);
    }

    private static float[] value(int program, String name, int size) {
        float[] value = new float[size];
        glGetUniformfv(program, glGetUniformLocation(program, name), value);
        return value;
    }

    @Test
    void valuesReachTheNamedUniforms() {
        int program = lineShader();
        Matrix4f matrix = new Matrix4f().translate(1f, 2f, 3f);

        shader.setVec3("uColor", new Vector3f(0.25f, 0.5f, 0.75f));
        shader.setFloat("uOpacity", 0.4f);
        shader.setInt("uUseAlphaAttr", 1);
        shader.setMat4("uView", matrix);

        assertArrayEquals(new float[] { 0.25f, 0.5f, 0.75f }, value(program, "uColor", 3));
        assertArrayEquals(new float[] { 0.4f }, value(program, "uOpacity", 1));
        assertEquals(1, glGetUniformi(program, glGetUniformLocation(program, "uUseAlphaAttr")));
        assertArrayEquals(matrix.get(new float[16]), value(program, "uView", 16));
    }

    @Test
    void aValueSetAgainReplacesTheFirst() {
        int program = lineShader();

        shader.setFloat("uOpacity", 0.4f);
        shader.setFloat("uOpacity", 0.9f);

        assertArrayEquals(new float[] { 0.9f }, value(program, "uOpacity", 1));
    }

    @Test
    void namesTheProgramDoesNotHaveAreIgnored() {
        lineShader();

        shader.setInt("uMissing", 1);
        shader.setFloat("uMissing", 1f);
        shader.setVec3("uMissing", 1f, 2f, 3f);
        shader.setVec4("uMissing", new Vector4f());
        shader.setMat4("uMissing", new Matrix4f());

        assertEquals(org.lwjgl.opengl.GL11.GL_NO_ERROR, org.lwjgl.opengl.GL11.glGetError());
    }

    @Test
    void disposingDeletesTheProgram() {
        int program = lineShader();
        glUseProgram(0);

        shader.dispose();
        shader = null;

        assertFalse(glIsProgram(program));
    }

    private static String failure(String vertex, String fragment) {
        return assertThrows(RuntimeException.class, () -> new Shader(vertex, fragment)).getMessage();
    }

    @Test
    void aMissingFileIsNamed() {
        assertEquals("Missing shader resource: shaders/none.vert",
            failure("shaders/none.vert", "shaders/line.frag"));
    }

    @Test
    void sourceThatDoesNotCompileIsNamedWithTheReason() {
        // A vertex shader's source cannot compile as a fragment shader.
        String message = failure("shaders/screen.vert", "shaders/screen.vert");

        assertTrue(message.startsWith("Shader compile error in shaders/screen.vert:\n"), message);
    }
}
