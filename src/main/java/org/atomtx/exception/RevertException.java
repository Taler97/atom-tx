package org.atomtx.exception;
public class RevertException extends Exception {
    public RevertException(String m) { super(m); }
    public RevertException(String m, Throwable c) { super(m, c); }
}