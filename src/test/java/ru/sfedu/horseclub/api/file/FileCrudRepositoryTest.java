package ru.sfedu.horseclub.api.file;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.horseclub.TestBase;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.horses.Horse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public abstract class FileCrudRepositoryTest extends TestBase {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    protected Path directory;
    private FileCrudRepository<Horse> repository;

    protected abstract FileCrudRepository<Horse> createRepository(Path directory);

    @Before
    public void setUp() {
        directory = folder.getRoot().toPath();
        repository = createRepository(directory);
    }

    @Test
    public void testConstructorCreatesFile() {
        assertTrue(Files.exists(repository.file));
    }

    @Test(expected = NullPointerException.class)
    public void testConstructorNullDirectory() {
        createRepository(null);
    }

    @Test
    public void testInitDataSource() throws IOException {
        Files.delete(repository.file);
        repository.initDataSource();
        assertTrue(repository.readAll().isEmpty());
    }

    @Test(expected = RepositoryException.class)
    public void testInitDataSourceDirectoryIsFile() throws IOException {
        createRepository(folder.newFile().toPath());
    }

    @Test
    public void testStore() {
        repository.store(List.of(createHorse(1L, "Буран")));
        assertEquals(1, repository.readAll().size());
    }

    @Test(expected = RepositoryException.class)
    public void testStoreUnwritableFile() throws IOException {
        Files.delete(repository.file);
        Files.createDirectory(repository.file);
        repository.store(List.of());
    }

    @Test
    public void testLoad() {
        repository.create(createHorse(1L, "Буран"));
        Horse actual = repository.load().get(0);
        Horse expected = createHorse(1L, "Буран");
        assertEquals(expected.getBirthDate(), actual.getBirthDate());
        assertEquals(expected.getSex(), actual.getSex());
        assertEquals(expected.getHeightAtWithersCm(), actual.getHeightAtWithersCm());
        assertEquals(expected.getFeedingPlans().get(0).getFeedingTimes(),
                actual.getFeedingPlans().get(0).getFeedingTimes());
        assertEquals(Map.of("овес плющеный", 1500.0),
                actual.getFeedingPlans().get(0).getIngredientAmountsGrams());
        assertEquals(expected.getFeedingPlans().get(0).getNotes(),
                actual.getFeedingPlans().get(0).getNotes());
    }

    @Test(expected = RepositoryException.class)
    public void testLoadCorruptedFile() throws IOException {
        Files.writeString(repository.file, "<broken");
        repository.load();
    }

    @Test
    public void testCreate() {
        repository.create(createHorse(1L, "Буран"));
        assertTrue(repository.readById(1L).isPresent());
    }

    @Test(expected = RepositoryException.class)
    public void testCreateDuplicateId() {
        repository.create(createHorse(1L, "Буран"));
        repository.create(createHorse(1L, "Гроза"));
    }

    @Test
    public void testReadById() {
        repository.create(createHorse(1L, "Буран"));
        assertEquals("Буран", repository.readById(1L).orElseThrow().getRegisteredName());
    }

    @Test
    public void testReadByIdMissing() {
        assertFalse(repository.readById(-1L).isPresent());
    }

    @Test
    public void testReadAll() {
        repository.create(createHorse(1L, "Буран"));
        repository.create(createHorse(2L, "Гроза"));
        assertEquals(2, repository.readAll().size());
    }

    @Test
    public void testReadAllEmpty() {
        assertTrue(repository.readAll().isEmpty());
    }

    @Test
    public void testUpdate() {
        repository.create(createHorse(1L, "Буран"));
        assertTrue(repository.update(createHorse(1L, "Гроза")));
        assertEquals("Гроза", repository.readById(1L).orElseThrow().getRegisteredName());
    }

    @Test
    public void testUpdateMissing() {
        assertFalse(repository.update(createHorse(1L, "Буран")));
        assertTrue(repository.readAll().isEmpty());
    }

    @Test
    public void testDeleteById() {
        repository.create(createHorse(1L, "Буран"));
        assertTrue(repository.deleteById(1L));
        assertTrue(repository.readAll().isEmpty());
    }

    @Test
    public void testDeleteByIdMissing() {
        assertFalse(repository.deleteById(-1L));
    }

    @Test
    public void testCloseKeepsData() {
        repository.create(createHorse(1L, "Буран"));
        repository.close();
        assertEquals(1, createRepository(directory).readAll().size());
    }

    @Test
    public void testCloseTwice() {
        repository.close();
        repository.close();
        assertTrue(repository.readAll().isEmpty());
    }

    @Test
    public void testConfigure() throws IOException {
        String json = FileCrudRepository.configure(new ObjectMapper())
                .writeValueAsString(LocalDate.of(2026, 1, 2));
        assertEquals("\"2026-01-02\"", json);
    }

    @Test(expected = NullPointerException.class)
    public void testConfigureNull() {
        FileCrudRepository.configure(null);
    }
}