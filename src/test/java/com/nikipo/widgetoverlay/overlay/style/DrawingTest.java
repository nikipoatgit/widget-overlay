package com.nikipo.widgetoverlay.overlay.style;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class DrawingTest {

    private static final int WIDTH = 100;

    /** An L at the left, with its foot pointing to the right. */
    private static BufferedImage drawL(boolean flipped) {
        BufferedImage image = new BufferedImage(WIDTH, 40, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        if (flipped) {
            g.translate(WIDTH, 0);
            g.scale(-1, 1);
        }
        Graphics2D part = Drawing.unflipped(g, 10, 20);
        part.setColor(Color.WHITE);
        part.fill(new Rectangle(10, 0, 5, 30));
        part.fill(new Rectangle(10, 25, 20, 5));
        part.dispose();
        g.dispose();
        return image;
    }

    @Test
    void partsOfAFlippedWidgetMoveToTheOtherSideWithoutBeingMirrored() {
        BufferedImage usual = drawL(false);
        BufferedImage flipped = drawL(true);
        // The L from 10 to 30 is now from 70 to 90.
        for (int x = 0; x < 40; x++) {
            for (int y = 0; y < 40; y++) {
                assertEquals(usual.getRGB(x, y), flipped.getRGB(x + 60, y), x + "," + y);
            }
        }
        assertNotEquals(0, usual.getRGB(12, 5));
    }
}
