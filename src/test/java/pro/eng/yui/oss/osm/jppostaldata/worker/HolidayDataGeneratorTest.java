package pro.eng.yui.oss.osm.jppostaldata.worker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class HolidayDataGeneratorTest {

    @TempDir
    Path tempDir;

    private final HolidayDataGenerator generator = new HolidayDataGenerator();

    @Test
    void writesCurrentAndFutureHolidaysAsJson() throws IOException {
        String csv = "国民の祝日・休日月日,国民の祝日・休日名称\n"
                + "2026/1/1,元日\n"
                + "2027/1/1,元日\n"
                + "2027/1/11,成人の日\n";
        Path output = tempDir.resolve("master/holidays.json");

        generator.writeCalendar(output, csv, 2027);

        var calendar = new ObjectMapper().readTree(output.toFile());
        assertEquals(2, calendar.size());
        assertEquals("元日", calendar.path("2027-01-01").asString());
        assertEquals("成人の日", calendar.path("2027-01-11").asString());
    }

    @Test
    void doesNotOverwriteExistingCalendarWhenCsvHasNoUsableDates() throws IOException {
        Path output = tempDir.resolve("master/holidays.json");
        Files.createDirectories(output.getParent());
        Files.writeString(output, "{\"2027-01-01\":\"元日\"}");

        assertThrows(IOException.class, () -> generator.writeCalendar(output,
                "日付,祝日\n2027/02/30,不正\n", 2027));

        assertEquals("{\"2027-01-01\":\"元日\"}", Files.readString(output));
    }
}