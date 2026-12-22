package ru.sfedu.horseclub.api.jdbc.mapper.people;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.people.Person;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class PersonJdbcMapper implements IJdbcEntityMapper<Person> {
    @Override
    public String getTableName() { return "person"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("first_name", "VARCHAR(100)");
        columns.put("last_name", "VARCHAR(100)");
        columns.put("birth_date", "DATE");
        columns.put("phone", "VARCHAR(50)");
        columns.put("email", "VARCHAR(254)");
        columns.put("mailing_address", "VARCHAR(1000)");
        return columns;
    }

    @Override
    public void bind(PreparedStatement ps, Person person) throws SQLException {
        ps.setString(1, person.getFirstName());
        ps.setString(2, person.getLastName());
        JdbcMapperSupport.setDate(ps, 3, person.getBirthDate());
        ps.setString(4, person.getPhone());
        ps.setString(5, person.getEmail());
        ps.setString(6, person.getMailingAddress());
    }

    @Override
    public Person map(ResultSet rs) throws SQLException {
        Person person = new Person();
        person.setId(rs.getLong(ID_COLUMN));
        person.setFirstName(rs.getString("first_name"));
        person.setLastName(rs.getString("last_name"));
        person.setBirthDate(JdbcMapperSupport.getDate(rs, "birth_date"));
        person.setPhone(rs.getString("phone"));
        person.setEmail(rs.getString("email"));
        person.setMailingAddress(rs.getString("mailing_address"));
        return person;
    }
}
