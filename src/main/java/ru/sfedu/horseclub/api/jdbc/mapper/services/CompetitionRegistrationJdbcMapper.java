package ru.sfedu.horseclub.api.jdbc.mapper.services;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.services.Competition;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.services.RegistrationStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class CompetitionRegistrationJdbcMapper implements IJdbcEntityMapper<CompetitionRegistration> {
    @Override
    public String getTableName() { return "competition_registration"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("registered_at", "TIMESTAMP");
        columns.put("category", "VARCHAR(100)");
        columns.put("status", "VARCHAR(30)");
        columns.put("result_placement", "INTEGER");
        columns.put("score", "DOUBLE");
        columns.put("competition_id", "BIGINT");
        columns.put("client_id", "BIGINT");
        columns.put("horse_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("competition_id", "competition");
        keys.put("client_id", "client");
        keys.put("horse_id", "horse");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, CompetitionRegistration registration) throws SQLException {
        JdbcMapperSupport.setTimestamp(ps, 1, registration.getRegisteredAt());
        ps.setString(2, registration.getCategory());
        JdbcMapperSupport.setEnum(ps, 3, registration.getStatus());
        JdbcMapperSupport.setInteger(ps, 4, registration.getResultPlacement());
        JdbcMapperSupport.setDouble(ps, 5, registration.getScore());
        JdbcMapperSupport.setEntityId(ps, 6, registration.getCompetition());
        JdbcMapperSupport.setEntityId(ps, 7, registration.getClient());
        JdbcMapperSupport.setEntityId(ps, 8, registration.getHorse());
    }

    @Override
    public CompetitionRegistration map(ResultSet rs) throws SQLException {
        CompetitionRegistration registration = new CompetitionRegistration();
        registration.setId(rs.getLong(ID_COLUMN));
        registration.setRegisteredAt(JdbcMapperSupport.getTimestamp(rs, "registered_at"));
        registration.setCategory(rs.getString("category"));
        registration.setStatus(JdbcMapperSupport.getEnum(rs, "status", RegistrationStatus.class));
        registration.setResultPlacement(JdbcMapperSupport.getInteger(rs, "result_placement"));
        registration.setScore(JdbcMapperSupport.getDouble(rs, "score"));
        registration.setCompetition(JdbcMapperSupport.getEntity(rs, "competition_id", id -> {
            Competition competition = new Competition();
            competition.setId(id);
            return competition;
        }));
        registration.setClient(JdbcMapperSupport.getEntity(rs, "client_id", id -> {
            Client client = new Client();
            client.setId(id);
            return client;
        }));
        registration.setHorse(JdbcMapperSupport.getEntity(rs, "horse_id", id -> {
            Horse horse = new Horse();
            horse.setId(id);
            return horse;
        }));
        return registration;
    }
}
