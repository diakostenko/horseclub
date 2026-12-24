package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.BookingStatus;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.people.Client;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class BookingJdbcMapper implements IJdbcEntityMapper<Booking> {
    @Override
    public String getTableName() { return "booking"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("created_at", "TIMESTAMP");
        columns.put("status", "VARCHAR(30)");
        columns.put("cancelled_at", "TIMESTAMP");
        columns.put("cancellation_reason", "VARCHAR(2000)");
        columns.put("client_id", "BIGINT");
        columns.put("training_id", "BIGINT");
        columns.put("subscription_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("client_id", "client");
        keys.put("training_id", "training_session");
        keys.put("subscription_id", "subscription");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, Booking booking) throws SQLException {
        JdbcMapperSupport.setTimestamp(ps, 1, booking.getCreatedAt());
        JdbcMapperSupport.setEnum(ps, 2, booking.getStatus());
        JdbcMapperSupport.setTimestamp(ps, 3, booking.getCancelledAt());
        ps.setString(4, booking.getCancellationReason());
        JdbcMapperSupport.setEntityId(ps, 5, booking.getClient());
        JdbcMapperSupport.setEntityId(ps, 6, booking.getTraining());
        JdbcMapperSupport.setEntityId(ps, 7, booking.getSubscription());
    }

    @Override
    public Booking map(ResultSet rs) throws SQLException {
        Booking booking = new Booking();
        booking.setId(rs.getLong(ID_COLUMN));
        booking.setCreatedAt(JdbcMapperSupport.getTimestamp(rs, "created_at"));
        booking.setStatus(JdbcMapperSupport.getEnum(rs, "status", BookingStatus.class));
        booking.setCancelledAt(JdbcMapperSupport.getTimestamp(rs, "cancelled_at"));
        booking.setCancellationReason(rs.getString("cancellation_reason"));
        booking.setClient(JdbcMapperSupport.getEntity(rs, "client_id", id -> {
            Client client = new Client();
            client.setId(id);
            return client;
        }));
        booking.setTraining(JdbcMapperSupport.getEntity(rs, "training_id", id -> {
            TrainingSession training = new TrainingSession();
            training.setId(id);
            return training;
        }));
        booking.setSubscription(JdbcMapperSupport.getEntity(rs, "subscription_id", id -> {
            Subscription subscription = new Subscription();
            subscription.setId(id);
            return subscription;
        }));
        return booking;
    }
}
