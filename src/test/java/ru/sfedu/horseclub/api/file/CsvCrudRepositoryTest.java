package ru.sfedu.horseclub.api.file;

import org.junit.Test;
import ru.sfedu.horseclub.exception.RepositoryException;
import ru.sfedu.horseclub.model.horses.Horse;
import ru.sfedu.horseclub.model.services.PriceItem;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import static org.junit.Assert.assertEquals;

public class CsvCrudRepositoryTest extends FileCrudRepositoryTest {
    @Override
    protected FileCrudRepository<Horse> createRepository(Path directory) {
        return new CsvCrudRepository<>(directory, Horse.class);
    }

    @Test
    public void testMoneyKeepsScale() {
        PriceItem item = new PriceItem();
        item.setId(1L);
        item.setUnitPrice(new BigDecimal("100.00"));
        CsvCrudRepository<PriceItem> prices = new CsvCrudRepository<>(directory, PriceItem.class);
        prices.create(item);
        assertEquals(new BigDecimal("100.00"), prices.readById(1L).orElseThrow().getUnitPrice());
    }

    @Test(expected = RepositoryException.class)
    public void testRowWithWrongColumnCount() throws IOException {
        CsvCrudRepository<Horse> horses = new CsvCrudRepository<>(directory, Horse.class);
        Files.writeString(horses.file, "\"1\",\"2\"\n", StandardOpenOption.APPEND);
        horses.readAll();
    }
}