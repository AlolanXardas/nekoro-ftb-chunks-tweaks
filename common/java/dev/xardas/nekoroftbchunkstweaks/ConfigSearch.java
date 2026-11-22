package dev.xardas.nekoroftbchunkstweaks;

import dev.ftb.mods.ftblibrary.config.ConfigValue;
import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.TextBox;
import dev.xardas.nekoroftbchunkstweaks.mixin.AbstractThreePanelScreenAccessor;
import net.minecraft.client.resources.language.I18n;

import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * A search box in the top bar of FTB Library's settings screen: while it has text, the list shows
 * only options whose name or id contains it (with their group headers), whether groups are collapsed or not.
 */
public final class ConfigSearch {

    private static final Map<EditConfigScreen, TextBox> BOXES = new WeakHashMap<>();
    /** Narrower than this and the box is left out (very small screens with a long title). */
    private static final int MIN_WIDTH = 50;

    private ConfigSearch() {
    }

    public static TextBox box(EditConfigScreen screen, Panel topPanel) {
        return BOXES.computeIfAbsent(screen, s -> {
            TextBox box = new TextBox(topPanel) {
                @Override
                public void onTextChanged() {
                    screen.refreshWidgets();
                    if (screen instanceof AbstractThreePanelScreenAccessor panels) {
                        panels.nekoroftbchunkstweaks$scrollBar().setValue(0);
                    }
                }
            };
            box.ghostText = I18n.get("nekoroftbchunkstweaks.search");
            return box;
        });
    }

    /** Places the box between the title (ending at titleRight) and rightLimit, or hides it. */
    public static void align(TextBox box, int titleRight, int rightLimit, int panelHeight) {
        int x = titleRight + 6;
        int width = rightLimit - x;
        if (width < MIN_WIDTH) {
            box.setPosAndSize(0, 0, 0, 0);
        } else {
            box.setPosAndSize(x, (panelHeight - 14) / 2, width, 14);
        }
    }

    public static boolean isFocused(EditConfigScreen screen) {
        TextBox box = BOXES.get(screen);
        return box != null && box.isFocused();
    }

    /** Lower-case search text, or "" when there is none. */
    public static String query(EditConfigScreen screen) {
        TextBox box = BOXES.get(screen);
        return box == null ? "" : box.getText().trim().toLowerCase(Locale.ROOT);
    }

    public static boolean matches(ConfigValue<?> value, String query) {
        return value.getName().toLowerCase(Locale.ROOT).contains(query) || value.id.toLowerCase(Locale.ROOT).contains(query);
    }
}
