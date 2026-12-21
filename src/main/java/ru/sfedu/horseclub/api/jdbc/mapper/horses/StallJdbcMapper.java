package ru.sfedu.horseclub.api.jdbc.mapper.horses;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.horses.FlooringType;
import ru.sfedu.horseclub.model.horses.Stall;
import ru.sfedu.horseclub.model.horses.VentilationType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class StallJdbcMapper implements IJdbcEntityMapper<Stall> {
    @Override
    public String getTableName() { return "stall"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("stall_number", "VARCHAR(50)");
        columns.put("stable_location", "VARCHAR(200)");
        columns.put("area_square_meters", "DOUBLE");
        columns.put("ventilation_type", "VARCHAR(30)");
        columns.put("flooring_type", "VARCHAR(30)");
        columns.put("has_water_trough", "BOOLEAN");
        return columns;
    }

    @Override
    public void bind(PreparedStatement ps, Stall stall) throws SQLException {
        ps.setString(1, stall.getStallNumber());
        ps.setString(2, stall.getStableLocation());
        JdbcMapperSupport.setDouble(ps, 3, stall.getAreaSquareMeters());
        JdbcMapperSupport.setEnum(ps, 4, stall.getVentilationType());
        JdbcMapperSupport.setEnum(ps, 5, stall.getFlooringType());
        JdbcMapperSupport.setBoolean(ps, 6, stall.isHasWaterTrough());
    }

    @Override
    public Stall map(ResultSet rs) throws SQLException {
        Stall stall = new Stall();
        stall.setId(rs.getLong(ID_COLUMN));
        stall.setStallNumber(rs.getString("stall_number"));
        stall.setStableLocation(rs.getString("stable_location"));
        stall.setAreaSquareMeters(JdbcMapperSupport.getDouble(rs, "area_square_meters"));
        stall.setVentilationType(JdbcMapperSupport.getEnum(rs, "ventilation_type", VentilationType.class));
        stall.setFlooringType(JdbcMapperSupport.getEnum(rs, "flooring_type", FlooringType.class));
        stall.setHasWaterTrough(JdbcMapperSupport.getBoolean(rs, "has_water_trough"));
        return stall;
    }
}
