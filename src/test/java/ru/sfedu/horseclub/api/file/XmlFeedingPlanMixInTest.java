package ru.sfedu.horseclub.api.file;

import org.junit.Test;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;

public class XmlFeedingPlanMixInTest {
    @Test
    public void testToXml() {
        XmlCrudRepository.XmlFeedingPlanMixIn.Ingredients result =
                new XmlCrudRepository.XmlFeedingPlanMixIn.ToXml().convert(Map.of("овес", 1.5));
        assertEquals("овес", result.ingredient.get(0).name);
    }

    @Test(expected = NullPointerException.class)
    public void testToXmlNull() {
        new XmlCrudRepository.XmlFeedingPlanMixIn.ToXml().convert((Map<String, Double>) null);
    }

    @Test
    public void testFromXml() {
        XmlCrudRepository.XmlFeedingPlanMixIn.Ingredient ingredient = new XmlCrudRepository.XmlFeedingPlanMixIn.Ingredient();
        ingredient.name = "овес";
        ingredient.grams = 1.5;
        XmlCrudRepository.XmlFeedingPlanMixIn.Ingredients source = new XmlCrudRepository.XmlFeedingPlanMixIn.Ingredients();
        source.ingredient = List.of(ingredient);
        assertEquals(Map.of("овес", 1.5), new XmlCrudRepository.XmlFeedingPlanMixIn.FromXml().convert(source));
    }

    @Test(expected = NullPointerException.class)
    public void testFromXmlNull() {
        new XmlCrudRepository.XmlFeedingPlanMixIn.FromXml().convert((XmlCrudRepository.XmlFeedingPlanMixIn.Ingredients) null);
    }
}