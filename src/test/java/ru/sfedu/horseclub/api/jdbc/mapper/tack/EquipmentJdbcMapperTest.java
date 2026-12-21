package ru.sfedu.horseclub.api.jdbc.mapper.tack;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.api.jdbc.DbConnectionProvider;
import ru.sfedu.horseclub.api.jdbc.DbPlatform;
import ru.sfedu.horseclub.api.jdbc.JdbcCrudRepository;
import ru.sfedu.horseclub.model.tack.Equipment;
import ru.sfedu.horseclub.model.tack.EquipmentCategory;
import ru.sfedu.horseclub.model.tack.EquipmentCondition;
import ru.sfedu.horseclub.model.tack.EquipmentStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class EquipmentJdbcMapperTest {
    private DbConnectionProvider provider;
    private JdbcCrudRepository<Equipment> repo;

    @Before
    public void setUp() {
        provider = new DbConnectionProvider(DbPlatform.HSQLDB, "jdbc:hsqldb:mem:equipment_test", "SA", "");
        repo = new JdbcCrudRepository<>(provider, new EquipmentJdbcMapper());
    }

    @After
    public void tearDown() throws SQLException {
        try (Connection c = provider.getConnection(); Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS equipment");
        }
        repo.close();
    }

    @Test
    public void testRoundTrip() {
        Equipment equipment = new Equipment();
        equipment.setId(1L);
        equipment.setAssetTag("SADDLE-001");
        equipment.setCategory(EquipmentCategory.SADDLE);
        equipment.setSize("17.5");
        equipment.setCondition(EquipmentCondition.GOOD);
        equipment.setStatus(EquipmentStatus.AVAILABLE);
        equipment.setPurchasedOn(LocalDate.of(2022, 4, 10));
        equipment.setNextInspectionDate(LocalDate.of(2024, 4, 10));
        equipment.setNotes("Inspected");

        repo.create(equipment);
        Equipment loaded = repo.readById(1L).get();
        assertEquals(equipment.getId(), loaded.getId());
        assertEquals(equipment.getAssetTag(), loaded.getAssetTag());
        assertEquals(equipment.getCategory(), loaded.getCategory());
        assertEquals(equipment.getSize(), loaded.getSize());
        assertEquals(equipment.getCondition(), loaded.getCondition());
        assertEquals(equipment.getStatus(), loaded.getStatus());
        assertEquals(equipment.getPurchasedOn(), loaded.getPurchasedOn());
        assertEquals(equipment.getNextInspectionDate(), loaded.getNextInspectionDate());
        assertEquals(equipment.getNotes(), loaded.getNotes());
    }

    @Test(expected = NullPointerException.class)
    public void testCreateNull() {
        repo.create(null);
    }
}
