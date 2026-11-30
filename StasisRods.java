package com.example.stasisrods;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StasisRods implements ModInitializer {
    public static final String MOD_ID = "stasisrods";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(StasisStore::load);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));

        // Reeling in a special rod = right-click while the bobber is out.
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            ItemStack stack = player.getItemInHand(hand);
            RodItems.RodType type = RodItems.identify(stack);
            if (type == null) return InteractionResult.PASS;
            if (player.fishing == null) return InteractionResult.PASS; // this click is the cast

            if (!RodEffects.trigger(type, sp, (ServerLevel) level)) return InteractionResult.PASS;

            player.fishing.discard();
            player.fishing = null;
            stack.shrink(1); // one use only
            return InteractionResult.SUCCESS;
        });
    }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        // /rod <stasis|rain|nuke|stab>  (no permission level needed, works in survival without cheats)
        LiteralArgumentBuilder<CommandSourceStack> rod = Commands.literal("rod");
        for (RodItems.RodType type : RodItems.RodType.values()) {
            rod.then(Commands.literal(type.id).executes(ctx -> {
                ServerPlayer sp = ctx.getSource().getPlayerOrException();
                ItemStack stack = RodItems.create(type);
                if (!sp.getInventory().add(stack)) sp.drop(stack, false);
                ctx.getSource().sendSuccess(() -> Component.literal("Gave you a " + type.displayName + ".")
                        .withStyle(type.color), false);
                return 1;
            }));
        }
        d.register(rod);

        // /stasis set            -> your current position
        // /stasis set <x> <y> <z> -> exact coordinates (supports ~ ~ ~) in your current dimension
        // /stasis get
        d.register(Commands.literal("stasis")
                .then(Commands.literal("set")
                        .executes(ctx -> setSpot(ctx.getSource(), ctx.getSource().getPlayerOrException().position()))
                        .then(Commands.argument("pos", Vec3Argument.vec3())
                                .executes(ctx -> setSpot(ctx.getSource(), Vec3Argument.getVec3(ctx, "pos")))))
                .then(Commands.literal("get").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    StasisStore.Spot s = StasisStore.get(sp.getUUID());
                    String text = (s == null)
                            ? "No Stasis coordinates set."
                            : String.format("Stasis coordinates: %.1f %.1f %.1f (%s)", s.x, s.y, s.z, s.dim);
                    ctx.getSource().sendSuccess(() -> Component.literal(text).withStyle(ChatFormatting.AQUA), false);
                    return 1;
                })));
    }

    private static int setSpot(CommandSourceStack src, Vec3 pos) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer sp = src.getPlayerOrException();
        StasisStore.set(sp.getUUID(), sp.level(), pos.x, pos.y, pos.z);
        src.sendSuccess(() -> Component.literal(String.format("Stasis coordinates set to %.1f %.1f %.1f", pos.x, pos.y, pos.z))
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }
}
