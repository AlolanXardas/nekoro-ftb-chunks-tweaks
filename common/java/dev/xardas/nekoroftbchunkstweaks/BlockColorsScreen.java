package dev.xardas.nekoroftbchunkstweaks;

import dev.ftb.mods.ftblibrary.config.ColorConfig;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.icon.ItemIcon;
import dev.ftb.mods.ftblibrary.ui.Button;
import dev.ftb.mods.ftblibrary.ui.ColorSelectorPanel;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.TextField;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.ui.misc.AbstractButtonListScreen;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Editor for the custom block colors: one row per block with its item icon, name, id and color.
 * Click a row to change the color, right-click or the X to remove it. Changes count only after
 * Accept; the caller decides where they go (the settings screen's pending value, or the config).
 */
public class BlockColorsScreen extends AbstractButtonListScreen {

    private static final int ROW_HEIGHT = 20;

    private final Map<ResourceLocation, Integer> colors;
    private final Consumer<List<String>> onAccept;

    public BlockColorsScreen(List<String> lines, Consumer<List<String>> onAccept) {
        this.colors = TweaksConfig.parseCustomColors(lines);
        this.onAccept = onAccept;
        setTitle(Component.translatable("nekoroftbchunkstweaks.editor.title"));
        setHasSearchBox(true);
        setBorder(1, 1, 1);
    }

    @Override
    public boolean onInit() {
        setWidth(Math.min(320, getWindow().getGuiScaledWidth() - 20));
        setHeight((int) (getWindow().getGuiScaledHeight() * 0.8F));
        return true;
    }

    @Override
    public void addButtons(Panel panel) {
        if (colors.isEmpty()) {
            panel.add(new TextField(panel).setMaxWidth(panel.width - 10)
                    .setText(Component.translatable("nekoroftbchunkstweaks.editor.empty").withStyle(ChatFormatting.GRAY)));
            return;
        }
        colors.forEach((id, rgb) -> panel.add(new Row(panel, id, rgb)));
    }

    @Override
    protected void doAccept() {
        onAccept.accept(TweaksConfig.formatCustomColors(colors));
        closeGui(true);
    }

    @Override
    protected void doCancel() {
        closeGui(true);
    }

    private class Row extends Button {
        private final ResourceLocation id;
        private final Icon icon;
        private final Component name;

        Row(Panel panel, ResourceLocation id, int rgb) {
            super(panel);
            this.id = id;
            setHeight(ROW_HEIGHT);
            Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            if (block == null) {
                icon = ItemIcon.getItemIcon(Items.BARRIER);
                name = Component.literal(id.toString()).withStyle(ChatFormatting.RED);
            } else {
                icon = block.asItem() == Items.AIR ? Icon.empty() : ItemIcon.getItemIcon(block.asItem());
                name = Names.block(block);
            }
            // Used by the search box of AbstractButtonListScreen.
            setTitle(Component.literal(name.getString() + " " + id));
        }

        private boolean overRemove() {
            return getMouseX() >= getX() + width - 18;
        }

        @Override
        public void draw(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
            drawBackground(graphics, theme, x, y, w, h);
            icon.draw(graphics, x + 2, y + 2, 16, 16);
            theme.drawString(graphics, name, x + 22, y + 2);
            theme.drawString(graphics, Component.literal(id.toString()).withStyle(ChatFormatting.DARK_GRAY), x + 22, y + 11);
            int square = x + w - 40;
            Color4I.BLACK.draw(graphics, square - 1, y + 3, 16, 14);
            Color4I.rgb(colors.getOrDefault(id, 0)).draw(graphics, square, y + 4, 14, 12);
            (isMouseOver() && overRemove() ? Icons.REMOVE : Icons.REMOVE_GRAY).draw(graphics, x + w - 18, y + 2, 16, 16);
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            list.add(Component.translatable(overRemove() ? "nekoroftbchunkstweaks.editor.remove" : "nekoroftbchunkstweaks.editor.change"));
        }

        @Override
        public void onClicked(MouseButton button) {
            playClickSound();
            if (button.isRight() || overRemove()) {
                colors.remove(id);
                BlockColorsScreen.this.refreshWidgets();
                return;
            }
            ColorConfig config = new ColorConfig();
            config.setValue(Color4I.rgb(colors.getOrDefault(id, 0)));
            ColorSelectorPanel.popupAtMouse(BlockColorsScreen.this, config, accepted -> {
                if (accepted) {
                    colors.put(id, config.getValue().rgb() & 0xFFFFFF);
                }
            });
        }
    }

    /** Lower-case text the search box compares with. */
    @Override
    public String getFilterText(dev.ftb.mods.ftblibrary.ui.Widget widget) {
        return widget.getTitle().getString().toLowerCase(Locale.ROOT);
    }

    /** Opens the editor on the saved list; Accept saves it and redraws the map. */
    public static void openForConfig() {
        new BlockColorsScreen(new ArrayList<>(TweaksConfig.customBlockColorLines()), TweaksConfig::setCustomColorLines).openGui();
    }
}
