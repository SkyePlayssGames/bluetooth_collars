package net.galaxyy.bluetoothcollars.items.collars

import eu.pb4.trinkets.api.SlotAttributes
import eu.pb4.trinkets.api.TrinketSlotAccess
import eu.pb4.trinkets.api.TrinketsApi
import eu.pb4.trinkets.api.callback.TrinketCallback
import net.galaxyy.bluetoothcollars.BluetoothCollars.MOD_ID
import net.galaxyy.bluetoothcollars.datagen.tag.ModItemTags
import net.galaxyy.bluetoothcollars.events.ModTriggers
import net.galaxyy.bluetoothcollars.gamerules.ModGameRules
import net.galaxyy.bluetoothcollars.items.ModItems
import net.galaxyy.bluetoothcollars.items.itemdata.ModDataComponents
import net.galaxyy.bluetoothcollars.items.itemdata.OwnerDataComponent
import net.galaxyy.bluetoothcollars.sounds.ModSounds
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.core.Holder
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import java.util.UUID
import java.util.function.BiConsumer
import kotlin.collections.set

abstract class AbstractCollar(properties: Properties, val key: ResourceKey<Item>) : Item(
    properties
        .component(ModDataComponents.OWNER, OwnerDataComponent(listOf()))
        .stacksTo(1)
), TrinketCallback {
    val necklaceSlotModifier: Holder<Attribute> = SlotAttributes.createAttributeForSlot("chest/necklace")

    abstract fun rightClick(player: Player, level: Level, blockPos: BlockPos?, collar: ItemStack, pet: ServerPlayer): InteractionResult

    open fun shiftRightClick(player: Player, level: Level, blockPos: BlockPos?, collar: ItemStack, pet: ServerPlayer): InteractionResult {
        return rightClick(player, level, blockPos, collar, pet)
    }

    open fun tickPlayer(collar: ItemStack, player: ServerPlayer) {
        if (collar.get(ModDataComponents.BELL)?.bell == true &&
            player.random.nextInt(60_000_000) / 1_000_000 < player.knownSpeed.length() * 5
        ) {
            player.level().playSound(null, player.blockPosition(),
                ModSounds.BELL, SoundSource.PLAYERS, 0.7f, 1f
            )
        }
    }

    override fun onCraftedBy(itemStack: ItemStack, player: Player) {
        super.onCraftedBy(itemStack, player)
        itemStack.set(ModDataComponents.OWNER, OwnerDataComponent(listOf(player.uuid)))
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        if (level.isClientSide) return super.use(level, player, hand)
        if (!player.isShiftKeyDown) return super.use(level, player, hand)
        val itemStack: ItemStack = player.getItemInHand(hand)
        if (itemStack.get(ModDataComponents.OWNER_ALL)?.bool == true) return InteractionResult.PASS
        val ownersList: List<UUID> = itemStack.get(ModDataComponents.OWNER)!!.list
        if (!ownersList.contains(player.uuid)) {
            val owners: ArrayList<UUID> = if (ownersList.isEmpty()) ArrayList() else ArrayList(ownersList)
            owners.add(player.uuid)
            itemStack.set(ModDataComponents.OWNER, OwnerDataComponent(owners.distinct()))
            return InteractionResult.SUCCESS_SERVER
        } else {
            return InteractionResult.PASS
        }
    }

    override fun forEachTrinketModifier(
        stack: ItemStack,
        slot: TrinketSlotAccess,
        entity: LivingEntity,
        slotIdentifier: Identifier,
        consumer: BiConsumer<Holder<Attribute>, AttributeModifier>
    ) {
        if (stack.get(ModDataComponents.EXTRA_COLLAR) == true) consumer.accept(this.necklaceSlotModifier, AttributeModifier(
            slotIdentifier.withSuffix("bluetooth_collars/collar"), 1.0, AttributeModifier.Operation.ADD_VALUE
        ))
    }

    abstract class Remote<T : AbstractCollar>(val collar: Class<T>, properties: Properties) : Item(properties
        .stacksTo(1)
    ) {
        override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
            val bhr: BlockHitResult = level.clip(ClipContext(
                player.eyePosition,
                player.eyePosition.add(player.getViewVector(1f).scale(Player.DEFAULT_BLOCK_INTERACTION_RANGE.toDouble())),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player))
            return if (bhr.type == HitResult.Type.BLOCK)
                runRemoteCode(level, player, hand, BlockPos.containing(bhr.location))
            else runRemoteCode(level, player, hand, null)
        }

        private fun runRemoteCode(level: Level, player: Player?, hand: InteractionHand, blockPos: BlockPos?): InteractionResult {
            if (level.isClientSide) return InteractionResult.PASS
            var result: InteractionResult = InteractionResult.PASS

            findCollars(level as ServerLevel, player?.blockPosition(), player, player?.getItemInHand(hand)).forEach { pair ->
                if (player!!.isShiftKeyDown) result = if ((pair.key.item as AbstractCollar).shiftRightClick(
                        player, level, blockPos,
                        pair.key, pair.value
                    ) == InteractionResult.SUCCESS_SERVER) InteractionResult.SUCCESS_SERVER else result
                else result = if ((pair.key.item as AbstractCollar).rightClick(player, level, blockPos, pair.key, pair.value) == InteractionResult.SUCCESS_SERVER) InteractionResult.SUCCESS_SERVER else result
            }
            return result
        }

        fun findCollars(level: ServerLevel, blockPos: BlockPos?, player: Player?, remote: ItemStack?): HashMap<ItemStack, ServerPlayer> {
            val result: HashMap<ItemStack, ServerPlayer> = HashMap()
            if (blockPos == null || player == null) return result

            val clickerRange: Double = getRemoteRange(level, remote)
            val playersTriggered: ArrayList<Player> = arrayListOf()
            var itemsTriggered: Set<Item> = setOf()

            level.getEntitiesOfClass(Player::class.java, AABB(blockPos).inflate(clickerRange)).forEach { pet ->
                TrinketsApi.getAttachment(pet).forEach { _, item ->
                    if (shouldTrigger(item, player)) {
                        itemsTriggered = doMultipleTimesPerPlayerEvents(result, item, pet, itemsTriggered)
                        if (pet !in playersTriggered) doOncePerPlayerEvents(pet, level, playersTriggered)
                    }
                }
            }

            triggerSnapAdvancement(player, itemsTriggered)

            return result
        }

        fun getRemoteRange(level: ServerLevel, remote: ItemStack?): Double {
            return level.gameRules.get(ModGameRules.CLICKER_RANGE).toDouble() *
                    (if (remote?.get(ModDataComponents.DOUBLE_RANGE)?.bool == true) 2 else 1)
        }

        fun triggerSnapAdvancement(player: Player, itemsTriggered: Set<Item>) {
            if (BuiltInRegistries.ITEM.get(ModItemTags.COLLARS).get().all { item ->
                    item.value() in itemsTriggered
                }) {
                ModTriggers.SNAP_TRIGGER.trigger(player as ServerPlayer)
            }
        }

        fun triggerExperimentalAdvancement(pet: Player, item: ItemStack) {
            ModTriggers.COLLAR_ACTIVATE_TRIGGER.trigger(pet as ServerPlayer, item)
        }

        fun doOncePerPlayerEvents(pet: Player, level: ServerLevel, playersTriggered: ArrayList<Player>) {
            pet.sendOverlayMessage(Component.translatable("$MOD_ID.overlay.click"))
            level.playSound(null, pet.blockPosition(), ModSounds.CLICK, SoundSource.PLAYERS, 1f, 1f)
            playersTriggered.add(pet)
        }

        fun doMultipleTimesPerPlayerEvents(result: HashMap<ItemStack, ServerPlayer>, item: ItemStack, pet: Player, itemsTriggered: Set<Item>): Set<Item> {
            result[item] = pet as ServerPlayer
            triggerExperimentalAdvancement(pet, item)
            return itemsTriggered + item.item
        }

        fun shouldTrigger(item: ItemStack, player: Player): Boolean {
            return collar.isInstance(item.item) && (item.get(ModDataComponents.OWNER)?.list?.contains(player.uuid) == true || item.get(ModDataComponents.OWNER_ALL)?.bool == true)
        }
    }

    class OmniRemote(properties: Properties) : Remote<AbstractCollar>(AbstractCollar::class.java, properties)
}