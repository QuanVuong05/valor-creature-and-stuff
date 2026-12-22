package com.valorcns.item;

import com.valorcns.client.renderer.DemonsCleaveRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import com.valorcns.skill.DemonsCleaveSkill;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Items;

/**
 * Demon's Cleave (Quy Kiem): two-handed, 30 attack damage, 0.9 attack speed, 4.5 attack range (the range and the
 * two-handed swing come from data/valor_cns/weapon_attributes/demons_cleave.json, read by Better Combat).
 * The tooltip shows the attribute value plus the base of the player: 1 + 29 = 30 damage, 4 - 3.1 = 0.9 speed.
 */
public class DemonsCleaveItem extends SwordItem {
    private static final Tier TIER = new Tier() {
        @Override
        public int getUses() {
            return 2500;
        }

        @Override
        public float getSpeed() {
            return 8.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 0.0F; // all the damage comes from the item attribute below
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return 15;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(Items.NETHERITE_INGOT);
        }
    };

    public DemonsCleaveItem() {
        super(TIER, 29, -3.1F, new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    }

    /** Unbreakable: no durability loss, no durability bar. */
    @Override
    public boolean canBeDepleted() {
        return false;
    }

    /** The held model (3D + unlit glow) is drawn by DemonsCleaveRenderer. */
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return DemonsCleaveRenderer.INSTANCE;
            }
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.valor_cns.demons_cleave.more",
                Component.keybind("key.valor_cns.demons_cleave_upgrade").withStyle(ChatFormatting.YELLOW))
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
