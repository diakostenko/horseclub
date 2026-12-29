package ru.sfedu.horseclub.api;

import org.junit.Before;
import org.junit.Test;
import ru.sfedu.horseclub.TestBase;
import ru.sfedu.horseclub.cli.CliCommandExecutor;
import ru.sfedu.horseclub.cli.CliOperation;
import ru.sfedu.horseclub.cli.CliProvider;
import ru.sfedu.horseclub.cli.CliRepositoryFactory;
import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.history.HistoryContent;
import ru.sfedu.horseclub.model.history.HistoryStatus;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Тесты API: каждый вариант использования и отказ при неверных параметрах. */
public class HorseClubApiTest extends TestBase {
    private IHorseClubApi api;
    private String[] sent;
    private Object result;
    private HistoryContent saved;
    private int historyReads;

    /** Подменяет исполнитель и хранилище истории. */
    @Before
    public void createApi() {
        CliRepositoryFactory factory = new CliRepositoryFactory() {
            @Override
            public <T extends LongIdentifiable> ICrudRepository<T> create(CliProvider provider, Class<T> type) {
                throw new UnsupportedOperationException();
            }

            @Override
            public IHistoryRepository createHistoryRepository() {
                return history();
            }
        };
        CliCommandExecutor executor = new CliCommandExecutor(factory) {
            @Override
            public Object execute(String[] arguments) throws IOException {
                sent = arguments;
                return result;
            }
        };
        api = new HorseClubApi(executor, factory, CliProvider.CSV);
    }

    /** Проверяет вариант использования «Записаться на тренировку». */
    @Test
    public void bookTrainingTest() {
        result = null;
        api.bookTraining(1L, 2L, 3L);
        assertSent("CSV", "Booking", "book", "1", "2", "3");
    }

    /** Проверяет вариант использования «Записаться на групповую тренировку». */
    @Test
    public void bookGroupTrainingTest() {
        result = null;
        api.bookGroupTraining(1L, 2L, 3L);
        assertSent("CSV", "Booking", "book-group", "1", "2", "3");
    }

    /** Проверяет вариант использования «Проверить занятость инструктора». */
    @Test
    public void checkInstructorAvailabilityTest() {
        result = true;
        api.checkInstructorAvailability(1L, LocalDateTime.of(2030, 1, 1, 10, 0), LocalDateTime.of(2030, 1, 1, 11, 0));
        assertSent("CSV", "TrainingSession", "instructor-available", "1", "2030-01-01T10:00", "2030-01-01T11:00");
    }

    /** Проверяет вариант использования «Проверить занятость лошади». */
    @Test
    public void checkHorseAvailabilityTest() {
        result = true;
        api.checkHorseAvailability(1L, LocalDateTime.of(2030, 1, 1, 10, 0), LocalDateTime.of(2030, 1, 1, 11, 0));
        assertSent("CSV", "TrainingSession", "horse-available", "1", "2030-01-01T10:00", "2030-01-01T11:00");
    }

    /** Проверяет вариант использования «Просматривать тренировки». */
    @Test
    public void viewTrainingsTest() {
        result = Collections.emptyList();
        api.viewTrainings();
        assertSent("CSV", "TrainingSession", "search", "-", "-", "-", "-", "-", "-");
    }

    /** Проверяет вариант использования «Фильтр по дате». */
    @Test
    public void filterTrainingsByDateTest() {
        result = Collections.emptyList();
        api.filterTrainingsByDate(LocalDate.of(2030, 1, 1));
        assertSent("CSV", "TrainingSession", "search", "2030-01-01", "-", "-", "-", "-", "-");
    }

    /** Проверяет вариант использования «Фильтр по инструктору». */
    @Test
    public void filterTrainingsByInstructorTest() {
        result = Collections.emptyList();
        api.filterTrainingsByInstructor(1L);
        assertSent("CSV", "TrainingSession", "search", "-", "1", "-", "-", "-", "-");
    }

    /** Проверяет вариант использования «Фильтр по лошади». */
    @Test
    public void filterTrainingsByHorseTest() {
        result = Collections.emptyList();
        api.filterTrainingsByHorse(1L);
        assertSent("CSV", "TrainingSession", "search", "-", "-", "1", "-", "-", "-");
    }

    /** Проверяет вариант использования «Фильтр по клиенту». */
    @Test
    public void filterTrainingsByClientTest() {
        result = Collections.emptyList();
        api.filterTrainingsByClient(1L);
        assertSent("CSV", "TrainingSession", "search", "-", "-", "-", "1", "-", "-");
    }

