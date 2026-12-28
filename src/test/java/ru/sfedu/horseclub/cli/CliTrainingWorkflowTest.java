package ru.sfedu.horseclub.cli;

import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseWorkStatus;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.BookingStatus;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingStatus;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Instructor;
import ru.sfedu.horseclub.model.services.Competition;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.services.CompetitionStatus;
import ru.sfedu.horseclub.model.services.Payment;
import ru.sfedu.horseclub.model.services.PaymentStatus;
import ru.sfedu.horseclub.model.services.PriceCategory;
import ru.sfedu.horseclub.model.services.PriceItem;
import ru.sfedu.horseclub.model.services.Rental;
import ru.sfedu.horseclub.model.services.RentalStatus;
import ru.sfedu.horseclub.model.tack.Equipment;
import ru.sfedu.horseclub.model.tack.EquipmentStatus;
import ru.sfedu.horseclub.utils.HistoryFactory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CliTrainingWorkflowTest {

    @Test
    public void executesSearchAvailabilityAndBookingLifecycleThroughCli() throws Exception {
        MemoryRepositoryFactory repositories = new MemoryRepositoryFactory();
        repositories.repository(TrainingSession.class).create(session(1L,
                LocalDate.of(2026, 6, 15).atTime(10, 0), 11L, 21L, 1));
        repositories.repository(TrainingSession.class).create(session(2L,
                LocalDate.of(2026, 6, 16).atTime(10, 0), 12L, 22L, 2));
        repositories.repository(TrainingSession.class).create(session(3L,
                LocalDate.of(2026, 6, 17).atTime(10, 0), 13L, 23L, 2));
        repositories.repository(Client.class).create(client(31L));
        repositories.repository(Booking.class).create(booking(41L, 31L, 1L, BookingStatus.CONFIRMED));

        CliCommandExecutor executor = new CliCommandExecutor(repositories);
        Object searchResult = executor.execute(new String[]{
                "csv", "TrainingSession", "search", "2026-06-15", "11", "21", "31", "available", "available"
        });
        executor.execute(new String[]{
                "csv", "TrainingSession", "instructor-available",
                "11", "2026-06-15T10:30", "2026-06-15T11:00"
        });
        executor.execute(new String[]{
                "csv", "TrainingSession", "horse-available",
                "99", "2026-06-15T10:30", "2026-06-15T11:00"
        });
        Object bookingResult = executor.execute(new String[]{"csv", "Booking", "book-group", "51", "31", "2"});
        executor.execute(new String[]{"csv", "Booking", "reschedule", "51", "3"});
        executor.execute(new String[]{"csv", "Booking", "cancel", "51", "Changed plans"});

        Booking completed = repositories.repository(Booking.class).readById(51L).orElseThrow();
        assertTrue(searchResult instanceof List<?>);
        assertEquals(1, ((List<?>) searchResult).size());
        assertTrue(bookingResult instanceof Booking);
        assertEquals(BookingStatus.CANCELLED, completed.getStatus());
        assertEquals("Changed plans", completed.getCancellationReason());
        assertEquals(Long.valueOf(3L), completed.getTraining().getId());

        List<HistoryContent> history = repositories.history.getAll();
        assertEquals(6, history.size());
        assertTrue(history.stream().allMatch(item -> item.getStatus() == HistoryStatus.SUCCESS));
        assertTrue(history.get(0).getObject().get("result") instanceof List<?>);
        assertEquals(1, ((List<?>) history.get(0).getObject().get("result")).size());
        assertEquals(Boolean.FALSE, history.get(1).getObject().get("result"));
        assertEquals(Boolean.TRUE, history.get(2).getObject().get("result"));
        assertEquals("search", history.get(0).getMethodName());
        assertEquals("bookGroup", history.get(3).getMethodName());
        assertEquals("reschedule", history.get(4).getMethodName());
        assertEquals("cancel", history.get(5).getMethodName());
    }

    @Test
    public void failedWorkflowIsRecordedAsFault() {
        MemoryRepositoryFactory repositories = new MemoryRepositoryFactory();
        CliCommandExecutor executor = new CliCommandExecutor(repositories);

        org.junit.Assert.assertThrows(IllegalArgumentException.class,
                () -> executor.execute(new String[]{"csv", "Booking", "book", "1", "99", "100"}));

        assertEquals(1, repositories.history.getAll().size());
        assertEquals(HistoryStatus.FAULT, repositories.history.getAll().get(0).getStatus());
    }

    @Test
    public void executesPaymentRentalAndCompetitionWorkflowsThroughCli() throws Exception {
        MemoryRepositoryFactory repositories = new MemoryRepositoryFactory();
        repositories.repository(Client.class).create(client(31L));
        repositories.repository(Booking.class).create(booking(41L, 31L, 1L, BookingStatus.CONFIRMED));
        repositories.repository(PriceItem.class).create(priceItem(51L, PriceCategory.TRAINING_SESSION));
        repositories.repository(PriceItem.class).create(priceItem(52L, PriceCategory.SUBSCRIPTION));
        repositories.repository(Horse.class).create(horse(21L));
        repositories.repository(Equipment.class).create(equipment(22L));
        repositories.repository(Competition.class).create(competition(61L));
        CliCommandExecutor executor = new CliCommandExecutor(repositories);
        LocalDate validFrom = LocalDate.now().plusDays(1);
        LocalDate validUntil = validFrom.plusMonths(1);
        LocalDateTime rentalStart = LocalDate.now().plusDays(2).atTime(10, 0);

        executor.execute(new String[]{"csv", "Payment", "pay-training", "71", "41", "51", "cash"});
        executor.execute(new String[]{"csv", "Subscription", "buy-subscription", "72", "73", "31", "52",
                validFrom.toString(), validUntil.toString(), "5", "online"});
        executor.execute(new String[]{"csv", "Rental", "rent-horse", "74", "31", "21",
                rentalStart.toString(), rentalStart.plusHours(1).toString()});
        executor.execute(new String[]{"csv", "Rental", "rent-equipment", "75", "31", "22",
                rentalStart.toString(), rentalStart.plusHours(1).toString()});
        executor.execute(new String[]{"csv", "CompetitionRegistration", "register-competition",
                "76", "61", "31", "21", "Dressage"});

        assertEquals(PaymentStatus.PAID,
                repositories.repository(Payment.class).readById(71L).orElseThrow().getStatus());
        assertEquals(PaymentStatus.PAID,
                repositories.repository(Payment.class).readById(73L).orElseThrow().getStatus());
        assertEquals(Long.valueOf(72L),
                repositories.repository(Payment.class).readById(73L).orElseThrow()
                        .getSubscription().getId());
        assertEquals(RentalStatus.RESERVED,
                repositories.repository(Rental.class).readById(74L).orElseThrow().getStatus());
        assertEquals(RentalStatus.RESERVED,
                repositories.repository(Rental.class).readById(75L).orElseThrow().getStatus());
        assertEquals(1, repositories.repository(CompetitionRegistration.class).readAll().size());
        assertEquals(5, repositories.history.getAll().size());
        assertTrue(repositories.history.getAll().stream()
                .allMatch(item -> item.getStatus() == HistoryStatus.SUCCESS));
    }

    private PriceItem priceItem(long id, PriceCategory category) {
        PriceItem item = new PriceItem();
        item.setId(id);
        item.setCategory(category);
        item.setUnitPrice(new BigDecimal("25.00"));
        item.setCurrencyCode("USD");
        item.setValidFrom(LocalDate.now().minusDays(1));
        item.setValidUntil(LocalDate.now().plusDays(30));
        return item;
    }

    private Horse horse(long id) {
        Horse horse = new Horse();
        horse.setId(id);
        horse.setWorkStatus(HorseWorkStatus.IN_SERVICE);
        return horse;
    }

    private Equipment equipment(long id) {
        Equipment equipment = new Equipment();
        equipment.setId(id);
        equipment.setStatus(EquipmentStatus.AVAILABLE);
        return equipment;
    }

    private Competition competition(long id) {
        Competition competition = new Competition();
        competition.setId(id);
        competition.setStatus(CompetitionStatus.REGISTRATION_OPEN);
        competition.setRegistrationDeadline(LocalDate.now().plusDays(1));
        return competition;
    }

    private TrainingSession session(long id, LocalDateTime startAt,
                                    long instructorId, long horseId, int capacity) {
        TrainingSession session = new TrainingSession();
        session.setId(id);
        session.setStartAt(startAt);
        session.setEndAt(startAt.plusHours(1));
        session.setStatus(TrainingStatus.SCHEDULED);
        session.setMaxParticipants(capacity);
        Instructor instructor = new Instructor();
        instructor.setId(instructorId);
        session.setInstructor(instructor);
        Horse horse = new Horse();
        horse.setId(horseId);
        session.setParticipatingHorses(List.of(horse));
        return session;
    }

    private Client client(long id) {
        Client client = new Client();
        client.setId(id);
        return client;
    }

    private Booking booking(long id, long clientId, long sessionId, BookingStatus status) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setClient(client(clientId));
        TrainingSession session = new TrainingSession();
        session.setId(sessionId);
        booking.setTraining(session);
        booking.setStatus(status);
        return booking;
    }

    private static class MemoryRepositoryFactory implements CliRepositoryFactory {
        private final Map<Class<?>, MemoryRepository<?>> repositories = new HashMap<>();
        private final MemoryHistoryRepository history = new MemoryHistoryRepository();

        private <T extends LongIdentifiable> MemoryRepository<T> repository(Class<T> type) {
            return (MemoryRepository<T>) repositories.computeIfAbsent(type, ignored -> new MemoryRepository<>());
        }

        @Override
        public <T extends LongIdentifiable> ICrudRepository<T> create(CliProvider provider, Class<T> entityType) {
            return repository(entityType);
        }

        @Override
        public IHistoryRepository createHistoryRepository() {
            return history;
        }
    }

    private static class MemoryRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
        private final List<T> entities = new ArrayList<>();

        @Override
        public void create(T entity) {
            if (readById(entity.getId()).isPresent()) {
                throw new IllegalArgumentException("duplicate id");
            }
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

    private static class MemoryHistoryRepository implements IHistoryRepository {
        private final List<HistoryContent> entries = new ArrayList<>();

        @Override
        public void save(HistoryContent content) {
            entries.add(content);
        }

        @Override
        public Optional<HistoryContent> getById(UUID id) {
            return entries.stream().filter(entry -> entry.getId().equals(id)).findFirst();
        }

        @Override
        public List<HistoryContent> getAll() {
            return new ArrayList<>(entries);
        }

        @Override
        public List<HistoryContent> getByClassName(String className) {
            return entries.stream().filter(entry -> entry.getClassName().equals(className))
                    .collect(Collectors.toList());
        }

        @Override
        public List<HistoryContent> getByMethodName(String methodName) {
            return entries.stream().filter(entry -> entry.getMethodName().equals(methodName))
                    .collect(Collectors.toList());
        }

        @Override
        public boolean update(HistoryContent content) {
            for (int i = 0; i < entries.size(); i++) {
                if (entries.get(i).getId().equals(content.getId())) {
                    entries.set(i, content);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(UUID id) {
            return entries.removeIf(entry -> entry.getId().equals(id));
        }

        @Override
        public boolean delete(HistoryContent content) {
            return deleteById(content.getId());
        }

        @Override
        public void close() {
        }
    }
}
