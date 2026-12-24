package ru.sfedu.horseclub.api.jdbc.mapper.people;

import ru.sfedu.horseclub.api.jdbc.IJdbcEntityMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.JdbcMapperSupport;
import ru.sfedu.horseclub.model.people.InsurancePolicy;
import ru.sfedu.horseclub.model.people.InsuranceType;
import ru.sfedu.horseclub.model.people.Instructor;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Map;

public class InsurancePolicyJdbcMapper implements IJdbcEntityMapper<InsurancePolicy> {
    @Override
    public String getTableName() { return "insurance_policy"; }

    @Override
    public Map<String, String> getColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("policy_number", "VARCHAR(100)");
        columns.put("provider_name", "VARCHAR(200)");
        columns.put("policy_type", "VARCHAR(30)");
        columns.put("coverage_start", "DATE");
        columns.put("coverage_end", "DATE");
        columns.put("coverage_limit", "DECIMAL(19, 4)");
        columns.put("insured_instructor_id", "BIGINT");
        return columns;
    }

    @Override
    public Map<String, String> getForeignKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("insured_instructor_id", "instructor");
        return keys;
    }

    @Override
    public void bind(PreparedStatement ps, InsurancePolicy policy) throws SQLException {
        ps.setString(1, policy.getPolicyNumber());
        ps.setString(2, policy.getProviderName());
        JdbcMapperSupport.setEnum(ps, 3, policy.getPolicyType());
        JdbcMapperSupport.setDate(ps, 4, policy.getCoverageStart());
        JdbcMapperSupport.setDate(ps, 5, policy.getCoverageEnd());
        if (policy.getCoverageLimit() == null) ps.setNull(6, Types.DECIMAL);
        else ps.setBigDecimal(6, policy.getCoverageLimit());
        JdbcMapperSupport.setEntityId(ps, 7, policy.getInsuredInstructor());
    }

    @Override
    public InsurancePolicy map(ResultSet rs) throws SQLException {
        InsurancePolicy policy = new InsurancePolicy();
        policy.setId(rs.getLong(ID_COLUMN));
        policy.setPolicyNumber(rs.getString("policy_number"));
        policy.setProviderName(rs.getString("provider_name"));
        policy.setPolicyType(JdbcMapperSupport.getEnum(rs, "policy_type", InsuranceType.class));
        policy.setCoverageStart(JdbcMapperSupport.getDate(rs, "coverage_start"));
        policy.setCoverageEnd(JdbcMapperSupport.getDate(rs, "coverage_end"));
        policy.setCoverageLimit(JdbcMapperSupport.getBigDecimal(rs, "coverage_limit"));
        policy.setInsuredInstructor(JdbcMapperSupport.getEntity(rs, "insured_instructor_id", id -> {
            Instructor instructor = new Instructor();
            instructor.setId(id);
            return instructor;
        }));
        return policy;
    }
}
