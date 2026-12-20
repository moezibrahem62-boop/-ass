package com.mo3z.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A keyboard key code (GLFW key code). {@link #UNBOUND} (-1) means no key. */
public final class KeybindSetting extends Setting<Integer> {
    public static final int UNBOUND = -1;

    public KeybindSetting(String name, String description, int defaultKey) {
        super(name, description, defaultKey < UNBOUND ? UNBOUND : defaultKey);
    }

    public int getKey() {
        return get();
    }

    public boolean isBound() {
        return get() != UNBOUND;
    }

    @Override
    protected Integer sanitize(Integer candidate) {
        return candidate == null || candidate < UNBOUND ? UNBOUND : candidate;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement element) {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Expected a key code for " + getName());
        }
        set(element.getAsInt());
    }
}
