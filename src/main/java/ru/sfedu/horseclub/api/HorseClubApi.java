package ru.sfedu.horseclub.api;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.cli.CliCommandExecutor;
import ru.sfedu.horseclub.cli.CliOperation;
import ru.sfedu.horseclub.cli.CliProvider;
import ru.sfedu.horseclub.cli.CliRepositoryFactory;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.TrainingType;
import ru.sfedu.horseclub.model.lessons.ArenaSchedule;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.services.Payment;
import ru.sfedu.horseclub.model.services.Rental;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;
import ru.sfedu.horseclub.model.horses.HorseHealthRecord;
import ru.sfedu.horseclub.model.horses.Stall;
import ru.sfedu.horseclub.model.tack.Equipment;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Instructor;
import ru.sfedu.horseclub.model.people.InsurancePolicy;
import ru.sfedu.horseclub.model.people.Employee;
import ru.sfedu.horseclub.model.people.EmployeeMeal;
import ru.sfedu.horseclub.model.people.ResponsiblePerson;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;
import ru.sfedu.horseclub.utils.HistoryFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Реализация {@link IHorseClubApi} поверх исполнителя команд.
 */
public class HorseClubApi implements IHorseClubApi {
    private static final Logger log = LogManager.getLogger(HorseClubApi.class);

    private final CliCommandExecutor executor;
    private final CliRepositoryFactory repositories;
    private final CliProvider provider;

