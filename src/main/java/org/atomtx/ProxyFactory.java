package org.atomtx;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;

public class ProxyFactory {
    private ProxyFactory() {}
    @SuppressWarnings("unchecked")
    public static <T> T wrap(T obj, ChangeLog cl) {
        if (obj == null) return null;
        if (obj instanceof Map) return (T) Proxy.newProxyInstance(obj.getClass().getClassLoader(), new Class[]{Map.class}, new MapProxyHandler((Map<String,Object>)obj, cl));
        if (obj instanceof List) return (T) Proxy.newProxyInstance(obj.getClass().getClassLoader(), new Class[]{List.class}, new ListProxyHandler((List<Object>)obj, cl));
        throw new IllegalArgumentException("Only Map/List, got: " + obj.getClass().getName());
    }
}