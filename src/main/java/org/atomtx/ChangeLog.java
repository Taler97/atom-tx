package org.atomtx;
import java.util.List;
import org.atomtx.exception.RevertException;
public interface ChangeLog {
    void record(String op, String path, Object oldValue, Object newValue);
    List<ChangeEntry> getEntries();
    void reverseApply(Object stateObject) throws RevertException;
}