package ru.sfedu.horseclub.api;

import ru.sfedu.horseclub.cli.CliOperation;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.TrainingType;
import ru.sfedu.horseclub.model.lessons.ArenaSchedule;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.services.Payment;
import ru.sfedu.horseclub.model.services.Rental;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;
import ru.sfedu.horseclub.model.horses.HorseHealthRecord;
import ru.sfedu.horseclub.model.horses.Stall;
import ru.sfedu.horseclub.model.tack.Equipment;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Instructor;
import ru.sfedu.horseclub.model.people.InsurancePolicy;
import ru.sfedu.horseclub.model.people.Employee;
import ru.sfedu.horseclub.model.people.EmployeeMeal;
import ru.sfedu.horseclub.model.people.ResponsiblePerson;
import ru.sfedu.horseclub.model.history.HistoryContent;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * API системы управления конным клубом.
 * Каждый метод соответствует одному варианту использования с диаграммы.
 */
public interface IHorseClubApi {

    /**
     * Записаться на тренировку.
     *
     * @param bookingId идентификатор (bookingId)
     * @param clientId идентификатор (clientId)
     * @param sessionId идентификатор (sessionId)
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Booking> bookTraining(Long bookingId, Long clientId, Long sessionId);

    /**
     * Записаться на групповую тренировку.
     *
     * @param bookingId идентификатор (bookingId)
     * @param clientId идентификатор (clientId)
     * @param sessionId идентификатор (sessionId)
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Booking> bookGroupTraining(Long bookingId, Long clientId, Long sessionId);

    /**
     * Проверить занятость инструктора.
     *
     * @param instructorId идентификатор (instructorId)
     * @param startAt начало интервала
     * @param endAt окончание интервала
     * @return true, если ресурс свободен
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    boolean checkInstructorAvailability(Long instructorId, LocalDateTime startAt, LocalDateTime endAt);

    /**
     * Проверить занятость лошади.
     *
     * @param horseId идентификатор (horseId)
     * @param startAt начало интервала
     * @param endAt окончание интервала
     * @return true, если ресурс свободен
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    boolean checkHorseAvailability(Long horseId, LocalDateTime startAt, LocalDateTime endAt);

    /**
     * Просматривать тренировки.
     *
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<TrainingSession> viewTrainings();

    /**
     * Фильтр по дате.
     *
     * @param date дата
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<TrainingSession> filterTrainingsByDate(LocalDate date);

    /**
     * Фильтр по инструктору.
     *
     * @param instructorId идентификатор инструктора
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<TrainingSession> filterTrainingsByInstructor(Long instructorId);

    /**
     * Фильтр по лошади.
     *
     * @param horseId идентификатор лошади
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<TrainingSession> filterTrainingsByHorse(Long horseId);

    /**
     * Фильтр по клиенту.
     *
     * @param clientId идентификатор клиента
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<TrainingSession> filterTrainingsByClient(Long clientId);

    /**
     * Фильтр по занятости инструктора.
     *
     * @param available true — свободен, false — занят
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<TrainingSession> filterTrainingsByInstructorAvailability(boolean available);

    /**
     * Фильтр по занятости лошади.
     *
     * @param available true — свободны, false — заняты
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<TrainingSession> filterTrainingsByHorseAvailability(boolean available);

    /**
     * Изменить запись на тренировку.
     *
     * @param bookingId идентификатор записи
     * @param newSessionId новая тренировка; если null, запись отменяется
     * @param reason причина отмены или null
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Booking> editBooking(Long bookingId, Long newSessionId, String reason);

    /**
     * Перенести тренировку.
     *
     * @param bookingId идентификатор (bookingId)
     * @param newSessionId идентификатор (newSessionId)
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Booking> rescheduleTraining(Long bookingId, Long newSessionId);

    /**
     * Отменить запись.
     *
     * @param bookingId идентификатор записи
     * @param reason причина отмены или null
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Booking> cancelBooking(Long bookingId, String reason);

    /**
     * Оплатить услуги.
     *
     * @param operation PAY_TRAINING или BUY_SUBSCRIPTION
     * @param arguments параметры выбранного варианта в порядке параметров его метода
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Payment> payForServices(CliOperation operation, List<String> arguments);

    /**
     * Оплатить тренировку.
     *
     * @param paymentId идентификатор (paymentId)
     * @param bookingId идентификатор (bookingId)
     * @param priceItemId идентификатор (priceItemId)
     * @param method способ оплаты: CASH, BANK_CARD, BANK_TRANSFER, ONLINE
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Payment> payTraining(Long paymentId, Long bookingId, Long priceItemId, String method);

    /**
     * Приобрести абонемент.
     *
     * @param subscriptionId идентификатор (subscriptionId)
     * @param paymentId идентификатор (paymentId)
     * @param clientId идентификатор (clientId)
     * @param priceItemId идентификатор (priceItemId)
     * @param validFrom первый день действия
     * @param validUntil последний день действия
     * @param sessions количество тренировок
     * @param method способ оплаты
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Payment> buySubscription(Long subscriptionId, Long paymentId, Long clientId, Long priceItemId,
            LocalDate validFrom, LocalDate validUntil, int sessions, String method);

    /**
     * Воспользоваться дополнительными услугами.
     *
     * @param operation RENT_HORSE, RENT_EQUIPMENT или REGISTER_COMPETITION
     * @param arguments параметры выбранного варианта в порядке параметров его метода
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<LongIdentifiable> useAdditionalServices(CliOperation operation, List<String> arguments);

    /**
     * Арендовать лошадь.
     *
     * @param rentalId идентификатор (rentalId)
     * @param clientId идентификатор (clientId)
     * @param horseId идентификатор (horseId)
     * @param startAt начало интервала
     * @param endAt окончание интервала
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Rental> rentHorse(Long rentalId, Long clientId, Long horseId,
            LocalDateTime startAt, LocalDateTime endAt);

    /**
     * Арендовать снаряжение.
     *
     * @param rentalId идентификатор (rentalId)
     * @param clientId идентификатор (clientId)
     * @param equipmentId идентификатор (equipmentId)
     * @param startAt начало интервала
     * @param endAt окончание интервала
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<Rental> rentEquipment(Long rentalId, Long clientId, Long equipmentId,
            LocalDateTime startAt, LocalDateTime endAt);

    /**
     * Записаться на соревнование.
     *
     * @param registrationId идентификатор (registrationId)
     * @param competitionId идентификатор (competitionId)
     * @param clientId идентификатор (clientId)
     * @param horseId идентификатор лошади или null
     * @param category категория участия
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<CompetitionRegistration> registerForCompetition(Long registrationId, Long competitionId, Long clientId, Long horseId, String category);

    /**
     * Управлять лошадьми и уходом.
     *
     * @param entity имя класса: Horse, HorseFeedingPlan, HorseHealthRecord, Equipment, Stall
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<LongIdentifiable> manageHorsesAndCare(String entity, CliOperation operation, Long id, Path jsonFile);

    /**
     * Лошади.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<Horse> manageHorses(CliOperation operation, Long id, Path jsonFile);

    /**
     * Питание лошадей.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<HorseFeedingPlan> manageHorseFeeding(CliOperation operation, Long id, Path jsonFile);

    /**
     * Здоровье лошадей.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<HorseHealthRecord> manageHorseHealth(CliOperation operation, Long id, Path jsonFile);

    /**
     * Снаряжение.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<Equipment> manageEquipment(CliOperation operation, Long id, Path jsonFile);

    /**
     * Стойла.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<Stall> manageStalls(CliOperation operation, Long id, Path jsonFile);

    /**
     * Управлять людьми.
     *
     * @param entity имя класса: Client, Instructor, InsurancePolicy, Employee, EmployeeMeal, ResponsiblePerson
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<LongIdentifiable> managePeople(String entity, CliOperation operation, Long id, Path jsonFile);

    /**
     * Клиенты.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<Client> manageClients(CliOperation operation, Long id, Path jsonFile);

    /**
     * Инструкторы.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<Instructor> manageInstructors(CliOperation operation, Long id, Path jsonFile);

    /**
     * Страховки.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<InsurancePolicy> manageInsurancePolicies(CliOperation operation, Long id, Path jsonFile);

    /**
     * Сотрудники.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<Employee> manageEmployees(CliOperation operation, Long id, Path jsonFile);

    /**
     * Питание сотрудников.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<EmployeeMeal> manageEmployeeMeals(CliOperation operation, Long id, Path jsonFile);

    /**
     * Ответственные лица.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<ResponsiblePerson> manageResponsiblePersons(CliOperation operation, Long id, Path jsonFile);

    /**
     * Управлять занятиями.
     *
     * @param entity имя класса: TrainingSession, Arena, TrainingType, ArenaSchedule, Subscription
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<LongIdentifiable> manageLessons(String entity, CliOperation operation, Long id, Path jsonFile);

    /**
     * Тренировки.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<TrainingSession> manageTrainings(CliOperation operation, Long id, Path jsonFile);

    /**
     * Манежи.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<Arena> manageArenas(CliOperation operation, Long id, Path jsonFile);

    /**
     * Виды тренировок.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<TrainingType> manageTrainingTypes(CliOperation operation, Long id, Path jsonFile);

    /**
     * Расписание.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<ArenaSchedule> manageSchedules(CliOperation operation, Long id, Path jsonFile);

    /**
     * Абонементы.
     *
     * @param operation CREATE, READ_BY_ID, READ_ALL, UPDATE или DELETE_BY_ID
     * @param id идентификатор для READ_BY_ID и DELETE_BY_ID, иначе null
     * @param jsonFile JSON-файл объекта для CREATE и UPDATE, иначе null
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<Subscription> manageSubscriptions(CliOperation operation, Long id, Path jsonFile);

    /**
     * Отслеживать изменения данных.
     *
     * @param className имя класса для отбора или null для всей истории
     * @return список объектов, возможно пустой
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    List<HistoryContent> trackChanges(String className);

    /**
     * Сохранить историю изменений.
     *
     * @param className имя класса изменённого объекта
     * @param methodName имя метода
     * @param data снимок состояния
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<HistoryContent> saveChangeHistory(String className, String methodName, Map<String, Object> data);

    /**
     * Обработать ошибку.
     *
     * @param className имя класса изменённого объекта
     * @param methodName имя метода
     * @param message сообщение об ошибке
     * @return объект или пустой Optional
     * @throws IllegalArgumentException если параметры некорректны или объект не найден
     * @throws IllegalStateException если операция невозможна
     */
    Optional<HistoryContent> handleError(String className, String methodName, String message);
}