    /**
     * Создаёт API.
     *
     * @param executor исполнитель команд
     * @param repositories фабрика репозиториев
     * @param provider источник данных
     * @throws NullPointerException если параметр равен null
     */
    public HorseClubApi(CliCommandExecutor executor, CliRepositoryFactory repositories, CliProvider provider) {
        this.executor = Objects.requireNonNull(executor, "executor must not be null");
        this.repositories = Objects.requireNonNull(repositories, "repositories must not be null");
        this.provider = Objects.requireNonNull(provider, "provider must not be null");
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Booking> bookTraining(Long bookingId, Long clientId, Long sessionId) {
        return run("bookTraining", () -> one(Booking.class, CliOperation.BOOK, "Booking", bookingId, clientId, sessionId));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Booking> bookGroupTraining(Long bookingId, Long clientId, Long sessionId) {
        return run("bookGroupTraining", () -> one(Booking.class, CliOperation.BOOK_GROUP, "Booking", bookingId, clientId, sessionId));
    }

    /** {@inheritDoc} */
    @Override
    public boolean checkInstructorAvailability(Long instructorId, LocalDateTime startAt, LocalDateTime endAt) {
        return run("checkInstructorAvailability", () -> Boolean.TRUE.equals(execute(CliOperation.INSTRUCTOR_AVAILABLE, "TrainingSession", instructorId, startAt, endAt)));
    }

    /** {@inheritDoc} */
    @Override
    public boolean checkHorseAvailability(Long horseId, LocalDateTime startAt, LocalDateTime endAt) {
        return run("checkHorseAvailability", () -> Boolean.TRUE.equals(execute(CliOperation.HORSE_AVAILABLE, "TrainingSession", horseId, startAt, endAt)));
    }

    /** {@inheritDoc} */
    @Override
    public List<TrainingSession> viewTrainings() {
        return run("viewTrainings", () -> search(null, null, null, null, null, null));
    }

    /** {@inheritDoc} */
    @Override
    public List<TrainingSession> filterTrainingsByDate(LocalDate date) {
        return run("filterTrainingsByDate", () -> search(date, null, null, null, null, null));
    }

    /** {@inheritDoc} */
    @Override
    public List<TrainingSession> filterTrainingsByInstructor(Long instructorId) {
        return run("filterTrainingsByInstructor", () -> search(null, instructorId, null, null, null, null));
    }

    /** {@inheritDoc} */
    @Override
    public List<TrainingSession> filterTrainingsByHorse(Long horseId) {
        return run("filterTrainingsByHorse", () -> search(null, null, horseId, null, null, null));
    }

    /** {@inheritDoc} */
    @Override
    public List<TrainingSession> filterTrainingsByClient(Long clientId) {
        return run("filterTrainingsByClient", () -> search(null, null, null, clientId, null, null));
    }

    /** {@inheritDoc} */
    @Override
    public List<TrainingSession> filterTrainingsByInstructorAvailability(boolean available) {
        return run("filterTrainingsByInstructorAvailability", () -> search(null, null, null, null, available, null));
    }

    /** {@inheritDoc} */
    @Override
    public List<TrainingSession> filterTrainingsByHorseAvailability(boolean available) {
        return run("filterTrainingsByHorseAvailability", () -> search(null, null, null, null, null, available));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Booking> editBooking(Long bookingId, Long newSessionId, String reason) {
        return run("editBooking", () -> newSessionId == null ? cancelBooking(bookingId, reason) : rescheduleTraining(bookingId, newSessionId));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Booking> rescheduleTraining(Long bookingId, Long newSessionId) {
        return run("rescheduleTraining", () -> one(Booking.class, CliOperation.RESCHEDULE, "Booking", bookingId, newSessionId));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Booking> cancelBooking(Long bookingId, String reason) {
        return run("cancelBooking", () -> reason == null || reason.trim().isEmpty()
                ? one(Booking.class, CliOperation.CANCEL, "Booking", bookingId)
                : one(Booking.class, CliOperation.CANCEL, "Booking", bookingId, reason));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Payment> payForServices(CliOperation operation, List<String> arguments) {
        return run("payForServices", () -> one(Payment.class, require(operation, CliOperation.PAY_TRAINING, CliOperation.BUY_SUBSCRIPTION),
                operation == CliOperation.PAY_TRAINING ? "Payment" : "Subscription", arguments.toArray()));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Payment> payTraining(Long paymentId, Long bookingId, Long priceItemId, String method) {
        return run("payTraining", () -> one(Payment.class, CliOperation.PAY_TRAINING, "Payment", paymentId, bookingId, priceItemId, method));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Payment> buySubscription(Long subscriptionId, Long paymentId, Long clientId, Long priceItemId,
            LocalDate validFrom, LocalDate validUntil, int sessions, String method) {
        return run("buySubscription", () -> one(Payment.class, CliOperation.BUY_SUBSCRIPTION, "Subscription",
                subscriptionId, paymentId, clientId, priceItemId, validFrom, validUntil, sessions, method));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<LongIdentifiable> useAdditionalServices(CliOperation operation, List<String> arguments) {
        return run("useAdditionalServices", () -> one(LongIdentifiable.class,
                require(operation, CliOperation.RENT_HORSE, CliOperation.RENT_EQUIPMENT, CliOperation.REGISTER_COMPETITION),
                operation == CliOperation.REGISTER_COMPETITION ? "CompetitionRegistration" : "Rental",
                arguments.toArray()));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Rental> rentHorse(Long rentalId, Long clientId, Long horseId,
            LocalDateTime startAt, LocalDateTime endAt) {
        return run("rentHorse", () -> one(Rental.class, CliOperation.RENT_HORSE, "Rental", rentalId, clientId, horseId, startAt, endAt));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Rental> rentEquipment(Long rentalId, Long clientId, Long equipmentId,
            LocalDateTime startAt, LocalDateTime endAt) {
        return run("rentEquipment", () -> one(Rental.class, CliOperation.RENT_EQUIPMENT, "Rental", rentalId, clientId, equipmentId, startAt, endAt));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<CompetitionRegistration> registerForCompetition(Long registrationId, Long competitionId, Long clientId, Long horseId, String category) {
        return run("registerForCompetition", () -> one(CompetitionRegistration.class, CliOperation.REGISTER_COMPETITION, "CompetitionRegistration",
                registrationId, competitionId, clientId, horseId == null ? "-" : horseId, category));
    }

    /** {@inheritDoc} */
    @Override
    public List<LongIdentifiable> manageHorsesAndCare(String entity, CliOperation operation, Long id, Path jsonFile) {
        return run("manageHorsesAndCare", () -> manage(LongIdentifiable.class,
                requireEntity(entity, "Horse", "HorseFeedingPlan", "HorseHealthRecord", "Equipment", "Stall"), operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<Horse> manageHorses(CliOperation operation, Long id, Path jsonFile) {
        return run("manageHorses", () -> manage(Horse.class, "Horse", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<HorseFeedingPlan> manageHorseFeeding(CliOperation operation, Long id, Path jsonFile) {
        return run("manageHorseFeeding", () -> manage(HorseFeedingPlan.class, "HorseFeedingPlan", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<HorseHealthRecord> manageHorseHealth(CliOperation operation, Long id, Path jsonFile) {
        return run("manageHorseHealth", () -> manage(HorseHealthRecord.class, "HorseHealthRecord", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<Equipment> manageEquipment(CliOperation operation, Long id, Path jsonFile) {
        return run("manageEquipment", () -> manage(Equipment.class, "Equipment", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<Stall> manageStalls(CliOperation operation, Long id, Path jsonFile) {
        return run("manageStalls", () -> manage(Stall.class, "Stall", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<LongIdentifiable> managePeople(String entity, CliOperation operation, Long id, Path jsonFile) {
        return run("managePeople", () -> manage(LongIdentifiable.class,
                requireEntity(entity, "Client", "Instructor", "InsurancePolicy", "Employee", "EmployeeMeal", "ResponsiblePerson"), operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<Client> manageClients(CliOperation operation, Long id, Path jsonFile) {
        return run("manageClients", () -> manage(Client.class, "Client", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<Instructor> manageInstructors(CliOperation operation, Long id, Path jsonFile) {
        return run("manageInstructors", () -> manage(Instructor.class, "Instructor", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<InsurancePolicy> manageInsurancePolicies(CliOperation operation, Long id, Path jsonFile) {
        return run("manageInsurancePolicies", () -> manage(InsurancePolicy.class, "InsurancePolicy", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<Employee> manageEmployees(CliOperation operation, Long id, Path jsonFile) {
        return run("manageEmployees", () -> manage(Employee.class, "Employee", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<EmployeeMeal> manageEmployeeMeals(CliOperation operation, Long id, Path jsonFile) {
        return run("manageEmployeeMeals", () -> manage(EmployeeMeal.class, "EmployeeMeal", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<ResponsiblePerson> manageResponsiblePersons(CliOperation operation, Long id, Path jsonFile) {
        return run("manageResponsiblePersons", () -> manage(ResponsiblePerson.class, "ResponsiblePerson", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<LongIdentifiable> manageLessons(String entity, CliOperation operation, Long id, Path jsonFile) {
        return run("manageLessons", () -> manage(LongIdentifiable.class,
                requireEntity(entity, "TrainingSession", "Arena", "TrainingType", "ArenaSchedule", "Subscription"), operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<TrainingSession> manageTrainings(CliOperation operation, Long id, Path jsonFile) {
        return run("manageTrainings", () -> manage(TrainingSession.class, "TrainingSession", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<Arena> manageArenas(CliOperation operation, Long id, Path jsonFile) {
        return run("manageArenas", () -> manage(Arena.class, "Arena", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<TrainingType> manageTrainingTypes(CliOperation operation, Long id, Path jsonFile) {
        return run("manageTrainingTypes", () -> manage(TrainingType.class, "TrainingType", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<ArenaSchedule> manageSchedules(CliOperation operation, Long id, Path jsonFile) {
        return run("manageSchedules", () -> manage(ArenaSchedule.class, "ArenaSchedule", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<Subscription> manageSubscriptions(CliOperation operation, Long id, Path jsonFile) {
        return run("manageSubscriptions", () -> manage(Subscription.class, "Subscription", operation, id, jsonFile));
    }

    /** {@inheritDoc} */
    @Override
    public List<HistoryContent> trackChanges(String className) {
        return run("trackChanges", () -> history(repository -> className == null ? repository.getAll() : repository.getByClassName(className)));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<HistoryContent> saveChangeHistory(String className, String methodName, Map<String, Object> data) {
        return run("saveChangeHistory", () -> save(className, methodName, data, HistoryStatus.SUCCESS));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<HistoryContent> handleError(String className, String methodName, String message) {
        return run("handleError", () -> save(className, methodName, Collections.singletonMap("error", message), HistoryStatus.FAULT));
    }

    /**
     * Выполняет действие с логированием.
     *
     * @param method имя метода
     * @param action действие
     * @param <T> тип результата
     * @return результат действия
     */
    private <T> T run(String method, Supplier<T> action) {
        log.debug("{}[0]: start", method);
        try {
            T result = action.get();
            log.info("{}[1]: completed", method);
            return result;
        } catch (RuntimeException e) {
            log.error("{}[2]: failed", method, e);
            throw e;
        }
    }

    /**
     * Выполняет команду.
     *
     * @param operation операция
     * @param entity имя сущности
     * @param operands параметры операции
     * @return результат команды
     */
    private Object execute(CliOperation operation, String entity, Object... operands) {
        String[] command = Stream.concat(
                        Stream.of(provider.name(), entity,
                                operation.name().toLowerCase(Locale.ROOT).replace('_', '-')),
                        Arrays.stream(operands).map(String::valueOf))
                .toArray(String[]::new);
        try {
            return executor.execute(command);
        } catch (IOException e) {
            log.error("execute[0]: entity={} operation={} failed", entity, operation, e);
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Выполняет команду, возвращающую один объект.
     *
     * @param type тип объекта
     * @param operation операция
     * @param entity имя сущности
     * @param operands параметры операции
     * @param <T> тип объекта
     * @return объект или пустой Optional
     */
    private <T> Optional<T> one(Class<T> type, CliOperation operation, String entity, Object... operands) {
        return Optional.ofNullable(type.cast(execute(operation, entity, operands)));
    }

    /**
     * Ищет тренировки; null отключает фильтр.
     *
     * @param date дата
     * @param instructorId инструктор
     * @param horseId лошадь
     * @param clientId клиент
     * @param instructorAvailable занятость инструктора
     * @param horseAvailable занятость лошадей
     * @return подходящие тренировки
     */
    private List<TrainingSession> search(LocalDate date, Long instructorId, Long horseId, Long clientId,
                                         Boolean instructorAvailable, Boolean horseAvailable) {
        Object[] filters = Stream.of(date, instructorId, horseId, clientId,
                        availability(instructorAvailable), availability(horseAvailable))
                .map(value -> value == null ? "-" : value)
                .toArray();
        return list(TrainingSession.class, execute(CliOperation.SEARCH, "TrainingSession", filters));
    }

    /**
     * Переводит признак занятости в значение фильтра.
     *
     * @param available признак или null
     * @return available, busy или null
     */
    private String availability(Boolean available) {
        if (available == null) {
            return null;
        }
        return available ? "available" : "busy";
    }

    /**
     * Выполняет CRUD-операцию.
     *
     * @param type тип объекта
     * @param entity имя сущности
     * @param operation операция
     * @param id идентификатор или null
     * @param jsonFile файл объекта или null
     * @param <T> тип объекта
     * @return затронутые объекты
     */
    private <T> List<T> manage(Class<T> type, String entity, CliOperation operation, Long id, Path jsonFile) {
        require(operation, CliOperation.CREATE, CliOperation.READ_BY_ID, CliOperation.READ_ALL,
                CliOperation.UPDATE, CliOperation.DELETE_BY_ID);
        Object[] operands = operation == CliOperation.READ_ALL
                ? new Object[0]
                : new Object[]{Objects.requireNonNull(operation.requiresId() ? id : jsonFile,
                        "id or jsonFile is required")};
        return list(type, execute(operation, entity, operands));
    }

    /**
     * Приводит результат команды к списку.
     *
     * @param type тип элементов
     * @param result объект, список или null
     * @param <T> тип элементов
     * @return список
     */
    private <T> List<T> list(Class<T> type, Object result) {
        Stream<?> items = result instanceof List ? ((List<?>) result).stream() : Stream.of(result);
        return items.filter(Objects::nonNull).map(type::cast).collect(Collectors.toList());
    }

    /**
     * Проверяет, что операция входит в число допустимых.
     *
     * @param operation операция
     * @param allowed допустимые операции
     * @return та же операция
     * @throws IllegalArgumentException если операция недопустима
     */
    private CliOperation require(CliOperation operation, CliOperation... allowed) {
        if (!Arrays.asList(allowed).contains(operation)) {
            throw new IllegalArgumentException("Unsupported operation: " + operation);
        }
        return operation;
    }

    /**
     * Проверяет, что сущность относится к варианту использования.
     *
     * @param entity имя сущности
     * @param allowed допустимые имена
     * @return то же имя
     * @throws IllegalArgumentException если сущность недопустима
     */
    private String requireEntity(String entity, String... allowed) {
        if (!Arrays.asList(allowed).contains(entity)) {
            throw new IllegalArgumentException("Unsupported entity: " + entity);
        }
        return entity;
    }

    /**
     * Читает историю и закрывает репозиторий.
     *
     * @param query запрос
     * @return записи истории
     */
    private List<HistoryContent> history(Function<IHistoryRepository, List<HistoryContent>> query) {
        try (IHistoryRepository repository = repositories.createHistoryRepository()) {
            return query.apply(repository);
        } catch (RuntimeException e) {
            log.error("history[0]: failed", e);
            throw e;
        }
    }

    /**
     * Сохраняет запись истории.
     *
     * @param className имя класса
     * @param methodName имя метода
     * @param data снимок состояния
     * @param status результат операции
     * @return сохранённая запись
     */
    private Optional<HistoryContent> save(String className, String methodName,
                                          Map<String, Object> data, HistoryStatus status) {
        HistoryContent content = HistoryFactory.create(data, methodName, status);
        content.setClassName(className);
        try (IHistoryRepository repository = repositories.createHistoryRepository()) {
            repository.save(content);
            return Optional.of(content);
        } catch (RuntimeException e) {
            log.error("save[0]: className={} failed", className, e);
            throw e;
        }
    }
}
