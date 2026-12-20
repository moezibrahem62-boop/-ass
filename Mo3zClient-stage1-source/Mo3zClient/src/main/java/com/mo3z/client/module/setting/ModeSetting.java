package com.mo3z.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

/** A choice from a fixed list (dropdown). */
public final class ModeSetting extends Setting<String> {
    private final List<String> modes;

    public ModeSetting(String name, String description, String defaultValue, String... modes) {
        super(name, description, defaultValue);
        if (modes.length == 0) {
            throw new IllegalArgumentException("At least one mode is required for " + name);
        }
        this.modes = List.of(modes);
        if (!this.modes.contains(defaultValue)) {
            throw new IllegalArgumentException("Default '" + defaultValue + "' is not a valid mode for " + name);
        }
    }

    public List<String> getModes() {
        return modes;
    }

    public boolean is(String mode) {
        return get().equals(mode);
    }

    /** Selects the next mode, wrapping around at the end. */
    public void next() {
        int index = modes.indexOf(get());
        set(modes.get((index + 1) % modes.size()));
    }

    @Override
    protected String sanitize(String candidate) {
        return candidate != null && modes.contains(candidate) ? candidate : getDefault();
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement element) {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Expected a string for " + getName());
        }
        set(element.getAsString());
    }
}
