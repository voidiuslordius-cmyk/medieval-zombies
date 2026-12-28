package com.hollowcompanions;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(HollowCompanions.ID)
public class HollowCompanions {
    public static final String ID = "hollowcompanions";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<EntityType<Companion>> BRYN = ENTITIES.register("bryn",
            () -> EntityType.Builder.<Companion>of(Companion::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F).clientTrackingRange(10).build("bryn"));

    public static final RegistryObject<Item> BRYN_EGG = ITEMS.register("bryn_spawn_egg",
            () -> new ForgeSpawnEggItem(BRYN, 0xE5A823, 0x3A2A18, new Item.Properties()));

    public static final RegistryObject<MenuType<CompanionMenu>> MENU = MENUS.register("companion",
            () -> IForgeMenuType.create((id, inventory, buffer) -> new CompanionMenu(id, inventory, buffer.readVarInt())));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + ID))
                .icon(() -> new ItemStack(BRYN_EGG.get()))
                .displayItems((params, output) -> output.accept(BRYN_EGG.get()))
                .build());
    }

    public HollowCompanions() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        bus.addListener(this::attributes);
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(BRYN.get(), Companion.createAttributes().build());
    }
}
