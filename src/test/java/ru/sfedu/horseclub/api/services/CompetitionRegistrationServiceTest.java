package ru.sfedu.horseclub.api.services;

import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.services.Competition;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.services.CompetitionStatus;
import ru.sfedu.horseclub.model.services.RegistrationStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class CompetitionRegistrationServiceTest {
    private final TestRepository<CompetitionRegistration> registrations = new TestRepository<>();
    private final TestRepository<Competition> competitions = new TestRepository<>();
    private final TestRepository<Client> clients = new TestRepository<>();
    private final TestRepository<Horse> horses = new TestRepository<>();
    private CompetitionRegistrationService service;

    @Before
    public void setUp() {
        service = new CompetitionRegistrationService(registrations, competitions, clients, horses);
        Competition competition = new Competition();
        competition.setId(1L);
        competition.setStatus(CompetitionStatus.REGISTRATION_OPEN);
        competition.setRegistrationDeadline(LocalDate.now().plusDays(1));
        competitions.create(competition);
        clients.create(client(2L));
        horses.create(horse(3L));
    }

    @Test
    public void registersClientAndHorseForOpenCompetition() {
        CompetitionRegistration registration = service.register(10L, 1L, 2L, 3L, "Dressage");

        assertEquals(RegistrationStatus.REGISTERED, registration.getStatus());
        assertEquals(Long.valueOf(1L), registration.getCompetition().getId());
        assertEquals(Long.valueOf(2L), registration.getClient().getId());
        assertEquals(Long.valueOf(3L), registration.getHorse().getId());
    }

    @Test
    public void rejectsClosedCompetitionAndDuplicateRegistration() {
        service.register(10L, 1L, 2L, null, "Dressage");
        assertThrows(IllegalStateException.class,
                () -> service.register(11L, 1L, 2L, null, "Dressage"));

        Competition competition = competitions.readById(1L).orElseThrow();
        competition.setStatus(CompetitionStatus.COMPLETED);
        competitions.update(competition);
        assertThrows(IllegalStateException.class,
                () -> service.register(12L, 1L, 2L, 3L, "Jumping"));
    }

    private Client client(long id) {
        Client client = new Client();
        client.setId(id);
        return client;
    }

    private Horse horse(long id) {
        Horse horse = new Horse();
        horse.setId(id);
        return horse;
    }

    private static class TestRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
        private final List<T> entities = new ArrayList<>();

        @Override
        public void create(T entity) {
            entities.add(entity);
        }

        @Override
        public Optional<T> readById(Long id) {
            return entities.stream().filter(entity -> entity.getId().equals(id)).findFirst();
        }

        @Override
        public List<T> readAll() {
            return new ArrayList<>(entities);
        }

        @Override
        public boolean update(T entity) {
            for (int i = 0; i < entities.size(); i++) {
                if (entities.get(i).getId().equals(entity.getId())) {
                    entities.set(i, entity);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(Long id) {
            return entities.removeIf(entity -> entity.getId().equals(id));
        }

        @Override
        public void close() {
        }
    }
}
