package dev.cube.client.integration;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Privacy filter for streaming. Hides what a viewer must not see: server addresses,
 * IPs, coordinates. Each item is switchable. This changes only what the client
 * DISPLAYS to you; it sends nothing anywhere.
 */
public final class StreamerMode {
    private static final Pattern IPV4 = Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}(?::\\d{1,5})?\\b");
    private static final Pattern HOST = Pattern.compile("\\b(?:[a-z0-9-]+\\.)+(?:net|com|org|gg|io|de|eu|me|xyz|cc|tv)(?::\\d{1,5})?\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBERS = Pattern.compile("-?\\d+(?:\\.\\d+)?");

    public boolean enabled;
    public boolean hideServerAddress = true;
    public boolean hideCoordinates = true;
    public boolean hideSpotify;
    public boolean hideFriendsOnline = true;

    /** Replaces addresses in any text (scoreboard, chat, tab list) with a mask. */
    public String sanitize(String text) {
        if (!enabled || !hideServerAddress || text == null) return text;
        String t = IPV4.matcher(text).replaceAll("[hidden]");
        return HOST.matcher(t).replaceAll("[hidden]");
    }

    /** Coordinates text such as "X: 120 Y: 64 Z: -33" becomes "X: ? Y: ? Z: ?". */
    public String coordinates(String text) {
        if (!enabled || !hideCoordinates || text == null) return text;
        Matcher m = NUMBERS.matcher(text);
        return m.replaceAll("?");
    }

    public boolean showSpotify() { return !(enabled && hideSpotify); }
    public boolean showFriends() { return !(enabled && hideFriendsOnline); }
}
