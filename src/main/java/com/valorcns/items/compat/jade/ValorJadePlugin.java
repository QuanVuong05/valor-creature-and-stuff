package com.valorcns.items.compat.jade;

import com.valorcns.items.ValorItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade support (optional: this class is only loaded when Jade is installed): shows the magic armor of the entity that
 * the player looks at, right under the armor.
 */
@WailaPlugin
public class ValorJadePlugin implements IWailaPlugin {
    public static final ResourceLocation MAGIC_ARMOR = new ResourceLocation(ValorItems.MODID, "magic_armor");

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(MagicArmorProvider.INSTANCE, LivingEntity.class);
    }
}
