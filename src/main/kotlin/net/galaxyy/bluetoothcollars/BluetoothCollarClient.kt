package net.galaxyy.bluetoothcollars

import net.fabricmc.api.ClientModInitializer
import net.galaxyy.bluetoothcollars.client.collarcrafter.CollarCrafterBERenderer
import net.galaxyy.bluetoothcollars.items.blockentities.ModBlockEntities
import net.minecraft.client.core.registries.BuiltInClientRegistries
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers
import net.minecraft.core.WritableRegistry

object BluetoothCollarClient : ClientModInitializer {
    override fun onInitializeClient() {
        BlockEntityRenderers.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER as WritableRegistry<BlockEntityRendererProvider<*, *>>, ModBlockEntities.COLLAR_CRAFTER_BE, ::CollarCrafterBERenderer)
    }
}