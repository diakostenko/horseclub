package ru.sfedu.horseclub.api.jdbc.mapper.tack;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.tack.Equipment;
import ru.sfedu.horseclub.model.tack.EquipmentCategory;
import ru.sfedu.horseclub.model.tack.EquipmentCondition;
import ru.sfedu.horseclub.model.tack.EquipmentStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class EquipmentJdbcMapper implements IJdbcEntityMapper<Equipment> {
    @Override
    public String getTableName() { return "equipment"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("asset_tag", "VARCHAR(100)");
        columns.put("category", "VARCHAR(30)");
        columns.put("size", "VARCHAR(50)");
        columns.put("equipment_condition", "VARCHAR(30)");
        columns.put("status", "VARCHAR(30)");
        columns.put("purchased_on", "DATE");
        columns.put("next_inspection_date", "DATE");
        columns.put("notes", "VARCHAR(2000)");
        return columns;
    }

    @Override
    public void bind(PreparedStatement ps, Equipment equipment) throws SQLException {
        ps.setString(1, equipment.getAssetTag());
        JdbcMapperSupport.setEnum(ps, 2, equipment.getCategory());
        ps.setString(3, equipment.getSize());
        JdbcMapperSupport.setEnum(ps, 4, equipment.getCondition());
        JdbcMapperSupport.setEnum(ps, 5, equipment.getStatus());
        JdbcMapperSupport.setDate(ps, 6, equipment.getPurchasedOn());
        JdbcMapperSupport.setDate(ps, 7, equipment.getNextInspectionDate());
        ps.setString(8, equipment.getNotes());
    }

    @Override
    public Equipment map(ResultSet rs) throws SQLException {
        Equipment equipment = new Equipment();
        equipment.setId(rs.getLong(ID_COLUMN));
        equipment.setAssetTag(rs.getString("asset_tag"));
        equipment.setCategory(JdbcMapperSupport.getEnum(rs, "category", EquipmentCategory.class));
        equipment.setSize(rs.getString("size"));
        equipment.setCondition(
                JdbcMapperSupport.getEnum(rs, "equipment_condition", EquipmentCondition.class));
        equipment.setStatus(JdbcMapperSupport.getEnum(rs, "status", EquipmentStatus.class));
        equipment.setPurchasedOn(JdbcMapperSupport.getDate(rs, "purchased_on"));
        equipment.setNextInspectionDate(JdbcMapperSupport.getDate(rs, "next_inspection_date"));
        equipment.setNotes(rs.getString("notes"));
        return equipment;
    }
}
