package dev.cube.client.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Time-synced lyrics ("Sky Lyrics"). Parses the common LRC format that lyrics
 * providers return and finds the line for a playback position. The client never
 * ships lyrics itself: text is fetched at runtime from a provider and only shown.
 */
public final class LyricsTrack {
    public record Line(long timeMs, String text) {}

    private static final Pattern TS = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]");
    private final List<Line> lines;

    private LyricsTrack(List<Line> lines) { this.lines = lines; }

    public static LyricsTrack empty() { return new LyricsTrack(List.of()); }

    public static LyricsTrack parseLrc(String lrc) {
        if (lrc == null || lrc.isBlank()) return empty();
        List<Line> out = new ArrayList<>();
        for (String raw : lrc.split("\\r?\\n")) {
            Matcher m = TS.matcher(raw);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                long min = Long.parseLong(m.group(1));
                long sec = Long.parseLong(m.group(2));
                long ms = 0;
                if (m.group(3) != null) {
                    String f = (m.group(3) + "00").substring(0, 3);
                    ms = Long.parseLong(f);
                }
                times.add(min * 60_000 + sec * 1000 + ms);
                end = m.end();
            }
            if (times.isEmpty()) continue;
            String text = raw.substring(end).trim();
            for (long t : times) out.add(new Line(t, text));
        }
        out.sort((a, b) -> Long.compare(a.timeMs(), b.timeMs()));
        return new LyricsTrack(List.copyOf(out));
    }

    public boolean isEmpty() { return lines.isEmpty(); }
    public int size() { return lines.size(); }
    public Line get(int i) { return lines.get(i); }

    /** Index of the line active at the position, or -1 before the first line. */
    public int indexAt(long positionMs, long offsetMs) {
        long p = positionMs + offsetMs;
        int lo = 0, hi = lines.size() - 1, res = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (lines.get(mid).timeMs() <= p) { res = mid; lo = mid + 1; } else hi = mid - 1;
        }
        return res;
    }

    public String textAt(long positionMs, long offsetMs) {
        int i = indexAt(positionMs, offsetMs);
        return i < 0 ? "" : lines.get(i).text();
    }
}
