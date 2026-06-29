package org.atomtx;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.atomtx.exception.RevertException;

public class DefaultChangeLog implements ChangeLog {
    private final List<ChangeEntry> entries = new ArrayList<>();

    @Override public void record(String op, String path, Object oldValue, Object newValue) {
        entries.add(new ChangeEntry(op, path, oldValue, newValue)); }
    @Override public List<ChangeEntry> getEntries() { return List.copyOf(entries); }

    @Override
    @SuppressWarnings("unchecked")
    public void reverseApply(Object stateObject) throws RevertException {
        if (stateObject == null) return;
        for (int i = entries.size() - 1; i >= 0; i--) {
            ChangeEntry e = entries.get(i);
            String p = e.path();
            if (p == null || !p.startsWith("/")) throw new RevertException("Invalid path: " + p);
            String[] segs = p.split("/");
            if (segs.length <= 1) throw new RevertException("Empty path");
            String leaf = segs[segs.length - 1];
            Object target = (segs.length == 2) ? stateObject : walk(stateObject, segs, 1, segs.length - 1);
            if (target instanceof Map m) { if (m instanceof Map) applyOnMap((Map<String,Object>)m, leaf, e); }
            else if (target instanceof List l) { applyOnList(l, leaf, e); }
            else throw new RevertException("Unsupported type: " + (target != null ? target.getClass() : "null"));
        }
    }

    private Object walk(Object root, String[] segs, int f, int t) throws RevertException {
        Object cur = root;
        for (int i = f; i < t; i++) {
            String s = segs[i];
            if (cur instanceof Map m) { cur = ((Map<String,Object>)m).get(s); }
            else if (cur instanceof List l) { try { cur = l.get(Integer.parseInt(s)); } catch (NumberFormatException ex) { throw new RevertException("Bad index: " + s, ex); } }
            else throw new RevertException("Cannot traverse");
        }
        return cur;
    }

    private void applyOnMap(Map<String, Object> map, String k, ChangeEntry e) {
        switch (e.op()) {
            case "add" -> map.remove(k);
            case "remove" -> map.put(k, e.oldValue());
            case "replace" -> map.put(k, e.oldValue());
        }
    }

    private void applyOnList(List<Object> list, String iStr, ChangeEntry e) throws RevertException {
        int i;
        try { i = Integer.parseInt(iStr); } catch (NumberFormatException ex) {
            if ("-".equals(iStr)) i = list.size() - 1; else throw new RevertException("Bad index: " + iStr, ex); }
        switch (e.op()) {
            case "add" -> { int r = i >= list.size() ? list.size() - 1 : i; list.remove(r); }
            case "remove" -> list.add(Math.min(i, list.size()), e.oldValue());
            case "replace" -> list.set(i, e.oldValue());
        }
    }
}