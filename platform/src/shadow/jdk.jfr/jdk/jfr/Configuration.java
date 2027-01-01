package jdk.jfr;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.List;

/** Minimal browser stand-in for jdk.jfr.Configuration. */
public final class Configuration {
    private final String name;

    private Configuration(String name) {
        this.name = name;
    }

    public static Configuration getConfiguration(String name) throws IOException, ParseException {
        return new Configuration(name);
    }

    public static List<Configuration> getConfigurations() {
        return List.of();
    }

    public static Configuration create(Path path) throws IOException, ParseException {
        return new Configuration(path == null ? "browser" : path.toString());
    }

    public static Configuration create(Reader reader) throws IOException, ParseException {
        return new Configuration("browser");
    }

    public String getName() {
        return name;
    }

    public String getLabel() {
        return name;
    }

    public String getDescription() {
        return "";
    }

    public String getProvider() {
        return "browser";
    }
}
