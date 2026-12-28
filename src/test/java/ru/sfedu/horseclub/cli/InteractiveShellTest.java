package ru.sfedu.horseclub.cli;

import org.junit.Test;

import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class InteractiveShellTest {
    @Test
    public void helpThenExitShowsGroupedCatalogAndReturns() {
        String output = run("help\nexit\n");

        assertTrue(output.contains("=== Конный клуб ==="));
        assertTrue(output.contains("9. История изменений"));
        assertTrue(output.contains("book — Индивидуальная запись"));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void helpByCommandNameAndNumberShowsCommandDetails() {
        String output = run("help book\nhelp 1.1\nexit\n");

        assertTrue(output.contains("Команда: book"));
        assertTrue(output.contains("Номер: 1.1"));
        assertTrue(output.contains("Параметры: ID записи, ID клиента, ID тренировки"));
        assertTrue(output.contains("Пример: 100, 12, 42"));
    }

    @Test
    public void unknownHelpTargetReportsErrorAndContinues() {
        String output = run("help missing-command\nexit\n");

        assertTrue(output.contains("Команда не найдена: missing-command"));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void unimplementedMenuEntryReturnsToMenu() {
        String output = run("1\n1\nback\nexit\n");

        assertTrue(output.contains("Пункт пока не реализован: Индивидуальная запись."));
        assertFalse(output.contains("Вы уже находитесь в главном меню."));
        assertTrue(output.indexOf("=== Конный клуб ===") != output.lastIndexOf("=== Конный клуб ==="));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void eofExitsFromMenu() {
        String output = run("");

        assertTrue(output.contains("=== Конный клуб ==="));
        assertFalse(output.contains("До свидания!"));
    }

    @Test
    public void invalidSectionDoesNotTerminateShell() {
        String output = run("unknown\nexit\n");

        assertTrue(output.contains("Неизвестный раздел."));
        assertTrue(output.contains("До свидания!"));
    }

    @Test
    public void invalidCommandInSectionDoesNotTerminateShell() {
        String output = run("1\nunknown\nback\nexit\n");

        assertTrue(output.contains("Неизвестная команда в разделе."));
        assertTrue(output.indexOf("=== 1. Записаться на тренировку ===")
                != output.lastIndexOf("=== 1. Записаться на тренировку ==="));
        assertTrue(output.contains("До свидания!"));
    }

    private String run(String script) {
        StringWriter captured = new StringWriter();
        InteractiveShell shell = new InteractiveShell(new StringReader(script), new PrintWriter(captured));
        shell.run();
        return captured.toString();
    }
}
