package com.medievalzombies;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Mod(MedievalZombies.ID)
public class MedievalZombies {
    public static final String ID = "medievalzombies";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    private static final List<RegistryObject<Item>> TAB_ITEMS = new ArrayList<>();

    // ---------- Weapons: (tier, damage bonus, attack speed, extra reach) ----------
    public static final RegistryObject<Item> WOODEN_SPEAR = item("wooden_spear",
            () -> new Content.Weapon(Tiers.WOOD, 3, -2.6F, 1.5, Content.Style.SPEAR));
    public static final RegistryObject<Item> IRON_SPEAR = item("iron_spear",
            () -> new Content.Weapon(Tiers.IRON, 3, -2.6F, 1.5, Content.Style.SPEAR));
    public static final RegistryObject<Item> DIAMOND_SPEAR = item("diamond_spear",
            () -> new Content.Weapon(Tiers.DIAMOND, 3, -2.6F, 1.5, Content.Style.SPEAR));
    public static final RegistryObject<Item> IRON_LONGSWORD = item("iron_longsword",
            () -> new Content.Weapon(Tiers.IRON, 4, -2.6F, 0.5, Content.Style.LONGSWORD));
    public static final RegistryObject<Item> DIAMOND_LONGSWORD = item("diamond_longsword",
            () -> new Content.Weapon(Tiers.DIAMOND, 4, -2.6F, 0.5, Content.Style.LONGSWORD));
    public static final RegistryObject<Item> IRON_GREATSWORD = item("iron_greatsword",
            () -> new Content.Weapon(Tiers.IRON, 7, -3.2F, 1.0, Content.Style.GREATSWORD));
    public static final RegistryObject<Item> DIAMOND_GREATSWORD = item("diamond_greatsword",
            () -> new Content.Weapon(Tiers.DIAMOND, 7, -3.2F, 1.0, Content.Style.GREATSWORD));
    public static final RegistryObject<Item> IRON_SCIMITAR = item("iron_scimitar",
            () -> new Content.Weapon(Tiers.IRON, 2, -1.9F, 0.0, Content.Style.SCIMITAR));
    public static final RegistryObject<Item> DIAMOND_SCIMITAR = item("diamond_scimitar",
            () -> new Content.Weapon(Tiers.DIAMOND, 2, -1.9F, 0.0, Content.Style.SCIMITAR));
    public static final RegistryObject<Item> IRON_MACE = item("iron_mace",
            () -> new Content.Weapon(Tiers.IRON, 5, -3.0F, 0.0, Content.Style.MACE));
    public static final RegistryObject<Item> DIAMOND_MACE = item("diamond_mace",
            () -> new Content.Weapon(Tiers.DIAMOND, 5, -3.0F, 0.0, Content.Style.MACE));
    public static final RegistryObject<Item> THROWING_KNIFE = item("throwing_knife",
            () -> new Content.ThrowingKnife(new Item.Properties().stacksTo(16)));

