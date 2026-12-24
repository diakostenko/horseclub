package ru.sfedu.horseclub.api.jdbc.mapper.people;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Person;
import ru.sfedu.horseclub.model.people.ResponsiblePerson;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ResponsiblePersonJdbcMapper implements IJdbcEntityMapper<ResponsiblePerson> {
    @Override
    public String getTableName() { return "responsible_person"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("relationship_to_client", "VARCHAR(100)");
        columns.put("authorized_pickup", "BOOLEAN");
        columns.put("valid_from", "DATE");
        columns.put("valid_until", "DATE");
        columns.put("person_id", "BIGINT");
        columns.put("client_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("person_id", "person");
        keys.put("client_id", "client");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, ResponsiblePerson responsible) throws SQLException {
        ps.setString(1, responsible.getRelationshipToClient());
        JdbcMapperSupport.setBoolean(ps, 2, responsible.isAuthorizedPickup());
        JdbcMapperSupport.setDate(ps, 3, responsible.getValidFrom());
        JdbcMapperSupport.setDate(ps, 4, responsible.getValidUntil());
        JdbcMapperSupport.setEntityId(ps, 5, responsible.getPerson());
        JdbcMapperSupport.setEntityId(ps, 6, responsible.getClient());
    }

    @Override
    public ResponsiblePerson map(ResultSet rs) throws SQLException {
        ResponsiblePerson responsible = new ResponsiblePerson();
        responsible.setId(rs.getLong(ID_COLUMN));
        responsible.setRelationshipToClient(rs.getString("relationship_to_client"));
        responsible.setAuthorizedPickup(JdbcMapperSupport.getBoolean(rs, "authorized_pickup"));
        responsible.setValidFrom(JdbcMapperSupport.getDate(rs, "valid_from"));
        responsible.setValidUntil(JdbcMapperSupport.getDate(rs, "valid_until"));
        responsible.setPerson(JdbcMapperSupport.getEntity(rs, "person_id", id -> {
            Person person = new Person();
            person.setId(id);
            return person;
        }));
        responsible.setClient(JdbcMapperSupport.getEntity(rs, "client_id", id -> {
            Client client = new Client();
            client.setId(id);
            return client;
        }));
        return responsible;
    }
}
