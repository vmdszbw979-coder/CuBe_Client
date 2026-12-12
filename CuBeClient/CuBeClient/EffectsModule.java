package dev.cube.client.module.visual;

import dev.cube.client.core.Category;
import dev.cube.client.core.Module;
import dev.cube.client.core.Setting;

import java.util.EnumMap;
import java.util.List;

/**
 * Cosmetic effects on kills, mace hits and totem pops. Every trigger has its OWN
 * settings (effect, size, density, speed, opacity, colour), all of them saved in
 * profiles and editable in the ClickGUI. Visual only. The game hooks that spawn
 * the effects and the drawing code are not wired yet.
 */
public final class EffectsModule extends Module {
    public enum Trigger {
        KILL_PLAYER("kill_player", "Player kills", true, 261),
        KILL_MOB("kill_mob", "Mob kills", false, 120),
        MACE("mace", "Mace hits", true, 30),
        TOTEM_POP("totem_pop", "Totem pops", true, 50);

        public final String id;
        public final String label;
        final boolean defaultOn;
        final double defaultHue;

        Trigger(String id, String label, boolean defaultOn, double defaultHue) {
            this.id = id;
            this.label = label;
            this.defaultOn = defaultOn;
            this.defaultHue = defaultHue;
        }
    }

    public static final List<String> EFFECTS = List.of("Shockwave", "Ring", "Burst");

    /** All settings of one trigger. */
    public static final class TriggerSettings {
        public final Setting.Bool enabled;
        public final Setting.Choice effect;
        public final Setting.Num size, density, speed, opacity;
        public final Setting.Bool customColor;
        public final Setting.Num hue, saturation, brightness;

        TriggerSettings(Setting.Bool enabled, Setting.Choice effect, Setting.Num size, Setting.Num density,
                        Setting.Num speed, Setting.Num opacity, Setting.Bool customColor,
                        Setting.Num hue, Setting.Num saturation, Setting.Num brightness) {
            this.enabled = enabled; this.effect = effect; this.size = size; this.density = density;
            this.speed = speed; this.opacity = opacity; this.customColor = customColor;
            this.hue = hue; this.saturation = saturation; this.brightness = brightness;
        }
    }

    private final EnumMap<Trigger, TriggerSettings> per = new EnumMap<>(Trigger.class);

    public EffectsModule() {
        super("effects", "Effects", Category.VISUAL,
                "Kill, mace and totem-pop effects, customisable per trigger.", Status.PARTIAL);
        for (Trigger t : Trigger.values()) per.put(t, create(t));
    }

    private TriggerSettings create(Trigger t) {
        String p = t.id + "_", l = t.label + ": ";
        return new TriggerSettings(
                register(new Setting.Bool(p + "enabled", l + "Enabled", t.defaultOn)),
                register(new Setting.Choice(p + "effect", l + "Effect", "Shockwave", EFFECTS)),
                register(new Setting.Num(p + "size", l + "Size (%)", 100, 25, 400, 5)),
                register(new Setting.Num(p + "density", l + "Density (%)", 100, 0, 400, 5)),
                register(new Setting.Num(p + "speed", l + "Speed (%)", 100, 25, 400, 5)),
                register(new Setting.Num(p + "opacity", l + "Opacity (%)", 100, 5, 100, 5)),
                register(new Setting.Bool(p + "custom_color", l + "Custom colour", false)),
                register(new Setting.Num(p + "hue", l + "Hue", t.defaultHue, 0, 360, 1)),
                register(new Setting.Num(p + "saturation", l + "Saturation (%)", 45, 0, 100, 1)),
                register(new Setting.Num(p + "brightness", l + "Brightness (%)", 100, 0, 100, 1)));
    }

    public TriggerSettings of(Trigger t) { return per.get(t); }

    public boolean shouldPlay(Trigger t) { return enabled() && per.get(t).enabled.get(); }

    /** ARGB colour to draw with; {@code defaultColor} is used unless a custom colour is set. Alpha follows opacity. */
    public int effectColor(Trigger t, int defaultColor) {
        TriggerSettings s = per.get(t);
        int rgb = s.customColor.get()
                ? EffectMath.color(s.hue.get(), s.saturation.get(), s.brightness.get())
                : defaultColor;
        int alpha = (int) Math.round(255 * s.opacity.get() / 100.0);
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }

    /** "Apply to all": copies every look setting of {@code source} to the other triggers (not the on/off switch). */
    public void copyToAll(Trigger source) {
        TriggerSettings from = per.get(source);
        for (Trigger t : Trigger.values()) {
            if (t == source) continue;
            TriggerSettings to = per.get(t);
            to.effect.set(from.effect.get());
            to.size.set(from.size.get());
            to.density.set(from.density.get());
            to.speed.set(from.speed.get());
            to.opacity.set(from.opacity.get());
            to.customColor.set(from.customColor.get());
            to.hue.set(from.hue.get());
            to.saturation.set(from.saturation.get());
            to.brightness.set(from.brightness.get());
        }
    }

    /** Back to defaults for one trigger ("Reset to default" button). */
    public void resetTrigger(Trigger t) {
        TriggerSettings s = per.get(t);
        for (Setting<?> setting : List.of(s.enabled, s.effect, s.size, s.density, s.speed, s.opacity,
                s.customColor, s.hue, s.saturation, s.brightness)) setting.reset();
    }
}
