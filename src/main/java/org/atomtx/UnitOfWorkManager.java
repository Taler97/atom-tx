package org.atomtx;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.atomtx.exception.UnitOfWorkException;

public class UnitOfWorkManager {
    private static final ThreadLocal<UnitOfWork> CURRENT = new ThreadLocal<>();
    private static final AtomicLong ID_CTR = new AtomicLong(0);
    private UnitOfWorkManager() {}

    public static UnitOfWork begin(Map<String, MemoryProvider<?>> providers) throws UnitOfWorkException {
        if (CURRENT.get() != null) throw new IllegalStateException("UoW already active for this thread");
        UnitOfWork uow = new UnitOfWork("uow-" + ID_CTR.incrementAndGet(), providers);
        uow.begin(); CURRENT.set(uow); return uow;
    }

    public static void commit() throws UnitOfWorkException {
        UnitOfWork uow = CURRENT.get(); if (uow == null) throw new IllegalStateException("No active UoW");
        try { uow.commit(); } catch (UnitOfWorkException e) { try { uow.rollback(); } catch (Exception ignored) {} throw e; }
        finally { uow.close(); CURRENT.remove(); }
    }

    public static void rollback() { UnitOfWork uow = CURRENT.get(); if (uow == null) return; try { uow.rollback(); } finally { uow.close(); CURRENT.remove(); } }
    public static UnitOfWork current() { return CURRENT.get(); }
    public static void clear() { UnitOfWork uow = CURRENT.get(); if (uow != null) uow.close(); CURRENT.remove(); }
}