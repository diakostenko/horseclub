package ru.sfedu.horseclub.utils;

import java.io.Console;
import java.nio.charset.Charset;

public final class ConsoleEncoding {
    private ConsoleEncoding() {
    }

    public static Charset output() {
        return detect("horseclub.console.encoding", "stdout.encoding", "sun.stdout.encoding");
    }

    public static Charset input() {
        return detect("horseclub.console.encoding", "stdin.encoding", "sun.stdin.encoding",
                "stdout.encoding", "sun.stdout.encoding");
    }

    private static Charset detect(String... properties) {
        for (String property : properties) {
            String name = System.getProperty(property);
            if (name != null && Charset.isSupported(name)) {
                return Charset.forName(name);
            }
        }
        Console console = System.console();
        if (console != null) {
            try {
                return (Charset) Console.class.getMethod("charset").invoke(console);
            } catch (ReflectiveOperationException ignored) {  
            }
        }
        return Charset.defaultCharset();
    }
}