package foo.starred.detexturify.impl.gui.pane.impl

import foo.starred.detexturify.config.impl.DetexturifyConfig
import foo.starred.detexturify.impl.data.loader.DetexturifyItemDataInstance
import foo.starred.detexturify.impl.gui.cache.DetexturifyPreviewCache
import foo.starred.detexturify.impl.gui.data.VanillaTileData
import foo.starred.detexturify.impl.gui.pane.base.AbstractGuiPane
import foo.starred.detexturify.impl.gui.screen.DetexturifyItemsScreen
import foo.starred.detexturify.impl.gui.scroll.GuiScrollArea
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import foo.starred.kontext.abstraction.text.generic.MinecraftFont
import foo.starred.kontext.abstraction.text.renderer.MinecraftFontRenderer
import foo.starred.kontext.api.format.extension.component.literal
import kotlin.math.ceil
import kotlin.math.floor

//~ if >= 26.4 'renderer.RenderPipelines' -> 'gui.GuiPipeline'
import net.minecraft.client.renderer.RenderPipelines

class InspectorPane(
    private val cache: DetexturifyPreviewCache,
    private val current: () -> String?,
    private val edit: (String) -> Unit
) : AbstractGuiPane {
    private val slot = Identifier.withDefaultNamespace("container/slot")
    private val area = GuiScrollArea()

    private val lookup = EditBox(MinecraftFont.instance, 100, 20, "Vanilla".literal()).apply {
        setHint("Search vanilla items...".literal())
        setResponder { filter() }
    }

    private var tiles: List<VanillaTileData> = emptyList()
    private var rows = 0
    private var columns = 1

    private var x1 = 0
    private var y1 = 0
    private var w1 = 0
    private var h1 = 0

    private var icon: ItemStack = ItemStack.EMPTY
    private var replacement: ItemStack? = null
    private var replaced: String? = null

    private var heading = ""
    private var summary = ""
    private var caption = ""

    private var tint = 0xFFA0A0A0.toInt()

    private lateinit var toggle: Button
    private lateinit var reset: Button
    private lateinit var clear: Button

    override fun init(register: (AbstractWidget) -> Unit) {
        toggle = Button.builder(Component.empty()) {
            val target = current() ?: return@builder
            val list = if (DetexturifyConfig.filterType == WHITELIST) DetexturifyItemDataInstance.WHITELIST else DetexturifyItemDataInstance.BLACKLIST

            list.update {
                if (target !in list.value) add(target) else remove(target)
            }

            edit(target)
        }.size(80, 20).build()

        reset = Button.builder("Reset".literal()) {
            val target = current() ?: return@builder

            DetexturifyItemDataInstance.WHITELIST.update { remove(target) }
            DetexturifyItemDataInstance.BLACKLIST.update { remove(target) }
            DetexturifyItemDataInstance.REPLACEMENTS.update { remove(target) }

            edit(target)
        }.size(42, 20).build()

        clear = Button.builder("Clear".literal()) {
            val target = current() ?: return@builder

            DetexturifyItemDataInstance.REPLACEMENTS.update { remove(target) }
            edit(target)
        }.size(40, 20).build()

        register(toggle)
        register(reset)
        register(clear)
        register(lookup)
    }

    override fun layout(x0: Int, y0: Int, w0: Int, h0: Int) {
        x1 = x0
        y1 = y0
        w1 = w0
        h1 = h0

        val right = x0 + w0
        val row = y0 + 44

        clear.setPosition(right - 40, row)
        clear.setSize(40, 20)

        reset.setPosition(right - 86, row)
        reset.setSize(42, 20)

        toggle.setPosition(right - 170, row)
        toggle.setSize(80, 20)

        lookup.setPosition(x0, y0 + 68)
        lookup.setSize(w0, 20)

        area.bounds(x0, y0 + 94, w0, (h0 - 94).coerceAtLeast(40))
        columns = ((area.w0 - 8) / 22).coerceAtLeast(1)
        rows = ceil(tiles.size / columns.toDouble()).toInt()
        area.clamp(total())

        if (::toggle.isInitialized) {
            sync()
        }
    }

    override fun background(graphics: GuiGraphicsExtractor) {
        if (current() != null) {
            area.surface(graphics)
        }
    }

    override fun render(graphics: GuiGraphicsExtractor, x0: Int, y0: Int) {
        if (current() == null) {
            MinecraftFontRenderer.extract(graphics, "Select an item to configure", x1 + w1 / 2, y1 + h1 / 2 - 4, color = 0xFFA0A0A0.toInt(), center = true)
            return
        }

        //~ if >= 26.4 'RenderPipelines.GUI_TEXTURED' -> 'GuiPipeline.TEXTURED'
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, slot, x1, y1, 38, 38)
        scale(graphics, icon, x1 + 3, y1 + 3)

        val info = replacement?.let {
            MinecraftFontRenderer.extract(graphics, "→", x1 + 45, y1 + 15, color = 0xFFA0A0A0.toInt(), center = true)
            //~ if >= 26.4 'RenderPipelines.GUI_TEXTURED' -> 'GuiPipeline.TEXTURED'
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, slot, x1 + 52, y1, 38, 38)

            scale(graphics, it, x1 + 55, y1 + 3)
            x1 + 98
        } ?: (x1 + 46)

        MinecraftFontRenderer.extract(graphics, heading, info, y1 + 6)
        MinecraftFontRenderer.extract(graphics, summary, info, y1 + 20, color = tint)
        if (caption.isNotEmpty()) MinecraftFontRenderer.extract(graphics, caption, x1, y1 + 50)

        val total = total()
        val content = area.content(total)
        val within = area.contains(x0.toDouble(), y0.toDouble(), content)

        graphics.enableScissor(area.x0, area.y0, area.x0 + area.w0, area.y0 + area.h0)

        if (tiles.isEmpty()) {
            MinecraftFontRenderer.extract(graphics, "No matching items", area.x0 + content / 2, area.y0 + area.h0 / 2 - 4, color = 0xFFA0A0A0.toInt(), center = true)
        }

        val first = floor(area.offset / 22.0).toInt().coerceAtLeast(0)
        val last = ceil((area.offset + area.h0) / 22.0).toInt().coerceAtMost(rows - 1)

        var tip: Component? = null
        for (index in first * columns until minOf((last + 1) * columns, tiles.size)) {
            val tile = tiles[index]
            val left = area.x0 + 2 + index % columns * 22
            val top = (area.y0 + 2 + index / columns * 22 - area.offset).toInt()
            val hovered = within && x0 in left until left + 20 && y0 in top until top + 20

            //~ if >= 26.4 'RenderPipelines.GUI_TEXTURED' -> 'GuiPipeline.TEXTURED'
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, slot, left, top, 20, 20)
            graphics.item(tile.icon, left + 2, top + 2)

            when {
                tile.path == replaced -> graphics.outline(left, top, 20, 20, 0xFF55FF55.toInt())
                hovered -> graphics.outline(left, top, 20, 20, -1)
            }

            if (hovered) {
                tip = tile.tip
            }
        }

        graphics.disableScissor()
        area.scrollbar(graphics, total)

        tip?.let {
            graphics.setTooltipForNextFrame(MinecraftFont.instance, it, x0, y0)
        }
    }

    override fun scroll(x0: Double, y0: Double, amount: Double): Boolean {
        if (current() == null) return false

        return area.wheel(x0, y0, amount, total())
    }

    override fun click(x0: Double, y0: Double): Boolean {
        val target = current() ?: return false
        val total = total()

        if (area.hit(x0, y0, total)) return true
        if (!area.contains(x0, y0, area.content(total))) return false

        val column = ((x0 - area.x0 - 2) / 22.0).toInt()
        if (column !in 0 until columns) return false

        val row = ((y0 - area.y0 - 2 + area.offset) / 22.0).toInt()
        val index = row * columns + column
        if (index !in tiles.indices) return false
        if (x0 > area.x0 + 2 + column * 22.0 + 20.0) return false
        if (y0 > area.y0 + 2 + row * 22.0 - area.offset + 20.0) return false

        DetexturifyItemDataInstance.REPLACEMENTS.update { put(target, tiles[index].path) }
        edit(target)

        return true
    }

    override fun drag(y0: Double): Boolean {
        return area.drag(y0, total())
    }

    override fun release() {
        area.release()
    }

    fun filter() {
        val query = lookup.value.trim()

        tiles = if (query.isEmpty()) cache.registry else cache.registry.filter { it.path.contains(query, true) }
        rows = ceil(tiles.size / columns.toDouble()).toInt()
        area.reset()
    }

    fun sync() {
        val target = current()
        val shown = target != null
        //~ if >= 26.4 '.visible = shown' -> '.setVisible(shown)'
        toggle.visible = shown
        //~ if >= 26.4 '.visible = shown' -> '.setVisible(shown)'
        reset.visible = shown
        //~ if >= 26.4 '.visible = shown' -> '.setVisible(shown)'
        clear.visible = shown
        //~ if >= 26.4 '.visible = shown' -> '.setVisible(shown)'
        lookup.visible = shown

        if (target == null) {
            return
        }

        when (DetexturifyConfig.filterType) {
            WHITELIST -> {
                toggle.message = (if (target in DetexturifyItemDataInstance.WHITELIST.value) "Whitelist: On" else "Whitelist: Off").literal()
                toggle.setTooltip(Tooltip.create("Keep Hypixel's texture for this item".literal()))
            }

            else -> {
                toggle.message = (if (target in DetexturifyItemDataInstance.BLACKLIST.value) "Blacklist: On" else "Blacklist: Off").literal()
                toggle.setTooltip(Tooltip.create("Remove Hypixel's texture for this item".literal()))
            }
        }

        reset.active = cache.configured(target)
        clear.active = target in DetexturifyItemDataInstance.REPLACEMENTS.value

        icon = cache.skyblock(target)
        replaced = DetexturifyItemDataInstance.REPLACEMENTS.value[target]
        replacement = replaced?.let(cache::vanilla)

        val info = if (replacement != null) x1 + 98 else x1 + 46
        val room = (x1 + w1 - info).coerceAtLeast(30)
        heading = DetexturifyItemsScreen.truncate(target, room)
        summary = DetexturifyItemsScreen.truncate(status(target), room)
        tint = tone(target)

        val text = if (replaced != null) "Replace: $replaced" else "Vanilla Replacement"
        val space = w1 - 176
        caption = if (space >= 24) DetexturifyItemsScreen.truncate(text, space) else ""
    }

    private fun scale(graphics: GuiGraphicsExtractor, stack: ItemStack, x1: Int, y1: Int) {
        graphics.pose().pushMatrix()
        graphics.pose().translate(x1.toFloat(), y1.toFloat())
        graphics.pose().scale(2f, 2f)
        graphics.item(stack, 0, 0)
        graphics.pose().popMatrix()
    }

    private fun total(): Int {
        if (tiles.isEmpty()) return 0

        return rows * 22 + 4
    }

    private fun status(name: String): String {
        val path = DetexturifyItemDataInstance.REPLACEMENTS.value[name]
        if (path != null) return "Replaced -> $path"
        if (!DetexturifyItemDataInstance.filter(name)) return "Hypixel texture"

        return "Vanilla model"
    }

    private fun tone(name: String): Int {
        if (name in DetexturifyItemDataInstance.REPLACEMENTS.value) return 0xFFFFAA00.toInt()
        if (!DetexturifyItemDataInstance.filter(name)) return 0xFF55FF55.toInt()

        return 0xFFA0A0A0.toInt()
    }
}
