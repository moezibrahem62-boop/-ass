package com.mo3z.client.module;

import com.mo3z.client.events.EventBus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Owns every registered module and offers lookup by name, category and search text. */
public final class ModuleManager {
    private final EventBus bus;
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private Runnable dirtyCallback = () -> {
    };

    public ModuleManager(EventBus bus) {
        this.bus = Objects.requireNonNull(bus, "bus");
    }

    /** Called whenever any module or setting changes (used for config auto-save). */
    public void setDirtyCallback(Runnable callback) {
        this.dirtyCallback = Objects.requireNonNull(callback, "callback");
    }

    public void register(Module module) {
        String key = key(module.getName());
        if (modules.containsKey(key)) {
            throw new IllegalArgumentException("Duplicate module name: " + module.getName());
        }
        modules.put(key, module);
        module.attach(bus, () -> dirtyCallback.run());
    }

    public Collection<Module> getAll() {
        return Collections.unmodifiableCollection(modules.values());
    }

    public Optional<Module> find(String name) {
        return Optional.ofNullable(modules.get(key(name)));
    }

    public List<Module> getByCategory(Category category) {
        List<Module> result = new ArrayList<>();
        for (Module module : modules.values()) {
            if (module.getCategory() == category) {
                result.add(module);
            }
        }
        return result;
    }

    /** Case-insensitive match on module name or description. An empty query returns every module. */
    public List<Module> search(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Module> result = new ArrayList<>();
        for (Module module : modules.values()) {
            if (needle.isEmpty()
                    || module.getName().toLowerCase(Locale.ROOT).contains(needle)
                    || module.getDescription().toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(module);
            }
        }
        return result;
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
