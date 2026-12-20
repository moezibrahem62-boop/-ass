package com.mo3z.client.module;

/**
 * The single place where modules are registered. Adding a feature means writing one Module subclass
 * and adding one {@code manager.register(new MyModule())} line here.
 * <p>
 * Stage 1 ships the framework only; the feature modules are added stage by stage (see the roadmap).
 */
public final class ModuleRegistry {
    private ModuleRegistry() {
    }

    public static void registerAll(ModuleManager manager) {
        // Feature modules are registered here as they are implemented.
    }
}
