package org.pingg.uncrafter_2.platform;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

import java.util.function.Supplier;

/** Registers game objects in the way the current mod loader expects. */
public interface Registrar {
    <R, T extends R> Supplier<T> register(ResourceKey<Registry<R>> registry, String name, Supplier<T> factory);
}
