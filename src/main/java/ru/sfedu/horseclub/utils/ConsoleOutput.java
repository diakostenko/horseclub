package ru.sfedu.horseclub.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.PrintWriter;
import java.io.Writer;

/**
 * Вывод сообщений пользователю через консольный логгер {@code horseclub.ui}.
 */
public final class ConsoleOutput {
    private static final Logger UI = LogManager.getLogger("horseclub.ui");

    private ConsoleOutput() {
    }

    /**
     * Создаёт писатель, передающий текст в консольный логгер без изменений.
     *
     * @return писатель с автоматическим сбросом буфера
     */
    public static PrintWriter writer() {
        return new PrintWriter(new Writer() {
            @Override
            public void write(char[] buffer, int offset, int length) {
                UI.info("{}", new String(buffer, offset, length));
            }

            @Override
            public void flush() {
                // Консольный appender сбрасывает буфер после каждой записи
            }

            @Override
            public void close() {
                // Стандартный вывод остаётся открытым
            }
        }, true);
    }
}
