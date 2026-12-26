package org.pingg.uncrafter_2.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import org.pingg.uncrafter_2.ModContent;
import org.pingg.uncrafter_2.platform.Registrar;

import java.util.function.Supplier;

/** Fabric registers objects right away, so the supplier just returns the registered value. */
final class FabricRegistrar implements Registrar {
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <R, T extends R> Supplier<T> register(ResourceKey<Registry<R>> registry, String name, Supplier<T> factory) {
        Registry<R> target = (Registry<R>) BuiltInRegistries.REGISTRY.getValueOrThrow((ResourceKey) registry);
        T value = Registry.register(target, ModContent.id(name), factory.get());
        return () -> value;
    }
}
