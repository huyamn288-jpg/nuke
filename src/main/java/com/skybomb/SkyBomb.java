package com.skybomb;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class SkyBomb implements ModInitializer {
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("skybomb", path);
    }

    @Override
    public void onInitialize() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id("remote"));
        Item remote = Registry.register(BuiltInRegistries.ITEM, key,
                new RemoteItem(new Item.Properties().setId(key).stacksTo(1)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(out -> out.accept(remote));
        PayloadTypeRegistry.clientboundPlay().register(BlastPayload.TYPE, BlastPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> Strikes.tick());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Strikes.clear());
    }
}
