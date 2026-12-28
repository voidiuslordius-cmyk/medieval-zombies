package com.medievalzombies;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.UUID;

/**
 * Threat level = time level (days survived) + gear level (what the nearest player has).
 * Stronger zombies unlock, and all zombies gain stats, as the threat level rises.
 */
public final class Scaling {
    private Scaling() {}

    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue DAYS_PER_LEVEL, MAX_TIME_LEVEL, MAX_GEAR_LEVEL;
    private static final ForgeConfigSpec.DoubleValue HEALTH_PER_LEVEL, DAMAGE_PER_LEVEL;
    private static final ForgeConfigSpec.BooleanValue STARTER_KIT;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DAYS_PER_LEVEL = b.comment("In-game days for each time level").defineInRange("daysPerLevel", 5, 1, 1000);
        MAX_TIME_LEVEL = b.comment("Highest level reachable from time").defineInRange("maxTimeLevel", 5, 0, 20);
        MAX_GEAR_LEVEL = b.comment("Highest level reachable from gear").defineInRange("maxGearLevel", 5, 0, 20);
        HEALTH_PER_LEVEL = b.comment("Extra zombie health per level (0.10 = 10%)").defineInRange("healthPerLevel", 0.10, 0.0, 2.0);
        DAMAGE_PER_LEVEL = b.comment("Extra zombie damage per level").defineInRange("damagePerLevel", 0.07, 0.0, 2.0);
        STARTER_KIT = b.comment("Give new players a few defenses").define("starterKit", true);
        SPEC = b.build();
    }

    private static final UUID HEALTH_ID = UUID.fromString("b2a9a3f0-52f3-4f1e-9d6a-0a7c5d1e4c01");
    private static final UUID DAMAGE_ID = UUID.fromString("b2a9a3f0-52f3-4f1e-9d6a-0a7c5d1e4c02");
    private static final UUID SPEED_ID = UUID.fromString("b2a9a3f0-52f3-4f1e-9d6a-0a7c5d1e4c03");

    public static int timeLevel(ServerLevel level) {
        // getDayTime jumps forward when you sleep, getGameTime does not; use whichever is further
        long ticks = Math.max(level.getGameTime(), level.getDayTime());
        long days = ticks / 24000L;
        return (int) Math.min(MAX_TIME_LEVEL.get(), days / DAYS_PER_LEVEL.get());
    }

    public static int gearLevel(Player player) {
        double armor = player.getArmorValue() + player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        double weapon = 0;
        // Look at the whole inventory, so putting the sword away does not lower the threat
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            double damage = 0;
            for (AttributeModifier m : stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
                damage += m.getAmount();
            }
            if (stack.isEnchanted()) damage += 2;
            weapon = Math.max(weapon, damage);
        }
        double points = armor + Math.max(0, weapon - 3) * 1.5;
        return (int) Math.min(MAX_GEAR_LEVEL.get(), points / 7.0);
    }

    public static int threatAt(ServerLevel level, BlockPos pos) {
        Player nearest = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 128.0, false);
        return timeLevel(level) + (nearest == null ? 0 : gearLevel(nearest));
    }

    @SubscribeEvent
    public static void onZombieJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof Zombie zombie) || zombie instanceof ZombifiedPiglin) return;

        int threat = threatAt(level, zombie.blockPosition());
        if (threat <= 0) return;

        boost(zombie, Attributes.MAX_HEALTH, HEALTH_ID, threat * HEALTH_PER_LEVEL.get());
        boost(zombie, Attributes.ATTACK_DAMAGE, DAMAGE_ID, threat * DAMAGE_PER_LEVEL.get());
        boost(zombie, Attributes.MOVEMENT_SPEED, SPEED_ID, Math.min(0.15, threat * 0.012));
        zombie.setHealth(zombie.getMaxHealth());
    }

    private static void boost(Zombie zombie, Attribute attribute, UUID id, double amount) {
        AttributeInstance instance = zombie.getAttribute(attribute);
        if (instance != null && instance.getModifier(id) == null && amount > 0) {
            instance.addPermanentModifier(new AttributeModifier(id, "Medieval threat", amount,
                    AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    @SubscribeEvent
    public static void onFirstJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!STARTER_KIT.get() || !(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean("medievalzombies_kit")) return;
        persisted.putBoolean("medievalzombies_kit", true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);

        give(player, MedievalZombies.WOODEN_SPEAR.get(), 1);
        give(player, MedievalZombies.THROWING_KNIFE.get(), 8);
        give(player, MedievalZombies.SPIKE_BARRICADE_ITEM.get(), 12);
        give(player, Items.TORCH, 16);
        give(player, Items.BREAD, 8);
    }

    private static void give(ServerPlayer player, Item item, int count) {
        ItemStack stack = new ItemStack(item, count);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("threat").executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            int time = timeLevel(player.serverLevel());
            int gear = gearLevel(player);
            context.getSource().sendSuccess(() -> Component.literal(
                    "Zombie threat level " + (time + gear) + " (time " + time + " + gear " + gear + ")")
                    .withStyle(ChatFormatting.GOLD), false);
            return time + gear;
        }));
    }
}
