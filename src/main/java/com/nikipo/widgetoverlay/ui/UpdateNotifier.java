package com.nikipo.widgetoverlay.ui;

import com.nikipo.widgetoverlay.overlay.widget.WidgetStore;
import com.nikipo.widgetoverlay.settings.Settings;
import com.nikipo.widgetoverlay.update.ReleaseCheck;
import com.nikipo.widgetoverlay.update.WidgetDownload;
import com.nikipo.widgetoverlay.util.AppVersion;
import javafx.application.HostServices;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

/** Looks for updates once, without the user noticing, and adds a notice if there is one. */
final class UpdateNotifier {

    private static final Logger logger = LoggerFactory.getLogger(UpdateNotifier.class);

    private final NotificationButton notifications;
    private final HostServices browser;
    private final WidgetStore widgetStore;
    private final WidgetDownload widgetDownload;

    UpdateNotifier(NotificationButton notifications, HostServices browser, WidgetStore widgetStore) {
        this.notifications = notifications;
        this.browser = browser;
        this.widgetStore = widgetStore;
        this.widgetDownload = new WidgetDownload(widgetStore);
    }

    void start() {
        boolean online = Settings.getInstance().isLookForUpdates();
        runInBackground(() -> {
            // Widgets that were downloaded before are used without internet too.
            widgetStore.load();
            if (online) {
                lookForRelease();
                lookForWidgets();
            }
        });
    }

    private static void runInBackground(Runnable work) {
        Thread.ofPlatform().daemon().name("updates").start(work);
    }

    private void lookForRelease() {
        try {
            ReleaseCheck.findNewerVersion().ifPresent(version -> Platform.runLater(() -> showRelease(version)));
        } catch (IOException | RuntimeException e) {
            // Usually there is no internet. Not an error, and nothing the user has to know.
            logger.info("Could not look for a new version: {}", e.getMessage());
        }
    }

    private void showRelease(String version) {
        notifications.add("A new release is available",
                "Version " + version + " can be downloaded from GitHub. You have version " + AppVersion.CURRENT + ".",
                "Open download page", notice -> {
                    notifications.closePanel();
                    browser.showDocument(ReleaseCheck.DOWNLOAD_PAGE);
                });
    }

    private void lookForWidgets() {
        try {
            List<WidgetDownload.Entry> found = widgetDownload.findNew();
            if (!found.isEmpty()) {
                Platform.runLater(() -> notifications.add("New widgets are available",
                        "New or better widgets can be downloaded: " + found.size() + ".", "Download",
                        notice -> download(found, notice)));
            }
        } catch (IOException | RuntimeException e) {
            logger.info("Could not look for new widgets: {}", e.getMessage());
        }
    }

    private void download(List<WidgetDownload.Entry> found, NotificationButton.Notice notice) {
        notice.show("Downloading the widgets...", false);
        runInBackground(() -> {
            boolean complete = widgetDownload.install(found);
            Platform.runLater(() -> notice.show(complete ? "The new widgets are ready. You can use them now."
                    : "Not all widgets could be downloaded. Your other widgets still work. Check the internet "
                            + "connection and try again.",
                    !complete));
        });
    }
}
