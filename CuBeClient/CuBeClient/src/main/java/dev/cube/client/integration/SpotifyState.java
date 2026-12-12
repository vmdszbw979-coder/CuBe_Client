package dev.cube.client.integration;

/**
 * What the Spotify overlay shows. The player polls the Spotify API rarely (every
 * few seconds) and this class fills the gaps by extrapolating the progress, so
 * the bar moves smoothly without extra requests.
 */
public final class SpotifyState {
    private String title = "";
    private String artist = "";
    private String albumArtUrl = "";
    private long durationMs;
    private long progressAtSyncMs;
    private long syncedAtMs;
    private boolean playing;

    public void update(String title, String artist, String albumArtUrl, long durationMs,
                       long progressMs, boolean playing, long nowMs) {
        this.title = title == null ? "" : title;
        this.artist = artist == null ? "" : artist;
        this.albumArtUrl = isHttps(albumArtUrl) ? albumArtUrl : "";
        this.durationMs = Math.max(0, durationMs);
        this.progressAtSyncMs = Math.max(0, progressMs);
        this.playing = playing;
        this.syncedAtMs = nowMs;
    }

    public void clear() { update("", "", "", 0, 0, false, 0); }

    public boolean hasTrack() { return !title.isEmpty(); }
    public String title() { return title; }
    public String artist() { return artist; }
    public String albumArtUrl() { return albumArtUrl; }
    public boolean playing() { return playing; }
    public long durationMs() { return durationMs; }

    public long progressMs(long nowMs) {
        long p = playing ? progressAtSyncMs + Math.max(0, nowMs - syncedAtMs) : progressAtSyncMs;
        return durationMs > 0 ? Math.min(p, durationMs) : p;
    }

    public double fraction(long nowMs) {
        return durationMs <= 0 ? 0 : Math.min(1.0, progressMs(nowMs) / (double) durationMs);
    }

    /** True when the track should have ended, so the caller refreshes early. */
    public boolean trackEnded(long nowMs) { return playing && durationMs > 0 && progressMs(nowMs) >= durationMs; }

    /** Text shown above a name tag, cut to {@code maxChars}. Empty when nothing plays or the player opted out. */
    public String nameTagLine(boolean enabled, int maxChars) {
        if (!enabled || !hasTrack() || !playing) return "";
        String s = "♪ " + title + (artist.isEmpty() ? "" : " - " + artist);
        return s.length() <= maxChars ? s : s.substring(0, Math.max(1, maxChars - 1)) + "…";
    }

    /** Scrolling window for long titles: returns {@code width} characters starting at a moving offset. */
    public static String marquee(String text, int width, long nowMs, double charsPerSecond) {
        if (text.length() <= width) return text;
        String loop = text + "   ";
        int start = (int) ((long) (nowMs / 1000.0 * charsPerSecond) % loop.length());
        StringBuilder sb = new StringBuilder(width);
        for (int i = 0; i < width; i++) sb.append(loop.charAt((start + i) % loop.length()));
        return sb.toString();
    }

    private static boolean isHttps(String url) { return url != null && url.startsWith("https://"); }
}
