package ru.sfedu.horseclub.api.jdbc.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import ru.sfedu.horseclub.model.LongIdentifiable;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public final class JdbcMapperSupport {
    private static final ObjectMapper JSON = new ObjectMapper();

    private JdbcMapperSupport() {
    }

    public static void setLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) ps.setNull(index, Types.BIGINT);
        else ps.setLong(index, value);
    }

    public static void setEntityId(PreparedStatement ps, int index, LongIdentifiable value) throws SQLException {
        setLong(ps, index, value == null ? null : value.getId());
    }

    public static void setInteger(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) ps.setNull(index, Types.INTEGER);
        else ps.setInt(index, value);
    }

    public static void setDouble(PreparedStatement ps, int index, Double value) throws SQLException {
        if (value == null) ps.setNull(index, Types.DOUBLE);
        else ps.setDouble(index, value);
    }

    public static void setBoolean(PreparedStatement ps, int index, Boolean value) throws SQLException {
        if (value == null) ps.setNull(index, Types.BOOLEAN);
        else ps.setBoolean(index, value);
    }

    public static void setDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        ps.setDate(index, value == null ? null : Date.valueOf(value));
    }

    public static void setTime(PreparedStatement ps, int index, LocalTime value) throws SQLException {
        ps.setTime(index, value == null ? null : Time.valueOf(value));
    }

    public static void setTimestamp(PreparedStatement ps, int index, LocalDateTime value) throws SQLException {
        ps.setTimestamp(index, value == null ? null : Timestamp.valueOf(value));
    }

    public static void setEnum(PreparedStatement ps, int index, Enum<?> value) throws SQLException {
        ps.setString(index, value == null ? null : value.name());
    }

    public static void setStringList(PreparedStatement ps, int index, List<String> value) throws SQLException {
        setJson(ps, index, value);
    }

    public static void setLocalTimeList(PreparedStatement ps, int index, List<LocalTime> value)
            throws SQLException {
        setJson(ps, index, value == null ? null : value.stream().map(LocalTime::toString).collect(
                java.util.stream.Collectors.toList()));
    }

    public static void setDoubleMap(PreparedStatement ps, int index, Map<String, Double> value)
            throws SQLException {
        setJson(ps, index, value);
    }

    private static void setJson(PreparedStatement ps, int index, Object value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
            return;
        }
        try {
            ps.setString(index, JSON.writeValueAsString(value));
        } catch (JsonProcessingException e) {
            throw new SQLException("Cannot serialize JSON value", e);
        }
    }

    public static Long getLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    public static Integer getInteger(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    public static Double getDouble(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
    }

    public static Boolean getBoolean(ResultSet rs, String column) throws SQLException {
        boolean value = rs.getBoolean(column);
        return rs.wasNull() ? null : value;
    }

    public static LocalDate getDate(ResultSet rs, String column) throws SQLException {
        Date value = rs.getDate(column);
        return value == null ? null : value.toLocalDate();
    }

    public static LocalTime getTime(ResultSet rs, String column) throws SQLException {
        Time value = rs.getTime(column);
        return value == null ? null : value.toLocalTime();
    }

    public static LocalDateTime getTimestamp(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    public static BigDecimal getBigDecimal(ResultSet rs, String column) throws SQLException {
        return rs.getBigDecimal(column);
    }

    public static <E extends Enum<E>> E getEnum(ResultSet rs, String column, Class<E> enumType)
            throws SQLException {
        String value = rs.getString(column);
        return value == null ? null : Enum.valueOf(enumType, value);
    }

    public static <E extends LongIdentifiable> E getEntity(ResultSet rs, String column, EntityFactory<E> factory)
            throws SQLException {
        Long id = getLong(rs, column);
        if (id == null) return null;
        E entity = factory.create();
        try {
            entity.getClass().getMethod("setId", Long.class).invoke(entity, id);
        } catch (IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new SQLException("Cannot set ID on " + entity.getClass().getName(), e);
        }
        return entity;
    }

    public static List<String> getStringList(ResultSet rs, String column) throws SQLException {
        return getJson(rs, column, new TypeReference<List<String>>() { });
    }

    public static List<LocalTime> getLocalTimeList(ResultSet rs, String column) throws SQLException {
        List<String> values = getStringList(rs, column);
        if (values == null) return null;
        try {
            return values.stream().map(LocalTime::parse).collect(java.util.stream.Collectors.toList());
        } catch (java.time.format.DateTimeParseException e) {
            throw new SQLException("Cannot deserialize time list from " + column, e);
        }
    }

    public static Map<String, Double> getDoubleMap(ResultSet rs, String column) throws SQLException {
        return getJson(rs, column, new TypeReference<Map<String, Double>>() { });
    }

    private static <T> T getJson(ResultSet rs, String column, TypeReference<T> type) throws SQLException {
        String value = rs.getString(column);
        if (value == null) return null;
        try {
            return JSON.readValue(value, type);
        } catch (IOException e) {
            throw new SQLException("Cannot deserialize JSON from " + column, e);
        }
    }

    public interface EntityFactory<E extends LongIdentifiable> {
        E create();
    }
}
