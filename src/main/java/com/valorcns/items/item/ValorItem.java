package com.valorcns.items.item;

import com.valorcns.items.client.ClientHooks;
import com.valorcns.items.relic.RelicAbility;
import com.valorcns.items.relic.RelicLocation;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Base class for every relic ("thanh di vat"): an item with a level stored in its NBT,
 * that is worn in a Curios slot and can be upgraded from its own UI.
 */
public abstract class ValorItem extends Item implements ICurioItem {
    public static final String LEVEL_TAG = "RelicLevel";

    protected ValorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** The keys of the two active abilities, for the descriptions (the upper icon first: "Y / H"). */
    public static Component activeKeys() {
        return Component.empty().append(Component.keybind("key.valor_cns.use_active_2"))
                .append(" / ").append(Component.keybind("key.valor_cns.use_active"));
    }

    /** Highest level the relic can reach. */
    public abstract int getMaxLevel();

    /** False for a relic with a single level: it has no level to show and no upgrade button. */
    public boolean isUpgradable() {
        return getMaxLevel() > 1;
    }

    /** Experience levels needed to go from {@code level} to {@code level + 1}. */
    public abstract int getUpgradeCost(int level);

    /** Curios slot identifier the relic is meant for (used for the UI). */
    public abstract String getSlotId();

    /** Abilities shown in the relic UI. */
    public abstract List<RelicAbility> getAbilities();

    /** Fixed bonuses (attributes) shown in the UI, one per line. */
    public List<Component> getStatLines() {
        return List.of();
    }

    public int getLevel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(LEVEL_TAG)) {
            return 1;
        }
        return Mth.clamp(tag.getInt(LEVEL_TAG), 1, getMaxLevel());
    }

    public void setLevel(ItemStack stack, int level) {
        stack.getOrCreateTag().putInt(LEVEL_TAG, Mth.clamp(level, 1, getMaxLevel()));
    }

    /** Relics never show the enchantment glint, whatever their level. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }


    /**
     * Attack speed the relic adds to the attribute (0.3 = +30%): shown as "+30%" instead of the raw "+0.3". The
     * attribute itself still gets the plain value (like Dawning Star). 0 = the relic has none.
     */
    protected double getAttackSpeedBonus() {
        return 0.0D;
    }

    private List<Component> withAttackSpeedPercent(List<Component> tooltips) {
        double bonus = getAttackSpeedBonus();
        if (bonus <= 0.0D) {
            return tooltips;
        }
        String id = Attributes.ATTACK_SPEED.getDescriptionId();
        List<Component> result = new ArrayList<>(tooltips.size() + 1);
        boolean replaced = false;
        for (Component line : tooltips) {
            if (!mentionsAttribute(line, id)) {
                result.add(line);
            } else if (!replaced) {
                result.add(Component.translatable("stat.valor_cns.attack_speed",
                        "+" + DeathSickleItem.formatNumber(bonus * 100.0D) + "%").withStyle(ChatFormatting.BLUE));
                replaced = true;
            }
        }
        return result;
    }

    /** Attribute of the cooldown reduction (another mod; nothing happens if it is absent). */
    protected static final ResourceLocation SCR_ID = new ResourceLocation("valor_cns", "scr");

    /** Cooldown reduction of the relic in percent (shown as "+5%" instead of the raw attribute value), 0 = none. */
    public double getCooldownReductionPercent() {
        return 0.0D;
    }

    /**
     * Curios lists the attribute modifiers with their raw value ("+0.05 Cooldown Reduction"): the line of the cooldown
     * reduction is replaced by one in percent ("+5% Cooldown Reduction").
     */
    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltips, ItemStack stack) {
        tooltips = withAttackSpeedPercent(tooltips);
        double percent = getCooldownReductionPercent();
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (percent <= 0.0D || scr == null) {
            return tooltips;
        }
        String id = scr.getDescriptionId();
        List<Component> result = new ArrayList<>(tooltips.size() + 1);
        boolean replaced = false;
        for (Component line : tooltips) {
            if (!mentionsAttribute(line, id)) {
                result.add(line);
            } else if (!replaced) {
                result.add(Component.translatable("stat.valor_cns.cooldown_reduction",
                        "+" + DeathSickleItem.formatNumber(percent) + "%").withStyle(ChatFormatting.BLUE));
                replaced = true;
            }
        }
        if (!replaced) {
            result.add(Component.translatable("stat.valor_cns.cooldown_reduction",
                    "+" + DeathSickleItem.formatNumber(percent) + "%").withStyle(ChatFormatting.BLUE));
        }
        return result;
    }

    private static boolean mentionsAttribute(Component line, String descriptionId) {
        if (line.getContents() instanceof TranslatableContents tc) {
            if (descriptionId.equals(tc.getKey())) {
                return true;
            }
            for (Object arg : tc.getArgs()) {
                if (arg instanceof Component c && mentionsAttribute(c, descriptionId)) {
                    return true;
                }
            }
        }
        for (Component sibling : line.getSiblings()) {
            if (mentionsAttribute(sibling, descriptionId)) {
                return true;
            }
        }
        return false;
    }

    /** Right click in hand: open the relic UI. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openRelicScreen(RelicLocation.hand(hand)));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Right click the relic with an empty cursor in the inventory or in a Curios slot: open the relic UI. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !other.isEmpty()) {
            return false;
        }
        if (slot.container != player.getInventory() && !RelicLocation.isCuriosSlot(slot)) {
            return false;
        }
        if (player.level().isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openRelicScreenForSlot(slot, stack));
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int lvl = getLevel(stack);
        if (isUpgradable()) {
            tooltip.add(Component.translatable("tooltip.valor_cns.level", lvl, getMaxLevel())
                    .withStyle(ChatFormatting.GOLD));
        }
        boolean first = true;
        for (RelicAbility ability : getAbilities()) {
            if (isUpgradable() || !first) {
                tooltip.add(Component.empty());
            }
            first = false;
            tooltip.add(ability.name().copy().withStyle(ability.upgradable() ? ChatFormatting.AQUA : ChatFormatting.YELLOW));
            tooltip.add(ability.description().apply(lvl).copy().withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.valor_cns.open_ui").withStyle(ChatFormatting.DARK_GRAY));
    }
}
