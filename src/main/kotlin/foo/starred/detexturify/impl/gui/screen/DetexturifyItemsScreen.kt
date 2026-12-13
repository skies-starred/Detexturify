package foo.starred.detexturify.impl.gui.screen

import foo.starred.detexturify.impl.gui.cache.DetexturifyPreviewCache
import foo.starred.detexturify.impl.gui.pane.base.AbstractGuiPane
import foo.starred.detexturify.impl.gui.pane.impl.CatalogPane
import foo.starred.detexturify.impl.gui.pane.impl.InspectorPane
import foo.starred.kontext.abstraction.chat.message.MinecraftMessages
import foo.starred.kontext.abstraction.client.extension.client
import foo.starred.kontext.abstraction.text.generic.MinecraftFont
import foo.starred.kontext.abstraction.text.renderer.MinecraftFontRenderer
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier

//~ if >= 26.4 'renderer.RenderPipelines' -> 'gui.GuiPipeline'
import net.minecraft.client.renderer.RenderPipelines

object DetexturifyItemsScreen : Screen(Component.literal("Detexturify")) {
    private val cache by lazy {
        DetexturifyPreviewCache()
    }

    private val catalog: CatalogPane by lazy {
        CatalogPane(cache, { selected }) {
            selected = it
            sync()
        }
    }

    private val inspector: InspectorPane by lazy {
        InspectorPane(cache, { selected }) {
            cache.invalidate(it)
            catalog.refresh(true)
            sync()
        }
    }

    private val separator = Identifier.withDefaultNamespace("textures/gui/inworld_header_separator.png")
    private val panes: List<AbstractGuiPane> by lazy { listOf(catalog, inspector) }
    private var selected: String? = null
    private var initialized = false

    override fun init() {
        clearWidgets()

        for (pane in panes) {
            pane.init(::addRenderableWidget)
        }

        initialized = true

        repositionElements()
        catalog.refresh()
        inspector.filter()

        selected = selected ?: cache.id(client.player?.mainHandItem) ?: catalog.first()
        sync()
    }

    override fun repositionElements() {
        val body = (height - 51).coerceAtLeast(120)
        val span = ((width - 34) * 0.54).toInt().coerceAtLeast(190)

        catalog.layout(12, 39, span, body)
        inspector.layout(span + 22, 39, (width - span - 34).coerceAtLeast(170), body)
    }

    override fun added() {
        super.added()
        if (!initialized) return

        cache.clear()
        catalog.refresh(true)
        sync()
    }

    override fun setInitialFocus() {
        setInitialFocus(catalog.search)
    }

    //~ if >= 26.4 'graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float' -> 'graphics: GuiGraphicsExtractor'
    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        //~ if >= 26.4 'graphics, mouseX, mouseY, partialTick' -> 'graphics'
        super.extractBackground(graphics, mouseX, mouseY, partialTick)

        val header = if (client.level == null) HEADER_SEPARATOR else separator
        //~ if >= 26.4 'RenderPipelines.GUI_TEXTURED' -> 'GuiPipeline.TEXTURED'
        graphics.blit(RenderPipelines.GUI_TEXTURED, header, 0, 31, 0f, 0f, width, 2, 32, 2)

        for (pane in panes) pane.background(graphics)
    }

    //~ if >= 26.4 'graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float' -> 'graphics: GuiGraphicsExtractor'
    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        //~ if >= 26.4 'graphics, mouseX, mouseY, partialTick' -> 'graphics'
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)

        MinecraftFontRenderer.extract(graphics, title, width / 2, 6, center = true)
        MinecraftFontRenderer.extract(graphics, "Swap servers for changes to take effect in-game", width / 2, 18, color = 0xFFA0A0A0.toInt(), center = true)

        //~ if >= 26.4 'mouseX, mouseY' -> 'graphics.mouseX(), graphics.mouseY()'
        for (pane in panes) pane.render(graphics, mouseX, mouseY)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        return panes.any { it.scroll(mouseX, mouseY, scrollY) } || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (super.mouseClicked(event, doubleClick)) return true
        if (event.button() != 0) return false

        return panes.any { it.click(event.x(), event.y()) }
    }

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
        return panes.any { it.drag(event.y()) } || super.mouseDragged(event, dragX, dragY)
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        for (pane in panes) pane.release()
        return super.mouseReleased(event)
    }

    override fun removed() {
        MinecraftMessages.display("<#FAB387>[Detexturify]<r> You may have to switch servers for items to update textures.")
    }

    fun truncate(string: String, width: Int): String {
        return MinecraftFont.instance.plainSubstrByWidth(string, width)
    }

    private fun sync() {
        catalog.sync()
        inspector.sync()
    }
}
