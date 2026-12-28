package com.valorcns.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.valorcns.ValorCnsMod;
import com.valorcns.client.ClientThunderstepState;
import com.valorcns.item.ThunderLordFistItem;
import com.valorcns.network.ModNetwork;
import com.valorcns.network.ThunderstepActionPacket;
import com.valorcns.skill.GatheringThunderSkill;
import com.valorcns.skill.ThunderBlastSkill;
import com.valorcns.skill.ThunderstepSkill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Weapon screen (key K) of Thunder Lord's Fist: the same screen as the Demon's Brand one, with the "human" textures
 * (blue). Slots: the passive (thunder marks) and Thunderstep, with the upgrade of Thunderstep on the right.
 */
public class ThunderstepWeaponScreen extends Screen {
    private static final int W = 384;
    private static final int H = 256;
    private static final ResourceLocation BACKGROUND = tex("human_weapon_background");
    private static final ResourceLocation LAYOUT = tex("human_weapon_gui");
    /** The layout without the skill slots, the big icon square and the line under it. */
    private static final ResourceLocation LAYOUT_BASE = tex("human_weapon_gui_base");
    private static final ResourceLocation VALOR_FONT = new ResourceLocation(ValorCnsMod.MODID, "valor");
    private static final ResourceLocation BORDER = tex("lokheim_weapon_gui_border");
    private static final ResourceLocation BUTTON = tex("weapon_skill_upgrade_button");
    private static final ResourceLocation BUTTON_HOVER = tex("weapon_skill_upgrade_button_hover");
    private static final ResourceLocation BUTTON_PRESSED = tex("weapon_skill_upgrade_button_pressed");
    private static final ResourceLocation SELECTION = tex("weapons_skill_selection");

    private static final int WEAPON_X = 17, WEAPON_Y = 17, WEAPON_SIZE = 31;
    /** Tags under the names in the list, by slot: passive, Thunderstep, Thunder Blast, Gathering Thunder. */
    private static final SkillTags.Tag[][] TAGS = {
            {SkillTags.MAGIC},
            {SkillTags.MAGIC, SkillTags.MOVEMENT},
            {SkillTags.MAGIC, SkillTags.KNOCKBACK},
            {SkillTags.MAGIC, SkillTags.IRON_BODY}};
    private static final int SLOT_X = 63, SLOT_Y = 71, SLOT_SIZE = 18, SLOT_STEP = 40;
    private static final int BIG_X = 239, BIG_Y = 15, BIG_SIZE = 34;
    private static final int DETAIL_X = 236;
    private static final int TEXT_W = 136;

    /** Colours of the example: name and title blue, level and the selected slot orange, the rest white. */
    private static final int BLUE = 0x4E94DC;
    private static final int ORANGE = 0xF0AC48;

    private static final ResourceLocation SKILL_ICON = tex2("thunderstep_icon");
    private static final ResourceLocation PASSIVE_ICON = tex2("thunder_conductor_icon");
    private static final ResourceLocation BLAST_ICON = tex2("thunder_blast_icon");
    private static final ResourceLocation ULT_ICON = tex2("gathering_thunder_icon");
    /** Slots: 0 = passive (thunder marks), 1 = Thunderstep, 2 = Thunder Blast. Nothing is selected until the player clicks one. */
    private int selected = -1;
    private int hovered = -1;
    private static final float HOVER_GROW = 0.2F;

    private final long openedAt = net.minecraft.Util.getMillis();
    private static final long FADE_MS = 250;
    private long selectedAt;

    /** The icons row, the divider, the description and the upgrade button are 3 px lower than in the layout image. */
    private static final int DETAIL_SHIFT = 3;
    private static final int VIEW_TOP = 70 + DETAIL_SHIFT;
    private static final int VIEW_H = 168 - DETAIL_SHIFT;
    private int scrollY;
    private int maxScroll;

    private TextureButton upgradeButton;
    private boolean canPayNow;

    /** Inventory slot of the fist this screen is for. */
    private final int invSlot;

    public ThunderstepWeaponScreen(int invSlot) {
        super(Component.literal("Thunder Lord's Fist"));
        this.invSlot = invSlot;
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(ValorCnsMod.MODID, "textures/gui/weapon/" + name + ".png");
    }

