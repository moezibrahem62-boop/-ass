package com.mo3z.client.module;

import com.mo3z.client.events.Event;
import com.mo3z.client.events.EventBus;
import com.mo3z.client.module.setting.KeybindSetting;
import com.mo3z.client.module.setting.Setting;
import com.mo3z.client.utils.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Base class for every feature. A module declares its settings and event listeners in its constructor.
 * Listeners are only subscribed to the {@link EventBus} while the module is enabled, so a disabled
 * module costs nothing and cannot leak.
 */
public abstract class Module {
    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private final List<Listener<?>> listeners = new ArrayList<>();
    private final KeybindSetting keybind =
            new KeybindSetting("Keybind", "Key that toggles this module", KeybindSetting.UNBOUND);

    private boolean enabled;
    private EventBus bus;
    private Runnable dirtyCallback = () -> {
    };

    protected Module(String name, String description, Category category) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        this.category = Objects.requireNonNull(category, "category");
        addSetting(keybind);
    }

    public final String getName() {
        return name;
    }

    public final String getDescription() {
        return description;
    }

    public final Category getCategory() {
        return category;
    }

    public final boolean isEnabled() {
        return enabled;
    }

    public final KeybindSetting getKeybind() {
        return keybind;
    }

    public final List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    public final void setEnabled(boolean value) {
        if (enabled == value) {
            return;
        }
        enabled = value;
        if (value) {
            try {
                subscribeAll();
                onEnable();
            } catch (RuntimeException e) {
                Log.error("Module '" + name + "' failed to enable and was turned off", e);
                enabled = false;
                unsubscribeAll();
            }
        } else {
            unsubscribeAll();
            try {
                onDisable();
            } catch (RuntimeException e) {
                Log.error("Module '" + name + "' failed while disabling", e);
            }
        }
        fireDirty();
    }

    /** Turns the module off and restores every setting to its default value. */
    public final void resetToDefaults() {
        for (Setting<?> setting : settings) {
            setting.reset();
        }
        setEnabled(false);
    }

    /** Called by the {@link ModuleManager} when the module is registered. */
    final void attach(EventBus eventBus, Runnable dirty) {
        this.bus = Objects.requireNonNull(eventBus, "eventBus");
        this.dirtyCallback = Objects.requireNonNull(dirty, "dirty");
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    /** Registers a setting. Call from the subclass constructor. */
    protected final <S extends Setting<?>> S addSetting(S setting) {
        settings.add(Objects.requireNonNull(setting, "setting"));
        setting.setChangeListener(this::fireDirty);
        return setting;
    }

    /** Registers an event handler that is active only while this module is enabled. */
    protected final <T extends Event> void listen(Class<T> type, Consumer<? super T> handler) {
        listeners.add(new Listener<>(type, handler));
    }

    private void subscribeAll() {
        if (bus == null) {
            throw new IllegalStateException("Module '" + name + "' is not registered with a ModuleManager");
        }
        for (Listener<?> listener : listeners) {
            listener.subscribe(bus);
        }
    }

    private void unsubscribeAll() {
        for (Listener<?> listener : listeners) {
            listener.unsubscribe();
        }
    }

    private void fireDirty() {
        dirtyCallback.run();
    }

    private static final class Listener<T extends Event> {
        private final Class<T> type;
        private final Consumer<? super T> handler;
        private EventBus.Subscription subscription;

        Listener(Class<T> type, Consumer<? super T> handler) {
            this.type = Objects.requireNonNull(type, "type");
            this.handler = Objects.requireNonNull(handler, "handler");
        }

        void subscribe(EventBus bus) {
            if (subscription == null) {
                subscription = bus.subscribe(type, handler);
            }
        }

        void unsubscribe() {
            if (subscription != null) {
                subscription.unsubscribe();
                subscription = null;
            }
        }
    }
}
