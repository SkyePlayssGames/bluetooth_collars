package net.galaxyy.bluetoothcollars.items.custom

import com.mojang.serialization.MapCodec
import net.galaxyy.bluetoothcollars.datagen.tag.ModItemTags
import net.galaxyy.bluetoothcollars.items.ModBlocks
import net.galaxyy.bluetoothcollars.items.blockentities.CollarCrafterBE
import net.minecraft.core.Holder
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponentPatch
import net.minecraft.core.component.DataComponents
import net.minecraft.core.component.PatchedDataComponentMap
import net.minecraft.core.dispenser.BlockSource
import net.minecraft.core.dispenser.DispenseBehavior
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.data.DispenseBehaviors
import net.minecraft.server.packs.resources.PreparableReloadListener
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.ResourceManagerReloadListener
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.level.ItemLike
import net.minecraft.world.level.block.DispenserBlock
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor

class UpgradeTemplate(properties: Properties) : Item(properties
    .component(DataComponents.DISPENSE_BEHAVIOR, Holder.Direct(listOf(
        DispenserBehaviour()), DataComponentMap.EMPTY
    ))
) {
    var baseItem: ItemLike? = null
    var baseTag: TagKey<Item>? = null
    var patch: DataComponentPatch? = null

    constructor(properties: Properties, base: ItemLike, patch: DataComponentPatch) : this(properties) {
        this.baseItem = base
        this.patch = patch
    }

    constructor(properties: Properties, base: TagKey<Item>, patch: DataComponentPatch) : this(properties) {
        this.baseTag = base
        this.patch = patch
    }

    init {
        ALL.add(this)
    }

    companion object {
        val ALL: ArrayList<UpgradeTemplate> = arrayListOf()
    }

    class DispenserBehaviour : DispenseBehavior {
        override fun execute(
            source: BlockSource,
            dispensed: ItemStack
        ): DispenseBehavior.DispenseResult {
            val pos = source.pos.relative(source.state.getValue(DispenserBlock.FACING))
            if (source.level.getBlockState(pos).`is`(ModBlocks.COLLAR_CRAFTER) && source.level.getBlockEntity(pos) is CollarCrafterBE) {
                val success = (source.level.getBlockEntity(pos) as CollarCrafterBE).tryCraft(dispensed)
                if (success) {
                    dispensed.count -= 1
                    return DispenseBehavior.DispenseResult.success(dispensed)
                }
            }
            return DispenseBehavior.DispenseResult.failure()
        }

        override fun codec(): MapCodec<out DispenseBehavior> {
            return MAP_CODEC
        }

        companion object {
            val INSTANCE = DispenserBehaviour()
            val MAP_CODEC = MapCodec.unit(INSTANCE)
        }
    }
}