    private static ResourceLocation tex2(String name) {
        return new ResourceLocation(ValorCnsMod.MODID, "textures/gui/skill/" + name + ".png");
    }

    @Override
    protected void init() {
        int left = (this.width - W) / 2;
        int top = (this.height - H) / 2;
        this.upgradeButton = this.addRenderableWidget(new TextureButton(left + 304 - 42, top + 205, 84, 21,
                b -> {
                    if (this.canPayNow) ModNetwork.CHANNEL.sendToServer(ThunderstepActionPacket.upgrade(
                            this.selected == 3 ? ThunderstepActionPacket.UPGRADE_ULTIMATE
                                    : this.selected == 2 ? ThunderstepActionPacket.UPGRADE_BLAST : ThunderstepActionPacket.UPGRADE, this.invSlot));
                }));
    }

    /** Upgrade button: the textures already carry the "Upgrade" text (normal / hover / pressed). */
    private static class TextureButton extends Button {
        private boolean wasHover;
        /** false = darkened, no hover, and the click gives the "can't upgrade" sound. */
        boolean usable = true;
        float alpha = 1.0F;
        /** The button is only there inside this part of the screen (the scrolling area). */
        int clipTop = 0;
        int clipBottom = Integer.MAX_VALUE;

        TextureButton(int x, int y, int w, int h, OnPress onPress) {
            super(x, y, w, h, Component.translatable("gui.valor_cns.upgrade"), onPress, DEFAULT_NARRATION);
        }

        @Override
        protected boolean clicked(double mouseX, double mouseY) {
            return mouseY >= clipTop && mouseY < clipBottom && super.clicked(mouseX, mouseY);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            super.onClick(mouseX, mouseY);
            this.setFocused(false); // no lingering focus highlight after the click
        }

        /** Click sound of the button: the end portal frame being filled (instead of the normal UI click). */
        @Override
        public void playDownSound(net.minecraft.client.sounds.SoundManager sounds) {
            playUi(this.usable ? com.valorcns.init.ModSounds.WEAPONS_SKILL_UPGRADE.get()
                    : com.valorcns.init.ModSounds.WEAPONS_SKILLS_CANT_UPGRADE.get());
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            ResourceLocation texture = BUTTON;
            // Only the mouse counts: the button keeps the keyboard focus after a click, which made the hover texture stay
            boolean hover = this.usable && this.visible && this.isHovered() && mouseY >= clipTop && mouseY < clipBottom;
            if (hover && !wasHover) playUi(com.valorcns.init.ModSounds.WEAPONS_SKILL_HOVER.get());
            wasHover = hover;
            if (hover) {
                boolean down = org.lwjgl.glfw.GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(),
                        org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
                texture = down ? BUTTON_PRESSED : BUTTON_HOVER;
            }
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (!this.usable) RenderSystem.setShaderColor(0.5F, 0.5F, 0.5F, this.alpha);
            else RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, this.alpha);
            g.blit(texture, this.getX(), this.getY(), 0, 0, this.width, this.height, this.width, this.height);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

