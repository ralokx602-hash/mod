package com.mjolnir.client;

import com.mjolnir.MjolnirMod;
import com.mjolnir.ThrowPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.world.phys.HitResult;

public class MjolnirClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
            // Left click in the air throws; left click on a mob or block stays normal
            if (clickCount > 0 && player.getMainHandItem().is(MjolnirMod.MJOLNIR)
                    && client.hitResult != null
                    && client.hitResult.getType() == HitResult.Type.MISS) {
                ClientPlayNetworking.send(new ThrowPayload());
                return true;
            }
            return false;
        });
    }
}
