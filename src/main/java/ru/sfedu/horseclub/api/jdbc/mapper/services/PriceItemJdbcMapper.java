package ru.sfedu.horseclub.api.jdbc.mapper.services;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.services.PriceCategory;
import ru.sfedu.horseclub.model.services.PriceItem;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Map;

public class PriceItemJdbcMapper implements IJdbcEntityMapper<PriceItem> {
    @Override
    public String getTableName() { return "price_item"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("name", "VARCHAR(200)");
        columns.put("category", "VARCHAR(30)");
        columns.put("unit_price", "DECIMAL(19, 4)");
        columns.put("currency_code", "VARCHAR(3)");
        columns.put("unit_of_measure", "VARCHAR(50)");
        columns.put("valid_from", "DATE");
        columns.put("valid_until", "DATE");
        return columns;
    }

    @Override
    public void bind(PreparedStatement ps, PriceItem item) throws SQLException {
        ps.setString(1, item.getName());
        JdbcMapperSupport.setEnum(ps, 2, item.getCategory());
        if (item.getUnitPrice() == null) ps.setNull(3, Types.DECIMAL);
        else ps.setBigDecimal(3, item.getUnitPrice());
        ps.setString(4, item.getCurrencyCode());
        ps.setString(5, item.getUnitOfMeasure());
        JdbcMapperSupport.setDate(ps, 6, item.getValidFrom());
        JdbcMapperSupport.setDate(ps, 7, item.getValidUntil());
    }

    @Override
    public PriceItem map(ResultSet rs) throws SQLException {
        PriceItem item = new PriceItem();
        item.setId(rs.getLong(ID_COLUMN));
        item.setName(rs.getString("name"));
        item.setCategory(JdbcMapperSupport.getEnum(rs, "category", PriceCategory.class));
        item.setUnitPrice(JdbcMapperSupport.getBigDecimal(rs, "unit_price"));
        item.setCurrencyCode(rs.getString("currency_code"));
        item.setUnitOfMeasure(rs.getString("unit_of_measure"));
        item.setValidFrom(JdbcMapperSupport.getDate(rs, "valid_from"));
        item.setValidUntil(JdbcMapperSupport.getDate(rs, "valid_until"));
        return item;
    }
}
