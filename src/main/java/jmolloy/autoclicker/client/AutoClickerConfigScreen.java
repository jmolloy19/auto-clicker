package jmolloy.autoclicker.client;

import java.time.Duration;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public class AutoClickerConfigScreen extends Screen {
    private static final int INTERVAL_DIGITS = Long.toString(ClickerConfig.MAX_INTERVAL_MS).length();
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
        int topY = 60;

        addBackendButton(leftX, 32, colW * 2 + gap);
        addLeftColumn(leftX, topY, colW);
        addRightColumn(rightX, topY, colW);

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(this.width / 2 - 50, this.height - 30, 100, 20).build());
    }

    private void addBackendButton(int x, int y, int w) {
        boolean useOs = config.backend == ClickBackend.OS;
        Component osError = useOs ? AutoClickerClient.SCHEDULER.osError() : null;
        Component backend = osError != null
                ? Component.translatable("jmolloy.autoclicker.backend.os_unavailable").withStyle(ChatFormatting.RED)
                : Component.translatable(config.backend.translationKey).withStyle(ChatFormatting.AQUA);

        Button button = Button.builder(Component.translatable("jmolloy.autoclicker.config.backend", backend), b -> {
            config.backend = useOs ? ClickBackend.IN_GAME : ClickBackend.OS;
            if (config.backend == ClickBackend.OS) {
                AutoClickerClient.SCHEDULER.retryOsClicks();
            }
            rebuildWidgets();
        }).bounds(x, y, w, 20).build();
        button.setTooltip(Tooltip.create(osError != null
                ? Component.translatable("jmolloy.autoclicker.config.backend.unavailable.tooltip", osError)
                : Component.translatable("jmolloy.autoclicker.config.backend.tooltip")));
        addRenderableWidget(button);
    }

    private void addLeftColumn(int x, int y, int w) {
        int cur = y;

        addRenderableWidget(Button.builder(toggleMessage("Left Click", config.leftEnabled), b -> {
            config.leftEnabled = !config.leftEnabled;
            rebuildWidgets();
        }).bounds(x, cur, w, 20).build());
        cur += 24;

        boolean leftIntervalEditable = config.leftEnabled && !config.holdLeft && !config.mobMode;
        leftLabelX = x;
        leftLabelY = cur;
        cur += 11;
        leftIntervalBox = new EditBox(this.font, x, cur, w, 20,
                Component.translatable("jmolloy.autoclicker.config.left.interval"));
        leftIntervalBox.setMaxLength(INTERVAL_DIGITS);
        leftIntervalBox.setValue(Long.toString(config.leftIntervalMs));
        leftIntervalBox.setResponder(s -> {
            try {
                long v = Long.parseLong(s);
                if (v >= ClickerConfig.MIN_INTERVAL_MS && v <= ClickerConfig.MAX_INTERVAL_MS) {
                    config.leftIntervalMs = v;
                }
            } catch (NumberFormatException ignored) {
            }
        });
        leftIntervalBox.setEditable(leftIntervalEditable);
        if (!leftIntervalEditable) {
            String msg = !config.leftEnabled ? "§eLeft Click§r is disabled."
                    : config.holdLeft ? "Disabled because §eHold Left§r is on."
                    : config.mobMode ? "Disabled because §eMob Mode§r is on."
                    : null;
            if (msg != null) {
                leftIntervalBox.setTooltip(Tooltip.create(Component.literal(msg)));
            }
        }
        addRenderableWidget(leftIntervalBox);
        addHelpIconAfterLabel(leftLabelX, leftLabelY,
                "jmolloy.autoclicker.config.left.interval",
                "jmolloy.autoclicker.config.left.interval.tooltip");
        cur += 24;

        Checkbox holdLeftBox = Checkbox.builder(
                styled("jmolloy.autoclicker.config.left.hold", config.leftEnabled),
                this.font)
                .pos(x, cur)
                .selected(config.holdLeft)
                .onValueChange((cb, value) -> {
                    config.holdLeft = value;
                    if (value) {
                        config.mobMode = false;
                        config.leftRespectAttackCooldown = false;
                    }
                    rebuildWidgets();
                })
                .build();
        holdLeftBox.active = config.leftEnabled;
        if (!config.leftEnabled) {
            holdLeftBox.setTooltip(Tooltip.create(Component.literal("§eLeft Click§r is disabled.")));
        }
        addRenderableWidget(holdLeftBox);
        addHelpIconAfterWidget(holdLeftBox, "jmolloy.autoclicker.config.left.hold.tooltip");
        cur += 24;

        Checkbox mobModeBox = Checkbox.builder(
                styled("jmolloy.autoclicker.config.left.mob_mode", config.leftEnabled),
                this.font)
                .pos(x, cur)
                .selected(config.mobMode)
                .onValueChange((cb, value) -> {
                    config.mobMode = value;
                    if (value) {
                        config.holdLeft = false;
                    } else {
                        config.leftRespectAttackCooldown = false;
                    }
                    rebuildWidgets();
                })
                .build();
        mobModeBox.active = config.leftEnabled;
        if (!config.leftEnabled) {
            mobModeBox.setTooltip(Tooltip.create(Component.literal("§eLeft Click§r is disabled.")));
        }
        addRenderableWidget(mobModeBox);
        addHelpIconAfterWidget(mobModeBox, "jmolloy.autoclicker.config.left.mob_mode.tooltip");
        cur += 24;

        boolean respectCooldownActive = config.leftEnabled && config.mobMode;
        Checkbox respectCooldownBox = Checkbox.builder(
                styled("jmolloy.autoclicker.config.left.respect_cooldown", respectCooldownActive),
                this.font)
                .pos(x, cur)
                .selected(config.leftRespectAttackCooldown)
                .onValueChange((cb, value) -> config.leftRespectAttackCooldown = value)
                .build();
        respectCooldownBox.active = respectCooldownActive;
        if (!respectCooldownActive) {
            String msg = !config.leftEnabled ? "§eLeft Click§r is disabled."
                    : "Disabled because §eMob Mode§r is off.";
            respectCooldownBox.setTooltip(Tooltip.create(Component.literal(msg)));
        }
        addRenderableWidget(respectCooldownBox);
        addHelpIconAfterWidget(respectCooldownBox,
                "jmolloy.autoclicker.config.left.respect_cooldown.tooltip");
    }

    private void addRightColumn(int x, int y, int w) {
        int cur = y;

        addRenderableWidget(Button.builder(toggleMessage("Right Click", config.rightEnabled), b -> {
            config.rightEnabled = !config.rightEnabled;
            rebuildWidgets();
        }).bounds(x, cur, w, 20).build());
        cur += 24;

        boolean rightIntervalEditable = config.rightEnabled && !config.holdRight;
        rightLabelX = x;
        rightLabelY = cur;
        cur += 11;
        rightIntervalBox = new EditBox(this.font, x, cur, w, 20,
                Component.translatable("jmolloy.autoclicker.config.right.interval"));
        rightIntervalBox.setMaxLength(INTERVAL_DIGITS);
        rightIntervalBox.setValue(Long.toString(config.rightIntervalMs));
        rightIntervalBox.setResponder(s -> {
            try {
                long v = Long.parseLong(s);
                if (v >= ClickerConfig.MIN_INTERVAL_MS && v <= ClickerConfig.MAX_INTERVAL_MS) {
                    config.rightIntervalMs = v;
                }
            } catch (NumberFormatException ignored) {
            }
        });
        rightIntervalBox.setEditable(rightIntervalEditable);
        if (!rightIntervalEditable) {
            String msg = !config.rightEnabled ? "§eRight Click§r is disabled."
                    : config.holdRight ? "Disabled because §eHold Right§r is on."
                    : null;
            if (msg != null) {
                rightIntervalBox.setTooltip(Tooltip.create(Component.literal(msg)));
            }
        }
        addRenderableWidget(rightIntervalBox);
        addHelpIconAfterLabel(rightLabelX, rightLabelY,
                "jmolloy.autoclicker.config.right.interval",
                "jmolloy.autoclicker.config.right.interval.tooltip");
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
        if (!config.rightEnabled) {
            holdRightBox.setTooltip(Tooltip.create(Component.literal("§eRight Click§r is disabled.")));
        }
        addRenderableWidget(holdRightBox);
        addHelpIconAfterWidget(holdRightBox, "jmolloy.autoclicker.config.right.hold.tooltip");
    }

    private void addHelpIconAfterLabel(int labelX, int labelY, String labelKey, String tooltipKey) {
        int labelWidth = this.font.width(Component.translatable(labelKey));
        int textBottom = labelY + this.font.lineHeight - 1;
        int iconY = textBottom - HelpIcon.SIZE + 1;
        HelpIcon icon = new HelpIcon(labelX + labelWidth + 3, iconY,
                Component.translatable(tooltipKey));
        addRenderableWidget(icon);
    }

    private void addHelpIconAfterWidget(net.minecraft.client.gui.components.AbstractWidget widget,
            String tooltipKey) {
        int iconX = widget.getX() + widget.getWidth() + 4;
        int textBottom = widget.getY() + (widget.getHeight() + this.font.lineHeight) / 2 - 1;
        int iconY = textBottom - HelpIcon.SIZE + 1;
        HelpIcon icon = new HelpIcon(iconX, iconY, Component.translatable(tooltipKey));
        addRenderableWidget(icon);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor) {
        super.extractRenderState(extractor);
        boolean leftIntervalActive = config.leftEnabled && !config.holdLeft && !config.mobMode;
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

    private static Component toggleMessage(String label, boolean enabled) {
        MutableComponent state = enabled
                ? Component.literal("Enabled").withStyle(ChatFormatting.GREEN)
                : Component.literal("Disabled").withStyle(ChatFormatting.RED);
        return Component.literal(label + ": ").append(state);
    }

    @Override
    public void onClose() {
        config.save();
        this.minecraft.setScreenAndShow(parent);
    }

    private static class HelpIcon extends AbstractButton {
        static final int SIZE = 9;
        private static final int TEX_SIZE = 9;
        private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
                "auto-clicker", "textures/gui/help_icon.png");

        HelpIcon(int x, int y, Component tooltipText) {
            super(x, y, SIZE, SIZE, Component.empty());
            setTooltip(Tooltip.create(tooltipText));
            setTooltipDelay(Duration.ofMillis(250));
        }

        @Override
        public void onPress(InputWithModifiers input) {
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor extractor) {
            extractor.blit(GuiPipeline.TEXTURED, TEXTURE,
                    getX(), getY(), 0f, 0f, SIZE, SIZE, TEX_SIZE, TEX_SIZE, TEX_SIZE, TEX_SIZE);
        }

        @Override
        protected void handleCursor(GuiGraphicsExtractor extractor) {
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
        }
    }
}
