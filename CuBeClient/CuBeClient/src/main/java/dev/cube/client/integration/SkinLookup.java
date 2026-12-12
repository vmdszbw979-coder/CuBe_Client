package dev.cube.client.integration;

import java.util.regex.Pattern;

/**
 * Input checks and URLs for the skin browser. Names are validated before any
 * request so arbitrary text never ends up in a URL. The HTTP call itself is
 * added with the GUI and must respect the service's rate limits.
 */
public final class SkinLookup {
    private static final Pattern JAVA_NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

    private SkinLookup() { }

    public static boolean isValidName(String name) { return name != null && JAVA_NAME.matcher(name).matches(); }

    /** Mojang profile lookup (name to UUID). */
    public static String profileUrl(String name) {
        if (!isValidName(name)) throw new IllegalArgumentException("invalid Minecraft username");
        return "https://api.mojang.com/users/profiles/minecraft/" + name;
    }
}
