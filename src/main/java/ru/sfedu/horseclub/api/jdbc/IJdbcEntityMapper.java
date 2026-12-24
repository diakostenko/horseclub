package ru.sfedu.horseclub.api.jdbc;

import ru.sfedu.horseclub.model.LongIdentifiable;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.Map;

public interface IJdbcEntityMapper<T extends LongIdentifiable> {
    String ID_COLUMN = "id";
    String getTableName();
    Map<String, String> getColumns();

    default Map<String, String> getForeignKeys() {
        return Collections.emptyMap();
    }

    void bind(PreparedStatement ps, T entity) throws SQLException;
    T map(ResultSet rs) throws SQLException;
}