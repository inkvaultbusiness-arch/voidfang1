package ink.voidfang;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public class Voidfang implements ModInitializer {
    public static Item KATANA;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("voidfang", path);
    }

    @Override
    public void onInitialize() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id("void_katana"));
        KATANA = Registry.register(BuiltInRegistries.ITEM, key,
                new KatanaItem(new Item.Properties().setId(key).sword(ToolMaterial.NETHERITE, 4f, -2.2f).fireResistant()));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(out -> out.accept(KATANA));
        Net.register();
        Ultimate.register();
    }
}
