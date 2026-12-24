package ru.sfedu.horseclub.api.jdbc;

import ru.sfedu.horseclub.model.LongIdentifiable;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Связь сущности со списком других сущностей через таблицу связей.
 */
public final class JdbcLink<T> {
    private final String table;
    private final String ownerColumn;
    private final String targetColumn;
    private final String targetTable;
    private final Function<T, List<? extends LongIdentifiable>> getter;
    private final BiConsumer<T, List<Long>> setter;

    public JdbcLink(String table, String ownerColumn, String targetColumn, String targetTable,
                    Function<T, List<? extends LongIdentifiable>> getter, BiConsumer<T, List<Long>> setter) {
        this.table = table;
        this.ownerColumn = ownerColumn;
        this.targetColumn = targetColumn;
        this.targetTable = targetTable;
        this.getter = getter;
        this.setter = setter;
    }

    public String getTable() { return table; }
    public String getOwnerColumn() { return ownerColumn; }
    public String getTargetColumn() { return targetColumn; }
    public String getTargetTable() { return targetTable; }
    public List<? extends LongIdentifiable> getTargets(T owner) { return getter.apply(owner); }
    public void setTargetIds(T owner, List<Long> ids) { setter.accept(owner, ids); }
}
