package ru.sfedu.horseclub.api.jdbc;

import ru.sfedu.horseclub.api.jdbc.mapper.horses.HorseFeedingPlanJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.horses.HorseHealthRecordJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.horses.HorseJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.horses.StallJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.ArenaJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.ArenaScheduleJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.BookingJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.SubscriptionJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.TrainingSessionJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.lessons.TrainingTypeJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.ClientJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.EmployeeJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.EmployeeMealJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.InstructorJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.InsurancePolicyJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.PersonJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.people.ResponsiblePersonJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.CompetitionJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.CompetitionRegistrationJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.PaymentJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.PriceItemJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.services.RentalJdbcMapper;
import ru.sfedu.horseclub.api.jdbc.mapper.tack.EquipmentJdbcMapper;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;

/**
 * Подготовка схемы и родительских записей для тестов со связанными таблицами.
 */
public final class JdbcTestSchema {
    private JdbcTestSchema() {
    }

    /** Создаёт все таблицы: родительские раньше зависимых. */
    public static void createTables(DbConnectionProvider provider) {
        Arrays.asList(

                new PersonJdbcMapper(),
                new ClientJdbcMapper(),
                new EmployeeJdbcMapper(),
                new InstructorJdbcMapper(),
                new ResponsiblePersonJdbcMapper(),
                new InsurancePolicyJdbcMapper(),
                new EmployeeMealJdbcMapper(),
                new StallJdbcMapper(),
                new HorseFeedingPlanJdbcMapper(),
                new HorseJdbcMapper(),
                new HorseHealthRecordJdbcMapper(),
                new EquipmentJdbcMapper(),
                new ArenaJdbcMapper(),
                new ArenaScheduleJdbcMapper(),
                new TrainingTypeJdbcMapper(),
                new TrainingSessionJdbcMapper(),
                new SubscriptionJdbcMapper(),
                new BookingJdbcMapper(),
                new CompetitionJdbcMapper(),
                new CompetitionRegistrationJdbcMapper(),
                new RentalJdbcMapper(),
                new PaymentJdbcMapper(),
                new PriceItemJdbcMapper()
        ).forEach(mapper -> new JdbcCrudRepository<>(provider, mapper).close());
    }

    public static void insertRow(DbConnectionProvider provider, String table, long id) {
        execute(provider, "INSERT INTO " + table + " (id) VALUES (" + id + ")");
    }

    public static void insertHorse(DbConnectionProvider provider, long id) {
        execute(provider, "INSERT INTO horse (id, registered_name) VALUES (" + id + ", 'Test')");
    }

    public static void dropTables(DbConnectionProvider provider) {
        execute(provider, "DROP SCHEMA PUBLIC CASCADE");
    }

    private static void execute(DbConnectionProvider provider, String sql) {
        try (Connection connection = provider.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
