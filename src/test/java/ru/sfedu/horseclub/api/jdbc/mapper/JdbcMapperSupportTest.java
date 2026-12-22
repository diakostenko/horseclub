package ru.sfedu.horseclub.api.jdbc.mapper;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.model.horses.Stall;

import java.sql.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Collections;

import static ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport.*;
import static org.junit.Assert.*;

public class JdbcMapperSupportTest {
    private Connection connection;

    private interface Binder { void bind(PreparedStatement ps) throws SQLException; }
    private interface Reader<R> { R read(ResultSet rs) throws SQLException; }

    @Before
    public void setUp() throws SQLException {
        connection = DriverManager.getConnection("jdbc:hsqldb:mem:support_test", "SA", "");
        try (Statement st = connection.createStatement()) {
            st.execute("CREATE TABLE support_test (id BIGINT PRIMARY KEY, c_long BIGINT, c_int INT, "
                    + "c_double DOUBLE, c_bool BOOLEAN, c_date DATE, c_time TIME, c_ts TIMESTAMP, "
                    + "c_decimal DECIMAL(10,2), c_text VARCHAR(500))");
        }
    }

    @After
    public void tearDown() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("DROP TABLE IF EXISTS support_test");
        }
        connection.close();
    }

    private <R> R roundTrip(String column, Binder binder, Reader<R> reader) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO support_test (id, " + column + ") VALUES (1, ?)")) {
            binder.bind(ps);
            ps.executeUpdate();
        }
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM support_test WHERE id = 1")) {
            assertTrue(rs.next());
            return reader.read(rs);
        }
    }

    @Test
    public void testLongValue() throws SQLException {
        assertEquals(Long.valueOf(5L), roundTrip("c_long", ps -> setLong(ps, 1, 5L), rs -> getLong(rs, "c_long")));
    }
    @Test public void testLongNull() throws SQLException {
        assertNull(roundTrip("c_long", ps -> setLong(ps, 1, null), rs -> getLong(rs, "c_long")));
    }

    @Test public void testIntegerValue() throws SQLException {
        assertEquals(Integer.valueOf(42),
                roundTrip("c_int", ps -> setInteger(ps, 1, 42), rs -> getInteger(rs, "c_int")));
    }
    @Test public void testIntegerNull() throws SQLException {
        assertNull(roundTrip("c_int", ps -> setInteger(ps, 1, null), rs -> getInteger(rs, "c_int")));
    }

    @Test public void testDoubleValue() throws SQLException {
        assertEquals(Double.valueOf(155.5),
                roundTrip("c_double", ps -> setDouble(ps, 1, 155.5), rs -> getDouble(rs, "c_double")));
    }
    @Test public void testDoubleNull() throws SQLException {
        assertNull(roundTrip("c_double", ps -> setDouble(ps, 1, null), rs -> getDouble(rs, "c_double")));
    }

    @Test public void testBooleanValue() throws SQLException {
        assertEquals(Boolean.TRUE,
                roundTrip("c_bool", ps -> setBoolean(ps, 1, true), rs -> getBoolean(rs, "c_bool")));
    }
    @Test public void testBooleanNull() throws SQLException {
        assertNull(roundTrip("c_bool", ps -> setBoolean(ps, 1, null), rs -> getBoolean(rs, "c_bool")));
    }

    @Test public void testDateValue() throws SQLException {
        LocalDate d = LocalDate.of(2018, 5, 1);
        assertEquals(d, roundTrip("c_date", ps -> setDate(ps, 1, d), rs -> getDate(rs, "c_date")));
    }
    @Test public void testDateNull() throws SQLException {
        assertNull(roundTrip("c_date", ps -> setDate(ps, 1, null), rs -> getDate(rs, "c_date")));
    }

    @Test public void testTimeValue() throws SQLException {
        LocalTime time = LocalTime.of(9, 30);
        assertEquals(time, roundTrip("c_time", ps -> setTime(ps, 1, time), rs -> getTime(rs, "c_time")));
    }
    @Test public void testTimeNull() throws SQLException {
        assertNull(roundTrip("c_time", ps -> setTime(ps, 1, null), rs -> getTime(rs, "c_time")));
    }

    @Test public void testTimestampValue() throws SQLException {
        LocalDateTime timestamp = LocalDateTime.of(2026, 1, 1, 10, 0);
        assertEquals(timestamp,
                roundTrip("c_ts", ps -> setTimestamp(ps, 1, timestamp), rs -> getTimestamp(rs, "c_ts")));
    }
    @Test public void testTimestampNull() throws SQLException {
        assertNull(roundTrip("c_ts", ps -> setTimestamp(ps, 1, null), rs -> getTimestamp(rs, "c_ts")));
    }

    @Test public void testBigDecimalValue() throws SQLException {
        BigDecimal value = new BigDecimal("12.50");
        assertEquals(value,
                roundTrip("c_decimal", ps -> ps.setBigDecimal(1, value), rs -> getBigDecimal(rs, "c_decimal")));
    }
    @Test public void testBigDecimalNull() throws SQLException {
        assertNull(roundTrip("c_decimal", ps -> ps.setBigDecimal(1, null), rs -> getBigDecimal(rs, "c_decimal")));
    }

    @Test public void testEnumValue() throws SQLException {
        assertEquals(DayOfWeek.MONDAY,
                roundTrip("c_text", ps -> setEnum(ps, 1, DayOfWeek.MONDAY), rs -> getEnum(rs, "c_text", DayOfWeek.class)));
    }
    @Test public void testEnumNull() throws SQLException {
        assertNull(roundTrip("c_text", ps -> setEnum(ps, 1, null), rs -> getEnum(rs, "c_text", DayOfWeek.class)));
    }
    @Test(expected = SQLException.class)
    public void testEnumUnknownValue() throws SQLException {
        roundTrip("c_text", ps -> ps.setString(1, "FUNDAY"), rs -> getEnum(rs, "c_text", DayOfWeek.class));
    }

    @Test public void testEntityValue() throws SQLException {
        Stall ref = new Stall();
        ref.setId(7L);
        Stall loaded = roundTrip("c_long", ps -> setEntityId(ps, 1, ref),
                rs -> getEntity(rs, "c_long", id -> {
                    Stall stall = new Stall();
                    stall.setId(id);
                    return stall;
                }));
        assertEquals(Long.valueOf(7L), loaded.getId());
    }
    @Test public void testEntityNull() throws SQLException {
        assertNull(roundTrip("c_long", ps -> setEntityId(ps, 1, null),
                rs -> getEntity(rs, "c_long", id -> {
                    Stall stall = new Stall();
                    stall.setId(id);
                    return stall;
                })));
    }

    @Test public void testStringListValue() throws SQLException {
        List<String> v = Arrays.asList("a", "b");
        assertEquals(v, roundTrip("c_text", ps -> setStringList(ps, 1, v), rs -> getStringList(rs, "c_text")));
    }
    @Test public void testStringListNull() throws SQLException {
        assertNull(roundTrip("c_text", ps -> setStringList(ps, 1, null), rs -> getStringList(rs, "c_text")));
    }
    @Test(expected = SQLException.class)
    public void testStringListInvalidJson() throws SQLException {
        roundTrip("c_text", ps -> ps.setString(1, "not json"), rs -> getStringList(rs, "c_text"));
    }

    @Test public void testLocalTimeListValue() throws SQLException {
        List<LocalTime> times = Arrays.asList(LocalTime.of(9, 30), LocalTime.of(13, 45));
        assertEquals(times, roundTrip("c_text", ps -> setLocalTimeList(ps, 1, times),
                rs -> getLocalTimeList(rs, "c_text")));
    }
    @Test public void testLocalTimeListNull() throws SQLException {
        assertNull(roundTrip("c_text", ps -> setLocalTimeList(ps, 1, null), rs -> getLocalTimeList(rs, "c_text")));
    }
    @Test(expected = SQLException.class)
    public void testLocalTimeListInvalidValue() throws SQLException {
        roundTrip("c_text", ps -> ps.setString(1, "[\"25:99\"]"), rs -> getLocalTimeList(rs, "c_text"));
    }

    @Test public void testDoubleMapValue() throws SQLException {
        Map<String, Double> values = Collections.singletonMap("a", 1.5);
        assertEquals(values, roundTrip("c_text", ps -> setDoubleMap(ps, 1, values),
                rs -> getDoubleMap(rs, "c_text")));
    }
    @Test public void testDoubleMapNull() throws SQLException {
        assertNull(roundTrip("c_text", ps -> setDoubleMap(ps, 1, null), rs -> getDoubleMap(rs, "c_text")));
    }
    @Test(expected = SQLException.class)
    public void testDoubleMapInvalidJson() throws SQLException {
        roundTrip("c_text", ps -> ps.setString(1, "not json"), rs -> getDoubleMap(rs, "c_text"));
    }
}