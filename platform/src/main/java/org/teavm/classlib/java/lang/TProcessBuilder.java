package org.teavm.classlib.java.lang;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Browser classlib mapping for java.lang.ProcessBuilder; child processes are unavailable. */
public final class TProcessBuilder {
    private final List<String> command;
    private File directory;
    private boolean redirectErrorStream;
    private boolean redirectInput;
    private boolean redirectOutput;
    private boolean redirectError;

    public TProcessBuilder(List<String> command) {
        if (command == null) {
            throw new NullPointerException();
        }
        this.command = new ArrayList<>(command);
    }

    public TProcessBuilder(String... command) {
        if (command == null) {
            throw new NullPointerException();
        }
        this.command = new ArrayList<>();
        for (String part : command) {
            this.command.add(part);
        }
    }

    public List<String> command() {
        return command;
    }

    public TProcessBuilder command(List<String> command) {
        this.command.clear();
        this.command.addAll(command);
        return this;
    }

    public TProcessBuilder command(String... command) {
        this.command.clear();
        for (String part : command) {
            this.command.add(part);
        }
        return this;
    }

    public File directory() {
        return directory;
    }

    public TProcessBuilder directory(File directory) {
        this.directory = directory;
        return this;
    }

    public TProcessBuilder redirectErrorStream(boolean redirectErrorStream) {
        this.redirectErrorStream = redirectErrorStream;
        return this;
    }

    public boolean redirectErrorStream() {
        return redirectErrorStream;
    }

    public TProcessBuilder redirectInput(File file) {
        redirectInput = file != null;
        return this;
    }

    public TProcessBuilder redirectOutput(File file) {
        redirectOutput = file != null;
        return this;
    }

    public TProcessBuilder redirectError(File file) {
        redirectError = file != null;
        return this;
    }

    public TProcess start() throws IOException {
        throw new IOException("Child processes are not supported in the browser runtime");
    }

    public Map<String, String> environment() {
        return new java.util.LinkedHashMap<>();
    }
}
