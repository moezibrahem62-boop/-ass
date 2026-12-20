package com.mo3z.client.events;

/** Posted once at the end of every client tick (20 times per second). Singleton to avoid allocation. */
public final class TickEvent implements Event {
    public static final TickEvent INSTANCE = new TickEvent();

    private TickEvent() {
    }
}
