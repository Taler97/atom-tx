package org.atomtx;
public interface MemoryProvider<T> {
    T snapshot() throws Exception;
    void applyChanges(ChangeLog changeLog) throws Exception;
    void revertChanges(T snapshot) throws Exception;
    default boolean supportsRollback() { return true; }
    T getState();
}