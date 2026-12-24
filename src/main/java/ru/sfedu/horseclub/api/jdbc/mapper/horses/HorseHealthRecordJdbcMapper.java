package ru.sfedu.horseclub.api.jdbc.mapper.horses;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.horses.HealthEventType;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseHealthRecord;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class HorseHealthRecordJdbcMapper implements IJdbcEntityMapper<HorseHealthRecord> {
    @Override
    public String getTableName() { return "horse_health_record"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("recorded_on", "DATE");
        columns.put("event_type", "VARCHAR(30)");
        columns.put("description", "VARCHAR(4000)");
        columns.put("practitioner_name", "VARCHAR(200)");
        columns.put("follow_up_date", "DATE");
        columns.put("outcome", "VARCHAR(4000)");
        columns.put("horse_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("horse_id", "horse");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, HorseHealthRecord record) throws SQLException {
        JdbcMapperSupport.setDate(ps, 1, record.getRecordedOn());
        JdbcMapperSupport.setEnum(ps, 2, record.getEventType());
        ps.setString(3, record.getDescription());
        ps.setString(4, record.getPractitionerName());
        JdbcMapperSupport.setDate(ps, 5, record.getFollowUpDate());
        ps.setString(6, record.getOutcome());
        JdbcMapperSupport.setEntityId(ps, 7, record.getHorse());
    }

    @Override
    public HorseHealthRecord map(ResultSet rs) throws SQLException {
        HorseHealthRecord record = new HorseHealthRecord();
        record.setId(rs.getLong(ID_COLUMN));
        record.setRecordedOn(JdbcMapperSupport.getDate(rs, "recorded_on"));
        record.setEventType(JdbcMapperSupport.getEnum(rs, "event_type", HealthEventType.class));
        record.setDescription(rs.getString("description"));
        record.setPractitionerName(rs.getString("practitioner_name"));
        record.setFollowUpDate(JdbcMapperSupport.getDate(rs, "follow_up_date"));
        record.setOutcome(rs.getString("outcome"));
        record.setHorse(JdbcMapperSupport.getEntity(rs, "horse_id", id -> {
            Horse horse = new Horse();
            horse.setId(id);
            return horse;
        }));
        return record;
    }
}
