package ru.sfedu.horseclub.utils;

import java.io.IOException;
import ru.sfedu.horseclub.Constants;

public class ConfigurationUtilPropertiesTest extends ConfigurationUtilTestBase {

    @Override
    protected ConfigurationUtilBase createUtil() throws IOException {
        return new ConfigurationUtilProperties();
    }

    @Override
    protected String getPathProperty() {
        return Constants.CONFIG_PROPERTIES_PATH;
    }

    @Override
    protected String getTestConfigPath() {
        return "src/test/resources/test-environment.properties";
    }

    @Override
    protected boolean missingPathFallsBackToClasspath() {
        return true;
    }
}