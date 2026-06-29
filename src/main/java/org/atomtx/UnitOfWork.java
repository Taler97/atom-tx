package org.atomtx;

import java.util.LinkedHashMap;
import java.util.Map;
import org.atomtx.exception.UnitOfWorkException;

public class UnitOfWork implements AutoCloseable {
    public enum State { IDLE, ACTIVE, COMMITTED, ROLLED_BACK }

    private final String id;
    private final Map<String, MemoryProvider<Object>> wrappedProviders = new LinkedHashMap<>();
    private final Map<String, Object> snapshots = new LinkedHashMap<>();
    private final Map<String, ChangeLog> changeLogs = new LinkedHashMap<>();
    private volatile State state = State.IDLE;

    @SuppressWarnings("unchecked")
    public UnitOfWork(String id, Map<String, MemoryProvider<?>> providers) {
        this.id = id;
        for (var e : providers.entrySet()) wrappedProviders.put(e.getKey(), (MemoryProvider<Object>) e.getValue());
    }

    public void begin() throws UnitOfWorkException {
        if (state != State.IDLE) throw new IllegalStateException("UoW already started: " + state);
        state = State.ACTIVE;
        for (var entry : wrappedProviders.entrySet()) {
            String name = entry.getKey(); MemoryProvider<Object> p = entry.getValue();
            try {
                Object snap = p.snapshot(); snapshots.put(name, snap);
                DefaultChangeLog cl = new DefaultChangeLog(); changeLogs.put(name, cl);
                Object proxied = ProxyFactory.wrap(snap, cl);
                wrappedProviders.put(name, wrapProvider(p, proxied));
            } catch (Exception e) { state = State.IDLE; throw new UnitOfWorkException("begin failed on '" + name + "'", e); }
        }
    }

    public void commit() throws UnitOfWorkException {
        if (state != State.ACTIVE) throw new IllegalStateException("Cannot commit: " + state);
        for (var entry : wrappedProviders.entrySet()) {
            String name = entry.getKey(); ChangeLog cl = changeLogs.get(name);
            if (cl == null || cl.getEntries().isEmpty()) continue;
            try { entry.getValue().applyChanges(cl); } catch (Exception e) { state = State.ACTIVE; throw new UnitOfWorkException("commit failed on '" + name + "'", e); }
        }
        state = State.COMMITTED;
    }

    public void rollback() {
        if (state != State.ACTIVE) return;
        for (var entry : wrappedProviders.entrySet()) {
            String name = entry.getKey(); ChangeLog cl = changeLogs.get(name);
            if (cl != null && !cl.getEntries().isEmpty()) { try { cl.reverseApply(entry.getValue().getState()); continue; } catch (Exception ignored) {} }
            Object snap = snapshots.get(name);
            if (snap != null) { try { entry.getValue().revertChanges(snap); } catch (Exception ignored) {} }
        }
        state = State.ROLLED_BACK;
    }

    @Override public void close() { state = State.ROLLED_BACK; snapshots.clear(); changeLogs.clear(); }
    public State getState() { return state; }
    public String getId() { return id; }
    public ChangeLog getChangeLog(String name) { return changeLogs.get(name); }

    @SuppressWarnings("unchecked")
    <T> MemoryProvider<T> getWrappedProvider(String name) { return (MemoryProvider<T>) wrappedProviders.get(name); }

    private MemoryProvider<Object> wrapProvider(MemoryProvider<Object> orig, Object proxied) {
        return new MemoryProvider<>() {
            public Object snapshot() throws Exception { return orig.snapshot(); }
            public void applyChanges(ChangeLog cl) throws Exception { orig.applyChanges(cl); }
            public void revertChanges(Object snap) throws Exception { orig.revertChanges(snap); }
            public boolean supportsRollback() { return orig.supportsRollback(); }
            public Object getState() { return proxied; }
        };
    }
}