    // ---------- Armor ----------
    public static final RegistryObject<Item> GAMBESON_HELMET = armor("gambeson_helmet", Content.Material.GAMBESON, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> GAMBESON_CHESTPLATE = armor("gambeson_chestplate", Content.Material.GAMBESON, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> GAMBESON_LEGGINGS = armor("gambeson_leggings", Content.Material.GAMBESON, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> GAMBESON_BOOTS = armor("gambeson_boots", Content.Material.GAMBESON, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> KNIGHT_HELMET = armor("knight_helmet", Content.Material.KNIGHT, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> KNIGHT_CHESTPLATE = armor("knight_chestplate", Content.Material.KNIGHT, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> KNIGHT_LEGGINGS = armor("knight_leggings", Content.Material.KNIGHT, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> KNIGHT_BOOTS = armor("knight_boots", Content.Material.KNIGHT, ArmorItem.Type.BOOTS);

    // ---------- Early game defenses ----------
    public static final RegistryObject<Block> SPIKE_BARRICADE = BLOCKS.register("spike_barricade",
            () -> new Content.Barricade(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> CALTROPS = BLOCKS.register("caltrops",
            () -> new Content.Caltrops(BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.METAL).noCollission().noOcclusion()));
    public static final RegistryObject<Item> SPIKE_BARRICADE_ITEM = item("spike_barricade",
            () -> new BlockItem(SPIKE_BARRICADE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CALTROPS_ITEM = item("caltrops",
            () -> new BlockItem(CALTROPS.get(), new Item.Properties()));

    // ---------- Entities ----------
    public static final RegistryObject<EntityType<Content.KnifeEntity>> KNIFE_ENTITY = ENTITIES.register("thrown_knife",
            () -> EntityType.Builder.<Content.KnifeEntity>of(Content.KnifeEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("thrown_knife"));

    public static final RegistryObject<EntityType<MedievalZombie>> PEASANT = zombie(MedievalZombie.Variant.PEASANT);
    public static final RegistryObject<EntityType<MedievalZombie>> FOOTMAN = zombie(MedievalZombie.Variant.FOOTMAN);
    public static final RegistryObject<EntityType<MedievalZombie>> PLAGUE = zombie(MedievalZombie.Variant.PLAGUE);
    public static final RegistryObject<EntityType<MedievalZombie>> KNIGHT = zombie(MedievalZombie.Variant.KNIGHT);
    public static final RegistryObject<EntityType<MedievalZombie>> WARLORD = zombie(MedievalZombie.Variant.WARLORD);

    public static List<RegistryObject<EntityType<MedievalZombie>>> zombies() {
        return List.of(PEASANT, FOOTMAN, PLAGUE, KNIGHT, WARLORD);
    }

    static {
        egg(PEASANT, "peasant_zombie", 0x6B5434, 0x4F7A45);
        egg(FOOTMAN, "footman_zombie", 0x7A2E2E, 0x4F7A45);
        egg(PLAGUE, "plague_zombie", 0x3D4A22, 0xA6C43A);
        egg(KNIGHT, "knight_zombie", 0x8A8F96, 0x4F7A45);
        egg(WARLORD, "warlord_zombie", 0x1E1A1F, 0xB8902F);

        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + ID))
                .icon(() -> new ItemStack(IRON_LONGSWORD.get()))
                .displayItems((params, output) -> TAB_ITEMS.forEach(i -> output.accept(i.get())))
                .build());
    }

    private static RegistryObject<Item> item(String name, Supplier<Item> supplier) {
        RegistryObject<Item> object = ITEMS.register(name, supplier);
        TAB_ITEMS.add(object);
        return object;
    }

    private static RegistryObject<Item> armor(String name, ArmorMaterial material, ArmorItem.Type type) {
        return item(name, () -> new ArmorItem(material, type, new Item.Properties()));
    }

    private static RegistryObject<EntityType<MedievalZombie>> zombie(MedievalZombie.Variant variant) {
        return ENTITIES.register(variant.id, () -> EntityType.Builder
                .<MedievalZombie>of((type, level) -> new MedievalZombie(type, level, variant), MobCategory.MONSTER)
                .sized(0.6F * variant.scale, 1.95F * variant.scale).clientTrackingRange(8).build(variant.id));
    }

    private static void egg(RegistryObject<EntityType<MedievalZombie>> type, String name, int back, int spots) {
        item(name + "_spawn_egg", () -> new ForgeSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    public MedievalZombies() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::spawnPlacements);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Scaling.SPEC);
        MinecraftForge.EVENT_BUS.register(Scaling.class);
    }

    private void attributes(EntityAttributeCreationEvent event) {
        for (RegistryObject<EntityType<MedievalZombie>> type : zombies()) {
            String name = type.getId().getPath();
            event.put(type.get(), MedievalZombie.Variant.byId(name).attributes().build());
        }
    }

    private void spawnPlacements(SpawnPlacementRegisterEvent event) {
        for (RegistryObject<EntityType<MedievalZombie>> type : zombies()) {
            MedievalZombie.Variant variant = MedievalZombie.Variant.byId(type.getId().getPath());
            event.register(type.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (entityType, level, reason, pos, random) ->
                            MedievalZombie.canSpawn(variant, entityType, level, reason, pos, random),
                    SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
    }
}
