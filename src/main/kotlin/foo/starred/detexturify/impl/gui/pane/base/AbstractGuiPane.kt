package foo.starred.detexturify.impl.gui.pane.base

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget

interface AbstractGuiPane {
    fun init(register: (AbstractWidget) -> Unit)
    fun layout(x0: Int, y0: Int, w0: Int, h0: Int)

    fun background(graphics: GuiGraphicsExtractor)
    fun render(graphics: GuiGraphicsExtractor, x0: Int, y0: Int)

    fun scroll(x0: Double, y0: Double, amount: Double): Boolean
    fun drag(y0: Double): Boolean

    fun click(x0: Double, y0: Double): Boolean
    fun release()
}
