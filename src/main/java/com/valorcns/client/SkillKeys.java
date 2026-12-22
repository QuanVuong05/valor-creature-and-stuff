package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * The skill keys shared by every weapon: Normal skill 1 (right mouse button), Normal skill 2 (V), Ultimate (R) and the
 * weapon upgrade screen (K). Each weapon reads the same keys, so they work only with the weapon that has that skill.
 */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class SkillKeys {
    private static final String CATEGORY = "key.categories.valor_cns";

    public static final KeyMapping SKILL = new KeyMapping("key.valor_cns.skill_1",
            KeyConflictContext.IN_GAME, InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, CATEGORY);
    public static final KeyMapping ULTIMATE = new KeyMapping("key.valor_cns.ultimate",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping SOULEATER = new KeyMapping("key.valor_cns.skill_2",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping UPGRADE = new KeyMapping("key.valor_cns.demons_cleave_upgrade",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(SKILL);
        event.register(ULTIMATE);
        event.register(SOULEATER);
        event.register(UPGRADE);
    }
}
