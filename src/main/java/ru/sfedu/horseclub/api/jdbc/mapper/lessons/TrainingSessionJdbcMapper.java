package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.JdbcLink;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.lessons.Arena;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.lessons.TrainingStatus;
import ru.sfedu.horseclub.model.lessons.TrainingType;
import ru.sfedu.horseclub.model.people.Instructor;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class TrainingSessionJdbcMapper implements IJdbcEntityMapper<TrainingSession> {
    @Override
    public String getTableName() { return "training_session"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("start_at", "TIMESTAMP");
        columns.put("end_at", "TIMESTAMP");
        columns.put("status", "VARCHAR(30)");
        columns.put("max_participants", "INTEGER");
        columns.put("session_objective", "VARCHAR(2000)");
        columns.put("instructor_notes", "VARCHAR(4000)");
        columns.put("instructor_id", "BIGINT");
        columns.put("arena_id", "BIGINT");
        columns.put("training_type_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("instructor_id", "instructor");
        keys.put("arena_id", "arena");
        keys.put("training_type_id", "training_type");
        return keys;
    }

    @Override
    public List<JdbcLink<TrainingSession>> getLinks() {
        return Collections.singletonList(new JdbcLink<>(
                "training_session_horse", "training_session_id", "horse_id", "horse",
                TrainingSession::getParticipatingHorses,
                (session, ids) -> session.setParticipatingHorses(
                        ids.stream().map(this::horse).collect(Collectors.toList()))));
    }

    private Horse horse(Long id) {
        Horse horse = new Horse();
        horse.setId(id);
        return horse;
    }

    @Override
    public void bind(PreparedStatement ps, TrainingSession session) throws SQLException {
        JdbcMapperSupport.setTimestamp(ps, 1, session.getStartAt());
        JdbcMapperSupport.setTimestamp(ps, 2, session.getEndAt());
        JdbcMapperSupport.setEnum(ps, 3, session.getStatus());
        JdbcMapperSupport.setInteger(ps, 4, session.getMaxParticipants());
        ps.setString(5, session.getSessionObjective());
        ps.setString(6, session.getInstructorNotes());
        JdbcMapperSupport.setEntityId(ps, 7, session.getInstructor());
        JdbcMapperSupport.setEntityId(ps, 8, session.getArena());
        JdbcMapperSupport.setEntityId(ps, 9, session.getTrainingType());
    }

    @Override
    public TrainingSession map(ResultSet rs) throws SQLException {
        TrainingSession session = new TrainingSession();
        session.setId(rs.getLong(ID_COLUMN));
        session.setStartAt(JdbcMapperSupport.getTimestamp(rs, "start_at"));
        session.setEndAt(JdbcMapperSupport.getTimestamp(rs, "end_at"));
        session.setStatus(JdbcMapperSupport.getEnum(rs, "status", TrainingStatus.class));
        session.setMaxParticipants(JdbcMapperSupport.getInteger(rs, "max_participants"));
        session.setSessionObjective(rs.getString("session_objective"));
        session.setInstructorNotes(rs.getString("instructor_notes"));
        session.setInstructor(JdbcMapperSupport.getEntity(rs, "instructor_id", id -> {
            Instructor instructor = new Instructor();
            instructor.setId(id);
            return instructor;
        }));
        session.setArena(JdbcMapperSupport.getEntity(rs, "arena_id", id -> {
            Arena arena = new Arena();
            arena.setId(id);
            return arena;
        }));
        session.setTrainingType(JdbcMapperSupport.getEntity(rs, "training_type_id", id -> {
            TrainingType type = new TrainingType();
            type.setId(id);
            return type;
        }));
        return session;
    }
}
