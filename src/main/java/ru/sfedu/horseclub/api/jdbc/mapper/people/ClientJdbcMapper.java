package ru.sfedu.horseclub.api.jdbc.mapper.people;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.common.RidingLevel;
import ru.sfedu.horseclub.model.common.TrainingDiscipline;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.ClientStatus;
import ru.sfedu.horseclub.model.people.Person;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ClientJdbcMapper implements IJdbcEntityMapper<Client> {
    @Override
    public String getTableName() { return "client"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("member_since", "DATE");
        columns.put("status", "VARCHAR(30)");
        columns.put("experience_level", "VARCHAR(30)");
        columns.put("preferred_discipline", "VARCHAR(30)");
        columns.put("riding_goals", "VARCHAR(2000)");
        columns.put("person_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("person_id", "person");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, Client client) throws SQLException {
        JdbcMapperSupport.setDate(ps, 1, client.getMemberSince());
        JdbcMapperSupport.setEnum(ps, 2, client.getStatus());
        JdbcMapperSupport.setEnum(ps, 3, client.getExperienceLevel());
        JdbcMapperSupport.setEnum(ps, 4, client.getPreferredDiscipline());
        ps.setString(5, client.getRidingGoals());
        JdbcMapperSupport.setEntityId(ps, 6, client.getPerson());
    }

    @Override
    public Client map(ResultSet rs) throws SQLException {
        Client client = new Client();
        client.setId(rs.getLong(ID_COLUMN));
        client.setMemberSince(JdbcMapperSupport.getDate(rs, "member_since"));
        client.setStatus(JdbcMapperSupport.getEnum(rs, "status", ClientStatus.class));
        client.setExperienceLevel(JdbcMapperSupport.getEnum(rs, "experience_level", RidingLevel.class));
        client.setPreferredDiscipline(
                JdbcMapperSupport.getEnum(rs, "preferred_discipline", TrainingDiscipline.class));
        client.setRidingGoals(rs.getString("riding_goals"));
        client.setPerson(JdbcMapperSupport.getEntity(rs, "person_id", id -> {
            Person person = new Person();
            person.setId(id);
            return person;
        }));
        return client;
    }
}
