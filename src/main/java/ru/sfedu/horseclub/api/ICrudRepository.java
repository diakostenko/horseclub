package ru.sfedu.horseclub.api;

import ru.sfedu.horseclub.model.LongIdentifiable;

import java.util.List;
import java.util.Optional;

public interface ICrudRepository<T extends LongIdentifiable> extends AutoCloseable {
    void create(T entity);
    Optional<T> readById(Long id);
    List<T> readAll();
    boolean update(T entity);
    boolean deleteById(Long id);

    @Override
    void close();
}
