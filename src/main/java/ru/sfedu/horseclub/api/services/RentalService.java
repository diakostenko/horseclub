package ru.sfedu.horseclub.api.services;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseWorkStatus;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.services.Rental;
import ru.sfedu.horseclub.model.services.RentalStatus;
import ru.sfedu.horseclub.model.tack.Equipment;
import ru.sfedu.horseclub.model.tack.EquipmentStatus;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Сервис вариантов использования «Арендовать лошадь» и «Арендовать снаряжение».
 */
public class RentalService {
    private static final Logger log = LogManager.getLogger(RentalService.class);

    private final ICrudRepository<Rental> rentals;
    private final ICrudRepository<Client> clients;
    private final ICrudRepository<Horse> horses;
    private final ICrudRepository<Equipment> equipment;

    /**
     * Создаёт сервис аренды.
     *
     * @param rentals репозиторий аренд
     * @param clients репозиторий клиентов
     * @param horses репозиторий лошадей
     * @param equipment репозиторий снаряжения
     * @throws NullPointerException если какой-либо репозиторий равен null
     */
    public RentalService(ICrudRepository<Rental> rentals,
                         ICrudRepository<Client> clients,
                         ICrudRepository<Horse> horses,
                         ICrudRepository<Equipment> equipment) {
        this.rentals = Objects.requireNonNull(rentals, "rentals repository must not be null");
        this.clients = Objects.requireNonNull(clients, "clients repository must not be null");
        this.horses = Objects.requireNonNull(horses, "horses repository must not be null");
        this.equipment = Objects.requireNonNull(equipment, "equipment repository must not be null");
    }

    /**
     * Арендовать лошадь на заданный интервал.
     *
     * @param rentalId идентификатор создаваемой аренды
     * @param clientId идентификатор клиента
     * @param horseId идентификатор лошади
     * @param startAt начало аренды
     * @param endAt окончание аренды, позже startAt
     * @return созданная аренда в статусе RESERVED
     * @throws IllegalArgumentException если объект не найден или интервал некорректен
     * @throws IllegalStateException если лошадь не в работе или уже занята
     * @throws NullPointerException если обязательный параметр равен null
     */
    public Rental rentHorse(Long rentalId,
                            Long clientId,
                            Long horseId,
                            LocalDateTime startAt,
                            LocalDateTime endAt) {
        log.debug("rentHorse[0]: rental={} client={} horse={} start={} end={}", rentalId, clientId, horseId, startAt, endAt);
        try {
            validateRequest(rentalId, clientId, horseId, startAt, endAt);
            Client client = client(clientId);
            Horse horse = horses.readById(horseId)
                    .orElseThrow(() -> new IllegalArgumentException("Horse not found: " + horseId));
            if (horse.getWorkStatus() != HorseWorkStatus.IN_SERVICE) {
                throw new IllegalStateException("Horse is not in service: " + horseId);
            }
            ensureNoOverlap(startAt, endAt,
                    rental -> rental.getHorse() != null && horseId.equals(rental.getHorse().getId()));

            Rental rental = newRental(rentalId, client, startAt, endAt);
            rental.setHorse(horse);
            rentals.create(rental);
            log.info("rentHorse[0]: rental={} client={} horse={}", rentalId, clientId, horseId);
            return rental;
        } catch (RuntimeException e) {
            log.error("rentHorse[0]: rental={} client={} horse={} failed", rentalId, clientId, horseId, e);
            throw e;
        }
    }

    /**
     * Арендовать снаряжение на заданный интервал.
     *
     * @param rentalId идентификатор создаваемой аренды
     * @param clientId идентификатор клиента
     * @param equipmentId идентификатор снаряжения
     * @param startAt начало аренды
     * @param endAt окончание аренды, позже startAt
     * @return созданная аренда в статусе RESERVED
     * @throws IllegalArgumentException если объект не найден или интервал некорректен
     * @throws IllegalStateException если снаряжение недоступно или уже занято
     * @throws NullPointerException если обязательный параметр равен null
     */
    public Rental rentEquipment(Long rentalId,
                                Long clientId,
                                Long equipmentId,
                                LocalDateTime startAt,
                                LocalDateTime endAt) {
        log.debug("rentEquipment[1]: rental={} client={} equipment={} start={} end={}",
                rentalId, clientId, equipmentId, startAt, endAt);
        try {
            validateRequest(rentalId, clientId, equipmentId, startAt, endAt);
            Client client = client(clientId);
            Equipment item = equipment.readById(equipmentId)
                    .orElseThrow(() -> new IllegalArgumentException("Equipment not found: " + equipmentId));
            if (item.getStatus() != EquipmentStatus.AVAILABLE) {
                throw new IllegalStateException("Equipment is not available: " + equipmentId);
            }
            ensureNoOverlap(startAt, endAt,
                    rental -> rental.getEquipment() != null && equipmentId.equals(rental.getEquipment().getId()));

            Rental rental = newRental(rentalId, client, startAt, endAt);
            rental.setEquipment(item);
            rentals.create(rental);
            log.info("rentEquipment[1]: rental={} client={} equipment={}", rentalId, clientId, equipmentId);
            return rental;
        } catch (RuntimeException e) {
            log.error("rentEquipment[1]: rental={} client={} equipment={} failed", rentalId, clientId, equipmentId, e);
            throw e;
        }
    }

