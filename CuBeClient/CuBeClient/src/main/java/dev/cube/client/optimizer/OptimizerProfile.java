package dev.cube.client.optimizer;

/**
 * The four optimisation modes. Values are suggestions the optimizer applies
 * only with the player's consent; every field can be overridden individually.
 * No mode promises a specific FPS gain: results depend on hardware and scene.
 */
public enum OptimizerProfile {
    //            label,                target fps, particles, entity dist, max render dist, reduce anim, drop optional fx
    QUALITY("Quality",                   60,  ParticleLevel.ALL,       1.00, 32, false, false),
    BALANCED("Balanced",                 90,  ParticleLevel.DECREASED, 0.85, 20, false, false),
    PERFORMANCE("Performance",          144,  ParticleLevel.DECREASED, 0.65, 12, true,  false),
    EXTREME("Extreme performance",      240,  ParticleLevel.MINIMAL,   0.45,  8, true,  true);

    public enum ParticleLevel { ALL, DECREASED, MINIMAL }

    public final String label;
    public final int targetFps;
    public final ParticleLevel particles;
    public final double entityDistanceScale;
    public final int maxRenderDistance;
    public final boolean reduceAnimations;
    public final boolean dropOptionalEffects;

    OptimizerProfile(String label, int targetFps, ParticleLevel particles, double entityDistanceScale,
                     int maxRenderDistance, boolean reduceAnimations, boolean dropOptionalEffects) {
        this.label = label;
        this.targetFps = targetFps;
        this.particles = particles;
        this.entityDistanceScale = entityDistanceScale;
        this.maxRenderDistance = maxRenderDistance;
        this.reduceAnimations = reduceAnimations;
        this.dropOptionalEffects = dropOptionalEffects;
    }
}
