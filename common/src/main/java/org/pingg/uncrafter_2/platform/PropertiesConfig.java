package org.pingg.uncrafter_2.platform;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/** Plain config file for loaders without a config system of their own. Read once at startup. */
public final class PropertiesConfig implements UncrafterConfig {
    private static final String HEADER = """
            Uncrafter 2
            uncrafterXpLevels: experience levels one uncraft costs, 0-100. 0 = free.
            ingredientLossPercent: chance in percent that a taken ingredient is lost, 0-100.
            allowDamagedItems: allow uncrafting damaged tools and armor (true/false).
            allowMaterialChoice: let players choose the material when a recipe accepts several items (true/false).
            blacklist: item ids that can never be uncrafted, separated by commas, e.g. minecraft:tnt,minecraft:beacon""";

    private final int xpLevels;
    private final int lossPercent;
    private final boolean allowDamagedItems;
    private final boolean allowMaterialChoice;
    private final List<String> blacklist;

    public PropertiesConfig(Path file) {
        Properties values = new Properties();
        values.setProperty("uncrafterXpLevels", "0");
        values.setProperty("ingredientLossPercent", "0");
        values.setProperty("allowDamagedItems", "true");
        values.setProperty("allowMaterialChoice", "true");
        values.setProperty("blacklist", "");

        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                values.load(reader);
            } catch (IOException ignored) {
            }
        }

        xpLevels = clamp(values.getProperty("uncrafterXpLevels"));
        lossPercent = clamp(values.getProperty("ingredientLossPercent"));
        allowDamagedItems = Boolean.parseBoolean(values.getProperty("allowDamagedItems").trim());
        allowMaterialChoice = Boolean.parseBoolean(values.getProperty("allowMaterialChoice").trim());
        blacklist = Arrays.stream(values.getProperty("blacklist").split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();

        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                values.store(writer, HEADER);
            }
        } catch (IOException ignored) {
        }
    }

    private static int clamp(String value) {
        try {
            return Math.max(0, Math.min(100, Integer.parseInt(value.trim())));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public int xpLevels() {
        return xpLevels;
    }

    @Override
    public int lossPercent() {
        return lossPercent;
    }

    @Override
    public boolean allowDamagedItems() {
        return allowDamagedItems;
    }

    @Override
    public boolean allowMaterialChoice() {
        return allowMaterialChoice;
    }

    @Override
    public List<? extends String> blacklist() {
        return blacklist;
    }
}
