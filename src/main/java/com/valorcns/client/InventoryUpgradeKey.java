package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.valorcns.client.gui.DemonsCleaveSkillScreen;
import com.valorcns.client.gui.ThunderstepWeaponScreen;
import com.valorcns.item.DemonsCleaveItem;
import com.valorcns.item.ThunderLordFistItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The upgrade key (K) opens the upgrade screen of the weapon the mouse points at in an inventory screen (the player's
 * inventory, a chest, ...). The level is saved in each weapon, so the screen is for that very item.
 */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class InventoryUpgradeKey {
    private InventoryUpgradeKey() {
    }

    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        // "matches", not "isActiveAndMatches": the key is bound for the game, not for screens
        if (!SkillKeys.UPGRADE.matches(event.getKeyCode(), event.getScanCode())) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Slot slot = screen.getSlotUnderMouse();
        if (slot == null || !slot.hasItem() || slot.container != mc.player.getInventory()) return; // only the player's own items
        ItemStack stack = slot.getItem();
        int index = slot.getContainerSlot();

        if (stack.getItem() instanceof DemonsCleaveItem) {
            event.setCanceled(true);
            mc.player.closeContainer();
            mc.setScreen(new DemonsCleaveSkillScreen(index));
        } else if (stack.getItem() instanceof ThunderLordFistItem) {
            event.setCanceled(true);
            mc.player.closeContainer();
            mc.setScreen(new ThunderstepWeaponScreen(index));
        }
    }
}
