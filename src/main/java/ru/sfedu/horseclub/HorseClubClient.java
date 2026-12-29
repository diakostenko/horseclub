package ru.sfedu.horseclub;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.cli.CliCommandExecutor;
import ru.sfedu.horseclub.cli.CliConfigurationLoader;
import ru.sfedu.horseclub.cli.CliRepositoryFactory;
import ru.sfedu.horseclub.cli.CliUsageException;
import ru.sfedu.horseclub.cli.DefaultCliRepositoryFactory;
import ru.sfedu.horseclub.cli.InteractiveShell;
import ru.sfedu.horseclub.utils.ConfigurationUtilBase;
import ru.sfedu.horseclub.utils.ConsoleOutput;

import java.io.IOException;
import java.util.Objects;

public class HorseClubClient {
    public static final int EXIT_SUCCESS = 0;
    public static final int EXIT_FAILURE = 1;
    public static final int EXIT_USAGE = 2;

    private static final Logger log = LogManager.getLogger(HorseClubClient.class);
    private final CliCommandRunner commandRunner;

    public HorseClubClient() {
        this(HorseClubClient::executeCliCommand);
    }

    HorseClubClient(CliCommandRunner commandRunner) {
        this.commandRunner = Objects.requireNonNull(commandRunner, "commandRunner must not be null");
        log.debug("HorseClubClient[0]: starting application.........");
    }

    public static void main(String[] args) {
        int exitCode = runApplication(args, HorseClubClient::executeCliCommand,
                () -> new InteractiveShell().run());
        LogManager.shutdown();
        if (exitCode != EXIT_SUCCESS) {
            System.exit(exitCode);
        }
    }

    static int runApplication(String[] arguments, CliCommandRunner commandRunner, InteractiveRunner shellRunner) {
        Objects.requireNonNull(arguments, "arguments must not be null");
        Objects.requireNonNull(commandRunner, "commandRunner must not be null");
        Objects.requireNonNull(shellRunner, "shellRunner must not be null");
        HorseClubClient client = new HorseClubClient(commandRunner);
        if (arguments.length != 0) {
            return client.run(arguments);
        }

        client.logBasicSystemInfo();
        try {
            shellRunner.run();
            log.info("Application completed successfully");
            return EXIT_SUCCESS;
        } catch (Exception e) {
            log.error("Interactive shell failed", e);
            return EXIT_FAILURE;
        }
    }

    /**
     * Runs one CLI command without terminating the JVM.
     *
     * @param arguments CLI provider, entity, operation and operation data
     * @return process exit code
     */
    public int run(String[] arguments) {
        logBasicSystemInfo();
        try {
            commandRunner.execute(arguments);
            log.info("Application completed successfully");
            return EXIT_SUCCESS;
        } catch (CliUsageException e) {
            log.error("Invalid command: {}", e.getMessage());
            ConsoleOutput.writer().println("Неверная команда: " + e.getMessage());
            return EXIT_USAGE;
        } catch (Exception e) {
            log.error("Application failed", e);
            ConsoleOutput.writer().println("Ошибка: " + e.getMessage());
            return EXIT_FAILURE;
        }
    }

    public void logBasicSystemInfo() {
        log.info("Launching the application...");
        log.info("Operating System: {} {}", System.getProperty("os.name"), System.getProperty("os.version"));
        log.info("JRE: {}", System.getProperty("java.version"));
        log.info("Java Launched From: {}", System.getProperty("java.home"));
        log.info("Class Path: {}", System.getProperty("java.class.path"));
        log.info("Library Path: {}", System.getProperty("java.library.path"));
        log.info("User Home Directory: {}", System.getProperty("user.home"));
        log.info("User Working Directory: {}", System.getProperty("user.dir"));
        log.info("Test INFO logging.");
    }

    private static void executeCliCommand(String[] arguments) throws IOException {
        ConfigurationUtilBase configuration = CliConfigurationLoader.load();
        CliRepositoryFactory repositories =
                new DefaultCliRepositoryFactory(configuration::getConfigurationEntry);
        Object result = new CliCommandExecutor(repositories).execute(arguments);
        ConsoleOutput.writer().println(new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .writerWithDefaultPrettyPrinter()
                .writeValueAsString(result));
    }

    @FunctionalInterface
    interface CliCommandRunner {
        void execute(String[] arguments) throws Exception;
    }

    @FunctionalInterface
    interface InteractiveRunner {
        void run() throws Exception;
    }
}