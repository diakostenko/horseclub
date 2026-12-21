package ru.sfedu.horseclub.api.jdbc.mapper.horses;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class HorseFeedingPlanJdbcMapper implements IJdbcEntityMapper<HorseFeedingPlan> {
    @Override
    public String getTableName() { return "horse_feeding_plan"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("valid_from", "DATE");
        columns.put("valid_until", "DATE");
        columns.put("feeding_times", "VARCHAR(4000)");
        columns.put("ingredient_amounts_grams", "VARCHAR(4000)");
        columns.put("notes", "VARCHAR(2000)");
        return columns;
    }

    @Override
    public void bind(PreparedStatement ps, HorseFeedingPlan plan) throws SQLException {
        JdbcMapperSupport.setDate(ps, 1, plan.getValidFrom());
        JdbcMapperSupport.setDate(ps, 2, plan.getValidUntil());
        JdbcMapperSupport.setLocalTimeList(ps, 3, plan.getFeedingTimes());
        JdbcMapperSupport.setDoubleMap(ps, 4, plan.getIngredientAmountsGrams());
        ps.setString(5, plan.getNotes());
    }

    @Override
    public HorseFeedingPlan map(ResultSet rs) throws SQLException {
        HorseFeedingPlan plan = new HorseFeedingPlan();
        plan.setId(rs.getLong(ID_COLUMN));
        plan.setValidFrom(JdbcMapperSupport.getDate(rs, "valid_from"));
        plan.setValidUntil(JdbcMapperSupport.getDate(rs, "valid_until"));
        plan.setFeedingTimes(JdbcMapperSupport.getLocalTimeList(rs, "feeding_times"));
        plan.setIngredientAmountsGrams(JdbcMapperSupport.getDoubleMap(rs, "ingredient_amounts_grams"));
        plan.setNotes(rs.getString("notes"));
        return plan;
    }
}
