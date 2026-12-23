package com.nikipo.ardupilotoverlay.ui;

import com.nikipo.ardupilotoverlay.videoplayer.ColorAdjustment;
import com.nikipo.ardupilotoverlay.videoplayer.RotatedBox;
import com.nikipo.ardupilotoverlay.videoplayer.VideoEngine;
import com.nikipo.ardupilotoverlay.videoplayer.VideoInfo;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelBuffer;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.scene.layout.Pane;

import java.nio.ByteBuffer;

public class VideoStage extends Region {

    private final ImageView imageView = new ImageView();
    private final Pane widgetLayer = new Pane();
    private final ColorAdjust colorAdjust = new ColorAdjust();
    private WritableImage image;
    private PixelBuffer<ByteBuffer> pixelBuffer;

    private double mediaAspect = 16.0 / 9.0;
    private double rotationDegrees;

    public VideoStage() {
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);
        imageView.setEffect(colorAdjust);
        getChildren().addAll(imageView, widgetLayer);
        setStyle("-fx-background-color: black;");
    }

    public ImageView getImageView() {
        return imageView;
    }

    public Pane getWidgetLayer() {
        return widgetLayer;
    }

    public void setMediaAspect(double mediaAspect) {
        if (Double.isFinite(mediaAspect) && mediaAspect > 0) {
            this.mediaAspect = mediaAspect;
            requestLayout();
        }
    }

    /** Applies the project's rotation, opacity, and colour settings. */
    public void apply(VideoInfo info) {
        rotationDegrees = info.getRotationDegrees();
        imageView.setOpacity(info.getOpacityPercent() / 100.0);
        ColorAdjustment color = ColorAdjustment.of(info);
        colorAdjust.setBrightness(color.brightness());
        colorAdjust.setContrast(color.contrast());
        colorAdjust.setSaturation(color.saturation());
        colorAdjust.setHue(color.hue());
        requestLayout();
    }

    /** Displays a decoded frame. Must be called on the JavaFX thread. */
    public void showFrame(VideoEngine.VideoFrame frame) {
        int width = frame.width();
        int height = frame.height();
        if (image == null || image.getWidth() != width || image.getHeight() != height) {
            pixelBuffer = new PixelBuffer<>(width, height,
                    ByteBuffer.allocateDirect(width * height * 4), PixelFormat.getByteBgraPreInstance());
            image = new WritableImage(pixelBuffer);
            imageView.setImage(image);
        }
        pixelBuffer.updateBuffer(buffer -> {
            buffer.getBuffer().clear().put(frame.pixels()).flip();
            return null;
        });
    }

    @Override
    protected double computeMinWidth(double height) {
        return 0;
    }

    @Override
    protected double computeMinHeight(double width) {
        return 0;
    }

    @Override
    protected double computePrefWidth(double height) {
        return 640;
    }

    @Override
    protected double computePrefHeight(double width) {
        return 360;
    }

    @Override
    protected double computeMaxWidth(double height) {
        return Double.MAX_VALUE;
    }

    @Override
    protected double computeMaxHeight(double width) {
        return Double.MAX_VALUE;
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth();
        double height = getHeight();
        RotatedBox box = RotatedBox.of(mediaAspect, rotationDegrees);
        double videoHeight = Math.min(width / box.width(), height / box.height());
        double videoWidth = videoHeight * mediaAspect;
        double x = (width - videoWidth) / 2.0;
        double y = (height - videoHeight) / 2.0;

        imageView.setFitWidth(videoWidth);
        imageView.setFitHeight(videoHeight);
        imageView.relocate(x, y);
        imageView.setRotate(rotationDegrees);

        // Widgets stay upright, so they use the box around the rotated video.
        double layerWidth = videoHeight * box.width();
        double layerHeight = videoHeight * box.height();
        widgetLayer.resizeRelocate((width - layerWidth) / 2.0, (height - layerHeight) / 2.0,
                layerWidth, layerHeight);
    }
}
