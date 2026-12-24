package ru.sfedu.horseclub.api.jdbc.mapper.services;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.lessons.Booking;
import ru.sfedu.horseclub.model.lessons.Subscription;
import ru.sfedu.horseclub.model.services.CompetitionRegistration;
import ru.sfedu.horseclub.model.services.Payment;
import ru.sfedu.horseclub.model.services.PaymentMethod;
import ru.sfedu.horseclub.model.services.PaymentStatus;
import ru.sfedu.horseclub.model.services.Rental;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Map;

public class PaymentJdbcMapper implements IJdbcEntityMapper<Payment> {
    @Override
    public String getTableName() { return "payment"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("amount", "DECIMAL(19, 4)");
        columns.put("currency_code", "VARCHAR(3)");
        columns.put("status", "VARCHAR(30)");
        columns.put("payment_method", "VARCHAR(30)");
        columns.put("paid_at", "TIMESTAMP");
        columns.put("transaction_reference", "VARCHAR(200)");
        columns.put("booking_id", "BIGINT");
        columns.put("subscription_id", "BIGINT");
        columns.put("rental_id", "BIGINT");
        columns.put("competition_registration_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("booking_id", "booking");
        keys.put("subscription_id", "subscription");
        keys.put("rental_id", "rental");
        keys.put("competition_registration_id", "competition_registration");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, Payment payment) throws SQLException {
        if (payment.getAmount() == null) ps.setNull(1, Types.DECIMAL);
        else ps.setBigDecimal(1, payment.getAmount());
        ps.setString(2, payment.getCurrencyCode());
        JdbcMapperSupport.setEnum(ps, 3, payment.getStatus());
        JdbcMapperSupport.setEnum(ps, 4, payment.getMethod());
        JdbcMapperSupport.setTimestamp(ps, 5, payment.getPaidAt());
        ps.setString(6, payment.getTransactionReference());
        JdbcMapperSupport.setEntityId(ps, 7, payment.getBooking());
        JdbcMapperSupport.setEntityId(ps, 8, payment.getSubscription());
        JdbcMapperSupport.setEntityId(ps, 9, payment.getRental());
        JdbcMapperSupport.setEntityId(ps, 10, payment.getCompetitionRegistration());
    }

    @Override
    public Payment map(ResultSet rs) throws SQLException {
        Payment payment = new Payment();
        payment.setId(rs.getLong(ID_COLUMN));
        payment.setAmount(JdbcMapperSupport.getBigDecimal(rs, "amount"));
        payment.setCurrencyCode(rs.getString("currency_code"));
        payment.setStatus(JdbcMapperSupport.getEnum(rs, "status", PaymentStatus.class));
        payment.setMethod(JdbcMapperSupport.getEnum(rs, "payment_method", PaymentMethod.class));
        payment.setPaidAt(JdbcMapperSupport.getTimestamp(rs, "paid_at"));
        payment.setTransactionReference(rs.getString("transaction_reference"));
        payment.setBooking(JdbcMapperSupport.getEntity(rs, "booking_id", id -> {
            Booking booking = new Booking();
            booking.setId(id);
            return booking;
        }));
        payment.setSubscription(JdbcMapperSupport.getEntity(rs, "subscription_id", id -> {
            Subscription subscription = new Subscription();
            subscription.setId(id);
            return subscription;
        }));
        payment.setRental(JdbcMapperSupport.getEntity(rs, "rental_id", id -> {
            Rental rental = new Rental();
            rental.setId(id);
            return rental;
        }));
        payment.setCompetitionRegistration(
                JdbcMapperSupport.getEntity(rs, "competition_registration_id", id -> {
                    CompetitionRegistration registration = new CompetitionRegistration();
                    registration.setId(id);
                    return registration;
                }));
        return payment;
    }
}
