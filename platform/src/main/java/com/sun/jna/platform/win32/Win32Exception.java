package com.sun.jna.platform.win32;

/** Minimal browser stand-in for com.sun.jna.platform.win32.Win32Exception. */
public class Win32Exception extends RuntimeException {
    private final int errorCode;

    public Win32Exception(int errorCode) {
        super("Win32 error " + errorCode);
        this.errorCode = errorCode;
    }

    public Win32Exception(int errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public int getErrorCode() { return errorCode; }
}
