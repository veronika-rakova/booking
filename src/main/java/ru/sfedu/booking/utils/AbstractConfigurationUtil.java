package ru.sfedu.booking.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

import org.apache.log4j.Logger;

public abstract class AbstractConfigurationUtil implements ConfigurationUtil {

    private static final Logger log = Logger.getLogger(AbstractConfigurationUtil.class);

    private final String pathPropertyName;
    private final String defaultPath;

    protected AbstractConfigurationUtil(String pathPropertyName, String defaultPath) {
        this.pathPropertyName = pathPropertyName;
        this.defaultPath = defaultPath;
        log.debug("AbstractConfigurationUtil[0]: property = " + pathPropertyName + ", default path = " + defaultPath);
    }

    @Override
    public String getConfigPath() {
        String path = System.getProperty(pathPropertyName);
        log.debug("getConfigPath[0]: JVM property " + pathPropertyName + " = " + path);
        if (path == null || path.isBlank()) {
            log.debug("getConfigPath[1]: property is not set, default path is used: " + defaultPath);
            return defaultPath;
        }
        log.debug("getConfigPath[2]: path from JVM property is used: " + path);
        return path;
    }

    protected Optional<Reader> openReader() {
        String path = getConfigPath();
        log.debug("openReader[0]: start, path = " + path);
        try {
            Path file = Paths.get(path);
            if (Files.isRegularFile(file)) {
                log.debug("openReader[1]: reading file " + file.toAbsolutePath());
                return Optional.of(Files.newBufferedReader(file, StandardCharsets.UTF_8));
            }
            log.debug("openReader[2]: file not found on disk, searching classpath resource " + path);
            InputStream stream = AbstractConfigurationUtil.class.getClassLoader().getResourceAsStream(path);
            if (stream == null) {
                log.error("openReader[3]: configuration file not found: " + path);
                return Optional.empty();
            }
            log.debug("openReader[4]: classpath resource found: " + path);
            return Optional.of(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)));
        } catch (IOException | InvalidPathException e) {
            log.error("openReader[5]: cannot open configuration " + path + ": " + e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<Integer> getInt(String key) {
        log.debug("getInt[0]: start, key = " + key);
        Optional<String> value = getString(key);
        if (value.isEmpty()) {
            log.warn("getInt[1]: value not found, key = " + key);
            return Optional.empty();
        }
        try {
            Integer result = Integer.valueOf(value.get().trim());
            log.debug("getInt[2]: result = " + result);
            return Optional.of(result);
        } catch (NumberFormatException e) {
            log.error("getInt[3]: value is not a number, key = " + key + ", value = " + value.get());
            return Optional.empty();
        }
    }

    protected Optional<Integer> parseKey(Object key) {
        try {
            return Optional.of(Integer.valueOf(String.valueOf(key).trim()));
        } catch (NumberFormatException e) {
            log.warn("parseKey[0]: key is not a number and is skipped: " + key);
            return Optional.empty();
        }
    }
}