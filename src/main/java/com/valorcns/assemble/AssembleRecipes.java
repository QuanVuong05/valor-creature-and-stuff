package com.valorcns.assemble;

import com.valorcns.items.registry.ModItems;
import net.minecraft.world.item.Items;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What the Mechanical Workbench shows and can assemble: a tree per tab (Attack / Magic / Defend). Every node is an
 * item in a cell of the grid (column, row); a node with ingredients is assembled from one of each of them, and the
 * lines of the tree go from the ingredients (the column before) to the result.
 *
 * <p>To add or change a recipe, edit {@link #build()} only: both the screen and the server read this list.
 */
public final class AssembleRecipes {
    public static final int COLS = 3;
    public static final int ROWS = 5;

    public enum Tab {
        ATTACK("attack"), MAGIC("magic"), DEFEND("defend");

        public final String key;

        Tab(String key) {
            this.key = key;
        }
    }

    /**
     * One item of the tree.
     *
     * @param ingredients items (one of each) that are used up to assemble it; empty = a base item that is not assembled
     * @param cost        Nexus Crystals that are used up as well
     */
    public record Node(Tab tab, int col, int row, Supplier<? extends Item> item, int cost,
                       List<Supplier<? extends Item>> ingredients) {
        public boolean craftable() {
            return !ingredients.isEmpty();
        }
    }

    private static List<Node> nodes;

    private AssembleRecipes() {
    }

    public static synchronized List<Node> all() {
        if (nodes == null) {
            nodes = build();
        }
        return nodes;
    }

    private static Node base(Tab tab, int col, int row, Supplier<? extends Item> item) {
        return new Node(tab, col, row, item, 0, List.of());
    }

    /** Nexus Crystals of an item by its column: the first column 4, the second 16, the third 48. */
    public static int costOfColumn(int col) {
        return switch (col) {
            case 0 -> 4;
            case 1 -> 16;
            default -> 48;
        };
    }

    @SafeVarargs
    private static Node recipe(Tab tab, int col, int row, Supplier<? extends Item> item,
                               Supplier<? extends Item>... ingredients) {
        return new Node(tab, col, row, item, costOfColumn(col), List.of(ingredients));
    }

    /** The recipes. (The same item twice in the list = two of it are needed.) */
    private static List<Node> build() {
        List<Node> list = new ArrayList<>();
        // Magic
        list.add(recipe(Tab.MAGIC, 0, 0, ModItems.MAGIC_RING::get,
                ModItems.RUBY::get, ModItems.RUBY::get, ModItems.RUBY::get, ModItems.RUBY::get));
        list.add(recipe(Tab.MAGIC, 0, 1, ModItems.LAPIS_RING::get,
                () -> Items.LAPIS_LAZULI, () -> Items.IRON_INGOT, () -> Items.IRON_INGOT, () -> Items.IRON_INGOT));
        // Defend
        list.add(recipe(Tab.DEFEND, 0, 0, ModItems.RING_OF_VITALITY::get,
                ModItems.RUBY::get, () -> Items.IRON_INGOT, () -> Items.IRON_INGOT, () -> Items.IRON_INGOT));
        // Attack
        list.add(recipe(Tab.ATTACK, 0, 0, ModItems.SHORT_SWORD::get,
                () -> Items.IRON_SWORD, () -> Items.LEATHER));
        list.add(recipe(Tab.ATTACK, 0, 1, ModItems.DAGGER::get,
                () -> Items.IRON_SWORD, () -> Items.FLINT));
        list.add(recipe(Tab.ATTACK, 0, 2, ModItems.GLOVES::get,
                () -> Items.LEATHER, () -> Items.LEATHER, () -> Items.LEATHER, () -> Items.LEATHER,
                () -> Items.IRON_INGOT));
        list.add(recipe(Tab.ATTACK, 0, 3, ModItems.BLOODIE_CLUB::get,
                () -> Items.IRON_BLOCK, () -> Items.NETHER_WART, () -> Items.NETHER_WART));
        list.add(recipe(Tab.ATTACK, 0, 4, ModItems.CHAIN_HAMMER::get,
                () -> Items.IRON_BLOCK, () -> Items.CHAIN, () -> Items.STICK));
        list.add(recipe(Tab.ATTACK, 1, 0, ModItems.CLEAVING_CLAYMORE::get,
                ModItems.SHORT_SWORD::get, ModItems.SHORT_SWORD::get));
        list.add(recipe(Tab.ATTACK, 1, 1, ModItems.ANCIENT_CLUB::get,
                ModItems.SHORT_SWORD::get, ModItems.DAGGER::get));
        list.add(recipe(Tab.ATTACK, 1, 2, ModItems.ASTRAL_SPEAR::get,
                ModItems.SHORT_SWORD::get, ModItems.SHORT_SWORD::get, ModItems.SHORT_SWORD::get));
        list.add(recipe(Tab.ATTACK, 1, 3, ModItems.SHURIKEN::get,
                ModItems.DAGGER::get, ModItems.DAGGER::get));
        // the last column, from the top
        list.add(recipe(Tab.ATTACK, 2, 0, ModItems.LONGINUS_SPEAR::get,
                ModItems.ASTRAL_SPEAR::get, ModItems.MAGIC_RING::get, ModItems.RING_OF_VITALITY::get));
        list.add(recipe(Tab.ATTACK, 2, 1, ModItems.FAFNIRS_TALON::get,
                ModItems.SHURIKEN::get, ModItems.CHAIN_HAMMER::get, ModItems.BLOODIE_CLUB::get));
        list.add(recipe(Tab.ATTACK, 2, 2, ModItems.CLAVES_SANCTI::get,
                ModItems.CLEAVING_CLAYMORE::get, ModItems.GLOVES::get, ModItems.GLOVES::get));
        list.add(recipe(Tab.ATTACK, 2, 3, ModItems.MURAMASA::get,
                ModItems.ASTRAL_SPEAR::get, ModItems.MAGIC_RING::get, ModItems.RING_OF_VITALITY::get));
        list.add(recipe(Tab.ATTACK, 2, 4, ModItems.FENRIRS_FANG::get,
                ModItems.CLEAVING_CLAYMORE::get, ModItems.CLEAVING_CLAYMORE::get));
        list.add(recipe(Tab.ATTACK, 2, 5, ModItems.BLITZ_BLADE::get,
                ModItems.SHURIKEN::get, ModItems.DAGGER::get, ModItems.DAGGER::get));
        list.add(recipe(Tab.ATTACK, 2, 6, ModItems.RANKBREAKER::get,
                ModItems.ASTRAL_SPEAR::get, ModItems.CHAIN_HAMMER::get, ModItems.SHORT_SWORD::get));
        return list;
    }

    public static List<Node> inTab(Tab tab) {
        List<Node> result = new ArrayList<>();
        for (Node node : all()) {
            if (node.tab() == tab) {
                result.add(node);
            }
        }
        return result;
    }

    @Nullable
    public static Node find(Item item) {
        for (Node node : all()) {
            if (node.item().get() == item) {
                return node;
            }
        }
        return null;
    }

    public static int count(Player player, Item item) {
        return countIn(player, item);
    }

    private static Map<Item, Integer> needed(Node node) {
        Map<Item, Integer> need = new HashMap<>();
        for (Supplier<? extends Item> ingredient : node.ingredients()) {
            need.merge(ingredient.get(), 1, Integer::sum);
        }
        if (node.cost() > 0) {
            need.merge(ModItems.NEXUS_CRYSTAL.get(), node.cost(), Integer::sum);
        }
        return need;
    }

    private static int countIn(Player player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** The player has everything to assemble the node (a creative player does not need it). */
    public static boolean canAssemble(Player player, Node node) {
        if (!node.craftable()) {
            return false;
        }
        if (player.getAbilities().instabuild) {
            return true;
        }
        for (Map.Entry<Item, Integer> entry : needed(node).entrySet()) {
            if (countIn(player, entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    /** Server: takes the ingredients from the inventory and gives the result. */
    public static boolean assemble(ServerPlayer player, Item result) {
        Node node = find(result);
        if (node == null || !canAssemble(player, node)) {
            return false;
        }
        if (!player.getAbilities().instabuild) {
            for (Map.Entry<Item, Integer> entry : needed(node).entrySet()) {
                int left = entry.getValue();
                List<List<ItemStack>> places = List.of(player.getInventory().items, player.getInventory().offhand);
                for (List<ItemStack> place : places) {
                    for (ItemStack stack : place) {
                        if (left > 0 && stack.is(entry.getKey())) {
                            int take = Math.min(left, stack.getCount());
                            stack.shrink(take);
                            left -= take;
                        }
                    }
                }
            }
        }
        ItemStack out = new ItemStack(result);
        if (!player.getInventory().add(out)) {
            player.drop(out, false);
        }
        return true;
    }
}
