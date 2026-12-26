package ut.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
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
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof ContainerScreen) || !screen.getTitle().getString().equals("Squidward's Shop")) return;
            EditBox box = new EditBox(client.font, width / 2 - 88, height / 2 - 129, 176, 16, Component.literal("Search"));
            box.setHint(Component.literal("Search..."));
            box.setResponder(text -> client.player.connection.sendCommand(text.isBlank() ? "utsearch" : "utsearch " + text));
            Screens.getButtons(screen).add(box);
            screen.setFocused(box);
            // Keep letters like E from closing the shop while typing. Escape still closes it.
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, key) -> {
                if (!box.isFocused() || key.key() == 256) return true;
                box.keyPressed(key);
                return false;
            });
        });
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
