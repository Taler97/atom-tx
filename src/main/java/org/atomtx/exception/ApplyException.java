package org.atomtx.exception;
public class ApplyException extends Exception {
    public ApplyException(String m) { super(m); }
    public ApplyException(String m, Throwable c) { super(m, c); }
}