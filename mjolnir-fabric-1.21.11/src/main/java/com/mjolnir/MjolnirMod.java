package com.mjolnir;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MjolnirMod implements ModInitializer {
    private static final ResourceKey<Item> KEY = ResourceKey.create(
            Registries.ITEM, Identifier.fromNamespaceAndPath("mjolnir", "mjolnir"));
    public static Item MJOLNIR;

    private final Set<UUID> crouching = new HashSet<>();
    private final Map<UUID, Long> nextStrike = new HashMap<>();

    @Override
    public void onInitialize() {
        // Extending MaceItem gives the falling smash attack
        MJOLNIR = Registry.register(BuiltInRegistries.ITEM, KEY, new MaceItem(new Item.Properties()
                .setId(KEY)
                .rarity(Rarity.EPIC)
                .durability(1000)
                .component(DataComponents.TOOL, MaceItem.createToolProperties())
                .component(DataComponents.WEAPON, new Weapon(1))
                .attributes(MaceItem.createAttributes())
                .enchantable(15)));

        PayloadTypeRegistry.playC2S().register(ThrowPayload.TYPE, ThrowPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ThrowPayload.TYPE,
                (payload, context) -> throwHammer(context.player()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.isShiftKeyDown()) {
                    crouching.remove(player.getUUID());
                } else if (crouching.add(player.getUUID())) {
                    strike(player); // only on the moment you start crouching
                }
            }
        });
    }

    private void throwHammer(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(MJOLNIR) || player.isSpectator()) return;
        ServerLevel level = player.level();
        ThrownTrident thrown = new ThrownTrident(level, player, stack.copy());
        thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.5F, 1.0F);
        thrown.pickup = player.getAbilities().instabuild
                ? AbstractArrow.Pickup.CREATIVE_ONLY : AbstractArrow.Pickup.ALLOWED;
        level.addFreshEntity(thrown);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!player.getAbilities().instabuild) stack.shrink(1);
    }

    private void strike(ServerPlayer player) {
        if (!player.getMainHandItem().is(MJOLNIR) || player.isSpectator()) return;
        ServerLevel level = player.level();
        long now = level.getGameTime();
        if (now < nextStrike.getOrDefault(player.getUUID(), 0L)) return;

        HitResult hit = ProjectileUtil.getHitResultOnViewVector(
                player, e -> e instanceof LivingEntity && e.isAlive(), 32.0);
        if (hit.getType() == HitResult.Type.MISS) return;
        nextStrike.put(player.getUUID(), now + 60); // 3 second cooldown
        Vec3 pos = hit.getLocation();

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(pos);
            bolt.setVisualOnly(true); // vanilla damage off, so it is exactly 3 hearts
            level.addFreshEntity(bolt);
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(pos, pos).inflate(2.0))) {
            if (target != player) {
                target.hurtServer(level, level.damageSources().lightningBolt(), 6.0F);
            }
        }
    }
}
