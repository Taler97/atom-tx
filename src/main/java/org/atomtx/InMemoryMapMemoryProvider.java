package org.atomtx;
import java.util.LinkedHashMap;
import java.util.Map;
public class InMemoryMapMemoryProvider implements MemoryProvider<Map<String, Object>> {
    private final Map<String, Object> state = new LinkedHashMap<>();
    public Map<String, Object> snapshot() { return new LinkedHashMap<>(state); }
    public void applyChanges(ChangeLog cl) {}
    public void revertChanges(Map<String, Object> s) { state.clear(); state.putAll(s); }
    public Map<String, Object> getState() { return state; }
}