package jmolloy.autoclicker.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class AutoClickerConfigScreen extends Screen {
    private static final long MS_PER_TICK = 50L;
    private static final long MIN_INTERVAL_TICKS = 1L;
    private static final long MAX_INTERVAL_TICKS = 1999L;
    private static final int COLOR_ENABLED = 0xFFFFFFFF;
    private static final int COLOR_DISABLED = 0xFFA0A0A0;

    private final Screen parent;
    private final ClickerConfig config;

    private EditBox leftIntervalBox;
    private EditBox rightIntervalBox;

    private int leftLabelX, leftLabelY;
    private int rightLabelX, rightLabelY;

    public AutoClickerConfigScreen(Screen parent, ClickerConfig config) {
        super(Component.translatable("jmolloy.autoclicker.config.title"));
        this.parent = parent;
        this.config = config;
    }

    @Override
    protected void init() {
        int colW = 160;
        int gap = 10;
        int leftX = this.width / 2 - colW - gap / 2;
        int rightX = this.width / 2 + gap / 2;
        int topY = 40;

        addLeftColumn(leftX, topY, colW);
        addRightColumn(rightX, topY, colW);

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(this.width / 2 - 50, this.height - 30, 100, 20).build());
    }

    private void addLeftColumn(int x, int y, int w) {
        int cur = y;

        addRenderableWidget(Checkbox.builder(
                Component.translatable("jmolloy.autoclicker.config.left.enabled"),
                this.font)
                .pos(x, cur)
                .selected(config.leftEnabled)
                .onValueChange((cb, value) -> {
                    config.leftEnabled = value;
                    rebuildWidgets();
                })
                .build());
        cur += 24;

        leftLabelX = x;
        leftLabelY = cur;
        cur += 11;
        leftIntervalBox = new EditBox(this.font, x, cur, w, 20,
                Component.translatable("jmolloy.autoclicker.config.left.interval"));
        leftIntervalBox.setMaxLength(4);
        leftIntervalBox.setValue(Long.toString(config.leftIntervalMs / MS_PER_TICK));
        leftIntervalBox.setResponder(s -> {
            try {
                long v = Long.parseLong(s);
                if (v >= MIN_INTERVAL_TICKS && v <= MAX_INTERVAL_TICKS) {
                    config.leftIntervalMs = v * MS_PER_TICK;
                }
            } catch (NumberFormatException ignored) {
            }
        });
        leftIntervalBox.setEditable(config.leftEnabled && !config.leftMobInSightOnly);
        addRenderableWidget(leftIntervalBox);
        cur += 24;

        Checkbox mobInSight = Checkbox.builder(
                styled("jmolloy.autoclicker.config.left.mob_in_sight", config.leftEnabled),
                this.font)
                .pos(x, cur)
                .selected(config.leftMobInSightOnly)
                .onValueChange((cb, value) -> {
                    config.leftMobInSightOnly = value;
                    if (!value) {
                        config.leftRespectAttackCooldown = false;
                    }
                    rebuildWidgets();
                })
                .build();
        mobInSight.active = config.leftEnabled;
        addRenderableWidget(mobInSight);
        cur += 24;

        Checkbox respectCooldown = Checkbox.builder(
                styled("jmolloy.autoclicker.config.left.respect_cooldown",
                        config.leftEnabled && config.leftMobInSightOnly),
                this.font)
                .pos(x, cur)
                .selected(config.leftRespectAttackCooldown)
                .onValueChange((cb, value) -> config.leftRespectAttackCooldown = value)
                .build();
        respectCooldown.active = config.leftEnabled && config.leftMobInSightOnly;
        addRenderableWidget(respectCooldown);
    }

    private void addRightColumn(int x, int y, int w) {
        int cur = y;

        addRenderableWidget(Checkbox.builder(
                Component.translatable("jmolloy.autoclicker.config.right.enabled"),
                this.font)
                .pos(x, cur)
                .selected(config.rightEnabled)
                .onValueChange((cb, value) -> {
                    config.rightEnabled = value;
                    rebuildWidgets();
                })
                .build());
        cur += 24;

        rightLabelX = x;
        rightLabelY = cur;
        cur += 11;
        rightIntervalBox = new EditBox(this.font, x, cur, w, 20,
                Component.translatable("jmolloy.autoclicker.config.right.interval"));
        rightIntervalBox.setMaxLength(4);
        rightIntervalBox.setValue(Long.toString(config.rightIntervalMs / MS_PER_TICK));
        rightIntervalBox.setResponder(s -> {
            try {
                long v = Long.parseLong(s);
                if (v >= MIN_INTERVAL_TICKS && v <= MAX_INTERVAL_TICKS) {
                    config.rightIntervalMs = v * MS_PER_TICK;
                }
            } catch (NumberFormatException ignored) {
            }
        });
        rightIntervalBox.setEditable(config.rightEnabled);
        addRenderableWidget(rightIntervalBox);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(extractor, mouseX, mouseY, partialTick);
        extractor.text(this.font,
                Component.translatable("jmolloy.autoclicker.config.left.interval"),
                leftLabelX, leftLabelY, config.leftEnabled ? COLOR_ENABLED : COLOR_DISABLED);
        extractor.text(this.font,
                Component.translatable("jmolloy.autoclicker.config.right.interval"),
                rightLabelX, rightLabelY, config.rightEnabled ? COLOR_ENABLED : COLOR_DISABLED);
    }

    private static MutableComponent styled(String translationKey, boolean enabled) {
        MutableComponent c = Component.translatable(translationKey);
        return enabled ? c : c.withStyle(ChatFormatting.GRAY);
    }

    @Override
    public void onClose() {
        config.save();
        this.minecraft.setScreen(parent);
    }
}
