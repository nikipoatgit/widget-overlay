package com.nikipo.ardupilotoverlay.media;

import org.bytedeco.ffmpeg.avutil.LogCallback;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacpp.BytePointer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Writes FFmpeg's errors to the log of the app. FFmpeg prints them to a console, which an installed app does not
 * have. A damaged video causes thousands, so only the first ones of each kind are kept.
 */
public final class FFmpegLog extends LogCallback {

    private static final Logger logger = LoggerFactory.getLogger(FFmpegLog.class);
    private static final int REPEATS = 3;
    /** Must not be garbage collected while FFmpeg uses it. */
    private static final FFmpegLog INSTANCE = new FFmpegLog();

    private final Map<String, Integer> kinds = new HashMap<>();

    FFmpegLog() {
    }

    public static void start() {
        avutil.av_log_set_level(avutil.AV_LOG_ERROR);
        avutil.setLogCallback(INSTANCE);
    }

    @Override
    public void call(int level, BytePointer message) {
        String text = message.getString().strip();
        if (!text.isEmpty() && isWanted(text)) {
            logger.warn(text);
        }
    }

    /** Messages of the same kind only differ in their numbers and addresses. */
    synchronized boolean isWanted(String text) {
        return kinds.merge(text.replaceAll("0x\\p{XDigit}+|\\d+", ""), 1, Integer::sum) <= REPEATS;
    }
}
