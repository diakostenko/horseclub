package ru.sfedu.horseclub.api;

import ru.sfedu.horseclub.model.history.HistoryContent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Хранилище истории изменений объектов.
 */
public interface IHistoryRepository extends AutoCloseable {
    /**
     * Сохраняет запись истории.
     *
     * @param content запись
     */
    void save(HistoryContent content);
    /**
     * Читает запись по идентификатору.
     *
     * @param id идентификатор записи
     * @return запись или пустой Optional
     */
    Optional<HistoryContent> getById(UUID id);
    /**
     * Читает всю историю.
     *
     * @return список записей, возможно пустой
     */
    List<HistoryContent> getAll();
    /**
     * Ищет записи по имени класса.
     *
     * @param className имя класса
     * @return список записей, возможно пустой
     */
    List<HistoryContent> getByClassName(String className);
    /**
     * Ищет записи по имени метода.
     *
     * @param methodName имя метода
     * @return список записей, возможно пустой
     */
    List<HistoryContent> getByMethodName(String methodName);
    /**
     * Обновляет запись истории.
     *
     * @param content новое состояние записи
     * @return true, если запись обновлена
     */
    boolean update(HistoryContent content);
    /**
     * Удаляет запись по идентификатору.
     *
     * @param id идентификатор записи
     * @return true, если запись удалена
     */
    boolean deleteById(UUID id);
    /**
     * Удаляет переданную запись.
     *
     * @param content запись
     * @return true, если запись удалена
     */
    boolean delete(HistoryContent content);

    @Override
    /**
     * Освобождает ресурсы хранилища.
     */
    void close();
}
