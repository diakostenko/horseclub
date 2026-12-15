package ru.sfedu.horseclub.utils;

import java.io.IOException;
import ru.sfedu.horseclub.Constants;

public class ConfigurationUtilYmlTest extends ConfigurationUtilTestBase {

    @Override
    protected ConfigurationUtilBase createUtil() throws IOException {
        return new ConfigurationUtilYml();
    }

    @Override
    protected String getPathProperty() {
        return Constants.CONFIG_YML_PATH;
    }

    @Override
    protected String getTestConfigPath() {
        return "src/test/resources/test-environment.yml";
    }
}