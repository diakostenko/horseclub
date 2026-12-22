package ru.sfedu.horseclub.api.jdbc;

import ru.sfedu.horseclub.exception.RepositoryException;

import java.util.Arrays;

public enum DbPlatform {
    HSQLDB("jdbc:hsqldb:"),
    MYSQL("jdbc:mysql:");

    private final String urlPrefix;

    DbPlatform(String urlPrefix) { this.urlPrefix = urlPrefix; }

    public static DbPlatform fromString(String value) {
        return Arrays.stream(values())
                .filter(p -> p.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new RepositoryException("Unsupported DB platform: " + value));
    }

    public void validateUrl(String url) {
        if (url == null || !url.startsWith(urlPrefix)) {
            throw new RepositoryException("URL '" + url + "' does not match platform " + name());
        }
    }
}