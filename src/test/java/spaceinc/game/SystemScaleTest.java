package spaceinc.game;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SystemScaleTest {
    @ParameterizedTest
    @CsvSource({"100, 100", "104, 100", "106, 110", "5, 40", "0, 40", "-30, 40", "20, 40", "44, 40", "205, 200", "999, 200", "35, 40"})
    void snapsToTheNearestStepInsideTheRange(float percent, int expected) {
        assertEquals(expected, SystemScale.snap(percent));
    }

    @Test
    void theEndsOfTheSliderAreTheSmallestAndLargestScales() {
        assertEquals(40, SystemScale.fromLevel(0f));
        assertEquals(200, SystemScale.fromLevel(1f));
        assertEquals(120, SystemScale.fromLevel(0.5f));
    }

    @Test
    void everyStepComesBackFromItsOwnPositionOnTheSlider() {
        for (int percent = SystemScale.MIN_PERCENT; percent <= SystemScale.MAX_PERCENT; percent += 10) {
            assertEquals(percent, SystemScale.fromLevel(SystemScale.level(percent)));
        }
    }

    @Test
    void theUsualSizeIsAFactorOfOne() {
        assertEquals(1f, SystemScale.factor(SystemScale.DEFAULT_PERCENT));
        assertEquals(0.2f, SystemScale.factor(20));
    }
}
