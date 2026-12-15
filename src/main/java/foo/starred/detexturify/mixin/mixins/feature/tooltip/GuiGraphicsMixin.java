package foo.starred.detexturify.mixin.mixins.feature.tooltip;

import foo.starred.detexturify.config.impl.DetexturifyConfig;
import kotlin.Unit;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = GuiGraphicsExtractor.class, priority = Integer.MIN_VALUE)
public class GuiGraphicsMixin {
    @Unique
    private static final Identifier detexturify$vanilla = Identifier.fromNamespaceAndPath("detexturify", "vanilla");

    @Unique
    private static boolean detexturify$bool = DetexturifyConfig.INSTANCE.getEnabled().getValue() && DetexturifyConfig.INSTANCE.getVanillaTooltip().getValue();

    static {
        DetexturifyConfig.INSTANCE.getEnabled().observe(bool -> {
            detexturify$bool = bool && DetexturifyConfig.INSTANCE.getVanillaTooltip().getValue();
            return Unit.INSTANCE;
        });

        DetexturifyConfig.INSTANCE.getVanillaTooltip().observe(bool -> {
            detexturify$bool = bool && DetexturifyConfig.INSTANCE.getEnabled().getValue();
            return Unit.INSTANCE;
        });
    }

    @ModifyVariable(method = "tooltip", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private Identifier detexturify$renderTooltip(Identifier style) {
        if (!detexturify$bool) return style;
        if (style == null) return detexturify$vanilla;
        if (style.getNamespace().equals("hypixel_skyblock")) return detexturify$vanilla;

        return style;
    }
}
