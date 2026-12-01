package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.init.ModEffects;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client side of the Airborne effect, for the player's own keys: no movement, no jumping, and the attack, use and pick
 * block keys do nothing. The keys are cleared at the very start of every tick, before the game reads them, so mods that
 * hook the attack of the game (Better Combat) never see a click either.
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public class AirborneClientEvents {
    private static boolean airborne(Minecraft mc) {
        return mc.player != null && mc.player.hasEffect(ModEffects.AIRBORNE.get());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (!airborne(mc)) return;
        clear(mc.options.keyAttack);
        clear(mc.options.keyUse);
        clear(mc.options.keyPickItem);
    }

    private static void clear(KeyMapping key) {
        while (key.consumeClick()) {
            // the clicks that were waiting are thrown away
        }
        key.setDown(false);
    }

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (airborne(Minecraft.getInstance())) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!airborne(Minecraft.getInstance())) return;
        Input input = event.getInput();
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
    }
}
