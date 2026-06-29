package org.atomtx;

import java.util.Map;

/**
 * 事务模板 —— 唯一面向用户的入口。纯工具类，不依赖任何 AI 框架。
 */
public class TxTemplate {

    private final boolean autoClose;

    public TxTemplate() { this(true); }
    public TxTemplate(boolean autoClose) { this.autoClose = autoClose; }

    public <T> T execute(String txName,
                         Map<String, MemoryProvider<?>> providers,
                         TxAction<T> action) throws Throwable {
        UnitOfWork uow = new UnitOfWork(txName, providers);
        uow.begin();
        try {
            T result = action.run();
            uow.commit();
            return result;
        } catch (Throwable e) {
            uow.rollback();
            throw e;
        } finally {
            if (autoClose) uow.close();
        }
    }

    @FunctionalInterface
    public interface TxAction<T> {
        T run() throws Throwable;
    }
}