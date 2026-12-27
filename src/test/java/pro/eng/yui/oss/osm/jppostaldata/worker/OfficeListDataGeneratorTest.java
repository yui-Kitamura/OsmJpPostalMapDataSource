package pro.eng.yui.oss.osm.jppostaldata.worker;

import org.junit.jupiter.api.Test;
import pro.eng.yui.oss.osm.jppostaldata.worker.PrefectureDataJsonGenerator.Result;
import pro.eng.yui.oss.osm.lib.jppostalcore.types.OsmPoi;
import tools.jackson.databind.node.ArrayNode;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class OfficeListDataGeneratorTest {
    private final OfficeListDataGenerator generator = new OfficeListDataGenerator();

    @Test
    void normalizesOnlyIncomingOfficeKana() {
        ArrayNode offices = generator.mapper.createArrayNode();
        offices.addObject().put("is_in", "01").put("kana", "き そん");
        OsmPoi office = new OsmPoi(1, 0, 0, "node", Map.of("amenity", "post_office",
                "name", "田富 郵便局", "name:ja-Hira", "たとみ ゆうびんきょく"), 1);
        OsmPoi blank = new OsmPoi(2, 0, 0, "node", Map.of("amenity", "post_office",
                "name", "空白", "name:ja-Hira", " 　"), 1);
        Result result = new Result(19, "山梨県", "やまなしけん", null, Map.of("data", List.of(office, blank)));

        generator.updateOffices(offices, List.of(result));

        assertEquals("き そん", offices.get(0).get("kana").asString());
        assertEquals("たとみゆうびんきょく", offices.get(1).get("kana").asString());
        assertEquals("田富 郵便局", offices.get(1).get("name").asString());
        assertEquals("たとみ ゆうびんきょく", office.getTag("name:ja-Hira"));
        assertFalse(offices.get(2).has("kana"));
    }
}