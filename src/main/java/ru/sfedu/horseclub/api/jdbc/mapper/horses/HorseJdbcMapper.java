package ru.sfedu.horseclub.api.jdbc.mapper.horses;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.JdbcLink;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseSex;
import ru.sfedu.horseclub.model.horses.HorseTrainingLevel;
import ru.sfedu.horseclub.model.horses.HorseWorkStatus;
import ru.sfedu.horseclub.model.horses.Stall;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import static ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport.*;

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

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("current_stall_id", "stall");
        return keys;
    }

    @Override
    public List<JdbcLink<Horse>> getLinks() {
        return Collections.singletonList(new JdbcLink<>(
                "horse_to_feeding_plan", "horse_id", "feeding_plan_id", "horse_feeding_plan",
                Horse::getFeedingPlans,
                (horse, ids) -> horse.setFeedingPlans(
                        ids.stream().map(this::feedingPlan).collect(Collectors.toList()))));
    }

    private HorseFeedingPlan feedingPlan(Long id) {
        HorseFeedingPlan plan = new HorseFeedingPlan();
        plan.setId(id);
        return plan;
    }

    public void bind(PreparedStatement ps, Horse h) throws SQLException {
        ps.setString(1, h.getRegisteredName());
        setDate(ps, 2, h.getBirthDate());
        ps.setString(3, h.getBreed());
        setEnum(ps, 4, h.getSex());
        ps.setString(5, h.getCoatColor());
        setDouble(ps, 6, h.getHeightAtWithersCm());
        ps.setString(7, h.getRegistrationNumber());
        setEnum(ps, 8, h.getTrainingLevel());
        setEnum(ps, 9, h.getWorkStatus());
        setEntityId(ps, 10, h.getCurrentStall());
    }

    public Horse map(ResultSet rs) throws SQLException {
        Horse h = new Horse();
        h.setId(rs.getLong(ID_COLUMN));
        h.setRegisteredName(rs.getString("registered_name"));
        h.setBreed(rs.getString("breed"));
        h.setBirthDate(getDate(rs, "birth_date"));
        h.setSex(getEnum(rs, "sex", HorseSex.class));
        h.setCoatColor(rs.getString("coat_color"));
        h.setHeightAtWithersCm(getDouble(rs, "height_at_withers_cm"));
        h.setRegistrationNumber(rs.getString("registration_number"));
        h.setTrainingLevel(getEnum(rs, "training_level", HorseTrainingLevel.class));
        h.setWorkStatus(getEnum(rs, "work_status", HorseWorkStatus.class));
        h.setCurrentStall(getEntity(rs, "current_stall_id", id -> {
            Stall stall = new Stall();
            stall.setId(id);
            return stall;
        }));

        return h;
    }
}