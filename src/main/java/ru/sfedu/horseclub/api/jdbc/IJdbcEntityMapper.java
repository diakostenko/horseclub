package ru.sfedu.horseclub.api.jdbc;

import ru.sfedu.horseclub.model.LongIdentifiable;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public interface IJdbcEntityMapper<T extends LongIdentifiable> {
    String ID_COLUMN = "id";
    String getTableName();
    Map<String, String> getColumns();

    default Map<String, String> getForeignKeys() {
        return Collections.emptyMap();
    }

    /**
     * @return списки связанных сущностей, хранящиеся в таблицах связей
     */
    default List<JdbcLink<T>> getLinks() {
        return Collections.emptyList();
    }

    void bind(PreparedStatement ps, T entity) throws SQLException;
    T map(ResultSet rs) throws SQLException;
}