package ru.sfedu.horseclub.utils;

import static ru.sfedu.horseclub.Constants.CONFIG_XML_PATH;
import static ru.sfedu.horseclub.Constants.DEFAULT_CONFIG_XML_PATH;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ConfigurationUtilXml extends ConfigurationUtilBase {

    private static final Logger log = LogManager.getLogger(ConfigurationUtilXml.class);

    public ConfigurationUtilXml() throws IOException {
        super(load(resolvePath(CONFIG_XML_PATH, DEFAULT_CONFIG_XML_PATH)));
    }

    private static Map<String, String> load(Path path) throws IOException {
        Properties properties = new Properties();
        try (InputStream stream = Files.newInputStream(path)) {
            properties.loadFromXML(stream);
        } catch (IOException e) {
            log.error("load[1]: cannot read {}: {}", path, e.getMessage());
            throw e;
        }
        return toMap(properties);
    }
}