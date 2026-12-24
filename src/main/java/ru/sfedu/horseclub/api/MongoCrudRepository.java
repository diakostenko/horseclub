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
import org.bson.BsonReader;
import org.bson.BsonWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import ru.sfedu.horseclub.model.LongIdentifiable;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static org.bson.codecs.configuration.CodecRegistries.fromCodecs;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class MongoCrudRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
    private static final Logger log = LogManager.getLogger(MongoCrudRepository.class);

    private final MongoClient mongoClient;
    private final MongoCollection<T> collection;

    public MongoCrudRepository(String uri, String dbName, String collectionName, Class<T> entityType) {
        Objects.requireNonNull(uri, "uri must not be null");
        Objects.requireNonNull(dbName, "dbName must not be null");
        Objects.requireNonNull(collectionName, "collectionName must not be null");
        Objects.requireNonNull(entityType, "entityType must not be null");

        CodecRegistry registry = fromRegistries(
                fromCodecs(new LocalTimeCodec(), new DayOfWeekCodec()),
                MongoClientSettings.getDefaultCodecRegistry(),
                fromProviders(PojoCodecProvider.builder().automatic(true).build()));
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .codecRegistry(registry)
                .build();
        mongoClient = MongoClients.create(settings);
        collection = mongoClient.getDatabase(dbName).getCollection(collectionName, entityType);
        log.info("MongoCrudRepository[0]: connected to {}/{}", dbName, collectionName);
    }

    @Override
    public void create(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Objects.requireNonNull(entity.getId(), "entity id must not be null");
        MongoCalls.execute("Cannot insert entity id=" + entity.getId(),
                () -> collection.insertOne(entity));
        log.info("create[1]: {} id={}", collection.getNamespace().getCollectionName(), entity.getId());
    }

    @Override
    public Optional<T> readById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        Optional<T> result = MongoCalls.execute("Cannot read entity id=" + id,
                () -> Optional.ofNullable(collection.find(Filters.eq("_id", id)).first()));
        log.debug("readById[2]: {} id={} found={}",
                collection.getNamespace().getCollectionName(), id, result.isPresent());
        return result;
    }

    @Override
    public List<T> readAll() {
        List<T> result = MongoCalls.execute("Cannot read entities",
                () -> collection.find().into(new ArrayList<>()));
        log.debug("readAll[3]: {} rows={}", collection.getNamespace().getCollectionName(), result.size());
        return result;
    }

    @Override
    public boolean update(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Objects.requireNonNull(entity.getId(), "entity id must not be null");
        UpdateResult result = MongoCalls.execute("Cannot update entity id=" + entity.getId(),
                () -> collection.replaceOne(
                        Filters.eq("_id", entity.getId()),
                        entity,
                        new ReplaceOptions().upsert(false)));
        boolean updated = result.getMatchedCount() == 1;
        log.info("update[4]: {} id={} updated={}",
                collection.getNamespace().getCollectionName(), entity.getId(), updated);
        return updated;
    }

    @Override
    public boolean deleteById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        DeleteResult result = MongoCalls.execute("Cannot delete entity id=" + id,
                () -> collection.deleteOne(Filters.eq("_id", id)));
        boolean deleted = result.getDeletedCount() == 1;
        log.info("deleteById[5]: {} id={} deleted={}",
                collection.getNamespace().getCollectionName(), id, deleted);
        return deleted;
    }

    @Override
    public void close() {
        mongoClient.close();
        log.debug("close[6]: disconnected");
    }

    private static final class LocalTimeCodec implements Codec<LocalTime> {
        @Override
        public LocalTime decode(BsonReader reader, DecoderContext decoderContext) {
            return LocalTime.parse(reader.readString());
        }

        @Override
        public void encode(BsonWriter writer, LocalTime value, EncoderContext encoderContext) {
            writer.writeString(value.toString());
        }

        @Override
        public Class<LocalTime> getEncoderClass() {
            return LocalTime.class;
        }
    }

    private static final class DayOfWeekCodec implements Codec<DayOfWeek> {
        @Override
        public DayOfWeek decode(BsonReader reader, DecoderContext decoderContext) {
            return DayOfWeek.valueOf(reader.readString());
        }

        @Override
        public void encode(BsonWriter writer, DayOfWeek value, EncoderContext encoderContext) {
            writer.writeString(value.name());
        }

        @Override
        public Class<DayOfWeek> getEncoderClass() {
            return DayOfWeek.class;
        }
    }
}
