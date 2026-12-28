package ru.sfedu.horseclub;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
        new HorseClubClient();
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

    @Test
    public void runReturnsSuccessWhenCommandCompletes() {
        String[] arguments = {"csv", "Horse", "read-all"};
        HorseClubClient client = new HorseClubClient(actualArguments ->
                assertArrayEquals(arguments, actualArguments));

        assertEquals(HorseClubClient.EXIT_SUCCESS, client.run(arguments));
    }

    @Test
    public void runReturnsUsageCodeForInvalidCommand() {
        HorseClubClient client = new HorseClubClient(arguments -> {
            throw new ru.sfedu.horseclub.cli.CliUsageException("invalid arguments");
        });

        assertEquals(HorseClubClient.EXIT_USAGE, client.run(new String[0]));
    }

    @Test
    public void runReturnsFailureCodeForExecutionError() {
        HorseClubClient client = new HorseClubClient(arguments -> {
            throw new IOException("test execution failure");
        });

        assertEquals(HorseClubClient.EXIT_FAILURE, client.run(new String[]{"csv", "Horse", "read-all"}));
    }

    @Test
    public void runApplicationWithoutArgumentsStartsShell() {
        AtomicBoolean shellStarted = new AtomicBoolean();

        int exitCode = HorseClubClient.runApplication(new String[0],
                arguments -> {
                    throw new AssertionError("CLI runner must not be used without arguments");
                },
                () -> shellStarted.set(true));

        assertEquals(HorseClubClient.EXIT_SUCCESS, exitCode);
        assertTrue(shellStarted.get());
    }

    @Test
    public void runApplicationWithArgumentsKeepsLegacyCliPath() {
        String[] expectedArguments = {"csv", "Horse", "read-all"};
        AtomicBoolean shellStarted = new AtomicBoolean();

        int exitCode = HorseClubClient.runApplication(expectedArguments,
                arguments -> assertArrayEquals(expectedArguments, arguments),
                () -> shellStarted.set(true));

        assertEquals(HorseClubClient.EXIT_SUCCESS, exitCode);
        assertFalse(shellStarted.get());
    }

    @Test
    public void runApplicationWithInvalidArgumentsKeepsLegacyUsageCode() {
        AtomicBoolean shellStarted = new AtomicBoolean();

        int exitCode = HorseClubClient.runApplication(new String[]{"invalid"},
                arguments -> {
                    throw new ru.sfedu.horseclub.cli.CliUsageException("invalid arguments");
                },
                () -> shellStarted.set(true));

        assertEquals(HorseClubClient.EXIT_USAGE, exitCode);
        assertFalse(shellStarted.get());
    }

    @Test
    public void runApplicationReportsShellFailure() {
        int exitCode = HorseClubClient.runApplication(new String[0],
                arguments -> {
                    throw new AssertionError("CLI runner must not be used without arguments");
                },
                () -> {
                    throw new IOException("test shell failure");
                });

        assertEquals(HorseClubClient.EXIT_FAILURE, exitCode);
    }
}