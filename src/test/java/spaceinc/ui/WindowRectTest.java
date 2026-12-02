package spaceinc.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WindowRectTest {
    private static final WindowRect AREA = new WindowRect(10f, 20f, 100f, 50f);

    @ParameterizedTest
    @CsvSource({
        "10, 20, true", "110, 70, true", "60, 45, true",
        "9.9, 45, false", "110.1, 45, false", "60, 19.9, false", "60, 70.1, false",
    })
    void containsItsInsideAndEdges(float x, float y, boolean inside) {
        assertEquals(inside, AREA.contains(x, y));
    }

    @Test
    void theOverlapIsWhatBothCover() {
        WindowRect other = new WindowRect(60f, 0f, 100f, 40f);

        assertEquals(new WindowRect(60f, 20f, 50f, 20f), AREA.overlap(other));
        assertEquals(AREA.overlap(other), other.overlap(AREA));
    }

    @Test
    void areasApartHaveANegativeOverlap() {
        WindowRect shared = AREA.overlap(new WindowRect(200f, 100f, 10f, 10f));

        assertEquals(new WindowRect(200f, 100f, -90f, -30f), shared);
    }

    @ParameterizedTest
    @CsvSource({
        // Already fine.
        "30, 40, 600, 300, 30, 40, 600, 300",
        // Off each edge of a 1000 by 800 screen.
        "-50, -60, 600, 300, 0, 0, 600, 300",
        "900, 700, 600, 300, 400, 500, 600, 300",
        // Smaller than the market's smallest size, then bigger than the screen.
        "30, 40, 10, 10, 30, 40, 540, 220",
        "30, 40, 3000, 3000, 0, 0, 1000, 800",
    })
    void aSavedWindowIsBroughtOnScreenAtAUsableSize(float x, float y, float width, float height,
            float toX, float toY, float toWidth, float toHeight) {
        WindowRect fitted = new WindowRect(x, y, width, height).fittedInto(UiWindow.MARKET, 1000f, 800f);

        assertEquals(new WindowRect(toX, toY, toWidth, toHeight), fitted);
    }

    @Test
    void onAScreenTooSmallTheSmallestSizeWinsAtTheTopLeft() {
        WindowRect fitted = new WindowRect(30f, 40f, 600f, 300f).fittedInto(UiWindow.MARKET, 320f, 200f);

        assertEquals(new WindowRect(0f, 0f, 540f, 220f), fitted);
    }
}
