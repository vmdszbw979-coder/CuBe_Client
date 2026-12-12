package dev.cube.client;

import dev.cube.client.cosmetics.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class CatalogTests {
    static int ok, bad;
    static void check(String n, boolean c) { if (c) { ok++; System.out.println("PASS " + n); } else { bad++; System.out.println("FAIL " + n); } }

    static ModelLoader.Result load(String json) { return ModelLoader.load(new StringReader(json)); }
    static String one(String extra) {
        return "{\"models\":[{\"id\":\"t\",\"name\":\"T\",\"category\":\"hats\",\"rarity\":\"rare\",\"attach\":\"head\",\"parts\":[{\"t\":\"box\",\"at\":[0,0,0],\"size\":[1,1,1],\"color\":\"#FFFFFF\"" + extra + "}]}]}";
    }

    public static void main(String[] a) throws Exception {
        // the real generated file
        ModelLoader.Result real = ModelLoader.load(Files.newInputStream(Path.of("src/main/resources/assets/cubeclient/cosmetics/models.json")));
        check("real: nothing rejected " + real.rejected, real.rejected.isEmpty());
        check("real: at least 40 models", real.models.size() >= 40);
        CosmeticCatalog cat = new CosmeticCatalog(real.models);
        for (ShopGroup g : ShopGroup.values()) check("real: group " + g + " has >= 5", cat.count(g) >= 5);
        check("real: mythic exists", real.models.stream().anyMatch(m -> m.rarityEnum() == Rarity.MYTHIC));
        check("real: every rarity used", Arrays.stream(Rarity.values()).allMatch(r -> real.models.stream().anyMatch(m -> m.rarityEnum() == r)));
        check("real: void dragon wings found", cat.get("void_dragon_wings").isPresent());
        check("real: pets all have a style", real.models.stream().filter(m -> "pets".equals(m.category)).allMatch(m -> m.pet != null));
        check("real: wings are mirrored (even parts)", cat.get("void_dragon_wings").get().parts.size() % 2 == 0);

        // sorting / search / paging
        List<CosmeticModel> s = cat.query(null, "", CosmeticCatalog.Sort.RARITY_DESC);
        check("sort: mythic first", s.get(0).rarityEnum() == Rarity.MYTHIC);
        check("sort: common last", s.get(s.size() - 1).rarityEnum() == Rarity.COMMON);
        check("search: 'wing' hits wings", cat.query(null, "WING", null).stream().allMatch(m -> m.name.toLowerCase().contains("wing") || m.category.contains("wing") || m.rarity.contains("wing")) && !cat.query(null, "wing", null).isEmpty());
        check("filter: pets only", cat.query(ShopGroup.PETS, "", null).stream().allMatch(m -> m.group() == ShopGroup.PETS));
        check("page: size and bounds", CosmeticCatalog.page(s, 0, 8).size() == 8 && CosmeticCatalog.page(s, 999, 8).isEmpty() && CosmeticCatalog.page(s, -1, 8).size() == 8);
        check("pageCount", CosmeticCatalog.pageCount(49, 8) == 7 && CosmeticCatalog.pageCount(0, 8) == 0);

        // validation
        check("valid minimal", load(one("")).models.size() == 1);
        check("reject bad colour", load(one("").replace("#FFFFFF", "red")).models.isEmpty());
        check("reject NaN-like huge coord", load(one("").replace("[0,0,0]", "[999,0,0]")).models.isEmpty());
        check("reject unknown attach", load(one("").replace("head", "pocket")).models.isEmpty());
        check("reject unknown rarity", load(one("").replace("rare", "godlike")).models.isEmpty());
        check("reject bad id", load(one("").replace("\"t\"", "\"../x\"")).models.isEmpty());
        check("reject garbage file", !load("not json").rejected.isEmpty());
        check("reject no models", !load("{}").rejected.isEmpty());
        check("reject plane w/ unknown pixel", load("{\"models\":[{\"id\":\"p\",\"name\":\"P\",\"category\":\"wings\",\"rarity\":\"rare\",\"attach\":\"back\",\"parts\":[{\"t\":\"plane\",\"at\":[0,0,0],\"size\":[2,2,1],\"rows\":[\"ab\",\"zz\"],\"pal\":{\"a\":\"#FFFFFF\",\"b\":\"#000000\"}}]}]}").models.isEmpty());
        check("reject ragged plane", load("{\"models\":[{\"id\":\"p\",\"name\":\"P\",\"category\":\"wings\",\"rarity\":\"rare\",\"attach\":\"back\",\"parts\":[{\"t\":\"plane\",\"at\":[0,0,0],\"size\":[2,2,1],\"rows\":[\"ab\",\"a\"],\"pal\":{\"a\":\"#FFFFFF\",\"b\":\"#000000\"}}]}]}").models.isEmpty());
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 97; i++) many.append(i == 0 ? "" : ",").append("{\"t\":\"box\",\"at\":[0,0,0],\"size\":[1,1,1],\"color\":\"#FFFFFF\"}");
        check("reject too many parts", load("{\"models\":[{\"id\":\"m\",\"name\":\"M\",\"category\":\"hats\",\"rarity\":\"rare\",\"attach\":\"head\",\"parts\":[" + many + "]}]}").models.isEmpty());
        String dup = one("").replace("{\"models\":[", "{\"models\":[" + one("").substring(11, one("").length() - 2) + ",");
        check("reject duplicate id keeps first", load(dup).models.size() == 1 && load(dup).rejected.size() == 1);
        check("pet needs style", load("{\"models\":[{\"id\":\"q\",\"name\":\"Q\",\"category\":\"pets\",\"rarity\":\"rare\",\"attach\":\"pet\",\"parts\":[{\"t\":\"box\",\"at\":[0,0,0],\"size\":[1,1,1],\"color\":\"#FFFFFF\"}]}]}").models.isEmpty());
        check("emitter particle cap", load("{\"models\":[{\"id\":\"e\",\"name\":\"E\",\"category\":\"auras_shoes\",\"rarity\":\"rare\",\"attach\":\"world\",\"parts\":[],\"emitter\":{\"type\":\"rise\",\"color\":[\"#FFFFFF\"],\"count\":500,\"at\":[0,0,0],\"radius\":1,\"height\":1}}]}").models.isEmpty());
        dev.cube.client.gui.MenuKey.reset();
        check("menu key default is Z", dev.cube.client.gui.MenuKey.get() == 90 && dev.cube.client.gui.MenuKey.matches(90));
        check("menu key can be rebound", dev.cube.client.gui.MenuKey.set(344) && dev.cube.client.gui.MenuKey.get() == 344);
        check("menu key refuses ESC and unbound", !dev.cube.client.gui.MenuKey.set(256) && !dev.cube.client.gui.MenuKey.set(-1) && dev.cube.client.gui.MenuKey.get() == 344);
        dev.cube.client.gui.MenuKey.reset();
        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}
