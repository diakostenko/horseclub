package ru.sfedu.horseclub.utils;

import java.io.IOException;
import ru.sfedu.horseclub.Constants;

public class ConfigurationUtilXmlTest extends ConfigurationUtilTestBase {

    @Override
    protected ConfigurationUtilBase createUtil() throws IOException {
        return new ConfigurationUtilXml();
    }

    @Override
    protected String getPathProperty() {
        return Constants.CONFIG_XML_PATH;
    }

    @Override
    protected String getTestConfigPath() {
        return "src/test/resources/test-environment.xml";
    }
}