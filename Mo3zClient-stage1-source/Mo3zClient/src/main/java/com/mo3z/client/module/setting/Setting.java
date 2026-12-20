package com.mo3z.client.module.setting;

import com.google.gson.JsonElement;

import java.util.Objects;

/**
 * A typed, named, serialisable module option. The ClickGUI builds its widgets from the concrete subclass,
 * and the config layer persists it through {@link #toJson()} / {@link #fromJson(JsonElement)}.
 */
public abstract class Setting<T> {
    private final String name;
    private final String description;
    private final T defaultValue;
    private T value;
    private Runnable changeListener = () -> {
    };

    protected Setting(String name, String description, T defaultValue) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public final String getName() {
        return name;
    }

    public final String getDescription() {
        return description;
    }

    public final T get() {
        return value;
    }

    public final T getDefault() {
        return defaultValue;
    }

    /** Sets a new value (after validation). Notifies the change listener only if the value actually changed. */
    public final void set(T newValue) {
        T sanitized = sanitize(newValue);
        if (Objects.equals(sanitized, value)) {
            return;
        }
        value = sanitized;
        changeListener.run();
    }

    public final void reset() {
        set(defaultValue);
    }

    public final void setChangeListener(Runnable listener) {
        this.changeListener = Objects.requireNonNull(listener, "listener");
    }

    /** Clamps or validates a value. Must never throw. */
    protected abstract T sanitize(T candidate);

    public abstract JsonElement toJson();

    /** Reads a value from JSON. May throw a RuntimeException on malformed input; the caller keeps the old value. */
    public abstract void fromJson(JsonElement element);
}
