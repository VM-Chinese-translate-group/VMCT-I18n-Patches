package top.vmct.i18npatches.mts;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import minecrafttransportsimulator.guis.components.AGUIBase;
import minecrafttransportsimulator.guis.components.AGUIComponent;
import minecrafttransportsimulator.guis.components.GUIComponentButton;
import minecrafttransportsimulator.guis.components.GUIComponentCutout;
import minecrafttransportsimulator.guis.components.GUIComponentLabel;
import minecrafttransportsimulator.guis.components.GUIComponentTextBox;
import minecrafttransportsimulator.jsondefs.JSONConfigEntry;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.rendering.RenderText.TextAlignment;
import minecrafttransportsimulator.systems.LanguageSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class ConfigScreenLayout {
    public enum Page {
        RENDERING, SETTINGS, BINDINGS
    }

    public interface Owner {
        ConfigScreenLayout vmctConfigLayout();

        Page vmctConfigPage();
    }

    private record Bounds(int x, int y, int width, int height) {
        int right() {
            return x + width;
        }

        int bottom() {
            return y + height;
        }

        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < right() && mouseY >= y && mouseY < bottom();
        }

        Bounds visibleWithin(Bounds area) {
            int top = Math.max(y, area.y);
            return new Bounds(x, top, width, Math.min(bottom(), area.bottom()) - top);
        }
    }

    private record Hit(Bounds bounds, GUIComponentButton button, boolean leftSide) {}

    private record TextHit(Bounds bounds, GUIComponentTextBox field) {}

    private record Option(GUIComponentLabel label, AGUIComponent control, boolean numeric) {}

    public record Volume(String name, JSONConfigEntry<Float> value, GUIComponentButton down, GUIComponentButton up) {}

    private static final ResourceLocation TEXTURE = new ResourceLocation("mts", "textures/guis/standard.png");
    private static final int FRAME_EDGE = 14;
    private static final int ROW_HEIGHT = 18;
    private static final int GAP = 6;
    private static final int INSET = 12;
    private static final int TEXT = 0xFF24211D;
    private static final int SELECTED_TEXT = 0xFFFFEBC6;
    private static final int GOLD = 0xFFB47D36;
    private static final String ELLIPSIS = "…";

    private final List<Option> options = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private final List<TextHit> textHits = new ArrayList<>();
    private final Map<GUIComponentLabel, AGUIComponent> linkedLabels = new LinkedHashMap<>();
    private List<GUIComponentButton> tabs = List.of();
    private List<GUIComponentButton> modes = List.of();
    private List<Volume> volumes = List.of();
    private List<GUIComponentButton> bindingChoices = List.of();
    private GUIComponentButton finishBindings;
    private GUIComponentLabel joystickFault;
    private GUIComponentLabel modeDescription;
    private String bindingTitle;
    private Bounds scrollArea = new Bounds(0, 0, 0, 0);
    private Bounds scrollbar = scrollArea;
    private Bounds backButton = scrollArea;
    private List<String> tooltip = List.of();
    private Page page = Page.RENDERING;
    private int scroll;
    private int maxScroll;

    public void rebuild() {
        options.clear();
        linkedLabels.clear();
        hits.clear();
        textHits.clear();
    }

    public void setControls(List<GUIComponentButton> tabs, List<GUIComponentButton> modes, List<Volume> volumes) {
        this.tabs = tabs;
        this.modes = modes;
        this.volumes = volumes;
    }

    public void addOption(GUIComponentLabel label, GUIComponentButton button, boolean numeric) {
        options.add(new Option(label, button, numeric));
        linkLabel(label, button);
    }

    public void linkLabel(GUIComponentLabel label, AGUIComponent owner) {
        linkedLabels.put(label, owner);
    }

    public void setBindings(List<GUIComponentButton> choices, GUIComponentButton confirm, GUIComponentLabel fault) {
        bindingChoices = choices;
        finishBindings = confirm;
        joystickFault = fault;
    }

    public void setModeDescription(GUIComponentLabel description) {
        modeDescription = description;
    }

    // Keep the original MTS frame and controls, with separate room for modes, settings and sound.
    public void render(AGUIBase gui, GuiGraphics graphics, Page active, int mouseX, int mouseY) {
        if (active != page) {
            page = active;
            scroll = 0;
        }
        hits.clear();
        textHits.clear();
        backButton = new Bounds(0, 0, 0, 0);
        maxScroll = 0;
        tooltip = List.of();
        Font font = Minecraft.m_91087_().f_91062_;
        int width = Math.min(444, graphics.m_280182_() - 16);
        int height = Math.min(316, graphics.m_280206_() - 16);
        var frame = new Bounds((graphics.m_280182_() - width) / 2, (graphics.m_280206_() - height) / 2, width, height);
        var pose = graphics.m_280168_();
        pose.m_85836_();
        try {
            pose.m_252880_(0, 0, 340);
            drawFrame(graphics, frame);
            int x = frame.x + INSET;
            int bodyWidth = frame.width - 2 * INSET;
            int top = frame.y + INSET;
            int bottom = frame.bottom() - INSET;
            drawBar(graphics, font, tabs, new Bounds(x, top, bodyWidth, 20), mouseX, mouseY);
            top += 26;
            if (page == Page.RENDERING) {
                top = drawRenderingModes(graphics, font, new Bounds(x, top, bodyWidth, 19), mouseX, mouseY);
            } else if (page == Page.SETTINGS) {
                int volumeHeight = bodyWidth >= 324 ? 24 : 45;
                bottom -= volumeHeight;
                drawVolume(graphics, font, new Bounds(x, bottom, bodyWidth, volumeHeight), mouseX, mouseY);
                bottom -= GAP;
            }
            var body = new Bounds(x, top, bodyWidth, Math.max(1, bottom - top));
            if (page == Page.BINDINGS) {
                drawBindings(gui, graphics, font, body, mouseX, mouseY);
            } else {
                drawOptions(graphics, font, options.stream().filter(option -> option.control.visible).toList(),
                        body, mouseX, mouseY);
            }
        } finally {
            pose.m_85849_();
        }
        if (!tooltip.isEmpty()) {
            int tooltipWidth = Math.max(1, Math.min(224, graphics.m_280182_() - 30));
            var lines = tooltip.stream()
                    .flatMap(line -> font.m_92923_(Component.m_237113_(line), tooltipWidth).stream())
                    .toList();
            graphics.m_280245_(font, lines, mouseX, mouseY);
        }
    }

    public boolean click(AGUIBase gui, double mouseX, double mouseY, int mouseButton) {
        for (AGUIComponent component : gui.components) {
            if (component instanceof GUIComponentTextBox field && field.visible && field.focused
                    && field.handleMouseClicked(mouseButton)) return true;
        }
        if (mouseButton != 0) return false;
        if (backButton.contains(mouseX, mouseY)) {
            tabs.get(1).onClicked(true);
            tabs.get(2).onClicked(true);
            scroll = 0;
            gui.setStates();
            return true;
        }
        for (Hit hit : hits) {
            if (hit.bounds.contains(mouseX, mouseY) && hit.button.visible && hit.button.enabled) {
                if (bindingChoices.contains(hit.button)) {
                    bindingTitle = hit.button.text;
                    scroll = 0;
                }
                hit.button.onClicked(hit.leftSide);
                hit.button.onReleased();
                gui.setStates();
                return true;
            }
        }
        if (maxScroll > 0 && scrollbar.contains(mouseX, mouseY)) {
            double fraction = (mouseY - scrollbar.y) / scrollbar.height;
            scroll = Math.min(maxScroll, (int) Math.round(fraction * maxScroll / ROW_HEIGHT) * ROW_HEIGHT);
            return true;
        }
        for (TextHit hit : textHits) {
            if (hit.bounds.contains(mouseX, mouseY) && hit.field.visible && hit.field.enabled) {
                gui.onClick(hit.field.constructedX + 1, hit.field.constructedY + 1);
                return hit.field.focused;
            }
        }
        gui.onClick(-1, -1);
        return false;
    }

    public boolean scroll(double mouseX, double mouseY, double delta) {
        if (maxScroll == 0 || !scrollArea.contains(mouseX, mouseY) || delta == 0) return false;
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.copySign(ROW_HEIGHT, delta)));
        return true;
    }

    private void drawBar(GuiGraphics graphics, Font font, List<GUIComponentButton> buttons, Bounds area,
                         int mouseX, int mouseY) {
        int space = area.width - GAP * (buttons.size() - 1);
        for (int index = 0; index < buttons.size(); index++) {
            int start = space * index / buttons.size();
            int end = space * (index + 1) / buttons.size();
            var button = buttons.get(index);
            var bounds = new Bounds(area.x + start + GAP * index, area.y, end - start, area.height);
            drawButton(graphics, font, button, bounds, button.text, true, mouseX, mouseY);
        }
    }

    private int drawRenderingModes(GuiGraphics graphics, Font font, Bounds buttons, int mouseX, int mouseY) {
        String heading = Texts.get("config.render_mode.title");
        int headingWidth = font.m_92895_(heading) + 16;
        boolean stacked = buttons.width < headingWidth + 164;
        int choiceX = stacked ? buttons.x + 5 : buttons.x + headingWidth;
        int choiceY = buttons.y + (stacked ? 15 : 1);
        int choiceWidth = buttons.right() - choiceX - 4;
        int choiceHeight = 17;
        String description = Texts.literal("config.render_mode.help", modeDescription.text);
        var lines = font.m_92923_(Component.m_237113_(description), buttons.width - 12);
        int lineCount = Math.min(3, lines.size());
        int descriptionY = choiceY + choiceHeight + 6;
        var area = new Bounds(buttons.x, buttons.y, buttons.width,
                descriptionY - buttons.y + lineCount * font.f_92710_ + 5);
        fill(graphics, area, 0x8EC9BEAA);
        graphics.m_280056_(font, heading, buttons.x + 6, buttons.y + 6, TEXT, false);
        for (int index = 0; index < modes.size(); index++) {
            GUIComponentButton mode = modes.get(index);
            int left = choiceWidth * index / modes.size();
            int right = choiceWidth * (index + 1) / modes.size();
            var choice = new Bounds(choiceX + left, choiceY, right - left - 3, choiceHeight);
            boolean selected = !mode.enabled;
            fill(graphics, choice, selected ? 0xFFD7BB87 : choice.contains(mouseX, mouseY) ? 0xFFBBAF98 : 0xFFABA597);
            graphics.m_280637_(choice.x, choice.y, choice.width, choice.height, selected ? 0xFF7B511E : 0xFF80766A);
            fill(graphics, new Bounds(choice.x + 6, choice.y + 6, 5, 5), selected ? 0xFF7B511E : 0xFF756C5F);
            if (!selected) fill(graphics, new Bounds(choice.x + 7, choice.y + 7, 3, 3), 0xFFABA597);
            String label = fit(font, mode.text, choice.width - 21);
            graphics.m_280056_(font, label, choice.x + 15, centeredY(font, choice), TEXT, false);
            hits.add(new Hit(choice, mode, true));
        }
        for (int index = 0; index < lineCount; index++) {
            graphics.m_280649_(font, lines.get(index), area.x + 6, descriptionY + index * font.f_92710_, TEXT, false);
        }
        if (lineCount < lines.size() && area.contains(mouseX, mouseY)) tooltip = List.of(description);
        return area.bottom() + GAP;
    }

    private void drawOptions(GuiGraphics graphics, Font font, List<Option> visible, Bounds area, int mouseX, int mouseY) {
        int completeRowHeight = area.height / ROW_HEIGHT * ROW_HEIGHT;
        var viewport = new Bounds(area.x, area.y, area.width, completeRowHeight > 0 ? completeRowHeight : area.height);
        scrollArea = viewport;
        int columns = area.width >= 326 ? 2 : 1;
        int rows = (visible.size() + columns - 1) / columns;
        int contentHeight = rows * ROW_HEIGHT;
        maxScroll = Math.max(0, contentHeight - viewport.height);
        scroll = Math.min(scroll, maxScroll);
        int gutter = maxScroll == 0 ? 0 : 8;
        int columnWidth = (area.width - gutter - GAP * (columns - 1)) / columns;
        fill(graphics, viewport, 0x4227221E);
        graphics.m_280588_(viewport.x, viewport.y, viewport.right(), viewport.bottom());
        try {
            for (int index = 0; index < visible.size(); index++) {
                int x = area.x + (columnWidth + GAP) * (index % columns);
                int y = area.y + ROW_HEIGHT * (index / columns) - scroll;
                var row = new Bounds(x + 1, y, columnWidth - 2, ROW_HEIGHT - 1);
                if (row.bottom() > viewport.y && row.y < viewport.bottom()) {
                    drawOption(graphics, font, visible.get(index), row, viewport, mouseX, mouseY);
                }
            }
        } finally {
            graphics.m_280618_();
        }
        if (maxScroll > 0 && viewport.height > 2) {
            scrollbar = new Bounds(viewport.right() - 6, viewport.y + 1, 5, viewport.height - 2);
            fill(graphics, scrollbar, 0xAB302A23);
            int handle = Math.min(scrollbar.height, Math.max(9, scrollbar.height * viewport.height / contentHeight));
            int y = scrollbar.y + (scrollbar.height - handle) * scroll / maxScroll;
            fill(graphics, new Bounds(scrollbar.x + 1, y, scrollbar.width - 2, handle), 0xFFD7C5A7);
        } else {
            scrollbar = new Bounds(0, 0, 0, 0);
        }
    }

    private void drawOption(GuiGraphics graphics, Font font, Option option, Bounds row, Bounds viewport,
                            int mouseX, int mouseY) {
        boolean hover = row.contains(mouseX, mouseY) && viewport.contains(mouseX, mouseY);
        fill(graphics, row, hover ? 0xBAC7B99A : 0x68DAD4C8);
        int controlWidth = option.control instanceof GUIComponentTextBox ? Math.min(76, row.width / 2) : option.numeric ? 58 : 42;
        var controls = new Bounds(row.right() - controlWidth - 3, row.y + 1, controlWidth, row.height - 2);
        int labelWidth = option.control == option.label ? row.width - 12 : controls.x - row.x - 12;
        String label = fit(font, option.label.text, labelWidth);
        graphics.m_280056_(font, label, row.x + 6, centeredY(font, row), TEXT, false);
        if (option.control instanceof GUIComponentButton button) {
            if (option.numeric) {
                drawStepper(graphics, font, controls, button, button, button.text, viewport, mouseX, mouseY);
            } else {
                // MTS parses the stored boolean on click. Only the displayed text uses the game language.
                String value = button.text;
                paintButton(graphics, font, controls, Texts.literal("config.value." + value, value), true, hover);
                if (Boolean.parseBoolean(value)) {
                    fill(graphics, new Bounds(controls.x + 4, controls.y + 4, 2, controls.height - 8), GOLD);
                }
                hits.add(new Hit(row.visibleWithin(viewport), button, true));
            }
        } else if (option.control instanceof GUIComponentTextBox field) {
            drawTextField(graphics, font, field, controls, viewport);
        }
        if (hover) {
            var details = option.control.getTooltipText();
            var full = new ArrayList<String>();
            if (!label.equals(option.label.text)) full.add(option.label.text);
            if (option.control instanceof GUIComponentTextBox field && font.m_92895_(field.text) > controls.width - 6) {
                full.add(field.text);
            }
            if (details != null) full.addAll(details);
            tooltip = full;
        }
    }

    private void drawBindings(AGUIBase gui, GuiGraphics graphics, Font font, Bounds area, int mouseX, int mouseY) {
        if (bindingChoices.stream().anyMatch(button -> button.visible)) {
            drawBindingChoices(graphics, font, area, mouseX, mouseY);
            return;
        }
        String title = bindingTitle == null ? tabs.get(2).text : bindingTitle;
        var heading = new Bounds(area.x, area.y, area.width, 22);
        fill(graphics, heading, 0x8EC9BEAA);
        graphics.m_280056_(font, fit(font, title, area.width - 85), area.x + 6, centeredY(font, heading), TEXT, false);
        var action = new Bounds(area.right() - 74, area.y + 2, 72, 18);
        var body = new Bounds(area.x, heading.bottom() + GAP, area.width, Math.max(1, area.height - heading.height - GAP));
        if (finishBindings.visible) {
            drawButton(graphics, font, finishBindings, action, finishBindings.text, true, mouseX, mouseY);
            var keys = new ArrayList<Option>();
            for (var entry : linkedLabels.entrySet()) {
                if (entry.getValue() instanceof GUIComponentTextBox field && field.visible && entry.getKey().visible) {
                    keys.add(new Option(entry.getKey(), field, false));
                }
            }
            for (AGUIComponent component : gui.components) {
                if (component instanceof GUIComponentLabel label && label.visible && label != joystickFault
                        && !linkedLabels.containsKey(label) && label.text != null && !label.text.isBlank()) {
                    keys.add(new Option(label, label, false));
                }
            }
            drawOptions(graphics, font, keys, body, mouseX, mouseY);
        } else {
            backButton = action;
            paintButton(graphics, font, action, Texts.get("gui.bindings.back"), true, action.contains(mouseX, mouseY));
            if (InterfaceManager.inputInterface.getAllJoystickNames().isEmpty()) {
                drawMessage(graphics, font, body, Texts.get("gui.bindings.no_controller"));
            } else {
                drawController(gui, graphics, font, body, mouseX, mouseY);
            }
        }
    }

    private void drawBindingChoices(GuiGraphics graphics, Font font, Bounds area, int mouseX, int mouseY) {
        String title = LanguageSystem.GUI_CONFIG_CONTROLS_TITLE.getCurrentValue();
        var heading = new Bounds(area.x, area.y, area.width, 20);
        fill(graphics, heading, 0x8EC9BEAA);
        graphics.m_280056_(font, fit(font, title, area.width - 12), area.x + 6, centeredY(font, heading), TEXT, false);
        int columnWidth = (area.width - GAP) / 2;
        int top = heading.bottom() + GAP;
        var grid = new Bounds(area.x, top, area.width, Math.max(1, area.bottom() - top));
        graphics.m_280588_(grid.x, grid.y, grid.right(), grid.bottom());
        try {
            for (int index = 0; index < bindingChoices.size(); index++) {
                var button = bindingChoices.get(index);
                if (!button.visible) continue;
                var bounds = new Bounds(area.x + index % 2 * (columnWidth + GAP), top + index / 2 * 23, columnWidth, 19);
                paintButton(graphics, font, bounds, button.text, button.enabled, bounds.contains(mouseX, mouseY));
                hits.add(new Hit(bounds.visibleWithin(grid), button, true));
            }
            if (joystickFault.visible) {
                int y = top + (bindingChoices.size() + 1) / 2 * 23;
                drawMessage(graphics, font, new Bounds(area.x, y, area.width, Math.max(1, area.bottom() - y)),
                        joystickFault.text);
            }
        } finally {
            graphics.m_280618_();
        }
    }

    private void drawController(AGUIBase gui, GuiGraphics graphics, Font font, Bounds area, int mouseX, int mouseY) {
        fill(graphics, area, 0x3027221E);
        int oldX = tabs.get(0).constructedX;
        int oldY = tabs.get(0).constructedY + tabs.get(0).height;
        float scale = Math.min(1, Math.min(area.width / 256F, area.height / 192F));
        int originX = area.x + (area.width - Math.round(256 * scale)) / 2;
        for (int index = 1; index < gui.components.size(); index++) {
            AGUIComponent component = gui.components.get(index);
            if (!component.visible || tabs.contains(component) || bindingChoices.contains(component)) continue;
            int x = originX + Math.round(((float) component.position.x - oldX) * scale);
            int y = area.y + Math.round((-(float) component.position.y - oldY) * scale);
            var bounds = new Bounds(x, y, Math.round(component.width * scale), Math.round(component.height * scale));
            if (component instanceof GUIComponentButton button) {
                paintButton(graphics, font, bounds, button.text, button.enabled, bounds.contains(mouseX, mouseY));
                int half = (bounds.width + 1) / 2;
                hits.add(new Hit(new Bounds(x, y, half, bounds.height).visibleWithin(area), button, true));
                hits.add(new Hit(new Bounds(x + half, y, bounds.width - half, bounds.height).visibleWithin(area), button, false));
            } else if (component instanceof GUIComponentTextBox field) {
                drawTextField(graphics, font, field, bounds, area);
            } else if (component instanceof GUIComponentLabel label) {
                AGUIComponent owner = linkedLabels.get(label);
                if ((owner == null || owner.visible) && label.text != null && !label.text.isBlank()) {
                    int textWidth = font.m_92895_(label.text);
                    if (label.alignment == TextAlignment.CENTERED) x -= textWidth / 2;
                    if (label.alignment == TextAlignment.RIGHT_ALIGNED) x -= textWidth;
                    graphics.m_280056_(font, fit(font, label.text, area.right() - x), x, y, TEXT, false);
                }
            } else if (component instanceof GUIComponentCutout graphic
                    && graphic.textureSectionWidth > 0 && graphic.textureSectionHeight > 0) {
                graphics.m_280411_(TEXTURE, x, y, bounds.width, bounds.height, graphic.textureXOffset,
                        graphic.textureYOffset, graphic.textureSectionWidth, graphic.textureSectionHeight, 256, 256);
            }
        }
    }

    private static void drawMessage(GuiGraphics graphics, Font font, Bounds bounds, String message) {
        if (message == null || message.isBlank()) return;
        var lines = font.m_92923_(Component.m_237113_(message), Math.max(1, bounds.width - 12));
        int count = Math.min(lines.size(), Math.max(0, (bounds.height - 8) / font.f_92710_));
        if (count == 0) return;
        fill(graphics, new Bounds(bounds.x, bounds.y, bounds.width, count * font.f_92710_ + 8), 0x80C9BEAA);
        for (int index = 0; index < count; index++) {
            graphics.m_280649_(font, lines.get(index), bounds.x + 6, bounds.y + 4 + index * font.f_92710_, TEXT, false);
        }
    }

    private void drawTextField(GuiGraphics graphics, Font font, GUIComponentTextBox field, Bounds bounds, Bounds viewport) {
        fill(graphics, bounds, field.focused ? 0xFF4D3922 : 0xFF33312D);
        graphics.m_280637_(bounds.x, bounds.y, bounds.width, bounds.height, field.focused ? 0xFFD9A954 : 0xFF756B5E);
        String label = field.focused && field.text.isEmpty() ? "…" : fit(font, field.text, bounds.width - 6);
        graphics.m_280056_(font, label, bounds.x + (bounds.width - font.m_92895_(label)) / 2,
                centeredY(font, bounds), SELECTED_TEXT, false);
        textHits.add(new TextHit(bounds.visibleWithin(viewport), field));
    }

    private void drawVolume(GuiGraphics graphics, Font font, Bounds area, int mouseX, int mouseY) {
        fill(graphics, area, 0x4B2C2821);
        boolean horizontal = area.height < 30;
        int width = horizontal ? (area.width - 1) / 2 : area.width;
        int height = horizontal ? area.height : area.height / 2;
        for (int index = 0; index < volumes.size(); index++) {
            Volume volume = volumes.get(index);
            int x = area.x + (horizontal ? (width + 1) * index : 0);
            int y = area.y + (horizontal ? 0 : height * index);
            var row = new Bounds(x + 3, y + 3, width - 6, height - 6);
            fill(graphics, row, 0x91DDD4C5);
            String label = fit(font, volume.name, row.width - 75);
            graphics.m_280056_(font, label, row.x + 4, centeredY(font, row), TEXT, false);
            drawStepper(graphics, font, new Bounds(row.right() - 63, row.y + 1, 62, row.height - 2),
                    volume.down, volume.up, Float.toString(volume.value.value), area, mouseX, mouseY);
            if (!label.equals(volume.name) && row.contains(mouseX, mouseY)) tooltip = List.of(volume.name);
        }
    }

    private void drawStepper(GuiGraphics graphics, Font font, Bounds area, GUIComponentButton down,
                             GUIComponentButton up, String value, Bounds viewport, int mouseX, int mouseY) {
        int step = Math.min(18, area.width / 2);
        var decrease = new Bounds(area.x, area.y, step, area.height);
        var increase = new Bounds(area.right() - step, area.y, step, area.height);
        paintButton(graphics, font, decrease, "−", down.enabled, decrease.contains(mouseX, mouseY));
        paintButton(graphics, font, increase, "+", up.enabled, increase.contains(mouseX, mouseY));
        graphics.m_280056_(font, value, area.x + (area.width - font.m_92895_(value)) / 2, centeredY(font, area), TEXT, false);
        hits.add(new Hit(decrease.visibleWithin(viewport), down, true));
        hits.add(new Hit(increase.visibleWithin(viewport), up, false));
    }

    private void drawButton(GuiGraphics graphics, Font font, GUIComponentButton button, Bounds area, String text,
                            boolean leftSide, int mouseX, int mouseY) {
        paintButton(graphics, font, area, text, button.enabled, area.contains(mouseX, mouseY));
        hits.add(new Hit(area, button, leftSide));
    }

    private static void paintButton(GuiGraphics graphics, Font font, Bounds area, String text,
                                    boolean enabled, boolean hover) {
        int textureY = enabled ? (hover ? 236 : 216) : 196;
        graphics.m_280260_(TEXTURE, area.x, area.y, area.width, area.height, 5, 100, 20, 0, textureY);
        String label = fit(font, text, area.width - 6);
        graphics.m_280056_(font, label, area.x + (area.width - font.m_92895_(label)) / 2, centeredY(font, area),
                enabled ? TEXT : SELECTED_TEXT, false);
    }

    private static int centeredY(Font font, Bounds area) {
        return area.y + (area.height - font.f_92710_) / 2;
    }

    private static void drawFrame(GuiGraphics graphics, Bounds area) {
        int[] sourceX = {0, FRAME_EDGE, 256 - FRAME_EDGE, 256};
        int[] sourceY = {0, FRAME_EDGE, 192 - FRAME_EDGE, 192};
        int[] x = {area.x, area.x + FRAME_EDGE, area.right() - FRAME_EDGE, area.right()};
        int[] y = {area.y, area.y + FRAME_EDGE, area.bottom() - FRAME_EDGE, area.bottom()};
        for (int column = 0; column < 3; column++) {
            for (int row = 0; row < 3; row++) {
                graphics.m_280411_(TEXTURE, x[column], y[row], x[column + 1] - x[column], y[row + 1] - y[row],
                        sourceX[column], sourceY[row], sourceX[column + 1] - sourceX[column],
                        sourceY[row + 1] - sourceY[row], 256, 256);
            }
        }
    }

    private static void fill(GuiGraphics graphics, Bounds area, int color) {
        graphics.m_280509_(area.x, area.y, area.right(), area.bottom(), color);
    }

    private static String fit(Font font, String text, int width) {
        if (font.m_92895_(text) <= width) return text;
        return font.m_92834_(text, Math.max(0, width - font.m_92895_(ELLIPSIS))) + ELLIPSIS;
    }
}
