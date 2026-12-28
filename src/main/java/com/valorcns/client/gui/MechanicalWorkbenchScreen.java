package com.valorcns.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.valorcns.ValorCnsMod;
import com.valorcns.assemble.AssembleRecipes;
import com.valorcns.assemble.AssembleRecipes.Node;
import com.valorcns.assemble.AssembleRecipes.Tab;
import com.valorcns.init.ModSounds;
import com.valorcns.items.item.ValorItem;
import com.valorcns.items.relic.RelicAbility;
import com.valorcns.network.AssemblePacket;
import com.valorcns.network.ModNetwork;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;

/**
 * Screen of the Mechanical Workbench (right click on the block): a tree of items per tab, the details of the selected
 * item on the right and the Assemble button. 384x256 like the weapon screens. The assembling itself is done by the server
 * ({@link AssemblePacket}); this screen only reads the inventory to know if the button is available.
 */
public class MechanicalWorkbenchScreen extends Screen {
    private static final int W = 384;
    private static final int H = 256;

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(ValorCnsMod.MODID, "textures/gui/workbench/" + name + ".png");
    }

    private static final ResourceLocation BACKGROUND = tex("gui_background");
    private static final ResourceLocation FRAME = tex("items_frame");
    private static final ResourceLocation SELECTION = tex("gui_selection");
    private static final ResourceLocation STRUCTURE_BACKGROUND = tex("structure_gui");
    private static final ResourceLocation DESCRIPTION = tex("items_description");
    private static final ResourceLocation DESCRIPTION_PRESSED = tex("items_description_pressed");
    private static final ResourceLocation DESCRIPTION_BACK = tex("items_description_back");
    private static final ResourceLocation DESCRIPTION_BACK_PRESSED = tex("items_description_back_pressed");
    private static final ResourceLocation TAB_SELECTION = tex("tab_selection");
    private static final ResourceLocation BUTTON = tex("assemble_button");
    private static final ResourceLocation BUTTON_HOVER = tex("assemble_button_hover");
    private static final ResourceLocation BUTTON_PRESSED = tex("assemble_button_pressed");
    private static final ResourceLocation BUTTON_UNAVAILABLE = tex("assemble_button_unavailable");
    /** Valor font (font/valor.json, the uppercase TTF), like the weapon screens. */
    private static final ResourceLocation VALOR_FONT = new ResourceLocation(ValorCnsMod.MODID, "valor");

    // Positions in the 384x256 layout
    private static final int CELL_X = 23, CELL_Y = 47, CELL_STEP_X = 72, CELL_STEP_Y = 40, CELL_SIZE = 27;
    private static final int DESC_X = 240, DESC_Y = 33, DESC_W = 96, DESC_H = 223;
    /** Name area (above the line of the description) and text area (under it). */
    private static final int TEXT_X = 266, TEXT_W = 62;
    private static final int NAME_TOP = 36, NAME_BOTTOM = 63;
    private static final int TEXT_TOP = 69, TEXT_BOTTOM = 199;
    private static final int BUTTON_X = 264, BUTTON_Y = 215, BUTTON_W = 64, BUTTON_H = 20;
    private static final int TAB_X = 335, TAB_Y = 33, TAB_W = 49, TAB_H = 19;
    private static final int LINE_COLOR = 0xFFA7D4E6;
    private static final float TEXT_SCALE = 0.75F;

    private final BlockPos pos;
    private Tab tab = Tab.ATTACK;
    @Nullable
    private Node selected;
    private int scroll;
    /** Scroll of the tree of items in pixels (the tabs with many rows). */
    private int treeScroll;
    /** Search box of the header: the items that do not match are dimmed. */
    private EditBox searchBox;
    private String searchText = "";
    private String query = "";
    private final Map<Node, String> searchable = new HashMap<>();
    private int maxScroll;
    private boolean buttonWasHover;
    /** true = the "items structure" screen of the selected item (what it is made of, down to the base items). */
    private boolean structure;
    /** The item whose structure is shown (the one on top), and which placed item of the tree is selected (0 = the top one). */
    @Nullable
    private Node structureRoot;
    private int structSel;
    /** Colour of the texts of the screen (title, names, "items structure", unique passives). */
    private static final int TITLE_COLOR = 0xEAF6FF;
    /** Colour of the stats and of the descriptions. */
    private static final int BODY_COLOR = 0xA5D1E3;
    /** Colour of the purpose of an item beside its frame (the colour of the tabs that are not selected). */
    private static final int PURPOSE_COLOR = 0xA7D4E6;
    /** The mouse is held down on the arrow of the description panel. */
    private boolean arrowDown;
    /** The arrow of the description panel (in the layout: x 0..16, y 82..139 of the panel image). */
    private static final int ARROW_X = 0, ARROW_Y = 82, ARROW_W = 17, ARROW_H = 58;

    public MechanicalWorkbenchScreen(BlockPos pos) {
        super(Component.translatable("block.valor_cns.mechanical_workbench"));
        this.pos = pos;
    }

    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new MechanicalWorkbenchScreen(pos));
    }

    @Override
    protected void init() {
        super.init();
        // the dark field of the header (x 264..335, y 11..21 of the layout), without its own border
        searchBox = new EditBox(this.font, left() + 264, top() + 12, 70, 10, Component.translatable("gui.valor_cns.workbench.search"));
        searchBox.setBordered(false);
        searchBox.setMaxLength(40);
        searchBox.setTextColor(TITLE_COLOR);
        searchBox.setHint(Component.translatable("gui.valor_cns.workbench.search").withStyle(s -> s.withColor(0x5F8FA6)));
        searchBox.setValue(searchText);
        searchBox.setResponder(value -> {
            searchText = value;
            query = normalize(value);
        });
        this.addWidget(searchBox);
    }

    @Override
    public void tick() {
        super.tick();
        if (searchBox != null) {
            searchBox.tick();
        }
    }

    /** Lower case without accents ("Kiếm" matches "kiem"). */
    private static String normalize(String text) {
        String n = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return n.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT).trim();
    }

    @Nullable
    private static Component purposeOf(Node node) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(node.item().get());
        if (id == null) {
            return null;
        }
        String key = "gui.valor_cns.workbench.purpose." + id.getPath();
        return I18n.exists(key) ? Component.translatable(key) : null;
    }

    /** Everything the search looks at: the name, the purpose, the stats and the unique passives (names and texts). */
    private String searchTextOf(Node node) {
        return searchable.computeIfAbsent(node, n -> {
            ItemStack stack = stackOf(n);
            StringBuilder text = new StringBuilder(stack.getHoverName().getString());
            Component purpose = purposeOf(n);
            if (purpose != null) {
                text.append(' ').append(purpose.getString());
            }
            if (stack.getItem() instanceof ValorItem relic) {
                for (Component stat : relic.getStatLines()) {
                    text.append(' ').append(stat.getString());
                }
                for (RelicAbility ability : relic.getAbilities()) {
                    text.append(' ').append(ability.name().getString())
                            .append(' ').append(ability.description().apply(1).getString());
                }
            }
            return normalize(text.toString());
        });
    }

    /** Every word of the search is in the item. */
    private boolean matches(Node node) {
        if (query.isEmpty()) {
            return true;
        }
        String text = searchTextOf(node);
        for (String word : query.split("\\s+")) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private boolean searching() {
        return !query.isEmpty();
    }

    /** Enter: goes to the first item that matches (the current tab first). */
    private void jumpToFirstMatch() {
        if (!searching()) {
            return;
        }
        Tab[] tabs = Tab.values();
        int start = tab.ordinal();
        for (int k = 0; k < tabs.length; k++) {
            Tab t = tabs[(start + k) % tabs.length];
            for (Node node : AssembleRecipes.inTab(t)) {
                if (matches(node)) {
                    tab = t;
                    selected = node;
                    structure = false;
                    scroll = 0;
                    treeScroll = 0;
                    ensureVisible(node);
                    playUi(ModSounds.WEAPONS_SKILL_SELECT.get());
                    return;
                }
            }
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                jumpToFirstMatch();
                return true;
            }
            if (key != GLFW.GLFW_KEY_ESCAPE && searchBox.keyPressed(key, scanCode, modifiers)) {
                return true;
            }
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (searchBox != null && searchBox.isFocused() && searchBox.charTyped(c, modifiers)) {
            return true;
        }
        return super.charTyped(c, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static void playUi(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F, 1.0F));
    }

    private static Component valor(String text) {
        return Component.literal(text.toUpperCase(Locale.ROOT)).withStyle(Style.EMPTY.withFont(VALOR_FONT));
    }

    private int left() {
        return (this.width - W) / 2;
    }

    private int top() {
        return (this.height - H) / 2;
    }

    private int cellX(int col) {
        return left() + CELL_X + col * CELL_STEP_X;
    }

    private int cellY(int row) {
        return top() + CELL_Y + row * CELL_STEP_Y - treeScroll;
    }

    /** Rows of the tree of the tab (at least the rows of the grid): a tab with more rows scrolls with the mouse wheel. */
    private int rowCount() {
        int rows = AssembleRecipes.ROWS;
        for (Node node : AssembleRecipes.inTab(tab)) {
            rows = Math.max(rows, node.row() + 1);
        }
        return rows;
    }

    private int maxTreeScroll() {
        int bottom = CELL_Y + (rowCount() - 1) * CELL_STEP_Y + CELL_SIZE; // in the layout
        return Math.max(0, bottom - (H - 8));
    }

    /** Scrolls the tree so that the item is in view. */
    private void ensureVisible(@Nullable Node node) {
        if (node == null) {
            return;
        }
        int y = CELL_Y + node.row() * CELL_STEP_Y; // in the layout, without the scroll
        int viewTop = TAB_Y + 4;
        int viewBottom = H - 8;
        if (y - treeScroll < viewTop) {
            treeScroll = y - viewTop;
        } else if (y + CELL_SIZE - treeScroll > viewBottom) {
            treeScroll = y + CELL_SIZE - viewBottom;
        }
        treeScroll = Mth.clamp(treeScroll, 0, maxTreeScroll());
    }

    private static ItemStack stackOf(Node node) {
        return new ItemStack(node.item().get());
    }

    @Nullable
    private Node nodeAt(double mx, double my) {
        if (mx >= left() + DESC_X || my < top() + TAB_Y + 1) {
            return null; // outside the area of the tree
        }
        for (Node node : AssembleRecipes.inTab(tab)) {
            if (!matches(node)) {
                continue;
            }
            int x = cellX(node.col());
            int y = cellY(node.row());
            if (mx >= x && mx < x + CELL_SIZE && my >= y && my < y + CELL_SIZE) {
                return node;
            }
        }
        return null;
    }

    private boolean overArrow(double mx, double my) {
        int x = left() + DESC_X + ARROW_X;
        int y = top() + DESC_Y + ARROW_Y;
        return mx >= x && mx < x + ARROW_W && my >= y && my < y + ARROW_H;
    }

    private boolean overButton(double mx, double my) {
        int x = left() + BUTTON_X;
        int y = top() + BUTTON_Y;
        return mx >= x && mx < x + BUTTON_W && my >= y && my < y + BUTTON_H;
    }

    private boolean canAssembleSelected() {
        return selected != null && this.minecraft != null && this.minecraft.player != null
                && AssembleRecipes.canAssemble(this.minecraft.player, selected);
    }

    // ---------------------------------------------------------------- render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int left = left();
        int top = top();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(structure ? STRUCTURE_BACKGROUND : BACKGROUND, left, top, 0, 0, W, H, W, H);

        // Title (top left)
        g.drawString(this.font, valor(this.title.getString()), left + 7, top + 15, TITLE_COLOR, false);

        if (searchBox != null) {
            searchBox.render(g, mouseX, mouseY, partialTick);
        }
        renderTabs(g);
        if (structure && structureRoot != null) {
            renderStructure(g);
        } else {
            renderTree(g);
        }
        renderDescription(g, mouseX, mouseY);
    }

    private static void blend() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderTabs(GuiGraphics g) {
        blend();
        int left = left();
        int top = top();
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            int y = top + TAB_Y + i * TAB_H;
            boolean on = tabs[i] == tab;
            if (on) {
                blend();
                g.blit(TAB_SELECTION, left + TAB_X, y, 0, 0, TAB_W, TAB_H, TAB_W, TAB_H);
            }
            Component label = Component.translatable("gui.valor_cns.workbench.tab." + tabs[i].key);
            boolean hit = false;
            if (searching() && !on) {
                for (Node node : AssembleRecipes.inTab(tabs[i])) {
                    hit |= matches(node);
                }
            }
            g.drawString(this.font, label, left + TAB_X + 5, y + 6, on ? 0xFFE9A4 : hit ? 0xFFFFFF : 0xA7D4E6, false);
        }
    }

    private void renderTree(GuiGraphics g) {
        g.enableScissor(left(), top() + TAB_Y + 1, left() + DESC_X, top() + H - 3); // not over the borders
        renderTreeInner(g);
        g.disableScissor();
    }

    private void renderTreeInner(GuiGraphics g) {
        blend();
        List<Node> nodes = AssembleRecipes.inTab(tab);
        // Empty cells first, then the lines, then the items
        for (int col = 0; col < AssembleRecipes.COLS && !searching(); col++) {
            for (int row = 0; row < rowCount(); row++) {
                g.blit(FRAME, cellX(col), cellY(row), 0, 0, CELL_SIZE, CELL_SIZE, CELL_SIZE, CELL_SIZE);
            }
        }
        // Only the recipe of the selected item (with the arrow) and of what it is made of (straight into the frame)
        for (Node node : chainOf(nodes, selected)) {
            if (!node.craftable()) {
                continue;
            }
            boolean arrow = node == selected;
            int rx = cellX(node.col());
            int ry = cellY(node.row()) + CELL_SIZE / 2;
            int trunk = rx - 12;
            int minY = ry;
            int maxY = ry;
            boolean any = false;
            for (var ingredient : node.ingredients()) {
                Node from = findIn(nodes, ingredient.get());
                if (from == null || from.col() != node.col() - 1 || !matches(from) || !matches(node)) {
                    continue; // only the items of the column before are linked (and none of a hidden item)
                }
                int ax = cellX(from.col()) + CELL_SIZE - 1;
                int ay = cellY(from.row()) + CELL_SIZE / 2;
                g.fill(ax, ay, trunk + 1, ay + 1, LINE_COLOR);
                minY = Math.min(minY, ay);
                maxY = Math.max(maxY, ay);
                any = true;
            }
            if (!any) {
                continue;
            }
            g.fill(trunk, minY, trunk + 1, maxY + 1, LINE_COLOR);
            if (arrow) {
                g.fill(trunk, ry, rx - 3, ry + 1, LINE_COLOR);
                g.fill(rx - 4, ry - 1, rx - 3, ry + 2, LINE_COLOR);
                g.fill(rx - 3, ry, rx - 2, ry + 1, LINE_COLOR);
            } else {
                g.fill(trunk, ry, rx, ry + 1, LINE_COLOR);
            }
        }
        for (Node node : nodes) {
            if (!matches(node)) {
                continue; // a search hides everything that does not match
            }
            int x = cellX(node.col());
            int y = cellY(node.row());
            // name and purpose on the right of the frame (centered on it); long texts go on several lines so they do
            // not reach the next frame (the lines of the tree cross the middle of the frame)
            float nsc = 0.65F;
            // the name (colour of the title) is above the line of the tree that crosses the middle of the frame, the
            // purpose (colour of the tabs that are not selected) under it
            List<FormattedCharSequence> nameLines = this.font.split(stackOf(node).getHoverName(), (int) (40 / nsc));
            if (nameLines.size() > 2) {
                nameLines = nameLines.subList(0, 2);
            }
            float lineY = y + 11.0F - nameLines.size() * 6.0F;
            for (FormattedCharSequence textLine : nameLines) {
                g.pose().pushPose();
                g.pose().translate(x + CELL_SIZE + 3, lineY, 0.0F);
                g.pose().scale(nsc, nsc, 1.0F);
                g.drawString(this.font, textLine, 0, 0, TITLE_COLOR, false);
                g.pose().popPose();
                lineY += 6.0F;
            }
            Component purpose = purposeOf(node);
            if (purpose != null) {
                lineY = y + 16.0F;
                for (FormattedCharSequence textLine : this.font.split(purpose, (int) (40 / nsc))) {
                    g.pose().pushPose();
                    g.pose().translate(x + CELL_SIZE + 3, lineY, 0.0F);
                    g.pose().scale(nsc, nsc, 1.0F);
                    g.drawString(this.font, textLine, 0, 0, PURPOSE_COLOR, false);
                    g.pose().popPose();
                    lineY += 6.0F;
                }
            }
            if (searching()) {
                // the empty cells are hidden by a search, so the frame of an item that matches is drawn here
                blend();
                g.blit(FRAME, x, y, 0, 0, CELL_SIZE, CELL_SIZE, CELL_SIZE, CELL_SIZE);
            }
            // the item is 1.5 times bigger than usual (24 px in the 27 px frame)
            g.pose().pushPose();
            g.pose().translate(x + 1, y + 1, 0.0F);
            g.pose().scale(1.5F, 1.5F, 1.0F);
            g.renderItem(stackOf(node), 0, 0);
            g.pose().popPose();
            if (node == selected) {
                blend();
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 200.0F); // over the item
                g.blit(SELECTION, x - 3, y - 3, 0, 0, 32, 32, 32, 32); // its hole is the 26 px body of the frame
                g.pose().popPose();
            }
        }
    }

    /** The selected item and, going down, everything it is made of. */
    private static List<Node> chainOf(List<Node> nodes, @Nullable Node start) {
        List<Node> chain = new java.util.ArrayList<>();
        if (start == null) {
            return chain;
        }
        java.util.ArrayDeque<Node> todo = new java.util.ArrayDeque<>();
        todo.add(start);
        while (!todo.isEmpty()) {
            Node n = todo.poll();
            if (!chain.contains(n)) {
                chain.add(n);
                for (var ingredient : n.ingredients()) {
                    Node from = findIn(nodes, ingredient.get());
                    if (from != null) {
                        todo.add(from);
                    }
                }
            }
        }
        return chain;
    }

    // ---------------------------------------------------------------- items structure

    private record Placed(Item item, @Nullable Node node, int cx, int y, int parent) {
    }

    /**
     * Tree of the selected item: the item on top, its ingredients under it, and so on (the gaps halve at every level).
     * Only the item on top shows its ordinary (vanilla) ingredients; deeper down only the items of the workbench go on,
     * or the tree would not fit.
     */
    private void place(List<Placed> out, List<Node> nodes, Item item, int depth, int cx, int parent) {
        int y = top() + 70 + (depth == 0 ? 0 : 41 + (depth - 1) * 40);
        int index = out.size();
        Node node = AssembleRecipes.find(item);
        out.add(new Placed(item, node, cx, y, index == 0 ? -1 : parent));
        if (node == null) {
            return;
        }
        List<Item> children = new java.util.ArrayList<>();
        for (var ingredient : node.ingredients()) {
            Item child = ingredient.get();
            if (depth == 0 || AssembleRecipes.find(child) != null) {
                children.add(child);
            }
        }
        int count = children.size();
        int gap = Math.max(28, 72 >> depth);
        if (count > 1) {
            gap = Math.min(gap, 190 / (count - 1));
        }
        for (int i = 0; i < count; i++) {
            place(out, nodes, children.get(i), depth + 1, cx + Math.round((i - (count - 1) / 2.0F) * gap), index);
        }
    }

    private void renderStructure(GuiGraphics g) {
        blend();
        int left = left();
        // Title of the screen, two lines, in the header band
        for (int i = 0; i < 2; i++) {
            Component line = valor(Component.translatable("gui.valor_cns.workbench.structure." + (i + 1)).getString());
            g.pose().pushPose();
            g.pose().translate(left + 10, top() + 44 + i * 9, 0.0F);
            g.pose().scale(0.8F, 0.8F, 1.0F);
            g.drawString(this.font, line, 0, 0, TITLE_COLOR, false);
            g.pose().popPose();
        }
        List<Node> nodes = AssembleRecipes.inTab(tab);
        List<Placed> placed = new java.util.ArrayList<>();
        place(placed, nodes, structureRoot.item().get(), 0, left + 121, -1);
        // lines first: from the parent down to a bar, and from the bar down to every child
        for (int i = 0; i < placed.size(); i++) {
            Placed parent = placed.get(i);
            int minX = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int childTop = 0;
            for (Placed child : placed) {
                if (child.parent() == i) {
                    minX = Math.min(minX, child.cx());
                    maxX = Math.max(maxX, child.cx());
                    childTop = child.y();
                }
            }
            if (minX == Integer.MAX_VALUE) {
                continue;
            }
            int bar = childTop - 7;
            g.fill(parent.cx(), parent.y() + 26, parent.cx() + 1, bar + 1, LINE_COLOR);
            g.fill(minX, bar, maxX + 1, bar + 1, LINE_COLOR);
            for (Placed child : placed) {
                if (child.parent() == i) {
                    g.fill(child.cx(), bar, child.cx() + 1, child.y(), LINE_COLOR);
                }
            }
        }
        for (Placed p : placed) {
            int x = p.cx() - 13;
            blend();
            g.blit(FRAME, x, p.y(), 0, 0, CELL_SIZE, CELL_SIZE, CELL_SIZE, CELL_SIZE);
            g.pose().pushPose();
            g.pose().translate(x + 1, p.y() + 1, 0.0F);
            g.pose().scale(1.5F, 1.5F, 1.0F);
            g.renderItem(new ItemStack(p.item()), 0, 0);
            g.pose().popPose();
            if (placed.indexOf(p) == structSel) {
                blend();
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 200.0F);
                g.blit(SELECTION, x - 3, p.y() - 3, 0, 0, 32, 32, 32, 32);
                g.pose().popPose();
            }
        }
    }

    @Nullable
    private static Node findIn(List<Node> nodes, Item item) {
        for (Node node : nodes) {
            if (node.item().get() == item) {
                return node;
            }
        }
        return null;
    }

    private void renderDescription(GuiGraphics g, int mouseX, int mouseY) {
        int left = left();
        int top = top();
        if (selected == null) {
            return; // the panel only shows when an item is selected
        }
        blend();
        boolean pressed = arrowDown && overArrow(mouseX, mouseY);
        ResourceLocation panel = structure && structSel == 0 ? (pressed ? DESCRIPTION_BACK_PRESSED : DESCRIPTION_BACK)
                : (pressed ? DESCRIPTION_PRESSED : DESCRIPTION);
        g.blit(panel, left + DESC_X, top + DESC_Y, 0, 0, DESC_W, DESC_H, DESC_W, DESC_H);
        ItemStack stack = stackOf(selected);

        // Name above the line: valor font, wrapped, centered in its area
        Component name = valor(stack.getHoverName().getString());
        float ns = 0.8F;
        List<FormattedCharSequence> nameLines = this.font.split(name, (int) (TEXT_W / ns));
        if (nameLines.size() > 2) {
            ns = 0.65F;
            nameLines = this.font.split(name, (int) (TEXT_W / ns));
        }
        float step = 9.0F * ns;
        float ny = top + (NAME_TOP + NAME_BOTTOM) / 2.0F - nameLines.size() * step / 2.0F;
        for (FormattedCharSequence line : nameLines) {
            int lw = this.font.width(line);
            g.pose().pushPose();
            g.pose().translate(left + TEXT_X + (TEXT_W - lw * ns) / 2.0F, ny, 0.0F);
            g.pose().scale(ns, ns, 1.0F);
            g.drawString(this.font, line, 0, 0, TITLE_COLOR, false);
            g.pose().popPose();
            ny += step;
        }

        // Stats and abilities under the line, scrollable
        int areaTop = top + TEXT_TOP;
        int areaBottom = top + TEXT_BOTTOM;
        g.enableScissor(left + TEXT_X - 2, areaTop - 3, left + TEXT_X + TEXT_W + 2, areaBottom);
        float y = areaTop - scroll;
        int wrap = (int) (TEXT_W / TEXT_SCALE);
        if (stack.getItem() instanceof ValorItem relic) {
            for (Component stat : relic.getStatLines()) {
                y = drawText(g, Component.literal(stat.getString()), left + TEXT_X, y, wrap, BODY_COLOR);
            }
            if (!relic.getStatLines().isEmpty()) {
                y += 4;
            }
            for (RelicAbility ability : relic.getAbilities()) {
                y = drawText(g, Component.literal(ability.name().getString()), left + TEXT_X, y, wrap, TITLE_COLOR);
                y = drawText(g, Component.literal(ability.description().apply(1).getString()), left + TEXT_X, y, wrap, BODY_COLOR);
                y += 4;
            }
        }
        g.disableScissor();
        int content = (int) (y + scroll - areaTop);
        this.maxScroll = Math.max(0, content - (areaBottom - areaTop));
        this.scroll = Mth.clamp(this.scroll, 0, this.maxScroll);

        // Assemble button and its cost (only for something that is assembled)
        if (selected.craftable()) {
            renderCost(g);
            renderButton(g, mouseX, mouseY);
        }
    }

    /** Nexus Crystals needed: green when the player has them, red when not. */
    private void renderCost(GuiGraphics g) {
        if (selected == null || selected.cost() <= 0 || this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        boolean creative = this.minecraft.player.getAbilities().instabuild;
        int have = AssembleRecipes.count(this.minecraft.player, com.valorcns.items.registry.ModItems.NEXUS_CRYSTAL.get());
        int x = left() + TEXT_X;
        int y = top() + 201;
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.renderItem(new ItemStack(com.valorcns.items.registry.ModItems.NEXUS_CRYSTAL.get()), 0, 0);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(x + 14, y + 3, 0.0F);
        g.pose().scale(TEXT_SCALE, TEXT_SCALE, 1.0F);
        g.drawString(this.font, "x" + selected.cost(), 0, 0, creative || have >= selected.cost() ? 0x9BE08B : 0xE66A6E, false);
        g.pose().popPose();
    }

    private float drawText(GuiGraphics g, Component text, int x, float y, int wrap, int color) {
        for (FormattedCharSequence line : this.font.split(text, wrap)) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0.0F);
            g.pose().scale(TEXT_SCALE, TEXT_SCALE, 1.0F);
            g.drawString(this.font, line, 0, 0, color, false);
            g.pose().popPose();
            y += 9.0F * TEXT_SCALE;
        }
        return y;
    }

    private void renderButton(GuiGraphics g, int mouseX, int mouseY) {
        boolean usable = canAssembleSelected();
        boolean hover = usable && overButton(mouseX, mouseY);
        if (hover && !buttonWasHover) {
            playUi(ModSounds.WEAPONS_SKILL_HOVER.get());
        }
        buttonWasHover = hover;
        boolean down = hover && GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(),
                GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        ResourceLocation texture = !usable ? BUTTON_UNAVAILABLE : down ? BUTTON_PRESSED : hover ? BUTTON_HOVER : BUTTON;
        int x = left() + BUTTON_X;
        int y = top() + BUTTON_Y;
        blend();
        g.blit(texture, x, y, 0, 0, BUTTON_W, BUTTON_H, BUTTON_W, BUTTON_H);

        // The textures have no text: "Assemble" is drawn on the left (the hammer is on the right)
        Component label = Component.translatable("gui.valor_cns.workbench.assemble");
        int main = !usable ? 0x7FA3B5 : down ? 0xBAB4B8 : 0xFFFFFF;
        int shadow = !usable ? 0x1D3E50 : down ? 0x834C0D : 0xB46C12;
        float s = 0.85F;
        // the free space of the texture is x 3..47 (the hammer is on the right)
        float tx = x + 3 + (44 - this.font.width(label) * s) / 2.0F;
        float ty = y + (BUTTON_H - 8 * s) / 2.0F - 0.5F;
        for (int pass = 0; pass < 2; pass++) {
            g.pose().pushPose();
            g.pose().translate(tx + (pass == 0 ? 1 : 0), ty + (pass == 0 ? 1 : 0), 0.0F);
            g.pose().scale(s, s, 1.0F);
            g.drawString(this.font, label, 0, 0, pass == 0 ? shadow : main, false);
            g.pose().popPose();
        }
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (searchBox != null) {
            boolean inside = mouseX >= left() + 258 && mouseX < left() + 336 && mouseY >= top() + 7 && mouseY < top() + 26;
            searchBox.setFocused(inside);
            if (inside) {
                searchBox.mouseClicked(mouseX, mouseY, button);
                return true;
            }
        }
        if (button == 0) {
            int left = left();
            int top = top();
            if (selected != null && overArrow(mouseX, mouseY)) {
                arrowDown = true; // switches on release, like a button
                return true;
            }
            Tab[] tabs = Tab.values();
            for (int i = 0; i < tabs.length; i++) {
                int y = top + TAB_Y + i * TAB_H;
                if (mouseX >= left + TAB_X && mouseX < left + TAB_X + TAB_W && mouseY >= y && mouseY < y + TAB_H) {
                    if (tabs[i] != tab) {
                        tab = tabs[i];
                        selected = null;
                        structure = false;
                        scroll = 0;
                        treeScroll = 0;
                        playUi(ModSounds.WEAPONS_SKILL_SELECT.get());
                    }
                    return true;
                }
            }
            if (structure && structureRoot != null) {
                // an item of the structure: click it to select it (its description shows; the arrow opens its own structure)
                List<Placed> placed = new java.util.ArrayList<>();
                place(placed, AssembleRecipes.inTab(tab), structureRoot.item().get(), 0, left() + 121, -1);
                for (int i = 0; i < placed.size(); i++) {
                    Placed p = placed.get(i);
                    int x = p.cx() - 13;
                    if (p.node() != null && mouseX >= x && mouseX < x + CELL_SIZE
                            && mouseY >= p.y() && mouseY < p.y() + CELL_SIZE) {
                        if (i != structSel) {
                            structSel = i;
                            selected = p.node();
                            if (p.node().tab() != tab) {
                                tab = p.node().tab(); // an item of another tab
                                treeScroll = 0;
                            }
                            scroll = 0;
                            playUi(ModSounds.WEAPONS_SKILL_SELECT.get());
                        }
                        return true;
                    }
                }
            }
            Node node = structure ? null : nodeAt(mouseX, mouseY);
            if (node != null) {
                if (node != selected) {
                    selected = node;
                    scroll = 0;
                    playUi(ModSounds.WEAPONS_SKILL_SELECT.get());
                }
                return true;
            }
            if (selected != null && selected.craftable() && overButton(mouseX, mouseY)) {
                if (canAssembleSelected()) {
                    ResourceLocation id = ForgeRegistries.ITEMS.getKey(selected.item().get());
                    if (id != null) {
                        ModNetwork.CHANNEL.sendToServer(new AssemblePacket(pos, id));
                    }
                    playUi(ModSounds.WEAPONS_SKILL_UPGRADE.get());
                } else {
                    playUi(ModSounds.WEAPONS_SKILLS_CANT_UPGRADE.get());
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && arrowDown) {
            arrowDown = false;
            if (selected != null && overArrow(mouseX, mouseY)) {
                if (!structure) {
                    structure = true; // open the structure of the selected item
                    structureRoot = selected;
                    structSel = 0;
                } else if (structSel == 0) {
                    structure = false; // back to the first screen, the item stays selected
                    ensureVisible(selected);
                } else {
                    structureRoot = selected; // open the structure of the selected ingredient
                    structSel = 0;
                }
                scroll = 0;
                playUi(ModSounds.WEAPONS_SKILL_SELECT.get());
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int left = left();
        int top = top();
        if (maxScroll > 0 && mouseX >= left + DESC_X && mouseX < left + DESC_X + DESC_W
                && mouseY >= top + TEXT_TOP && mouseY < top + TEXT_BOTTOM) {
            scroll = Mth.clamp(scroll - (int) (delta * 8), 0, maxScroll);
            return true;
        }
        if (!structure && mouseX < left + DESC_X && mouseY >= top + TAB_Y) {
            treeScroll = Mth.clamp(treeScroll - (int) (delta * 20), 0, maxTreeScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }
}
