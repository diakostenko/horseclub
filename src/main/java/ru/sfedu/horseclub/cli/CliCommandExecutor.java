package ru.sfedu.horseclub.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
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
import ru.sfedu.horseclub.model.services.PriceItem;
import ru.sfedu.horseclub.model.services.Rental;
import ru.sfedu.horseclub.model.tack.Equipment;

import java.io.IOException;
import java.util.HashMap;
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

    /**
     * Executes a single CRUD command and closes its repository.
     *
     * @param arguments CLI arguments in provider/entity/operation order
     * @throws IOException when JSON input cannot be read or a result cannot be serialized
     */
    public void execute(String[] arguments) throws IOException {
        CliCommand command = parser.parse(arguments);
        EntityCommand handler = entities.get(normalize(command.getEntity()));
        if (handler == null) {
            throw new IllegalArgumentException("Unsupported entity: " + command.getEntity());
        }
        handler.execute(command);
    }

    private <T extends LongIdentifiable> void register(Class<T> entityType) {
        entities.put(normalize(entityType.getSimpleName()), command -> executeTyped(command, entityType));
    }

    private <T extends LongIdentifiable> void executeTyped(CliCommand command, Class<T> entityType)
            throws IOException {
        try (ICrudRepository<T> repository = repositories.create(command.getProvider(), entityType)) {
            switch (command.getOperation()) {
                case CREATE:
                    T created = readEntity(command, entityType);
                    repository.create(created);
                    logResult(command, created);
                    return;
                case READ_BY_ID:
                    Optional<T> found = repository.readById(command.getId());
                    logResult(command, found.orElse(null));
                    return;
                case READ_ALL:
                    logResult(command, repository.readAll());
                    return;
                case UPDATE:
                    T updated = readEntity(command, entityType);
                    logResult(command, repository.update(updated));
                    return;
                case DELETE_BY_ID:
                    logResult(command, repository.deleteById(command.getId()));
                    return;
                default:
                    throw new IllegalArgumentException("Unsupported operation: " + command.getOperation());
            }
        }
    }

    private <T extends LongIdentifiable> T readEntity(CliCommand command, Class<T> entityType) throws IOException {
        T entity = jsonMapper.readValue(command.getJsonFile().toFile(), entityType);
        if (entity.getId() == null) {
            throw new IllegalArgumentException("JSON entity id must not be null");
        }
        return entity;
    }

    private void logResult(CliCommand command, Object result) throws IOException {
        log.info("execute[0]: provider={} entity={} operation={} result={}",
                command.getProvider(), command.getEntity(), command.getOperation(),
                jsonMapper.writeValueAsString(result));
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
        void execute(CliCommand command) throws IOException;
    }
}
