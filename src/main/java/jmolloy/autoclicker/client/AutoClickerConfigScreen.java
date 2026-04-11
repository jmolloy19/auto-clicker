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

        boolean leftIntervalEditable = config.leftEnabled && !config.holdLeft;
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
        leftIntervalBox.setEditable(leftIntervalEditable);
        addRenderableWidget(leftIntervalBox);
        cur += 24;

        Checkbox holdLeftBox = Checkbox.builder(
                styled("jmolloy.autoclicker.config.left.hold", config.leftEnabled),
                this.font)
                .pos(x, cur)
                .selected(config.holdLeft)
                .onValueChange((cb, value) -> {
                    config.holdLeft = value;
                    if (value) {
                        config.leftMobInSightOnly = false;
                        config.leftRespectAttackCooldown = false;
                    }
                    rebuildWidgets();
                })
                .build();
        holdLeftBox.active = config.leftEnabled;
        addRenderableWidget(holdLeftBox);
        cur += 24;

        boolean mobInSightActive = config.leftEnabled && !config.holdLeft;
        Checkbox mobInSight = Checkbox.builder(
                styled("jmolloy.autoclicker.config.left.mob_in_sight", mobInSightActive),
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
        mobInSight.active = mobInSightActive;
        addRenderableWidget(mobInSight);
        cur += 24;

        boolean respectCooldownActive = mobInSightActive && config.leftMobInSightOnly;
        Checkbox respectCooldown = Checkbox.builder(
                styled("jmolloy.autoclicker.config.left.respect_cooldown", respectCooldownActive),
                this.font)
                .pos(x, cur)
                .selected(config.leftRespectAttackCooldown)
                .onValueChange((cb, value) -> config.leftRespectAttackCooldown = value)
                .build();
        respectCooldown.active = respectCooldownActive;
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

        boolean rightIntervalEditable = config.rightEnabled && !config.holdRight;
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
        rightIntervalBox.setEditable(rightIntervalEditable);
        addRenderableWidget(rightIntervalBox);
        cur += 24;

        Checkbox holdRightBox = Checkbox.builder(
                styled("jmolloy.autoclicker.config.right.hold", config.rightEnabled),
                this.font)
                .pos(x, cur)
                .selected(config.holdRight)
                .onValueChange((cb, value) -> {
                    config.holdRight = value;
                    rebuildWidgets();
                })
                .build();
        holdRightBox.active = config.rightEnabled;
        addRenderableWidget(holdRightBox);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(extractor, mouseX, mouseY, partialTick);
        boolean leftIntervalActive = config.leftEnabled && !config.holdLeft;
        boolean rightIntervalActive = config.rightEnabled && !config.holdRight;
        extractor.text(this.font,
                Component.translatable("jmolloy.autoclicker.config.left.interval"),
                leftLabelX, leftLabelY, leftIntervalActive ? COLOR_ENABLED : COLOR_DISABLED);
        extractor.text(this.font,
                Component.translatable("jmolloy.autoclicker.config.right.interval"),
                rightLabelX, rightLabelY, rightIntervalActive ? COLOR_ENABLED : COLOR_DISABLED);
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
