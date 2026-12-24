package ru.sfedu.horseclub.api.jdbc.mapper.services;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.services.Rental;
import ru.sfedu.horseclub.model.services.RentalStatus;
import ru.sfedu.horseclub.model.tack.Equipment;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class RentalJdbcMapper implements IJdbcEntityMapper<Rental> {
    @Override
    public String getTableName() { return "rental"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("start_at", "TIMESTAMP");
        columns.put("end_at", "TIMESTAMP");
        columns.put("status", "VARCHAR(30)");
        columns.put("returned_at", "TIMESTAMP");
        columns.put("return_condition", "VARCHAR(1000)");
        columns.put("notes", "VARCHAR(2000)");
        columns.put("client_id", "BIGINT");
        columns.put("horse_id", "BIGINT");
        columns.put("equipment_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("client_id", "client");
        keys.put("horse_id", "horse");
        keys.put("equipment_id", "equipment");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, Rental rental) throws SQLException {
        JdbcMapperSupport.setTimestamp(ps, 1, rental.getStartAt());
        JdbcMapperSupport.setTimestamp(ps, 2, rental.getEndAt());
        JdbcMapperSupport.setEnum(ps, 3, rental.getStatus());
        JdbcMapperSupport.setTimestamp(ps, 4, rental.getReturnedAt());
        ps.setString(5, rental.getReturnCondition());
        ps.setString(6, rental.getNotes());
        JdbcMapperSupport.setEntityId(ps, 7, rental.getClient());
        JdbcMapperSupport.setEntityId(ps, 8, rental.getHorse());
        JdbcMapperSupport.setEntityId(ps, 9, rental.getEquipment());
    }

    @Override
    public Rental map(ResultSet rs) throws SQLException {
        Rental rental = new Rental();
        rental.setId(rs.getLong(ID_COLUMN));
        rental.setStartAt(JdbcMapperSupport.getTimestamp(rs, "start_at"));
        rental.setEndAt(JdbcMapperSupport.getTimestamp(rs, "end_at"));
        rental.setStatus(JdbcMapperSupport.getEnum(rs, "status", RentalStatus.class));
        rental.setReturnedAt(JdbcMapperSupport.getTimestamp(rs, "returned_at"));
        rental.setReturnCondition(rs.getString("return_condition"));
        rental.setNotes(rs.getString("notes"));
        rental.setClient(JdbcMapperSupport.getEntity(rs, "client_id", id -> {
            Client client = new Client();
            client.setId(id);
            return client;
        }));
        rental.setHorse(JdbcMapperSupport.getEntity(rs, "horse_id", id -> {
            Horse horse = new Horse();
            horse.setId(id);
            return horse;
        }));
        rental.setEquipment(JdbcMapperSupport.getEntity(rs, "equipment_id", id -> {
            Equipment equipment = new Equipment();
            equipment.setId(id);
            return equipment;
        }));
        return rental;
    }
}
