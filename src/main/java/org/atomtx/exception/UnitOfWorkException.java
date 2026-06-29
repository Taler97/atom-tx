package org.atomtx.exception;
public class UnitOfWorkException extends Exception {
    public UnitOfWorkException(String m) { super(m); }
    public UnitOfWorkException(String m, Throwable c) { super(m, c); }
}