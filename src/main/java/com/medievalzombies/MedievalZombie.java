package com.medievalzombies;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

public class MedievalZombie extends Zombie {

    /** id, health, damage, speed, armor, size, threat level needed to spawn naturally */
    public enum Variant {
        PEASANT("peasant_zombie", 18, 2.5, 0.23, 0, 1.0F, 0),
        FOOTMAN("footman_zombie", 24, 3.0, 0.23, 2, 1.0F, 1),
        PLAGUE("plague_zombie", 16, 2.0, 0.30, 0, 0.95F, 2),
        KNIGHT("knight_zombie", 36, 4.0, 0.20, 4, 1.05F, 4),
        WARLORD("warlord_zombie", 70, 6.0, 0.23, 6, 1.25F, 7);

        public final String id;
        public final double health, damage, speed, armor;
        public final float scale;
        public final int minThreat;

        Variant(String id, double health, double damage, double speed, double armor, float scale, int minThreat) {
            this.id = id;
            this.health = health;
            this.damage = damage;
            this.speed = speed;
            this.armor = armor;
            this.scale = scale;
            this.minThreat = minThreat;
        }

        public static Variant byId(String id) {
            for (Variant v : values()) {
                if (v.id.equals(id)) return v;
            }
            return PEASANT;
        }

        public AttributeSupplier.Builder attributes() {
            return Zombie.createAttributes()
                    .add(Attributes.MAX_HEALTH, health)
                    .add(Attributes.ATTACK_DAMAGE, damage)
                    .add(Attributes.MOVEMENT_SPEED, speed)
                    .add(Attributes.ARMOR, armor)
                    .add(Attributes.KNOCKBACK_RESISTANCE, this == WARLORD ? 0.6 : this == KNIGHT ? 0.4 : 0.0);
        }
    }

    private final Variant variant;

    public MedievalZombie(EntityType<? extends Zombie> type, Level level, Variant variant) {
        super(type, level);
        this.variant = variant;
        this.xpReward = 5 + variant.minThreat * 2;
    }

    public static boolean canSpawn(Variant variant, EntityType<? extends Monster> type, ServerLevelAccessor level,
                                   MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) return false;
        if (reason != MobSpawnType.NATURAL) return true;
        return Scaling.threatAt(level.getLevel(), pos) >= variant.minThreat;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        this.setBaby(false);
        this.stopRiding();
        this.setCanPickUpLoot(false);
        return result;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        switch (variant) {
            case PEASANT -> {
                if (random.nextFloat() < 0.3F) equip(EquipmentSlot.MAINHAND, random.nextBoolean() ? Items.WOODEN_HOE : Items.STONE_AXE);
            }
            case FOOTMAN -> {
                equip(EquipmentSlot.MAINHAND, random.nextBoolean()
                        ? MedievalZombies.WOODEN_SPEAR.get() : MedievalZombies.IRON_SCIMITAR.get());
                equip(EquipmentSlot.HEAD, MedievalZombies.GAMBESON_HELMET.get());
                equip(EquipmentSlot.CHEST, MedievalZombies.GAMBESON_CHESTPLATE.get());
            }
            case PLAGUE -> { }
            case KNIGHT -> {
                equip(EquipmentSlot.MAINHAND, random.nextBoolean()
                        ? MedievalZombies.IRON_LONGSWORD.get() : MedievalZombies.IRON_MACE.get());
                equipPlate();
            }
            case WARLORD -> {
                equip(EquipmentSlot.MAINHAND, MedievalZombies.IRON_GREATSWORD.get());
                equipPlate();
            }
        }
    }

    private void equipPlate() {
        equip(EquipmentSlot.HEAD, MedievalZombies.KNIGHT_HELMET.get());
        equip(EquipmentSlot.CHEST, MedievalZombies.KNIGHT_CHESTPLATE.get());
        equip(EquipmentSlot.LEGS, MedievalZombies.KNIGHT_LEGGINGS.get());
        equip(EquipmentSlot.FEET, MedievalZombies.KNIGHT_BOOTS.get());
    }

    private void equip(EquipmentSlot slot, Item item) {
        this.setItemSlot(slot, new ItemStack(item));
        // Low drop chance so killing zombies does not skip the whole progression
        this.setDropChance(slot, 0.04F);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && variant == Variant.PLAGUE && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // The warlord rallies nearby undead every two seconds
        if (variant == Variant.WARLORD && !level().isClientSide && isAlive() && tickCount % 40 == 0) {
            for (Zombie ally : level().getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(10))) {
                if (ally != this) {
                    ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0));
                    ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0));
                }
            }
        }
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }
}
