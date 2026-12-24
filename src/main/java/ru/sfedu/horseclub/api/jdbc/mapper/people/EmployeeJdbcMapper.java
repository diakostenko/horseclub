package ru.sfedu.horseclub.api.jdbc.mapper.people;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.people.ContractType;
import ru.sfedu.horseclub.model.people.Employee;
import ru.sfedu.horseclub.model.people.EmploymentStatus;
import ru.sfedu.horseclub.model.people.Person;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class EmployeeJdbcMapper implements IJdbcEntityMapper<Employee> {
    @Override
    public String getTableName() { return "employee"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("job_title", "VARCHAR(100)");
        columns.put("hired_on", "DATE");
        columns.put("employment_status", "VARCHAR(30)");
        columns.put("contract_type", "VARCHAR(30)");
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
    public void bind(PreparedStatement ps, Employee employee) throws SQLException {
        ps.setString(1, employee.getJobTitle());
        JdbcMapperSupport.setDate(ps, 2, employee.getHiredOn());
        JdbcMapperSupport.setEnum(ps, 3, employee.getEmploymentStatus());
        JdbcMapperSupport.setEnum(ps, 4, employee.getContractType());
        JdbcMapperSupport.setEntityId(ps, 5, employee.getPerson());
    }

    @Override
    public Employee map(ResultSet rs) throws SQLException {
        Employee employee = new Employee();
        employee.setId(rs.getLong(ID_COLUMN));
        employee.setJobTitle(rs.getString("job_title"));
        employee.setHiredOn(JdbcMapperSupport.getDate(rs, "hired_on"));
        employee.setEmploymentStatus(
                JdbcMapperSupport.getEnum(rs, "employment_status", EmploymentStatus.class));
        employee.setContractType(JdbcMapperSupport.getEnum(rs, "contract_type", ContractType.class));
        employee.setPerson(JdbcMapperSupport.getEntity(rs, "person_id", id -> {
            Person person = new Person();
            person.setId(id);
            return person;
        }));
        return employee;
    }
}
