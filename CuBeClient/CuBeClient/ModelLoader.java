package dev.cube.client.cosmetics;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/** Loads and validates cosmetic models. Invalid models are skipped with a reason, never crash the client. */
public final class ModelLoader {
    public static final int MAX_PARTS = 96;
    public static final int MAX_PLANE_SIDE = 64;
    public static final int MAX_PARTICLES = 32;
    public static final double MAX_COORD = 64;
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,48}");
    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");
    private static final Set<String> ATTACH = Set.of("head", "back", "body", "feet", "face", "pet", "world");
    private static final Set<String> EMIT = Set.of("rise", "orbit", "trail");
    private static final Set<String> PET_STYLE = Set.of("walk", "hop", "hover");

    public static final class Result {
        public final List<CosmeticModel> models = new ArrayList<>();
        public final List<String> rejected = new ArrayList<>();
    }

    private ModelLoader() {}

    public static Result load(InputStream in) throws IOException {
        try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) { return load(r); }
    }

    public static Result load(Reader r) {
        Result res = new Result();
        Gson gson = new Gson();
        JsonObject root;
        try { root = gson.fromJson(r, JsonObject.class); } catch (RuntimeException e) { res.rejected.add("file: not valid JSON"); return res; }
        if (root == null || !root.has("models") || !root.get("models").isJsonArray()) { res.rejected.add("file: no models array"); return res; }
        Set<String> seen = new HashSet<>();
        int i = 0;
        for (var el : root.getAsJsonArray("models")) {
            i++;
            try {
                CosmeticModel m = gson.fromJson(el, CosmeticModel.class);
                String err = validate(m);
                if (err == null && !seen.add(m.id)) err = "duplicate id";
                if (err != null) res.rejected.add((m != null && m.id != null ? m.id : "#" + i) + ": " + err);
                else res.models.add(m);
            } catch (RuntimeException e) {
                res.rejected.add("#" + i + ": malformed");
            }
        }
        return res;
    }

    /** @return null when valid, else the reason. */
    public static String validate(CosmeticModel m) {
        if (m == null) return "null";
        if (m.id == null || !ID.matcher(m.id).matches()) return "bad id";
        if (m.name == null || m.name.isBlank() || m.name.length() > 40) return "bad name";
        if (m.group() == null) return "unknown category";
        if (m.rarityEnum() == null) return "unknown rarity";
        if (m.attach == null || !ATTACH.contains(m.attach)) return "unknown attach point";
        if (m.parts == null || m.parts.size() > MAX_PARTS) return "too many parts";
        if (m.parts.isEmpty() && m.emitter == null && !"slime".equals(m.builtin)) return "nothing to render";
        for (CosmeticModel.Part p : m.parts) {
            String e = validatePart(p);
            if (e != null) return e;
        }
        if (m.emitter != null) {
            CosmeticModel.Emitter em = m.emitter;
            if (em.type == null || !EMIT.contains(em.type)) return "bad emitter type";
            if (em.count < 1 || em.count > MAX_PARTICLES) return "bad particle count";
            if (em.color == null || em.color.isEmpty()) return "emitter needs colours";
            for (String c : em.color) if (c == null || !HEX.matcher(c).matches()) return "bad emitter colour";
        }
        if ("pets".equals(m.category)) {
            if (m.pet == null || m.pet.style == null || !PET_STYLE.contains(m.pet.style)) return "pet needs a movement style";
            if (!(m.pet.speed > 0 && m.pet.speed < 20)) return "bad pet speed";
        }
        for (CosmeticModel.Variant v : m.variants) {
            if (v == null || v.name == null || v.name.isBlank()) return "bad variant";
            if (Double.isNaN(v.hue) || v.sat < 0 || v.sat > 2) return "bad variant values";
        }
        return null;
    }

    private static String validatePart(CosmeticModel.Part p) {
        if (p == null || p.t == null) return "part without type";
        if (!vec(p.at) || !vec(p.size)) return "bad at/size";
        for (double s : p.size) if (s < 0 || s > MAX_COORD) return "bad size";
        if (p.pivot != null && !vec(p.pivot)) return "bad pivot";
        if (p.rot != null && !vec(p.rot)) return "bad rot";
        if (p.alpha != null && (p.alpha < 0 || p.alpha > 1)) return "bad alpha";
        if (p.glow != null && !HEX.matcher(p.glow).matches()) return "bad glow";
        if (p.t.equals("box")) {
            if (p.color == null || !HEX.matcher(p.color).matches()) return "box needs #RRGGBB colour";
        } else if (p.t.equals("plane")) {
            if (p.rows == null || p.rows.isEmpty() || p.rows.size() > MAX_PLANE_SIDE) return "bad plane rows";
            int w = p.rows.get(0).length();
            if (w == 0 || w > MAX_PLANE_SIDE) return "bad plane width";
            if (p.pal == null) return "plane needs palette";
            for (String row : p.rows) {
                if (row.length() != w) return "plane rows differ in length";
                for (char ch : row.toCharArray()) if (ch != '.' && !p.pal.containsKey(String.valueOf(ch))) return "pixel '" + ch + "' not in palette";
            }
            for (String c : p.pal.values()) if (c == null || !HEX.matcher(c).matches()) return "bad palette colour";
        } else return "unknown part type " + p.t;
        return null;
    }

    private static boolean vec(double[] v) {
        if (v == null || v.length != 3) return false;
        for (double d : v) if (Double.isNaN(d) || Double.isInfinite(d) || Math.abs(d) > MAX_COORD) return false;
        return true;
    }
}
