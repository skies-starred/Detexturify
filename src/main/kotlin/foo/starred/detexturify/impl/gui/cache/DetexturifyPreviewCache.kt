package foo.starred.detexturify.impl.gui.cache

import foo.starred.detexturify.impl.data.loader.DetexturifyItemDataInstance
import foo.starred.detexturify.impl.gui.data.VanillaTileData
import foo.starred.kontext.abstraction.client.extension.client
import foo.starred.kontext.api.item.extension.customData
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.CustomData
import kotlin.jvm.optionals.getOrNull

class DetexturifyPreviewCache() {
    private val skyblocks = HashMap<String, ItemStack>()
    private val vanillas = HashMap<String, ItemStack>()

    private val models by lazy {
        buildMap {
            val resources = client.resourceManager.listResources("items") {
                it.namespace == "hypixel_skyblock" && it.path.endsWith(".json")
            }

            for (location in resources.keys) {
                val model = location.path.removePrefix("items/").removeSuffix(".json")
                val key = model.substringAfterLast('/').uppercase()
                putIfAbsent(key, Identifier.fromNamespaceAndPath("hypixel_skyblock", model))
            }
        }
    }

    val registry: List<VanillaTileData> by lazy {
        BuiltInRegistries.ITEM.keySet().filter { it.namespace == "minecraft" }.map { it.path }.sorted().map { VanillaTileData(it, vanilla(it), Component.literal(it)) }
    }

    fun skyblock(name: String): ItemStack {
        return skyblocks.getOrPut(name) {
            if (name == "quiver_arrow") return@getOrPut Items.ARROW.defaultInstance

            val data = DetexturifyItemDataInstance.MAP[name]
            val item = data?.let { BuiltInRegistries.ITEM.getOptional(it.id).getOrNull() } ?: Items.PAPER
            val kept = !DetexturifyItemDataInstance.filter(name)
            val model = if (kept) models[name] ?: data?.id else data?.id

            ItemStack(item).apply {
                if (model != null) set(DataComponents.ITEM_MODEL, model)
                if (data?.profile != null) set(DataComponents.PROFILE, data.profile)
                if (kept && model?.namespace == "hypixel_skyblock") {
                    set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag()))
                }
            }
        }
    }

    fun vanilla(path: String): ItemStack {
        return vanillas.getOrPut(path) {
            val item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(path.removePrefix("minecraft:"))).getOrNull() ?: Items.PAPER
            item.defaultInstance
        }
    }

    fun id(stack: ItemStack?): String? {
        if (stack == null) return null
        if (stack.isEmpty) return null

        val tag = stack.customData() ?: return null
        if (tag.contains("quiver_arrow")) return "quiver_arrow"

        val raw = tag.getString("id").getOrNull() ?: return null
        return raw.replace(':', '-')
    }

    fun configured(name: String): Boolean {
        if (name in DetexturifyItemDataInstance.WHITELIST.value) return true
        if (name in DetexturifyItemDataInstance.BLACKLIST.value) return true

        return name in DetexturifyItemDataInstance.REPLACEMENTS.value
    }

    fun invalidate(name: String) {
        skyblocks.remove(name)
    }

    fun clear() {
        skyblocks.clear()
    }
}
