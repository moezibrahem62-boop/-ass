package com.mo3z.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** An ARGB colour stored as an int; saved in JSON as "#AARRGGBB". */
public final class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, String description, int defaultArgb) {
        super(name, description, defaultArgb);
    }

    public int getArgb() {
        return get();
    }

    @Override
    protected Integer sanitize(Integer candidate) {
        return candidate == null ? getDefault() : candidate;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(String.format("#%08X", get()));
    }

    @Override
    public void fromJson(JsonElement element) {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Expected a colour string for " + getName());
        }
        String text = element.getAsString().trim();
        if (text.startsWith("#")) {
            text = text.substring(1);
        }
        if (text.length() != 8) {
            throw new IllegalArgumentException("Colour must be AARRGGBB for " + getName());
        }
        set((int) Long.parseLong(text, 16));
    }
}
