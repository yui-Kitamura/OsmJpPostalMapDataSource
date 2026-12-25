package pro.eng.yui.oss.osm.jppostaldata;

import pro.eng.yui.oss.osm.jppostaldata.worker.BoundaryDataGenerator;
import pro.eng.yui.oss.osm.jppostaldata.worker.CityAndSuburbDataGenerator;
import pro.eng.yui.oss.osm.jppostaldata.worker.HolidayDataGenerator;
import pro.eng.yui.oss.osm.jppostaldata.worker.OfficeListDataGenerator;
import pro.eng.yui.oss.osm.jppostaldata.worker.PostalDataGenerator;

import java.io.IOException;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class Main {
    
    public static final ZoneId JST = ZoneId.of("Asia/Tokyo");
    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("y/MM/dd'T'HH:mm:ss");

    public static void main(String[] args) throws IOException {
        if (args.length == 1 && "--normalize-office-kana".equals(args[0])) {
            new OfficeListDataGenerator().normalizeExistingKana(Path.of("pages", "data", "officeList.json"));
            return;
        }
        System.out.println("定期実行開始: " + FORMATTER.format(ZonedDateTime.now(JST)));

        boolean runBoundary = false;
        boolean runCity = false;
        boolean holidaysOnly = false;
        String targetPrefecture = null;

        for (String arg : args) {
            if (arg == null || arg.isBlank()) {
                continue;
            }
            if ("--boundary".equals(arg)) {
                runBoundary = true;
            } else if ("--city".equals(arg)) {
                runCity = true;
            } else if ("--holidays-only".equals(arg)) {
                holidaysOnly = true;
            } else {
                if (targetPrefecture != null) {
                    throw new IllegalArgumentException("引数には都道府県コードまたは都道府県名を1つだけ指定してください");
                }
                targetPrefecture = arg.trim();
            }
        }

        if (holidaysOnly) {
            new HolidayDataGenerator().generate();
            new PostalDataGenerator().copyStaticResources(Path.of("pages"));
            System.out.println("定期実行終了: " + FORMATTER.format(ZonedDateTime.now(JST)));
            return;
        }

        try {
            new HolidayDataGenerator().generate();
        } catch (IOException e) {
            System.err.println("holidays.jsonの生成に失敗しました: " + e.getMessage());
        }

        if (runBoundary) {
            try {
                new BoundaryDataGenerator().generate();
            } catch (IOException e) {
                System.err.println("boundary.jsonの生成に失敗しました");
                e.printStackTrace();
            }
        }

        if (runCity) {
            try {
                new CityAndSuburbDataGenerator().generate(targetPrefecture);
            } catch (IOException e) {
                System.err.println("cityAndSuburb.jsonの生成に失敗しました");
                e.printStackTrace();
            }
        }

        try {
            new PostalDataGenerator().generate(targetPrefecture);
        } catch (IOException e) {
            System.err.println("ファイルの生成に失敗しました");
            e.printStackTrace();
        }

        System.out.println("定期実行終了: " + FORMATTER.format(ZonedDateTime.now(JST)));
        
    }
}
