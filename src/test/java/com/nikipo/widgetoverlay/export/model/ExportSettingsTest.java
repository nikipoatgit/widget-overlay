package com.nikipo.widgetoverlay.export.model;

import com.nikipo.widgetoverlay.export.model.ExportSettings.Quality;
import com.nikipo.widgetoverlay.export.model.ExportSettings.Resolution;
import com.nikipo.widgetoverlay.media.RotatedBox;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExportSettingsTest {

    private static final RotatedBox WIDE = RotatedBox.of(16 / 9.0, 0);

    private final ExportSettings settings = new ExportSettings();

    @Test
    void usesTheVideosSizeAndTheUsualBitrateUnlessChanged() {
        assertEquals(new OutputFormat(1920, 1080, 30, 8_000_000), settings.output(WIDE, 1080, 30));
        assertEquals(new OutputFormat(1280, 720, 60, 7_500_000), settings.output(WIDE, 720, 60));
        assertEquals(new OutputFormat(1280, 720, 144, 10_000_000), settings.output(WIDE, 720, 144));
    }

    @Test
    void enlargesASmallVideoForSharperGauges() {
        settings.setResolution(Resolution.UHD);
        assertEquals(new OutputFormat(3840, 2160, 30, 40_000_000), settings.output(WIDE, 480, 30));
    }

    @Test
    void followsTheRotation() {
        RotatedBox upright = RotatedBox.of(16 / 9.0, 90);
        OutputFormat source = settings.output(upright, 1080, 30);
        assertEquals(1080, source.width());
        assertEquals(1920, source.height());
        settings.setResolution(Resolution.HD);
        assertEquals(720, settings.output(upright, 1080, 30).width());
    }

    @Test
    void sizesAreAlwaysEven() {
        for (double degrees = 0; degrees < 360; degrees += 7.3) {
            OutputFormat output = settings.output(RotatedBox.of(1.37, degrees), 405, 25);
            assertTrue(output.width() % 2 == 0 && output.height() % 2 == 0, output.toString());
        }
    }

    @Test
    void qualityAndCodecChangeTheBitrate() {
        settings.setQuality(Quality.HIGH);
        settings.setCodec(VideoCodec.H265);
        assertEquals(9_600_000, settings.output(WIDE, 1080, 30).videoBitrate());
        settings.setQuality(Quality.CUSTOM);
        settings.setCustomMbps(20);
        settings.setFrameRate(25);
        assertEquals(new OutputFormat(1920, 1080, 25, 20_000_000), settings.output(WIDE, 1080, 60));
    }

    @Test
    void staysBelowTheHighestBitrateOfAv1() {
        settings.setQuality(Quality.CUSTOM);
        settings.setCustomMbps(120);
        assertEquals(120_000_000, settings.output(WIDE, 1080, 30).videoBitrate());
        settings.setCodec(VideoCodec.AV1);
        assertEquals(100_000_000, settings.output(WIDE, 1080, 30).videoBitrate());
    }
}
