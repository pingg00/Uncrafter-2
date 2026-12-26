package org.pingg.uncrafter_2.neoforge;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.pingg.uncrafter_2.ModContent;
import org.pingg.uncrafter_2.platform.Registrar;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Registers everything through one DeferredRegister per registry. */
final class NeoForgeRegistrar implements Registrar {
    private final IEventBus modBus;
    private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new HashMap<>();

    NeoForgeRegistrar(IEventBus modBus) {
        this.modBus = modBus;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> Supplier<T> register(ResourceKey<Registry<R>> registry, String name, Supplier<T> factory) {
        DeferredRegister<R> register = (DeferredRegister<R>) registers.computeIfAbsent(registry, key -> {
            DeferredRegister<R> created = DeferredRegister.create(registry, ModContent.MOD_ID);
            created.register(modBus);
            return created;
        });
        return register.register(name, factory);
    }
}
