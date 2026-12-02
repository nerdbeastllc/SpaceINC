package spaceinc.render;

import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.ui.WindowRect;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL30.*;

/** The picture of the destination system seen in a jump gate. */
@GraphicsTest
class GatePreviewRendererTest {
    private static final int SIZE = 512;

    private record Painted(StarSystem.StarType type, Vector3f position, float radius, Viewpoint from) {}

    private final GalaxyMap map = new GalaxyMap();
    private final List<Painted> stars = new ArrayList<>();
    private Mesh quad;
    private GatePreviewRenderer previews;

    @BeforeEach
    void create() {
        quad = Mesh.createQuad();
        previews = new GatePreviewRenderer(quad, (type, position, radius, from, time) ->
            stars.add(new Painted(type, new Vector3f(position), radius, from)));
    }

    @AfterEach
    void dispose() {
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        previews.dispose();
        quad.dispose();
    }

    private int render(String systemId, float time) {
        stars.clear();
        return previews.render(map.findById(systemId), time);
    }

    private BufferedImage picture(String systemId, float time) {
        render(systemId, time);
        return Graphics.capture(SIZE, SIZE);
    }

    private static final WindowRect ALL = new WindowRect(0f, 0f, SIZE, SIZE);

    @ParameterizedTest
    @ValueSource(strings = { "SOL", "CENTAURI", "VEGA", "CRAB" })
    void everyStarOfTheSystemIsPaintedWithTheFirstInTheMiddle(String systemId) {
        GalaxyMap.SystemNode node = map.findById(systemId);
        List<StarSystem.StarBody> expected =
            StarSystemConfig.loadSystemStars(node.id, node.name, node.starType);

        render(systemId, 0f);

        assertEquals(expected.stream().map(s -> s.starType).toList(), stars.stream().map(Painted::type).toList());
        assertEquals(new Vector3f(), stars.get(0).position());
    }

    @Test
    void companionsCircleCloseAroundTheFirstStarWithoutTouchingIt() {
        render("CENTAURI", 0f);
        List<Painted> before = List.copyOf(stars);
        render("CENTAURI", 20f);

        assertTrue(stars.size() > 1, "Alpha Centauri has companions");
        for (int i = 1; i < stars.size(); i++) {
            float gap = stars.get(i).position().length() - stars.get(i).radius() - stars.get(0).radius();
            assertEquals(3f * i, gap, 1e-3f);
            assertTrue(stars.get(i).position().distance(before.get(i).position()) > 1f);
            assertEquals(before.get(i).position().length(), stars.get(i).position().length(), 1e-3f);
        }
    }

    @Test
    void theCameraLooksDownOnTheMiddleFromASideOfItsOwnForEachSystem() {
        render("SOL", 0f);
        Viewpoint sol = stars.get(0).from();
        render("VEGA", 0f);
        Viewpoint vega = stars.get(0).from();

        assertEquals(245f, sol.eye().length(), 0.01f);
        assertEquals(sol.eye().y, vega.eye().y, 0.01f);
        assertTrue(sol.eye().distance(vega.eye()) > 10f);
    }

    @Test
    void theSkyAndPlanetsAreDrawnIntoTheTexture() {
        int texture = render("SOL", 0f);
        int[] bound = new int[1];
        glGetFramebufferAttachmentParameteriv(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0,
            GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME, bound);

        BufferedImage picture = Graphics.capture(SIZE, SIZE);

        assertEquals(texture, bound[0]);
        assertTrue(ScreenPixels.count(picture, ALL, c -> ScreenPixels.brightness(c) > 60) > 500);
    }

    @Test
    void planetsMoveOnAsTimePasses() {
        BufferedImage start = picture("SOL", 0f);

        BufferedImage later = picture("SOL", 30f);

        assertTrue(ScreenPixels.changed(start, later, ALL) > 500);
    }

    @Test
    void theSameMomentLooksTheSame() {
        BufferedImage first = picture("SOL", 7f);

        BufferedImage again = picture("SOL", 7f);

        assertEquals(0, ScreenPixels.changed(first, again, ALL));
    }

    @Test
    void eachDestinationKeepsItsOwnImage() {
        int sol = render("SOL", 0f);

        int vega = render("VEGA", 0f);

        assertNotEquals(sol, vega);
        assertEquals(sol, render("SOL", 1f));
    }

    @Test
    void disposingForgetsTheImages() {
        int texture = render("SOL", 0f);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);

        previews.dispose();

        assertFalse(org.lwjgl.opengl.GL11.glIsTexture(texture));
        previews = new GatePreviewRenderer(quad, (type, position, radius, from, time) -> {});
    }
}
