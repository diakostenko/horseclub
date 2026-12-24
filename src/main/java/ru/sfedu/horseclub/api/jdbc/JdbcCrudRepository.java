package ru.sfedu.horseclub.api.jdbc;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;
import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

public class JdbcCrudRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
    private static final Logger log = LogManager.getLogger(JdbcCrudRepository.class);

    private final Connection connection;
    private final IJdbcEntityMapper<T> mapper;

    public JdbcCrudRepository(DbConnectionProvider provider, IJdbcEntityMapper<T> mapper) {
        Objects.requireNonNull(provider, "provider must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
        this.connection = provider.getConnection();
        try {
            createTableIfNotExists();
        } catch (RepositoryException e) {
            close();
            throw e;
        }
    }

    private void createTableIfNotExists() {
        String columns = mapper.getColumns().entrySet().stream()
                .map(e -> e.getKey() + " " + e.getValue())
                .collect(Collectors.joining(", "));
        String foreignKeys = mapper.getForeignKeys().entrySet().stream()
                .map(e -> ", FOREIGN KEY (" + e.getKey() + ") REFERENCES " + e.getValue()
                        + " (" + IJdbcEntityMapper.ID_COLUMN + ")")
                .collect(Collectors.joining());
        String sql = "CREATE TABLE IF NOT EXISTS " + mapper.getTableName() + " ("
                + IJdbcEntityMapper.ID_COLUMN + " BIGINT PRIMARY KEY, " + columns + foreignKeys + ")";
        log.debug("createTableIfNotExists[1]: {}", sql);
        try (Statement st = connection.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            log.error("createTableIfNotExists[2]: {}", e.getMessage());
            throw new RepositoryException("Cannot create table " + mapper.getTableName(), e);
        }
        mapper.getLinks().forEach(this::createLinkTableIfNotExists);
    }

    private void createLinkTableIfNotExists(JdbcLink<T> link) {
        String sql = "CREATE TABLE IF NOT EXISTS " + link.getTable() + " ("
                + link.getOwnerColumn() + " BIGINT NOT NULL, "
                + link.getTargetColumn() + " BIGINT NOT NULL, "
                + "PRIMARY KEY (" + link.getOwnerColumn() + ", " + link.getTargetColumn() + "), "
                + "FOREIGN KEY (" + link.getOwnerColumn() + ") REFERENCES " + mapper.getTableName()
                + " (" + IJdbcEntityMapper.ID_COLUMN + ") ON DELETE CASCADE, "
                + "FOREIGN KEY (" + link.getTargetColumn() + ") REFERENCES " + link.getTargetTable()
                + " (" + IJdbcEntityMapper.ID_COLUMN + "))";
        log.debug("createLinkTableIfNotExists[14]: {}", sql);
        try (Statement st = connection.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            log.error("createLinkTableIfNotExists[15]: {}", e.getMessage());
            throw new RepositoryException("Cannot create table " + link.getTable(), e);
        }
    }

    @Override
    public void create(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Objects.requireNonNull(entity.getId(), "entity id must not be null");
        List<String> names = columnNames();
        String sql = "INSERT INTO " + mapper.getTableName() + " ("
                + String.join(", ", names) + ", " + IJdbcEntityMapper.ID_COLUMN + ") VALUES ("
                + String.join(", ", Collections.nCopies(names.size() + 1, "?")) + ")";
        try {
            inTransaction(() -> {
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    mapper.bind(ps, entity);
                    ps.setLong(names.size() + 1, entity.getId());
                    ps.executeUpdate();
                }
                insertLinks(entity);
                return true;
            });
            log.info("create[3]: {} id={}", mapper.getTableName(), entity.getId());
        } catch (SQLException e) {
            log.error("create[4]: {}", e.getMessage());
            throw new RepositoryException("Cannot insert into " + mapper.getTableName(), e);
        }
    }

    @Override
    public Optional<T> readById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        String sql = "SELECT * FROM " + mapper.getTableName() + " WHERE " + IJdbcEntityMapper.ID_COLUMN + " = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                T entity = mapper.map(rs);
                loadLinks(entity);
                return Optional.of(entity);
            }
        } catch (SQLException e) {
            log.error("readById[5]: {}", e.getMessage());
            throw new RepositoryException("Cannot read " + mapper.getTableName() + " id=" + id, e);
        }
    }

    @Override
    public List<T> readAll() {
        String sql = "SELECT * FROM " + mapper.getTableName() + " ORDER BY " + IJdbcEntityMapper.ID_COLUMN;
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            List<T> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapper.map(rs));
            }
            for (T entity : result) {
                loadLinks(entity);
            }
            log.debug("readAll[6]: {} rows={}", mapper.getTableName(), result.size());
            return result;
        } catch (SQLException e) {
            log.error("readAll[7]: {}", e.getMessage());
            throw new RepositoryException("Cannot read " + mapper.getTableName(), e);
        }
    }

    @Override
    public boolean update(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Objects.requireNonNull(entity.getId(), "entity id must not be null");
        List<String> names = columnNames();
        String set = names.stream().map(n -> n + " = ?").collect(Collectors.joining(", "));
        String sql = "UPDATE " + mapper.getTableName() + " SET " + set
                + " WHERE " + IJdbcEntityMapper.ID_COLUMN + " = ?";
        try {
            boolean updated = inTransaction(() -> {
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    mapper.bind(ps, entity);
                    ps.setLong(names.size() + 1, entity.getId());
                    if (ps.executeUpdate() != 1) {
                        return false;
                    }
                }
                deleteLinks(entity.getId());
                insertLinks(entity);
                return true;
            });
            log.info("update[8]: {} id={} updated={}", mapper.getTableName(), entity.getId(), updated);
            return updated;
        } catch (SQLException e) {
            log.error("update[9]: {}", e.getMessage());
            throw new RepositoryException("Cannot update " + mapper.getTableName(), e);
        }
    }

    @Override
    public boolean deleteById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        String sql = "DELETE FROM " + mapper.getTableName() + " WHERE " + IJdbcEntityMapper.ID_COLUMN + " = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            boolean deleted = ps.executeUpdate() == 1;
            log.info("deleteById[10]: {} id={} deleted={}", mapper.getTableName(), id, deleted);
            return deleted;
        } catch (SQLException e) {
            log.error("deleteById[11]: {}", e.getMessage());
            throw new RepositoryException("Cannot delete from " + mapper.getTableName(), e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
            log.debug("close[12]: connection closed");
        } catch (SQLException e) {
            log.error("close[13]: {}", e.getMessage());
            throw new RepositoryException("Cannot close connection", e);
        }
    }

    private void insertLinks(T entity) throws SQLException {
        for (JdbcLink<T> link : mapper.getLinks()) {
            List<? extends LongIdentifiable> targets = link.getTargets(entity);
            if (targets == null) {
                continue;
            }
            String sql = "INSERT INTO " + link.getTable() + " (" + link.getOwnerColumn() + ", "
                    + link.getTargetColumn() + ") VALUES (?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                for (LongIdentifiable target : targets) {
                    ps.setLong(1, entity.getId());
                    ps.setLong(2, Objects.requireNonNull(target.getId(), "linked entity id must not be null"));
                    ps.executeUpdate();
                }
            }
        }
    }

    private void deleteLinks(Long ownerId) throws SQLException {
        for (JdbcLink<T> link : mapper.getLinks()) {
            String sql = "DELETE FROM " + link.getTable() + " WHERE " + link.getOwnerColumn() + " = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, ownerId);
                ps.executeUpdate();
            }
        }
    }

    private void loadLinks(T entity) throws SQLException {
        for (JdbcLink<T> link : mapper.getLinks()) {
            String sql = "SELECT " + link.getTargetColumn() + " FROM " + link.getTable()
                    + " WHERE " + link.getOwnerColumn() + " = ? ORDER BY " + link.getTargetColumn();
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, entity.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    List<Long> ids = new ArrayList<>();
                    while (rs.next()) {
                        ids.add(rs.getLong(1));
                    }
                    link.setTargetIds(entity, ids);
                }
            }
        }
    }

    private boolean inTransaction(SqlWork work) throws SQLException {
        connection.setAutoCommit(false);
        try {
            boolean result = work.run();
            connection.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    @FunctionalInterface
    private interface SqlWork {
        boolean run() throws SQLException;
    }

    private List<String> columnNames() {
        return new ArrayList<>(mapper.getColumns().keySet());
    }
}