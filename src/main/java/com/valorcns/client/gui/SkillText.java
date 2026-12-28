package com.valorcns.client.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * Colours the terms of a skill description. The lang strings mark the terms with tags, for example
 * "dealing 5 &lt;atk&gt;(+30% attack)&lt;/atk&gt; &lt;pd&gt;physical damage&lt;/pd&gt;"; the tags never reach the screen.
 * Text outside the tags keeps the colour the screen draws it with.
 */
public final class SkillText {
    private static final Map<String, Integer> COLORS = new HashMap<>();
    static {
        COLORS.put("atk", 0xFF9A3E);    // (+xx% attack)
        COLORS.put("pd", 0xD13450);     // physical damage
        COLORS.put("mp", 0x8F76CF);     // (+xx% magic power)
        COLORS.put("md", 0xB869D1);     // magic damage
        COLORS.put("td", 0xFFFFFF);     // true damage
        COLORS.put("heal", 0x65B16F);   // restore
        COLORS.put("mh", 0x65B16F);     // (+xx% max health)
        COLORS.put("sh", 0x93E2EC);     // shield
        COLORS.put("debuff", 0xE66A6E); // harmful effects
        COLORS.put("buff", 0x93E2EC);   // beneficial effects
    }

    private static final Pattern TAG = Pattern.compile("<(/?)([a-z]+)>");

    /** The component (already translated, with its arguments) with its tags turned into colours. */
    public static Component colorize(Component component) {
        String text = component.getString();
        MutableComponent out = Component.empty();
        Matcher m = TAG.matcher(text);
        int pos = 0;
        Integer color = null;
        while (m.find()) {
            Integer found = COLORS.get(m.group(2));
            if (found == null) {
                continue; // not one of ours: stays in the text
            }
            append(out, text.substring(pos, m.start()), color);
            color = m.group(1).isEmpty() ? found : null;
            pos = m.end();
        }
        append(out, text.substring(pos), color);
        return out;
    }

    private static void append(MutableComponent out, String piece, Integer color) {
        if (piece.isEmpty()) {
            return;
        }
        MutableComponent part = Component.literal(piece);
        if (color != null) {
            part.setStyle(Style.EMPTY.withColor(TextColor.fromRgb(color)));
        }
        out.append(part);
    }

    private SkillText() {}
}
