package ru.sfedu.horseclub.api;

import ru.sfedu.horseclub.model.LongIdentifiable;

import java.util.List;
import java.util.Optional;

/**
 * CRUD-операции над сущностями одного типа в источнике данных.
 *
 * @param <T> тип сущности
 */
public interface ICrudRepository<T extends LongIdentifiable> extends AutoCloseable {
    /**
     * Сохраняет новую сущность.
     *
     * @param entity сущность
     */
    void create(T entity);
    /**
     * Читает сущность по идентификатору.
     *
     * @param id идентификатор
     * @return сущность или пустой Optional, если она не найдена
     */
    Optional<T> readById(Long id);
    /**
     * Читает все сущности.
     *
     * @return список сущностей, возможно пустой
     */
    List<T> readAll();
    /**
     * Обновляет сущность с тем же идентификатором.
     *
     * @param entity новое состояние сущности
     * @return true, если сущность найдена и обновлена
     */
    boolean update(T entity);
    /**
     * Удаляет сущность по идентификатору.
     *
     * @param id идентификатор
     * @return true, если сущность удалена
     */
    boolean deleteById(Long id);

    @Override
    /**
     * Освобождает ресурсы репозитория.
     */
    void close();
}
