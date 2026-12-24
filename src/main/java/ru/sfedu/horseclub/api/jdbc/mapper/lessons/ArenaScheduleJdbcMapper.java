package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.ArenaSchedule;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.time.DayOfWeek;

public class ArenaScheduleJdbcMapper implements IJdbcEntityMapper<ArenaSchedule> {
    @Override
    public String getTableName() { return "arena_schedule"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("day_of_week", "VARCHAR(20)");
        columns.put("start_time", "TIME");
        columns.put("end_time", "TIME");
        columns.put("valid_from", "DATE");
        columns.put("valid_until", "DATE");
        columns.put("notes", "VARCHAR(2000)");
        columns.put("arena_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("arena_id", "arena");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, ArenaSchedule schedule) throws SQLException {
        JdbcMapperSupport.setEnum(ps, 1, schedule.getDayOfWeek());
        JdbcMapperSupport.setTime(ps, 2, schedule.getStartTime());
        JdbcMapperSupport.setTime(ps, 3, schedule.getEndTime());
        JdbcMapperSupport.setDate(ps, 4, schedule.getValidFrom());
        JdbcMapperSupport.setDate(ps, 5, schedule.getValidUntil());
        ps.setString(6, schedule.getNotes());
        JdbcMapperSupport.setEntityId(ps, 7, schedule.getArena());
    }

    @Override
    public ArenaSchedule map(ResultSet rs) throws SQLException {
        ArenaSchedule schedule = new ArenaSchedule();
        schedule.setId(rs.getLong(ID_COLUMN));
        schedule.setDayOfWeek(JdbcMapperSupport.getEnum(rs, "day_of_week", DayOfWeek.class));
        schedule.setStartTime(JdbcMapperSupport.getTime(rs, "start_time"));
        schedule.setEndTime(JdbcMapperSupport.getTime(rs, "end_time"));
        schedule.setValidFrom(JdbcMapperSupport.getDate(rs, "valid_from"));
        schedule.setValidUntil(JdbcMapperSupport.getDate(rs, "valid_until"));
        schedule.setNotes(rs.getString("notes"));
        schedule.setArena(JdbcMapperSupport.getEntity(rs, "arena_id", id -> {
            Arena arena = new Arena();
            arena.setId(id);
            return arena;
        }));
        return schedule;
    }
}
