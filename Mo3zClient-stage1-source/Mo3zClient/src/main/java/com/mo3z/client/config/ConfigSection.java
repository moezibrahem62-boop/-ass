package com.mo3z.client.config;

import com.google.gson.JsonElement;

/**
 * Extra data stored in every profile next to the modules (HUD positions, theme, ...).
 * Implementations are registered with {@link ConfigManager#registerSection}.
 */
public interface ConfigSection {
    /** Returns the current state as JSON. */
    JsonElement save();

    /** Restores state from JSON. {@code data} is null when the profile has no entry: reset to defaults. */
    void load(JsonElement data);
}
