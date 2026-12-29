package com.nikipo.widgetoverlay.update;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nikipo.widgetoverlay.util.AppVersion;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Asks GitHub whether a newer version of the app was released. */
public final class ReleaseCheck {

    /** Where users download the newest version. Never taken from the answer of the server. */
    public static final String DOWNLOAD_PAGE = "https://github.com/nikipoatgit/widget-overlay/releases/latest";

    private static final String ADDRESS = "https://api.github.com/repos/nikipoatgit/widget-overlay/releases/latest";
    private static final int MAX_BYTES = 256 * 1024;
    private static final Pattern VERSION = Pattern.compile("v?((\\d{1,9})\\.(\\d{1,9})\\.(\\d{1,9}))");

    private ReleaseCheck() {
    }

    /** The version that is newer than this one, such as 1.2.0, or nothing. */
    public static Optional<String> findNewerVersion() throws IOException {
        return newerVersion(new Download(ADDRESS, MAX_BYTES).load(), AppVersion.CURRENT);
    }

    static Optional<String> newerVersion(byte[] answer, String current) throws IOException {
        Matcher released = VERSION.matcher(new ObjectMapper().readTree(answer).path("tag_name").asText());
        Matcher installed = VERSION.matcher(current);
        if (released.matches() && installed.matches()
                && Arrays.compare(numbers(released), numbers(installed)) > 0) {
            return Optional.of(released.group(1));
        }
        return Optional.empty();
    }

    private static int[] numbers(Matcher version) {
        return new int[]{Integer.parseInt(version.group(2)), Integer.parseInt(version.group(3)),
                Integer.parseInt(version.group(4))};
    }
}
