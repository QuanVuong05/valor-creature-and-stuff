package com.valorcns.items.compat.jade;

import com.valorcns.items.item.DeathSickleItem;
import com.valorcns.items.registry.ModAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.TooltipPosition;
import snownee.jade.api.config.IPluginConfig;

/**
 * A line with a purple armor icon and the magic armor value of the entity, under the armor line of Jade. The attribute
 * is synced to the clients, so nothing has to be sent by a server data provider. Nothing is shown when it is 0.
 */
public enum MagicArmorProvider implements IEntityComponentProvider {
    INSTANCE;

    @Override
    public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
        if (!(accessor.getEntity() instanceof LivingEntity living)) {
            return;
        }
        AttributeInstance attribute = living.getAttribute(ModAttributes.MAGIC_ARMOR.get());
        if (attribute == null || attribute.getValue() <= 0.0D) {
            return;
        }
        tooltip.add(new MagicArmorIcon());
        tooltip.append(Component.literal(DeathSickleItem.formatNumber(attribute.getValue())).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ResourceLocation getUid() {
        return ValorJadePlugin.MAGIC_ARMOR;
    }

    /** Just after the armor line of Jade (health and armor are at the start of the body). */
    @Override
    public int getDefaultPriority() {
        return TooltipPosition.BODY - 998;
    }
}
