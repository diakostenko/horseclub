package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.ArenaStatus;
import ru.sfedu.horseclub.model.lessons.ArenaType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ArenaJdbcMapper implements IJdbcEntityMapper<Arena> {
    @Override
    public String getTableName() { return "arena"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("name", "VARCHAR(100)");
        columns.put("arena_type", "VARCHAR(30)");
        columns.put("surface", "VARCHAR(100)");
        columns.put("length_meters", "DOUBLE");
        columns.put("width_meters", "DOUBLE");
        columns.put("covered", "BOOLEAN");
        columns.put("status", "VARCHAR(30)");
        columns.put("lighting_available", "BOOLEAN");
        return columns;
    }

    @Override
    public void bind(PreparedStatement ps, Arena arena) throws SQLException {
        ps.setString(1, arena.getName());
        JdbcMapperSupport.setEnum(ps, 2, arena.getArenaType());
        ps.setString(3, arena.getSurface());
        JdbcMapperSupport.setDouble(ps, 4, arena.getLengthMeters());
        JdbcMapperSupport.setDouble(ps, 5, arena.getWidthMeters());
        JdbcMapperSupport.setBoolean(ps, 6, arena.isCovered());
        JdbcMapperSupport.setEnum(ps, 7, arena.getStatus());
        JdbcMapperSupport.setBoolean(ps, 8, arena.isLightingAvailable());
    }

    @Override
    public Arena map(ResultSet rs) throws SQLException {
        Arena arena = new Arena();
        arena.setId(rs.getLong(ID_COLUMN));
        arena.setName(rs.getString("name"));
        arena.setArenaType(JdbcMapperSupport.getEnum(rs, "arena_type", ArenaType.class));
        arena.setSurface(rs.getString("surface"));
        arena.setLengthMeters(JdbcMapperSupport.getDouble(rs, "length_meters"));
        arena.setWidthMeters(JdbcMapperSupport.getDouble(rs, "width_meters"));
        arena.setCovered(JdbcMapperSupport.getBoolean(rs, "covered"));
        arena.setStatus(JdbcMapperSupport.getEnum(rs, "status", ArenaStatus.class));
        arena.setLightingAvailable(JdbcMapperSupport.getBoolean(rs, "lighting_available"));
        return arena;
    }
}
