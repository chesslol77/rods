package com.example.stasisrods;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

public final class RodItems {
    public static final String KEY = "stasisrods_type";

    public enum RodType {
        STASIS("stasis", "Stasis Rod", ChatFormatting.AQUA, "Reel in to teleport to your Stasis coordinates."),
        RAIN("rain", "Rain Rod", ChatFormatting.BLUE, "Reel in to make it rain."),
        NUKE("nuke", "Orbital TNT Rod (Nuke Shot)", ChatFormatting.RED, "Reel in to drop TNT where you look."),
        STAB("stab", "Stab Shot", ChatFormatting.DARK_PURPLE, "Reel in to blast a hole to bedrock where you look.");

        public final String id;
        public final String displayName;
        public final ChatFormatting color;
        public final String lore;

        RodType(String id, String displayName, ChatFormatting color, String lore) {
            this.id = id;
            this.displayName = displayName;
            this.color = color;
            this.lore = lore;
        }
    }

    private RodItems() {}

    public static ItemStack create(RodType type) {
        ItemStack stack = new ItemStack(Items.FISHING_ROD);
        CompoundTag tag = new CompoundTag();
        tag.putString(KEY, type.id);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal(type.displayName).setStyle(Style.EMPTY.withItalic(false).withColor(type.color)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal(type.lore).setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("One use only.").setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.DARK_GRAY)))));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    /** Returns the rod type of this stack, or null if it is not one of our rods. */
    public static RodType identify(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.FISHING_ROD)) return null;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        String id = data.copyTag().getStringOr(KEY, "");
        for (RodType t : RodType.values()) {
            if (t.id.equals(id)) return t;
        }
        return null;
    }

    public static RodType byId(String id) {
        for (RodType t : RodType.values()) {
            if (t.id.equals(id)) return t;
        }
        return null;
    }
}
