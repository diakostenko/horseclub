package ru.sfedu.horseclub.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class InteractiveShell {
    private static final List<CommandDefinition> BUILT_IN_COMMANDS = Arrays.asList(
            new CommandDefinition("help", "help", "Справка",
                    "Показать все разделы или подробности одной команды.",
                    "[команда или номер]", "help book-individual"),
            new CommandDefinition("exit", "exit", "Выход",
                    "Завершить работу приложения.", "нет", "exit"),
            new CommandDefinition("back", "back", "Назад",
                    "Вернуться из раздела в главное меню.", "нет", "back"));

    private final BufferedReader input;
    private final PrintWriter output;
    private final List<MenuSection> sections = createCatalog();

    public InteractiveShell() {
        this(new InputStreamReader(System.in, StandardCharsets.UTF_8),
                new PrintWriter(new OutputStreamWriter(System.out, StandardCharsets.UTF_8), true));
    }

    public InteractiveShell(Reader input, PrintWriter output) {
        Objects.requireNonNull(input, "input must not be null");
        this.input = input instanceof BufferedReader
                ? (BufferedReader) input
                : new BufferedReader(input);
        this.output = Objects.requireNonNull(output, "output must not be null");
    }

    public void run() {
        while (true) {
            printMainMenu();
            String line = readLine();
            if (line == null) {
                return;
            }

            String choice = line.trim();
            try {
                if (choice.equalsIgnoreCase("exit")) {
                    output.println("До свидания!");
                    return;
                }
                if (choice.equalsIgnoreCase("back")) {
                    output.println("Вы уже находитесь в главном меню.");
                    continue;
                }
                if (handleHelp(choice)) {
                    continue;
                }
                if (choice.isEmpty()) {
                    continue;
                }

                MenuSection section = findSection(choice);
                if (section == null) {
                    output.println("Неизвестный раздел. Введите номер раздела или help.");
                    continue;
                }
                if (runSection(section)) {
                    return;
                }
            } catch (Exception e) {
                printCommandError(e);
            }
        }
    }

    private boolean runSection(MenuSection section) {
        while (true) {
            printSection(section);
            String line = readLine();
            if (line == null) {
                return true;
            }

            String choice = line.trim();
            try {
                if (choice.equalsIgnoreCase("exit")) {
                    output.println("До свидания!");
                    return true;
                }
                if (choice.equalsIgnoreCase("back")) {
                    return false;
                }
                if (handleHelp(choice)) {
                    continue;
                }
                if (choice.isEmpty()) {
                    continue;
                }

                int commandIndex;
                try {
                    commandIndex = parseNumber(choice) - 1;
                } catch (NumberFormatException e) {
                    output.println("Неизвестная команда в разделе. Введите номер или help.");
                    continue;
                }
                if (commandIndex < 0 || commandIndex >= section.commands.size()) {
                    output.println("Неизвестная команда в разделе. Введите номер или help.");
                    continue;
                }
                CommandDefinition command = section.commands.get(commandIndex);
                output.println("Пункт пока не реализован: " + command.title + ".");
            } catch (Exception e) {
                printCommandError(e);
            }
        }
    }

    private boolean handleHelp(String inputLine) {
        if (inputLine.equalsIgnoreCase("help")) {
            printCatalog();
            return true;
        }
        if (!inputLine.toLowerCase(Locale.ROOT).startsWith("help ")) {
            return false;
        }

        String query = inputLine.substring("help ".length()).trim();
        CommandLocation location = findCommand(query);
        if (location == null) {
            output.println("Команда не найдена: " + query);
        } else {
            printCommandHelp(location);
        }
        return true;
    }

    private void printMainMenu() {
        output.println();
        output.println("=== Конный клуб ===");
        for (MenuSection section : sections) {
            output.println(section.number + ". " + section.title);
        }
        output.println("Введите номер раздела, help или exit.");
        output.print("> ");
        output.flush();
    }

    private void printSection(MenuSection section) {
        output.println();
        output.println("=== " + section.number + ". " + section.title + " ===");
        for (int i = 0; i < section.commands.size(); i++) {
            output.println((i + 1) + ". " + section.commands.get(i).title);
        }
        output.println("Введите номер команды, help, back или exit.");
        output.print("> ");
        output.flush();
    }

    private void printCatalog() {
        output.println();
        output.println("Команды оболочки:");
        for (CommandDefinition command : BUILT_IN_COMMANDS) {
            output.println(command.name + " — " + command.description);
        }
        output.println("Разделы приложения:");
        for (MenuSection section : sections) {
            output.println(section.number + ". " + section.title);
            for (int i = 0; i < section.commands.size(); i++) {
                CommandDefinition command = section.commands.get(i);
                output.println("  " + section.number + "." + (i + 1)
                        + " " + command.name + " — " + command.title);
            }
        }
    }

    private void printCommandHelp(CommandLocation location) {
        CommandDefinition command = location.command;
        output.println();
        output.println("Команда: " + command.name);
        if (location.section != null) {
            output.println("Номер: " + location.section.number + "." + (location.index + 1));
            output.println("Раздел: " + location.section.title);
        }
        output.println("Описание: " + command.description);
        output.println("Параметры: " + command.parameters);
        output.println("Пример: " + command.example);
    }

    private String readLine() {
        try {
            return input.readLine();
        } catch (IOException e) {
            output.println("Ошибка чтения ввода: " + messageOf(e));
            return null;
        }
    }

    private MenuSection findSection(String value) {
        int number;
        try {
            number = parseNumber(value);
        } catch (NumberFormatException e) {
            return null;
        }
        for (MenuSection section : sections) {
            if (section.number == number) {
                return section;
            }
        }
        return null;
    }

    private CommandLocation findCommand(String query) {
        for (CommandDefinition command : BUILT_IN_COMMANDS) {
            if (matches(command, query)) {
                return new CommandLocation(null, -1, command);
            }
        }
        for (MenuSection section : sections) {
            for (int i = 0; i < section.commands.size(); i++) {
                CommandDefinition command = section.commands.get(i);
                String number = section.number + "." + (i + 1);
                if (matches(command, query) || number.equalsIgnoreCase(query)) {
                    return new CommandLocation(section, i, command);
                }
            }
        }
        return null;
    }

    private boolean matches(CommandDefinition command, String query) {
        return command.id.equalsIgnoreCase(query)
                || command.name.equalsIgnoreCase(query)
                || command.title.equalsIgnoreCase(query);
    }

    private int parseNumber(String value) {
        return Integer.parseInt(value);
    }

    private void printCommandError(Exception exception) {
        output.println("Не удалось обработать ввод: " + messageOf(exception));
    }

    private String messageOf(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.trim().isEmpty()
                ? exception.getClass().getSimpleName()
                : message;
    }

    private static List<MenuSection> createCatalog() {
        List<MenuSection> catalog = new ArrayList<>();
        catalog.add(section(1, "Записаться на тренировку",
                command("book-individual", "book", "Индивидуальная запись",
                        "Записать клиента на тренировку.",
                        "ID записи, ID клиента, ID тренировки", "100, 12, 42"),
                command("book-group", "book-group", "Запись на групповую тренировку",
                        "Записать клиента на групповую тренировку.",
                        "ID записи, ID клиента, ID тренировки", "101, 12, 42"),
                command("instructor-availability", "instructor-available", "Проверить инструктора",
                        "Проверить доступность инструктора на интервал времени.",
                        "ID инструктора, начало и конец (yyyy-MM-ddTHH:mm)",
                        "7, 2026-06-15T10:00, 2026-06-15T11:00"),
                command("horse-availability", "horse-available", "Проверить лошадь",
                        "Проверить доступность лошади на интервал времени.",
                        "ID лошади, начало и конец (yyyy-MM-ddTHH:mm)",
                        "21, 2026-06-15T10:00, 2026-06-15T11:00")));
        catalog.add(section(2, "Просмотр тренировок",
                command("search-training", "search", "Найти тренировки",
                        "Найти тренировки по дате, инструктору, лошади, клиенту и занятости.",
                        "Дата; ID инструктора; ID лошади; ID клиента; доступность инструктора; "
                                + "доступность лошади. Enter пропускает фильтр.",
                        "2026-06-15; 7; 21; 12; available; -")));
        catalog.add(section(3, "Изменить запись",
                command("reschedule-booking", "reschedule", "Перенести тренировку",
                        "Перенести существующую запись на другую тренировку.",
                        "ID записи, ID новой тренировки", "100, 43"),
                command("cancel-booking", "cancel", "Отменить запись",
                        "Отменить запись; причина необязательна.",
                        "ID записи, причина (необязательно)", "100, Изменились планы")));
        catalog.add(section(4, "Оплата",
                command("pay-training", "pay-training", "Оплатить тренировку",
                        "Оплатить тренировку по записи и позиции прайса.",
                        "ID платежа, ID записи, ID позиции прайса, способ оплаты",
                        "200, 100, 501, cash"),
                command("buy-subscription", "buy-subscription", "Купить абонемент",
                        "Создать и оплатить абонемент.",
                        "ID платежа, ID абонемента, ID клиента, ID позиции прайса, "
                                + "начало, конец, число занятий, способ оплаты",
                        "201, 202, 12, 502, 2026-06-15, 2026-07-15, 8, online"),
                crudCommand("manage-price-list", "price-items", "Управлять прайсом",
                        "Позиции прайса нужны для оплаты тренировок и абонементов.")));
        catalog.add(section(5, "Дополнительные услуги",
                command("rent-horse", "rent-horse", "Арендовать лошадь",
                        "Оформить аренду лошади.",
                        "ID аренды, ID клиента, ID лошади, начало и конец (yyyy-MM-ddTHH:mm)",
                        "300, 12, 21, 2026-06-15T10:00, 2026-06-15T11:00"),
                command("rent-equipment", "rent-equipment", "Арендовать снаряжение",
                        "Оформить аренду снаряжения.",
                        "ID аренды, ID клиента, ID снаряжения, начало и конец (yyyy-MM-ddTHH:mm)",
                        "301, 12, 31, 2026-06-15T10:00, 2026-06-15T11:00"),
                command("register-competition", "register-competition", "Записаться на соревнование",
                        "Зарегистрировать клиента и, при необходимости, лошадь на соревнование.",
                        "ID регистрации, ID соревнования, ID клиента, ID лошади (необязательно), категория",
                        "400, 61, 12, 21, Dressage"),
                crudCommand("manage-competitions", "competitions", "Управлять соревнованиями",
                        "Сначала создайте соревнование, чтобы на него можно было зарегистрироваться.")));
        catalog.add(section(6, "Лошади и уход",
                crudCommand("manage-horses", "horses", "Лошади", "Создание и обслуживание карточек лошадей."),
                crudCommand("manage-feeding-plans", "feeding-plans", "Планы кормления",
                        "Планы кормления и расписание кормлений."),
                crudCommand("manage-health-records", "health-records", "Здоровье лошадей",
                        "Медицинские записи и события здоровья."),
                crudCommand("manage-equipment", "equipment", "Снаряжение", "Инвентарь конного клуба."),
                crudCommand("manage-stalls", "stalls", "Стойла", "Стойла и размещение лошадей.")));
        catalog.add(section(7, "Люди",
                crudCommand("manage-persons", "persons", "Люди",
                        "Базовые данные человека; создайте их перед клиентом или инструктором."),
                crudCommand("manage-clients", "clients", "Клиенты", "Клиенты конного клуба."),
                crudCommand("manage-instructors", "instructors", "Инструкторы", "Инструкторы клуба."),
                crudCommand("manage-insurance", "insurance", "Страховки", "Страховые полисы."),
                crudCommand("manage-employees", "employees", "Сотрудники", "Сотрудники клуба."),
                crudCommand("manage-employee-meals", "employee-meals", "Питание сотрудников",
                        "Учёт питания сотрудников."),
                crudCommand("manage-responsible-persons", "responsible-persons", "Ответственные лица",
                        "Ответственные лица для связанных сущностей.")));
        catalog.add(section(8, "Занятия",
                crudCommand("manage-training-sessions", "training-sessions", "Тренировки",
                        "Расписание и параметры тренировок."),
                crudCommand("manage-arenas", "arenas", "Манежи", "Манежи клуба."),
                crudCommand("manage-training-types", "training-types", "Виды тренировок",
                        "Виды и параметры тренировок."),
                crudCommand("manage-arena-schedules", "arena-schedules", "Расписание манежей",
                        "Интервалы доступности манежей."),
                crudCommand("manage-subscriptions", "subscriptions", "Абонементы",
                        "Создание и просмотр абонементов.")));
        catalog.add(section(9, "История изменений",
                command("history-all", "history-all", "Показать всю историю",
                        "Показать все сохранённые записи истории.",
                        "Параметры не требуются", "history-all"),
                command("history-by-entity", "history-by-entity", "История по сущности",
                        "Отфильтровать историю по имени сущности.",
                        "Имя сущности", "history-by-entity Horse"),
                command("history-by-operation", "history-by-operation", "История по операции",
                        "Отфильтровать историю по имени операции.",
                        "Имя операции, например readById или bookGroup",
                        "history-by-operation bookGroup")));
        return Collections.unmodifiableList(catalog);
    }

    private static MenuSection section(int number, String title, CommandDefinition... commands) {
        return new MenuSection(number, title, Arrays.asList(commands));
    }

    private static CommandDefinition crudCommand(String id, String name, String title, String description) {
        return command(id, name, title, description,
                "Операция CRUD; при создании/изменении — поля сущности, при чтении/удалении — ID",
                name + " → создать");
    }

    private static CommandDefinition command(
            String id,
            String name,
            String title,
            String description,
            String parameters,
            String example) {
        return new CommandDefinition(id, name, title, description, parameters, example);
    }

    private static final class MenuSection {
        private final int number;
        private final String title;
        private final List<CommandDefinition> commands;

        private MenuSection(int number, String title, List<CommandDefinition> commands) {
            this.number = number;
            this.title = title;
            this.commands = Collections.unmodifiableList(new ArrayList<>(commands));
        }
    }

    private static final class CommandDefinition {
        private final String id;
        private final String name;
        private final String title;
        private final String description;
        private final String parameters;
        private final String example;

        private CommandDefinition(
                String id,
                String name,
                String title,
                String description,
                String parameters,
                String example) {
            this.id = id;
            this.name = name;
            this.title = title;
            this.description = description;
            this.parameters = parameters;
            this.example = example;
        }
    }

    private static final class CommandLocation {
        private final MenuSection section;
        private final int index;
        private final CommandDefinition command;

        private CommandLocation(MenuSection section, int index, CommandDefinition command) {
            this.section = section;
            this.index = index;
            this.command = command;
        }
    }
}
