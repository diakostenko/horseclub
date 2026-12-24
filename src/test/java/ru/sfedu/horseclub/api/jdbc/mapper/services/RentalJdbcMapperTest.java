package ru.sfedu.horseclub.api.jdbc.mapper.services;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.api.jdbc.JdbcTestSchema;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.services.Rental;
import ru.sfedu.horseclub.model.services.RentalStatus;
import ru.sfedu.horseclub.model.tack.Equipment;

import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;

public class RentalJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Rental> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:rental_test", "SA", "");
        JdbcTestSchema.createTables(provider);
        JdbcTestSchema.insertRow(provider, "client", 2L);
        JdbcTestSchema.insertHorse(provider, 3L);
        JdbcTestSchema.insertRow(provider, "equipment", 4L);
        repo = new JdbcCrudRepository<>(provider, new RentalJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        JdbcTestSchema.dropTables(provider);
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Rental rental = new Rental();
        rental.setId(1L);
        rental.setStartAt(LocalDateTime.of(2024, 5, 1, 9, 0));
        rental.setEndAt(LocalDateTime.of(2024, 5, 1, 10, 0));
        rental.setStatus(RentalStatus.RETURNED);
        rental.setReturnedAt(LocalDateTime.of(2024, 5, 1, 10, 5));
        rental.setReturnCondition("Good");
        rental.setNotes("No issues");
        Client client = new Client();
        client.setId(2L);
        rental.setClient(client);
        Horse horse = new Horse();
        horse.setId(3L);
        rental.setHorse(horse);
        Equipment equipment = new Equipment();
        equipment.setId(4L);
        rental.setEquipment(equipment);

        repo.create(rental);
        Rental loaded = repo.readById(1L).get();
        assertEquals(rental.getId(), loaded.getId());
        assertEquals(rental.getStartAt(), loaded.getStartAt());
        assertEquals(rental.getEndAt(), loaded.getEndAt());
        assertEquals(rental.getStatus(), loaded.getStatus());
        assertEquals(rental.getReturnedAt(), loaded.getReturnedAt());
        assertEquals(rental.getReturnCondition(), loaded.getReturnCondition());
        assertEquals(rental.getNotes(), loaded.getNotes());
        assertEquals(rental.getClient().getId(), loaded.getClient().getId());
        assertEquals(rental.getHorse().getId(), loaded.getHorse().getId());
        assertEquals(rental.getEquipment().getId(), loaded.getEquipment().getId());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
