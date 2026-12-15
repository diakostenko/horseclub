package ru.sfedu.horseclub.utils;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class ConfigurationUtilBase {

    private static final Logger log = LogManager.getLogger(ConfigurationUtilBase.class);

    private final Map<String, String> entries;

    protected ConfigurationUtilBase(Map<String, String> entries) {
        this.entries = entries;
        log.debug("ConfigurationUtilBase[1]: loaded {} entries", entries.size());
    }

    protected static Path resolvePath(String pathProperty, String defaultPath) {
        Path path = Paths.get(System.getProperty(pathProperty, defaultPath));
        log.debug("resolvePath[1]: {} -> {}", pathProperty, path);
        return path;
    }

    protected static Map<String, String> toMap(Properties properties) {
        return properties.stringPropertyNames().stream()
                .collect(Collectors.toMap(Function.identity(), properties::getProperty));
    }

    public String getConfigurationEntry(String key) {
        log.debug("getConfigurationEntry[1]: key = {}", key);
        return Optional.ofNullable(entries.get(key)).orElseThrow(() -> {
            log.error("getConfigurationEntry[2]: no entry for key {}", key);
            return new IllegalArgumentException("No configuration entry: " + key);
        });
    }
}