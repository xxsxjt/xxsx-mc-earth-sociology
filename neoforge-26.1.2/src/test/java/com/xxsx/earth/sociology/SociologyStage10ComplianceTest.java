package com.xxsx.earth.sociology;

import com.xxsx.earth.sociology.SociologyRecipeCatalog.CivicOrder;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.*;

class SociologyStage10ComplianceTest {
    private static final Path MAIN_JAVA = Path.of("src/main/java/com/xxsx/earth/sociology");
    private static final Path RES = Path.of("src/main/resources");

    @Test
    void section7_1_allThreeStationsHaveRealMenuScreenAnd256GuiAtlas() throws Exception {
        String blocksSrc = Files.readString(MAIN_JAVA.resolve("SociologyBlocks.java"));
        assertTrue(blocksSrc.contains("TownCharterBoardBlock extends Block implements EntityBlock"));
        assertTrue(blocksSrc.contains("GuildCounterBlock extends Block implements EntityBlock"));
        assertTrue(blocksSrc.contains("MarketStallBlock extends Block implements EntityBlock"));
        assertTrue(blocksSrc.contains("sp.openMenu("));

        String menuSrc = Files.readString(MAIN_JAVA.resolve("SociologyStationMenu.java"));
        String screenSrc = Files.readString(MAIN_JAVA.resolve("client/SociologyStationScreen.java"));
        assertTrue(menuSrc.contains("@IPNPlayerSideOnly"));
        assertTrue(screenSrc.contains("@IPNPlayerSideOnly"));
        assertFalse(Files.exists(Path.of("src/main/java/org/anti_ad")));

        Path guiPng = RES.resolve("assets/earth_sociology/textures/gui/sociology_station_gui.png");
        assertTrue(Files.exists(guiPng));
        BufferedImage img = ImageIO.read(guiPng.toFile());
        assertNotNull(img);
        assertEquals(256, img.getWidth());
        assertEquals(256, img.getHeight());
    }

    @Test
    void section7_2_zeroCraftingOverlapZeroMaterialShortcutsAndZeroSoftlock() throws Exception {
        Set<String> facilityOutputs = SociologyRecipeCatalog.allModOutputItemIds();
        assertEquals(2, facilityOutputs.size(), "guild_contract and diplomatic_token must be facility-exclusive");

        Path recipeDir = RES.resolve("data/earth_sociology/recipe");
        Pattern typePat = Pattern.compile("\"type\"\\s*:\\s*\"([^\"]+)\"");
        Pattern resultIdPat = Pattern.compile("\"result\"\\s*:\\s*\\{[^}]*\"id\"\\s*:\\s*\"([^\"]+)\"");

        Set<String> craftingTableOutputs = new HashSet<>();
        try (var stream = Files.list(recipeDir)) {
            for (Path recipeFile : stream.filter(p -> p.toString().endsWith(".json")).toList()) {
                String json = Files.readString(recipeFile);
                String name = recipeFile.getFileName().toString();
                assertFalse(json.contains("minecraft:redstone"), "Forbidden redstone in " + name);
                assertFalse(json.contains("minecraft:glowstone"), "Forbidden glowstone in " + name);
                assertFalse(json.contains("minecraft:blaze_"), "Forbidden blaze in " + name);

                Matcher tm = typePat.matcher(json);
                if (tm.find() && tm.group(1).contains("crafting_")) {
                    Matcher rm = resultIdPat.matcher(json);
                    assertTrue(rm.find());
                    craftingTableOutputs.add(rm.group(1));
                }
            }
        }

        for (String out : facilityOutputs) {
            assertFalse(craftingTableOutputs.contains(out), "§7.2 VIOLATION: " + out + " craftable on 3x3 table!");
        }
        assertTrue(craftingTableOutputs.contains("earth_sociology:town_charter_board"));
        assertTrue(craftingTableOutputs.contains("earth_sociology:guild_counter"));
        assertTrue(craftingTableOutputs.contains("earth_sociology:market_stall"));
        assertTrue(craftingTableOutputs.contains("earth_sociology:charter_seal"));
        assertTrue(craftingTableOutputs.contains("earth_sociology:civic_ledger"));
    }

