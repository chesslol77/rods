package com.example.stasisrods;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Set;

public final class RodEffects {
    private static final double RANGE = 128.0;
    private static final int TNT_COUNT = 60;
    private static final int STAB_RADIUS = 2;
    private static final int RAIN_TICKS = 12000;

    private RodEffects() {}

    /** Runs the rod's effect. Returns true if it fired (and the rod should be used up). */
    public static boolean trigger(RodItems.RodType type, ServerPlayer player, ServerLevel level) {
        return switch (type) {
            case STASIS -> stasis(player, level);
            case RAIN -> rain(player, level);
            case NUKE -> nuke(player, level);
            case STAB -> stab(player, level);
        };
    }

    private static void msg(ServerPlayer p, String text, ChatFormatting color) {
        p.displayClientMessage(Component.literal(text).withStyle(color), true);
    }

    private static boolean stasis(ServerPlayer player, ServerLevel level) {
        StasisStore.Spot spot = StasisStore.get(player.getUUID());
        if (spot == null) {
            msg(player, "No Stasis coordinates set! Use /stasis set", ChatFormatting.RED);
            return false;
        }
        MinecraftServer server = level.getServer();
        ServerLevel target = StasisStore.levelOf(server, spot);
        if (target == null) {
            msg(player, "That dimension is not available.", ChatFormatting.RED);
            return false;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(),
                60, 0.4, 0.8, 0.4, 0.2);
        player.teleportTo(target, spot.x, spot.y, spot.z, Set.<Relative>of(),
                player.getYRot(), player.getXRot(), true);
        target.playSound(null, spot.x, spot.y, spot.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
        target.sendParticles(ParticleTypes.PORTAL, spot.x, spot.y + 1, spot.z, 60, 0.4, 0.8, 0.4, 0.2);
        msg(player, "Stasis! Teleported.", ChatFormatting.AQUA);
        return true;
    }

    private static boolean rain(ServerPlayer player, ServerLevel level) {
        MinecraftServer server = level.getServer();
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(),
                "weather rain " + RAIN_TICKS);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.6f, 1.0f);
        msg(player, "The sky opens up...", ChatFormatting.BLUE);
        return true;
    }

    private static BlockPos aim(ServerPlayer player) {
        HitResult hit = player.pick(RANGE, 1.0f, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            msg(player, "Aim at a block within " + (int) RANGE + " blocks!", ChatFormatting.RED);
            return null;
        }
        return ((BlockHitResult) hit).getBlockPos();
    }

    private static boolean nuke(ServerPlayer player, ServerLevel level) {
        BlockPos target = aim(player);
        if (target == null) return false;
        RandomSource r = level.getRandom();
        double cx = target.getX() + 0.5;
        double cz = target.getZ() + 0.5;
        for (int i = 0; i < TNT_COUNT; i++) {
            double x = cx + (r.nextDouble() - 0.5) * 14.0;
            double z = cz + (r.nextDouble() - 0.5) * 14.0;
            double y = Math.min(target.getY() + 40 + r.nextInt(25), level.getMaxY() - 2);
            PrimedTnt tnt = new PrimedTnt(level, x, y, z, player);
            tnt.setFuse(50 + r.nextInt(40));
            level.addFreshEntity(tnt);
        }
        level.playSound(null, cx, target.getY(), cz,
                SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 4.0f, 0.6f);
        msg(player, "Orbital strike inbound!", ChatFormatting.RED);
        return true;
    }

    private static boolean stab(ServerPlayer player, ServerLevel level) {
        BlockPos target = aim(player);
        if (target == null) return false;
        int minY = level.getMinY();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -STAB_RADIUS; dx <= STAB_RADIUS; dx++) {
            for (int dz = -STAB_RADIUS; dz <= STAB_RADIUS; dz++) {
                if (dx * dx + dz * dz > STAB_RADIUS * STAB_RADIUS + 1) continue;
                for (int y = target.getY(); y >= minY; y--) {
                    pos.set(target.getX() + dx, y, target.getZ() + dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.is(Blocks.BEDROCK)) continue;
                    if (state.getDestroySpeed(level, pos) < 0) continue; // unbreakable
                    level.setBlock(pos, air, 2);
                }
            }
        }
        level.explode(null, target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5,
                4.0f, Level.ExplosionInteraction.TNT);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5, 3, 1, 1, 1, 0);
        msg(player, "Stab shot!", ChatFormatting.DARK_PURPLE);
        return true;
    }
}
