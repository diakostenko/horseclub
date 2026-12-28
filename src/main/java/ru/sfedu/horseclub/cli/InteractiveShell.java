package ru.sfedu.horseclub.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;
import ru.sfedu.horseclub.model.horses.HorseHealthRecord;
import ru.sfedu.horseclub.model.horses.Stall;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.ArenaSchedule;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingType;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Employee;
import ru.sfedu.horseclub.model.people.EmployeeMeal;
import ru.sfedu.horseclub.model.people.InsurancePolicy;
import ru.sfedu.horseclub.model.people.Instructor;
import ru.sfedu.horseclub.model.people.Person;
import ru.sfedu.horseclub.model.people.ResponsiblePerson;
import ru.sfedu.horseclub.model.services.Competition;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.services.Payment;
import ru.sfedu.horseclub.model.services.PaymentMethod;
import ru.sfedu.horseclub.model.services.PriceItem;
import ru.sfedu.horseclub.model.services.Rental;
import ru.sfedu.horseclub.model.tack.Equipment;
import ru.sfedu.horseclub.utils.ConfigurationUtilBase;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class InteractiveShell {
    private static final List<CommandDefinition> BUILT_IN_COMMANDS = Arrays.asList(
            new CommandDefinition("help", "help", "Справка",
                    "Показать все разделы или подробности одной команды.",
                    "[команда или номер]", "help book-individual"),
            new CommandDefinition("exit", "exit", "Выход",
                    "Завершить работу приложения.", "нет", "exit"),
            new CommandDefinition("back", "back", "Назад",
                    "Вернуться на предыдущий уровень меню.", "нет", "back"),
            new CommandDefinition("crud-create", "create", "Создать",
                    "Создать объект выбранной сущности; ID назначается автоматически.",
                    "Значения полей сущности", "1 (создать) → заполнить поля"),
            new CommandDefinition("crud-read-all", "read-all", "Показать все",
                    "Показать все объекты выбранной сущности.",
                    "Параметры не требуются", "2"),
            new CommandDefinition("crud-read-by-id", "read-by-id", "Найти по ID",
                    "Найти объект выбранной сущности; для отсутствующего ID вернётся ошибка.",
                    "ID объекта", "3 → ввести 12"),
            new CommandDefinition("crud-update", "update", "Изменить по ID",
                    "Изменить поля объекта; пустой ввод сохраняет прежнее значение.",
                    "ID объекта и новые значения полей", "4 → ввести 12, затем Enter или новое значение"),
            new CommandDefinition("crud-delete", "delete-by-id", "Удалить по ID",
                    "Удалить объект выбранной сущности после подтверждения.",
                    "ID объекта и подтверждение", "5 → ввести 12 и подтвердить"));
    private static final List<CommandDefinition> CRUD_OPERATIONS = Collections.unmodifiableList(
            Arrays.asList(BUILT_IN_COMMANDS.get(3), BUILT_IN_COMMANDS.get(4), BUILT_IN_COMMANDS.get(5),
                    BUILT_IN_COMMANDS.get(6), BUILT_IN_COMMANDS.get(7)));

    private final BufferedReader input;
    private final PrintWriter output;
    private final List<MenuSection> sections = createCatalog();
    private final CliCommandExecutor executor;
    private final CliRepositoryFactory repositories;
    private final CliProvider provider;
    private final ObjectMapper jsonMapper;
    private final EntityForm entityForm;

    public InteractiveShell() {
        this(new InputStreamReader(System.in, StandardCharsets.UTF_8),
                new PrintWriter(new OutputStreamWriter(System.out, StandardCharsets.UTF_8), true),
                createRuntimeServices());
    }

    public InteractiveShell(Reader input, PrintWriter output) {
        this(input, output, null);
    }

    public InteractiveShell(
            Reader input,
            PrintWriter output,
            CliCommandExecutor executor,
            CliRepositoryFactory repositories,
            CliProvider provider) {
        this(input, output, new RuntimeServices(
                Objects.requireNonNull(repositories, "repository factory must not be null"),
                Objects.requireNonNull(executor, "command executor must not be null")), provider);
    }

    private InteractiveShell(Reader input, PrintWriter output, RuntimeServices services) {
        this(input, output, services, CliProvider.CSV);
    }

    private InteractiveShell(Reader input, PrintWriter output, RuntimeServices services, CliProvider provider) {
        Objects.requireNonNull(input, "input must not be null");
        this.input = input instanceof BufferedReader
                ? (BufferedReader) input
                : new BufferedReader(input);
        this.output = Objects.requireNonNull(output, "output must not be null");
        this.executor = services == null ? null : services.executor;
        this.repositories = services == null ? null : services.repositories;
        this.provider = Objects.requireNonNull(provider, "provider must not be null");
        this.jsonMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.entityForm = services == null ? null
                : new EntityForm(this.input, this.output, repositories, provider, this::createNestedEntity);
    }

    public void run() {
        while (true) {
            printMainMenu();
            String line = readLine();
            if (line == null) {
                return;
            }

            String choice = line.trim();
            try {
                if (choice.equalsIgnoreCase("exit")) {
                    output.println("До свидания!");
                    return;
                }
                if (choice.equalsIgnoreCase("back")) {
                    output.println("Вы уже находитесь в главном меню.");
                    continue;
                }
                if (handleHelp(choice)) {
                    continue;
                }
                if (choice.isEmpty()) {
                    continue;
                }

                MenuSection section = findSection(choice);
                if (section == null) {
                    output.println("Неизвестный раздел. Введите номер раздела или help.");
                    continue;
                }
                if (runSection(section)) {
                    return;
                }
            } catch (Exception e) {
                printCommandError(e);
            }
        }
    }

    private boolean runSection(MenuSection section) {
        while (true) {
            printSection(section);
            String line = readLine();
            if (line == null) {
                return true;
            }

            String choice = line.trim();
            try {
                if (choice.equalsIgnoreCase("exit")) {
                    output.println("До свидания!");
                    return true;
                }
                if (choice.equalsIgnoreCase("back")) {
                    return false;
                }
                if (handleHelp(choice)) {
                    continue;
                }
                if (choice.isEmpty()) {
                    continue;
                }

                int commandIndex;
                try {
                    commandIndex = parseNumber(choice) - 1;
                } catch (NumberFormatException e) {
                    output.println("Неизвестная команда в разделе. Введите номер или help.");
                    continue;
                }
                if (commandIndex < 0 || commandIndex >= section.commands.size()) {
                    output.println("Неизвестная команда в разделе. Введите номер или help.");
                    continue;
                }
                CommandDefinition command = section.commands.get(commandIndex);
                if (executor == null) {
                    throw new IllegalStateException("CLI-сервисы оболочки не настроены.");
                }
                if (executeCommand(command)) {
                    return true;
                }
            } catch (Exception e) {
                printCommandError(e);
            }
        }
    }

    private boolean handleHelp(String inputLine) {
        if (inputLine.equalsIgnoreCase("help")) {
            printCatalog();
            return true;
        }
        if (!inputLine.toLowerCase(Locale.ROOT).startsWith("help ")) {
            return false;
        }

        String query = inputLine.substring("help ".length()).trim();
        CommandLocation location = findCommand(query);
        if (location == null) {
            output.println("Команда не найдена: " + query);
        } else {
            printCommandHelp(location);
        }
        return true;
    }

    private void printMainMenu() {
        output.println();
        output.println("=== Конный клуб ===");
        for (MenuSection section : sections) {
            output.println(section.number + ". " + section.title);
        }
        output.println("Введите номер раздела, help или exit.");
        output.print("> ");
        output.flush();
    }

    private void printSection(MenuSection section) {
        output.println();
        output.println("=== " + section.number + ". " + section.title + " ===");
        for (int i = 0; i < section.commands.size(); i++) {
            output.println((i + 1) + ". " + section.commands.get(i).title);
        }
        output.println("Введите номер команды, help, back или exit.");
        output.print("> ");
        output.flush();
    }

    private void printCatalog() {
        output.println();
        output.println("Команды оболочки:");
        for (CommandDefinition command : BUILT_IN_COMMANDS) {
            output.println(command.name + " — " + command.description);
        }
        output.println("Разделы приложения:");
        for (MenuSection section : sections) {
            output.println(section.number + ". " + section.title);
            for (int i = 0; i < section.commands.size(); i++) {
                CommandDefinition command = section.commands.get(i);
                output.println("  " + section.number + "." + (i + 1)
                        + " " + command.name + " — " + command.title);
            }
        }
    }

    private void printCommandHelp(CommandLocation location) {
        CommandDefinition command = location.command;
        output.println();
        output.println("Команда: " + command.name);
        if (location.section != null) {
            output.println("Номер: " + location.section.number + "." + (location.index + 1));
            output.println("Раздел: " + location.section.title);
        }
        output.println("Описание: " + command.description);
        output.println("Параметры: " + command.parameters);
        output.println("Пример: " + command.example);
    }

    private String readLine() {
        try {
            return input.readLine();
        } catch (IOException e) {
            output.println("Ошибка чтения ввода: " + messageOf(e));
            return null;
        }
    }

    private MenuSection findSection(String value) {
        int number;
        try {
            number = parseNumber(value);
        } catch (NumberFormatException e) {
            return null;
        }
        for (MenuSection section : sections) {
            if (section.number == number) {
                return section;
            }
        }
        return null;
    }

    private CommandLocation findCommand(String query) {
        for (CommandDefinition command : BUILT_IN_COMMANDS) {
            if (matches(command, query)) {
                return new CommandLocation(null, -1, command);
            }
        }
        for (MenuSection section : sections) {
            for (int i = 0; i < section.commands.size(); i++) {
                CommandDefinition command = section.commands.get(i);
                String number = section.number + "." + (i + 1);
                if (matches(command, query) || number.equalsIgnoreCase(query)) {
                    return new CommandLocation(section, i, command);
                }
            }
        }
        return null;
    }

    private boolean matches(CommandDefinition command, String query) {
        return command.id.equalsIgnoreCase(query)
                || command.name.equalsIgnoreCase(query)
                || command.title.equalsIgnoreCase(query);
    }

    private int parseNumber(String value) {
        return Integer.parseInt(value);
    }

    private void printCommandError(Exception exception) {
        if (exception instanceof EntityForm.FormCancelledException) {
            output.println("Ввод отменён.");
            return;
        }
        output.println("Не удалось обработать ввод: " + messageOf(exception));
    }

    private String messageOf(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.trim().isEmpty()
                ? exception.getClass().getSimpleName()
                : message;
    }

    private boolean executeCommand(CommandDefinition command) throws IOException {
        Class<? extends LongIdentifiable> entityType = entityTypeFor(command.id);
        if (entityType != null) {
            return manageEntity(entityType);
        }
        switch (command.id) {
            case "book-individual":
            case "book-group":
                bookTraining(command.id.equals("book-group"));
                return false;
            case "instructor-availability":
                checkAvailability(true);
                return false;
            case "horse-availability":
                checkAvailability(false);
                return false;
            case "search-training":
                searchTrainings();
                return false;
            case "reschedule-booking":
                executeAndPrint("Booking", "reschedule",
                        Long.toString(promptId("ID записи")),
                        Long.toString(promptId("ID новой тренировки")));
                return false;
            case "cancel-booking":
                cancelBooking();
                return false;
            case "pay-training":
                payTraining();
                return false;
            case "buy-subscription":
                buySubscription();
                return false;
            case "rent-horse":
                rent(false);
                return false;
            case "rent-equipment":
                rent(true);
                return false;
            case "register-competition":
                registerCompetition();
                return false;
            case "history-all":
                showHistory(HistoryFilter.ALL);
                return false;
            case "history-by-entity":
                showHistory(HistoryFilter.ENTITY);
                return false;
            case "history-by-operation":
                showHistory(HistoryFilter.OPERATION);
                return false;
            default:
                throw new IllegalArgumentException("Для пункта не задан сценарий: " + command.title);
        }
    }

    private boolean manageEntity(Class<? extends LongIdentifiable> entityType) throws IOException {
        while (true) {
            output.println();
            output.println("=== " + entityType.getSimpleName() + " ===");
            for (int i = 0; i < CRUD_OPERATIONS.size(); i++) {
                output.println((i + 1) + ". " + CRUD_OPERATIONS.get(i).title);
            }
            output.println("Введите номер CRUD-команды, help, back или exit.");
            output.print("> ");
            output.flush();
            String choice = readLine();
            if (choice == null) {
                return true;
            }
            try {
                String normalizedChoice = choice.trim();
                if (normalizedChoice.equalsIgnoreCase("exit")) {
                    output.println("До свидания!");
                    return true;
                }
                if (normalizedChoice.equalsIgnoreCase("back")) {
                    return false;
                }
                if (handleHelp(normalizedChoice)) {
                    continue;
                }
                int selected = Integer.parseInt(normalizedChoice);
                if (selected < 1 || selected > CRUD_OPERATIONS.size()) {
                    output.println("Выберите пункт от 1 до " + CRUD_OPERATIONS.size() + ".");
                    continue;
                }
                switch (CRUD_OPERATIONS.get(selected - 1).id) {
                    case "crud-create":
                        createEntity(entityType);
                        break;
                    case "crud-read-all":
                        executeAndPrint(entityType.getSimpleName(), "read-all");
                        break;
                    case "crud-read-by-id":
                        executeAndPrint(entityType.getSimpleName(), "read-by-id",
                                Long.toString(promptId("ID")));
                        break;
                    case "crud-update":
                        updateEntity(entityType);
                        break;
                    case "crud-delete":
                        deleteEntity(entityType);
                        break;
                    default:
                        throw new IllegalStateException("Неизвестная CRUD-команда.");
                }
            } catch (NumberFormatException e) {
                output.println("Введите номер CRUD-команды, help, back или exit.");
            } catch (Exception e) {
                printCommandError(e);
            }
        }
    }

    private void createEntity(Class<? extends LongIdentifiable> entityType) throws IOException {
        try {
            LongIdentifiable entity = createWithForm(entityType);
            executeEntityAndPrint(entityType, "create", entity);
        } catch (EntityForm.FormCancelledException cancelled) {
            output.println("Ввод отменён.");
        }
    }

    private void updateEntity(Class<? extends LongIdentifiable> entityType) throws IOException {
        try {
            long id = promptId("ID изменяемого объекта");
            LongIdentifiable current = readEntity(entityType, id);
            if (current == null) {
                executeEntityAndPrint(entityType, "update", newEntityWithId(entityType, id));
                return;
            }
            LongIdentifiable updated = updateWithForm(entityType, current);
            executeEntityAndPrint(entityType, "update", updated);
        } catch (EntityForm.FormCancelledException cancelled) {
            output.println("Ввод отменён.");
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private LongIdentifiable createWithForm(Class<? extends LongIdentifiable> entityType) throws IOException {
        return entityForm.create((Class) entityType);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private LongIdentifiable updateWithForm(
            Class<? extends LongIdentifiable> entityType,
            LongIdentifiable entity) throws IOException {
        return entityForm.update((Class) entityType, entity);
    }

    private void deleteEntity(Class<? extends LongIdentifiable> entityType) throws IOException {
        long id = promptId("ID удаляемого объекта");
        output.print("Удалить объект? (y/n): ");
        output.flush();
        String confirmation = readLine();
        if (confirmation == null || !confirmation.trim().equalsIgnoreCase("y")) {
            output.println("Удаление отменено.");
            return;
        }
        executeAndPrint(entityType.getSimpleName(), "delete-by-id", Long.toString(id));
    }

    private void bookTraining(boolean group) throws IOException {
        long bookingId = nextId(Booking.class);
        String clientId = Long.toString(promptId("ID клиента"));
        String trainingId = Long.toString(promptId("ID тренировки"));
        executeAndPrint("Booking", group ? "book-group" : "book",
                Long.toString(bookingId), clientId, trainingId);
    }

    private void checkAvailability(boolean instructor) throws IOException {
        String resourceId = Long.toString(promptId(instructor ? "ID инструктора" : "ID лошади"));
        String start = promptDateTime("Начало интервала");
        String end = promptDateTime("Конец интервала");
        executeAndPrint("TrainingSession", instructor ? "instructor-available" : "horse-available",
                resourceId, start, end);
    }

    private void searchTrainings() throws IOException {
        output.println("Пустой ввод пропускает фильтр.");
        String date = promptOptionalDate("Дата (yyyy-MM-dd)");
        String instructorId = promptOptionalId("ID инструктора");
        String horseId = promptOptionalId("ID лошади");
        String clientId = promptOptionalId("ID клиента");
        String instructorAvailability = promptAvailability("Доступность инструктора");
        String horseAvailability = promptAvailability("Доступность лошади");
        executeAndPrint("TrainingSession", "search", date, instructorId, horseId, clientId,
                instructorAvailability, horseAvailability);
    }

    private void cancelBooking() throws IOException {
        String id = Long.toString(promptId("ID записи"));
        output.print("Причина отмены (необязательно): ");
        output.flush();
        String reason = readLine();
        if (reason != null && reason.trim().equalsIgnoreCase("back")) {
            throw new EntityForm.FormCancelledException();
        }
        if (reason == null || reason.trim().isEmpty()) {
            executeAndPrint("Booking", "cancel", id);
        } else {
            executeAndPrint("Booking", "cancel", id, reason.trim());
        }
    }

    private void payTraining() throws IOException {
        String paymentId = Long.toString(nextId(Payment.class));
        String bookingId = Long.toString(promptId("ID записи"));
        String priceId = Long.toString(promptId("ID позиции прайса"));
        String method = promptEnum("Способ оплаты", PaymentMethod.values());
        executeAndPrint("Payment", "pay-training", paymentId, bookingId, priceId, method);
    }

    private void buySubscription() throws IOException {
        String paymentId = Long.toString(nextId(Payment.class));
        String subscriptionId = Long.toString(nextId(Subscription.class));
        String clientId = Long.toString(promptId("ID клиента"));
        String priceId = Long.toString(promptId("ID позиции прайса"));
        String start = promptDate("Дата начала");
        String end = promptDate("Дата окончания");
        String sessions = promptPositiveInteger("Количество занятий");
        String method = promptEnum("Способ оплаты", PaymentMethod.values());
        executeAndPrint("Subscription", "buy-subscription", subscriptionId, paymentId, clientId, priceId,
                start, end, sessions, method);
    }

    private void rent(boolean equipment) throws IOException {
        String rentalId = Long.toString(nextId(Rental.class));
        String clientId = Long.toString(promptId("ID клиента"));
        String resourceId = Long.toString(promptId(equipment ? "ID снаряжения" : "ID лошади"));
        String start = promptDateTime("Начало аренды");
        String end = promptDateTime("Окончание аренды");
        executeAndPrint("Rental", equipment ? "rent-equipment" : "rent-horse",
                rentalId, clientId, resourceId, start, end);
    }

    private void registerCompetition() throws IOException {
        String registrationId = Long.toString(nextId(CompetitionRegistration.class));
        String competitionId = Long.toString(promptId("ID соревнования"));
        String clientId = Long.toString(promptId("ID клиента"));
        String horseId = promptOptionalId("ID лошади (необязательно)");
        String category = promptRequired("Категория");
        executeAndPrint("CompetitionRegistration", "register-competition",
                registrationId, competitionId, clientId, horseId, category);
    }

    private void showHistory(HistoryFilter filter) throws IOException {
        String value = null;
        if (filter == HistoryFilter.ENTITY) {
            value = promptRequired("Имя сущности");
        } else if (filter == HistoryFilter.OPERATION) {
            value = promptRequired("Имя операции");
        }
        try (IHistoryRepository history = repositories.createHistoryRepository()) {
            List<?> records;
            switch (filter) {
                case ENTITY:
                    records = history.getByClassName(value);
                    break;
                case OPERATION:
                    records = history.getByMethodName(value);
                    break;
                default:
                    records = history.getAll();
            }
            printResult(records);
        }
    }

    private void executeEntityAndPrint(
            Class<? extends LongIdentifiable> entityType,
            String operation,
            LongIdentifiable entity) throws IOException {
        printResult(executor.execute(new String[]{
                provider.name().toLowerCase(Locale.ROOT), entityType.getSimpleName(), operation
        }, entity));
    }

    private void executeAndPrint(String entity, String operation, String... arguments) throws IOException {
        String[] command = new String[3 + arguments.length];
        command[0] = provider.name().toLowerCase(Locale.ROOT);
        command[1] = entity;
        command[2] = operation;
        System.arraycopy(arguments, 0, command, 3, arguments.length);
        printResult(executor.execute(command));
    }

    private void printResult(Object result) throws IOException {
        output.println(jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result));
    }

    private long nextId(Class<? extends LongIdentifiable> entityType) {
        return nextIdUnchecked(entityType);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private long nextIdUnchecked(Class<? extends LongIdentifiable> entityType) {
        return entityForm.nextId((Class) entityType);
    }

    private LongIdentifiable readEntity(Class<? extends LongIdentifiable> entityType, long id) {
        try (ICrudRepository<? extends LongIdentifiable> repository = createRepository(entityType)) {
            return repository.readById(id).orElse(null);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private ICrudRepository<? extends LongIdentifiable> createRepository(
            Class<? extends LongIdentifiable> entityType) {
        return repositories.create(provider, (Class) entityType);
    }

    private LongIdentifiable newEntityWithId(Class<? extends LongIdentifiable> entityType, long id) {
        try {
            LongIdentifiable entity = entityType.getDeclaredConstructor().newInstance();
            entityType.getMethod("setId", Long.class).invoke(entity, id);
            return entity;
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Не удалось создать " + entityType.getSimpleName(), e);
        }
    }

    private void createNestedEntity(LongIdentifiable entity) throws IOException {
        @SuppressWarnings("unchecked")
        Class<? extends LongIdentifiable> entityType = (Class<? extends LongIdentifiable>) entity.getClass();
        executeEntityAndPrint(entityType, "create", entity);
    }

    private long promptId(String label) throws IOException {
        return Long.parseLong(promptValidated(label, "положительное число", text -> {
            long id = Long.parseLong(text);
            if (id <= 0) {
                throw new IllegalArgumentException("ID должен быть положительным");
            }
        }));
    }

    private String promptOptionalId(String label) throws IOException {
        return promptOptionalValidated(label, "ID или Enter", text -> {
            long id = Long.parseLong(text);
            if (id <= 0) {
                throw new IllegalArgumentException("ID должен быть положительным");
            }
        }, "-");
    }

    private String promptDate(String label) throws IOException {
        return promptValidated(label, "yyyy-MM-dd", LocalDate::parse);
    }

    private String promptOptionalDate(String label) throws IOException {
        return promptOptionalValidated(label, "yyyy-MM-dd или Enter", LocalDate::parse, "-");
    }

    private String promptDateTime(String label) throws IOException {
        return promptValidated(label, "yyyy-MM-ddTHH:mm", LocalDateTime::parse);
    }

    private String promptPositiveInteger(String label) throws IOException {
        return promptValidated(label, "положительное целое число", text -> {
            if (Integer.parseInt(text) <= 0) {
                throw new IllegalArgumentException("число должно быть положительным");
            }
        });
    }

    private String promptEnum(String label, Enum<?>[] values) throws IOException {
        String options = java.util.stream.IntStream.range(0, values.length)
                .mapToObj(index -> (index + 1) + ". " + values[index])
                .collect(java.util.stream.Collectors.joining("; "));
        output.println(options);
        String selection = promptValidated(label, "номер варианта", text -> {
            int selected = Integer.parseInt(text);
            if (selected < 1 || selected > values.length) {
                throw new IllegalArgumentException("выберите номер от 1 до " + values.length);
            }
        });
        return values[Integer.parseInt(selection) - 1].name();
    }

    private String promptAvailability(String label) throws IOException {
        return promptOptionalValidated(label + " (available/busy)", "available, busy или Enter", text -> {
            if (!"available".equalsIgnoreCase(text) && !"busy".equalsIgnoreCase(text)) {
                throw new IllegalArgumentException("введите available или busy");
            }
        }, "-");
    }

    private String promptRequired(String label) throws IOException {
        return promptValidated(label, "непустое значение", text -> {
            if (text.trim().isEmpty()) {
                throw new IllegalArgumentException("значение не должно быть пустым");
            }
        });
    }

    private String promptValidated(String label, String hint, InputValidator validator) throws IOException {
        return promptOptionalValidated(label, hint, validator, null);
    }

    private String promptOptionalValidated(
            String label,
            String hint,
            InputValidator validator,
            String emptyValue) throws IOException {
        while (true) {
            output.print(label + " (" + hint + "): ");
            output.flush();
            String value = readLine();
            if (value == null) {
                throw new IOException("Ввод завершён.");
            }
            value = value.trim();
            if (value.equalsIgnoreCase("back")) {
                throw new EntityForm.FormCancelledException();
            }
            if (value.isEmpty()) {
                if (emptyValue != null) {
                    return emptyValue;
                }
                output.println("Значение обязательно.");
                continue;
            }
            try {
                validator.validate(value);
                return value;
            } catch (RuntimeException e) {
                output.println("Некорректное значение: " + messageOf(e) + ". Попробуйте ещё раз.");
            }
        }
    }

    private Class<? extends LongIdentifiable> entityTypeFor(String id) {
        switch (id) {
            case "manage-price-list":
                return PriceItem.class;
            case "manage-competitions":
                return Competition.class;
            case "manage-horses":
                return Horse.class;
            case "manage-feeding-plans":
                return HorseFeedingPlan.class;
            case "manage-health-records":
                return HorseHealthRecord.class;
            case "manage-equipment":
                return Equipment.class;
            case "manage-stalls":
                return Stall.class;
            case "manage-persons":
                return Person.class;
            case "manage-clients":
                return Client.class;
            case "manage-instructors":
                return Instructor.class;
            case "manage-insurance":
                return InsurancePolicy.class;
            case "manage-employees":
                return Employee.class;
            case "manage-employee-meals":
                return EmployeeMeal.class;
            case "manage-responsible-persons":
                return ResponsiblePerson.class;
            case "manage-training-sessions":
                return TrainingSession.class;
            case "manage-arenas":
                return Arena.class;
            case "manage-training-types":
                return TrainingType.class;
            case "manage-arena-schedules":
                return ArenaSchedule.class;
            case "manage-subscriptions":
                return Subscription.class;
            default:
                return null;
        }
    }

    private static RuntimeServices createRuntimeServices() {
        try {
            ConfigurationUtilBase configuration = CliConfigurationLoader.load();
            CliRepositoryFactory repositories = new CompositeRepositoryFactory(
                    configuration::getConfigurationEntry);
            return new RuntimeServices(repositories, new CliCommandExecutor(repositories));
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось загрузить конфигурацию приложения.", e);
        }
    }

    @FunctionalInterface
    private interface InputValidator {
        void validate(String value);
    }

    private enum HistoryFilter {
        ALL,
        ENTITY,
        OPERATION
    }

    private static final class RuntimeServices {
        private final CliRepositoryFactory repositories;
        private final CliCommandExecutor executor;

        private RuntimeServices(CliRepositoryFactory repositories, CliCommandExecutor executor) {
            this.repositories = repositories;
            this.executor = executor;
        }
    }

    private static List<MenuSection> createCatalog() {
        List<MenuSection> catalog = new ArrayList<>();
        catalog.add(section(1, "Записаться на тренировку",
                command("book-individual", "book", "Индивидуальная запись",
                        "Записать клиента на тренировку; ID записи назначается автоматически.",
                        "ID клиента, ID тренировки", "12, 42"),
                command("book-group", "book-group", "Запись на групповую тренировку",
                        "Записать клиента на групповую тренировку; ID записи назначается автоматически.",
                        "ID клиента, ID тренировки", "12, 42"),
                command("instructor-availability", "instructor-available", "Проверить инструктора",
                        "Проверить доступность инструктора на интервал времени.",
                        "ID инструктора, начало и конец (yyyy-MM-ddTHH:mm)",
                        "7, 2026-06-15T10:00, 2026-06-15T11:00"),
                command("horse-availability", "horse-available", "Проверить лошадь",
                        "Проверить доступность лошади на интервал времени.",
                        "ID лошади, начало и конец (yyyy-MM-ddTHH:mm)",
                        "21, 2026-06-15T10:00, 2026-06-15T11:00")));
        catalog.add(section(2, "Просмотр тренировок",
                command("search-training", "search", "Найти тренировки",
                        "Найти тренировки по дате, инструктору, лошади, клиенту и занятости.",
                        "Дата; ID инструктора; ID лошади; ID клиента; доступность инструктора; "
                                + "доступность лошади. Enter пропускает фильтр.",
                        "2026-06-15; 7; 21; 12; available; -")));
        catalog.add(section(3, "Изменить запись",
                command("reschedule-booking", "reschedule", "Перенести тренировку",
                        "Перенести существующую запись на другую тренировку.",
                        "ID записи, ID новой тренировки", "100, 43"),
                command("cancel-booking", "cancel", "Отменить запись",
                        "Отменить запись; причина необязательна.",
                        "ID записи, причина (необязательно)", "100, Изменились планы")));
        catalog.add(section(4, "Оплата",
                command("pay-training", "pay-training", "Оплатить тренировку",
                        "Оплатить тренировку; ID платежа назначается автоматически.",
                        "ID записи, ID позиции прайса, способ оплаты",
                        "100, 501, 1"),
                command("buy-subscription", "buy-subscription", "Купить абонемент",
                        "Создать и оплатить абонемент; ID абонемента, затем ID платежа, назначаются автоматически.",
                        "ID клиента, ID позиции прайса, начало, конец, число занятий, способ оплаты",
                        "12, 502, 2026-06-15, 2026-07-15, 8, 4"),
                crudCommand("manage-price-list", "price-items", "Управлять прайсом",
                        "Позиции прайса нужны для оплаты тренировок и абонементов.")));
        catalog.add(section(5, "Дополнительные услуги",
                command("rent-horse", "rent-horse", "Арендовать лошадь",
                        "Оформить аренду лошади; ID аренды назначается автоматически.",
                        "ID клиента, ID лошади, начало и конец (yyyy-MM-ddTHH:mm)",
                        "12, 21, 2026-06-15T10:00, 2026-06-15T11:00"),
                command("rent-equipment", "rent-equipment", "Арендовать снаряжение",
                        "Оформить аренду снаряжения; ID аренды назначается автоматически.",
                        "ID клиента, ID снаряжения, начало и конец (yyyy-MM-ddTHH:mm)",
                        "12, 31, 2026-06-15T10:00, 2026-06-15T11:00"),
                command("register-competition", "register-competition", "Записаться на соревнование",
                        "Зарегистрировать клиента и, при необходимости, лошадь на соревнование; "
                                + "ID регистрации назначается автоматически.",
                        "ID соревнования, ID клиента, ID лошади (необязательно), категория",
                        "61, 12, 21, Dressage"),
                crudCommand("manage-competitions", "competitions", "Управлять соревнованиями",
                        "Сначала создайте соревнование, чтобы на него можно было зарегистрироваться.")));
        catalog.add(section(6, "Лошади и уход",
                crudCommand("manage-horses", "horses", "Лошади", "Создание и обслуживание карточек лошадей."),
                crudCommand("manage-feeding-plans", "feeding-plans", "Планы кормления",
                        "Планы кормления и расписание кормлений."),
                crudCommand("manage-health-records", "health-records", "Здоровье лошадей",
                        "Медицинские записи и события здоровья."),
                crudCommand("manage-equipment", "equipment", "Снаряжение", "Инвентарь конного клуба."),
                crudCommand("manage-stalls", "stalls", "Стойла", "Стойла и размещение лошадей.")));
        catalog.add(section(7, "Люди",
                crudCommand("manage-persons", "persons", "Люди",
                        "Базовые данные человека; создайте их перед клиентом или инструктором."),
                crudCommand("manage-clients", "clients", "Клиенты", "Клиенты конного клуба."),
                crudCommand("manage-instructors", "instructors", "Инструкторы", "Инструкторы клуба."),
                crudCommand("manage-insurance", "insurance", "Страховки", "Страховые полисы."),
                crudCommand("manage-employees", "employees", "Сотрудники", "Сотрудники клуба."),
                crudCommand("manage-employee-meals", "employee-meals", "Питание сотрудников",
                        "Учёт питания сотрудников."),
                crudCommand("manage-responsible-persons", "responsible-persons", "Ответственные лица",
                        "Ответственные лица для связанных сущностей.")));
        catalog.add(section(8, "Занятия",
                crudCommand("manage-training-sessions", "training-sessions", "Тренировки",
                        "Расписание и параметры тренировок."),
                crudCommand("manage-arenas", "arenas", "Манежи", "Манежи клуба."),
                crudCommand("manage-training-types", "training-types", "Виды тренировок",
                        "Виды и параметры тренировок."),
                crudCommand("manage-arena-schedules", "arena-schedules", "Расписание манежей",
                        "Интервалы доступности манежей."),
                crudCommand("manage-subscriptions", "subscriptions", "Абонементы",
                        "Создание и просмотр абонементов.")));
        catalog.add(section(9, "История изменений",
                command("history-all", "history-all", "Показать всю историю",
                        "Показать все сохранённые записи истории.",
                        "Параметры не требуются", "history-all"),
                command("history-by-entity", "history-by-entity", "История по сущности",
                        "Отфильтровать историю по имени сущности.",
                        "Имя сущности", "history-by-entity Horse"),
                command("history-by-operation", "history-by-operation", "История по операции",
                        "Отфильтровать историю по имени операции.",
                        "Имя операции, например readById или bookGroup",
                        "history-by-operation bookGroup")));
        return Collections.unmodifiableList(catalog);
    }

    private static MenuSection section(int number, String title, CommandDefinition... commands) {
        return new MenuSection(number, title, Arrays.asList(commands));
    }

    private static CommandDefinition crudCommand(String id, String name, String title, String description) {
        return command(id, name, title, description,
                "Операция CRUD; при создании/изменении — поля сущности, при чтении/удалении — ID",
                name + " → создать");
    }

    private static CommandDefinition command(
            String id,
            String name,
            String title,
            String description,
            String parameters,
            String example) {
        return new CommandDefinition(id, name, title, description, parameters, example);
    }

    private static final class MenuSection {
        private final int number;
        private final String title;
        private final List<CommandDefinition> commands;

        private MenuSection(int number, String title, List<CommandDefinition> commands) {
            this.number = number;
            this.title = title;
            this.commands = Collections.unmodifiableList(new ArrayList<>(commands));
        }
    }

    private static final class CommandDefinition {
        private final String id;
        private final String name;
        private final String title;
        private final String description;
        private final String parameters;
        private final String example;

        private CommandDefinition(
                String id,
                String name,
                String title,
                String description,
                String parameters,
                String example) {
            this.id = id;
            this.name = name;
            this.title = title;
            this.description = description;
            this.parameters = parameters;
            this.example = example;
        }
    }

    private static final class CommandLocation {
        private final MenuSection section;
        private final int index;
        private final CommandDefinition command;

        private CommandLocation(MenuSection section, int index, CommandDefinition command) {
            this.section = section;
            this.index = index;
            this.command = command;
        }
    }
}
