package com.nikipo.ardupilotoverlay.media;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FFmpegLogTest {

    @Test
    void keepsOnlyTheFirstMessagesOfEachKind() {
        FFmpegLog log = new FFmpegLog();
        for (int i = 0; i < 3; i++) {
            assertTrue(log.isWanted("[h264 @ 0x7b0fe916c30" + i + "] Invalid NAL unit size (-1 > " + i + ")."));
        }
        assertFalse(log.isWanted("[h264 @ 0x7b0fe9527580] Invalid NAL unit size (-1 > 406)."));
        assertTrue(log.isWanted("Failed to initialise VAAPI connection: -1"), "another kind");
    }
}
