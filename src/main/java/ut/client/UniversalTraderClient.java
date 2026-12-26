package ut.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import ut.UniversalTrader;

public class UniversalTraderClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(UniversalTrader.SQUIDWARD, c -> new Skinned<>(c, "squidward"));
        EntityRendererRegistry.register(UniversalTrader.SPONGEBOB, c -> new Skinned<>(c, "spongebob"));
        EntityRendererRegistry.register(UniversalTrader.PATRICK, c -> new Skinned<>(c, "patrick"));
    }

    static class Skinned<T extends Mob> extends HumanoidMobRenderer<T, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
        private final Identifier texture;
        Skinned(EntityRendererProvider.Context context, String name) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
            texture = Identifier.fromNamespaceAndPath(UniversalTrader.ID, "textures/entity/" + name + ".png");
        }
        @Override public HumanoidRenderState createRenderState() { return new HumanoidRenderState(); }
        @Override public Identifier getTextureLocation(HumanoidRenderState state) { return texture; }
    }
}
