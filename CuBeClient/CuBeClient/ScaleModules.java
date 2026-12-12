package dev.cube.client.module.visual;

import dev.cube.client.core.Category;
import dev.cube.client.core.Module;
import dev.cube.client.core.Setting;

import java.util.List;

/** Size and look settings for items. Visual only; every value is editable in the ClickGUI. Render hooks are not wired yet. */
public final class ScaleModules {
    private ScaleModules() { }

    public static final class HandheldItems extends Module {
        public final Setting.Num scale = register(new Setting.Num("scale", "Main hand scale (%)", 100, 10, 300, 5));
        public final Setting.Num offhandScale = register(new Setting.Num("offhand_scale", "Off hand scale (%)", 100, 10, 300, 5));
        public final Setting.Num offsetX = register(new Setting.Num("offset_x", "Position X", 0, -100, 100, 1));
        public final Setting.Num offsetY = register(new Setting.Num("offset_y", "Position Y", 0, -100, 100, 1));
        public final Setting.Num offsetZ = register(new Setting.Num("offset_z", "Position Z", 0, -100, 100, 1));
        public final Setting.Num rotX = register(new Setting.Num("rot_x", "Rotation X", 0, -180, 180, 1));
        public final Setting.Num rotY = register(new Setting.Num("rot_y", "Rotation Y", 0, -180, 180, 1));
        public final Setting.Num rotZ = register(new Setting.Num("rot_z", "Rotation Z", 0, -180, 180, 1));
        public final Setting.Bool mirrorOffhand = register(new Setting.Bool("mirror_offhand", "Mirror position for off hand", true));

        public HandheldItems() {
            super("handheld_items", "Handheld Items Size", Category.VISUAL,
                    "First-person item scale, position and rotation.", Status.PARTIAL);
        }

        public double factor() { return factor(false); }

        public double factor(boolean offHand) {
            if (!enabled()) return 1.0;
            return EffectMath.scaleFactor(offHand ? offhandScale.get() : scale.get(), 10, 300);
        }

        /** X offset for the given hand: mirrored for the off hand when enabled. */
        public double offsetXFor(boolean offHand) {
            if (!enabled()) return 0;
            return offHand && mirrorOffhand.get() ? -offsetX.get() : offsetX.get();
        }
    }

    public static final class DroppedItemScale extends Module {
        public final Setting.Num scale = register(new Setting.Num("scale", "Scale (%)", 100, 25, 300, 5));
        public final Setting.Bool stackScaling = register(new Setting.Bool("stack_scaling", "Bigger for large stacks", false));
        public final Setting.Num stackStrength = register(new Setting.Num("stack_strength", "Stack size effect (%)", 25, 0, 100, 5));

        public DroppedItemScale() {
            super("dropped_item_scale", "Dropped Item Scale", Category.VISUAL,
                    "Size of dropped items on the ground.", Status.PARTIAL);
        }

        public double factor() { return enabled() ? EffectMath.scaleFactor(scale.get(), 25, 300) : 1.0; }

        /** Scale for a stack; large stacks grow slowly (log2) up to a cap of 3x. */
        public double factorFor(int stackCount) {
            double base = factor();
            if (!enabled() || !stackScaling.get() || stackCount <= 1) return base;
            double extra = (Math.log(stackCount) / Math.log(2)) * stackStrength.get() / 100.0 * 0.25;
            return Math.min(3.0, base * (1 + extra));
        }
    }

    public static final class TotemPopSize extends Module {
        public final Setting.Bool hideAnimation = register(new Setting.Bool("hide", "Hide totem animation", false));
        public final Setting.Num size = register(new Setting.Num("size", "Pop size (%)", 100, 50, 400, 5));
        public final Setting.Num duration = register(new Setting.Num("duration", "Duration (%)", 100, 25, 400, 5));
        public final Setting.Num opacity = register(new Setting.Num("opacity", "Opacity (%)", 100, 5, 100, 5));
        public final Setting.Choice style = register(new Setting.Choice("style", "Style", "Pop", List.of("Pop", "Spin", "Bounce")));
        public final Setting.Bool tint = register(new Setting.Bool("tint", "Colour tint", false));
        public final Setting.Num hue = register(new Setting.Num("hue", "Tint hue", 50, 0, 360, 1));
        public final Setting.Num offsetX = register(new Setting.Num("offset_x", "Position X", 0, -100, 100, 1));
        public final Setting.Num offsetY = register(new Setting.Num("offset_y", "Position Y", 0, -100, 100, 1));

        public TotemPopSize() {
            super("totem_pop_size", "Totem Pop Size", Category.VISUAL,
                    "Size, speed, style and colour of the totem screen animation, with preview.", Status.PARTIAL);
        }

        public double scaleAt(double progress) {
            if (!enabled()) return 1.0;
            double s = EffectMath.totemPopScale(progress, size.get());
            if ("Bounce".equals(style.get())) {
                double p = Math.max(0, Math.min(1, progress));
                s *= 1 + 0.08 * Math.sin(p * 2 * Math.PI * 3) * (1 - p);
            }
            return s;
        }

        /** 0..1: fades out in the last 20% of the animation. 0 when hidden. */
        public double alphaAt(double progress) {
            if (!enabled()) return 1.0;
            if (hideAnimation.get()) return 0;
            double p = Math.max(0, Math.min(1, progress));
            double fade = p > 0.8 ? (1 - p) / 0.2 : 1.0;
            return fade * opacity.get() / 100.0;
        }

        public double spinDegrees(double progress) {
            if (!enabled() || !"Spin".equals(style.get())) return 0;
            double p = Math.max(0, Math.min(1, progress / 0.5));
            return 360 * (1 - (1 - p) * (1 - p));
        }

        public double durationSeconds(double vanillaSeconds) {
            return enabled() ? vanillaSeconds * duration.get() / 100.0 : vanillaSeconds;
        }

        public int tintColor() { return tint.get() ? EffectMath.color(hue.get(), 60, 100) : 0xFFFFFFFF; }
    }

    public static final class DroppedLoot extends Module {
        public final Setting.Choice style = register(new Setting.Choice("style", "Style", "Default", List.of("Default", "Flat", "Spin")));
        public final Setting.Bool bobbing = register(new Setting.Bool("bobbing", "Bobbing", true));
        public final Setting.Num bobAmplitude = register(new Setting.Num("bob_amplitude", "Bob height (%)", 100, 0, 300, 10));
        public final Setting.Num spinSpeed = register(new Setting.Num("spin_speed", "Spin speed (%)", 100, 0, 400, 10));

        public DroppedLoot() {
            super("dropped_loot", "Dropped Loot", Category.VISUAL,
                    "How dropped items are drawn.", Status.PARTIAL);
        }

        /** Degrees per second the item rotates in the chosen style. */
        public double spinDegreesPerSecond() {
            if (!enabled()) return 45;                       // vanilla-like
            return switch (style.get()) {
                case "Flat" -> 0;
                case "Spin" -> 90 * spinSpeed.get() / 100.0;
                default -> 45;
            };
        }

        /** Vertical bob offset in blocks. */
        public double bobOffset(double timeSec) {
            if (!enabled() || !bobbing.get()) return 0;
            return 0.05 * bobAmplitude.get() / 100.0 * Math.sin(2 * Math.PI * 0.5 * timeSec);
        }
    }
}
