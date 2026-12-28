package ru.sfedu.horseclub.cli;

import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.people.Person;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.services.Payment;

import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class InteractiveShellTest {
    @Test
    public void helpThenExitShowsGroupedCatalogAndReturns() {
        String output = run("help\nexit\n");

        assertTrue(output.contains("=== Конный клуб ==="));
        assertTrue(output.contains("9. История изменений"));
        assertTrue(output.contains("book — Индивидуальная запись"));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void helpByCommandNameAndNumberShowsCommandDetails() {
        String output = run("help book\nhelp 1.1\nhelp create\nhelp read-all\n"
                + "help read-by-id\nhelp buy-subscription\nexit\n");

        assertTrue(output.contains("Команда: book"));
        assertTrue(output.contains("Номер: 1.1"));
        assertTrue(output.contains("Параметры: ID клиента, ID тренировки"));
        assertTrue(output.contains("Пример: 12, 42"));
        assertTrue(output.contains("ID назначается автоматически"));
        assertTrue(output.contains("Пример: 2"));
        assertTrue(output.contains("Пример: 3 → ввести 12"));
        assertTrue(output.contains("Параметры: ID клиента, ID позиции прайса, начало, конец, "
                + "число занятий, способ оплаты"));
        assertTrue(output.contains("ID абонемента, затем ID платежа, назначаются автоматически."));
        assertFalse(output.contains("ID платежа"));
    }

    @Test
    public void unknownHelpTargetReportsErrorAndContinues() {
        String output = run("help missing-command\nexit\n");

        assertTrue(output.contains("Команда не найдена: missing-command"));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void menuEntryWithoutConfiguredServicesReportsErrorAndReturns() {
        String output = run("1\n1\nback\nexit\n");

        assertTrue(output.contains("CLI-сервисы оболочки не настроены."));
        assertFalse(output.contains("Вы уже находитесь в главном меню."));
        assertTrue(output.indexOf("=== Конный клуб ===") != output.lastIndexOf("=== Конный клуб ==="));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void eofExitsFromMenu() {
        String output = run("");

        assertTrue(output.contains("=== Конный клуб ==="));
        assertFalse(output.contains("До свидания!"));
    }

    @Test
    public void invalidSectionDoesNotTerminateShell() {
        String output = run("unknown\nexit\n");

        assertTrue(output.contains("Неизвестный раздел."));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void invalidCommandInSectionDoesNotTerminateShell() {
        String output = run("1\nunknown\nback\nexit\n");

        assertTrue(output.contains("Неизвестная команда в разделе."));
        assertTrue(output.indexOf("=== 1. Записаться на тренировку ===")
                != output.lastIndexOf("=== 1. Записаться на тренировку ==="));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void personCrudMenuCreatesEntityAndPrintsItsResult() {
        MemoryFactory repositories = new MemoryFactory();
        CliCommandExecutor executor = new CliCommandExecutor(repositories);
        String script = "7\n1\n1\nAlice\nSmith\n\n555\n\n\n2\nback\nback\nexit\n";
        StringWriter captured = new StringWriter();
        InteractiveShell shell = new InteractiveShell(new StringReader(script), new PrintWriter(captured),
                executor, repositories, CliProvider.CSV);

        shell.run();

        List<Person> people = repositories.repository(Person.class).readAll();
        assertEquals(1, people.size());
        assertEquals(Long.valueOf(1), people.get(0).getId());
        assertEquals("Alice", people.get(0).getFirstName());
        assertTrue(captured.toString().contains("\"firstName\" : \"Alice\""));
        assertTrue(captured.toString().contains("\"id\" : 1"));
    }

    @Test
    public void backCancelsEntityFormWithoutCreatingTheEntity() {
        MemoryFactory repositories = new MemoryFactory();
        CliCommandExecutor executor = new CliCommandExecutor(repositories);
        StringWriter captured = new StringWriter();
        InteractiveShell shell = new InteractiveShell(new StringReader("6\n1\n1\nback\nback\nback\nexit\n"),
                new PrintWriter(captured), executor, repositories, CliProvider.CSV);

        shell.run();

        assertTrue(repositories.repository(ru.sfedu.horseclub.model.horses.Horse.class).readAll().isEmpty());
        assertTrue(captured.toString().contains("Ввод отменён."));
        assertFalse(captured.toString().contains("\"registeredName\" : \"back\""));
    }

    @Test
    public void backCancelsWorkflowPrompt() {
        MemoryFactory repositories = new MemoryFactory();
        StringWriter captured = new StringWriter();
        InteractiveShell shell = new InteractiveShell(
                new StringReader("3\n1\nback\nback\nexit\n"), new PrintWriter(captured),
                new CliCommandExecutor(repositories), repositories, CliProvider.CSV);

        shell.run();

        assertTrue(captured.toString().contains("Ввод отменён."));
    }

    @Test
    public void subscriptionMenuPassesSubscriptionIdBeforePaymentId() {
        MemoryFactory repositories = new MemoryFactory();
        Payment payment = new Payment();
        payment.setId(7L);
        repositories.repository(Payment.class).create(payment);
        Subscription subscription = new Subscription();
        subscription.setId(2L);
        repositories.repository(Subscription.class).create(subscription);
        RecordingExecutor executor = new RecordingExecutor(repositories);
        String script = "4\n2\n31\n52\n2027-01-01\n2027-02-01\n5\n1\nback\nexit\n";
        InteractiveShell shell = new InteractiveShell(new StringReader(script), new PrintWriter(new StringWriter()),
                executor, repositories, CliProvider.CSV);

        shell.run();

        assertEquals("Subscription", executor.arguments[1]);
        assertEquals("buy-subscription", executor.arguments[2]);
        assertEquals("3", executor.arguments[3]);
        assertEquals("8", executor.arguments[4]);
    }

    @Test
    public void crudMenuUsesBackInsteadOfNumberedReturnOption() {
        MemoryFactory repositories = new MemoryFactory();
        CliCommandExecutor executor = new CliCommandExecutor(repositories);
        StringWriter captured = new StringWriter();
        InteractiveShell shell = new InteractiveShell(new StringReader("7\n1\n6\nback\nexit\n"),
                new PrintWriter(captured), executor, repositories, CliProvider.CSV);

        shell.run();

        String output = captured.toString();
        assertTrue(output.contains("Выберите пункт от 1 до 5."));
        assertTrue(output.contains("Введите номер CRUD-команды, help, back или exit."));
        assertFalse(output.contains("6. Назад"));
        assertTrue(output.indexOf("=== Person ===") != output.lastIndexOf("=== Person ==="));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void historyMenuShowsAllRecordsAndSupportsBothFilters() {
        MemoryFactory repositories = new MemoryFactory();
        HistoryContent content = new HistoryContent();
        content.setId(UUID.randomUUID());
        content.setClassName("Horse");
        content.setMethodName("readAll");
        repositories.history.contents.add(content);
        CliCommandExecutor executor = new CliCommandExecutor(repositories);
        StringWriter captured = new StringWriter();
        InteractiveShell shell = new InteractiveShell(new StringReader(
                "9\n1\n2\nHorse\n3\nreadAll\nback\nexit\n"),
                new PrintWriter(captured), executor, repositories, CliProvider.CSV);

        shell.run();

        assertTrue(captured.toString().contains("\"className\" : \"Horse\""));
        assertTrue(captured.toString().contains("\"methodName\" : \"readAll\""));
    }

    @Test
    public void availabilityWorkflowPromptsForArgumentsAndPrintsExecutorResult() {
        MemoryFactory repositories = new MemoryFactory();
        CliCommandExecutor executor = new CliCommandExecutor(repositories);
        String script = "1\n3\n11\n2026-06-15T10:00\n2026-06-15T11:00\nback\nexit\n";
        StringWriter captured = new StringWriter();
        InteractiveShell shell = new InteractiveShell(new StringReader(script), new PrintWriter(captured),
                executor, repositories, CliProvider.CSV);

        shell.run();

        assertTrue(captured.toString().contains("ID инструктора"));
        assertTrue(captured.toString().contains("true"));
    }

    private String run(String script) {
        StringWriter captured = new StringWriter();
        InteractiveShell shell = new InteractiveShell(new StringReader(script), new PrintWriter(captured));
        shell.run();
        return captured.toString();
    }

    private static final class MemoryFactory implements CliRepositoryFactory {
        private final Map<Class<?>, MemoryRepository<?>> repositories = new HashMap<>();
        private final MemoryHistory history = new MemoryHistory();

        private <T extends LongIdentifiable> MemoryRepository<T> repository(Class<T> type) {
            @SuppressWarnings("unchecked")
            MemoryRepository<T> repository = (MemoryRepository<T>) repositories.computeIfAbsent(
                    type, ignored -> new MemoryRepository<>());
            return repository;
        }

        @Override
        public <T extends LongIdentifiable> ICrudRepository<T> create(CliProvider provider, Class<T> entityType) {
            return repository(entityType);
        }

        @Override
        public IHistoryRepository createHistoryRepository() {
            return history;
        }
    }

    private static final class RecordingExecutor extends CliCommandExecutor {
        private String[] arguments;

        private RecordingExecutor(CliRepositoryFactory repositories) {
            super(repositories);
        }

        @Override
        public Object execute(String[] arguments) {
            this.arguments = arguments.clone();
            return "captured";
        }
    }

    private static final class MemoryRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
        private final List<T> entities = new ArrayList<>();

        @Override
        public void create(T entity) {
            entities.add(entity);
        }

        @Override
        public Optional<T> readById(Long id) {
            return entities.stream().filter(entity -> entity.getId().equals(id)).findFirst();
        }

        @Override
        public List<T> readAll() {
            return new ArrayList<>(entities);
        }

        @Override
        public boolean update(T entity) {
            for (int i = 0; i < entities.size(); i++) {
                if (entities.get(i).getId().equals(entity.getId())) {
                    entities.set(i, entity);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(Long id) {
            return entities.removeIf(entity -> entity.getId().equals(id));
        }

        @Override
        public void close() {
        }
    }

    private static final class MemoryHistory implements IHistoryRepository {
        private final List<HistoryContent> contents = new ArrayList<>();

        @Override
        public void save(HistoryContent content) {
            contents.add(content);
        }

        @Override
        public Optional<HistoryContent> getById(UUID id) {
            return contents.stream().filter(content -> content.getId().equals(id)).findFirst();
        }

        @Override
        public List<HistoryContent> getAll() {
            return new ArrayList<>(contents);
        }

        @Override
        public List<HistoryContent> getByClassName(String className) {
            return contents.stream().filter(content -> className.equals(content.getClassName()))
                    .collect(java.util.stream.Collectors.toList());
        }

        @Override
        public List<HistoryContent> getByMethodName(String methodName) {
            return contents.stream().filter(content -> methodName.equals(content.getMethodName()))
                    .collect(java.util.stream.Collectors.toList());
        }

        @Override
        public boolean update(HistoryContent content) {
            return false;
        }

        @Override
        public boolean deleteById(UUID id) {
            return false;
        }

        @Override
        public boolean delete(HistoryContent content) {
            return false;
        }

        @Override
        public void close() {
        }
    }
}
