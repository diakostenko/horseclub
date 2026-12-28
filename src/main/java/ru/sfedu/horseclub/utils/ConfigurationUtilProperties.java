package ru.sfedu.horseclub.utils;

import static ru.sfedu.horseclub.Constants.CONFIG_PROPERTIES_PATH;
import static ru.sfedu.horseclub.Constants.DEFAULT_CONFIG_PROPERTIES_PATH;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ConfigurationUtilProperties extends ConfigurationUtilBase {

    private static final Logger log = LogManager.getLogger(ConfigurationUtilProperties.class);

    public ConfigurationUtilProperties() throws IOException {
        super(load(resolvePath(CONFIG_PROPERTIES_PATH, DEFAULT_CONFIG_PROPERTIES_PATH)));
    }

    private static Map<String, String> load(Path path) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.exists(path)
                ? Files.newBufferedReader(path, StandardCharsets.UTF_8)
                : classpathReader()) {
            properties.load(reader);
        } catch (IOException e) {
            log.error("load[1]: cannot read {}: {}", path, e.getMessage());
            throw e;
        }
        return toMap(properties);
    }

    private static Reader classpathReader() throws IOException {
        InputStream resource = ConfigurationUtilProperties.class.getClassLoader()
                .getResourceAsStream("environment.properties");
        if (resource == null) {
            throw new IOException("Classpath resource not found: environment.properties");
        }
        return new InputStreamReader(resource, StandardCharsets.UTF_8);
    }
}