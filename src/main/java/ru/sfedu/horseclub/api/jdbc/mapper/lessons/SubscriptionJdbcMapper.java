package ru.sfedu.horseclub.api.jdbc.mapper.lessons;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.lessons.SubscriptionStatus;
import ru.sfedu.horseclub.model.people.Client;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class SubscriptionJdbcMapper implements IJdbcEntityMapper<Subscription> {
    @Override
    public String getTableName() { return "subscription"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("purchased_on", "DATE");
        columns.put("valid_from", "DATE");
        columns.put("valid_until", "DATE");
        columns.put("included_sessions", "INTEGER");
        columns.put("status", "VARCHAR(30)");
        columns.put("terms", "VARCHAR(4000)");
        columns.put("client_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("client_id", "client");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, Subscription subscription) throws SQLException {
        JdbcMapperSupport.setDate(ps, 1, subscription.getPurchasedOn());
        JdbcMapperSupport.setDate(ps, 2, subscription.getValidFrom());
        JdbcMapperSupport.setDate(ps, 3, subscription.getValidUntil());
        JdbcMapperSupport.setInteger(ps, 4, subscription.getIncludedSessions());
        JdbcMapperSupport.setEnum(ps, 5, subscription.getStatus());
        ps.setString(6, subscription.getTerms());
        JdbcMapperSupport.setEntityId(ps, 7, subscription.getClient());
    }

    @Override
    public Subscription map(ResultSet rs) throws SQLException {
        Subscription subscription = new Subscription();
        subscription.setId(rs.getLong(ID_COLUMN));
        subscription.setPurchasedOn(JdbcMapperSupport.getDate(rs, "purchased_on"));
        subscription.setValidFrom(JdbcMapperSupport.getDate(rs, "valid_from"));
        subscription.setValidUntil(JdbcMapperSupport.getDate(rs, "valid_until"));
        subscription.setIncludedSessions(JdbcMapperSupport.getInteger(rs, "included_sessions"));
        subscription.setStatus(JdbcMapperSupport.getEnum(rs, "status", SubscriptionStatus.class));
        subscription.setTerms(rs.getString("terms"));
        subscription.setClient(JdbcMapperSupport.getEntity(rs, "client_id", id -> {
            Client client = new Client();
            client.setId(id);
            return client;
        }));
        return subscription;
    }
}
