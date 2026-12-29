package com.nikipo.widgetoverlay.overlay.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogSyncTest {

    @Test
    void startsTogetherWithTheVideoAtFirst() {
        assertEquals(12.5, LogSync.NONE.logSeconds(12.5));
    }

    @Test
    void theOffsetIsThePlaceOfTheVideoInTheLog() {
        assertEquals(30, new LogSync(30, 1).logSeconds(0));
        assertEquals(30, new LogSync(-30, 1).videoSeconds(0), "the log starts later than the video");
    }

    @Test
    void matchingShowsAMomentOfTheLogAtAVideoTime() {
        LogSync sync = new LogSync(0, 2).matching(30, 5);

        assertEquals(30, sync.logSeconds(5));
        assertEquals(32, sync.logSeconds(6), "twice as fast");
        assertEquals(6, sync.videoSeconds(32));
    }

    @Test
    void anotherSpeedKeepsOneMomentInItsPlace() {
        LogSync sync = new LogSync(30, 1).withSpeed(0.5, 4);

        assertEquals(34, sync.logSeconds(4));
        assertEquals(39, sync.logSeconds(14), "ten seconds of the video now show five of the log");
        assertEquals(LogSync.MIN_SPEED, sync.withSpeed(0, 0).speed());
    }
}
