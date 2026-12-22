package ru.sfedu.horseclub.api.file;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.util.StdConverter;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class XmlCrudRepository<T extends LongIdentifiable> extends FileCrudRepository<T> {
    private static final Logger log = LogManager.getLogger(XmlCrudRepository.class);

    private final ObjectMapper mapper = configure(new XmlMapper())
            .enable(SerializationFeature.INDENT_OUTPUT)
            .addMixIn(HorseFeedingPlan.class, XmlFeedingPlanMixIn.class);
    private final JavaType rootType;

    public XmlCrudRepository(Path directory, Class<T> type) {
        super(directory, type, "xml");
        rootType = mapper.getTypeFactory().constructParametricType(XmlRecords.class, type);
        initDataSource();
    }

    @Override
    protected List<T> load() {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            XmlRecords<T> root = mapper.readValue(reader, rootType);
            return new ArrayList<>(root.getRecord());
        } catch (IOException e) {
            log.error("load[1]: {}", e.getMessage());
            throw new RepositoryException("Cannot read " + file, e);
        }
    }

    @Override
    protected void store(List<T> entities) {
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            mapper.writerFor(rootType).writeValue(writer, new XmlRecords<>(entities));
        } catch (IOException e) {
            log.error("store[2]: {}", e.getMessage());
            throw new RepositoryException("Cannot write " + file, e);
        }
    }

    abstract static class XmlFeedingPlanMixIn {
        @JsonSerialize(converter = ToXml.class)
        @JsonDeserialize(converter = FromXml.class)
        private Map<String, Double> ingredientAmountsGrams;

        static class Ingredient {
            public String name;
            public Double grams;
        }

        static class Ingredients {
            @JacksonXmlElementWrapper(useWrapping = false)
            public List<Ingredient> ingredient = List.of();
        }

        static class ToXml extends StdConverter<Map<String, Double>, Ingredients> {
            @Override
            public Ingredients convert(Map<String, Double> amounts) {
                Ingredients result = new Ingredients();
                result.ingredient = amounts.entrySet().stream()
                        .map(entry -> {
                            Ingredient item = new Ingredient();
                            item.name = entry.getKey();
                            item.grams = entry.getValue();
                            return item;
                        })
                        .collect(Collectors.toList());
                return result;
            }
        }

        static class FromXml extends StdConverter<Ingredients, Map<String, Double>> {
            @Override
            public Map<String, Double> convert(Ingredients source) {
                Map<String, Double> amounts = new LinkedHashMap<>();
                source.ingredient.forEach(item -> amounts.put(item.name, item.grams));
                return amounts;
            }
        }
    }

    @JsonRootName("records")
    static
    class XmlRecords<T> {
        @JacksonXmlElementWrapper(useWrapping = false)
        private final List<T> record;

        @JsonCreator
        XmlRecords(@JsonProperty("record") List<T> record) {
            this.record = Objects.requireNonNullElse(record, List.of());
        }

        @JsonProperty("record")
        List<T> getRecord() {
            return record;
        }
    }
}