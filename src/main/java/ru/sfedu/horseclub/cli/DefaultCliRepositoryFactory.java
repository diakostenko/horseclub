package ru.sfedu.horseclub.cli;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.HistoryRepositoryMongo;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.api.MongoCrudRepository;
import ru.sfedu.horseclub.api.file.CsvCrudRepository;
import ru.sfedu.horseclub.api.file.XmlCrudRepository;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.api.jdbc.JdbcLink;
import ru.sfedu.horseclub.api.jdbc.mapper.horses.HorseFeedingPlanJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.horses.HorseHealthRecordJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.horses.HorseJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.horses.StallJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.ArenaJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.ArenaScheduleJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.BookingJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.SubscriptionJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.TrainingSessionJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.TrainingTypeJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.ClientJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.EmployeeJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.EmployeeMealJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.InstructorJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.InsurancePolicyJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.PersonJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.ResponsiblePersonJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.CompetitionJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.CompetitionRegistrationJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.PaymentJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.PriceItemJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.RentalJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.tack.EquipmentJdbcMapper;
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

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class DefaultCliRepositoryFactory implements CliRepositoryFactory {
    private static final Logger log = LogManager.getLogger(DefaultCliRepositoryFactory.class);

    private final Function<String, String> configuration;
    private final Map<Class<?>, IJdbcEntityMapper<?>> jdbcMappers = new LinkedHashMap<>();
    private boolean jdbcSchemaInitialized;

    public DefaultCliRepositoryFactory(Function<String, String> configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration must not be null");
        registerJdbcMappers();
    }

    @Override
    public <T extends LongIdentifiable> ICrudRepository<T> create(CliProvider provider, Class<T> entityType) {
        Objects.requireNonNull(provider, "provider must not be null");
        Objects.requireNonNull(entityType, "entityType must not be null");
        switch (provider) {
            case JDBC:
                IJdbcEntityMapper<T> mapper = mapperFor(entityType);
                ensureJdbcSchema();
                return new JdbcCrudRepository<>(dbConnectionProvider(), mapper);
            case MONGO:
                String collection = toSnakeCase(entityType.getSimpleName());
                log.info("create[0]: MongoDB {}/{}", configuration.apply(Constants.MONGO_DB_NAME), collection);
                return new MongoCrudRepository<>(
                        configuration.apply(Constants.MONGO_URI),
                        configuration.apply(Constants.MONGO_DB_NAME),
                        collection,
                        entityType);
            case CSV:
                return createCsv(entityType);
            case XML:
                return createXml(entityType);
            default:
                throw new IllegalArgumentException("Unsupported provider: " + provider);
        }
    }

    @Override
    public IHistoryRepository createHistoryRepository() {
        return new HistoryRepositoryMongo(
                configuration.apply(Constants.MONGO_URI),
                configuration.apply(Constants.MONGO_DB_NAME),
                configuration.apply(Constants.MONGO_HISTORY_COLLECTION));
    }

    private <T extends LongIdentifiable> ICrudRepository<T> createCsv(Class<T> entityType) {
        Path directory = Paths.get(configuration.apply(Constants.WORK_DIR));
        Path file = directory.resolve(entityType.getSimpleName() + ".csv").toAbsolutePath().normalize();
        log.info("create[1]: CSV file {}", file);
        return new CsvCrudRepository<>(directory, entityType);
    }

    private <T extends LongIdentifiable> ICrudRepository<T> createXml(Class<T> entityType) {
        Path directory = Paths.get(configuration.apply(Constants.WORK_DIR));
        Path file = directory.resolve(entityType.getSimpleName() + ".xml").toAbsolutePath().normalize();
        log.info("create[2]: XML file {}", file);
        return new XmlCrudRepository<>(directory, entityType);
    }

    private synchronized void ensureJdbcSchema() {
        if (jdbcSchemaInitialized) {
            return;
        }

        DbConnectionProvider provider = dbConnectionProvider();
        List<IJdbcEntityMapper<?>> pending = new ArrayList<>(jdbcMappers.values());
        Set<String> createdTables = new HashSet<>();
        while (!pending.isEmpty()) {
            boolean progress = false;
            Iterator<IJdbcEntityMapper<?>> iterator = pending.iterator();
            while (iterator.hasNext()) {
                IJdbcEntityMapper<?> mapper = iterator.next();
                if (createdTables.containsAll(referencedTables(mapper))) {
                    new JdbcCrudRepository<>(provider, mapper).close();
                    createdTables.add(mapper.getTableName());
                    iterator.remove();
                    progress = true;
                }
            }
            if (!progress) {
                throw new IllegalStateException("Cannot order JDBC tables for foreign-key creation: "
                        + pending.stream().map(IJdbcEntityMapper::getTableName).collect(Collectors.joining(", ")));
            }
        }
        jdbcSchemaInitialized = true;
        log.info("ensureJdbcSchema[3]: initialized {} tables", createdTables.size());
    }

    private List<String> referencedTables(IJdbcEntityMapper<?> mapper) {
        List<String> references = new ArrayList<>(mapper.getForeignKeys().values());
        for (JdbcLink<?> link : mapper.getLinks()) {
            references.add(link.getTargetTable());
        }
        return references;
    }

    private DbConnectionProvider dbConnectionProvider() {
        return DbConnectionProvider.fromConfiguration(configuration);
    }

    @SuppressWarnings("unchecked")
    private <T extends LongIdentifiable> IJdbcEntityMapper<T> mapperFor(Class<T> entityType) {
        IJdbcEntityMapper<?> mapper = jdbcMappers.get(entityType);
        if (mapper == null) {
            throw new IllegalArgumentException("No JDBC mapper for " + entityType.getSimpleName());
        }
        return (IJdbcEntityMapper<T>) mapper;
    }

    private void registerJdbcMappers() {
        register(Person.class, new PersonJdbcMapper());
        register(Client.class, new ClientJdbcMapper());
        register(Employee.class, new EmployeeJdbcMapper());
        register(Instructor.class, new InstructorJdbcMapper());
        register(ResponsiblePerson.class, new ResponsiblePersonJdbcMapper());
        register(InsurancePolicy.class, new InsurancePolicyJdbcMapper());
        register(EmployeeMeal.class, new EmployeeMealJdbcMapper());
        register(Stall.class, new StallJdbcMapper());
        register(Horse.class, new HorseJdbcMapper());
        register(HorseFeedingPlan.class, new HorseFeedingPlanJdbcMapper());
        register(HorseHealthRecord.class, new HorseHealthRecordJdbcMapper());
        register(Equipment.class, new EquipmentJdbcMapper());
        register(Arena.class, new ArenaJdbcMapper());
        register(ArenaSchedule.class, new ArenaScheduleJdbcMapper());
        register(TrainingType.class, new TrainingTypeJdbcMapper());
        register(TrainingSession.class, new TrainingSessionJdbcMapper());
        register(Subscription.class, new SubscriptionJdbcMapper());
        register(Booking.class, new BookingJdbcMapper());
        register(Competition.class, new CompetitionJdbcMapper());
        register(CompetitionRegistration.class, new CompetitionRegistrationJdbcMapper());
        register(Rental.class, new RentalJdbcMapper());
        register(Payment.class, new PaymentJdbcMapper());
        register(PriceItem.class, new PriceItemJdbcMapper());
    }

    private <T extends LongIdentifiable> void register(Class<T> entityType, IJdbcEntityMapper<T> mapper) {
        jdbcMappers.put(entityType, mapper);
    }

    private String toSnakeCase(String value) {
        return value.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
    }
}