    /** Проверяет вариант использования «Фильтр по занятости инструктора». */
    @Test
    public void filterTrainingsByInstructorAvailabilityTest() {
        result = Collections.emptyList();
        api.filterTrainingsByInstructorAvailability(true);
        assertSent("CSV", "TrainingSession", "search", "-", "-", "-", "-", "available", "-");
    }

    /** Проверяет вариант использования «Фильтр по занятости лошади». */
    @Test
    public void filterTrainingsByHorseAvailabilityTest() {
        result = Collections.emptyList();
        api.filterTrainingsByHorseAvailability(false);
        assertSent("CSV", "TrainingSession", "search", "-", "-", "-", "-", "-", "busy");
    }

    /** Проверяет вариант использования «Изменить запись на тренировку». */
    @Test
    public void editBookingTest() {
        result = null;
        api.editBooking(1L, 2L, null);
        assertSent("CSV", "Booking", "reschedule", "1", "2");
    }

    /** Проверяет вариант использования «Перенести тренировку». */
    @Test
    public void rescheduleTrainingTest() {
        result = null;
        api.rescheduleTraining(1L, 2L);
        assertSent("CSV", "Booking", "reschedule", "1", "2");
    }

    /** Проверяет вариант использования «Отменить запись». */
    @Test
    public void cancelBookingTest() {
        result = null;
        api.cancelBooking(1L, "sick");
        assertSent("CSV", "Booking", "cancel", "1", "sick");
    }

    /** Проверяет вариант использования «Оплатить услуги». */
    @Test
    public void payForServicesTest() {
        result = null;
        api.payForServices(CliOperation.PAY_TRAINING, Arrays.asList("1", "2", "3", "CASH"));
        assertSent("CSV", "Payment", "pay-training", "1", "2", "3", "CASH");
    }

    /** Проверяет вариант использования «Оплатить тренировку». */
    @Test
    public void payTrainingTest() {
        result = null;
        api.payTraining(1L, 2L, 3L, "CASH");
        assertSent("CSV", "Payment", "pay-training", "1", "2", "3", "CASH");
    }

    /** Проверяет вариант использования «Приобрести абонемент». */
    @Test
    public void buySubscriptionTest() {
        result = null;
        api.buySubscription(1L, 2L, 3L, 4L, LocalDate.of(2030, 1, 1), LocalDate.of(2030, 2, 1), 8, "CASH");
        assertSent("CSV", "Subscription", "buy-subscription", "1", "2", "3", "4", "2030-01-01", "2030-02-01", "8", "CASH");
    }

    /** Проверяет вариант использования «Воспользоваться дополнительными услугами». */
    @Test
    public void useAdditionalServicesTest() {
        result = null;
        api.useAdditionalServices(CliOperation.RENT_HORSE, Arrays.asList("1", "2", "3", "2030-01-01T10:00", "2030-01-01T11:00"));
        assertSent("CSV", "Rental", "rent-horse", "1", "2", "3", "2030-01-01T10:00", "2030-01-01T11:00");
    }

    /** Проверяет вариант использования «Арендовать лошадь». */
    @Test
    public void rentHorseTest() {
        result = null;
        api.rentHorse(1L, 2L, 3L, LocalDateTime.of(2030, 1, 1, 10, 0), LocalDateTime.of(2030, 1, 1, 11, 0));
        assertSent("CSV", "Rental", "rent-horse", "1", "2", "3", "2030-01-01T10:00", "2030-01-01T11:00");
    }

    /** Проверяет вариант использования «Арендовать снаряжение». */
    @Test
    public void rentEquipmentTest() {
        result = null;
        api.rentEquipment(1L, 2L, 3L, LocalDateTime.of(2030, 1, 1, 10, 0), LocalDateTime.of(2030, 1, 1, 11, 0));
        assertSent("CSV", "Rental", "rent-equipment", "1", "2", "3", "2030-01-01T10:00", "2030-01-01T11:00");
    }

    /** Проверяет вариант использования «Записаться на соревнование». */
    @Test
    public void registerForCompetitionTest() {
        result = null;
        api.registerForCompetition(1L, 2L, 3L, null, "junior");
        assertSent("CSV", "CompetitionRegistration", "register-competition", "1", "2", "3", "-", "junior");
    }

    /** Проверяет вариант использования «Управлять лошадьми и уходом». */
    @Test
    public void manageHorsesAndCareTest() {
        result = Collections.emptyList();
        api.manageHorsesAndCare("Horse", CliOperation.READ_ALL, null, null);
        assertSent("CSV", "Horse", "read-all");
    }

