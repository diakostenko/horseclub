package ru.sfedu.horseclub.api.file;

import ru.sfedu.horseclub.model.horses.Horse;
import java.nio.file.Path;

public class XmlCrudRepositoryTest extends FileCrudRepositoryTest {
    @Override
    protected FileCrudRepository<Horse> createRepository(Path directory) {
        return new XmlCrudRepository<>(directory, Horse.class);
    }
}