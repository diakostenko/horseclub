package ru.sfedu.horseclub.utils;

import static ru.sfedu.horseclub.Constants.CONFIG_YML_PATH;
import static ru.sfedu.horseclub.Constants.DEFAULT_CONFIG_YML_PATH;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ConfigurationUtilYml extends ConfigurationUtilBase {

    private static final Logger log = LogManager.getLogger(ConfigurationUtilYml.class);
    private static final ObjectMapper MAPPER = new ObjectMapper(new YAMLFactory());

    public ConfigurationUtilYml() throws IOException {
        super(load(resolvePath(CONFIG_YML_PATH, DEFAULT_CONFIG_YML_PATH)));
    }

    private static Map<String, String> load(Path path) throws IOException {
        try {
            return MAPPER.readValue(path.toFile(), new TypeReference<Map<String, String>>() { });
        } catch (IOException e) {
            log.error("load[1]: cannot read {}: {}", path, e.getMessage());
            throw e;
        }
    }
}