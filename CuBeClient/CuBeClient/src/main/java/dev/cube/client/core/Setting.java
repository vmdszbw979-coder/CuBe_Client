package dev.cube.client.core;

import java.util.List;
import java.util.function.Consumer;

/**
 * A single user-configurable value of a module. Values are stored as plain
 * JSON-friendly objects (Boolean, Double, String, Integer) so the config
 * layer needs no per-type code.
 */
public abstract class Setting<T> {
    private final String id;
    private final String label;
    private final T defaultValue;
    private T value;
    private Consumer<T> listener = v -> { };

    protected Setting(String id, String label, T defaultValue) {
        this.id = id;
        this.label = label;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String id() { return id; }
    public String label() { return label; }
    public T get() { return value; }
    public T defaultValue() { return defaultValue; }
    public void reset() { set(defaultValue); }

    public void set(T newValue) {
        T coerced = coerce(newValue);
        if (coerced == null) return;
        this.value = coerced;
        listener.accept(coerced);
    }

    public Setting<T> onChange(Consumer<T> l) {
        this.listener = l;
        return this;
    }

    /** Validate/clamp a value; return null to reject it. */
    protected T coerce(T candidate) { return candidate; }

    /** Used by the config layer when a loaded JSON value has an unknown type. */
    @SuppressWarnings("unchecked")
    public void setFromObject(Object raw) {
        try {
            set((T) convert(raw));
        } catch (ClassCastException | NumberFormatException ignored) {
            // Keep the current value when a config file holds garbage.
        }
    }

    protected abstract Object convert(Object raw);

    // ---------------------------------------------------------------- types

    public static final class Bool extends Setting<Boolean> {
        public Bool(String id, String label, boolean def) { super(id, label, def); }
        @Override protected Object convert(Object raw) {
            return raw instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(raw));
        }
    }

    public static final class Num extends Setting<Double> {
        private final double min, max, step;
        public Num(String id, String label, double def, double min, double max, double step) {
            super(id, label, def);
            this.min = min; this.max = max; this.step = step;
        }
        public double min() { return min; }
        public double max() { return max; }
        public double step() { return step; }
        @Override protected Double coerce(Double c) {
            if (c == null || c.isNaN()) return null;
            return Math.max(min, Math.min(max, c));
        }
        @Override protected Object convert(Object raw) {
            return raw instanceof Number n ? n.doubleValue() : Double.parseDouble(String.valueOf(raw));
        }
    }

    public static final class Choice extends Setting<String> {
        private final List<String> options;
        public Choice(String id, String label, String def, List<String> options) {
            super(id, label, def);
            this.options = List.copyOf(options);
        }
        public List<String> options() { return options; }
        @Override protected String coerce(String c) { return options.contains(c) ? c : null; }
        @Override protected Object convert(Object raw) { return String.valueOf(raw); }
    }

    /** ARGB colour, stored as an int. */
    public static final class Color extends Setting<Integer> {
        public Color(String id, String label, int argb) { super(id, label, argb); }
        @Override protected Object convert(Object raw) {
            return raw instanceof Number n ? n.intValue() : (int) Long.parseLong(String.valueOf(raw));
        }
    }

    public static final class Text extends Setting<String> {
        private final int maxLength;
        public Text(String id, String label, String def, int maxLength) {
            super(id, label, def);
            this.maxLength = maxLength;
        }
        @Override protected String coerce(String c) {
            if (c == null) return null;
            return c.length() > maxLength ? c.substring(0, maxLength) : c;
        }
        @Override protected Object convert(Object raw) { return String.valueOf(raw); }
    }
}
