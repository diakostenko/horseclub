package ru.sfedu.horseclub.api.jdbc.mapper.services;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.common.TrainingDiscipline;
import ru.sfedu.horseclub.model.services.Competition;
import ru.sfedu.horseclub.model.services.CompetitionStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class CompetitionJdbcMapper implements IJdbcEntityMapper<Competition> {
    @Override
    public String getTableName() { return "competition"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("name", "VARCHAR(200)");
        columns.put("discipline", "VARCHAR(30)");
        columns.put("venue", "VARCHAR(200)");
        columns.put("start_at", "TIMESTAMP");
        columns.put("registration_deadline", "DATE");
        columns.put("status", "VARCHAR(30)");
        return columns;
    }

    @Override
    public void bind(PreparedStatement ps, Competition competition) throws SQLException {
        ps.setString(1, competition.getName());
        JdbcMapperSupport.setEnum(ps, 2, competition.getDiscipline());
        ps.setString(3, competition.getVenue());
        JdbcMapperSupport.setTimestamp(ps, 4, competition.getStartAt());
        JdbcMapperSupport.setDate(ps, 5, competition.getRegistrationDeadline());
        JdbcMapperSupport.setEnum(ps, 6, competition.getStatus());
    }

    @Override
    public Competition map(ResultSet rs) throws SQLException {
        Competition competition = new Competition();
        competition.setId(rs.getLong(ID_COLUMN));
        competition.setName(rs.getString("name"));
        competition.setDiscipline(JdbcMapperSupport.getEnum(rs, "discipline", TrainingDiscipline.class));
        competition.setVenue(rs.getString("venue"));
        competition.setStartAt(JdbcMapperSupport.getTimestamp(rs, "start_at"));
        competition.setRegistrationDeadline(JdbcMapperSupport.getDate(rs, "registration_deadline"));
        competition.setStatus(JdbcMapperSupport.getEnum(rs, "status", CompetitionStatus.class));
        return competition;
    }
}
