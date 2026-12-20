package com.mo3z.client.utils;

import java.lang.System.Logger.Level;

/** Minimal logging facade so the core code has no dependency on Minecraft. */
public final class Log {
    private static final System.Logger LOGGER = System.getLogger("Mo3zClient");

    private Log() {
    }

    public static void info(String message) {
        LOGGER.log(Level.INFO, message);
    }

    public static void warn(String message) {
        LOGGER.log(Level.WARNING, message);
    }

    public static void warn(String message, Throwable error) {
        LOGGER.log(Level.WARNING, message, error);
    }

    public static void error(String message, Throwable error) {
        LOGGER.log(Level.ERROR, message, error);
    }
}
