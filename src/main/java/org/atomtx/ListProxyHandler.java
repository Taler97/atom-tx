package org.atomtx;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.List;

public class ListProxyHandler implements InvocationHandler {
    private final List<Object> target;
    private final ChangeLog changeLog;
    public ListProxyHandler(List<Object> target, ChangeLog changeLog) { this.target = target; this.changeLog = changeLog; }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        return switch (method.getName()) {
            case "add" -> { if (args.length == 1) { changeLog.record("add", "/-", null, args[0]); yield method.invoke(target, args); }
                changeLog.record("add", "/" + args[0], null, args[1]); yield method.invoke(target, args); }
            case "remove" -> { if (args.length == 1 && args[0] instanceof Integer idx) { Object old = idx >= 0 && idx < target.size() ? target.get(idx) : null;
                Object r = method.invoke(target, args); if (old != null) changeLog.record("remove", "/" + idx, old, null); yield r; }
                if (args.length == 1) { int idx = target.indexOf(args[0]); Object r = method.invoke(target, args);
                    if (idx >= 0) changeLog.record("remove", "/" + idx, args[0], null); yield r; }
                yield method.invoke(target, args); }
            case "set" -> { int i = (Integer) args[0]; Object old = target.get(i);
                Object r = method.invoke(target, args); changeLog.record("replace", "/" + i, old, args[1]); yield r; }
            case "clear" -> { var snap = List.copyOf(target); Object r = method.invoke(target, args);
                for (int j = 0; j < snap.size(); j++) changeLog.record("remove", "/" + j, snap.get(j), null); yield r; }
            default -> { if (method.getDeclaringClass() == Object.class) yield method.invoke(this, args);
                yield method.invoke(target, args); }
        };
    }
}