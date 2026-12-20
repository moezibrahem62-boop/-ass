package com.mo3z.client;

import com.mo3z.client.config.ConfigManager;
import com.mo3z.client.events.EventBus;
import com.mo3z.client.events.TickEvent;
import com.mo3z.client.module.ModuleManager;
import com.mo3z.client.module.ModuleRegistry;
import com.mo3z.client.utils.Log;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Client entrypoint: wires the event bus, module manager and config together. */
public final class Mo3zClient implements ClientModInitializer {
    public static final String MOD_ID = "mo3zclient";
    public static final String DISPLAY_NAME = "Mo3zClient";

    private static EventBus events;
    private static ModuleManager modules;
    private static ConfigManager config;

    public static EventBus events() {
        return events;
    }

    public static ModuleManager modules() {
        return modules;
    }

    public static ConfigManager config() {
        return config;
    }

    @Override
    public void onInitializeClient() {
        events = new EventBus();
        modules = new ModuleManager(events);
        ModuleRegistry.registerAll(modules);

        config = new ConfigManager(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID), modules);
        config.init();
        modules.setDirtyCallback(config::markDirty);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            events.post(TickEvent.INSTANCE);
            config.tick();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> config.flush());

        Log.info(DISPLAY_NAME + " initialised with " + modules.getAll().size() + " modules");
    }
}
