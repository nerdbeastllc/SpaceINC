package spaceinc.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayClockTest {
    @Test
    void aNewClockStartsAtZero() {
        assertEquals(0.0, new PlayClock().seconds());
    }

    @Test
    void theClockAddsUpTheTimeItIsGiven() {
        PlayClock clock = new PlayClock();
        clock.advance(30.0);
        clock.advance(60.0);

        assertEquals(90.0, clock.seconds(), 1e-9);
        assertEquals(1.5, clock.minutes(), 1e-9);
    }

    @Test
    void theClockNeverRunsBackwards() {
        PlayClock clock = new PlayClock();
        clock.advance(10.0);
        clock.advance(-5.0);

        assertEquals(10.0, clock.seconds(), 1e-9);
    }

    @Test
    void restoringSetsTheTimeButNeverBelowZero() {
        PlayClock clock = new PlayClock();
        clock.restore(1234.5);
        assertEquals(1234.5, clock.seconds(), 1e-9);

        clock.restore(-1.0);
        assertEquals(0.0, clock.seconds());
    }
}
