package org.atomtx;
public record ChangeEntry(String op, String path, Object oldValue, Object newValue) {}