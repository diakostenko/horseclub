package ru.sfedu.horseclub;

public final class Constants {

    private Constants() {
    }
    public static final String CONFIG_PROPERTIES_PATH = "ru.sfedu.horseclub.config.properties";
    public static final String CONFIG_YML_PATH = "ru.sfedu.horseclub.config.yml";
    public static final String CONFIG_XML_PATH = "ru.sfedu.horseclub.config.xml";

    public static final String DEFAULT_CONFIG_PROPERTIES_PATH = "src/main/resources/environment.properties";
    public static final String DEFAULT_CONFIG_YML_PATH = "src/main/resources/environment.yml";
    public static final String DEFAULT_CONFIG_XML_PATH = "src/main/resources/environment.xml";

    public static final String DB_HOME = "ru.sfedu.horseclub.dbhome";
    public static final String WORK_DIR = "ru.sfedu.horseclub.workdir";

    public static final String MONGO_URI = "horseclub.mongo.uri";
    public static final String MONGO_DB_NAME = "horseclub.mongo.db";
    public static final String MONGO_HISTORY_COLLECTION = "horseclub.mongo.history.collection";
    public static final String DEFAULT_ACTOR = "system";

    public static final String DB_PLATFORM = "ru.sfedu.horseclub.db.platform";
    public static final String DB_URL = "ru.sfedu.horseclub.db.url";
    public static final String DB_USER = "ru.sfedu.horseclub.db.user";
    public static final String DB_PASSWORD = "ru.sfedu.horseclub.db.password";
}