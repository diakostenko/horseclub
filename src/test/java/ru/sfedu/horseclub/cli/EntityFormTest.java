package ru.sfedu.horseclub.cli;

import org.junit.Test;
import ru.sfedu.horseclub.api.ICrudRepository;
import ru.sfedu.horseclub.api.IHistoryRepository;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.lessons.TrainingSession;
import ru.sfedu.horseclub.model.people.Client;
import ru.sfedu.horseclub.model.people.Instructor;
import ru.sfedu.horseclub.model.people.Person;

import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class EntityFormTest {
    @Test
    public void createAssignsNextIdAndParsesTimesMapAndDates() throws Exception {
        MemoryRepository<HorseFeedingPlan> plans = new MemoryRepository<>();
        HorseFeedingPlan existing = new HorseFeedingPlan();
        existing.setId(4L);
        plans.create(existing);
        MemoryFactory repositories = new MemoryFactory();
        repositories.register(HorseFeedingPlan.class, plans);
        EntityForm form = form("2026-01-01\n2026-12-31\n08:00,18:00\n"
                + "овёс=2000,сено=5000\nРацион\n",
                repositories);

        HorseFeedingPlan created = form.create(HorseFeedingPlan.class);

        assertEquals(Long.valueOf(5), created.getId());
        assertEquals(LocalTime.of(8, 0), created.getFeedingTimes().get(0));
        assertEquals(LocalTime.of(18, 0), created.getFeedingTimes().get(1));
        assertEquals(Double.valueOf(2000), created.getIngredientAmountsGrams().get("овёс"));
        assertEquals(LocalDate.of(2026, 1, 1), created.getValidFrom());
        assertEquals(LocalDate.of(2026, 12, 31), created.getValidUntil());
    }

    @Test
    public void createRetriesInvalidValuesUntilEachFieldParses() throws Exception {
        MemoryFactory repositories = new MemoryFactory();
        StringWriter captured = new StringWriter();
        EntityForm form = new EntityForm(new StringReader("invalid-date\n2026-01-01\ninvalid-date\n2026-12-31\n"
                + "08:00,invalid\n08:00,18:00\nовёс=NaN\nовёс=2000\nРацион\n"),
                new PrintWriter(captured), repositories, CliProvider.CSV, entity -> { });

        HorseFeedingPlan created = form.create(HorseFeedingPlan.class);

        assertEquals(2, created.getFeedingTimes().size());
        assertEquals(Double.valueOf(2000), created.getIngredientAmountsGrams().get("овёс"));
        assertEquals(LocalDate.of(2026, 1, 1), created.getValidFrom());
        assertTrue(captured.toString().contains("Некорректное значение"));
        assertTrue(captured.toString().contains("Попробуйте ещё раз."));
    }

    @Test
    public void createRequiresHorseNameAndAllowsBackToCancel() throws Exception {
        MemoryFactory repositories = new MemoryFactory();
        List<String> responses = new ArrayList<>();
        responses.add("");
        responses.add("Comet");
        for (int i = 0; i < 10; i++) {
            responses.add("");
        }
        StringWriter captured = new StringWriter();
        EntityForm form = new EntityForm(new StringReader(String.join("\n", responses) + "\n"),
                new PrintWriter(captured), repositories, CliProvider.CSV, entity -> { });

        Horse horse = form.create(Horse.class);

        assertEquals("Comet", horse.getRegisteredName());
        assertTrue(captured.toString().contains("поле обязательно для заполнения"));
        assertThrows(EntityForm.FormCancelledException.class,
                () -> form("back\n", new MemoryFactory()).create(Horse.class));
    }

    @Test
    public void createRequiresTrainingFieldsAndRepromptsUntilTimeRangeIsValid() throws Exception {
        MemoryFactory repositories = new MemoryFactory();
        MemoryRepository<Instructor> instructors = new MemoryRepository<>();
        Instructor instructor = new Instructor();
        instructor.setId(11L);
        instructors.create(instructor);
        repositories.register(Instructor.class, instructors);
        String script = String.join("\n",
                "", "2026-12-29T11:00", "2026-12-29T10:00", "", "1",
                "", "", "", "", "11", "", "", "", "2026-12-29T12:00");
        StringWriter captured = new StringWriter();
        EntityForm form = new EntityForm(new StringReader(script), new PrintWriter(captured),
                repositories, CliProvider.CSV, entity -> { });

        TrainingSession training = form.create(TrainingSession.class);

        assertEquals(java.time.LocalDateTime.parse("2026-12-29T11:00"), training.getStartAt());
        assertEquals(java.time.LocalDateTime.parse("2026-12-29T12:00"), training.getEndAt());
        assertEquals(instructor, training.getInstructor());
        assertTrue(training.getStatus() != null);
        assertTrue(captured.toString().contains("поле обязательно для заполнения"));
        assertTrue(captured.toString().contains("Время начала должно быть раньше времени окончания."));
    }

    @Test
    public void createCanCreateAndPersistANewPersonForAClient() throws Exception {
        MemoryRepository<Person> people = new MemoryRepository<>();
        Person existing = new Person();
        existing.setId(6L);
        people.create(existing);
        MemoryFactory repositories = new MemoryFactory();
        repositories.register(Person.class, people);
        List<LongIdentifiable> nestedCreates = new ArrayList<>();
        String script = "\n1\n1\n1\nGoal\n\nNew\nPerson\n\n555\n\nAddress\n";
        EntityForm form = new EntityForm(new StringReader(script), new PrintWriter(new StringWriter()),
                repositories, CliProvider.CSV, nestedCreates::add);

        Client client = form.create(Client.class);

        assertEquals(Long.valueOf(7), client.getPerson().getId());
        assertEquals(1, nestedCreates.size());
        assertSame(client.getPerson(), nestedCreates.get(0));
    }

    @Test
    public void createRetriesWhenRelatedObjectIdDoesNotExist() throws Exception {
        MemoryRepository<Person> people = new MemoryRepository<>();
        Person existing = new Person();
        existing.setId(7L);
        people.create(existing);
        MemoryFactory repositories = new MemoryFactory();
        repositories.register(Person.class, people);
        StringWriter captured = new StringWriter();
        EntityForm form = new EntityForm(new StringReader("\n99\n1\n\n\n\n99\n7\n"),
                new PrintWriter(captured), repositories, CliProvider.CSV, entity -> { });

        Client client = form.create(Client.class);

        assertSame(existing, client.getPerson());
        assertEquals(ru.sfedu.horseclub.model.people.ClientStatus.values()[0], client.getStatus());
        assertTrue(captured.toString().contains("Person не найден: ID 99"));
        assertTrue(captured.toString().contains("выберите номер"));
    }

    @Test
    public void createResolvesListOfRelatedObjectsById() throws Exception {
        MemoryRepository<Horse> horses = new MemoryRepository<>();
        Horse horse = new Horse();
        horse.setId(2L);
        horses.create(horse);
        MemoryFactory repositories = new MemoryFactory();
        repositories.register(Horse.class, horses);
        StringWriter captured = new StringWriter();
        EntityForm form = new EntityForm(new StringReader("404,2\n2\n"),
                new PrintWriter(captured), repositories, CliProvider.CSV, entity -> { });

        HorseListHolder holder = form.create(HorseListHolder.class);

        assertEquals(1, holder.getHorses().size());
        assertSame(horse, holder.getHorses().get(0));
        assertTrue(captured.toString().contains("Horse не найден: ID 404"));
    }

    @Test
    public void updateKeepsBlankFieldsAndChangesEnteredValues() throws Exception {
        MemoryFactory repositories = new MemoryFactory();
        HorseFeedingPlan current = plan(9L);
        EntityForm form = form("\n\n\n\nНовое описание\n", repositories);

        HorseFeedingPlan updated = form.update(HorseFeedingPlan.class, current);

        assertSame(current, updated);
        assertEquals("Новое описание", updated.getNotes());
        assertEquals(LocalTime.of(8, 0), updated.getFeedingTimes().get(0));
        assertEquals(Double.valueOf(2000), updated.getIngredientAmountsGrams().get("овёс"));
        assertEquals(LocalDate.of(2026, 1, 1), updated.getValidFrom());
    }

    @Test
    public void updateRetriesInvalidCollectionAndRetainsOtherFields() throws Exception {
        MemoryFactory repositories = new MemoryFactory();
        HorseFeedingPlan current = plan(9L);
        StringWriter captured = new StringWriter();
        EntityForm form = new EntityForm(new StringReader("\n\nbroken-time\n08:00,18:00\n\n\n"),
                new PrintWriter(captured), repositories, CliProvider.CSV, entity -> { });

        HorseFeedingPlan updated = form.update(HorseFeedingPlan.class, current);

        assertEquals(2, updated.getFeedingTimes().size());
        assertEquals("Прежнее описание", updated.getNotes());
        assertTrue(captured.toString().contains("Некорректное значение"));
    }

    @Test
    public void nextIdReturnsOneGreaterThanTheLargestExistingId() {
        MemoryRepository<HorseFeedingPlan> plans = new MemoryRepository<>();
        plans.create(plan(12L));
        plans.create(plan(5L));
        MemoryFactory repositories = new MemoryFactory();
        repositories.register(HorseFeedingPlan.class, plans);

        assertEquals(13L, form("", repositories).nextId(HorseFeedingPlan.class));
    }

    @Test
    public void nextIdPropagatesRepositoryFailures() {
        MemoryRepository<HorseFeedingPlan> plans = new MemoryRepository<>();
        plans.failReadAll = true;
        MemoryFactory repositories = new MemoryFactory();
        repositories.register(HorseFeedingPlan.class, plans);

        assertThrows(IllegalStateException.class,
                () -> form("", repositories).nextId(HorseFeedingPlan.class));
    }

    private EntityForm form(String script, MemoryFactory repositories) {
        return new EntityForm(new StringReader(script), new PrintWriter(new StringWriter()),
                repositories, CliProvider.CSV, entity -> { });
    }

    private HorseFeedingPlan plan(long id) {
        HorseFeedingPlan plan = new HorseFeedingPlan();
        plan.setId(id);
        plan.setFeedingTimes(List.of(LocalTime.of(8, 0), LocalTime.of(18, 0)));
        plan.setIngredientAmountsGrams(Map.of("овёс", 2000.0));
        plan.setNotes("Прежнее описание");
        plan.setValidFrom(LocalDate.of(2026, 1, 1));
        plan.setValidUntil(LocalDate.of(2026, 12, 31));
        return plan;
    }

    private static final class MemoryFactory implements CliRepositoryFactory {
        private final Map<Class<?>, MemoryRepository<?>> repositories = new HashMap<>();
        private final MemoryHistory history = new MemoryHistory();

        private <T extends LongIdentifiable> void register(Class<T> type, MemoryRepository<T> repository) {
            repositories.put(type, repository);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends LongIdentifiable> ICrudRepository<T> create(CliProvider provider, Class<T> entityType) {
            return (ICrudRepository<T>) repositories.computeIfAbsent(entityType, ignored -> new MemoryRepository<>());
        }

        @Override
        public IHistoryRepository createHistoryRepository() {
            return history;
        }
    }

    private static final class MemoryRepository<T extends LongIdentifiable> implements ICrudRepository<T> {
        private final List<T> entities = new ArrayList<>();
        private boolean failReadAll;

        @Override
        public void create(T entity) {
            entities.add(entity);
        }

        @Override
        public Optional<T> readById(Long id) {
            return entities.stream().filter(entity -> entity.getId().equals(id)).findFirst();
        }

        @Override
        public List<T> readAll() {
            if (failReadAll) {
                throw new IllegalStateException("repository read failed");
            }
            return new ArrayList<>(entities);
        }

        @Override
        public boolean update(T entity) {
            return false;
        }

        @Override
        public boolean deleteById(Long id) {
            return false;
        }

        @Override
        public void close() {
        }
    }

    private static final class MemoryHistory implements IHistoryRepository {
        @Override
        public void save(HistoryContent content) {
        }

        @Override
        public Optional<HistoryContent> getById(UUID id) {
            return Optional.empty();
        }

        @Override
        public List<HistoryContent> getAll() {
            return new ArrayList<>();
        }

        @Override
        public List<HistoryContent> getByClassName(String className) {
            return new ArrayList<>();
        }

        @Override
        public List<HistoryContent> getByMethodName(String methodName) {
            return new ArrayList<>();
        }

        @Override
        public boolean update(HistoryContent content) {
            return false;
        }

        @Override
        public boolean deleteById(UUID id) {
            return false;
        }

        @Override
        public boolean delete(HistoryContent content) {
            return false;
        }

        @Override
        public void close() {
        }
    }

    public static final class HorseListHolder implements LongIdentifiable {
        private Long id;
        private List<Horse> horses;

        public HorseListHolder() {
        }

        @Override
        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public List<Horse> getHorses() {
            return horses;
        }

        public void setHorses(List<Horse> horses) {
            this.horses = horses;
        }
    }
}
