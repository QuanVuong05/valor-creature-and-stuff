package com.valorcns.items.item;

import com.valorcns.client.renderer.NexusCrystalRenderer;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Nexus Crystal: only a cost for the Mechanical Workbench. Its glow is drawn by NexusCrystalRenderer. */
public class NexusCrystalItem extends Item {
    public NexusCrystalItem(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return NexusCrystalRenderer.INSTANCE;
            }
        });
    }
}