    @Test
    void section7_3_threeSyncCodeJeiLoreAndNoDuplicateLangNames() throws Exception {
        String jeiPlugin = Files.readString(MAIN_JAVA.resolve("integration/jei/SociologyJeiPlugin.java"));
        assertTrue(jeiPlugin.contains("@JeiPlugin"));
        assertTrue(jeiPlugin.contains("SociologyRecipeCatalog.ordersFor(kind)"));
        for (StationKind kind : StationKind.values()) {
            assertFalse(SociologyRecipeCatalog.ordersFor(kind).isEmpty());
        }

        String zhCn = Files.readString(RES.resolve("assets/earth_sociology/lang/zh_cn.json"));
        String enUs = Files.readString(RES.resolve("assets/earth_sociology/lang/en_us.json"));
        Map<String, String> loreByOutput = SociologyRecipeCatalog.loreNodeByOutput();
        assertEquals(SociologyRecipeCatalog.allModOutputItemIds(), loreByOutput.keySet());

        for (var entry : loreByOutput.entrySet()) {
            String shortId = entry.getKey().substring(entry.getKey().indexOf(":") + 1);
            String nodeShort = entry.getValue().substring(entry.getValue().indexOf(":") + 1);
            Path nodeJson = RES.resolve("data/earth_sociology/earth_lore/knowledge_node/" + nodeShort + ".json");
            assertTrue(Files.exists(nodeJson), "Missing lore node: " + nodeJson);
            assertTrue(zhCn.contains("\"lore.earth_sociology." + nodeShort + "\""));
            assertTrue(enUs.contains("\"lore.earth_sociology." + nodeShort + "\""));
            assertTrue(zhCn.contains(shortId));
            assertTrue(enUs.contains(shortId));
        }

        for (CivicOrder order : SociologyRecipeCatalog.all()) {
            assertTrue(zhCn.contains("\"" + order.noteKey() + "\""));
            assertTrue(enUs.contains("\"" + order.noteKey() + "\""));
        }

        assertNoDuplicateDisplayNames(zhCn, "zh_cn.json");
        assertNoDuplicateDisplayNames(enUs, "en_us.json");
        assertEquals("0.6.0", EarthSociology.VERSION);
        assertTrue(Files.readString(RES.resolve("META-INF/neoforge.mods.toml")).contains("version = \"0.6.0\""));
    }

    private static void assertNoDuplicateDisplayNames(String langJson, String filename) {
        Pattern entryPat = Pattern.compile("\"((?:item|block)\\.earth_sociology\\.[^\"]+)\"\\s*:\\s*\"([^\"]+)\"");
        Matcher m = entryPat.matcher(langJson);
        Map<String, String> seen = new HashMap<>();
        while (m.find()) {
            String prev = seen.putIfAbsent(m.group(2), m.group(1));
            assertNull(prev, "[LANG-DUP-NAME] Duplicate [" + m.group(2) + "] in " + filename);
        }
    }

    @Test
    void allBlockModelsAreSculpted3D() throws Exception {
        Path modelDir = RES.resolve("assets/earth_sociology/models/block");
        try (var stream = Files.list(modelDir)) {
            var files = stream.filter(p -> p.toString().endsWith(".json")).toList();
            assertFalse(files.isEmpty());
            for (Path f : files) {
                String json = Files.readString(f);
                assertFalse(json.contains("minecraft:block/cube_all"), "Flat cube_all forbidden: " + f.getFileName());
                assertTrue(json.contains("\"elements\""), "Block model must define 3D elements: " + f.getFileName());
            }
        }
    }
}
