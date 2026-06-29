package org.atomtx;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import java.util.*;
import org.atomtx.exception.RevertException;

class DefaultChangeLogTest {
    @Test @SuppressWarnings("unchecked") void reverseApply_revertsMapChanges() throws RevertException {
        var raw = new LinkedHashMap<String,Object>(Map.of("a",1,"b",2)); var cl = new DefaultChangeLog();
        cl.record("replace","/a",1,99); cl.record("add","/c",null,3); cl.record("remove","/b",2,null);
        raw.put("a",99); raw.put("c",3); raw.remove("b");
        cl.reverseApply(raw);
        assertThat(raw).containsEntry("a",1).containsEntry("b",2).doesNotContainKey("c"); }
    @Test void emptyLog_doesNothing() throws RevertException {
        var raw = new LinkedHashMap<String,Object>(Map.of("k","v"));
        new DefaultChangeLog().reverseApply(raw); assertThat(raw).containsEntry("k","v"); }
}