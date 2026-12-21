package ru.sfedu.horseclub.api.jdbc.mapper.horses;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseSex;
import ru.sfedu.horseclub.model.horses.HorseTrainingLevel;
import ru.sfedu.horseclub.model.horses.HorseWorkStatus;
import ru.sfedu.horseclub.model.horses.Stall;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Map;

public class HorseJdbcMapper implements IJdbcEntityMapper<Horse> {
    public String getTableName() { return "horse"; }

    public Map<String, String> getColumns() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("registered_name", "VARCHAR(100) NOT NULL");
        m.put("birth_date", "DATE");
        m.put("breed", "VARCHAR(100)");
        m.put("sex", "VARCHAR(20)");
        m.put("coat_color", "VARCHAR(100)");
        m.put("height_at_withers_cm", "DOUBLE");
        m.put("registration_number", "VARCHAR(100)");
        m.put("training_level", "VARCHAR(20)");
        m.put("work_status", "VARCHAR(20)");
        m.put("current_stall_id", "BIGINT");
        return m;
    }

    public void bind(PreparedStatement ps, Horse h) throws SQLException {
        ps.setString(1, h.getRegisteredName());
        ps.setDate(2, h.getBirthDate() == null ? null : Date.valueOf(h.getBirthDate()));
        ps.setString(3, h.getBreed());
        ps.setString(4, h.getSex() == null ? null : h.getSex().name());
        ps.setString(5, h.getCoatColor());
        if (h.getHeightAtWithersCm() == null) {
            ps.setNull(6, Types.DOUBLE);
        } else {
            ps.setDouble(6, h.getHeightAtWithersCm());
        }
        ps.setString(7, h.getRegistrationNumber());
        ps.setString(8, h.getTrainingLevel() == null ? null : h.getTrainingLevel().name());
        ps.setString(9, h.getWorkStatus() == null ? null : h.getWorkStatus().name());

        Stall stall = h.getCurrentStall();
        if (stall == null || stall.getId() == null) {
            ps.setNull(10, Types.BIGINT);
        } else {
            ps.setLong(10, stall.getId());
        }
    }

    public Horse map(ResultSet rs) throws SQLException {
        Horse h = new Horse();
        h.setId(rs.getLong(ID_COLUMN));
        h.setRegisteredName(rs.getString("registered_name"));
        h.setBreed(rs.getString("breed"));
        Date birthDate = rs.getDate("birth_date");
        h.setBirthDate(birthDate == null ? null : birthDate.toLocalDate());
        h.setSex(enumValue(rs.getString("sex"), HorseSex.class));
        h.setCoatColor(rs.getString("coat_color"));

        double height = rs.getDouble("height_at_withers_cm");
        h.setHeightAtWithersCm(rs.wasNull() ? null : height);
        h.setRegistrationNumber(rs.getString("registration_number"));
        h.setTrainingLevel(enumValue(rs.getString("training_level"), HorseTrainingLevel.class));
        h.setWorkStatus(enumValue(rs.getString("work_status"), HorseWorkStatus.class));

        long stallId = rs.getLong("current_stall_id");
        if (!rs.wasNull()) {
            Stall stall = new Stall();
            stall.setId(stallId);
            h.setCurrentStall(stall);
        }

        return h;
    }

    private static <E extends Enum<E>> E enumValue(String value, Class<E> enumType) {
        return value == null ? null : Enum.valueOf(enumType, value);
    }
}