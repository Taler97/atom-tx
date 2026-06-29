package org.atomtx;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import java.util.Map;

class TxTemplateTest {
    TxTemplate tx = new TxTemplate();
    InMemoryMapMemoryProvider p = new InMemoryMapMemoryProvider();
    Map<String, MemoryProvider<?>> ps = Map.of("state", p);

    @Test void commit_persistsChanges() throws Throwable {
        String r = tx.execute("t1", ps, () -> {
            var s = ProxyFactory.wrap(p.getState(), new DefaultChangeLog());
            s.put("k","v"); return "ok"; });
        assertThat(r).isEqualTo("ok");
        assertThat(p.getState()).containsEntry("k","v"); }

    @Test void rollback_onException() {
        assertThatThrownBy(() -> tx.execute("t2", ps, () -> {
            var s = ProxyFactory.wrap(p.getState(), new DefaultChangeLog());
            s.put("dirty","x"); throw new RuntimeException("boom"); }));
        assertThat(p.getState()).doesNotContainKey("dirty"); }

    @Test void rollback_retainsInitial() throws Throwable {
        p.getState().put("orig","kept");
        assertThatThrownBy(() -> tx.execute("t3", ps, () -> {
            var s = ProxyFactory.wrap(p.getState(), new DefaultChangeLog());
            s.put("tmp","gone"); throw new RuntimeException("e"); }));
        assertThat(p.getState()).containsEntry("orig","kept").doesNotContainKey("tmp"); }

    @Test void multiProviders() throws Throwable {
        var p1 = new InMemoryMapMemoryProvider();
        var p2 = new InMemoryMapMemoryProvider();
        tx.execute("t4", Map.of("p1",p1,"p2",p2), () -> {
            var s1 = ProxyFactory.wrap(p1.getState(), new DefaultChangeLog());
            var s2 = ProxyFactory.wrap(p2.getState(), new DefaultChangeLog());
            s1.put("a",1); s2.put("b",2); return null; });
        assertThat(p1.getState()).containsEntry("a",1);
        assertThat(p2.getState()).containsEntry("b",2); }
}