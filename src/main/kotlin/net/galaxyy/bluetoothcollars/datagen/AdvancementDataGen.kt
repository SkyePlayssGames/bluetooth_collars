package net.galaxyy.bluetoothcollars.datagen

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider
import net.galaxyy.bluetoothcollars.BluetoothCollars.MOD_ID
import net.galaxyy.bluetoothcollars.BluetoothCollars.id
import net.galaxyy.bluetoothcollars.events.CollarActivateTrigger
import net.galaxyy.bluetoothcollars.events.CollarCrafterCraftTrigger
import net.galaxyy.bluetoothcollars.events.TrinketEquipTrigger
import net.galaxyy.bluetoothcollars.items.ModBlocks
import net.galaxyy.bluetoothcollars.items.ModItems
import net.galaxyy.bluetoothcollars.datagen.tag.ModItemTags
import net.galaxyy.bluetoothcollars.events.SnapTrigger
import net.minecraft.advancements.Advancement
import net.minecraft.advancements.AdvancementHolder
import net.minecraft.advancements.AdvancementRewards
import net.minecraft.advancements.AdvancementType
import net.minecraft.advancements.predicates.ItemPredicate
import net.minecraft.advancements.triggers.InventoryChangeTrigger
import net.minecraft.core.HolderLookup
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.Item
import net.minecraft.world.item.enchantment.Enchantment
import java.util.concurrent.CompletableFuture
import java.util.function.Consumer

class AdvancementDataGen(output: FabricPackOutput, registryLookup: CompletableFuture<HolderLookup.Provider>) : FabricAdvancementProvider(output, registryLookup) {
    override fun generateAdvancement(
        registryLookup: HolderLookup.Provider,
        consumer: Consumer<AdvancementHolder>
    ) {
        val itemLookup: HolderLookup.RegistryLookup<Item> = registryLookup.lookupOrThrow(Registries.ITEM)
        val enchantmentLookup: HolderLookup.RegistryLookup<Enchantment> = registryLookup.lookupOrThrow(Registries.ENCHANTMENT)

        val collarSomeone: AdvancementHolder = Advancement.Builder.advancement()
            .display(
                ModItems.TIED_DOWN_REMOTE,
                Component.translatable("advancement.$MOD_ID.collar_someone.name"),
                Component.translatable("advancement.$MOD_ID.collar_someone.description"),
                AdvancementType.TASK,
                true, true, false
            )
            .addCriterion("collar_someone", InventoryChangeTrigger.TriggerInstance.hasItems(
                ItemPredicate.Builder.item().of(itemLookup, ModItemTags.REMOTES).build())
            )
            .parent(createPlaceholder(Identifier.withDefaultNamespace("husbandry/root")))
            .save(consumer, id("collar_someone"))


        val getCollared: AdvancementHolder = Advancement.Builder.advancement()
            .display(
                ModItems.TIED_DOWN_COLLAR,
                Component.translatable("advancement.$MOD_ID.get_collared.name"),
                Component.translatable("advancement.$MOD_ID.get_collared.description"),
                AdvancementType.TASK,
                true, true, false
            )
            .addCriterion("get_collared", TrinketEquipTrigger.TriggerInstance.hasItem(
                ItemPredicate.Builder.item().of(itemLookup, ModItemTags.COLLARS).build())
            )
            .parent(createPlaceholder(Identifier.withDefaultNamespace("husbandry/root")))
            .save(consumer, id("get_collared"))


        val experimental: AdvancementHolder = Advancement.Builder.advancement()
            .display(
                ModItems.TINY_COLLAR,
                Component.translatable("advancement.$MOD_ID.experimental.name"),
                Component.translatable("advancement.$MOD_ID.experimental.description"),
                AdvancementType.GOAL,
                true, true, false
            )
            .addCriterion("tied_down_collar", CollarActivateTrigger.TriggerInstance.ofItem(
                ModItems.TIED_DOWN_COLLAR
            ))
            .addCriterion("clumsy_collar", CollarActivateTrigger.TriggerInstance.ofItem(
                ModItems.CLUMSY_COLLAR
            ))
            .addCriterion("crawl_collar", CollarActivateTrigger.TriggerInstance.ofItem(
                ModItems.CRAWL_COLLAR
            ))
            .addCriterion("paw_collar", CollarActivateTrigger.TriggerInstance.ofItem(
                ModItems.PAW_COLLAR
            ))
            .addCriterion("tiny_collar", CollarActivateTrigger.TriggerInstance.ofItem(
                ModItems.TINY_COLLAR
            ))
            .addCriterion("blinding_collar", CollarActivateTrigger.TriggerInstance.ofItem(
                ModItems.BLINDING_COLLAR
            ))
            .addCriterion("frozen_collar", CollarActivateTrigger.TriggerInstance.ofItem(
                ModItems.FROZEN_COLLAR
            ))
            .parent(getCollared)
            .rewards(AdvancementRewards.Builder.experience(50))
            .save(consumer, id("experimental"))

        val upgrading: AdvancementHolder = Advancement.Builder.advancement()
            .display(
                ModBlocks.COLLAR_CRAFTER.asItem(),
                Component.translatable("advancement.$MOD_ID.upgrading.name"),
                Component.translatable("advancement.$MOD_ID.upgrading.description"),
                AdvancementType.TASK,
                true, true, false
            )
            .addCriterion("collar_crafter", CollarCrafterCraftTrigger.TriggerInstance.create())
            .parent(getCollared)
            .save(consumer, id("upgrading"))

        val snap: AdvancementHolder = Advancement.Builder.advancement()
            .display(
                ModItems.OMNI_REMOTE,
                Component.translatable("advancement.$MOD_ID.snap.name"),
                Component.translatable("advancement.$MOD_ID.snap.description"),
                AdvancementType.GOAL,
                true, true, false
            )
            .addCriterion("snap", SnapTrigger.TriggerInstance.create())
            .parent(collarSomeone)
            .rewards(AdvancementRewards.Builder.experience(50))
            .save(consumer, id("snap"))
    }
}