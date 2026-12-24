package ru.sfedu.horseclub.cli;

import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.utils.ConfigurationUtilBase;
import ru.sfedu.horseclub.utils.ConfigurationUtilProperties;
import ru.sfedu.horseclub.utils.ConfigurationUtilXml;
import ru.sfedu.horseclub.utils.ConfigurationUtilYml;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class CliConfigurationLoader {
    private CliConfigurationLoader() {
    }

    public static ConfigurationUtilBase load() throws IOException {
        List<String> configuredFormats = new ArrayList<>();
        if (System.getProperty(Constants.CONFIG_PROPERTIES_PATH) != null) {
            configuredFormats.add(Constants.CONFIG_PROPERTIES_PATH);
        }
        if (System.getProperty(Constants.CONFIG_YML_PATH) != null) {
            configuredFormats.add(Constants.CONFIG_YML_PATH);
        }
        if (System.getProperty(Constants.CONFIG_XML_PATH) != null) {
            configuredFormats.add(Constants.CONFIG_XML_PATH);
        }
        if (configuredFormats.size() > 1) {
            throw new IllegalArgumentException("Specify only one environment configuration format");
        }
        if (configuredFormats.isEmpty() || Constants.CONFIG_PROPERTIES_PATH.equals(configuredFormats.get(0))) {
            return new ConfigurationUtilProperties();
        }
        if (Constants.CONFIG_YML_PATH.equals(configuredFormats.get(0))) {
            return new ConfigurationUtilYml();
        }
        return new ConfigurationUtilXml();
    }
}
