package ru.sfedu.horseclub.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.api.lessons.TrainingBookingService;
import ru.sfedu.horseclub.api.lessons.TrainingResourceAvailabilityService;
import ru.sfedu.horseclub.api.lessons.TrainingSessionSearchCriteria;
import ru.sfedu.horseclub.api.lessons.TrainingSessionSearchService;
import ru.sfedu.horseclub.api.services.CompetitionRegistrationService;
import ru.sfedu.horseclub.api.services.PaymentService;
import ru.sfedu.horseclub.api.services.RentalService;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;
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
import ru.sfedu.horseclub.utils.HistoryFactory;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class CliCommandExecutor {
    private static final Logger log = LogManager.getLogger(CliCommandExecutor.class);

    private final CliCommandParser parser;
    private final CliRepositoryFactory repositories;
    private final ObjectMapper jsonMapper;
    private final Map<String, EntityCommand> entities = new HashMap<>();

    public CliCommandExecutor(CliRepositoryFactory repositories) {
        this(repositories, new CliCommandParser(), createJsonMapper());
    }

    CliCommandExecutor(CliRepositoryFactory repositories, CliCommandParser parser, ObjectMapper jsonMapper) {
        this.repositories = Objects.requireNonNull(repositories, "repository factory must not be null");
        this.parser = Objects.requireNonNull(parser, "parser must not be null");
        this.jsonMapper = Objects.requireNonNull(jsonMapper, "JSON mapper must not be null");
        registerEntities();
    }


    public Object execute(String[] arguments) throws IOException {
        return execute(arguments, null, false);
    }

    public Object execute(String[] arguments, LongIdentifiable inputEntity) throws IOException {
        Objects.requireNonNull(inputEntity, "input entity must not be null");
        return execute(arguments, inputEntity, true);
    }

    private Object execute(String[] arguments, LongIdentifiable inputEntity, boolean hasInputEntity)
            throws IOException {
        OperationContext context = new OperationContext(arguments);
        CliCommand command = null;
        try {
            command = hasInputEntity
                    ? parser.parseWithEntity(arguments, inputEntity)
                    : parser.parse(arguments);
            context.setCommand(command);
            EntityCommand handler = entities.get(normalize(command.getEntity()));
            if (handler == null) {
                context.setClassName(command.getEntity());
                throw new IllegalArgumentException("Unsupported entity: " + command.getEntity());
            }
            handler.execute(command, context);
        } catch (IOException | RuntimeException e) {
            recordHistory(context, HistoryStatus.FAULT, e);
            throw e;
        }
        recordHistory(context, HistoryStatus.SUCCESS, null);
        return context.getResult();
    }

    private <T extends LongIdentifiable> void register(Class<T> entityType) {
        entities.put(normalize(entityType.getSimpleName()),
                (command, context) -> executeTyped(command, entityType, context));
    }

    private <T extends LongIdentifiable> void executeTyped(
            CliCommand command, Class<T> entityType, OperationContext context) throws IOException {
        context.setClassName(entityType.getSimpleName());
        if (command.getOperation().isTrainingWorkflow() || command.getOperation().isServiceWorkflow()) {
            executeTrainingWorkflow(command, context);
            return;
        }
        try (ICrudRepository<T> repository = repositories.create(command.getProvider(), entityType)) {
            switch (command.getOperation()) {
                case CREATE:
                    T created = readEntity(command, entityType);
                    context.setEntityState(created);
                    repository.create(created);
                    context.setResult(created);
                    logResult(command, created);
                    return;
                case READ_BY_ID:
                    T found = repository.readById(command.getId())
                            .orElseThrow(() -> new EntityNotFoundException(
                                    entityType.getSimpleName() + " не найден: ID " + command.getId()));
                    context.setEntityState(found);
                    context.setResult(found);
                    logResult(command, found);
                    return;
                case READ_ALL:
                    java.util.List<T> all = repository.readAll();
                    context.setEntityState(all);
                    context.setResult(all);
                    logResult(command, all);
                    return;
                case UPDATE:
                    T updated = readEntity(command, entityType);
                    context.setEntityState(updated);
                    boolean wasUpdated = repository.update(updated);
                    if (!wasUpdated) {
                        throw new EntityNotFoundException(
                                entityType.getSimpleName() + " не найден: ID " + updated.getId());
                    }
                    context.setResult(updated);
                    logResult(command, updated);
                    return;
                case DELETE_BY_ID:
                    T deleted = repository.readById(command.getId())
                            .orElseThrow(() -> new EntityNotFoundException(
                                    entityType.getSimpleName() + " не найден: ID " + command.getId()));
                    context.setEntityState(deleted);
                    boolean wasDeleted = repository.deleteById(command.getId());
                    if (!wasDeleted) {
                        throw new EntityNotFoundException(
                                entityType.getSimpleName() + " не найден: ID " + command.getId());
                    }
                    context.setResult(deleted);
                    logResult(command, deleted);
                    return;
                default:
                    throw new IllegalArgumentException("Unsupported operation: " + command.getOperation());
            }
        }
    }

    private void executeTrainingWorkflow(CliCommand command, OperationContext context) throws IOException {
        java.util.List<String> arguments = command.getArguments();
        switch (command.getOperation()) {
            case SEARCH:
                context.setClassName("TrainingSession");
                TrainingSessionSearchCriteria criteria = new TrainingSessionSearchCriteria();
                criteria.setDate("-".equals(arguments.get(0)) ? null : LocalDate.parse(arguments.get(0)));
                criteria.setInstructorId(parseOptionalId(arguments.get(1)));
                criteria.setHorseId(parseOptionalId(arguments.get(2)));
                criteria.setClientId(parseOptionalId(arguments.get(3)));
                criteria.setInstructorAvailable(parseAvailabilityFilter(arguments, 4));
                criteria.setHorseAvailable(parseAvailabilityFilter(arguments, 5));
                try (ICrudRepository<TrainingSession> sessions =
                             repositories.create(command.getProvider(), TrainingSession.class);
                     ICrudRepository<Booking> bookings =
                             repositories.create(command.getProvider(), Booking.class)) {
                    java.util.List<TrainingSession> result =
                            new TrainingSessionSearchService(sessions, bookings).search(criteria);
                    context.setEntityState(result);
                    context.setResult(result);
                    logResult(command, result);
                }
                return;
            case INSTRUCTOR_AVAILABLE:
            case HORSE_AVAILABLE:
                context.setClassName("TrainingSession");
                try (ICrudRepository<TrainingSession> sessions =
                             repositories.create(command.getProvider(), TrainingSession.class)) {
                    TrainingResourceAvailabilityService availability =
                            new TrainingResourceAvailabilityService(sessions);
                    Long resourceId = Long.valueOf(arguments.get(0));
                    LocalDateTime startAt = LocalDateTime.parse(arguments.get(1));
                    LocalDateTime endAt = LocalDateTime.parse(arguments.get(2));
                    boolean available = command.getOperation() == CliOperation.INSTRUCTOR_AVAILABLE
                            ? availability.isInstructorAvailable(resourceId, startAt, endAt)
                            : availability.isHorseAvailable(resourceId, startAt, endAt);
                    context.setResult(available);
                    logResult(command, available);
                }
                return;
            case BOOK:
            case BOOK_GROUP:
                context.setClassName("Booking");
                try (ICrudRepository<Booking> bookings =
                             repositories.create(command.getProvider(), Booking.class);
                     ICrudRepository<TrainingSession> sessions =
                             repositories.create(command.getProvider(), TrainingSession.class);
                     ICrudRepository<Client> clients =
                             repositories.create(command.getProvider(), Client.class)) {
                    TrainingBookingService service = new TrainingBookingService(bookings, sessions, clients);
                    Booking result = command.getOperation() == CliOperation.BOOK_GROUP
                            ? service.bookGroup(Long.valueOf(arguments.get(0)), Long.valueOf(arguments.get(1)),
                                    Long.valueOf(arguments.get(2)))
                            : service.book(Long.valueOf(arguments.get(0)), Long.valueOf(arguments.get(1)),
                                    Long.valueOf(arguments.get(2)));
                    context.setEntityState(result);
                    context.setResult(result);
                    logResult(command, result);
                }
                return;
            case PAY_TRAINING:
                context.setClassName("Payment");
                try (ICrudRepository<Payment> payments =
                             repositories.create(command.getProvider(), Payment.class);
                     ICrudRepository<Booking> bookings =
                             repositories.create(command.getProvider(), Booking.class);
                     ICrudRepository<Subscription> subscriptions =
                             repositories.create(command.getProvider(), Subscription.class);
                     ICrudRepository<Client> clients =
                             repositories.create(command.getProvider(), Client.class);
                     ICrudRepository<PriceItem> priceItems =
                             repositories.create(command.getProvider(), PriceItem.class)) {
                    Payment result = new PaymentService(payments, bookings, subscriptions, clients, priceItems)
                            .payTraining(Long.valueOf(arguments.get(0)), Long.valueOf(arguments.get(1)),
                                    Long.valueOf(arguments.get(2)), paymentMethod(arguments.get(3)));
                    context.setEntityState(result);
                    context.setResult(result);
                    logResult(command, result);
                }
                return;
            case BUY_SUBSCRIPTION:
                context.setClassName("Subscription");
                try (ICrudRepository<Payment> payments =
                             repositories.create(command.getProvider(), Payment.class);
                     ICrudRepository<Booking> bookings =
                             repositories.create(command.getProvider(), Booking.class);
                     ICrudRepository<Subscription> subscriptions =
                             repositories.create(command.getProvider(), Subscription.class);
                     ICrudRepository<Client> clients =
                             repositories.create(command.getProvider(), Client.class);
                     ICrudRepository<PriceItem> priceItems =
                             repositories.create(command.getProvider(), PriceItem.class)) {
                    Payment result = new PaymentService(payments, bookings, subscriptions, clients, priceItems)
                            .buySubscription(Long.valueOf(arguments.get(0)), Long.valueOf(arguments.get(1)),
                                    Long.valueOf(arguments.get(2)), Long.valueOf(arguments.get(3)),
                                    LocalDate.parse(arguments.get(4)), LocalDate.parse(arguments.get(5)),
                                    Integer.valueOf(arguments.get(6)), paymentMethod(arguments.get(7)));
                    context.setEntityState(result.getSubscription());
                    context.setResult(result);
                    logResult(command, result);
                }
                return;
            case RENT_HORSE:
            case RENT_EQUIPMENT:
                context.setClassName("Rental");
                try (ICrudRepository<Rental> rentals =
                             repositories.create(command.getProvider(), Rental.class);
                     ICrudRepository<Client> clients =
                             repositories.create(command.getProvider(), Client.class);
                     ICrudRepository<Horse> horses =
                             repositories.create(command.getProvider(), Horse.class);
                     ICrudRepository<Equipment> equipment =
                             repositories.create(command.getProvider(), Equipment.class)) {
                    RentalService service = new RentalService(rentals, clients, horses, equipment);
                    Rental result = command.getOperation() == CliOperation.RENT_HORSE
                            ? service.rentHorse(Long.valueOf(arguments.get(0)), Long.valueOf(arguments.get(1)),
                                    Long.valueOf(arguments.get(2)), LocalDateTime.parse(arguments.get(3)),
                                    LocalDateTime.parse(arguments.get(4)))
                            : service.rentEquipment(Long.valueOf(arguments.get(0)), Long.valueOf(arguments.get(1)),
                                    Long.valueOf(arguments.get(2)), LocalDateTime.parse(arguments.get(3)),
                                    LocalDateTime.parse(arguments.get(4)));
                    context.setEntityState(result);
                    context.setResult(result);
                    logResult(command, result);
                }
                return;
            case REGISTER_COMPETITION:
                context.setClassName("CompetitionRegistration");
                try (ICrudRepository<CompetitionRegistration> registrations =
                             repositories.create(command.getProvider(), CompetitionRegistration.class);
                     ICrudRepository<Competition> competitions =
                             repositories.create(command.getProvider(), Competition.class);
                     ICrudRepository<Client> clients =
                             repositories.create(command.getProvider(), Client.class);
                     ICrudRepository<Horse> horses =
                             repositories.create(command.getProvider(), Horse.class)) {
                    CompetitionRegistration result = new CompetitionRegistrationService(
                            registrations, competitions, clients, horses)
                            .register(Long.valueOf(arguments.get(0)), Long.valueOf(arguments.get(1)),
                                    Long.valueOf(arguments.get(2)), parseOptionalId(arguments.get(3)),
                                    arguments.get(4));
                    context.setEntityState(result);
                    context.setResult(result);
                    logResult(command, result);
                }
                return;
            case RESCHEDULE:
                context.setClassName("Booking");
                try (ICrudRepository<Booking> bookings =
                             repositories.create(command.getProvider(), Booking.class);
                     ICrudRepository<TrainingSession> sessions =
                             repositories.create(command.getProvider(), TrainingSession.class);
                     ICrudRepository<Client> clients =
                             repositories.create(command.getProvider(), Client.class)) {
                    Booking result = new TrainingBookingService(bookings, sessions, clients)
                            .reschedule(Long.valueOf(arguments.get(0)), Long.valueOf(arguments.get(1)));
                    context.setEntityState(result);
                    context.setResult(result);
                    logResult(command, result);
                }
                return;
            case CANCEL:
                context.setClassName("Booking");
                try (ICrudRepository<Booking> bookings =
                             repositories.create(command.getProvider(), Booking.class);
                     ICrudRepository<TrainingSession> sessions =
                             repositories.create(command.getProvider(), TrainingSession.class);
                     ICrudRepository<Client> clients =
                             repositories.create(command.getProvider(), Client.class)) {
                    String reason = arguments.size() == 1 ? null : arguments.get(1);
                    Booking result = new TrainingBookingService(bookings, sessions, clients)
                            .cancel(Long.valueOf(arguments.get(0)), reason);
                    context.setEntityState(result);
                    context.setResult(result);
                    logResult(command, result);
                }
                return;
            default:
                throw new IllegalArgumentException("Unsupported training operation: " + command.getOperation());
        }
    }

    private Long parseOptionalId(String value) {
        return "-".equals(value) ? null : Long.valueOf(value);
    }

    private Boolean parseAvailabilityFilter(java.util.List<String> arguments, int index) {
        if (arguments.size() <= index || "-".equals(arguments.get(index))) {
            return null;
        }
        return "available".equalsIgnoreCase(arguments.get(index));
    }

    private PaymentMethod paymentMethod(String value) {
        return PaymentMethod.valueOf(value.toUpperCase(Locale.ROOT));
    }

    private <T extends LongIdentifiable> T readEntity(CliCommand command, Class<T> entityType) throws IOException {
        T entity;
        if (command.getInputEntity() != null) {
            if (!entityType.isInstance(command.getInputEntity())) {
                throw new IllegalArgumentException("Input entity must be " + entityType.getSimpleName());
            }
            entity = entityType.cast(command.getInputEntity());
        } else {
            entity = jsonMapper.readValue(command.getJsonFile().toFile(), entityType);
        }
        if (entity.getId() == null) {
            throw new IllegalArgumentException("Entity id must not be null");
        }
        return entity;
    }

    private void logResult(CliCommand command, Object result) throws IOException {
        log.info("execute[0]: provider={} entity={} operation={} result={}",
                command.getProvider(), command.getEntity(), command.getOperation(),
                jsonMapper.writeValueAsString(result));
    }

    private void recordHistory(OperationContext context, HistoryStatus status, Exception operationFailure) {
        try {
            Map<String, Object> snapshot = new LinkedHashMap<>();
            CliCommand command = context.getCommand();
            if (command == null) {
                snapshot.put("arguments", context.getRawArguments());
            } else {
                snapshot.put("provider", repositories instanceof CompositeRepositoryFactory
                        ? "COMPOSITE" : command.getProvider().name());
                snapshot.put("entity", command.getEntity());
                snapshot.put("operation", command.getOperation().name());
                snapshot.put("id", command.getId());
                snapshot.put("jsonFile", command.getJsonFile() == null
                        ? null : command.getJsonFile().toString());
                snapshot.put("arguments", command.getArguments());
                if (command.getInputEntity() != null) {
                    snapshot.put("inputEntity", toHistoryValue(command.getInputEntity()));
                }
            }
            if (context.getEntityState() != null) {
                snapshot.put("entityState", toHistoryValue(context.getEntityState()));
            }
            snapshot.put("result", context.getResult());
            if (operationFailure != null) {
                Map<String, String> error = new LinkedHashMap<>();
                error.put("type", operationFailure.getClass().getName());
                error.put("message", operationFailure.getMessage());
                snapshot.put("error", error);
            }

            String methodName = command == null ? "execute" : methodName(command.getOperation());
            HistoryContent content = HistoryFactory.create(snapshot, methodName, status);
            content.setClassName(context.getClassName() == null ? "CLI" : context.getClassName());
            try (IHistoryRepository history = repositories.createHistoryRepository()) {
                history.save(content);
            }
            log.debug("recordHistory[1]: entity={} method={} status={}",
                    content.getClassName(), content.getMethodName(), content.getStatus());
        } catch (RuntimeException historyFailure) {
            log.warn("Не удалось сохранить историю команды; результат основной операции сохранён.");
            log.debug("recordHistory[2]: cannot save CLI history", historyFailure);
            if (operationFailure != null) {
                operationFailure.addSuppressed(historyFailure);
            }
        }
    }

    private Object toHistoryValue(Object value) {
        return jsonMapper.convertValue(jsonMapper.valueToTree(value), Object.class);
    }

    private String methodName(CliOperation operation) {
        switch (operation) {
            case CREATE:
                return "create";
            case READ_BY_ID:
                return "readById";
            case READ_ALL:
                return "readAll";
            case UPDATE:
                return "update";
            case DELETE_BY_ID:
                return "deleteById";
            case SEARCH:
                return "search";
            case INSTRUCTOR_AVAILABLE:
                return "isInstructorAvailable";
            case HORSE_AVAILABLE:
                return "isHorseAvailable";
            case BOOK:
                return "book";
            case BOOK_GROUP:
                return "bookGroup";
            case RESCHEDULE:
                return "reschedule";
            case CANCEL:
                return "cancel";
            case PAY_TRAINING:
                return "payTraining";
            case BUY_SUBSCRIPTION:
                return "buySubscription";
            case RENT_HORSE:
                return "rentHorse";
            case RENT_EQUIPMENT:
                return "rentEquipment";
            case REGISTER_COMPETITION:
                return "registerCompetition";
            default:
                throw new IllegalArgumentException("Unsupported operation: " + operation);
        }
    }

    private void registerEntities() {
        register(Person.class);
        register(Client.class);
        register(Employee.class);
        register(Instructor.class);
        register(ResponsiblePerson.class);
        register(InsurancePolicy.class);
        register(EmployeeMeal.class);
        register(Horse.class);
        register(HorseFeedingPlan.class);
        register(HorseHealthRecord.class);
        register(Stall.class);
        register(Equipment.class);
        register(Arena.class);
        register(ArenaSchedule.class);
        register(TrainingType.class);
        register(TrainingSession.class);
        register(Subscription.class);
        register(Booking.class);
        register(Competition.class);
        register(CompetitionRegistration.class);
        register(Payment.class);
        register(PriceItem.class);
        register(Rental.class);
    }

    private String normalize(String value) {
        return value.replace("-", "").replace("_", "").toLowerCase(Locale.ROOT);
    }

    private static ObjectMapper createJsonMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @FunctionalInterface
    private interface EntityCommand {
        void execute(CliCommand command, OperationContext context) throws IOException;
    }

    private static class OperationContext {
        private final String rawArguments;
        private CliCommand command;
        private String className;
        private Object entityState;
        private Object result;

        private OperationContext(String[] arguments) {
            rawArguments = Arrays.toString(arguments);
        }

        private CliCommand getCommand() {
            return command;
        }

        private void setCommand(CliCommand command) {
            this.command = command;
        }

        private String getClassName() {
            return className;
        }

        private void setClassName(String className) {
            this.className = className;
        }

        private Object getEntityState() {
            return entityState;
        }

        private void setEntityState(Object entityState) {
            this.entityState = entityState;
        }

        private Object getResult() {
            return result;
        }

        private void setResult(Object result) {
            this.result = result;
        }

        private String getRawArguments() {
            return rawArguments;
        }

    }

    private static final class EntityNotFoundException extends IllegalArgumentException {
        private EntityNotFoundException(String message) {
            super(message);
        }
    }
}
