package dev.cube.client.creator;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Creator list verified with the owner's Ed25519 key.
 *
 * Only the owner holds the private key, so only the owner can produce a list the
 * client accepts. The client ships the public key and nothing else. A player who
 * edits the list locally breaks the signature and gets an empty registry.
 *
 * Payload format (UTF-8, one entry per line):
 *   cube-creators-v1;seq=7
 *   {uuid}|{name}|{badge}|{#RRGGBB}
 *
 * {@code seq} must grow with each published list; an older (replayed) list is rejected.
 */
public final class CreatorRegistry {
    public record Creator(UUID uuid, String name, String badge, int colorArgb) { }

    private static final String HEADER = "cube-creators-v1;seq=";

    private final PublicKey ownerKey;
    private long highestSeq = -1;
    private Map<UUID, Creator> creators = Map.of();

    public CreatorRegistry(PublicKey ownerKey) { this.ownerKey = ownerKey; }

    /** @return true when the list was valid, newer than the last one and has been applied. */
    public boolean load(byte[] payload, String signatureBase64) {
        try {
            if (!verify(payload, signatureBase64)) return false;
            String text = new String(payload, StandardCharsets.UTF_8);
            String[] lines = text.split("\n");
            if (lines.length == 0 || !lines[0].startsWith(HEADER)) return false;
            long seq = Long.parseLong(lines[0].substring(HEADER.length()).trim());
            if (seq <= highestSeq) return false;
            Map<UUID, Creator> parsed = new HashMap<>();
            for (int i = 1; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.isEmpty()) continue;
                String[] p = line.split("\\|", -1);
                if (p.length != 4) return false;
                Integer color = dev.cube.client.gui.ColorMath.parseHex(p[3]);
                if (color == null) return false;
                UUID id = UUID.fromString(p[0]);
                parsed.put(id, new Creator(id, p[1], p[2], color));
            }
            highestSeq = seq;
            creators = Map.copyOf(parsed);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public Optional<Creator> lookup(UUID player) { return Optional.ofNullable(creators.get(player)); }

    public boolean isCreator(UUID player) { return creators.containsKey(player); }

    private boolean verify(byte[] payload, String signatureBase64) {
        try {
            Signature s = Signature.getInstance("Ed25519");
            s.initVerify(ownerKey);
            s.update(payload);
            return s.verify(Base64.getDecoder().decode(signatureBase64.trim()));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }
}
