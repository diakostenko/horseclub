package ru.sfedu.horseclub.api;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.horses.FlooringType;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;
import ru.sfedu.horseclub.model.horses.HorseSex;
import ru.sfedu.horseclub.model.horses.HorseTrainingLevel;
import ru.sfedu.horseclub.model.horses.HorseWorkStatus;
import ru.sfedu.horseclub.model.horses.Stall;
import ru.sfedu.horseclub.model.horses.VentilationType;
import ru.sfedu.horseclub.model.lessons.ArenaSchedule;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.ClientStatus;
import ru.sfedu.horseclub.model.people.Person;
import ru.sfedu.horseclub.model.services.PriceCategory;
import ru.sfedu.horseclub.model.services.PriceItem;
import ru.sfedu.horseclub.utils.ConfigurationUtilProperties;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class MongoCrudRepositoryTest {
    private static final String TEST_CONFIG = "src/test/resources/test-environment.properties";

    private String uri;
    private String db;
    private String collection;
    private MongoCrudRepository<Person> repository;

    @Before
    public void setUp() throws IOException {
        System.setProperty(Constants.CONFIG_PROPERTIES_PATH, TEST_CONFIG);
        ConfigurationUtilProperties config = new ConfigurationUtilProperties();
        uri = config.getConfigurationEntry(Constants.MONGO_URI);
        db = config.getConfigurationEntry(Constants.MONGO_DB_NAME);
        collection = "crud_test";

        try (MongoClient client = MongoClients.create(uri)) {
            client.getDatabase(db).getCollection(collection).drop();
        }
        repository = new MongoCrudRepository<>(uri, db, collection, Person.class);
    }

    @After
    public void tearDown() {
        if (repository != null) {
            repository.close();
        }
        try (MongoClient client = MongoClients.create(uri)) {
            client.getDatabase(db).getCollection(collection).drop();
        }
        System.clearProperty(Constants.CONFIG_PROPERTIES_PATH);
    }

    private Person person(long id, String firstName) {
        Person person = new Person();
        person.setId(id);
        person.setFirstName(firstName);
        return person;
    }

    @Test
    public void createStoresEntity() {
        repository.create(person(1L, "Alex"));
        assertEquals("Alex", repository.readById(1L).orElseThrow().getFirstName());
    }

    @Test(expected = NullPointerException.class)
    public void createRejectsNull() {
        repository.create(null);
    }

    @Test
    public void readByIdReturnsStoredEntity() {
        repository.create(person(2L, "Sam"));
        assertEquals("Sam", repository.readById(2L).orElseThrow().getFirstName());
    }

    @Test
    public void readByIdReturnsEmptyForUnknownId() {
        assertFalse(repository.readById(999L).isPresent());
    }

    @Test
    public void readAllReturnsStoredEntities() {
        repository.create(person(3L, "Alex"));
        repository.create(person(4L, "Sam"));
        assertEquals(2, repository.readAll().size());
    }

    @Test
    public void readAllReturnsEmptyWhenCollectionIsEmpty() {
        assertTrue(repository.readAll().isEmpty());
    }

    @Test
    public void updateReplacesStoredEntity() {
        repository.create(person(5L, "Alex"));
        assertTrue(repository.update(person(5L, "Sam")));
        assertEquals("Sam", repository.readById(5L).orElseThrow().getFirstName());
    }

    @Test
    public void updateReturnsFalseForUnknownEntity() {
        assertFalse(repository.update(person(6L, "Sam")));
    }

    @Test(expected = NullPointerException.class)
    public void updateRejectsEntityWithoutId() {
        repository.update(personWithoutId());
    }

    private Person personWithoutId() {
        Person person = new Person();
        person.setFirstName("No ID");
        return person;
    }

    @Test
    public void deleteRemovesStoredEntity() {
        repository.create(person(7L, "Alex"));
        assertTrue(repository.deleteById(7L));
        assertFalse(repository.readById(7L).isPresent());
    }

    @Test
    public void deleteReturnsFalseForUnknownId() {
        assertFalse(repository.deleteById(999L));
    }

    @Test
    public void repositoryPersistsScheduleTimeFields() {
        String scheduleCollection = "crud_schedule_test";
        try (MongoClient client = MongoClients.create(uri)) {
            client.getDatabase(db).getCollection(scheduleCollection).drop();
            try (MongoCrudRepository<ArenaSchedule> scheduleRepository =
                         new MongoCrudRepository<>(uri, db, scheduleCollection, ArenaSchedule.class)) {
                ArenaSchedule schedule = new ArenaSchedule();
                schedule.setId(1L);
                schedule.setDayOfWeek(DayOfWeek.MONDAY);
                schedule.setStartTime(LocalTime.of(8, 15));
                schedule.setEndTime(LocalTime.of(9, 45));
                scheduleRepository.create(schedule);

                ArenaSchedule stored = scheduleRepository.readById(1L).orElseThrow();
                assertEquals(DayOfWeek.MONDAY, stored.getDayOfWeek());
                assertEquals(LocalTime.of(8, 15), stored.getStartTime());
                assertEquals(LocalTime.of(9, 45), stored.getEndTime());
            }
            client.getDatabase(db).getCollection(scheduleCollection).drop();
        }
    }

    @Test
    public void repositoryPersistsDecimalFields() {
        String priceCollection = "crud_price_test";
        try (MongoClient client = MongoClients.create(uri)) {
            client.getDatabase(db).getCollection(priceCollection).drop();
            try (MongoCrudRepository<PriceItem> priceRepository =
                         new MongoCrudRepository<>(uri, db, priceCollection, PriceItem.class)) {
                PriceItem priceItem = new PriceItem();
                priceItem.setId(1L);
                priceItem.setName("Group lesson");
                priceItem.setCategory(PriceCategory.TRAINING_SESSION);
                priceItem.setUnitPrice(new BigDecimal("125.50"));
                priceRepository.create(priceItem);

                PriceItem stored = priceRepository.readById(1L).orElseThrow();
                assertEquals(new BigDecimal("125.50"), stored.getUnitPrice());
                assertEquals(PriceCategory.TRAINING_SESSION, stored.getCategory());
            }
            client.getDatabase(db).getCollection(priceCollection).drop();
        }
    }

    @Test
    public void repositoryPersistsEntityAssociationsAndCollections() {
        String horseCollection = "crud_horse_test";
        try (MongoClient client = MongoClients.create(uri)) {
            client.getDatabase(db).getCollection(horseCollection).drop();
            try (MongoCrudRepository<Horse> horseRepository =
                         new MongoCrudRepository<>(uri, db, horseCollection, Horse.class)) {
                HorseFeedingPlan plan = new HorseFeedingPlan();
                plan.setId(11L);
                plan.setValidFrom(LocalDate.of(2026, 1, 1));
                plan.setFeedingTimes(Collections.singletonList(LocalTime.of(8, 30)));
                plan.setIngredientAmountsGrams(Collections.singletonMap("oats", 500.0));

                Stall stall = new Stall();
                stall.setId(12L);
                stall.setStallNumber("A-1");
                stall.setVentilationType(VentilationType.NATURAL);
                stall.setFlooringType(FlooringType.RUBBER);

                Horse horse = new Horse();
                horse.setId(13L);
                horse.setRegisteredName("Comet");
                horse.setBirthDate(LocalDate.of(2018, 4, 3));
                horse.setSex(HorseSex.GELDING);
                horse.setTrainingLevel(HorseTrainingLevel.BASIC);
                horse.setWorkStatus(HorseWorkStatus.IN_SERVICE);
                horse.setFeedingPlans(Collections.singletonList(plan));
                horse.setCurrentStall(stall);
                horseRepository.create(horse);

                Horse stored = horseRepository.readById(13L).orElseThrow();
                assertEquals("Comet", stored.getRegisteredName());
                assertEquals(HorseSex.GELDING, stored.getSex());
                assertEquals(LocalTime.of(8, 30), stored.getFeedingPlans().get(0).getFeedingTimes().get(0));
                assertEquals(Double.valueOf(500.0), stored.getFeedingPlans().get(0)
                        .getIngredientAmountsGrams().get("oats"));
                assertEquals("A-1", stored.getCurrentStall().getStallNumber());
            }
            client.getDatabase(db).getCollection(horseCollection).drop();
        }
    }

    @Test
    public void repositoryPersistsInheritedPersonFields() {
        String clientCollection = "crud_client_test";
        try (MongoClient client = MongoClients.create(uri)) {
            client.getDatabase(db).getCollection(clientCollection).drop();
            try (MongoCrudRepository<Client> clientRepository =
                         new MongoCrudRepository<>(uri, db, clientCollection, Client.class)) {
                Client horseClubClient = new Client();
                horseClubClient.setId(21L);
                horseClubClient.setStatus(ClientStatus.ACTIVE);
                Person person = new Person();
                person.setId(22L);
                person.setFirstName("Alex");
                person.setLastName("Smith");
                horseClubClient.setPerson(person);
                clientRepository.create(horseClubClient);

                Client stored = clientRepository.readById(21L).orElseThrow();
                assertEquals("Alex", stored.getPerson().getFirstName());
                assertEquals("Smith", stored.getPerson().getLastName());
                assertEquals(ClientStatus.ACTIVE, stored.getStatus());
            }
            client.getDatabase(db).getCollection(clientCollection).drop();
        }
    }

    @Test(expected = RepositoryException.class)
    public void createRejectsDuplicateId() {
        repository.create(person(8L, "Alex"));
        repository.create(person(8L, "Sam"));
    }

    @Test(expected = RepositoryException.class)
    public void createFailsWhenDatabaseUnavailable() {
        try (MongoCrudRepository<Person> unavailable = unavailableRepository()) {
            unavailable.create(person(9L, "Alex"));
        }
    }

    @Test(expected = RepositoryException.class)
    public void readByIdFailsWhenDatabaseUnavailable() {
        try (MongoCrudRepository<Person> unavailable = unavailableRepository()) {
            unavailable.readById(9L);
        }
    }

    @Test(expected = RepositoryException.class)
    public void readAllFailsWhenDatabaseUnavailable() {
        try (MongoCrudRepository<Person> unavailable = unavailableRepository()) {
            unavailable.readAll();
        }
    }

    @Test(expected = RepositoryException.class)
    public void updateFailsWhenDatabaseUnavailable() {
        try (MongoCrudRepository<Person> unavailable = unavailableRepository()) {
            unavailable.update(person(9L, "Alex"));
        }
    }

    @Test(expected = RepositoryException.class)
    public void deleteFailsWhenDatabaseUnavailable() {
        try (MongoCrudRepository<Person> unavailable = unavailableRepository()) {
            unavailable.deleteById(9L);
        }
    }

    private MongoCrudRepository<Person> unavailableRepository() {
        return new MongoCrudRepository<>(
                "mongodb://localhost:1/?serverSelectionTimeoutMS=500", db, collection, Person.class);
    }

    @Test(expected = IllegalArgumentException.class)
    public void constructorRejectsInvalidUri() {
        try (MongoCrudRepository<Person> ignored =
                     new MongoCrudRepository<>("not-a-uri", db, collection, Person.class)) {
            fail("Expected IllegalArgumentException");
        }
    }

    @Test(expected = IllegalStateException.class)
    public void closedRepositoryRejectsRead() {
        repository.close();
        repository.readAll();
    }
}
