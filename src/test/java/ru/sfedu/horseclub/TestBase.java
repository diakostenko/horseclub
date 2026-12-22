package ru.sfedu.horseclub;

import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.horses.HorseFeedingPlan;
import ru.sfedu.horseclub.model.horses.HorseSex;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public class TestBase {
    protected TestBean createTestBean() {
        return new TestBean("horse", 67);
    }

    protected Horse createHorse(Long id, String name) {
        HorseFeedingPlan plan = new HorseFeedingPlan();
        plan.setId(1L);
        plan.setFeedingTimes(List.of(LocalTime.of(8, 0), LocalTime.of(19, 30)));
        plan.setIngredientAmountsGrams(Map.of("овес плющеный", 1500.0));
        plan.setNotes("сено, \"вволю\"\nвода <всегда>");

        Horse horse = new Horse();
        horse.setId(id);
        horse.setRegisteredName(name);
        horse.setBirthDate(LocalDate.of(2018, 5, 12));
        horse.setSex(HorseSex.MARE);
        horse.setHeightAtWithersCm(165.5);
        horse.setFeedingPlans(List.of(plan));
        return horse;
    }
}