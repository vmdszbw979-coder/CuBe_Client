package dev.cube.client.integration;

import java.util.regex.Pattern;

/**
 * Builds the text for Discord Rich Presence. Discord requires 2..128 characters
 * for details/state, so text is cleaned and cut here. The server address is only
 * shown when the player allows it (privacy first).
 */
public final class DiscordPresence {
    public record Presence(String details, String state, boolean showTimer) { }

    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}]");

    private DiscordPresence() { }

    public static String clean(String s) {
        if (s == null) return "";
        String t = CONTROL.matcher(s).replaceAll(" ").trim();
        if (t.length() > 128) t = t.substring(0, 127) + "…";
        return t;
    }

    /** Discord rejects strings shorter than 2 characters; pad instead of failing. */
    public static String valid(String s) {
        String t = clean(s);
        return t.length() >= 2 ? t : (t.isEmpty() ? "  " : t + " ");
    }

    public static Presence build(String customStatus, boolean inWorld, boolean multiplayer,
                                 String serverAddress, boolean showServer, boolean streamerMode) {
        String details = clean(customStatus).isEmpty() ? "Playing CuBe Client" : clean(customStatus);
        String state;
        if (!inWorld) state = "In the menus";
        else if (!multiplayer) state = "Singleplayer";
        else if (showServer && !streamerMode && serverAddress != null && !serverAddress.isBlank()) state = "Playing on " + clean(serverAddress);
        else state = "Multiplayer";
        return new Presence(valid(details), valid(state), inWorld);
    }
}
