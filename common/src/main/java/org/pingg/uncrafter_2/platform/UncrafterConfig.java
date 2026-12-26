package org.pingg.uncrafter_2.platform;

import java.util.List;

/** Config values, read from the config system of the current mod loader. */
public interface UncrafterConfig {
    int xpLevels();

    int lossPercent();

    boolean allowDamagedItems();

    boolean allowMaterialChoice();

    List<? extends String> blacklist();
}
