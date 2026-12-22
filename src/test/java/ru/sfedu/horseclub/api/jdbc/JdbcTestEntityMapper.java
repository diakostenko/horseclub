package ru.sfedu.horseclub.api.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class JdbcTestEntityMapper implements IJdbcEntityMapper<JdbcTestEntity> {
    public String getTableName() { return "jdbc_test_entity"; }

    public Map<String, String> getColumns() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("title", "VARCHAR(100) NOT NULL");
        m.put("quantity", "INT");
        return m;
    }
    public void bind(PreparedStatement ps, JdbcTestEntity e) throws SQLException {
        ps.setString(1, e.getTitle());
        ps.setInt(2, e.getQuantity());
    }
    public JdbcTestEntity map(ResultSet rs) throws SQLException {
        return new JdbcTestEntity(rs.getLong(ID_COLUMN), rs.getString("title"), rs.getInt("quantity"));
    }
}
