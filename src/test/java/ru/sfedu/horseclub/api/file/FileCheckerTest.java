package ru.sfedu.horseclub.api.file;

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

public abstract class FileCheckerTest extends TestBase {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private FileCrudRepository<Horse> repository;

    protected abstract FileCrudRepository<Horse> createRepository(Path directory);

    @Before
    public void setUp() {
        repository = createRepository(folder.getRoot().toPath());
        repository.create(createHorse(1L, "Буран"));
        repository.create(createHorse(2L, "Гроза"));
    }

    @Test
    public void checkValidFileName() {
        FileChecker.uploadFile(repository.file.toString());
    }

    @Test(expected = RepositoryException.class)
    public void checkInvalidFileName() {
        FileChecker.uploadFile(repository.file + ".missing");
    }

    @Test
    public void checkValidRecordCount() {
        FileChecker.checkRecordCount(repository, 2);
    }

    @Test(expected = RepositoryException.class)
    public void checkInvalidRecordCount() {
        FileChecker.checkRecordCount(repository, 3);
    }

    @Test(expected = RepositoryException.class)
    public void checkRecordCountInCorruptedFile() throws IOException {
        Files.writeString(repository.file, "<broken");
        FileChecker.checkRecordCount(repository, 2);
    }

    @Test
    public void checkValidRecordValue() {
        FileChecker.checkRecordValue(repository, 1L, Horse::getRegisteredName, "Буран");
    }

    @Test(expected = RepositoryException.class)
    public void checkInvalidRecordValue() {
        FileChecker.checkRecordValue(repository, 1L, Horse::getRegisteredName, "Гроза");
    }

    @Test(expected = RepositoryException.class)
    public void checkValueOfMissingRecord() {
        FileChecker.checkRecordValue(repository, -1L, Horse::getRegisteredName, "Буран");
    }
}