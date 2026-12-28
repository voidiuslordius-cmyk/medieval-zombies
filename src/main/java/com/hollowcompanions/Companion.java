package com.hollowcompanions;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

public class Companion extends PathfinderMob {
    public static final int FOLLOW = 0, STAY = 1, GATHER = 2;
    public static final int JOIN_AT = 20, MAX_FRIENDSHIP = 100, BAG_SIZE = 18;

    /** Appearance options, in the order of the buttons on the screen. */
    public static final String[] HAIR = {"Bob", "Ponytail", "Braid"};
    public static final String[] HAIR_COLOR = {"Chestnut", "Honey", "Black", "Silver"};
    public static final String[] EARS = {"Antennae", "Pointed", "Plain"};
    public static final String[] OUTFIT = {"Ranger", "Beekeeper", "Traveller"};
    public static final String[] COLOR = {"Amber", "Forest", "Sky", "Plum"};

    private static final EntityDataAccessor<Integer> FRIENDSHIP = data();
    private static final EntityDataAccessor<Integer> MODE = data();
    private static final EntityDataAccessor<Integer> HAIR_ID = data();
    private static final EntityDataAccessor<Integer> HAIR_COLOR_ID = data();
    private static final EntityDataAccessor<Integer> EARS_ID = data();
    private static final EntityDataAccessor<Integer> OUTFIT_ID = data();
    private static final EntityDataAccessor<Integer> COLOR_ID = data();

    private static EntityDataAccessor<Integer> data() {
        return SynchedEntityData.defineId(Companion.class, EntityDataSerializers.INT);
    }

    public final SimpleContainer bag = new SimpleContainer(BAG_SIZE);
    /** Set by the renderer so that gear from other mods is not drawn. */
    public boolean hideModdedGear;
    @Nullable
    private UUID owner;
    private int giftCooldown;

    public Companion(EntityType<? extends Companion> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        ((GroundPathNavigation) this.getNavigation()).setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(FRIENDSHIP, 0);
        entityData.define(MODE, FOLLOW);
        entityData.define(HAIR_ID, 1);
        entityData.define(HAIR_COLOR_ID, 0);
        entityData.define(EARS_ID, 0);
        entityData.define(OUTFIT_ID, 0);
        entityData.define(COLOR_ID, 0);
    }

    public int friendship() { return entityData.get(FRIENDSHIP); }
    public int mode() { return entityData.get(MODE); }
    public int hair() { return entityData.get(HAIR_ID); }
    public int hairColor() { return entityData.get(HAIR_COLOR_ID); }
    public int ears() { return entityData.get(EARS_ID); }
    public int outfit() { return entityData.get(OUTFIT_ID); }
    public int color() { return entityData.get(COLOR_ID); }

    public void addFriendship(int amount) {
        entityData.set(FRIENDSHIP, Math.max(0, Math.min(MAX_FRIENDSHIP, friendship() + amount)));
        // Friends who trust you get tougher
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(24.0 + friendship() / 5);
    }

    /** Screen buttons: 0 changes behaviour, 1 to 5 cycle the appearance presets. */
    public void press(int button) {
        switch (button) {
            case 0 -> {
                entityData.set(MODE, (mode() + 1) % 3);
                getNavigation().stop();
                if (mode() == STAY) setTarget(null);
            }
            case 1 -> entityData.set(HAIR_ID, (hair() + 1) % HAIR.length);
            case 2 -> entityData.set(HAIR_COLOR_ID, (hairColor() + 1) % HAIR_COLOR.length);
            case 3 -> entityData.set(EARS_ID, (ears() + 1) % EARS.length);
            case 4 -> entityData.set(OUTFIT_ID, (outfit() + 1) % OUTFIT.length);
            case 5 -> entityData.set(COLOR_ID, (color() + 1) % COLOR.length);
            default -> { }
        }
    }

    public boolean isOwner(Player player) {
        return player.getUUID().equals(owner);
    }

