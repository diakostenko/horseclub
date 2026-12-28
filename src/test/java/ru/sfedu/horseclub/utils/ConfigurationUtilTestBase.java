package ru.sfedu.horseclub.utils;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.Constants;

public abstract class ConfigurationUtilTestBase {

    private static final Logger log = LogManager.getLogger(ConfigurationUtilTestBase.class);

    private static final String PLANETS = "ru.sfedu.horseclub.planets";
    private static final String MONTH_PREFIX = "ru.sfedu.horseclub.month.";
    private static final String TEST_DB_HOME = "./test-data/db";
    private static final String DEFAULT_DB_HOME = "./data/db";

    protected abstract ConfigurationUtilBase createUtil() throws IOException;

    protected abstract String getPathProperty();

    protected abstract String getTestConfigPath();

    protected boolean missingPathFallsBackToClasspath() {
        return false;
    }

    @Before
    public void setUp() {
        System.setProperty(getPathProperty(), getTestConfigPath());
    }

    @After
    public void tearDown() {
        System.clearProperty(getPathProperty());
    }

    @Test
    public void testGetConfigurationEntry() throws IOException {
        assertEquals(TEST_DB_HOME, createUtil().getConfigurationEntry(Constants.DB_HOME));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetConfigurationEntryUnknownKey() throws IOException {
        createUtil().getConfigurationEntry("ru.sfedu.horseclub.unknown");
    }

    @Test
    public void testDefaultPath() throws IOException {
        System.clearProperty(getPathProperty());
        assertEquals(DEFAULT_DB_HOME, createUtil().getConfigurationEntry(Constants.DB_HOME));
    }

    @Test
    public void testCreateUtilWrongPath() throws IOException {
        System.setProperty(getPathProperty(), "no/such/file");
        if (missingPathFallsBackToClasspath()) {
            assertEquals(DEFAULT_DB_HOME, createUtil().getConfigurationEntry(Constants.DB_HOME));
        } else {
            try {
                createUtil();
                throw new AssertionError("Expected IOException for missing configuration file");
            } catch (IOException expected) {
                // Expected for formats without classpath fallback.
            }
        }
    }

    @Test
    public void testGetPlanetsList() throws IOException {
        List<String> planets = List.of(createUtil().getConfigurationEntry(PLANETS).split(","));
        log.debug("testGetPlanetsList[1]: {}", planets);
        assertEquals(List.of("Земля", "Сатурн", "Марс", "Венера"), planets);
    }

    @Test
    public void testGetMonthsMap() throws IOException {
        ConfigurationUtilBase util = createUtil();
        Map<Integer, String> months = IntStream.rangeClosed(1, 12).boxed()
                .collect(Collectors.toMap(Function.identity(), i -> util.getConfigurationEntry(MONTH_PREFIX + i)));
        log.debug("testGetMonthsMap[1]: {}", months);
        assertEquals(12, months.size());
        assertEquals("Январь", months.get(1));
        assertEquals("Декабрь", months.get(12));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetMonthsMapWrongMonth() throws IOException {
        createUtil().getConfigurationEntry(MONTH_PREFIX + 13);
    }
}