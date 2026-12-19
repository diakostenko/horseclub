package ru.sfedu.horseclub;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertTrue;

public class HorseClubClientTest {

    private static final Path LOG_FILE = Path.of("logs", "horseclub.log");

    @Test
    public void logBasicSystemInfo() throws IOException {
        HorseClubClient client = new HorseClubClient();

        client.logBasicSystemInfo();

        assertTrue("Лог-файл не создан: " + LOG_FILE, Files.exists(LOG_FILE));
        assertTrue("Лог-файл пуст: " + LOG_FILE, Files.size(LOG_FILE) > 0);
    }


    @Test
    public void logBasicSystemInfoWhenSystemPropertiesAreMissing() {
        String[] propertyNames = {
                "os.name", "os.version", "java.version", "java.home",
                "java.class.path", "java.library.path", "user.home", "user.dir"
        };
        String[] originalValues = new String[propertyNames.length];
        for (int i = 0; i < propertyNames.length; i++) {
            originalValues[i] = System.getProperty(propertyNames[i]);
            System.clearProperty(propertyNames[i]);
        }

        try {
            new HorseClubClient().logBasicSystemInfo();
        } finally {
            for (int i = 0; i < propertyNames.length; i++) {
                if (originalValues[i] == null) {
                    System.clearProperty(propertyNames[i]);
                } else {
                    System.setProperty(propertyNames[i], originalValues[i]);
                }
            }
        }
    }
}