package com.hollowcompanions;

import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public class CompanionMenu extends AbstractContainerMenu {
    private static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    private static final int OWN_SLOTS = GEAR.length + Companion.BAG_SIZE;

    @Nullable
    public final Companion companion;

    public CompanionMenu(int id, Inventory inventory, int entityId) {
        super(HollowCompanions.MENU.get(), id);
        this.companion = inventory.player.level().getEntity(entityId) instanceof Companion c ? c : null;
        if (companion == null) return;

        Container gear = new Gear(companion);
        for (int i = 0; i < GEAR.length; i++) {
            EquipmentSlot type = GEAR[i];
            int x = i < 4 ? 8 : 78;
            int y = i < 4 ? 18 + i * 18 : 54 + (i - 4) * 18;
            addSlot(new Slot(gear, i, x, y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return type.getType() == EquipmentSlot.Type.HAND || stack.canEquip(type, companion);
                }

                @Override
                public int getMaxStackSize() {
                    return type.getType() == EquipmentSlot.Type.HAND ? 64 : 1;
                }
            });
        }
        for (int i = 0; i < Companion.BAG_SIZE; i++) {
            addSlot(new Slot(companion.bag, i, 8 + (i % 9) * 18, 102 + (i / 9) * 18));
        }
        for (int i = 0; i < 27; i++) {
            addSlot(new Slot(inventory, i + 9, 8 + (i % 9) * 18, 150 + (i / 9) * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inventory, i, 8 + i * 18, 208));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (companion == null || !companion.isOwner(player)) return false;
        companion.press(button);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < OWN_SLOTS) {
            if (!moveItemStackTo(stack, OWN_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 4, false) && !moveItemStackTo(stack, GEAR.length, OWN_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return companion != null && companion.isAlive() && companion.distanceTo(player) < 8;
    }

    /** Shows the companion's worn and held items as ordinary inventory slots. */
    private record Gear(Companion companion) implements Container {
        @Override public int getContainerSize() { return GEAR.length; }
        @Override public ItemStack getItem(int i) { return companion.getItemBySlot(GEAR[i]); }
        @Override public void setItem(int i, ItemStack stack) { companion.setItemSlot(GEAR[i], stack); }
        @Override public void setChanged() { }
        @Override public boolean stillValid(Player player) { return true; }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < GEAR.length; i++) if (!getItem(i).isEmpty()) return false;
            return true;
        }

        @Override
        public ItemStack removeItem(int i, int count) {
            ItemStack current = getItem(i).copy();
            ItemStack taken = current.split(count);
            setItem(i, current);
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int i) {
            ItemStack current = getItem(i);
            setItem(i, ItemStack.EMPTY);
            return current;
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < GEAR.length; i++) setItem(i, ItemStack.EMPTY);
        }
    }
}
