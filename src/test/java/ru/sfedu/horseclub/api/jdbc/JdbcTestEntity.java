package ru.sfedu.horseclub.api.jdbc;

import ru.sfedu.horseclub.model.LongIdentifiable;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class JdbcTestEntity implements LongIdentifiable {
    private Long id;
    private String title;
    private int quantity;

    public JdbcTestEntity(Long id, String title, int quantity) {
        this.id = id; this.title = title; this.quantity = quantity;
    }
    @Override public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getQuantity() { return quantity; }
}

