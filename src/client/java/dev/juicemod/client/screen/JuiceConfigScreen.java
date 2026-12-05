package dev.juicemod.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.ConfigOption;
import dev.juicemod.client.config.ConfigOption.Group;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.config.Preset;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class JuiceConfigScreen extends Screen {
    private static final int TEXT_COLOR = 0xffe6e2d9;
    private static final int ACCENT = 0xfff6d878;
    private static final int DIVIDER = 0x44f6d878;
    private static final Component PREVIEW = Component.translatable("juice.config.preview");
    private static final Component PREVIEW_BUTTON = Component.translatable("juice.config.preview.button");
    private static final Component PREVIEW_PRESSED = Component.translatable("juice.config.preview.pressed");
    private static final Component PREVIEW_SLIDER = Component.translatable("juice.config.preview.slider");
    private static final Group[] SECTIONS = Group.values();
    private static final JuiceConfig DEFAULTS = JuiceConfig.defaults();

    private final Screen parent;
    private JuiceConfig initial;
    private Group group = Group.GENERAL;
    private boolean advancedMode = true;
    private OptionsPanel optionsPanel;
    private CycleButton<Preset> presetButton;
    private ItemPreview itemPreview;
    private EditBox textPreview;
    private NumberFormat decimals;
    private CompletableFuture<ConfigManager.SaveResult> saving;
    private Component status;
    private Rebuild pendingRebuild;
    private boolean closed;
    private double previewSlider = 0.5;
    private boolean clicked;
    private int titleY;
    private int previewY;
    private int footerY;
    private boolean captionVisible;
    private final List<OptionControl> optionControls = new ArrayList<>();

    public JuiceConfigScreen(Screen parent) {
        super(Component.translatable("juice.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        initial = ConfigManager.current();
        String language = minecraft.getLanguageManager().getSelected();
        decimals = NumberFormat.getNumberInstance(Locale.forLanguageTag(language.replace('_', '-')));
        decimals.setMaximumFractionDigits(3);
        buildWidgets(null, false);
    }

    @Override
    protected void repositionElements() {
        buildWidgets(null, true);
    }

    private void buildWidgets(Rebuild focusAfter, boolean preserveScroll) {
        double savedScroll = preserveScroll && optionsPanel != null ? optionsPanel.scrollAmount() : 0;
        clearWidgets();
        clearFocus();
        optionControls.clear();
        int contentWidth = Math.min(440, width - 16);
        int left = (width - contentWidth) / 2;
        boolean compact = height < 250;
        titleY = compact ? 5 : 8;
        footerY = height - 26;
        previewY = footerY - 28;
        captionVisible = height >= 240;
        int tabsY = compact ? 17 : 22;
        int listTop = tabsY + 24;
        int listBottom = previewY - (captionVisible ? 15 : 4);
        int listHeight = Math.max(48, listBottom - listTop);

        addTabs(left, tabsY, contentWidth, focusAfter);

        int rowWidth = Math.min(440, width - 24);
        optionsPanel = new OptionsPanel(minecraft, width, listHeight, listTop, 24, rowWidth);
        populateGroup(optionsPanel, rowWidth, focusAfter);
        if (preserveScroll) {
            optionsPanel.setScrollAmount(savedScroll);
        }
        addRenderableWidget(optionsPanel);

        addPreview(left, contentWidth);
        addFooter(left, contentWidth, focusAfter);
        if (saving != null) {
            freezeWidgets();
        }
    }

    private void addFooter(int left, int contentWidth, Rebuild focusAfter) {
        int thirdWidth = (contentWidth - 16) / 3;
        int lastWidth = contentWidth - 2 * thirdWidth - 16;
        Component modeLabel = Component.translatable(advancedMode ? "juice.config.mode.advanced"
                : "juice.config.mode.basic");
        Button modeButton = addRenderableWidget(Button.builder(modeLabel, button -> {
            advancedMode = !advancedMode;
            pendingRebuild = Rebuild.MODE;
        }).bounds(left, footerY, thirdWidth, 20).build());
        modeButton.setTooltip(Tooltip.create(Component.translatable("juice.config.mode.tooltip")));
        if (focusAfter == Rebuild.MODE) {
            setInitialFocus(modeButton);
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> cancel())
                .bounds(left + thirdWidth + 8, footerY, thirdWidth, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(left + 2 * thirdWidth + 16, footerY, lastWidth, 20).build());
    }

    private void addTabs(int left, int y, int contentWidth, Rebuild focusAfter) {
        int tabWidth = (contentWidth - 4 * (SECTIONS.length - 1)) / SECTIONS.length;
        int i = 0;
        for (Group section : SECTIONS) {
            Component label = Component.translatable("juice.config.group." + section.key());
            if (group == section) {
                label = label.copy().withColor(ACCENT & 0x00ffffff);
            }
            Button tab = Button.builder(label, button -> {
                if (group != section) {
                    group = section;
                    pendingRebuild = Rebuild.SECTION;
                }
            }).bounds(left + i++ * (tabWidth + 4), y, tabWidth, 20).build();
            addRenderableWidget(tab);
            if (focusAfter == Rebuild.SECTION && group == section) {
                setInitialFocus(tab);
            }
        }
    }

    private void populateGroup(OptionsPanel panel, int rowWidth, Rebuild focusAfter) {
        presetButton = null;
        int columns = rowWidth < 260 ? 1 : 2;
        int columnWidth = columns == 1 ? rowWidth : (rowWidth - 8) / 2;

        switch (group) {
            case GENERAL -> {
                presetButton = CycleButton.builder(JuiceConfigScreen::presetLabel,
                                ConfigManager.current().preset()).withValues(Preset.values())
                        .create(0, 0, columnWidth, 20, Component.translatable("juice.config.preset"),
                                (button, preset) -> {
                                    ConfigManager.apply(ConfigManager.current().select(preset));
                                    status = null;
                                    pendingRebuild = Rebuild.PRESET;
                                });
                presetButton.setTooltip(Tooltip.create(Component.translatable("juice.config.preset.tooltip")));
                Button reset = Button.builder(Component.translatable("juice.config.reset"), button -> {
                    ConfigManager.apply(DEFAULTS);
                    status = null;
                    pendingRebuild = Rebuild.PRESET;
                }).bounds(0, 0, columnWidth, 20).build();
                reset.setTooltip(Tooltip.create(Component.translatable("juice.config.reset.tooltip")));
                addWidgetPairs(panel, rowWidth, columns, List.of(presetButton, reset));
                if (focusAfter == Rebuild.PRESET) {
                    setInitialFocus(presetButton);
                }

                if (advancedMode) {
                    addSection(panel, rowWidth, columns, columnWidth, "general.core",
                            ConfigOption.ENABLED, ConfigOption.INTENSITY,
                            ConfigOption.SPEED, ConfigOption.SPRING_FREQUENCY,
                            ConfigOption.DAMPING_RATIO, ConfigOption.DEBUG);
                } else {
                    addSection(panel, rowWidth, columns, columnWidth, "general.core",
                            ConfigOption.ENABLED, ConfigOption.INTENSITY,
                            ConfigOption.SPEED, ConfigOption.DEBUG);
                }
            }
            case BUTTONS -> {
                if (advancedMode) {
                    addSection(panel, rowWidth, columns, columnWidth, "buttons.hover",
                            ConfigOption.BUTTONS_ENABLED, ConfigOption.BUTTON_HOVER_SCALE,
                            ConfigOption.BUTTON_MAGNETISM, ConfigOption.BUTTON_HIGHLIGHT_OPACITY,
                            ConfigOption.BUTTON_FOCUS_OPACITY, ConfigOption.BUTTON_SHADOW_OPACITY);
                    addSection(panel, rowWidth, columns, columnWidth, "buttons.press",
                            ConfigOption.BUTTON_PRESS_SCALE, ConfigOption.BUTTON_PRESS_ATTACK,
                            ConfigOption.BUTTON_PRESS_REBOUND, ConfigOption.BUTTON_PRESS_DAMPING,
                            ConfigOption.BUTTON_PRESS_HOLD, ConfigOption.BUTTON_PRESS_SINK,
                            ConfigOption.BUTTON_PRESS_SQUASH, ConfigOption.BUTTON_TOGGLE_PULSE,
                            ConfigOption.BUTTON_TOGGLE_PULSE_SCALE);
                    addSection(panel, rowWidth, columns, columnWidth, "buttons.shine",
                            ConfigOption.BUTTON_SHINE_OPACITY, ConfigOption.BUTTON_SHINE_DURATION,
                            ConfigOption.BUTTON_SHINE_COOLDOWN, ConfigOption.BUTTON_SHINE_CHANCE);
                } else {
                    addSection(panel, rowWidth, columns, columnWidth, "buttons.hover",
                            ConfigOption.BUTTONS_ENABLED, ConfigOption.BUTTON_HOVER_SCALE,
                            ConfigOption.BUTTON_PRESS_SCALE, ConfigOption.BUTTON_MAGNETISM);
                    addSection(panel, rowWidth, columns, columnWidth, "buttons.shine",
                            ConfigOption.BUTTON_SHINE_OPACITY, ConfigOption.BUTTON_SHINE_COOLDOWN,
                            ConfigOption.BUTTON_SHINE_CHANCE);
                }
                addResetSectionRow(panel, rowWidth);
            }
            case SLIDERS -> {
                if (advancedMode) {
                    addSection(panel, rowWidth, columns, columnWidth, "sliders.handle",
                            ConfigOption.SLIDERS_ENABLED, ConfigOption.SLIDER_TRACK_SCALE,
                            ConfigOption.SLIDER_TRACK_HIGHLIGHT_OPACITY, ConfigOption.SLIDER_HOVER_SCALE,
                            ConfigOption.SLIDER_DRAG_STRETCH, ConfigOption.SLIDER_SETTLE,
                            ConfigOption.SLIDER_MAX_LAG, ConfigOption.SLIDER_HIGHLIGHT_OPACITY);
                    addSection(panel, rowWidth, columns, columnWidth, "sliders.impact",
                            ConfigOption.SLIDER_EDGE_IMPACT, ConfigOption.SLIDER_IMPACT_STRENGTH,
                            ConfigOption.SLIDER_IMPACT_VERTICAL, ConfigOption.SLIDER_IMPACT_SENSITIVITY,
                            ConfigOption.SLIDER_IMPACT_DURATION, ConfigOption.SLIDER_IMPACT_FREQUENCY);
                } else {
                    addSection(panel, rowWidth, columns, columnWidth, "sliders.handle",
                            ConfigOption.SLIDERS_ENABLED, ConfigOption.SLIDER_TRACK_SCALE,
                            ConfigOption.SLIDER_HOVER_SCALE, ConfigOption.SLIDER_DRAG_STRETCH);
                    addSection(panel, rowWidth, columns, columnWidth, "sliders.impact",
                            ConfigOption.SLIDER_EDGE_IMPACT, ConfigOption.SLIDER_IMPACT_STRENGTH);
                }
                addResetSectionRow(panel, rowWidth);
            }
            case INVENTORY -> {
                if (advancedMode) {
                    addSection(panel, rowWidth, columns, columnWidth, "inventory.hover",
                            ConfigOption.INVENTORY_ENABLED, ConfigOption.ITEM_HOVER_SCALE,
                            ConfigOption.ITEM_MAGNETISM, ConfigOption.ITEM_TILT_DEGREES,
                            ConfigOption.ITEM_SLOT_OPACITY);
                    addSection(panel, rowWidth, columns, columnWidth, "inventory.stacks",
                            ConfigOption.ITEM_PICKUP, ConfigOption.ITEM_PICKUP_SCALE,
                            ConfigOption.ITEM_PLACEMENT, ConfigOption.ITEM_PLACEMENT_SCALE,
                            ConfigOption.ITEM_STACK_PULSE, ConfigOption.ITEM_STACK_PULSE_SCALE,
                            ConfigOption.ITEM_DURABILITY);
                } else {
                    addSection(panel, rowWidth, columns, columnWidth, "inventory.hover",
                            ConfigOption.INVENTORY_ENABLED, ConfigOption.ITEM_HOVER_SCALE,
                            ConfigOption.ITEM_MAGNETISM, ConfigOption.ITEM_TILT_DEGREES);
                    addSection(panel, rowWidth, columns, columnWidth, "inventory.stacks",
                            ConfigOption.ITEM_PICKUP, ConfigOption.ITEM_PLACEMENT,
                            ConfigOption.ITEM_DURABILITY);
                }
                addResetSectionRow(panel, rowWidth);
            }
            case EXTENDED -> {
                if (advancedMode) {
                    addSection(panel, rowWidth, columns, columnWidth, "extended.overlays",
                            ConfigOption.TOOLTIPS_ENABLED, ConfigOption.TOOLTIP_SCALE,
                            ConfigOption.TOOLTIP_FADE, ConfigOption.TOOLTIP_LAG,
                            ConfigOption.TOOLTIP_SWING, ConfigOption.LISTS_ENABLED,
                            ConfigOption.LIST_HIGHLIGHT_OPACITY, ConfigOption.LIST_OVERSCROLL,
                            ConfigOption.LIST_SCROLL_FREQUENCY);
                    addSection(panel, rowWidth, columns, columnWidth, "extended.screens",
                            ConfigOption.TEXT_FIELDS_ENABLED, ConfigOption.TEXT_CARET_FADE,
                            ConfigOption.TEXT_SHAKE, ConfigOption.TEXT_CHAR_LIFT,
                            ConfigOption.TRANSITIONS_ENABLED, ConfigOption.TRANSITION_OFFSET,
                            ConfigOption.STAGGER_ENABLED, ConfigOption.STAGGER_DELAY,
                            ConfigOption.CONTAINERS_ENABLED, ConfigOption.ADVANCEMENTS_ENABLED);
                    addSection(panel, rowWidth, columns, columnWidth, "extended.hud",
                            ConfigOption.HUD_ENABLED, ConfigOption.HUD_HOTBAR_GLIDE,
                            ConfigOption.HUD_PULSE_SCALE, ConfigOption.HUD_INDICATOR_LIFT,
                            ConfigOption.HUD_ACTIONBAR_LIFT, ConfigOption.CHAT_ENABLED,
                            ConfigOption.BOSS_BARS_ENABLED, ConfigOption.TAB_LIST_ENABLED,
                            ConfigOption.SUBTITLES_ENABLED, ConfigOption.TOASTS_ENABLED,
                            ConfigOption.REDUCED_MOTION);
                } else {
                    addSection(panel, rowWidth, columns, columnWidth, "extended.overlays",
                            ConfigOption.TOOLTIPS_ENABLED, ConfigOption.LISTS_ENABLED,
                            ConfigOption.LIST_OVERSCROLL, ConfigOption.TEXT_FIELDS_ENABLED);
                    addSection(panel, rowWidth, columns, columnWidth, "extended.hud",
                            ConfigOption.TRANSITIONS_ENABLED, ConfigOption.CONTAINERS_ENABLED,
                            ConfigOption.HUD_ENABLED, ConfigOption.CHAT_ENABLED,
                            ConfigOption.TOASTS_ENABLED, ConfigOption.REDUCED_MOTION);
                }
                panel.addSectionHeader(Component.translatable("juice.config.section.extended.preview"));
                ensureTextPreview(rowWidth);
                panel.addSingleRow(textPreview);
                addResetSectionRow(panel, rowWidth);
            }
        }
    }

    private void addSection(OptionsPanel panel, int rowWidth, int columns, int columnWidth, String sectionKey,
                            ConfigOption... sectionOptions) {
        panel.addSectionHeader(Component.translatable("juice.config.section." + sectionKey));
        List<AbstractWidget> widgets = java.util.Arrays.stream(sectionOptions)
                .map(option -> optionWidget(option, columnWidth))
                .toList();
        addWidgetPairs(panel, rowWidth, columns, widgets);
    }

    private void addWidgetPairs(OptionsPanel panel, int rowWidth, int columns, List<AbstractWidget> widgets) {
        if (columns == 1) {
            for (AbstractWidget widget : widgets) {
                widget.setWidth(rowWidth);
                panel.addSingleRow(widget);
            }
            return;
        }
        for (int i = 0; i < widgets.size(); i += 2) {
            AbstractWidget first = widgets.get(i);
            AbstractWidget second = i + 1 < widgets.size() ? widgets.get(i + 1) : null;
            panel.addPairRow(first, second);
        }
    }

    private void addResetSectionRow(OptionsPanel panel, int rowWidth) {
        Button resetTab = Button.builder(Component.translatable("juice.config.reset.section"), button -> {
            ConfigManager.resetGroup(group);
            status = null;
            pendingRebuild = Rebuild.TAB_RESET;
        }).bounds(0, 0, rowWidth, 20).build();
        resetTab.setTooltip(Tooltip.create(Component.translatable("juice.config.reset.section.tooltip")));
        panel.addSingleRow(resetTab);
    }

    private void ensureTextPreview(int width) {
        if (textPreview == null) {
            Component label = Component.translatable("juice.config.preview.text");
            textPreview = new EditBox(font, 0, 0, width, 20, label);
            textPreview.setHint(label);
        } else {
            textPreview.setWidth(width);
            textPreview.active = true;
        }
    }

    private void addPreview(int left, int contentWidth) {
        int demoWidth = (contentWidth - 36) / 2;
        addRenderableWidget(Button.builder(clicked ? PREVIEW_PRESSED : PREVIEW_BUTTON, button -> {
            clicked = !clicked;
            button.setMessage(clicked ? PREVIEW_PRESSED : PREVIEW_BUTTON);
        }).bounds(left, previewY, demoWidth, 20).build());
        MotionSlider slider = new MotionSlider(left + demoWidth + 8, previewY, demoWidth, PREVIEW_SLIDER,
                this::percentage, previewSlider, 0, 0.5, null, value -> previewSlider = value);
        slider.setTooltip(Tooltip.create(Component.translatable("juice.config.preview.slider.hint")));
        addRenderableWidget(slider);
        int itemX = left + 2 * demoWidth + 16;
        if (itemPreview == null) {
            itemPreview = new ItemPreview(itemX, previewY);
        } else {
            itemPreview.setPosition(itemX, previewY);
            itemPreview.active = true;
        }
        addRenderableWidget(itemPreview);
    }

    private AbstractWidget optionWidget(ConfigOption option, int width) {
        String optionKey = "juice.config.option." + option.group().key() + "." + option.key();
        Component rawLabel = Component.translatable(optionKey);
        Component description = Component.translatable(optionKey + ".tooltip");
        JuiceConfig current = ConfigManager.current();
        double value = option.read(current);
        double defaultValue = option.read(DEFAULTS);
        AbstractWidget widget;
        if (option.unit() == ConfigOption.Unit.FLAG) {
            Component label = value != defaultValue ? modifiedLabel(rawLabel) : rawLabel;
            widget = CycleButton.onOffBuilder(value != 0).create(0, 0, width, 20, label,
                    (button, enabled) -> {
                        adjust(option, enabled ? 1 : 0);
                        pendingRebuild = Rebuild.REFRESH;
                    });
            widget.setTooltip(Tooltip.create(Component.translatable("juice.config.tooltip.flag", rawLabel,
                    description)));
        } else {
            double range = option.maximum() - option.minimum();
            double defaultPosition = (defaultValue - option.minimum()) / range;
            widget = new MotionSlider(0, 0, width, rawLabel,
                    position -> display(option, option.minimum() + position * range),
                    (value - option.minimum()) / range, option.step() / range, defaultPosition,
                    () -> Math.abs(option.read(ConfigManager.current()) - defaultValue) > 1e-6,
                    position -> adjust(option, Math.abs(position - defaultPosition) < 1e-9 ? defaultValue
                            : option.minimum() + position * range));
            widget.setTooltip(Tooltip.create(Component.translatable("juice.config.reset.numeric", rawLabel,
                    description, display(option, defaultValue))));
        }
        widget.active = isOptionRelevant(option, current);
        optionControls.add(new OptionControl(option, widget));
        return widget;
    }

    private static Component modifiedLabel(Component label) {
        return Component.literal("• ").withColor(ACCENT & 0x00ffffff).append(label);
    }

    private static boolean isOptionRelevant(ConfigOption option, JuiceConfig config) {
        if (!config.enabled() && option != ConfigOption.ENABLED && option != ConfigOption.DEBUG) {
            return false;
        }
        if (option.group() == Group.BUTTONS) {
            if (!config.buttons().enabled() && option != ConfigOption.BUTTONS_ENABLED) {
                return false;
            }
            if ((option == ConfigOption.BUTTON_SHINE_DURATION || option == ConfigOption.BUTTON_SHINE_COOLDOWN
                    || option == ConfigOption.BUTTON_SHINE_CHANCE) && config.buttons().shineOpacity() <= 0) {
                return false;
            }
            return option != ConfigOption.BUTTON_TOGGLE_PULSE_SCALE || config.buttons().togglePulse();
        }
        if (option.group() == Group.SLIDERS) {
            if (!config.sliders().enabled() && option != ConfigOption.SLIDERS_ENABLED) {
                return false;
            }
            if ((option == ConfigOption.SLIDER_IMPACT_STRENGTH || option == ConfigOption.SLIDER_IMPACT_VERTICAL
                    || option == ConfigOption.SLIDER_IMPACT_SENSITIVITY || option == ConfigOption.SLIDER_IMPACT_DURATION
                    || option == ConfigOption.SLIDER_IMPACT_FREQUENCY) && !config.sliders().edgeImpact()) {
                return false;
            }
            return option != ConfigOption.SLIDER_MAX_LAG || config.sliders().settle();
        }
        if (option.group() == Group.INVENTORY) {
            if (!config.inventory().enabled() && option != ConfigOption.INVENTORY_ENABLED) {
                return false;
            }
            if (option == ConfigOption.ITEM_PICKUP_SCALE && !config.inventory().pickup()) {
                return false;
            }
            if (option == ConfigOption.ITEM_PLACEMENT_SCALE && !config.inventory().placement()) {
                return false;
            }
            return option != ConfigOption.ITEM_STACK_PULSE_SCALE || config.inventory().stackPulse();
        }
        if (option.group() == Group.EXTENDED) {
            if ((option == ConfigOption.TOOLTIP_SCALE || option == ConfigOption.TOOLTIP_FADE
                    || option == ConfigOption.TOOLTIP_LAG || option == ConfigOption.TOOLTIP_SWING)
                    && !config.extended().tooltips()) {
                return false;
            }
            if ((option == ConfigOption.LIST_HIGHLIGHT_OPACITY || option == ConfigOption.LIST_OVERSCROLL
                    || option == ConfigOption.LIST_SCROLL_FREQUENCY) && !config.extended().lists()) {
                return false;
            }
            if ((option == ConfigOption.TEXT_CARET_FADE || option == ConfigOption.TEXT_SHAKE
                    || option == ConfigOption.TEXT_CHAR_LIFT) && !config.extended().textFields()) {
                return false;
            }
            if (option == ConfigOption.TRANSITION_OFFSET && !config.extended().transitions()) {
                return false;
            }
            if (option == ConfigOption.STAGGER_DELAY
                    && (!config.extended().transitions() || !config.extended().stagger())) {
                return false;
            }
            if ((option == ConfigOption.HUD_HOTBAR_GLIDE || option == ConfigOption.HUD_PULSE_SCALE
                    || option == ConfigOption.HUD_INDICATOR_LIFT || option == ConfigOption.HUD_ACTIONBAR_LIFT)
                    && !config.extended().hud()) {
                return false;
            }
        }
        return true;
    }

    private void adjust(ConfigOption option, double value) {
        ConfigManager.adjust(option, value);
        JuiceConfig current = ConfigManager.current();
        if (presetButton != null) {
            presetButton.setValue(current.preset());
        }
        for (OptionControl control : optionControls) {
            control.widget().active = isOptionRelevant(control.option(), current);
        }
        status = null;
    }

    private Component display(ConfigOption option, double value) {
        return switch (option.unit()) {
            case PERCENT -> percentage(value);
            case FREQUENCY -> Component.translatable("juice.config.unit.frequency", decimals.format(value));
            case PIXELS -> Component.translatable("juice.config.unit.pixels", decimals.format(value));
            case DEGREES -> Component.translatable("juice.config.unit.degrees", decimals.format(value));
            case MILLISECONDS -> Component.translatable("juice.config.unit.milliseconds", decimals.format(value));
            case SECONDS -> Component.translatable("juice.config.unit.seconds", decimals.format(value));
            case HERTZ -> Component.translatable("juice.config.unit.hertz", decimals.format(value));
            case DECIMAL -> Component.literal(decimals.format(value));
            case FLAG -> throw new IllegalArgumentException("Expected a numeric configuration option");
        };
    }

    private Component percentage(double value) {
        return Component.translatable("juice.config.unit.percent", decimals.format(value * 100));
    }

    private static Component presetLabel(Preset preset) {
        return Component.translatable("juice.config.preset." + preset.name().toLowerCase(Locale.ROOT));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.centeredText(font, title, width / 2, titleY, ACCENT);
        if (captionVisible) {
            graphics.centeredText(font, PREVIEW, width / 2, previewY - 11, TEXT_COLOR);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (status != null) {
            graphics.centeredText(font, status, width / 2, footerY - 11, TEXT_COLOR);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return saving != null || finishInteraction(super.mouseClicked(event, doubleClick));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return saving != null || finishInteraction(super.mouseScrolled(x, y, horizontal, vertical));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return saving != null || finishInteraction(super.keyPressed(event));
    }

    private boolean finishInteraction(boolean handled) {
        if (pendingRebuild != null) {
            Rebuild rebuild = pendingRebuild;
            pendingRebuild = null;
            buildWidgets(rebuild, rebuild != Rebuild.SECTION);
        }
        return handled;
    }

    @Override
    public void onClose() {
        if (saving != null) {
            return;
        }
        if (initial.equals(ConfigManager.current())) {
            close();
            return;
        }
        saving = ConfigManager.save();
        status = Component.translatable("juice.config.saving");
        freezeWidgets();
    }

    @Override
    public void tick() {
        if (saving == null || !saving.isDone()) {
            return;
        }
        ConfigManager.SaveResult result = saving.join();
        saving = null;
        switch (result) {
            case SAVED -> close();
            case NEWER_VERSION -> status = Component.translatable("juice.config.error.newer_version");
            case FAILED -> status = Component.translatable("juice.config.error.save");
        }
        if (!closed) {
            buildWidgets(null, true);
        }
    }

    private void freezeWidgets() {
        clearFocus();
        for (var child : children()) {
            if (child instanceof AbstractWidget widget) {
                widget.active = false;
            }
        }
    }

    private void cancel() {
        ConfigManager.apply(initial);
        close();
    }

    private void close() {
        closed = true;
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        if (!closed && saving == null) {
            ConfigManager.apply(initial);
        }
    }

    private enum Rebuild { SECTION, PRESET, TAB_RESET, MODE, REFRESH }

    private record OptionControl(ConfigOption option, AbstractWidget widget) {}

    private final class OptionsPanel extends ContainerObjectSelectionList<OptionsPanel.Entry> {
        private final int rowWidth;

        OptionsPanel(Minecraft client, int width, int height, int y, int itemHeight, int rowWidth) {
            super(client, width, height, y, itemHeight);
            this.rowWidth = rowWidth;
            this.centerListVertically = false;
        }

        void addSectionHeader(Component title) {
            addEntry(new HeaderEntry(font, title, !children().isEmpty()), 18);
        }

        void addSingleRow(AbstractWidget widget) {
            addEntry(new RowEntry(List.of(widget), rowWidth, this));
        }

        void addPairRow(AbstractWidget left, AbstractWidget right) {
            List<AbstractWidget> row = right == null ? List.of(left) : List.of(left, right);
            addEntry(new RowEntry(row, rowWidth, this));
        }

        @Override
        public int getRowWidth() {
            return rowWidth;
        }

        @Override
        protected int scrollBarX() {
            return getRowRight() + 4;
        }

        abstract static class Entry extends ContainerObjectSelectionList.Entry<Entry> {
        }

        static final class HeaderEntry extends Entry {
            private final Font font;
            private final Component title;
            private final boolean showDivider;

            HeaderEntry(Font font, Component title, boolean showDivider) {
                this.font = font;
                this.title = title;
                this.showDivider = showDivider;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
                                       float delta) {
                int x = getContentX();
                int y = getContentY();
                int width = getContentWidth();
                if (showDivider) {
                    graphics.fill(x, y + 2, x + width, y + 3, DIVIDER);
                }
                graphics.text(font, title, x + 2, y + (showDivider ? 6 : 4), ACCENT, true);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of();
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of();
            }
        }

        static final class RowEntry extends Entry {
            private final List<AbstractWidget> widgets;
            private final int rowWidth;
            private final OptionsPanel owner;

            RowEntry(List<AbstractWidget> widgets, int rowWidth, OptionsPanel owner) {
                this.widgets = widgets;
                this.rowWidth = rowWidth;
                this.owner = owner;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
                                       float delta) {
                int clampedMouseY = mouseY >= owner.getY() && mouseY < owner.getBottom() ? mouseY : -1;
                int x = getContentX();
                int y = getContentY() + 2;
                if (widgets.size() == 1) {
                    AbstractWidget widget = widgets.getFirst();
                    widget.setPosition(x, y);
                    widget.extractRenderState(graphics, mouseX, clampedMouseY, delta);
                } else {
                    int columnWidth = (rowWidth - 8) / 2;
                    AbstractWidget first = widgets.get(0);
                    first.setPosition(x, y);
                    first.extractRenderState(graphics, mouseX, clampedMouseY, delta);
                    AbstractWidget second = widgets.get(1);
                    second.setPosition(x + columnWidth + 8, y);
                    second.extractRenderState(graphics, mouseX, clampedMouseY, delta);
                }
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return widgets;
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return widgets;
            }
        }
    }

    private static final class MotionSlider extends AbstractSliderButton {
        private final Component label;
        private final DoubleFunction<Component> format;
        private final DoubleConsumer update;
        private final double increment;
        private final double defaultPosition;
        private final BooleanSupplier modified;

        MotionSlider(int x, int y, int width, Component label, DoubleFunction<Component> format,
                     double position, double increment, double defaultPosition, BooleanSupplier modified,
                     DoubleConsumer update) {
            super(x, y, width, 20, label, position);
            this.label = label;
            this.format = format;
            this.increment = increment;
            this.defaultPosition = defaultPosition;
            this.modified = modified;
            this.update = update;
            updateMessage();
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (isFocused() && active && event.shortcutKey() == InputConstants.KEYCODE_BACKSPACE) {
                super.setValue(defaultPosition);
                return true;
            }
            if (canChangeValue && increment > 0 && (event.isLeft() || event.isRight())) {
                setValue(value + (event.isLeft() ? -increment : increment));
                return true;
            }
            return super.keyPressed(event);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (active && event.button() == InputConstants.MOUSE_BUTTON_RIGHT && isMouseOver(event.x(), event.y())) {
                super.setValue(defaultPosition);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        @Override
        protected void setValue(double position) {
            if (increment > 0 && position > 0 && position < 1) {
                position = Math.clamp(Math.round(position / increment) * increment, 0, 1);
            }
            super.setValue(position);
        }

        @Override
        protected void updateMessage() {
            Component displayLabel = modified != null && modified.getAsBoolean()
                    ? modifiedLabel(label) : label;
            setMessage(Component.translatable("juice.config.value", displayLabel, format.apply(value)));
        }

        @Override
        protected void applyValue() {
            update.accept(value);
        }
    }
}
