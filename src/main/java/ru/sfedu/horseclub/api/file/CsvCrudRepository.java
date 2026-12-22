package ru.sfedu.horseclub.api.file;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.JsonNodeFeature;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriter;
import com.opencsv.RFC4180ParserBuilder;
import com.opencsv.enums.CSVReaderNullFieldIndicator;
import com.opencsv.exceptions.CsvException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;


public class CsvCrudRepository<T extends LongIdentifiable> extends FileCrudRepository<T> {
    private static final Logger log = LogManager.getLogger(CsvCrudRepository.class);

    private final ObjectMapper mapper = configure(new ObjectMapper())
            .configure(JsonNodeFeature.STRIP_TRAILING_BIGDECIMAL_ZEROES, false);
    private final List<String> header;
    private final Set<String> jsonColumns;

    public CsvCrudRepository(Path directory, Class<T> type) {
        super(directory, type, "csv");
        List<BeanPropertyDefinition> properties = mapper.getSerializationConfig()
                .introspect(mapper.constructType(type))
                .findProperties();
        header = properties.stream()
                .map(BeanPropertyDefinition::getName)
                .collect(Collectors.toList());
        jsonColumns = properties.stream()
                .filter(p -> p.getPrimaryType().isContainerType()
                        || LongIdentifiable.class.isAssignableFrom(p.getRawPrimaryType()))
                .map(BeanPropertyDefinition::getName)
                .collect(Collectors.toSet());
        initDataSource();
    }

    @Override
    protected List<T> load() {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVReader csv = new CSVReaderBuilder(reader)
                     .withCSVParser(new RFC4180ParserBuilder()
                             .withFieldAsNull(CSVReaderNullFieldIndicator.EMPTY_SEPARATORS)
                             .build())
                     .build()) {
            List<String[]> rows = csv.readAll();
            if (rows.isEmpty() || !header.equals(List.of(rows.get(0)))) {
                throw new RepositoryException("Unexpected CSV header in " + file);
            }
            return rows.stream().skip(1).map(this::toEntity).collect(Collectors.toList());
        } catch (IOException | CsvException e) {
            log.error("load[1]: {}", e.getMessage());
            throw new RepositoryException("Cannot read " + file, e);
        }
    }

    @Override
    protected void store(List<T> entities) {
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
             CSVWriter csv = new CSVWriter(writer)) {
            csv.writeNext(header.toArray(String[]::new));
            entities.forEach(entity -> csv.writeNext(toRow(entity)));
            if (csv.checkError()) {
                throw new RepositoryException("Cannot write " + file);
            }
        } catch (IOException e) {
            log.error("store[2]: {}", e.getMessage());
            throw new RepositoryException("Cannot write " + file, e);
        }
    }

    private String[] toRow(T entity) {
        JsonNode node = mapper.valueToTree(entity);
        return header.stream().map(node::get).map(this::toCell).toArray(String[]::new);
    }

    private String toCell(JsonNode value) {
        if (value == null) {
            return null;
        }
        return value.isContainerNode() ? value.toString() : value.asText();
    }

    private T toEntity(String[] row) {
        if (row.length != header.size()) {
            throw new RepositoryException("Wrong number of columns in " + file);
        }
        ObjectNode node = mapper.createObjectNode();
        IntStream.range(0, row.length)
                .filter(i -> row[i] != null)
                .forEach(i -> putCell(node, header.get(i), row[i]));
        try {
            return mapper.treeToValue(node, type);
        } catch (IOException e) {
            log.error("toEntity[3]: {}", e.getMessage());
            throw new RepositoryException("Invalid record in " + file, e);
        }
    }

    private void putCell(ObjectNode node, String column, String cell) {
        if (!jsonColumns.contains(column)) {
            node.put(column, cell);
            return;
        }
        try {
            node.set(column, mapper.readTree(cell));
        } catch (IOException e) {
            log.error("putCell[4]: {}", e.getMessage());
            throw new RepositoryException("Invalid JSON in column " + column + " of " + file, e);
        }
    }
}