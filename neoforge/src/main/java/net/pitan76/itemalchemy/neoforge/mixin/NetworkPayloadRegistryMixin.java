package net.pitan76.itemalchemy.neoforge.mixin;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * MCPitanLib 4.0.9 passes its client handler to NeoForge as the server handler and the other way
 * round, so every packet reaches an empty handler. Each side's handler is picked by the packet's
 * direction, which stays correct if the library fixes the order.
 */
@Mixin(targets = "net.pitan76.mcpitanlib.core.mc261.neoforge.NetworkPayloadRegistry", remap = false)
public class NetworkPayloadRegistryMixin {
    @Redirect(method = "lambda$registerPayloads$0", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/network/registration/PayloadRegistrar;playBidirectional(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;Lnet/minecraft/network/codec/StreamCodec;Lnet/neoforged/neoforge/network/handling/IPayloadHandler;Lnet/neoforged/neoforge/network/handling/IPayloadHandler;)Lnet/neoforged/neoforge/network/registration/PayloadRegistrar;"))
    private static <T extends CustomPacketPayload> PayloadRegistrar itemalchemy$handleByDirection(PayloadRegistrar registrar, CustomPacketPayload.Type<T> type, StreamCodec codec, IPayloadHandler<T> clientHandler, IPayloadHandler<T> serverHandler) {
        IPayloadHandler<T> handler = (payload, context) ->
                (context.flow().isClientbound() ? clientHandler : serverHandler).handle(payload, context);
        return registrar.playBidirectional(type, codec, handler, handler);
    }
}