            // The textures have no text: the (translated) word is drawn on them, white with the orange-brown shadow of the texture
            if (this.alpha >= 4 / 255.0F) {
                boolean pressed = texture == BUTTON_PRESSED;
                float dim = this.usable ? 1.0F : 0.5F;
                int main = pressed ? 0xBAB4B8 : 0xFFFFFF;
                int shadow = pressed ? 0x834C0D : 0xB46C12;
                net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
                int tx = this.getX() + (this.width - font.width(this.getMessage())) / 2;
                int ty = this.getY() + 6; // the capitals (7px) are in rows 7..13 of the 21px button: centred
                g.drawString(font, this.getMessage(), tx + 1, ty + 1, withAlpha(darken(shadow, dim), this.alpha), false);
                g.drawString(font, this.getMessage(), tx, ty, withAlpha(darken(main, dim), this.alpha), false);
            }
        }
    }

    /** Volume of the screen sounds (vanilla UI sounds use 0.25 with louder files; these files are quieter). */
    private static final float SOUND_VOLUME = 1.0F;

    private static void playUi(net.minecraft.sounds.SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound, 1.0F, SOUND_VOLUME));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int left = (this.width - W) / 2;
            int top = (this.height - H) / 2;
            for (int i = 0; i < 4; i++) {
                int sx = left + SLOT_X;
                int sy = top + SLOT_Y + i * SLOT_STEP;
                if (mouseX >= sx - 3 && mouseX < sx + SLOT_SIZE + 3 && mouseY >= sy - 3 && mouseY < sy + SLOT_SIZE + 3) {
                    if (slotAlpha(i) < 1.0F) return true; // not there yet (opening animation)
                    if (this.selected != i) {
                        this.selectedAt = net.minecraft.Util.getMillis();
                        this.scrollY = 0;
                    }
                    this.selected = i;
                    playUi(com.valorcns.init.ModSounds.WEAPONS_SKILL_SELECT.get());
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- animation helpers ----
    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
    }

    /** 0 -> 1 between start and start + duration (ms). */
    private static float prog(long t, long start, long duration) {
        return clamp01((t - start) / (float) duration);
    }

    private static int lerp(float p, int from, int to) {
        return from + Math.round((to - from) * p);
    }

    /** Appearance of the slot: 0 = the passive, 1 = Thunderstep. */
    private float slotAlpha(int slot) {
        return prog(net.minecraft.Util.getMillis() - openedAt - FADE_MS, slot == 0 ? 1250 : (slot == 1 ? 1700 : (slot == 2 ? 2150 : 2600)), 150);
    }

    private static int darken(int rgb, float k) {
        return (Math.round(((rgb >> 16) & 255) * k) << 16) | (Math.round(((rgb >> 8) & 255) * k) << 8) | Math.round((rgb & 255) * k);
    }

    private static int withAlpha(int rgb, float alpha) {
        return (Math.round(clamp01(alpha) * 255.0F) << 24) | (rgb & 0xFFFFFF);
    }

    /** Draws a part of a texture of the screen (same position as in the 384x256 texture), faded. */
    /** Like piece, but drawn dy pixels lower than where it sits in the layout image. */
    private static void pieceAt(GuiGraphics g, ResourceLocation texture, int left, int top, int u, int v, int w, int h, int dy, float alpha) {
        if (w <= 0 || h <= 0 || alpha <= 0.0F) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(texture, left + u, top + v + dy, u, v, w, h, W, H);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void piece(GuiGraphics g, ResourceLocation texture, int left, int top, int u, int v, int w, int h, float alpha) {
        if (w <= 0 || h <= 0 || alpha <= 0.0F) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(texture, left + u, top + v, u, v, w, h, W, H);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Player player = Minecraft.getInstance().player;
        if (player == null || this.invSlot < 0 || this.invSlot >= player.getInventory().getContainerSize()
                || !(player.getInventory().getItem(this.invSlot).getItem() instanceof ThunderLordFistItem)) {
            this.onClose();
            return;
        }
        ItemStack stack = player.getInventory().getItem(this.invSlot);
        boolean blast = this.selected == 2;
        boolean ult = this.selected == 3;
        int level = ult ? Math.max(1, Math.min(GatheringThunderSkill.getLevel(stack), GatheringThunderSkill.MAX_LEVEL))
                : blast ? Math.max(1, Math.min(ThunderBlastSkill.getLevel(stack), ThunderBlastSkill.MAX_LEVEL))
                : Math.max(1, Math.min(ThunderstepSkill.getLevel(stack), ThunderstepSkill.MAX_LEVEL));
        boolean max = level >= (ult ? GatheringThunderSkill.MAX_LEVEL : ThunderstepSkill.MAX_LEVEL);
        int cost = ThunderstepSkill.UPGRADE_COST_LEVELS;
        boolean canPay = player.getAbilities().instabuild || player.experienceLevel >= cost;
        this.canPayNow = canPay;
        this.upgradeButton.usable = canPay;

        long now = net.minecraft.Util.getMillis();
        long t = now - openedAt - FADE_MS;
        float fade = prog(now - openedAt, 0, FADE_MS);
        long dt = now - selectedAt;

        g.fillGradient(0, 0, this.width, this.height, withAlpha(0x101010, 0.75F * fade), withAlpha(0x101010, 0.82F * fade));
        int left = (this.width - W) / 2;
        int top = (this.height - H) / 2;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, fade);
        g.blit(BACKGROUND, left, top, 0, 0, W, H, W, H);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // 1. The weapon first
        float itemAlpha = prog(t, 0, 200);
        piece(g, LAYOUT_BASE, left, top, WEAPON_X, WEAPON_Y, WEAPON_SIZE, WEAPON_SIZE, itemAlpha);
        if (itemAlpha > 0.3F) {
            g.pose().pushPose();
            g.pose().translate(left + WEAPON_X, top + WEAPON_Y, 0.0F);
            float s = WEAPON_SIZE / 16.0F;
            g.pose().scale(s, s, 1.0F);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
        }
        float nameAlpha = prog(t, 1000, 150);
        if (nameAlpha >= 4 / 255.0F) {
            g.drawString(this.font, Component.literal(stack.getHoverName().getString().toUpperCase(java.util.Locale.ROOT))
                    .withStyle(net.minecraft.network.chat.Style.EMPTY.withFont(VALOR_FONT)), left + 56, top + 20,
                    withAlpha(BLUE, nameAlpha), false);
        }

        // 2. Red dot on the top, the two red lines (frame) run down, the dot under it
        if (t >= 250) piece(g, LAYOUT_BASE, left, top, 30, 12, 5, 5, 1.0F);
        float top1 = prog(t, 350, 300);
        int r = lerp(top1, 2, 18);
        if (t >= 350) piece(g, LAYOUT_BASE, left, top, Math.max(14, 32 - r), 12, Math.min(51, 32 + r) - Math.max(14, 32 - r), 5, 1.0F);
        int sideH = lerp(prog(t, 650, 200), 0, 32);
        piece(g, LAYOUT_BASE, left, top, 14, 17, 4, sideH, 1.0F);
        piece(g, LAYOUT_BASE, left, top, 47, 17, 4, sideH, 1.0F);
        int bottomK = lerp(prog(t, 850, 150), 0, 19); // 19 so that the two halves overlap on the centre column (x=32)
        piece(g, LAYOUT_BASE, left, top, 14, 48, bottomK, 5, 1.0F);
        piece(g, LAYOUT_BASE, left, top, 51 - bottomK, 48, bottomK, 5, 1.0F);

        // 3. Dark red line down, dark dot, the passive; again for the skill
        piece(g, LAYOUT_BASE, left, top, 32, 53, 1, lerp(prog(t, 1000, 200), 0, 26), 1.0F);
        if (t >= 1200) piece(g, LAYOUT_BASE, left, top, 30, 79, 5, 3, 1.0F);
        piece(g, LAYOUT_BASE, left, top, 32, 82, 1, lerp(prog(t, 1450, 200), 0, 37), 1.0F);
        if (t >= 1650) piece(g, LAYOUT_BASE, left, top, 30, 119, 5, 3, 1.0F);
        piece(g, LAYOUT_BASE, left, top, 32, 122, 1, lerp(prog(t, 1900, 200), 0, 37), 1.0F);
        if (t >= 2100) piece(g, LAYOUT_BASE, left, top, 30, 159, 5, 3, 1.0F);
        piece(g, LAYOUT_BASE, left, top, 32, 162, 1, lerp(prog(t, 2350, 200), 0, 37), 1.0F);
        if (t >= 2550) piece(g, LAYOUT_BASE, left, top, 30, 199, 5, 4, 1.0F);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, fade);
        g.blit(BORDER, left - 8, top - 8, 0, 0, 400, 272, 400, 272);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        int sx = left + SLOT_X;
        ResourceLocation[] icons = {PASSIVE_ICON, SKILL_ICON, BLAST_ICON, ULT_ICON};
        String[] names = {"skill.valor_cns.thunder_conductor.name", "skill.valor_cns.thunderstep.name", "skill.valor_cns.thunder_blast.name",
                "skill.valor_cns.gathering_thunder.name"};
        int newHover = -1;
        for (int i = 0; i < 4; i++) {
            float alpha = slotAlpha(i);
            if (alpha <= 0.0F) continue;
            int sy = top + SLOT_Y + i * SLOT_STEP;
            piece(g, LAYOUT, left, top, SLOT_X, SLOT_Y + i * SLOT_STEP, SLOT_SIZE, SLOT_SIZE, alpha);
            boolean hover = alpha >= 1.0F && mouseX >= sx - 3 && mouseX < sx + SLOT_SIZE + 3 && mouseY >= sy - 3 && mouseY < sy + SLOT_SIZE + 3;
            if (hover) newHover = i;
            float grow = hover ? 1.0F + HOVER_GROW : 1.0F;
            g.pose().pushPose();
            g.pose().translate(sx + 9, sy + 9, 0.0F);
            g.pose().scale(grow, grow, 1.0F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
            g.blit(icons[i], -8, -8, 0, 0, 16, 16, 16, 16);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            g.pose().popPose();
            if (selected == i) {
                g.blit(SELECTION, sx - 3, sy - 3, 0, 0, 24, 24, 24, 24);
            }
            if (alpha >= 4 / 255.0F) {
                SkillTags.Tag[] tags = TAGS[i];
                g.drawString(this.font, Component.translatable(names[i]), left + 90, tags.length > 0 ? sy + 1 : sy + 5,
                        withAlpha(selected == i ? ORANGE : hover ? 0xDDDDDD : 0xBDBDBD, alpha), false);
                SkillTags.draw(g, this.font, left + 90, sy + 14, alpha, tags);
            }
        }

        if (newHover != hovered) {
            hovered = newHover;
            if (hovered >= 0) playUi(com.valorcns.init.ModSounds.WEAPONS_SKILL_HOVER.get());
        }

        boolean buttonShown = false;
        float buttonAlpha = 0.0F;
        if (selected >= 0) {
            boolean passive = selected == 0;
            ResourceLocation bigIcon = icons[selected];
            String nameKey = names[selected];
            float headAlpha = prog(dt, 0, 150);
            piece(g, LAYOUT, left, top, BIG_X, BIG_Y, BIG_SIZE, BIG_SIZE, headAlpha);
            g.pose().pushPose();
            g.pose().translate(left + BIG_X + 1, top + BIG_Y + 1, 0.0F);
            g.pose().scale(2.0F, 2.0F, 1.0F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, headAlpha);
            g.blit(bigIcon, 0, 0, 0, 0, 16, 16, 16, 16);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            g.pose().popPose();
            if (headAlpha >= 4 / 255.0F) {
                g.drawString(this.font, Component.translatable(nameKey), left + 280, top + 20, withAlpha(BLUE, headAlpha), false);
                g.drawString(this.font, passive ? Component.translatable("skill.valor_cns.demon_state.type")
                        : (max ? Component.translatable("gui.valor_cns.level_max") : Component.translatable("gui.valor_cns.level", level)),
                        left + 280, top + 38, withAlpha(ORANGE, headAlpha), false);
                if (!passive) {
                    int cdTicks = ult ? GatheringThunderSkill.cooldownTicks(level)
                            : blast ? ThunderBlastSkill.cooldownTicks(level) : ThunderstepSkill.cooldownTicks(level);
                    SkillCostRow.draw(g, this.font, left + DETAIL_X, top + 51 + DETAIL_SHIFT, headAlpha,
                            num(com.valorcns.util.SkillCooldown.apply(net.minecraft.client.Minecraft.getInstance().player, cdTicks) / 20.0D) + "s", 0);
                }
            }

            float front = prog(dt, 200, 350) * (72 + 16);
            for (int x = 0; x < 144; x += 4) {
                float distance = Math.abs(x + 2 - 72);
                pieceAt(g, LAYOUT, left, top, 232 + x, 61, 4, 5, DETAIL_SHIFT, clamp01((front - distance) / 16.0F));
            }

            float ds = 0.75F;
            int wrap = Math.round(TEXT_W / ds);
            java.util.List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
            java.util.List<Integer> colors = new java.util.ArrayList<>();
            java.util.List<Integer> ys = new java.util.ArrayList<>();
            int y = 0;
            java.util.List<Object[]> blocks = new java.util.ArrayList<>();
            if (passive) {
                blocks.add(new Object[]{SkillText.colorize(Component.translatable("skill.valor_cns.thunder_conductor.description")), 0xBDBDBD});
            } else if (ult) {
                blocks.add(new Object[]{SkillText.colorize(Component.translatable("skill.valor_cns.gathering_thunder.description",
                        num(GatheringThunderSkill.strikeDamageAtLevel(level)), num(GatheringThunderSkill.shieldAtLevel(level)),
                        num(GatheringThunderSkill.landingDamageAtLevel(level)), num(GatheringThunderSkill.bounceDamageAtLevel(level)))), 0xBDBDBD});
                if (!max) {
                    int nxt = level + 1;
                    blocks.add(new Object[]{stat("gui.valor_cns.stat.gathering_thunder_strike", num(GatheringThunderSkill.strikeDamageAtLevel(level)),
                            num(GatheringThunderSkill.strikeDamageAtLevel(nxt))), 0x88FF88});
                    blocks.add(new Object[]{stat("gui.valor_cns.stat.gathering_thunder_shield", num(GatheringThunderSkill.shieldAtLevel(level)),
                            num(GatheringThunderSkill.shieldAtLevel(nxt))), 0x88FF88});
                    blocks.add(new Object[]{stat("gui.valor_cns.stat.gathering_thunder_landing", num(GatheringThunderSkill.landingDamageAtLevel(level)),
                            num(GatheringThunderSkill.landingDamageAtLevel(nxt))), 0x88FF88});
                    blocks.add(new Object[]{stat("gui.valor_cns.stat.gathering_thunder_bounce", num(GatheringThunderSkill.bounceDamageAtLevel(level)),
                            num(GatheringThunderSkill.bounceDamageAtLevel(nxt))), 0x88FF88});
                    blocks.add(new Object[]{stat("gui.valor_cns.cooldown", num(com.valorcns.util.SkillCooldown.apply(net.minecraft.client.Minecraft.getInstance().player, GatheringThunderSkill.cooldownTicks(level)) / 20.0D) + "s",
                            num(com.valorcns.util.SkillCooldown.apply(net.minecraft.client.Minecraft.getInstance().player, GatheringThunderSkill.cooldownTicks(nxt)) / 20.0D) + "s"), 0x88FF88});
                }
            } else if (blast) {
                blocks.add(new Object[]{SkillText.colorize(Component.translatable("skill.valor_cns.thunder_blast.description",
                        num(ThunderBlastSkill.damageAtLevel(level)))), 0xBDBDBD});
                if (!max) {
                    int nxt = level + 1;
                    blocks.add(new Object[]{stat("gui.valor_cns.stat.thunder_blast_damage", num(ThunderBlastSkill.damageAtLevel(level)),
                            num(ThunderBlastSkill.damageAtLevel(nxt))), 0x88FF88});
                    blocks.add(new Object[]{stat("gui.valor_cns.cooldown", num(com.valorcns.util.SkillCooldown.apply(net.minecraft.client.Minecraft.getInstance().player, ThunderBlastSkill.cooldownTicks(level)) / 20.0D) + "s",
                            num(com.valorcns.util.SkillCooldown.apply(net.minecraft.client.Minecraft.getInstance().player, ThunderBlastSkill.cooldownTicks(nxt)) / 20.0D) + "s"), 0x88FF88});
                }
            } else {
                blocks.add(new Object[]{SkillText.colorize(Component.translatable("skill.valor_cns.thunderstep.description",
                        num(ThunderstepSkill.damageAtLevel(level)), num(ThunderstepSkill.shieldAtLevel(level)))), 0xBDBDBD});
                if (!max) {
                    int nxt = level + 1;
                    blocks.add(new Object[]{stat("gui.valor_cns.stat.thunderstep_damage", num(ThunderstepSkill.damageAtLevel(level)),
                            num(ThunderstepSkill.damageAtLevel(nxt))), 0x88FF88});
                    blocks.add(new Object[]{stat("gui.valor_cns.stat.thunderstep_shield", num(ThunderstepSkill.shieldAtLevel(level)),
                            num(ThunderstepSkill.shieldAtLevel(nxt))), 0x88FF88});
                    blocks.add(new Object[]{stat("gui.valor_cns.cooldown", num(com.valorcns.util.SkillCooldown.apply(net.minecraft.client.Minecraft.getInstance().player, ThunderstepSkill.cooldownTicks(level)) / 20.0D) + "s",
                            num(com.valorcns.util.SkillCooldown.apply(net.minecraft.client.Minecraft.getInstance().player, ThunderstepSkill.cooldownTicks(nxt)) / 20.0D) + "s"), 0x88FF88});
                }
            }
            for (Object[] block : blocks) {
                for (net.minecraft.util.FormattedCharSequence line : this.font.split((Component) block[0], wrap)) {
                    lines.add(line);
                    colors.add((Integer) block[1]);
                    ys.add(y);
                    y += 10;
                }
                // the stats stay together, the other blocks have a gap
                y += (blocks.indexOf(block) >= 1 && blocks.indexOf(block) < blocks.size() - 1) ? 0 : 5;
            }
            long lineStart = 650;
            boolean hasButton = !passive && !max;
            int textH = Math.round(y * ds);
            int costH = Math.round(10 * ds);
            int contentH = textH + (hasButton ? costH + 2 + 21 : 0);
            maxScroll = Math.max(0, contentH - VIEW_H);
            scrollY = Math.max(0, Math.min(scrollY, maxScroll));
            int viewTop = top + VIEW_TOP;
            g.enableScissor(left + DETAIL_X - 4, viewTop, left + 376, viewTop + VIEW_H);
            g.pose().pushPose();
            g.pose().translate(left + DETAIL_X, viewTop - scrollY, 0.0F);
            g.pose().scale(ds, ds, 1.0F);
            for (int i = 0; i < lines.size(); i++) {
                float a = prog(dt, lineStart + i * 70L, 150);
                if (a < 4 / 255.0F) break;
                g.drawString(this.font, lines.get(i), 0, ys.get(i), withAlpha(colors.get(i), a), false);
            }
            g.pose().popPose();
            if (hasButton) {
                float ca = prog(dt, lineStart + lines.size() * 70L, 150);
                Component costLine = Component.translatable("gui.valor_cns.cost", cost);
                if (ca >= 4 / 255.0F) {
                    float cw = this.font.width(costLine) * ds;
                    g.pose().pushPose();
                    g.pose().translate(left + 304 - cw / 2.0F, viewTop - scrollY + textH, 0.0F);
                    g.pose().scale(ds, ds, 1.0F);
                    g.drawString(this.font, costLine, 0, 0, withAlpha(canPay ? 0x88FF88 : 0xFF5555, ca), false);
                    g.pose().popPose();
                }
            }
            g.disableScissor();
            if (maxScroll > 0) {
                int barH = Math.max(12, VIEW_H * VIEW_H / contentH);
                int barY = viewTop + (VIEW_H - barH) * scrollY / maxScroll;
                g.fill(left + 376 - 2, viewTop, left + 376, viewTop + VIEW_H, 0x30FFFFFF);
                g.fill(left + 376 - 2, barY, left + 376, barY + barH, 0xA0FFFFFF);
            }

            long buttonStart = lineStart + (lines.size() + 1) * 70L + 100;
            buttonAlpha = prog(dt, buttonStart, 200);
            buttonShown = hasButton && buttonAlpha > 0.0F;
            this.upgradeButton.setX(left + 304 - 42);
            this.upgradeButton.setY(viewTop + textH + costH + 2 - scrollY);
            this.upgradeButton.clipTop = viewTop;
            this.upgradeButton.clipBottom = viewTop + VIEW_H;
        } else {
            maxScroll = 0;
            scrollY = 0;
        }
        this.upgradeButton.visible = buttonShown;
        this.upgradeButton.alpha = buttonAlpha;
        g.enableScissor(left + DETAIL_X - 4, top + VIEW_TOP, left + 376, top + VIEW_TOP + VIEW_H);
        super.render(g, mouseX, mouseY, partialTick);
        g.disableScissor();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll > 0 && mouseX >= (this.width - W) / 2.0 + DETAIL_X - 4 && mouseY >= (this.height - H) / 2.0 + VIEW_TOP) {
            scrollY = Math.max(0, Math.min(maxScroll, scrollY - (int) Math.signum(delta) * 14));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private static Component stat(String nameKey, String from, String to) {
        return Component.translatable(nameKey).append(": " + from + " -> " + to);
    }

    private static Component cooldownLine(String value) {
        return Component.translatable("gui.valor_cns.cooldown").append(": " + value);
    }

    /** 2.5 / 3 / 4.5 ... without a useless ".0" or ".00". */
    private static String num(double value) {
        String text = String.format(java.util.Locale.ROOT, "%.2f", value);
        return text.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
