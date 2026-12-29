package ru.sfedu.horseclub.api.services;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.services.Competition;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.services.CompetitionStatus;
import ru.sfedu.horseclub.model.services.RegistrationStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Сервис варианта использования «Записаться на соревнование».
 */
public class CompetitionRegistrationService {
    private static final Logger log = LogManager.getLogger(CompetitionRegistrationService.class);

    private final ICrudRepository<CompetitionRegistration> registrations;
    private final ICrudRepository<Competition> competitions;
    private final ICrudRepository<Client> clients;
    private final ICrudRepository<Horse> horses;

    /**
     * Создаёт сервис регистрации на соревнования.
     *
     * @param registrations репозиторий регистраций
     * @param competitions репозиторий соревнований
     * @param clients репозиторий клиентов
     * @param horses репозиторий лошадей
     * @throws NullPointerException если какой-либо репозиторий равен null
     */
    public CompetitionRegistrationService(ICrudRepository<CompetitionRegistration> registrations,
                                          ICrudRepository<Competition> competitions,
                                          ICrudRepository<Client> clients,
                                          ICrudRepository<Horse> horses) {
        this.registrations = Objects.requireNonNull(registrations, "registrations repository must not be null");
        this.competitions = Objects.requireNonNull(competitions, "competitions repository must not be null");
        this.clients = Objects.requireNonNull(clients, "clients repository must not be null");
        this.horses = Objects.requireNonNull(horses, "horses repository must not be null");
    }

    /**
     * Записаться на соревнование.
     *
     * @param registrationId идентификатор создаваемой регистрации
     * @param competitionId идентификатор соревнования
     * @param clientId идентификатор клиента
     * @param horseId идентификатор лошади или null, если участие без выбранной лошади
     * @param category категория участия, непустая
     * @return созданная регистрация в статусе REGISTERED
     * @throws IllegalArgumentException если объект не найден или категория пуста
     * @throws IllegalStateException если регистрация закрыта, срок истёк или такая регистрация уже есть
     * @throws NullPointerException если обязательный параметр равен null
     */
    public CompetitionRegistration register(Long registrationId,
                                            Long competitionId,
                                            Long clientId,
                                            Long horseId,
                                            String category) {
        log.debug("registerCompetition[0]: registration={} competition={} client={} horse={} category={}",
                registrationId, competitionId, clientId, horseId, category);
        try {
            Objects.requireNonNull(registrationId, "registrationId must not be null");
            Objects.requireNonNull(competitionId, "competitionId must not be null");
            Objects.requireNonNull(clientId, "clientId must not be null");
            if (category == null || category.trim().isEmpty()) {
                throw new IllegalArgumentException("category must not be empty");
            }

            Competition competition = competitions.readById(competitionId)
                    .orElseThrow(() -> new IllegalArgumentException("Competition not found: " + competitionId));
            if (competition.getStatus() != CompetitionStatus.REGISTRATION_OPEN) {
                throw new IllegalStateException("Competition registration is not open: " + competitionId);
            }
            if (competition.getRegistrationDeadline() == null
                    || competition.getRegistrationDeadline().isBefore(LocalDate.now())) {
                throw new IllegalStateException("Competition registration deadline has passed: " + competitionId);
            }
            Client client = clients.readById(clientId)
                    .orElseThrow(() -> new IllegalArgumentException("Client not found: " + clientId));
            Horse horse = horseId == null ? null : horses.readById(horseId)
                    .orElseThrow(() -> new IllegalArgumentException("Horse not found: " + horseId));

            boolean duplicate = registrations.readAll().stream()
                    .filter(registration -> registration.getStatus() == RegistrationStatus.REGISTERED)
                    .filter(registration -> registration.getCompetition() != null
                            && competitionId.equals(registration.getCompetition().getId()))
                    .filter(registration -> registration.getClient() != null
                            && clientId.equals(registration.getClient().getId()))
                    .filter(registration -> Objects.equals(horseId,
                            registration.getHorse() == null ? null : registration.getHorse().getId()))
                    .anyMatch(registration -> category.equalsIgnoreCase(registration.getCategory()));
            if (duplicate) {
                throw new IllegalStateException("Client is already registered for this competition category");
            }

            CompetitionRegistration registration = new CompetitionRegistration();
            registration.setId(registrationId);
            registration.setCompetition(competition);
            registration.setClient(client);
            registration.setHorse(horse);
            registration.setCategory(category.trim());
            registration.setRegisteredAt(LocalDateTime.now());
            registration.setStatus(RegistrationStatus.REGISTERED);
            registrations.create(registration);
            log.info("registerCompetition[0]: registration={} competition={} client={}",
                    registrationId, competitionId, clientId);
            return registration;
        } catch (RuntimeException e) {
            log.error("registerCompetition[0]: registration={} competition={} client={} failed", registrationId, competitionId, clientId, e);
            throw e;
        }
    }
}
