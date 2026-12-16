package net.pitan76.itemalchemy.neoforge.mixin;

import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.packs.resources.ResourceManager;
import net.pitan76.mcpitanlib.core.registry.DynamicRecipeRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * MCPitanLib 4.0.9 captures the resource manager for its dynamic recipes on the four-argument
 * {@code load}, but NeoForge calls the five-argument one, so the alchemical recipes got null.
 */
@Mixin(RegistryDataLoader.class)
public class RegistryDataLoaderMixin {
    @Inject(method = "load(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;Ljava/util/List;Ljava/util/concurrent/Executor;Ljava/util/List;)Ljava/util/concurrent/CompletableFuture;", at = @At("HEAD"))
    private static void itemalchemy$captureResourceManager(ResourceManager resourceManager, List<?> contextRegistries, List<?> registries, Executor executor, List<?> pendingTags, CallbackInfoReturnable<CompletableFuture<?>> cir) {
        DynamicRecipeRegistry.setResourceManager(resourceManager);
    }
}
