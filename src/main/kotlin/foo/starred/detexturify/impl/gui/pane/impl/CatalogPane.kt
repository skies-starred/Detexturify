package foo.starred.detexturify.impl.gui.pane.impl

import foo.starred.detexturify.config.impl.DetexturifyConfig
import foo.starred.detexturify.impl.data.loader.DetexturifyItemDataInstance
import foo.starred.detexturify.impl.gui.cache.DetexturifyPreviewCache
import foo.starred.detexturify.impl.gui.data.CatalogEntryData
import foo.starred.detexturify.impl.gui.pane.base.AbstractGuiPane
import foo.starred.detexturify.impl.gui.screen.DetexturifyItemsScreen
import foo.starred.detexturify.impl.gui.scroll.GuiScrollArea
import foo.starred.kontext.abstraction.client.extension.client
import foo.starred.kontext.abstraction.text.generic.MinecraftFont
import foo.starred.kontext.abstraction.text.measurer.MinecraftFontMeasurer
import foo.starred.kontext.abstraction.text.renderer.MinecraftFontRenderer
import foo.starred.kontext.api.format.extension.component.literal
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.network.chat.Component
import kotlin.math.ceil
import kotlin.math.floor

class CatalogPane(
    private val cache: DetexturifyPreviewCache,
    private val current: () -> String?,
    private val select: (String) -> Unit
) : AbstractGuiPane {
    private val area = GuiScrollArea()

    private var full = true
    private var entries: List<CatalogEntryData> = emptyList()

    private lateinit var scope: Button
    private lateinit var held: Button

    val search = EditBox(MinecraftFont.instance, 100, 20, "Search".literal()).apply {
        setHint("Search SkyBlock items...".literal())
        setResponder { refresh() }
    }

    override fun init(register: (AbstractWidget) -> Unit) {
        scope = Button.builder(Component.empty()) {
            full = !full
            refresh()
            sync()
        }.size(68, 20).tooltip(Tooltip.create("Switch between all SkyBlock items and configured items".literal())).build()

        held = Button.builder("Held".literal()) {
            val target = cache.id(client.player?.mainHandItem) ?: return@builder

            if (!cache.configured(target)) {
                full = true
            }

            refresh()
            select(target)
        }.size(42, 20).build()

        register(search)
        register(scope)
        register(held)
    }

    override fun layout(x0: Int, y0: Int, w0: Int, h0: Int) {
        val field = (w0 - 118).coerceAtLeast(60)

        search.setPosition(x0, y0)
        search.setSize(field, 20)
        scope.setPosition(x0 + field + 4, y0)
        held.setPosition(x0 + field + 76, y0)

        area.bounds(x0, y0 + 26, w0, (h0 - 26).coerceAtLeast(40))

        if (entries.isNotEmpty()) {
            refresh(true)
        }

        if (::scope.isInitialized) {
            sync()
        }
    }

    override fun background(graphics: GuiGraphicsExtractor) {
        area.surface(graphics)
    }

    override fun render(graphics: GuiGraphicsExtractor, x0: Int, y0: Int) {
        val total = entries.size * 22
        val content = area.content(total)
        val within = area.contains(x0.toDouble(), y0.toDouble(), content)
        val selected = current()

        graphics.enableScissor(area.x0, area.y0, area.x0 + area.w0, area.y0 + area.h0)

        if (entries.isEmpty()) {
            MinecraftFontRenderer.extract(graphics, if (search.value.isBlank() && !full) "No configured items" else "No matching items", area.x0 + content / 2, area.y0 + (area.h0 - MinecraftFontMeasurer.height) / 2, color = 0xFFA0A0A0.toInt(), center = true)
        }

        val first = floor(area.offset / 22.0).toInt().coerceAtLeast(0)
        val last = ceil((area.offset + area.h0) / 22.0).toInt().coerceAtMost(entries.size - 1)

        for (index in first..last) {
            val entry = entries[index]
            val top = (area.y0 + index * 22 - area.offset).toInt()
            val active = entry.name == selected
            val hovered = within && y0 in top until top + 22

            if (active || hovered) {
                graphics.fill(area.x0 + 1, top + 1, area.x0 + content - 1, top + 21, if (active) 0xFF000000.toInt() else 0x40000000)
                graphics.outline(area.x0 + 1, top + 1, content - 2, 20, if (active) -1 else 0xFF808080.toInt())
            }

            graphics.item(entry.icon, area.x0 + 4, top + 3)

            entry.tag?.let {
                MinecraftFontRenderer.extract(graphics, it, entry.x0, top + 7)
            }

            entry.replacement?.let {
                graphics.item(it, entry.x1, top + 3)
            }

            MinecraftFontRenderer.extract(graphics, entry.label, area.x0 + 24, top + 7, color = if (active) -1 else 0xFFE0E0E0.toInt())
        }

        graphics.disableScissor()
        area.scrollbar(graphics, total)
    }

    override fun scroll(x0: Double, y0: Double, amount: Double): Boolean {
        return area.wheel(x0, y0, amount, entries.size * 22)
    }

    override fun click(x0: Double, y0: Double): Boolean {
        val total = entries.size * 22
        if (area.hit(x0, y0, total)) return true
        if (!area.contains(x0, y0, area.content(total))) return false

        val index = ((y0 - area.y0 + area.offset) / 22.0).toInt()
        if (index !in entries.indices) return false

        select(entries[index].name)
        return true
    }

    override fun drag(y0: Double): Boolean {
        return area.drag(y0, entries.size * 22)
    }

    override fun release() {
        area.release()
    }

    fun refresh(preserve: Boolean = false) {
        val query = search.value.trim()
        val known = buildSet {
            addAll(DetexturifyItemDataInstance.WHITELIST.value)
            addAll(DetexturifyItemDataInstance.BLACKLIST.value)
            addAll(DetexturifyItemDataInstance.REPLACEMENTS.value.keys)
        }

        val names =
            if (query.isEmpty() && !full) known.sorted()
            else (DetexturifyItemDataInstance.MAP.keys + known).distinct().filter { query.isEmpty() || it.contains(query, true) }.sorted()

        val content = area.content(names.size * 22)
        val whitelist = DetexturifyConfig.filterType == WHITELIST
        val badge = MinecraftFontMeasurer.width(if (whitelist) "§aWhitelisted" else "§cBlacklisted")

        entries = names.map { name ->
            var cursor = area.x0 + content - 4
            val tag = when {
                whitelist && name in DetexturifyItemDataInstance.WHITELIST.value -> "§aWhitelisted"
                !whitelist && name in DetexturifyItemDataInstance.BLACKLIST.value -> "§cBlacklisted"
                else -> null
            }

            if (tag != null) cursor -= badge + 4
            val x1 = if (tag != null) cursor + 2 else 0

            val item = DetexturifyItemDataInstance.REPLACEMENTS.value[name]?.let(cache::vanilla)
            if (item != null) cursor -= 18
            val x2 = if (item != null) cursor else 0

            CatalogEntryData(name, cache.skyblock(name), DetexturifyItemsScreen.truncate(name, (cursor - area.x0 - 26).coerceAtLeast(24)), tag, x1, item, x2)
        }

        if (!preserve) area.reset()
        area.clamp(entries.size * 22)
    }

    fun sync() {
        scope.message = (if (full) "All" else "Configured").literal()

        val item = cache.id(client.player?.mainHandItem)
        held.active = item != null
        held.setTooltip(if (item == null) Tooltip.create("Hold a SkyBlock item".literal()) else null)
    }

    fun first(): String? {
        return entries.firstOrNull()?.name
    }
}
