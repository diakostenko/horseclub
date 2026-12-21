package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.common.RidingLevel;
import ru.sfedu.horseclub.model.common.TrainingDiscipline;
import ru.sfedu.horseclub.model.lessons.TrainingType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class TrainingTypeJdbcMapper implements IJdbcEntityMapper<TrainingType> {
    @Override
    public String getTableName() { return "training_type"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("name", "VARCHAR(100)");
        columns.put("discipline", "VARCHAR(30)");
        columns.put("level", "VARCHAR(30)");
        columns.put("description", "VARCHAR(4000)");
        columns.put("default_max_participants", "INTEGER");
        columns.put("required_instructor_qualification", "VARCHAR(200)");
        columns.put("recommended_equipment", "VARCHAR(4000)");
        return columns;
    }

    @Override
    public void bind(PreparedStatement ps, TrainingType type) throws SQLException {
        ps.setString(1, type.getName());
        JdbcMapperSupport.setEnum(ps, 2, type.getDiscipline());
        JdbcMapperSupport.setEnum(ps, 3, type.getLevel());
        ps.setString(4, type.getDescription());
        JdbcMapperSupport.setInteger(ps, 5, type.getDefaultMaxParticipants());
        ps.setString(6, type.getRequiredInstructorQualification());
        JdbcMapperSupport.setStringList(ps, 7, type.getRecommendedEquipment());
    }

    @Override
    public TrainingType map(ResultSet rs) throws SQLException {
        TrainingType type = new TrainingType();
        type.setId(rs.getLong(ID_COLUMN));
        type.setName(rs.getString("name"));
        type.setDiscipline(JdbcMapperSupport.getEnum(rs, "discipline", TrainingDiscipline.class));
        type.setLevel(JdbcMapperSupport.getEnum(rs, "level", RidingLevel.class));
        type.setDescription(rs.getString("description"));
        type.setDefaultMaxParticipants(JdbcMapperSupport.getInteger(rs, "default_max_participants"));
        type.setRequiredInstructorQualification(rs.getString("required_instructor_qualification"));
        type.setRecommendedEquipment(JdbcMapperSupport.getStringList(rs, "recommended_equipment"));
        return type;
    }
}
