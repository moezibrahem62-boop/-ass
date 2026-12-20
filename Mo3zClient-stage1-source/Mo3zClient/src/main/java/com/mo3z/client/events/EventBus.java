package com.mo3z.client.events;

import com.mo3z.client.utils.Log;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A tiny type-safe event bus. Events are dispatched to handlers registered for the event's exact class.
 * A handler that throws is logged and does not stop other handlers.
 */
public final class EventBus {
    /** Handle returned by {@link #subscribe}; call {@link #unsubscribe()} to stop receiving events. */
    public interface Subscription {
        void unsubscribe();
    }

    private final Map<Class<? extends Event>, CopyOnWriteArrayList<Consumer<Object>>> handlers = new ConcurrentHashMap<>();

    public <T extends Event> Subscription subscribe(Class<T> type, Consumer<? super T> handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");
        Consumer<Object> wrapper = event -> handler.accept(type.cast(event));
        CopyOnWriteArrayList<Consumer<Object>> list =
                handlers.computeIfAbsent(type, key -> new CopyOnWriteArrayList<>());
        list.add(wrapper);
        return () -> list.remove(wrapper);
    }

    public <T extends Event> void post(T event) {
        List<Consumer<Object>> list = handlers.get(event.getClass());
        if (list == null || list.isEmpty()) {
            return;
        }
        for (Consumer<Object> handler : list) {
            try {
                handler.accept(event);
            } catch (RuntimeException e) {
                Log.error("Event handler failed for " + event.getClass().getSimpleName(), e);
            }
        }
    }

    public int handlerCount(Class<? extends Event> type) {
        List<Consumer<Object>> list = handlers.get(type);
        return list == null ? 0 : list.size();
    }
}
