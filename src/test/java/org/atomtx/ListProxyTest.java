package org.atomtx;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import java.util.*;

class ListProxyTest {
    @Test void add_recordsEntry() {
        var raw = new ArrayList<Object>(); var cl = new DefaultChangeLog();
        List<Object> p = ProxyFactory.wrap(raw, cl); p.add("hello");
        assertThat(cl.getEntries()).hasSize(1); assertThat(cl.getEntries().get(0).newValue()).isEqualTo("hello"); }
    @Test void set_recordsReplace() {
        var raw = new ArrayList<Object>(List.of("a","b")); var cl = new DefaultChangeLog();
        List<Object> p = ProxyFactory.wrap(raw, cl); p.set(1,"z");
        assertThat(cl.getEntries().get(0).op()).isEqualTo("replace"); assertThat(cl.getEntries().get(0).oldValue()).isEqualTo("b"); }
    @Test void removeByIndex_recordsEntry() {
        var raw = new ArrayList<Object>(List.of("x","y","z")); var cl = new DefaultChangeLog();
        List<Object> p = ProxyFactory.wrap(raw, cl); p.remove(1);
        assertThat(cl.getEntries().get(0).op()).isEqualTo("remove"); }
    @Test void readsDoNotRecord() {
        var raw = new ArrayList<Object>(List.of("a")); var cl = new DefaultChangeLog();
        List<Object> p = ProxyFactory.wrap(raw, cl); p.get(0); p.size(); p.contains("a");
        assertThat(cl.getEntries()).isEmpty(); }
}