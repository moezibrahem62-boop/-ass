package com.mo3z.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mo3z.client.utils.MathUtil;

/** A bounded number (slider). Values are clamped to [min, max] and snapped to {@code step} when step > 0. */
public final class NumberSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;

    public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
        super(name, description, MathUtil.clamp(defaultValue, min, max));
        if (!(min < max)) {
            throw new IllegalArgumentException("min must be below max for " + name);
        }
        if (step < 0) {
            throw new IllegalArgumentException("step must not be negative for " + name);
        }
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getStep() {
        return step;
    }

    public int getInt() {
        return (int) Math.round(get());
    }

    public float getFloat() {
        return get().floatValue();
    }

    @Override
    protected Double sanitize(Double candidate) {
        if (candidate == null || candidate.isNaN()) {
            return getDefault();
        }
        double value = MathUtil.clamp(candidate, min, max);
        if (step > 0) {
            value = min + Math.round((value - min) / step) * step;
            value = MathUtil.clamp(value, min, max);
        }
        return value;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement element) {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Expected a number for " + getName());
        }
        set(element.getAsDouble());
    }
}
