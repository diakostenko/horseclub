package ru.sfedu.horseclub.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.people.Person;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.Reader;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public final class EntityForm {
    private final BufferedReader input;
    private final PrintWriter output;
    private final CliRepositoryFactory repositories;
    private final CliProvider provider;
    private final ObjectMapper mapper;
    private final EntityCreator entityCreator;

    public EntityForm(
            Reader input,
            PrintWriter output,
            CliRepositoryFactory repositories,
            CliProvider provider,
            EntityCreator entityCreator) {
        Objects.requireNonNull(input, "input must not be null");
        this.input = input instanceof BufferedReader ? (BufferedReader) input : new BufferedReader(input);
        this.output = Objects.requireNonNull(output, "output must not be null");
        this.repositories = Objects.requireNonNull(repositories, "repository factory must not be null");
        this.provider = Objects.requireNonNull(provider, "provider must not be null");
        this.entityCreator = Objects.requireNonNull(entityCreator, "entity creator must not be null");
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    public <T extends LongIdentifiable> T create(Class<T> entityType) throws IOException {
        T entity = instantiate(entityType);
        setId(entity, nextId(entityType));
        output.println("ID будет назначен автоматически: " + entity.getId());
        for (FormProperty property : properties(entityType)) {
            if ("id".equals(property.name)) {
                continue;
            }
            Object value = readField(property, entity, false);
            writeProperty(property, entity, value);
        }
        validateEntity(entity);
        return entity;
    }

    public <T extends LongIdentifiable> T update(Class<T> entityType, T current) throws IOException {
        Objects.requireNonNull(current, "current entity must not be null");
        for (FormProperty property : properties(entityType)) {
            if ("id".equals(property.name)) {
                continue;
            }
            Object value = readField(property, current, true);
            writeProperty(property, current, value);
        }
        validateEntity(current);
        return current;
    }

    public <T extends LongIdentifiable> long nextId(Class<T> entityType) {
        try (ICrudRepository<T> repository = repositories.create(provider, entityType)) {
            long maximum = repository.readAll().stream()
                    .map(LongIdentifiable::getId)
                    .filter(id -> id != null && id > 0)
                    .mapToLong(Long::longValue)
                    .max()
                    .orElse(0L);
            return Math.addExact(maximum, 1L);
        } catch (ArithmeticException e) {
            throw new IllegalStateException("Достигнут максимальный допустимый ID для "
                    + entityType.getSimpleName(), e);
        }
    }

    private Object readField(
            FormProperty property,
            Object entity,
            boolean updating) throws IOException {
        Type genericType = property.genericType;
        Class<?> rawType = property.type;
        Object existing = readProperty(property, entity);
        String lastInputError = null;
        while (true) {
            output.print(property.name + " (" + hint(rawType, genericType) + ")"
                    + fieldPromptSuffix(rawType, updating, isRequired(entity, property.name)) + ": ");
            output.flush();
            String text = input.readLine();
            if (text == null) {
                String detail = lastInputError == null ? "" : " Последняя ошибка: " + lastInputError;
                throw new IOException("Ввод завершён во время заполнения поля "
                        + property.name + "." + detail);
            }
            text = text.trim();
            if (text.equalsIgnoreCase("back")) {
                throw new FormCancelledException();
            }
            if (text.isEmpty()) {
                boolean required = isRequired(entity, property.name);
                if (updating && (!required || hasRequiredValue(existing))) {
                    return existing;
                }
                if (required) {
                    lastInputError = "поле обязательно для заполнения";
                    output.println("Некорректное значение: " + lastInputError + ". Попробуйте ещё раз.");
                    continue;
                }
                if (List.class.isAssignableFrom(rawType)) {
                    return new ArrayList<>();
                }
                if (Map.class.isAssignableFrom(rawType)) {
                    return new LinkedHashMap<>();
                }
                if (LongIdentifiable.class.isAssignableFrom(rawType) && rawType == Person.class) {
                    Person person = create(Person.class);
                    entityCreator.create(person);
                    return person;
                }
                return rawType.isPrimitive() ? primitiveDefault(rawType) : null;
            }
            try {
                return parseValue(text, rawType, genericType);
            } catch (IllegalArgumentException | ReflectiveOperationException e) {
                lastInputError = messageOf(e);
                output.println("Некорректное значение: " + lastInputError + ". Попробуйте ещё раз.");
            }
        }
    }

    private boolean isRequired(Object entity, String propertyName) {
        if (entity instanceof Horse) {
            return "registeredName".equals(propertyName);
        }
        if (entity instanceof TrainingSession) {
            return "startAt".equals(propertyName)
                    || "endAt".equals(propertyName)
                    || "status".equals(propertyName)
                    || "instructor".equals(propertyName);
        }
        return false;
    }

    private void validateEntity(LongIdentifiable entity) throws IOException {
        if (!(entity instanceof TrainingSession)) {
            return;
        }
        TrainingSession training = (TrainingSession) entity;
        FormProperty endAt = properties(entity.getClass()).stream()
                .filter(property -> "endAt".equals(property.name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Не найдено поле окончания тренировки."));
        while (training.getStartAt() == null || training.getEndAt() == null
                || !training.getStartAt().isBefore(training.getEndAt())) {
            output.println("Время начала должно быть раньше времени окончания.");
            Object value = readField(endAt, entity, false);
            writeProperty(endAt, entity, value);
        }
    }

    private boolean hasRequiredValue(Object value) {
        return value != null && (!(value instanceof String) || !((String) value).trim().isEmpty());
    }

    private Object parseValue(String text, Class<?> rawType, Type genericType)
            throws ReflectiveOperationException {
        if (rawType.isEnum()) {
            return parseEnum(text, rawType);
        }
        if (List.class.isAssignableFrom(rawType)) {
            Class<?> elementType = genericClass(genericType, 0);
            List<String> values = splitCommaSeparated(text);
            if (LongIdentifiable.class.isAssignableFrom(elementType)) {
                List<LongIdentifiable> entities = new ArrayList<>();
                for (String value : values) {
                    entities.add(readRelated(elementType, parseId(value)));
                }
                return entities;
            }
            List<Object> converted = new ArrayList<>();
            for (String value : values) {
                converted.add(mapper.convertValue(value, elementType));
            }
            return converted;
        }
        if (Map.class.isAssignableFrom(rawType)) {
            return parseDoubleMap(text);
        }
        if (LongIdentifiable.class.isAssignableFrom(rawType)) {
            return readRelated(rawType, parseId(text));
        }
        return mapper.convertValue(text, rawType);
    }

    private Object parseEnum(String text, Class<?> enumType) {
        Object[] values = enumType.getEnumConstants();
        int selected = Integer.parseInt(text);
        if (selected < 1 || selected > values.length) {
            throw new IllegalArgumentException("выберите номер от 1 до " + values.length);
        }
        return values[selected - 1];
    }

    private Map<String, Double> parseDoubleMap(String text) {
        Map<String, Double> result = new LinkedHashMap<>();
        for (String entry : splitCommaSeparated(text)) {
            int separator = entry.indexOf('=');
            if (separator <= 0 || separator == entry.length() - 1) {
                throw new IllegalArgumentException("используйте формат ключ=число");
            }
            String key = entry.substring(0, separator).trim();
            double value = Double.parseDouble(entry.substring(separator + 1).trim());
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("значение должно быть конечным числом");
            }
            if (key.isEmpty() || result.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("пустой или повторяющийся ключ: " + key);
            }
        }
        return result;
    }

    private List<String> splitCommaSeparated(String value) {
        List<String> values = Arrays.stream(value.split(",", -1))
                .map(String::trim)
                .collect(Collectors.toList());
        if (values.stream().anyMatch(String::isEmpty)) {
            throw new IllegalArgumentException("разделите значения запятыми без пустых элементов");
        }
        return values;
    }

    private LongIdentifiable readRelated(Class<?> entityType, long id) {
        if (!LongIdentifiable.class.isAssignableFrom(entityType)) {
            throw new IllegalArgumentException("Связанное поле не поддерживается: " + entityType.getSimpleName());
        }
        @SuppressWarnings("unchecked")
        Class<? extends LongIdentifiable> relatedType = (Class<? extends LongIdentifiable>) entityType;
        try (ICrudRepository<? extends LongIdentifiable> repository = createRepository(relatedType)) {
            Optional<? extends LongIdentifiable> related = repository.readById(id);
            return related.orElseThrow(() ->
                    new IllegalArgumentException(entityType.getSimpleName() + " не найден: ID " + id));
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private ICrudRepository<? extends LongIdentifiable> createRepository(
            Class<? extends LongIdentifiable> entityType) {
        return repositories.create(provider, (Class) entityType);
    }

    private long parseId(String text) {
        long id = Long.parseLong(text);
        if (id <= 0) {
            throw new IllegalArgumentException("ID должен быть положительным числом");
        }
        return id;
    }

    private String hint(Class<?> rawType, Type genericType) {
        if (rawType.isEnum()) {
            Object[] values = rawType.getEnumConstants();
            String options = java.util.stream.IntStream.range(0, values.length)
                    .mapToObj(index -> (index + 1) + "=" + values[index])
                    .collect(Collectors.joining(", "));
            return "номер: " + options;
        }
        if (rawType == LocalDate.class) {
            return "yyyy-MM-dd";
        }
        if (rawType == LocalDateTime.class) {
            return "yyyy-MM-ddTHH:mm";
        }
        if (rawType == LocalTime.class) {
            return "HH:mm";
        }
        if (List.class.isAssignableFrom(rawType)) {
            Class<?> elementType = genericClass(genericType, 0);
            if (LongIdentifiable.class.isAssignableFrom(elementType)) {
                return "ID объектов через запятую";
            }
            if (elementType == LocalTime.class) {
                return "HH:mm через запятую";
            }
            return "значения через запятую";
        }
        if (Map.class.isAssignableFrom(rawType)) {
            return "ключ=число, через запятую";
        }
        if (LongIdentifiable.class.isAssignableFrom(rawType)) {
            return rawType.getSimpleName() + ": ID";
        }
        if (rawType == Boolean.class || rawType == boolean.class) {
            return "true или false";
        }
        if (Number.class.isAssignableFrom(rawType) || rawType.isPrimitive()) {
            return "число";
        }
        return "текст";
    }

    private String fieldPromptSuffix(Class<?> rawType, boolean updating, boolean required) {
        if (updating) {
            return required
                    ? " [обязательно; Enter — оставить прежнее, back — отмена]"
                    : " [Enter — оставить прежнее, back — отмена]";
        }
        if (rawType == Person.class) {
            return " [Enter — создать нового человека, back — отмена]";
        }
        return required
                ? " [обязательно; back — отмена]"
                : " [Enter — пропустить, back — отмена]";
    }

    private Class<?> genericClass(Type genericType, int index) {
        if (!(genericType instanceof ParameterizedType)) {
            throw new IllegalArgumentException("Не удалось определить тип элементов списка.");
        }
        Type argument = ((ParameterizedType) genericType).getActualTypeArguments()[index];
        if (!(argument instanceof Class<?>)) {
            throw new IllegalArgumentException("Неподдерживаемый тип элемента списка.");
        }
        return (Class<?>) argument;
    }

    private List<FormProperty> properties(Class<?> entityType) {
        try {
            Map<String, PropertyDescriptor> accessors = new HashMap<>();
            for (PropertyDescriptor descriptor
                    : Introspector.getBeanInfo(entityType, Object.class).getPropertyDescriptors()) {
                accessors.put(descriptor.getName(), descriptor);
            }
            List<BeanPropertyDefinition> jacksonProperties = mapper.getSerializationConfig()
                    .introspect(mapper.constructType(entityType))
                    .findProperties();
            List<FormProperty> fields = new ArrayList<>();
            for (BeanPropertyDefinition definition : jacksonProperties) {
                PropertyDescriptor descriptor = accessors.get(definition.getName());
                if (descriptor == null || descriptor.getReadMethod() == null
                        || descriptor.getWriteMethod() == null) {
                    continue;
                }
                fields.add(new FormProperty(definition.getName(), definition.getPrimaryType().getRawClass(),
                        descriptor.getReadMethod().getGenericReturnType(),
                        descriptor.getReadMethod(), descriptor.getWriteMethod()));
            }
            return fields;
        } catch (IntrospectionException e) {
            throw new IllegalArgumentException("Не удалось прочитать поля " + entityType.getSimpleName(), e);
        }
    }

    private Object readProperty(FormProperty property, Object entity) {
        try {
            return property.getter.invoke(entity);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Не удалось прочитать поле " + property.name, e);
        }
    }

    private void writeProperty(FormProperty property, Object entity, Object value) {
        try {
            property.setter.invoke(entity, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Не удалось заполнить поле " + property.name, e);
        }
    }

    private <T> T instantiate(Class<T> entityType) {
        try {
            return entityType.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Не удалось создать " + entityType.getSimpleName(), e);
        }
    }

    private void setId(LongIdentifiable entity, long id) {
        try {
            entity.getClass().getMethod("setId", Long.class).invoke(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Не удалось назначить ID для " + entity.getClass().getSimpleName(), e);
        }
    }

    private Object primitiveDefault(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == char.class) {
            return '\0';
        }
        if (type == byte.class) {
            return (byte) 0;
        }
        if (type == short.class) {
            return (short) 0;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == float.class) {
            return 0.0f;
        }
        if (type == double.class) {
            return 0.0d;
        }
        throw new IllegalArgumentException("Неподдерживаемый тип: " + type.getName());
    }

    private String messageOf(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.trim().isEmpty()
                ? exception.getClass().getSimpleName()
                : message;
    }

    private static final class FormProperty {
        private final String name;
        private final Class<?> type;
        private final Type genericType;
        private final Method getter;
        private final Method setter;

        private FormProperty(
                String name,
                Class<?> type,
                Type genericType,
                Method getter,
                Method setter) {
            this.name = name;
            this.type = type;
            this.genericType = genericType;
            this.getter = getter;
            this.setter = setter;
        }
    }

    @FunctionalInterface
    public interface EntityCreator {
        void create(LongIdentifiable entity) throws IOException;
    }

    public static final class FormCancelledException extends IOException {
        private static final long serialVersionUID = 1L;

        private FormCancelledException() {
            super("Ввод формы отменён.");
        }
    }
}
