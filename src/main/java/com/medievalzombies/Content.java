package com.medievalzombies;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

import java.util.UUID;

public final class Content {
    private Content() {}

    public enum Style { SPEAR, LONGSWORD, GREATSWORD, SCIMITAR, MACE }

    public static class Weapon extends SwordItem {
        private static final UUID REACH_ID = UUID.fromString("6f1d0c52-3a57-4a86-9d0b-2d7c1f9b7e11");
        private final double reach;
        private final Style style;

        public Weapon(Tier tier, int damage, float speed, double reach, Style style) {
            super(tier, damage, speed, new Item.Properties());
            this.reach = reach;
            this.style = style;
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
            if (slot != EquipmentSlot.MAINHAND || reach <= 0) return base;
            return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                    .putAll(base)
                    .put(ForgeMod.ENTITY_REACH.get(),
                            new AttributeModifier(REACH_ID, "Weapon reach", reach, AttributeModifier.Operation.ADDITION))
                    .build();
        }

        @Override
        public boolean canPerformAction(ItemStack stack, ToolAction action) {
            // Spears thrust and maces crush, so neither one sweeps
            if (action == ToolActions.SWORD_SWEEP && (style == Style.SPEAR || style == Style.MACE)) return false;
            return super.canPerformAction(stack, action);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (style == Style.GREATSWORD) {
                target.knockback(0.8, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
            } else if (style == Style.MACE) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), attacker);
            }
            return super.hurtEnemy(stack, target, attacker);
        }
    }

    public static class ThrowingKnife extends Item {
        public ThrowingKnife(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.5F, 1.6F);
            player.getCooldowns().addCooldown(this, 10);
            if (!level.isClientSide) {
                KnifeEntity knife = new KnifeEntity(level, player);
                knife.setItem(stack);
                knife.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.0F, 0.8F);
                level.addFreshEntity(knife);
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    }

    public static class KnifeEntity extends ThrowableItemProjectile {
        public KnifeEntity(EntityType<? extends KnifeEntity> type, Level level) {
            super(type, level);
        }

        public KnifeEntity(Level level, LivingEntity owner) {
            super(MedievalZombies.KNIFE_ENTITY.get(), owner, level);
        }

        @Override
        protected Item getDefaultItem() {
            return MedievalZombies.THROWING_KNIFE.get();
        }

        @Override
        protected void onHitEntity(EntityHitResult result) {
            super.onHitEntity(result);
            result.getEntity().hurt(damageSources().thrown(this, getOwner()), 6.0F);
        }

        @Override
        protected void onHitBlock(BlockHitResult result) {
            super.onHitBlock(result);
            // Half of the knives that miss can be picked up again
            if (!level().isClientSide && random.nextBoolean()) spawnAtLocation(getDefaultItem());
        }

        @Override
        protected void onHit(HitResult result) {
            super.onHit(result);
            if (!level().isClientSide) discard();
        }
    }

    /** Sharpened stakes: a 1.5 block high obstacle that hurts hostile mobs pushing into it. */
    public static class Barricade extends Block {
        private static final VoxelShape OUTLINE = Block.box(1, 0, 1, 15, 16, 15);
        private static final VoxelShape COLLISION = Block.box(1, 0, 1, 15, 24, 15);

        public Barricade(Properties properties) {
            super(properties);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return OUTLINE;
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return COLLISION;
        }

        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (!level.isClientSide && entity instanceof Enemy) {
                entity.hurt(level.damageSources().cactus(), 2.0F);
            }
        }
    }

    /** Flat iron spikes that slow and wound hostile mobs walking over them. */
    public static class Caltrops extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

        public Caltrops(Properties properties) {
            super(properties);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (entity instanceof Enemy) {
                entity.makeStuckInBlock(state, new Vec3(0.4, 1.0, 0.4));
                if (!level.isClientSide) entity.hurt(level.damageSources().cactus(), 1.0F);
            }
        }
    }

    public enum Material implements ArmorMaterial {
        // name, durability multiplier, boots, legs, chest, helmet, toughness, knockback resistance, enchantability
        GAMBESON("gambeson", 9, 1, 3, 4, 2, 0.0F, 0.0F, 15),
        KNIGHT("knight", 22, 2, 6, 7, 3, 1.0F, 0.05F, 10);

        private final String name;
        private final int durability, boots, legs, chest, helmet, enchant;
        private final float toughness, knockback;

        Material(String name, int durability, int boots, int legs, int chest, int helmet,
                 float toughness, float knockback, int enchant) {
            this.name = name;
            this.durability = durability;
            this.boots = boots;
            this.legs = legs;
            this.chest = chest;
            this.helmet = helmet;
            this.toughness = toughness;
            this.knockback = knockback;
            this.enchant = enchant;
        }

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            int base = switch (type) {
                case HELMET -> 11;
                case CHESTPLATE -> 16;
                case LEGGINGS -> 15;
                case BOOTS -> 13;
            };
            return base * durability;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> helmet;
                case CHESTPLATE -> chest;
                case LEGGINGS -> legs;
                case BOOTS -> boots;
            };
        }

        @Override
        public int getEnchantmentValue() {
            return enchant;
        }

        @Override
        public SoundEvent getEquipSound() {
            return this == KNIGHT ? SoundEvents.ARMOR_EQUIP_IRON : SoundEvents.ARMOR_EQUIP_LEATHER;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(this == KNIGHT ? Items.IRON_INGOT : Items.LEATHER);
        }

        @Override
        public String getName() {
            return MedievalZombies.ID + ":" + name;
        }

        @Override
        public float getToughness() {
            return toughness;
        }

        @Override
        public float getKnockbackResistance() {
            return knockback;
        }
    }
}