    /**
     * Проверяет параметры запроса на аренду.
     *
     * @param rentalId идентификатор аренды
     * @param clientId идентификатор клиента
     * @param resourceId идентификатор лошади или снаряжения
     * @param startAt начало аренды
     * @param endAt окончание аренды
     * @throws IllegalArgumentException если начало не раньше окончания
     * @throws NullPointerException если обязательный параметр равен null
     */
    private void validateRequest(Long rentalId,
                                 Long clientId,
                                 Long resourceId,
                                 LocalDateTime startAt,
                                 LocalDateTime endAt) {
        Objects.requireNonNull(rentalId, "rentalId must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(resourceId, "resourceId must not be null");
        Objects.requireNonNull(startAt, "startAt must not be null");
        Objects.requireNonNull(endAt, "endAt must not be null");
        if (!startAt.isBefore(endAt)) {
            throw new IllegalArgumentException("startAt must be before endAt");
        }
    }

    /**
     * Находит клиента.
     *
     * @param clientId идентификатор клиента
     * @return найденный клиент
     * @throws IllegalArgumentException если клиент не найден
     */
    private Client client(Long clientId) {
        return clients.readById(clientId)
                .orElseThrow(() -> new IllegalArgumentException("Client not found: " + clientId));
    }

    /**
     * Формирует новую аренду без сохранения.
     *
     * @param rentalId идентификатор аренды
     * @param client арендатор
     * @param startAt начало аренды
     * @param endAt окончание аренды
     * @return аренда в статусе RESERVED
     */
    private Rental newRental(Long rentalId, Client client, LocalDateTime startAt, LocalDateTime endAt) {
        Rental rental = new Rental();
        rental.setId(rentalId);
        rental.setClient(client);
        rental.setStartAt(startAt);
        rental.setEndAt(endAt);
        rental.setStatus(RentalStatus.RESERVED);
        return rental;
    }

    /**
     * Проверяет, что ресурс свободен в запрошенный интервал.
     *
     * @param startAt начало интервала
     * @param endAt окончание интервала
     * @param sameResource отбирает аренды того же ресурса
     * @throws IllegalStateException если ресурс занят
     */
    private void ensureNoOverlap(LocalDateTime startAt,
                                 LocalDateTime endAt,
                                 Predicate<Rental> sameResource) {
        boolean unavailable = rentals.readAll().stream()
                .filter(rental -> rental.getStatus() == RentalStatus.RESERVED
                        || rental.getStatus() == RentalStatus.ACTIVE)
                .filter(sameResource)
                .anyMatch(rental -> overlaps(rental, startAt, endAt));
        if (unavailable) {
            throw new IllegalStateException("Resource is already reserved for the requested interval");
        }
    }

    /**
     * Определяет, пересекается ли аренда с интервалом.
     *
     * @param rental существующая аренда
     * @param requestedStart начало интервала
     * @param requestedEnd окончание интервала
     * @return true, если интервалы пересекаются
     * @throws IllegalStateException если у аренды некорректный интервал
     */
    private boolean overlaps(Rental rental, LocalDateTime requestedStart, LocalDateTime requestedEnd) {
        LocalDateTime existingStart = rental.getStartAt();
        LocalDateTime existingEnd = rental.getEndAt();
        if (existingStart == null || existingEnd == null || !existingStart.isBefore(existingEnd)) {
            throw new IllegalStateException("Existing rental has an invalid time interval: " + rental.getId());
        }
        return existingStart.isBefore(requestedEnd) && existingEnd.isAfter(requestedStart);
    }
}
