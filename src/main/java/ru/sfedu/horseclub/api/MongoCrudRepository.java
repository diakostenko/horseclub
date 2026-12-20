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
    }

    @Override
    public void create(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Objects.requireNonNull(entity.getId(), "entity id must not be null");
        collection.insertOne(entity);
    }

    @Override
    public Optional<T> readById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        return Optional.ofNullable(collection.find(Filters.eq("_id", id)).first());
    }

    @Override
    public List<T> readAll() {
        return collection.find().into(new ArrayList<>());
    }

    @Override
    public boolean update(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Objects.requireNonNull(entity.getId(), "entity id must not be null");
        UpdateResult result = collection.replaceOne(
                Filters.eq("_id", entity.getId()),
                entity,
                new ReplaceOptions().upsert(false));
        return result.getMatchedCount() == 1;
    }

    @Override
    public boolean deleteById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        DeleteResult result = collection.deleteOne(Filters.eq("_id", id));
        return result.getDeletedCount() == 1;
    }

    @Override
    public void close() {
        mongoClient.close();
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
