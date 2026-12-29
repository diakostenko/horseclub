package ru.sfedu.horseclub.api.lessons;

import java.time.LocalDate;

/**
 * Параметры фильтрации тренировок. Значение null отключает фильтр.
 */
public class TrainingSessionSearchCriteria {
    private LocalDate date;
    private Long instructorId;
    private Long horseId;
    private Long clientId;
    private Boolean instructorAvailable;
    private Boolean horseAvailable;

    /**
     * Возвращает значение фильтра: дата тренировки.
     *
     * @return дата тренировки или null
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * Задаёт фильтр: дата тренировки.
     *
     * @param date дата тренировки или null
     */
    public void setDate(LocalDate date) {
        this.date = date;
    }

    /**
     * Возвращает значение фильтра: идентификатор инструктора.
     *
     * @return идентификатор инструктора или null
     */
    public Long getInstructorId() {
        return instructorId;
    }

    /**
     * Задаёт фильтр: идентификатор инструктора.
     *
     * @param instructorId идентификатор инструктора или null
     */
    public void setInstructorId(Long instructorId) {
        this.instructorId = instructorId;
    }

    /**
     * Возвращает значение фильтра: идентификатор лошади.
     *
     * @return идентификатор лошади или null
     */
    public Long getHorseId() {
        return horseId;
    }

    /**
     * Задаёт фильтр: идентификатор лошади.
     *
     * @param horseId идентификатор лошади или null
     */
    public void setHorseId(Long horseId) {
        this.horseId = horseId;
    }

    /**
     * Возвращает значение фильтра: идентификатор клиента.
     *
     * @return идентификатор клиента или null
     */
    public Long getClientId() {
        return clientId;
    }

    /**
     * Задаёт фильтр: идентификатор клиента.
     *
     * @param clientId идентификатор клиента или null
     */
    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    /**
     * Возвращает значение фильтра: признак свободного инструктора.
     *
     * @return признак свободного инструктора или null
     */
    public Boolean getInstructorAvailable() {
        return instructorAvailable;
    }

    /**
     * Задаёт фильтр: признак свободного инструктора.
     *
     * @param instructorAvailable признак свободного инструктора или null
     */
    public void setInstructorAvailable(Boolean instructorAvailable) {
        this.instructorAvailable = instructorAvailable;
    }

    /**
     * Возвращает значение фильтра: признак свободных лошадей.
     *
     * @return признак свободных лошадей или null
     */
    public Boolean getHorseAvailable() {
        return horseAvailable;
    }

    /**
     * Задаёт фильтр: признак свободных лошадей.
     *
     * @param horseAvailable признак свободных лошадей или null
     */
    public void setHorseAvailable(Boolean horseAvailable) {
        this.horseAvailable = horseAvailable;
    }
}
