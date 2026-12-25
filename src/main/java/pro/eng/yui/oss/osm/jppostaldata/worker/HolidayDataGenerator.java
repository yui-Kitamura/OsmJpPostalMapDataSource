package pro.eng.yui.oss.osm.jppostaldata.worker;

import pro.eng.yui.oss.osm.jppostaldata.Main;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

public class HolidayDataGenerator extends AbstDataGenerator {

    private static final String HOLIDAY_CSV_URL = "https://www8.cao.go.jp/chosei/shukujitsu/syukujitsu.csv";
    private static final Charset CSV_CHARSET = Charset.forName("Shift_JIS");

    public void generate() throws IOException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(HOLIDAY_CSV_URL))
                .timeout(Duration.ofSeconds(60))
                .GET()
                .build();
        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(CSV_CHARSET));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("祝日CSVの取得が中断されました", e);
        }
        if (response.statusCode() != 200) {
            throw new IOException("祝日CSVの取得に失敗しました: HTTP " + response.statusCode());
        }

        writeCalendar(Path.of("pages", "master", "holidays.json"), response.body(),
                LocalDate.now(Main.JST).getYear());
    }

    void writeCalendar(Path output, String csv, int currentYear) throws IOException {
        Map<LocalDate, String> holidays = parseCalendar(csv, currentYear);
        ObjectNode calendar = mapper.createObjectNode();
        holidays.forEach((date, name) -> calendar.put(date.toString(), name));
        String json = simplifiedWriter.writeValueAsString(calendar);

        Path parent = output.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temp = Files.createTempFile(parent, "holidays", ".json.tmp");
        try {
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            try {
                Files.move(temp, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, output, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
        System.out.println("holidays.jsonを更新しました: " + output.toAbsolutePath());
    }

    private static Map<LocalDate, String> parseCalendar(String csv, int currentYear) throws IOException {
        Map<LocalDate, String> holidays = new TreeMap<>();
        String[] lines = csv.split("\\R");
        for (String line : lines) {
            String[] columns = line.split(",", 3);
            if (columns.length < 2) continue;

            String dateText = unquote(columns[0]).replace("\uFEFF", "");
            String name = unquote(columns[1]);
            try {
                String[] parts = dateText.split("/", -1);
                if (parts.length != 3 || name.isBlank()) continue;
                LocalDate date = LocalDate.of(
                        Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                if (date.getYear() >= currentYear) {
                    holidays.putIfAbsent(date, name);
                }
            } catch (NumberFormatException | java.time.DateTimeException ignored) {
            }
        }
        if (holidays.isEmpty()) {
            throw new IOException("祝日CSVに有効な当年以降のデータがありません");
        }
        return holidays;
    }

    private static String unquote(String value) {
        String trimmed = value.trim();
        if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed.substring(1, trimmed.length() - 1).replace("\"\"", "\"");
        }
        return trimmed;
    }
}