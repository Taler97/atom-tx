package org.atomtx;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import java.util.*;

class MapProxyTest {
    @Test void putNew_recordsAdd() {
        var raw = new LinkedHashMap<String,Object>(); var cl = new DefaultChangeLog();
        Map<String,Object> p = ProxyFactory.wrap(raw, cl); p.put("k","v");
        assertThat(cl.getEntries()).hasSize(1); assertThat(cl.getEntries().get(0).op()).isEqualTo("add"); }
    @Test void putExisting_recordsReplace() {
        var raw = new LinkedHashMap<String,Object>(Map.of("k","old")); var cl = new DefaultChangeLog();
        Map<String,Object> p = ProxyFactory.wrap(raw, cl); p.put("k","new");
        assertThat(cl.getEntries().get(0).op()).isEqualTo("replace"); }
    @Test void remove_recordsEntry() {
        var raw = new LinkedHashMap<String,Object>(Map.of("k","v")); var cl = new DefaultChangeLog();
        Map<String,Object> p = ProxyFactory.wrap(raw, cl); p.remove("k");
        assertThat(cl.getEntries().get(0).op()).isEqualTo("remove"); }
    @Test void clear_recordsAll() {
        var raw = new LinkedHashMap<String,Object>(Map.of("a",1,"b",2)); var cl = new DefaultChangeLog();
        Map<String,Object> p = ProxyFactory.wrap(raw, cl); p.clear();
        assertThat(cl.getEntries()).hasSize(2); }
    @Test void readsDoNotRecord() {
        var raw = new LinkedHashMap<String,Object>(Map.of("k","v")); var cl = new DefaultChangeLog();
        Map<String,Object> p = ProxyFactory.wrap(raw, cl); p.get("k"); p.containsKey("k"); p.size();
        assertThat(cl.getEntries()).isEmpty(); }
}