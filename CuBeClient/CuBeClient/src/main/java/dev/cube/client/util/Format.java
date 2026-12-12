package dev.cube.client.util;

import java.util.Locale;

/** Text formatting for HUD elements. */
public final class Format {
    private Format() { }

    /** 3725 -> "1:02:05", 59 -> "0:59", negative -> "0:00". */
    public static String duration(long totalSeconds) {
        long s = Math.max(0, totalSeconds);
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        return h > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, sec)
                     : String.format(Locale.ROOT, "%d:%02d", m, sec);
    }

    /** Minecraft day number from the world time in ticks (day 1 starts at tick 0). */
    public static long dayNumber(long worldTimeTicks) { return Math.max(0, worldTimeTicks) / 24000L + 1; }

    /** World time of day in ticks to "HH:mm" (tick 0 = 06:00). */
    public static String gameClock(long worldTimeTicks) {
        long t = ((worldTimeTicks % 24000L) + 24000L) % 24000L;
        long minutesOfDay = (t * 60 / 1000 + 6 * 60) % (24 * 60);
        return String.format(Locale.ROOT, "%02d:%02d", minutesOfDay / 60, minutesOfDay % 60);
    }

    /** Yaw in degrees (Minecraft: 0 = south, 90 = west) to a compass label. */
    public static String compass(double yaw) {
        String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        double y = ((yaw % 360) + 360) % 360;
        return names[(int) Math.floor((y + 22.5) / 45) % 8];
    }

    /** Durability: 0..1 remaining to an ARGB colour from green over yellow to red. */
    public static int durabilityColor(double remaining) {
        double r = Math.max(0, Math.min(1, remaining));
        return dev.cube.client.gui.ColorMath.Gradient.of(0xFFE24B4A, 0xFFFFD84A, 0xFF3DDC84).sample(r);
    }

    public static String percent(double fraction) {
        return String.format(Locale.ROOT, "%d%%", Math.round(Math.max(0, Math.min(1, fraction)) * 100));
    }

    public static String oneDecimal(double v) { return String.format(Locale.ROOT, "%.1f", v); }
}
