package org.atomtx;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Map;

public class MapProxyHandler implements InvocationHandler {
    private final Map<String, Object> target;
    private final ChangeLog changeLog;
    public MapProxyHandler(Map<String, Object> target, ChangeLog changeLog) { this.target = target; this.changeLog = changeLog; }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        return switch (method.getName()) {
            case "put" -> { String k = (String) args[0]; Object old = target.get(k);
                Object r = method.invoke(target, args);
                changeLog.record(old == null ? "add" : "replace", "/" + k, old, args[1]); yield r; }
            case "remove" -> { String k = (String) args[0]; Object old = target.get(k);
                Object r = method.invoke(target, args);
                if (old != null) changeLog.record("remove", "/" + k, old, null); yield r; }
            case "clear" -> { for (var e : target.entrySet())
                changeLog.record("remove", "/" + e.getKey(), e.getValue(), null);
                yield method.invoke(target, args); }
            case "putAll" -> { @SuppressWarnings("unchecked") Map<?,?> o = (Map<?,?>) args[0];
                for (var e : o.entrySet()) { String k = e.getKey().toString();
                    changeLog.record(target.containsKey(k) ? "replace" : "add", "/" + k, target.get(k), e.getValue()); }
                yield method.invoke(target, args); }
            default -> { if (method.getDeclaringClass() == Object.class) yield method.invoke(this, args);
                yield method.invoke(target, args); }
        };
    }
}