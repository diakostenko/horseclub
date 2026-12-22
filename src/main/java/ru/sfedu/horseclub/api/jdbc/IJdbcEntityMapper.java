package ru.sfedu.horseclub.api.jdbc;

import ru.sfedu.horseclub.model.LongIdentifiable;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

public interface IJdbcEntityMapper<T extends LongIdentifiable> {
    String ID_COLUMN = "id";
    String getTableName();
    Map<String, String> getColumns();
    void bind(PreparedStatement ps, T entity) throws SQLException;
    T map(ResultSet rs) throws SQLException;
}