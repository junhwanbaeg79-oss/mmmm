package com.example.telekinesis;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.ItemEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.*;

public class TelekinesisMod implements ModInitializer {
    public static final String MOD_ID = "telekinesis";

    public static final Identifier TOGGLE_TELEKINESIS_ID = new Identifier(MOD_ID, "toggle_telekinesis");
    public static final Identifier THROW_TELEKINESIS_ID = new Identifier(MOD_ID, "throw_telekinesis");

    private static final Map<UUID, List<UUID>> HELD_ITEMS = new HashMap<>();

    @Override
    public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(TOGGLE_TELEKINESIS_ID, (server, player, handler, buf, responseSender) ->
                server.execute(() -> toggleTelekinesis(player))
        );

        ServerPlayNetworking.registerGlobalReceiver(THROW_TELEKINESIS_ID, (server, player, handler, buf, responseSender) ->
                server.execute(() -> throwHeldItems(player))
        );

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
                if (hasHeldItems(serverPlayer.getUuid())) {
                    throwHeldItems(serverPlayer);
                    return TypedActionResult.success(player.getStackInHand(hand));
                }
            }
            return TypedActionResult.pass(player.getStackInHand(hand));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                updateHeldItemsPosition(player);
            }
        });
    }

    private static boolean hasHeldItems(UUID playerId) {
        List<UUID> list = HELD_ITEMS.get(playerId);
        return list != null && !list.isEmpty();
    }

    private static void toggleTelekinesis(ServerPlayerEntity player) {
        UUID playerId = player.getUuid();

        if (hasHeldItems(playerId)) {
            releaseItemsWithoutThrow(player);
            return;
        }

        if (!(player.getWorld() instanceof ServerWorld world)) return;

        Box searchBox = player.getBoundingBox().expand(6.0);
        List<ItemEntity> nearbyItems = world.getEntitiesByClass(
                ItemEntity.class,
                searchBox,
                item -> item.isAlive() && !item.getStack().isEmpty()
        );

        if (nearbyItems.isEmpty()) return;

        List<UUID> captured = new ArrayList<>();
        for (ItemEntity item : nearbyItems) {
            item.setNoGravity(true);
            item.setVelocity(Vec3d.ZERO);
            item.setPickupDelay(20 * 60);
            item.velocityModified = true;
            captured.add(item.getUuid());
        }

        HELD_ITEMS.put(playerId, captured);

        world.playSound(
                null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 0.7f, 1.4f
        );
    }

    private static void updateHeldItemsPosition(ServerPlayerEntity player) {
        List<UUID> uuids = HELD_ITEMS.get(player.getUuid());
        if (uuids == null || uuids.isEmpty()) return;
        if (!(player.getWorld() instanceof ServerWorld world)) return;

        float yawRad = (float) Math.toRadians(player.getYaw());
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);

        Iterator<UUID> iterator = uuids.iterator();
        int index = 0;
        while (iterator.hasNext()) {
            UUID itemUuid = iterator.next();
            if (!(world.getEntity(itemUuid) instanceof ItemEntity item) || !item.isAlive()) {
                iterator.remove();
                continue;
            }

            double spread = (index - (uuids.size() - 1) / 2.0) * 0.35;
            double targetX = player.getX() - forwardX * 0.55 + rightX * (0.65 + spread);
            double targetY = player.getY() + 1.35 + (index % 2) * 0.15;
            double targetZ = player.getZ() - forwardZ * 0.55 + rightZ * (0.65 + spread);

            Vec3d currentPos = item.getPos();
            Vec3d desiredVel = new Vec3d(
                    (targetX - currentPos.x) * 0.45,
                    (targetY - currentPos.y) * 0.45,
                    (targetZ - currentPos.z) * 0.45
            );

            item.setNoGravity(true);
            item.setVelocity(desiredVel);
            item.velocityModified = true;
            item.setPickupDelay(20);
            index++;
        }

        if (uuids.isEmpty()) {
            HELD_ITEMS.remove(player.getUuid());
        }
    }

    private static void throwHeldItems(ServerPlayerEntity player) {
        List<UUID> uuids = HELD_ITEMS.remove(player.getUuid());
        if (uuids == null || uuids.isEmpty()) return;
        if (!(player.getWorld() instanceof ServerWorld world)) return;

        Vec3d lookDir = player.getRotationVector().normalize();
        double throwSpeed = 1.65;

        for (UUID itemUuid : uuids) {
            if (world.getEntity(itemUuid) instanceof ItemEntity item && item.isAlive()) {
                item.setNoGravity(false);
                item.setPickupDelay(15);
                item.setVelocity(lookDir.multiply(throwSpeed).add(0.0, 0.12, 0.0));
                item.velocityModified = true;
            }
        }

        world.playSound(
                null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 1.0f, 0.85f
        );
    }

    private static void releaseItemsWithoutThrow(ServerPlayerEntity player) {
        List<UUID> uuids = HELD_ITEMS.remove(player.getUuid());
        if (uuids == null || uuids.isEmpty()) return;
        if (!(player.getWorld() instanceof ServerWorld world)) return;

        for (UUID itemUuid : uuids) {
            if (world.getEntity(itemUuid) instanceof ItemEntity item && item.isAlive()) {
                item.setNoGravity(false);
                item.setPickupDelay(10);
                item.setVelocity(Vec3d.ZERO);
                item.velocityModified = true;
            }
        }
    }
}
