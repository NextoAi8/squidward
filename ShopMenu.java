package ut;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

/** Server-side paged chest GUI. Prices can exceed the two-stack limit of villager trades. */
public class ShopMenu extends ChestMenu {
    private final Squidward trader;
    private final List<ItemStack> goods = new ArrayList<>();
    private final List<ItemStack> all = new ArrayList<>();
    private int page;

    ShopMenu(int id, Inventory inv, Squidward trader) {
        super(MenuType.GENERIC_9x6, id, inv, new SimpleContainer(54), 6);
        this.trader = trader;
        var level = trader.level();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item != Items.AIR && item != Items.DIAMOND && item.isEnabled(level.enabledFeatures()))
                goods.add(new ItemStack(item));
        }
        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(e -> {
            for (int lvl = e.value().getMinLevel(); lvl <= e.value().getMaxLevel(); lvl++)
                goods.add(EnchantmentHelper.createBook(new EnchantmentInstance(e, lvl)));
        });
        BuiltInRegistries.POTION.listElements().forEach(p -> {
            for (Item item : new Item[] {Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION, Items.TIPPED_ARROW})
                goods.add(PotionContents.createItemStack(item, p));
        });
        all.addAll(goods);
        show();
    }

    void filter(String query) {
        String q = query.toLowerCase(java.util.Locale.ROOT).trim();
        goods.clear();
        for (ItemStack g : all) if (searchText(g).contains(q)) goods.add(g);
        page = 0;
        show();
    }

    private static String searchText(ItemStack s) {
        String text = s.getHoverName().getString() + " " + BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        var stored = s.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) {
            for (var e : stored.entrySet())
                text += " " + net.minecraft.world.item.enchantment.Enchantment.getFullname(e.getKey(), e.getIntValue()).getString();
        }
        return text.toLowerCase(java.util.Locale.ROOT);
    }

    static int price(ItemStack stack) {
        String n = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (n.endsWith("_spawn_egg")) return eggPrice(n.substring(0, n.length() - "_spawn_egg".length()));
        var stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) {
            for (var entry : stored.entrySet())
                return 256 * entry.getIntValue() / entry.getKey().value().getMaxLevel();
        }
        if (n.equals("dragon_egg") || n.contains("command_block") || n.equals("debug_stick")) return 2304;
        if (n.equals("netherite_block")) return 2048;
        if (n.equals("elytra") || n.equals("barrier") || n.equals("structure_block") || n.equals("jigsaw")) return 1024;
        if (n.equals("nether_star") || n.equals("beacon") || n.equals("enchanted_golden_apple") || n.equals("mace")) return 768;
        if (n.startsWith("netherite_") || n.equals("heavy_core") || n.equals("trident")) return 512;
        if (n.contains("shulker") || n.equals("totem_of_undying") || n.endsWith("_head") || n.endsWith("_skull")) return 256;
        if (n.equals("enchanted_book") || n.equals("spawner") || n.endsWith("smithing_template")) return 256;
        if (n.startsWith("diamond_") || n.endsWith("_block")) return 128;
        if (n.contains("potion") || n.equals("tipped_arrow") || n.startsWith("music_disc") || n.startsWith("golden_")) return 64;
        return 32;
    }

    private static int eggPrice(String mob) {
        return switch (mob) {
            case "warden", "wither", "ender_dragon", "elder_guardian", "ravager", "evoker", "piglin_brute", "breeze", "villager", "iron_golem" -> 128;
            case "enderman", "blaze", "ghast", "happy_ghast", "shulker", "guardian", "creeper", "vindicator", "wither_skeleton", "creaking", "hoglin", "zoglin", "vex", "sniffer", "allay", "mooshroom", "wandering_trader" -> 64;
            case "armadillo", "chicken", "pig", "cow", "sheep", "cod", "salmon", "tropical_fish", "pufferfish", "rabbit", "bat", "squid", "silverfish", "tadpole", "zombie", "husk", "drowned", "zombie_villager", "skeleton", "stray", "spider", "cave_spider", "slime", "horse", "donkey", "mule", "wolf", "cat", "bee", "goat", "frog", "fox", "glow_squid" -> 5;
            default -> 32;
        };
    }

    private void show() {
        var box = getContainer();
        box.clearContent();
        for (int i = 0; i < 45 && page * 45 + i < goods.size(); i++) {
            ItemStack icon = goods.get(page * 45 + i).copy();
            icon.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Price: " + price(icon) + " diamonds"))));
            box.setItem(i, icon);
        }
        box.setItem(45, named(Items.ARROW, "Previous page"));
        box.setItem(51, named(Items.BARRIER, "Return last buy (10 seconds)"));
        box.setItem(49, named(Items.PAPER, "Page " + (page + 1) + " / " + pages()));
        box.setItem(53, named(Items.ARROW, "Next page"));
        broadcastChanges();
    }

    private int pages() { return Math.max(1, (goods.size() + 44) / 45); }

    private static ItemStack named(Item item, String name) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return s;
    }

    // Never call super: nothing in this window can be moved.
    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (type == ClickType.PICKUP && stillValid(player)) {
            if (slot == 45) { page = (page + pages() - 1) % pages(); show(); }
            else if (slot == 53) { page = (page + 1) % pages(); show(); }
            else if (slot == 51) Shop.giveBack(player, 0);
            else if (slot >= 0 && slot < 45 && page * 45 + slot < goods.size()) buy(player, goods.get(page * 45 + slot));
        }
        sendAllDataToRemote();
    }

    private void buy(Player player, ItemStack good) {
        Inventory inv = player.getInventory();
        int cost = price(good);
        if (inv.countItem(Items.DIAMOND) < cost) {
            Shop.say(player, "Not enough diamonds.");
            return;
        }
        for (int i = 0; i < inv.getContainerSize() && cost > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(Items.DIAMOND)) {
                int take = Math.min(cost, s.getCount());
                s.shrink(take);
                cost -= take;
            }
        }
        inv.placeItemBackInInventory(good.copy());
        Shop.sold(player, good, cost);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }

    @Override
    public boolean stillValid(Player player) { return trader.isAlive() && player.distanceToSqr(trader) < 64; }
}
