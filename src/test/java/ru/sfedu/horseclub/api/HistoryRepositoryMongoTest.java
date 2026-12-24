package ru.sfedu.horseclub.api;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.Constants;
import ru.sfedu.horseclub.TestBase;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;
import ru.sfedu.horseclub.utils.ConfigurationUtilProperties;
import ru.sfedu.horseclub.utils.HistoryFactory;
import ru.sfedu.horseclub.utils.JsonConverter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class HistoryRepositoryMongoTest extends TestBase {

    private static final String TEST_CONFIG = "src/test/resources/test-environment.properties";

    private String uri;
    private String db;
    private String collection;
    private IHistoryRepository repo;

    @Before
    public void init() throws IOException {
        System.setProperty(Constants.CONFIG_PROPERTIES_PATH, TEST_CONFIG);
        ConfigurationUtilProperties config = new ConfigurationUtilProperties();
        uri = config.getConfigurationEntry(Constants.MONGO_URI);
        db = config.getConfigurationEntry(Constants.MONGO_DB_NAME);
        collection = config.getConfigurationEntry(Constants.MONGO_HISTORY_COLLECTION);

        try (MongoClient client = MongoClients.create(uri)) {
            client.getDatabase(db).getCollection(collection).drop();
        }

        repo = new HistoryRepositoryMongo(uri, db, collection);
    }

    @After
    public void clear() throws Exception {
        if (repo != null) {
            repo.close();
        }
        System.clearProperty(Constants.CONFIG_PROPERTIES_PATH);
    }

    private HistoryContent history(String method) {
        return HistoryFactory.create(createTestBean(), method, HistoryStatus.SUCCESS);
    }

    private String beanClass() {
        return createTestBean().getClass().getSimpleName();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testCreateRepositoryInvalidUri() {
        new HistoryRepositoryMongo("not-a-uri", db, collection);
    }

    @Test
    public void testSave() {
        HistoryContent h = history("saveHorse");
        repo.save(h);

        Optional<HistoryContent> found = repo.getById(h.getId());
        assertTrue(found.isPresent());
        assertEquals(beanClass(), found.get().getClassName());
        assertEquals("saveHorse", found.get().getMethodName());
        assertEquals(Constants.DEFAULT_ACTOR, found.get().getActor());
        assertEquals(HistoryStatus.SUCCESS, found.get().getStatus());
        assertEquals(JsonConverter.objectToMap(createTestBean()), found.get().getObject());
    }

    @Test(expected = NullPointerException.class)
    public void testSaveNull() {
        repo.save(null);
    }

    @Test(expected = RepositoryException.class)
    public void testSaveDuplicateId() {
        HistoryContent h = history("saveHorse");
        repo.save(h);
        repo.save(h);
    }

    @Test(expected = RepositoryException.class)
    public void testSaveDatabaseUnavailable() {
        new HistoryRepositoryMongo("mongodb://localhost:1/?serverSelectionTimeoutMS=500", db, collection)
                .save(history("saveHorse"));
    }

    @Test
    public void testReadOperationsFailWhenDatabaseUnavailable() {
        try (IHistoryRepository unavailable = unavailableRepository()) {
            assertThrows(RepositoryException.class, () -> unavailable.getById(UUID.randomUUID()));
            assertThrows(RepositoryException.class, unavailable::getAll);
            assertThrows(RepositoryException.class, () -> unavailable.getByClassName(beanClass()));
            assertThrows(RepositoryException.class, () -> unavailable.getByMethodName("saveHorse"));
        }
    }

    @Test
    public void testUpdateAndDeleteOperationsFailWhenDatabaseUnavailable() {
        HistoryContent content = history("saveHorse");
        try (IHistoryRepository unavailable = unavailableRepository()) {
            assertThrows(RepositoryException.class, () -> unavailable.update(content));
            assertThrows(RepositoryException.class, () -> unavailable.deleteById(content.getId()));
            assertThrows(RepositoryException.class, () -> unavailable.delete(content));
        }
    }

    @Test
    public void testGetById() {
        HistoryContent h = history("getHorse");
        repo.save(h);
        assertEquals(h.getId(), repo.getById(h.getId()).orElseThrow().getId());
    }

    @Test
    public void testGetByIdUnknown() {
        assertFalse(repo.getById(UUID.randomUUID()).isPresent());
    }

    @Test(expected = NullPointerException.class)
    public void testGetByIdNull() {
        repo.getById(null);
    }

    @Test
    public void testGetByClassName() {
        repo.save(history("saveHorse"));
        repo.save(history("updateHorse"));
        assertEquals(2, repo.getByClassName(beanClass()).size());
    }

    @Test
    public void testGetByClassNameUnknown() {
        repo.save(history("saveHorse"));
        assertTrue(repo.getByClassName("Unknown").isEmpty());
    }

    @Test(expected = NullPointerException.class)
    public void testGetByClassNameNull() {
        repo.getByClassName(null);
    }

    @Test
    public void testGetByMethodName() {
        repo.save(history("saveHorse"));
        repo.save(history("updateHorse"));
        assertEquals(1, repo.getByMethodName("saveHorse").size());
    }

    @Test
    public void testGetByMethodNameUnknown() {
        repo.save(history("saveHorse"));
        assertTrue(repo.getByMethodName("unknownMethod").isEmpty());
    }

    @Test(expected = NullPointerException.class)
    public void testGetByMethodNameNull() {
        repo.getByMethodName(null);
    }

    @Test
    public void testGetAll() {
        repo.save(history("saveHorse"));
        repo.save(history("updateHorse"));
        assertEquals(2, repo.getAll().size());
    }

    @Test
    public void testGetAllEmpty() {
        assertTrue(repo.getAll().isEmpty());
    }

    @Test
    public void testUpdate() {
        HistoryContent h = history("saveHorse");
        repo.save(h);
        h.setMethodName("updateHorse");
        h.setStatus(HistoryStatus.FAULT);

        assertTrue(repo.update(h));
        Optional<HistoryContent> found = repo.getById(h.getId());
        assertTrue(found.isPresent());
        assertEquals("updateHorse", found.get().getMethodName());
        assertEquals(HistoryStatus.FAULT, found.get().getStatus());
    }

    @Test
    public void testUpdateUnknown() {
        assertFalse(repo.update(history("unknown")));
    }

    @Test(expected = NullPointerException.class)
    public void testUpdateNull() {
        repo.update(null);
    }

    @Test(expected = NullPointerException.class)
    public void testUpdateWithNullId() {
        HistoryContent content = history("updateHorse");
        content.setId(null);
        repo.update(content);
    }

    @Test
    public void testDeleteById() {
        HistoryContent h = history("saveHorse");
        repo.save(h);

        assertTrue(repo.deleteById(h.getId()));
        assertFalse(repo.getById(h.getId()).isPresent());
    }

    @Test
    public void testDeleteByIdUnknown() {
        assertFalse(repo.deleteById(UUID.randomUUID()));
    }

    @Test(expected = NullPointerException.class)
    public void testDeleteByIdNull() {
        repo.deleteById(null);
    }

    @Test
    public void testDeleteByContent() {
        HistoryContent h = history("saveHorse");
        repo.save(h);

        assertTrue(repo.delete(h));
        assertFalse(repo.getById(h.getId()).isPresent());
    }

    @Test
    public void testDeleteUnknownContent() {
        assertFalse(repo.delete(history("unknown")));
    }

    @Test(expected = NullPointerException.class)
    public void testDeleteNullContent() {
        repo.delete(null);
    }

    @Test
    public void testClose() throws Exception {
        repo.close();
    }

    @Test
    public void testCloseAlreadyClosedRepository() throws Exception {
        repo.close();
        repo.close();
    }

    private IHistoryRepository unavailableRepository() {
        return new HistoryRepositoryMongo(
                "mongodb://localhost:1/?serverSelectionTimeoutMS=500", db, collection);
    }
}