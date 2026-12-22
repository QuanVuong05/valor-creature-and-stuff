package com.valorcns.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.valorcns.ValorCnsMod;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Keys of Thunder Lord's Fist: Thunderstep (right mouse button, shared with Demon's Cleave) and Thunder Blast (V, shared with Souleater): each only works with its own weapon. */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ThunderstepKeys {
    private static final String CATEGORY = "key.categories.valor_cns";

    public static final KeyMapping THUNDERSTEP = new KeyMapping("key.valor_cns.thunderstep",
            KeyConflictContext.IN_GAME, InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, CATEGORY);
    public static final KeyMapping THUNDER_BLAST = new KeyMapping("key.valor_cns.thunder_blast",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);

    private ThunderstepKeys() {
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(THUNDERSTEP);
        event.register(THUNDER_BLAST);
    }
}
