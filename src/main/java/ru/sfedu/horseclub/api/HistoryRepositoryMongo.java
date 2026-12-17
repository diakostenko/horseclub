package ru.sfedu.horseclub.api;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import ru.sfedu.horseclub.model.HistoryContent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class HistoryRepositoryMongo implements IHistoryRepository {
    private static final Logger log = LogManager.getLogger(HistoryRepositoryMongo.class);
    private final MongoCollection<HistoryContent> collection;

    public HistoryRepositoryMongo(String uri, String dbName, String collectionName) {
        CodecRegistry registry = fromRegistries(
                MongoClientSettings.getDefaultCodecRegistry(),
                fromProviders(PojoCodecProvider.builder().automatic(true).build()));
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .codecRegistry(registry)
                .build();
        this.collection = MongoClients.create(settings)
                .getDatabase(dbName)
                .getCollection(collectionName, HistoryContent.class);
        log.info("HistoryRepositoryMongo[0]: connected to {}/{}", dbName, collectionName);
    }

    @Override
    public void save(HistoryContent content) {
        Objects.requireNonNull(content, "content must not be null");
        collection.insertOne(content);
        log.debug("save[1]: saved history {}", content.getId());
    }

    @Override
    public Optional<HistoryContent> getById(String id) {
        return Optional.ofNullable(collection.find(Filters.eq("_id", id)).first());
    }

    @Override
    public List<HistoryContent> getByClassName(String className) {
        return collection.find(Filters.eq("className", className)).into(new ArrayList<>());
    }

    @Override
    public List<HistoryContent> getByMethodName(String methodName) {
        return collection.find(Filters.eq("methodName", methodName)).into(new ArrayList<>());
    }
}