    @Nullable
    public Player ownerPlayer() {
        return owner == null ? null : level().getPlayerByUUID(owner);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(3, new FollowGoal());
        goalSelector.addGoal(4, new GatherGoal());
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override
            public boolean canUse() {
                return mode() != STAY && super.canUse();
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return !(Companion.this.getLastHurtByMob() instanceof Player) && super.canUse();
            }
        });
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> !(target instanceof Creeper) && mode() != STAY));
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
        if (level().isClientSide || !isAlive()) return;
        if (giftCooldown > 0) giftCooldown--;
        if (tickCount % 100 == 0 && getTarget() == null) heal(1.0F);
        if (owner == null) {
            if (!hasRestriction()) restrictTo(blockPosition(), 6);
            return;
        }
        Player player = ownerPlayer();
        if (player == null || mode() == STAY) return;
        // Time spent adventuring together builds friendship
        if (tickCount % 6000 == 0 && distanceTo(player) < 24) addFriendship(1);
        if (tickCount % 10 == 0) {
            defend(player.getLastHurtByMob());
            defend(player.getLastHurtMob());
        }
        // Scouting: nearby monsters glow so you can see them coming
        if (tickCount % 40 == 0 && mode() == FOLLOW) {
            for (Monster monster : level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(20, 8, 20))) {
                monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, false, false));
            }
        }
    }

    private void defend(@Nullable LivingEntity enemy) {
        if (getTarget() != null || enemy == null || !enemy.isAlive() || enemy == this) return;
        if (enemy instanceof Player || enemy instanceof Companion || enemy instanceof Creeper) return;
        if (enemy instanceof OwnableEntity pet && pet.getOwnerUUID() != null) return;
        if (distanceTo(enemy) < 24) setTarget(enemy);
    }

    @Override
    public void awardKillScore(Entity killed, int score, DamageSource source) {
        super.awardKillScore(killed, score, source);
        if (owner != null && killed instanceof Monster && random.nextInt(3) == 0) addFriendship(1);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player && isOwner(player)) {
            if (!level().isClientSide) addFriendship(-5);
        }
        return super.hurt(source, amount);
    }

    private static int giftValue(ItemStack stack) {
        if (stack.is(Items.CAKE)) return 10;
        if (stack.is(Items.HONEY_BOTTLE)) return 8;
        if (stack.is(Items.HONEYCOMB)) return 5;
        if (stack.is(ItemTags.FLOWERS)) return 4;
        if (stack.is(Items.SWEET_BERRIES)) return 2;
        return 0;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        int value = giftValue(stack);

        if (owner != null && !isOwner(player)) {
            say(player, "Bryn is travelling with someone else.");
        } else if (value > 0) {
            if (giftCooldown > 0) {
                say(player, "Give Bryn a moment before the next gift.");
                return InteractionResult.CONSUME;
            }
            giftCooldown = 100;
            addFriendship(value);
            heal(value);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            playSound(SoundEvents.VILLAGER_YES, 0.6F, 1.5F);
            ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY() + 2.0, getZ(), 5, 0.4, 0.3, 0.4, 0);
            if (owner == null && friendship() >= JOIN_AT) {
                owner = player.getUUID();
                clearRestriction();
                say(player, "Bryn joined you! Right-click her with an empty hand.");
            } else {
                say(player, "Friendship: " + friendship() + "/" + MAX_FRIENDSHIP);
            }
        } else if (owner == null) {
            say(player, "Bryn likes flowers, honey and cake. Friendship: " + friendship() + "/" + JOIN_AT);
        } else if (player instanceof ServerPlayer serverPlayer) {
            getNavigation().stop();
            NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                    (id, inventory, p) -> new CompanionMenu(id, inventory, getId()), getDisplayName()),
                    buffer -> buffer.writeVarInt(getId()));
        }
        return InteractionResult.CONSUME;
    }

    private void say(Player player, String text) {
        player.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.GOLD), true);
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        ItemStack stack = super.getItemBySlot(slot);
        if (hideModdedGear && !stack.isEmpty()) {
            var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (key != null && !key.getNamespace().equals("minecraft")) return ItemStack.EMPTY;
        }
        return stack;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            spawnAtLocation(getItemBySlot(slot));
            setItemSlot(slot, ItemStack.EMPTY);
        }
        for (ItemStack stack : bag.removeAllItems()) spawnAtLocation(stack);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.put("Bag", bag.createTag());
        tag.putIntArray("Look", new int[]{friendship(), mode(), hair(), hairColor(), ears(), outfit(), color()});
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        // fromTag does not clear empty slots, so clear first
        bag.clearContent();
        bag.fromTag(tag.getList("Bag", 10));
        int[] v = tag.getIntArray("Look");
        if (v.length == 7) {
            entityData.set(FRIENDSHIP, v[0]);
            entityData.set(MODE, v[1]);
            entityData.set(HAIR_ID, v[2]);
            entityData.set(HAIR_COLOR_ID, v[3]);
            entityData.set(EARS_ID, v[4]);
            entityData.set(OUTFIT_ID, v[5]);
            entityData.set(COLOR_ID, v[6]);
        }
    }

    private class FollowGoal extends Goal {
        FollowGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player player = ownerPlayer();
            return mode() == FOLLOW && player != null && !player.isSpectator() && distanceTo(player) > 6;
        }

        @Override
        public boolean canContinueToUse() {
            Player player = ownerPlayer();
            return mode() == FOLLOW && player != null && distanceTo(player) > 3;
        }

        @Override
        public void tick() {
            Player player = ownerPlayer();
            if (player == null) return;
            if (distanceTo(player) > 20 && player.onGround()) {
                teleportTo(player.getX(), player.getY(), player.getZ());
                getNavigation().stop();
            } else if (tickCount % 10 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(player, 1.1);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** In gather mode she walks to dropped items and stores them in her bag. */
    private class GatherGoal extends Goal {
        @Nullable
        private ItemEntity item;

        GatherGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (owner == null || mode() != GATHER || tickCount % 5 > 1) return false;
            List<ItemEntity> items = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(10, 4, 10),
                    e -> e.isAlive() && !e.hasPickUpDelay() && bag.canAddItem(e.getItem()));
            item = items.isEmpty() ? null : items.get(0);
            return item != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mode() == GATHER && item != null && item.isAlive() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            getNavigation().moveTo(item, 1.0);
        }

        @Override
        public void tick() {
            if (item != null && item.isAlive() && distanceTo(item) < 1.8F) {
                ItemStack rest = bag.addItem(item.getItem().copy());
                if (rest.isEmpty()) item.discard();
                else item.setItem(rest);
                item = null;
            }
        }
    }
}
