package foo.starred.detexturify.mixin.mixins.feature.tooltip;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceList;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(SpriteSourceList.class)
public class SpriteSourceListMixin {
    @Inject(method = "load", at = @At("RETURN"))
    private static void detexturify$load(ResourceManager resourceManager, Identifier atlasId, CallbackInfoReturnable<SpriteSourceList> cir, @Local List<SpriteSource> loaders) {
        if (!atlasId.equals(AtlasIds.GUI)) return;

        loaders.add(new SpriteSource() {
            @Override
            public void run(@NonNull ResourceManager manager, @NonNull Output output) {
                detexturify$add(manager, output, "background");
                detexturify$add(manager, output, "frame");
            }

            @Override
            public @NonNull MapCodec<? extends SpriteSource> codec() {
                return MapCodec.unit(this);
            }
        });
    }

    @Unique
    private static void detexturify$add(ResourceManager manager, SpriteSource.Output output, String name) {
        final List<Resource> stack = manager.getResourceStack(Identifier.withDefaultNamespace("textures/gui/sprites/tooltip/" + name + ".png"));

        for (int i = stack.size() - 1; i >= 0; i--) {
            final Resource resource = stack.get(i);
            final String id = resource.sourcePackId();
            if (id.startsWith("server/")) continue;
            if (id.equals("detexturify/fallback/hypixel")) continue;

            output.add(Identifier.fromNamespaceAndPath("detexturify", "tooltip/vanilla_" + name), resource);
            return;
        }
    }
}
