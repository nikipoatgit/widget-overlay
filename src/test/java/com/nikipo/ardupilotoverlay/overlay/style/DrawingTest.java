package com.nikipo.ardupilotoverlay.overlay.style;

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

    @Test
    void valueAndUnitStayInOrderWhenFlipped() {
        BufferedImage[] images = new BufferedImage[2];
        for (int i = 0; i < 2; i++) {
            images[i] = new BufferedImage(200, 60, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = images[i].createGraphics();
            if (i == 1) {
                g.translate(200, 0);
                g.scale(-1, 1);
            }
            Lettering.modern(40).drawWithUnit(g, "7", 10, 50, Color.WHITE, Lettering.modern(20), "m", 5, Color.RED);
            g.dispose();
        }
        assertTrue(firstColumn(images[0], Color.WHITE) < firstColumn(images[0], Color.RED));
        assertTrue(firstColumn(images[1], Color.WHITE) < firstColumn(images[1], Color.RED));
        assertTrue(firstColumn(images[1], Color.WHITE) > 100, "still on the left");
    }

    private static int firstColumn(BufferedImage image, Color color) {
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                if (image.getRGB(x, y) == color.getRGB()) {
                    return x;
                }
            }
        }
        return fail("not drawn");
    }
}
