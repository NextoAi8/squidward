package ut;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Opening the shop, chat search and 10 second returns. */
public class Shop {
    private record Sale(int id, ItemStack good, int cost, long expires) {}
    private static final Map<UUID, Sale> SALES = new HashMap<>();
    private static final Map<UUID, Squidward> SEARCHING = new HashMap<>();
    private static int nextId;

    static void open(Player player, Squidward trader, String query) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ShopMenu(id, inv, trader, query),
            Component.literal("Squidward's Shop")));
    }

    static void askSearch(ServerPlayer player, Squidward trader) {
        SEARCHING.put(player.getUUID(), trader);
        player.closeContainer();
        say(player, "Type an item name in chat (or cancel).");
    }

    static void say(Player player, String text) { player.displayClientMessage(Component.literal(text), false); }

    static void sold(Player player, ItemStack good, int cost) {
        int id = ++nextId;
        SALES.put(player.getUUID(), new Sale(id, good.copy(), cost, System.currentTimeMillis() + 10_000));
        player.displayClientMessage(Component.literal("Traded successfully ").append(
            Component.literal("[Return?]").withStyle(s -> s.withColor(ChatFormatting.YELLOW).withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand("/utreturn " + id)))), false);
    }

    static void giveBack(Player player, int id) {
        Sale sale = SALES.get(player.getUUID());
        if (sale == null || (id != 0 && sale.id != id) || System.currentTimeMillis() > sale.expires) {
            say(player, "Too late to return that.");
            return;
        }
        Inventory inv = player.getInventory();
        int need = sale.good.getCount(), have = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (ItemStack.isSameItemSameComponents(inv.getItem(i), sale.good)) have += inv.getItem(i).getCount();
        }
        if (have < need) {
            say(player, "You no longer have that item unused.");
            return;
        }
        for (int i = 0; i < inv.getContainerSize() && need > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (ItemStack.isSameItemSameComponents(s, sale.good)) {
                int take = Math.min(need, s.getCount());
                s.shrink(take);
                need -= take;
            }
        }
        SALES.remove(player.getUUID());
        for (int left = sale.cost; left > 0; left -= 64) {
            inv.placeItemBackInInventory(new ItemStack(Items.DIAMOND, Math.min(64, left)));
        }
        say(player, "Returned. You got " + sale.cost + " diamonds back.");
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
            Commands.literal("utreturn").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c -> {
                giveBack(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"));
                return 1;
            }))));
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            Squidward trader = SEARCHING.remove(sender.getUUID());
            if (trader == null) return true;
            String text = message.signedContent().trim();
            if (text.equalsIgnoreCase("cancel")) return false;
            // Walked away or he died: treat it as normal chat.
            if (!trader.isAlive() || trader.level() != sender.level() || sender.distanceToSqr(trader) >= 64) return true;
            open(sender, trader, text);
            return false;
        });
    }
}
