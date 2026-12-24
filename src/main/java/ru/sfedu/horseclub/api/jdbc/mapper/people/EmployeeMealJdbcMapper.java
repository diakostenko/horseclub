package ru.sfedu.horseclub.api.jdbc.mapper.people;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.people.Employee;
import ru.sfedu.horseclub.model.people.EmployeeMeal;
import ru.sfedu.horseclub.model.people.MealType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class EmployeeMealJdbcMapper implements IJdbcEntityMapper<EmployeeMeal> {
    @Override
    public String getTableName() { return "employee_meal"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("meal_date", "DATE");
        columns.put("meal_time", "TIME");
        columns.put("meal_type", "VARCHAR(30)");
        columns.put("menu_description", "VARCHAR(2000)");
        columns.put("dietary_notes", "VARCHAR(2000)");
        columns.put("employee_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("employee_id", "employee");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, EmployeeMeal meal) throws SQLException {
        JdbcMapperSupport.setDate(ps, 1, meal.getMealDate());
        JdbcMapperSupport.setTime(ps, 2, meal.getMealTime());
        JdbcMapperSupport.setEnum(ps, 3, meal.getMealType());
        ps.setString(4, meal.getMenuDescription());
        ps.setString(5, meal.getDietaryNotes());
        JdbcMapperSupport.setEntityId(ps, 6, meal.getEmployee());
    }

    @Override
    public EmployeeMeal map(ResultSet rs) throws SQLException {
        EmployeeMeal meal = new EmployeeMeal();
        meal.setId(rs.getLong(ID_COLUMN));
        meal.setMealDate(JdbcMapperSupport.getDate(rs, "meal_date"));
        meal.setMealTime(JdbcMapperSupport.getTime(rs, "meal_time"));
        meal.setMealType(JdbcMapperSupport.getEnum(rs, "meal_type", MealType.class));
        meal.setMenuDescription(rs.getString("menu_description"));
        meal.setDietaryNotes(rs.getString("dietary_notes"));
        meal.setEmployee(JdbcMapperSupport.getEntity(rs, "employee_id", id -> {
            Employee employee = new Employee();
            employee.setId(id);
            return employee;
        }));
        return meal;
    }
}