    /** Проверяет вариант использования «Лошади». */
    @Test
    public void manageHorsesTest() {
        result = null;
        api.manageHorses(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "Horse", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Питание лошадей». */
    @Test
    public void manageHorseFeedingTest() {
        result = null;
        api.manageHorseFeeding(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "HorseFeedingPlan", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Здоровье лошадей». */
    @Test
    public void manageHorseHealthTest() {
        result = null;
        api.manageHorseHealth(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "HorseHealthRecord", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Снаряжение». */
    @Test
    public void manageEquipmentTest() {
        result = null;
        api.manageEquipment(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "Equipment", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Стойла». */
    @Test
    public void manageStallsTest() {
        result = null;
        api.manageStalls(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "Stall", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Управлять людьми». */
    @Test
    public void managePeopleTest() {
        result = Collections.emptyList();
        api.managePeople("Client", CliOperation.READ_ALL, null, null);
        assertSent("CSV", "Client", "read-all");
    }

    /** Проверяет вариант использования «Клиенты». */
    @Test
    public void manageClientsTest() {
        result = null;
        api.manageClients(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "Client", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Инструкторы». */
    @Test
    public void manageInstructorsTest() {
        result = null;
        api.manageInstructors(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "Instructor", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Страховки». */
    @Test
    public void manageInsurancePoliciesTest() {
        result = null;
        api.manageInsurancePolicies(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "InsurancePolicy", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Сотрудники». */
    @Test
    public void manageEmployeesTest() {
        result = null;
        api.manageEmployees(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "Employee", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Питание сотрудников». */
    @Test
    public void manageEmployeeMealsTest() {
        result = null;
        api.manageEmployeeMeals(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "EmployeeMeal", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Ответственные лица». */
    @Test
    public void manageResponsiblePersonsTest() {
        result = null;
        api.manageResponsiblePersons(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "ResponsiblePerson", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Управлять занятиями». */
    @Test
    public void manageLessonsTest() {
        result = Collections.emptyList();
        api.manageLessons("TrainingSession", CliOperation.READ_ALL, null, null);
        assertSent("CSV", "TrainingSession", "read-all");
    }

    /** Проверяет вариант использования «Тренировки». */
    @Test
    public void manageTrainingsTest() {
        result = null;
        api.manageTrainings(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "TrainingSession", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Манежи». */
    @Test
    public void manageArenasTest() {
        result = null;
        api.manageArenas(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "Arena", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Виды тренировок». */
    @Test
    public void manageTrainingTypesTest() {
        result = null;
        api.manageTrainingTypes(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "TrainingType", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Расписание». */
    @Test
    public void manageSchedulesTest() {
        result = null;
        api.manageSchedules(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "ArenaSchedule", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Абонементы». */
    @Test
    public void manageSubscriptionsTest() {
        result = null;
        api.manageSubscriptions(CliOperation.READ_BY_ID, 1L, null);
        assertSent("CSV", "Subscription", "read-by-id", "1");
    }

    /** Проверяет вариант использования «Отслеживать изменения данных». */
    @Test
    public void trackChangesTest() {
        api.trackChanges(null);
        assertEquals(1, historyReads);
    }

    /** Проверяет вариант использования «Сохранить историю изменений». */
    @Test
    public void saveChangeHistoryTest() {
        assertTrue(api.saveChangeHistory("Horse", "create", Collections.emptyMap()).isPresent());
        assertEquals(HistoryStatus.SUCCESS, saved.getStatus());
    }

    /** Проверяет вариант использования «Обработать ошибку». */
    @Test
    public void handleErrorTest() {
        api.handleError("Horse", "readById", "not found");
        assertEquals(HistoryStatus.FAULT, saved.getStatus());
    }

    /** Негативный тест: операция не относится к оплате. */
    @Test(expected = IllegalArgumentException.class)
    public void payForServicesRejectsWrongOperationTest() {
        api.payForServices(CliOperation.CREATE, Collections.emptyList());
    }

    /** Негативный тест: сущность из другого раздела. */
    @Test(expected = IllegalArgumentException.class)
    public void managePeopleRejectsWrongEntityTest() {
        api.managePeople("Horse", CliOperation.READ_ALL, null, null);
    }

    private void assertSent(String... expected) {
        assertArrayEquals(expected, sent);
    }

    private IHistoryRepository history() {
        return new IHistoryRepository() {
            @Override
            public void save(HistoryContent content) {
                saved = content;
            }

            @Override
            public Optional<HistoryContent> getById(UUID id) {
                return Optional.empty();
            }

            @Override
            public List<HistoryContent> getAll() {
                historyReads++;
                return Collections.emptyList();
            }

            @Override
            public List<HistoryContent> getByClassName(String className) {
                return Collections.emptyList();
            }

            @Override
            public List<HistoryContent> getByMethodName(String methodName) {
                return Collections.emptyList();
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
                // Нечего освобождать
            }
        };
    }
}
