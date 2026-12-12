package dev.cube.client.core;

/** Top-level groups shown in the ClickGUI sidebar. */
public enum Category {
    HUD("HUD & Interface"),
    VISUAL("Visual"),
    PLAYER("Player & QoL"),
    COSMETICS("Cosmetics"),
    EMOTES("Emotes"),
    NAMETAGS("Name Tags"),
    CREATOR("Creator Program"),
    INTEGRATIONS("Integrations"),
    STREAMER("Streamer"),
    OPTIMIZER("FPS Optimizer");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
