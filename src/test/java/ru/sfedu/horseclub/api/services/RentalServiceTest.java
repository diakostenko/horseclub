package ru.sfedu.horseclub.api.services;

import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseWorkStatus;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.services.Rental;
import ru.sfedu.horseclub.model.services.RentalStatus;
import ru.sfedu.horseclub.model.tack.Equipment;
import ru.sfedu.horseclub.model.tack.EquipmentStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class RentalServiceTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 6, 15, 10, 0);

    private final TestRepository<Rental> rentals = new TestRepository<>();
    private final TestRepository<Client> clients = new TestRepository<>();
    private final TestRepository<Horse> horses = new TestRepository<>();
    private final TestRepository<Equipment> equipment = new TestRepository<>();
    private RentalService service;

    @Before
    public void setUp() {
        service = new RentalService(rentals, clients, horses, equipment);
        clients.create(client(1L));
        horses.create(horse(2L));
        equipment.create(equipment(3L));
    }

    @Test
    public void rentHorseCreatesReservation() {
        Rental rental = service.rentHorse(10L, 1L, 2L, START, START.plusHours(1));

        assertEquals(RentalStatus.RESERVED, rental.getStatus());
        assertEquals(Long.valueOf(2L), rental.getHorse().getId());
        assertEquals(Long.valueOf(1L), rental.getClient().getId());
    }

    @Test
    public void overlappingHorseRentalIsRejected() {
        service.rentHorse(10L, 1L, 2L, START, START.plusHours(1));

        assertThrows(IllegalStateException.class,
                () -> service.rentHorse(11L, 1L, 2L, START.plusMinutes(30), START.plusHours(2)));
    }

    @Test
    public void rentEquipmentCreatesReservationAndChecksEquipmentState() {
        Rental rental = service.rentEquipment(10L, 1L, 3L, START, START.plusHours(1));
        assertEquals(Long.valueOf(3L), rental.getEquipment().getId());

        Equipment item = equipment.readById(3L).orElseThrow();
        item.setStatus(EquipmentStatus.UNDER_MAINTENANCE);
        equipment.update(item);
        assertThrows(IllegalStateException.class,
                () -> service.rentEquipment(11L, 1L, 3L, START.plusHours(2), START.plusHours(3)));
    }

    private Client client(long id) {
        Client client = new Client();
        client.setId(id);
        return client;
    }

    private Horse horse(long id) {
        Horse horse = new Horse();
        horse.setId(id);
        horse.setWorkStatus(HorseWorkStatus.IN_SERVICE);
        return horse;
    }

    private Equipment equipment(long id) {
        Equipment item = new Equipment();
        item.setId(id);
        item.setStatus(EquipmentStatus.AVAILABLE);
        return item;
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
