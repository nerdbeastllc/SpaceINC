package spaceinc.testsupport;

import spaceinc.ui.WindowRect;

import java.awt.image.BufferedImage;
import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Looks at pictures taken from the test window. Colours are packed as 0xRRGGBB.
 */
public final class ScreenPixels {
    private ScreenPixels() {}

    public static int at(BufferedImage picture, float x, float y) {
        return picture.getRGB((int) x, (int) y) & 0xFFFFFF;
    }

    public static int red(int color) {
        return color >> 16 & 255;
    }

    public static int green(int color) {
        return color >> 8 & 255;
    }

    public static int blue(int color) {
        return color & 255;
    }

    /** The sum of the three channels. */
    public static int brightness(int color) {
        return red(color) + green(color) + blue(color);
    }

    public static void assertColor(int expected, int actual) {
        assertEquals(red(expected), red(actual), 3, "red of " + Integer.toHexString(actual));
        assertEquals(green(expected), green(actual), 3, "green of " + Integer.toHexString(actual));
        assertEquals(blue(expected), blue(actual), 3, "blue of " + Integer.toHexString(actual));
    }

    /** How many pixels in an area have a colour that passes. */
    public static int count(BufferedImage picture, WindowRect area, IntPredicate passes) {
        WindowRect inside = area.overlap(new WindowRect(0f, 0f, picture.getWidth(), picture.getHeight()));
        int found = 0;
        for (int y = (int) inside.y(); y < (int) (inside.y() + inside.height()); y++) {
            for (int x = (int) inside.x(); x < (int) (inside.x() + inside.width()); x++) {
                if (passes.test(at(picture, x, y))) found++;
            }
        }
        return found;
    }

    /** How many pixels in an area are not close to black. */
    public static int lit(BufferedImage picture, WindowRect area) {
        return count(picture, area, c -> brightness(c) > 120);
    }

    /** How many pixels differ visibly between two pictures of the same size, in an area. */
    public static int changed(BufferedImage before, BufferedImage after, WindowRect area) {
        int found = 0;
        for (int y = (int) area.y(); y < (int) (area.y() + area.height()); y++) {
            for (int x = (int) area.x(); x < (int) (area.x() + area.width()); x++) {
                if (differs(at(before, x, y), at(after, x, y))) found++;
            }
        }
        return found;
    }

    private static boolean differs(int a, int b) {
        return Math.abs(red(a) - red(b)) + Math.abs(green(a) - green(b)) + Math.abs(blue(a) - blue(b)) > 6;
    }
}
