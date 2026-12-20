package com.mo3z.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BoolSetting extends Setting<Boolean> {
    public BoolSetting(String name, String description, boolean defaultValue) {
        super(name, description, defaultValue);
    }

    public boolean isOn() {
        return get();
    }

    public void toggle() {
        set(!get());
    }

    @Override
    protected Boolean sanitize(Boolean candidate) {
        return candidate != null && candidate;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement element) {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Expected a boolean for " + getName());
        }
        set(element.getAsBoolean());
    }
}
