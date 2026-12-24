package ru.sfedu.horseclub.api.jdbc.mapper.people;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.people.Instructor;
import ru.sfedu.horseclub.model.people.Person;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class InstructorJdbcMapper implements IJdbcEntityMapper<Instructor> {
    @Override
    public String getTableName() { return "instructor"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("qualification", "VARCHAR(200)");
        columns.put("specialties", "VARCHAR(4000)");
        columns.put("certificate_number", "VARCHAR(100)");
        columns.put("active_since", "DATE");
        columns.put("maximum_group_size", "INTEGER");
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
    public void bind(PreparedStatement ps, Instructor instructor) throws SQLException {
        ps.setString(1, instructor.getQualification());
        JdbcMapperSupport.setStringList(ps, 2, instructor.getSpecialties());
        ps.setString(3, instructor.getCertificateNumber());
        JdbcMapperSupport.setDate(ps, 4, instructor.getActiveSince());
        JdbcMapperSupport.setInteger(ps, 5, instructor.getMaximumGroupSize());
        JdbcMapperSupport.setEntityId(ps, 6, instructor.getPerson());
    }

    @Override
    public Instructor map(ResultSet rs) throws SQLException {
        Instructor instructor = new Instructor();
        instructor.setId(rs.getLong(ID_COLUMN));
        instructor.setQualification(rs.getString("qualification"));
        instructor.setSpecialties(JdbcMapperSupport.getStringList(rs, "specialties"));
        instructor.setCertificateNumber(rs.getString("certificate_number"));
        instructor.setActiveSince(JdbcMapperSupport.getDate(rs, "active_since"));
        instructor.setMaximumGroupSize(JdbcMapperSupport.getInteger(rs, "maximum_group_size"));
        instructor.setPerson(JdbcMapperSupport.getEntity(rs, "person_id", id -> {
            Person person = new Person();
            person.setId(id);
            return person;
        }));
        return instructor;
    }
}
