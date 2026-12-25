package ru.sfedu.horseclub.cli;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.utils.ConfigurationUtilBase;
import ru.sfedu.horseclub.utils.ConfigurationUtilProperties;
import ru.sfedu.horseclub.utils.ConfigurationUtilXml;
import ru.sfedu.horseclub.utils.ConfigurationUtilYml;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class CliConfigurationLoaderTest {
    private static final Map<String, String> CONFIGURATION_PROPERTIES = new LinkedHashMap<>();

    static {
        CONFIGURATION_PROPERTIES.put(Constants.CONFIG_PROPERTIES_PATH, "src/test/resources/test-environment.properties");
        CONFIGURATION_PROPERTIES.put(Constants.CONFIG_YML_PATH, "src/test/resources/test-environment.yml");
        CONFIGURATION_PROPERTIES.put(Constants.CONFIG_XML_PATH, "src/test/resources/test-environment.xml");
    }

    private final Map<String, String> originalProperties = new LinkedHashMap<>();

    @Before
    public void clearConfigurationProperties() {
        CONFIGURATION_PROPERTIES.keySet().forEach(key -> {
            originalProperties.put(key, System.getProperty(key));
            System.clearProperty(key);
        });
    }

    @After
    public void restoreConfigurationProperties() {
        originalProperties.forEach((key, value) -> {
            if (value == null) {
                System.clearProperty(key);
            } else {
                System.setProperty(key, value);
            }
        });
    }

    @Test
    public void loadUsesPropertiesWhenNoFormatIsConfigured() throws IOException {
        assertTrue(CliConfigurationLoader.load() instanceof ConfigurationUtilProperties);
    }

    @Test
    public void loadSelectsConfiguredPropertiesFormat() throws IOException {
        assertSelectedFormat(Constants.CONFIG_PROPERTIES_PATH, ConfigurationUtilProperties.class);
    }

    @Test
    public void loadSelectsConfiguredYamlFormat() throws IOException {
        assertSelectedFormat(Constants.CONFIG_YML_PATH, ConfigurationUtilYml.class);
    }

    @Test
    public void loadSelectsConfiguredXmlFormat() throws IOException {
        assertSelectedFormat(Constants.CONFIG_XML_PATH, ConfigurationUtilXml.class);
    }

    @Test
    public void loadRejectsMultipleConfiguredFormats() {
        System.setProperty(Constants.CONFIG_PROPERTIES_PATH, "unused.properties");
        System.setProperty(Constants.CONFIG_YML_PATH, "unused.yml");

        assertThrows(IllegalArgumentException.class, CliConfigurationLoader::load);
    }

    @Test
    public void loadPropagatesInvalidConfiguredPath() {
        System.setProperty(Constants.CONFIG_XML_PATH, "missing-config.xml");

        assertThrows(IOException.class, CliConfigurationLoader::load);
    }

    private void assertSelectedFormat(String property, Class<? extends ConfigurationUtilBase> expectedType)
            throws IOException {
        System.setProperty(property, CONFIGURATION_PROPERTIES.get(property));

        assertTrue(expectedType.isInstance(CliConfigurationLoader.load()));
    }
}
