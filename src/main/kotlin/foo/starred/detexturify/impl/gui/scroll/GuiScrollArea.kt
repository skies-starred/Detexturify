package foo.starred.detexturify.impl.gui.scroll

import foo.starred.kontext.abstraction.client.extension.client
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.resources.Identifier

//~ if >= 26.4 'renderer.RenderPipelines' -> 'gui.GuiPipeline'
import net.minecraft.client.renderer.RenderPipelines

class GuiScrollArea() {
    private val menu = Identifier.withDefaultNamespace("textures/gui/menu_list_background.png")
    private val inworld = Identifier.withDefaultNamespace("textures/gui/inworld_menu_list_background.png")
    private val header0 = Identifier.withDefaultNamespace("textures/gui/inworld_header_separator.png")
    private val footer0 = Identifier.withDefaultNamespace("textures/gui/inworld_footer_separator.png")
    private val scroller = Identifier.withDefaultNamespace("widget/scroller")
    private val track = Identifier.withDefaultNamespace("widget/scroller_background")

    private var grabbing = false

    var x0 = 0
        private set

    var y0 = 0
        private set

    var w0 = 0
        private set

    var h0 = 0
        private set

    var offset = 0.0
        private set

    fun bounds(x1: Int, y1: Int, w1: Int, h1: Int) {
        x0 = x1
        y0 = y1
        w0 = w1
        h0 = h1
    }

    fun reset() {
        offset = 0.0
    }

    fun clamp(total: Int) {
        offset = offset.coerceIn(0.0, limit(total))
    }

    fun limit(total: Int): Double {
        return (total - h0).coerceAtLeast(0).toDouble()
    }

    fun gutter(total: Int): Int {
        return if (limit(total) > 0.0) 8 else 0
    }

    fun content(total: Int): Int {
        return w0 - gutter(total)
    }

    fun contains(x1: Double, y1: Double, span: Int = w0): Boolean {
        return x1 >= x0 && x1 < x0 + span && y1 >= y0 && y1 < y0 + h0
    }

    fun wheel(x1: Double, y1: Double, amount: Double, total: Int): Boolean {
        if (!contains(x1, y1)) return false

        offset = (offset - amount * 22.0).coerceIn(0.0, limit(total))
        return true
    }

    fun hit(x1: Double, y1: Double, total: Int): Boolean {
        val max = limit(total)
        if (max <= 0.0) return false
        if (x1 < x0 + w0 - 6) return false
        if (x1 >= x0 + w0) return false
        if (y1 < y0) return false
        if (y1 >= y0 + h0) return false

        grabbing = true
        offset = ((y1 - y0) / h0.coerceAtLeast(1)).coerceIn(0.0, 1.0) * max
        return true
    }

    fun drag(y1: Double, total: Int): Boolean {
        if (!grabbing) return false

        val max = limit(total)
        if (max <= 0.0) return true

        offset = ((y1 - y0) / h0.coerceAtLeast(1)).coerceIn(0.0, 1.0) * max
        return true
    }

    fun release() {
        grabbing = false
    }

    fun surface(graphics: GuiGraphicsExtractor) {
        val ingame = client.level != null
        val background = if (ingame) inworld else menu
        val header = if (ingame) header0 else Screen.HEADER_SEPARATOR
        val footer = if (ingame) footer0 else Screen.FOOTER_SEPARATOR

        //~ if >= 26.4 'RenderPipelines.GUI_TEXTURED' -> 'GuiPipeline.TEXTURED'
        graphics.blit(RenderPipelines.GUI_TEXTURED, background, x0, y0, x0.toFloat(), (y0 + offset.toInt()).toFloat(), w0, h0, 32, 32)
        //~ if >= 26.4 'RenderPipelines.GUI_TEXTURED' -> 'GuiPipeline.TEXTURED'
        graphics.blit(RenderPipelines.GUI_TEXTURED, header, x0, y0 - 2, 0f, 0f, w0, 2, 32, 2)
        //~ if >= 26.4 'RenderPipelines.GUI_TEXTURED' -> 'GuiPipeline.TEXTURED'
        graphics.blit(RenderPipelines.GUI_TEXTURED, footer, x0, y0 + h0, 0f, 0f, w0, 2, 32, 2)
    }

    fun scrollbar(graphics: GuiGraphicsExtractor, total: Int) {
        val max = limit(total)
        if (max <= 0.0) return

        val bar = x0 + w0 - 6
        //~ if >= 26.4 'RenderPipelines.GUI_TEXTURED' -> 'GuiPipeline.TEXTURED'
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, track, bar, y0, 6, h0)

        val thumb = ((h0.toDouble() / total.coerceAtLeast(1)) * h0).toInt().coerceIn(32, h0)
        val travel = (h0 - thumb).coerceAtLeast(1)

        //~ if >= 26.4 'RenderPipelines.GUI_TEXTURED' -> 'GuiPipeline.TEXTURED'
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, scroller, bar, y0 + ((offset / max) * travel).toInt(), 6, thumb)
    }
}
