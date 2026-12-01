package dev.juicemod.client.screen;

import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.ConfigOption;
import dev.juicemod.client.config.ConfigOption.Group;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.config.Preset;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class JuiceConfigScreen extends Screen {
    private static final int TEXT_COLOR = 0xffe6e2d9;
    private static final int ACCENT = 0xfff6d878;
    private static final Component PREVIEW = Component.translatable("juice.config.preview");
    private static final Component PREVIEW_BUTTON = Component.translatable("juice.config.preview.button");
    private static final Component PREVIEW_PRESSED = Component.translatable("juice.config.preview.pressed");
    private static final Component PREVIEW_SLIDER = Component.translatable("juice.config.preview.slider");
    private static final Group[] SECTIONS = Group.values();

    private final Screen parent;
    private JuiceConfig initial;
    private Group group = Group.GENERAL;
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
    private int previewY;

    public JuiceConfigScreen(Screen parent) {
        super(Component.translatable("juice.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        initial = ConfigManager.current();
        String language = minecraft.getLanguageManager().getSelected();
        decimals = NumberFormat.getNumberInstance(Locale.forLanguageTag(language.replace('_', '-')));
        decimals.setMaximumFractionDigits(2);
        buildWidgets(false);
    }

    @Override
    protected void repositionElements() {
        buildWidgets(false);
    }

    private void buildWidgets(boolean focusSection) {
        clearWidgets();
        clearFocus();
        int contentWidth = Math.min(308, width - 12);
        int left = (width - contentWidth) / 2;
        int halfWidth = (contentWidth - 8) / 2;
        int tabWidth = (contentWidth - 4 * (SECTIONS.length - 1)) / SECTIONS.length;
        boolean compact = height < 236;
        int tabY = compact ? 17 : 25;
        int optionsY = compact ? 40 : 53;
        int rowHeight = compact ? 20 : 23;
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
            }).bounds(left + i++ * (tabWidth + 4), tabY, tabWidth, 20).build();
            addRenderableWidget(tab);
            if (focusSection && group == section) {
                setInitialFocus(tab);
            }
        }

        presetButton = null;
        if (group == Group.GENERAL) {
            presetButton = addRenderableWidget(CycleButton.builder(JuiceConfigScreen::presetLabel,
                            ConfigManager.current().preset()).withValues(Preset.values())
                    .create(left, optionsY, halfWidth, 20, Component.translatable("juice.config.preset"), (button, preset) -> {
                        ConfigManager.apply(ConfigManager.current().select(preset));
                        status = null;
                        pendingRebuild = Rebuild.PRESET;
                    }));
            addRenderableWidget(Button.builder(Component.translatable("juice.config.reset"), button -> {
                ConfigManager.apply(JuiceConfig.defaults());
                status = null;
                pendingRebuild = Rebuild.PRESET;
            }).bounds(left + halfWidth + 8, optionsY, halfWidth, 20).build());
        }

        i = 0;
        for (ConfigOption option : ConfigOption.values()) {
            if (option.group() != group) {
                continue;
            }
            int x = left + i % 2 * (halfWidth + 8);
            int y = optionsY + (i / 2 + (group == Group.GENERAL ? 1 : 0)) * rowHeight;
            addRenderableWidget(optionWidget(option, x, y, halfWidth));
            i++;
        }
        if (group == Group.EXTENDED) {
            int y = optionsY + (i + 1) / 2 * rowHeight;
            if (textPreview == null) {
                Component label = Component.translatable("juice.config.preview.text");
                textPreview = new EditBox(font, left, y, contentWidth, 20, label);
                textPreview.setHint(label);
            } else {
                textPreview.setWidth(contentWidth);
                textPreview.setPosition(left, y);
                textPreview.active = true;
            }
            addRenderableWidget(textPreview);
        }

        previewY = Math.min(182, height - 58);
        int demoWidth = (contentWidth - 36) / 2;
        addRenderableWidget(Button.builder(clicked ? PREVIEW_PRESSED : PREVIEW_BUTTON, button -> {
            clicked = !clicked;
            button.setMessage(clicked ? PREVIEW_PRESSED : PREVIEW_BUTTON);
        }).bounds(left, previewY, demoWidth, 20).build());
        addRenderableWidget(new MotionSlider(left + demoWidth + 8, previewY, demoWidth, PREVIEW_SLIDER,
                this::percentage, previewSlider, 0, value -> previewSlider = value));
        int itemX = left + 2 * demoWidth + 16;
        if (itemPreview == null) {
            itemPreview = new ItemPreview(itemX, previewY);
        } else {
            itemPreview.setPosition(itemX, previewY);
            itemPreview.active = true;
        }
        addRenderableWidget(itemPreview);

        int footerWidth = (contentWidth - 8) / 2;
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> cancel())
                .bounds(left, height - 26, footerWidth, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(left + footerWidth + 8, height - 26, footerWidth, 20).build());
        if (saving != null) {
            freezeWidgets();
        }
    }

    private AbstractWidget optionWidget(ConfigOption option, int x, int y, int width) {
        Component label = Component.translatable("juice.config.option." + option.group().key() + "." + option.key());
        double value = option.read(ConfigManager.current());
        AbstractWidget widget;
        if (option.unit() == ConfigOption.Unit.FLAG) {
            widget = CycleButton.onOffBuilder(value != 0).create(x, y, width, 20, label,
                    (button, enabled) -> adjust(option, enabled ? 1 : 0));
        } else {
            double range = option.maximum() - option.minimum();
            widget = new MotionSlider(x, y, width, label,
                    position -> display(option, option.minimum() + position * range),
                    (value - option.minimum()) / range, option.step() / range,
                    position -> adjust(option, option.minimum() + position * range));
        }
        widget.setTooltip(Tooltip.create(label));
        return widget;
    }

    private void adjust(ConfigOption option, double value) {
        ConfigManager.adjust(option, value);
        if (presetButton != null) {
            presetButton.setValue(ConfigManager.current().preset());
        }
        status = null;
    }

    private Component display(ConfigOption option, double value) {
        return switch (option.unit()) {
            case PERCENT -> percentage(value);
            case FREQUENCY -> Component.translatable("juice.config.unit.frequency", decimals.format(value));
            case PIXELS -> Component.translatable("juice.config.unit.pixels", decimals.format(value));
            case DEGREES -> Component.translatable("juice.config.unit.degrees", decimals.format(value));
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
        graphics.centeredText(font, title, width / 2, height < 236 ? 4 : 9, ACCENT);
        if (height >= 212) {
            graphics.centeredText(font, PREVIEW, width / 2, previewY - 12, TEXT_COLOR);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (status != null) {
            graphics.centeredText(font, status, width / 2, height - 37, TEXT_COLOR);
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
            buildWidgets(rebuild == Rebuild.SECTION);
            if (rebuild == Rebuild.PRESET) {
                setInitialFocus(presetButton);
            }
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
            buildWidgets(false);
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

    private enum Rebuild { SECTION, PRESET }

    private static final class MotionSlider extends AbstractSliderButton {
        private final Component label;
        private final DoubleFunction<Component> format;
        private final DoubleConsumer update;
        private final double increment;

        MotionSlider(int x, int y, int width, Component label, DoubleFunction<Component> format,
                     double position, double increment, DoubleConsumer update) {
            super(x, y, width, 20, label, position);
            this.label = label;
            this.format = format;
            this.increment = increment;
            this.update = update;
            updateMessage();
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (canChangeValue && increment > 0 && (event.isLeft() || event.isRight())) {
                setValue(value + (event.isLeft() ? -increment : increment));
                return true;
            }
            return super.keyPressed(event);
        }

        @Override
        protected void setValue(double position) {
            if (increment > 0 && position > 0 && position < 1) {
                position = Math.round(position / increment) * increment;
            }
            super.setValue(position);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("juice.config.value", label, format.apply(value)));
        }

        @Override
        protected void applyValue() {
            update.accept(value);
        }
    }
}
