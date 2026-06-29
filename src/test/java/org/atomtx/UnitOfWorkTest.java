package org.atomtx;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import java.util.*;
import org.atomtx.exception.UnitOfWorkException;

class UnitOfWorkTest {
    @Test void commit_persistsChanges() throws UnitOfWorkException {
        var p = new InMemoryMapMemoryProvider();
        Map<String,Object> s = ProxyFactory.wrap(p.getState(), new DefaultChangeLog());
        var u = new UnitOfWork("t1",Map.of("m",p)); u.begin(); s.put("counter",42); s.put("name","atom"); u.commit();
        assertThat(p.getState()).containsEntry("counter",42).containsEntry("name","atom"); }
    @Test void rollback_revertsChanges() throws UnitOfWorkException {
        var p = new InMemoryMapMemoryProvider(); p.getState().put("initial","value");
        Map<String,Object> s = ProxyFactory.wrap(p.getState(), new DefaultChangeLog());
        var u = new UnitOfWork("t2",Map.of("m",p)); u.begin(); s.put("dirty","no"); u.rollback();
        assertThat(p.getState()).containsEntry("initial","value").doesNotContainKey("dirty"); }
    @Test void initialState_isIdle() { assertThat(new UnitOfWork("t3",Map.of("m",new InMemoryMapMemoryProvider())).getState()).isEqualTo(UnitOfWork.State.IDLE); }
    @Test void stateTransitions_commit() throws UnitOfWorkException {
        var u = new UnitOfWork("t4",Map.of("m",new InMemoryMapMemoryProvider())); u.begin(); assertThat(u.getState()).isEqualTo(UnitOfWork.State.ACTIVE);
        u.commit(); assertThat(u.getState()).isEqualTo(UnitOfWork.State.COMMITTED); }
    @Test void stateTransitions_rollback() throws UnitOfWorkException {
        var u = new UnitOfWork("t5",Map.of("m",new InMemoryMapMemoryProvider())); u.begin(); u.rollback();
        assertThat(u.getState()).isEqualTo(UnitOfWork.State.ROLLED_BACK); }
    @Test void cantBeginTwice() throws UnitOfWorkException {
        var u = new UnitOfWork("t6",Map.of("m",new InMemoryMapMemoryProvider())); u.begin();
        assertThatThrownBy(u::begin).isInstanceOf(IllegalStateException.class); }
}