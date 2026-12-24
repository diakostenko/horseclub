package ru.sfedu.horseclub.api;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.UuidRepresentation;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import ru.sfedu.horseclub.model.history.HistoryContent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class HistoryRepositoryMongo implements IHistoryRepository, AutoCloseable {
    private static final Logger log = LogManager.getLogger(HistoryRepositoryMongo.class);
    private final MongoClient mongoClient;
    private final MongoCollection<HistoryContent> collection;

    public HistoryRepositoryMongo(String uri, String dbName, String collectionName) {
        CodecRegistry registry = fromRegistries(
                MongoClientSettings.getDefaultCodecRegistry(),
                fromProviders(PojoCodecProvider.builder().automatic(true).build()));
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .uuidRepresentation(UuidRepresentation.STANDARD)
                .codecRegistry(registry)
                .build();
        this.mongoClient = MongoClients.create(settings);
        this.collection = mongoClient
                .getDatabase(dbName)
                .getCollection(collectionName, HistoryContent.class);
        log.info("HistoryRepositoryMongo[0]: connected to {}/{}", dbName, collectionName);
    }

    @Override
    public void close() {
        mongoClient.close();
        log.debug("close[1]: disconnected");
    }

    @Override
    public void save(HistoryContent content) {
        Objects.requireNonNull(content, "content must not be null");
        MongoCalls.execute("Cannot save history " + content.getId(),
                () -> collection.insertOne(content));
        log.debug("save[1]: saved history {}", content.getId());
    }

    @Override
    public Optional<HistoryContent> getById(UUID id) {
        Objects.requireNonNull(id, "id must not be null");
        return MongoCalls.execute("Cannot read history " + id,
                () -> Optional.ofNullable(collection.find(Filters.eq("_id", id)).first()));
    }

    @Override
    public List<HistoryContent> getAll() {
        return MongoCalls.execute("Cannot read history",
                () -> collection.find().into(new ArrayList<>()));
    }

    @Override
    public List<HistoryContent> getByClassName(String className) {
        Objects.requireNonNull(className, "className must not be null");
        return MongoCalls.execute("Cannot read history by className",
                () -> collection.find(Filters.eq("className", className)).into(new ArrayList<>()));
    }

    @Override
    public List<HistoryContent> getByMethodName(String methodName) {
        Objects.requireNonNull(methodName, "methodName must not be null");
        return MongoCalls.execute("Cannot read history by methodName",
                () -> collection.find(Filters.eq("methodName", methodName)).into(new ArrayList<>()));
    }

    @Override
    public boolean update(HistoryContent content) {
        Objects.requireNonNull(content, "content must not be null");
        Objects.requireNonNull(content.getId(), "content id must not be null");
        UpdateResult result = MongoCalls.execute("Cannot update history " + content.getId(),
                () -> collection.replaceOne(
                        Filters.eq("_id", content.getId()),
                        content,
                        new ReplaceOptions().upsert(false)));
        boolean updated = result.getMatchedCount() == 1;
        if (updated) {
            log.debug("update[1]: updated history {}", content.getId());
        } else {
            log.debug("update[1]: history {} was not found", content.getId());
        }
        return updated;
    }

    @Override
    public boolean deleteById(UUID id) {
        Objects.requireNonNull(id, "id must not be null");
        DeleteResult result = MongoCalls.execute("Cannot delete history " + id,
                () -> collection.deleteOne(Filters.eq("_id", id)));
        boolean deleted = result.getDeletedCount() == 1;
        if (deleted) {
            log.debug("deleteById[1]: deleted history {}", id);
        } else {
            log.debug("deleteById[1]: history {} was not found", id);
        }
        return deleted;
    }

    @Override
    public boolean delete(HistoryContent content) {
        Objects.requireNonNull(content, "content must not be null");
        return deleteById(content.getId());
    }
}