package thaumcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.crystals.CrystalContent;
import thaumcraft.thaumaturgy.FocalMenu;
import thaumcraft.thaumaturgy.FocalName;
import thaumcraft.thaumaturgy.FocusCanvas;
import thaumcraft.thaumaturgy.FocusProgram;
import thaumcraft.thaumaturgy.ThaumaturgyContent;

@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class FocalScreen extends AbstractContainerScreen<FocalMenu> {
    private static final int PANEL = 0xff1a292c, BOARD = 0xff101c22, EDGE = 0xff496a68;
    private static final int TEXT = 0xffe6efeb, MUTED = 0xffb3c9c4, GOLD = 0xfff1cc86, ERROR = 0xffffac9a;
    private static final int VIEW_X = 8, VIEW_Y = 58, VIEW_W = 175, VIEW_H = 80;
    private static final String[] ACTIONS = {"craft", "medium", "effect", "power", "duration", "add",
            "remove", "modifier", "branch", "forks", "cone", "radius", "seconds", "target",
            "plan_x", "plan_y", "plan_z", "plan_mode", "speed", "option", "fortune", "silk",
            "graph_enter", "graph_back", "graph_remove"};
    private final Button[] buttons = new Button[ACTIONS.length];
    private final List<Icon> graph = new ArrayList<>();
    private final List<Icon> palette = new ArrayList<>();
    private List<FocusCanvas.Node> nodes = List.of();
    private FocusProgram drawn;
    private int kind, lastSelection = -2, paletteMask = -1;
    private boolean emptyEffect, dragging;
    private ItemStack namedStack = ItemStack.EMPTY;
    private EditBox name;
    private String initialName = "";
    private float zoom = 1, panX, panY;

    public FocalScreen(FocalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, FocalMenu.WIDTH, FocalMenu.HEIGHT);
    }

    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event) {
        event.register(ThaumaturgyContent.MENU.get(), FocalScreen::new);
        event.register(ThaumaturgyContent.POUCH_MENU.get(), PouchScreen::new);
    }

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ThaumaturgyContent.TURRET_ARROW.get(), net.minecraft.client.renderer.entity.TippableArrowRenderer::new);
        event.registerEntityRenderer(ThaumaturgyContent.COLLAPSER.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ThaumaturgyContent.PROJECTILE.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ThaumaturgyContent.SPELLBAT.get(), net.minecraft.client.renderer.entity.BatRenderer::new);
        event.registerEntityRenderer(ThaumaturgyContent.FIELD.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("focal.thaumcraft." + key, args);
    }

    private void send(int action) {
        if (action == 0 && !name.getValue().equals(initialName)) {
            ClientPacketDistributor.sendToServer(new FocalName(menu.containerId, name.getValue()));
        } else if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
        }
    }

    @Override protected void init() {
        super.init();
        graph.clear();
        palette.clear();
        drawn = null;
        lastSelection = -2;
        paletteMask = -1;
        for (int i = 0; i < buttons.length; i++) {
            int action = i;
            buttons[i] = addRenderableWidget(Button.builder(label(ACTIONS[i]), button -> send(action))
                    .bounds(leftPos, topPos, 55, 14).build());
            buttons[i].setTooltip(Tooltip.create(label(ACTIONS[i])));
        }
        place(0, 211, 24, 94, 16, label("craft"));
        place(5, 65, 143, 25, 16, Component.literal("E+"));
        place(6, 93, 143, 25, 16, Component.literal("E−"));
        place(22, 8, 143, 25, 16, Component.literal("→+"));
        place(23, 36, 143, 25, 16, Component.literal("←"));
        place(24, 121, 143, 18, 16, Component.literal("×"));
        var labels = List.of("medium", "effect", "modifier");
        for (int i = 0; i < labels.size(); i++) {
            int tab = i;
            addRenderableWidget(Button.builder(Component.literal(List.of("M", "E", "+").get(i)), button -> {
                kind = tab;
                paletteMask = -1;
                containerTick();
            }).bounds(leftPos + 237 + i * 23, topPos + 46, 22, 13).build())
                    .setTooltip(Tooltip.create(label(labels.get(i))));
        }
        addRenderableWidget(Button.builder(Component.literal("↺"), button -> center())
                .bounds(leftPos + 164, topPos + 44, 18, 13).build())
                .setTooltip(Tooltip.create(label("canvas_center")));
        var oldName = name;
        name = addRenderableWidget(new EditBox(font, leftPos + 31, topPos + 24, 170, 16, label("name")));
        name.setMaxLength(FocalName.LIMIT);
        name.setHint(label("name"));
        if (oldName == null) syncFocusName();
        else name.setValue(oldName.getValue());
        containerTick();
    }

    private boolean hasFocusItem() { return menu.value(9) > 0; }

    private void syncFocusName() {
        var stack = menu.getSlot(0).getItem();
        if (ItemStack.matches(stack, namedStack)) return;
        namedStack = stack.copy();
        name.setValue(stack.isEmpty() ? "" : stack.getHoverName().getString());
        initialName = name.getValue();
    }

    private void refreshPalette(int mask) {
        palette.forEach(this::removeWidget);
        palette.clear();
        var choices = kind == FocusCanvas.MEDIUM ? FocusProgram.MEDIA
                : kind == FocusCanvas.EFFECT ? FocusProgram.EFFECTS : FocusProgram.MODIFIERS;
        int base = kind == FocusCanvas.MEDIUM ? 80 : kind == FocusCanvas.EFFECT ? 88 : 100;
        for (int i = 0; i < choices.size(); i++) {
            if ((mask & (1 << i)) == 0) continue;
            int action = base + i;
            int index = palette.size();
            var icon = new Icon(leftPos + 190 + index % 6 * 19, topPos + 63 + index / 6 * 18,
                    17, choices.get(i), button -> send(action));
            icon.choice = i;
            palette.add(addRenderableWidget(icon));
        }
        paletteMask = mask;
    }

    private void rebuild() {
        graph.forEach(this::removeWidget);
        graph.clear();
        nodes = hasFocusItem() ? FocusCanvas.nodes(menu.program()) : List.of();
        for (int i = 0; i < nodes.size(); i++) {
            int index = i;
            var node = nodes.get(i);
            String icon = emptyEffect && node.kind() == FocusCanvas.EFFECT ? "socket" : node.name();
            graph.add(addRenderableWidget(new Icon(0, 0, 24, icon, button -> send(FocusCanvas.FIRST_SELECT + index))));
        }
        drawn = hasFocusItem() ? menu.program() : null;
        positionNodes();
    }

    // The projected traversal advances down the board, with sibling branches across it.
    private void positionNodes() {
        for (int i = 0; i < graph.size(); i++) {
            var node = nodes.get(i);
            var button = graph.get(i);
            int size = Math.max(12, Math.round(24 * zoom));
            int x = leftPos + VIEW_X + Math.round(panX + node.y() * zoom);
            int y = topPos + VIEW_Y + Math.round(panY + node.x() * zoom);
            button.setRectangle(size, size, x, y);
            button.visible = x >= leftPos + VIEW_X && x + size <= leftPos + VIEW_X + VIEW_W
                    && y >= topPos + VIEW_Y && y + size <= topPos + VIEW_Y + VIEW_H;
            button.active = hasFocusItem() && !menu.working();
            button.selected = menu.value(29) == i;
        }
    }

    public int[] nodeCenter(int index) {
        var button = graph.get(index);
        return new int[]{button.getX() + button.getWidth() / 2, button.getY() + button.getHeight() / 2};
    }

    public int nodeCount() { return nodes.size(); }

    public void center() {
        if (nodes.isEmpty()) return;
        int height = nodes.stream().mapToInt(FocusCanvas.Node::x).max().orElse(0) + 24;
        int width = nodes.stream().mapToInt(FocusCanvas.Node::y).max().orElse(0) + 24;
        zoom = Math.clamp(Math.min((VIEW_W - 12F) / width, (VIEW_H - 10F) / height), .5F, 1F);
        panX = (VIEW_W - width * zoom) / 2;
        panY = Math.max(3, (VIEW_H - height * zoom) / 2);
        positionNodes();
    }

    private FocusProgram.Branch path() {
        int selected = menu.value(29);
        if (selected < 0 || selected >= nodes.size()) return menu.program().root();
        var node = nodes.get(selected);
        var program = menu.program().at(node.address());
        return node.branch() == 0 ? program.root() : program.branches().get(node.branch() - 1);
    }

    private void place(int action, int x, int y, int width, int height, Component caption) {
        var button = buttons[action];
        button.setRectangle(width, height, leftPos + x, topPos + y);
        button.setMessage(caption);
    }

    @Override public void containerTick() {
        super.containerTick();
        if (name == null) return;
        syncFocusName();
        boolean usable = hasFocusItem() && !menu.working();
        name.setEditable(usable);
        boolean missingEffect = menu.value(FocalMenu.EMPTY_EFFECT) == 1;
        if (missingEffect != emptyEffect || (hasFocusItem() ? !menu.program().equals(drawn) : drawn != null)) {
            boolean initial = drawn == null;
            emptyEffect = missingEffect;
            rebuild();
            if (initial) center();
        }
        if (menu.value(29) != lastSelection) {
            kind = Math.clamp(menu.value(28), 0, 2);
            lastSelection = menu.value(29);
            paletteMask = -1;
        }
        int mask = hasFocusItem() ? menu.value(FocalMenu.PALETTE_MEDIUM + kind) : 0;
        if (mask != paletteMask) refreshPalette(mask);
        for (var button : buttons) {
            button.visible = false;
            button.active = usable;
        }
        for (int action : new int[]{0, 5, 6, 22, 23, 24}) buttons[action].visible = true;
        buttons[0].active &= menu.value(30) == 0;
        buttons[0].setTooltip(Tooltip.create(label(menu.value(30) == 0 ? "craft" : "canvas_issue_" + menu.value(30))));
        var path = path();
        buttons[5].active &= !emptyEffect && menu.value(8) < FocusProgram.MAX_EFFECTS;
        buttons[6].active &= !emptyEffect && (path.effects().size() > 1 || !path.effects().isEmpty() && !path.next().isEmpty());
        buttons[22].active &= !emptyEffect && (menu.value(26) == 1
                || menu.value(25) < FocusProgram.MAX_DEPTH - 1 && menu.program().graphNodes().size() < FocusProgram.MAX_DEPTH
                && !path.medium().equals("plan"));
        buttons[22].setMessage(Component.literal(menu.value(26) == 1 ? "→" : "→+"));
        buttons[23].active &= menu.value(25) > 0;
        buttons[24].active &= !emptyEffect && menu.value(26) == 1 && !path.effects().isEmpty();
        refreshSettings(usable);
        int selected = menu.value(kind == FocusCanvas.MEDIUM ? 3 : kind == FocusCanvas.EFFECT ? 4 : 11);
        for (var icon : palette) {
            icon.active = usable;
            icon.selected = icon.choice == selected && (kind != FocusCanvas.EFFECT || !emptyEffect);
        }
        positionNodes();
    }

    private void refreshSettings(boolean usable) {
        if (!hasFocusItem()) return;
        int[] settings = kind == FocusCanvas.EFFECT ? effectSettings() : kind == FocusCanvas.MODIFIER
                ? (menu.value(11) == 1 ? new int[]{9, 10} : new int[0]) : switch (menu.value(3)) {
                    case 2 -> new int[]{18, 19};
                    case 3 -> new int[]{11, 12};
                    case 4, 6 -> new int[]{13};
                    case 5 -> new int[]{14, 15, 16, 17};
                    default -> new int[0];
                };
        for (int i = 0; i < settings.length; i++) {
            int action = settings[i];
            var caption = settingLabel(action);
            place(action, 189 + i % 2 * 59, 101 + i / 2 * 17, 57, 15,
                    Component.literal(font.substrByWidth(caption, 51).getString()));
            buttons[action].setTooltip(Tooltip.create(label(ACTIONS[action]).copy().append(" · ").append(caption)));
            buttons[action].visible = true;
            buttons[action].active = usable && (action != 15 || menu.value(20) == 0);
        }
    }

    private int[] effectSettings() {
        if (emptyEffect || path().effects().isEmpty()) return new int[0];
        return switch (menu.value(4)) {
            case 1, 2, 4, 5 -> new int[]{3};
            case 6, 7 -> new int[]{3, 20, 21};
            default -> new int[]{3, 4};
        };
    }

    private Component settingLabel(int action) {
        return switch (action) {
            case 3 -> label(menu.value(4) == 9 ? "canvas_depth" : "canvas_power", menu.value(5));
            case 4 -> label("canvas_duration", menu.value(6));
            case 9 -> label("forks").copy().append(": " + menu.value(12));
            case 10 -> label("cone").copy().append(": " + menu.value(13));
            case 11 -> label("radius").copy().append(": " + menu.value(14));
            case 12 -> Component.literal(menu.value(15) + " s");
            case 13 -> label(menu.value(16) == 1 ? "friend" : "enemy");
            case 14, 15, 16 -> Component.literal("XYZ".charAt(action - 14) + ": " + menu.value(action + 3));
            case 17 -> label(menu.value(20) == 1 ? "plan_surface" : "plan_full");
            case 18 -> Component.literal("V: " + String.format(Locale.ROOT, "%.2f",
                    new FocusProgram.ProjectileSettings(menu.value(21), 0).velocity()));
            case 19 -> label("projectile_" + menu.value(22));
            case 20 -> label("fortune").copy().append(": " + menu.value(23));
            default -> label(menu.value(24) == 1 ? "silk_yes" : "silk_no");
        };
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        fill(g, 0, 0, imageWidth, imageHeight, EDGE);
        fill(g, 1, 1, imageWidth - 1, imageHeight - 1, PANEL);
        fill(g, 1, 1, imageWidth - 1, 20, BOARD);
        g.text(font, title, leftPos + 9, topPos + 7, TEXT, false);
        fill(g, 7, 57, 184, 139, EDGE);
        fill(g, VIEW_X, VIEW_Y, VIEW_X + VIEW_W, VIEW_Y + VIEW_H, BOARD);
        fill(g, 186, 60, 307, 135, BOARD);
        g.text(font, label("canvas_title"), leftPos + 8, topPos + 46, MUTED, false);
        var section = label(kind == 0 ? "medium" : kind == 1 ? "effect" : "modifier");
        g.text(font, font.substrByWidth(section, 44).getString(), leftPos + 190, topPos + 49, MUTED, false);
        drawGraph(g);
        for (var slot : menu.slots) if (slot.x >= 0) {
            fill(g, slot.x - 1, slot.y - 1, slot.x + 17, slot.y + 17, EDGE);
            fill(g, slot.x, slot.y, slot.x + 16, slot.y + 16, BOARD);
        }
        drawCosts(g, mouseX, mouseY);
        if (!hasFocusItem()) {
            g.centeredText(font, label("canvas_issue_1"), leftPos + VIEW_X + VIEW_W / 2, topPos + 93, MUTED);
        } else if (inside(mouseX, mouseY) && !hoverNode(mouseX, mouseY)) {
            g.setTooltipForNextFrame(font.split(label("canvas_help"), 148), mouseX, mouseY);
        }
    }

    private void fill(GuiGraphicsExtractor g, int x, int y, int x2, int y2, int color) {
        g.fill(leftPos + x, topPos + y, leftPos + x2, topPos + y2, color);
    }

    private void drawGraph(GuiGraphicsExtractor g) {
        g.enableScissor(leftPos + VIEW_X, topPos + VIEW_Y, leftPos + VIEW_X + VIEW_W, topPos + VIEW_Y + VIEW_H);
        for (int i = 0; i < nodes.size(); i++) {
            int parent = nodes.get(i).parent();
            if (parent < 0) continue;
            var a = nodeCenter(parent);
            var b = nodeCenter(i);
            int y = (a[1] + b[1]) / 2;
            g.fill(a[0], Math.min(a[1], y), a[0] + 1, Math.max(a[1], y) + 1, EDGE);
            g.fill(Math.min(a[0], b[0]), y, Math.max(a[0], b[0]) + 1, y + 1, EDGE);
            g.fill(b[0], Math.min(y, b[1]), b[0] + 1, Math.max(y, b[1]) + 1, EDGE);
        }
        g.disableScissor();
    }

    private void drawCosts(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (!hasFocusItem()) return;
        var program = menu.program();
        if (emptyEffect) {
            g.text(font, label("canvas_issue_7"), leftPos + 8, topPos + 171, GOLD, false);
            return;
        }
        g.text(font, label("capacity", program.complexity(), menu.value(9)), leftPos + 8, topPos + 166,
                program.complexity() > menu.value(9) ? ERROR : GOLD, false);
        g.text(font, label("canvas_levels", program.levels()), leftPos + 8, topPos + 178, TEXT, false);
        int vis = menu.working() ? menu.value(1) : program.craftingVis(menu.value(9));
        g.text(font, label("vis_cost", vis), leftPos + 70, topPos + 178, TEXT, false);
        g.text(font, label("cast_cost", String.format(Locale.ROOT, "%.1f", program.vis())), leftPos + 8, topPos + 190, MUTED, false);
        if (menu.working() && menu.value(2) > 0) {
            fill(g, 8, 202, 138, 225, BOARD);
            int done = Math.clamp(128 * (menu.value(2) - menu.value(1)) / menu.value(2), 0, 128);
            fill(g, 9, 220, 9 + done, 224, GOLD);
            g.text(font, label("canvas_issue_6"), leftPos + 12, topPos + 207, TEXT, false);
            return;
        }
        int index = 0;
        for (var cost : new TreeMap<>(program.crystals()).entrySet()) {
            int x = leftPos + 8 + index % 8 * 16;
            int y = topPos + 199 + index / 8 * 16;
            int owned = availableCrystals(cost.getKey());
            var item = CrystalContent.essence(cost.getKey(), cost.getValue());
            g.item(item, x, y);
            g.itemDecorations(font, item, x, y);
            if (owned < cost.getValue()) g.fill(x, y + 15, x + 15, y + 16, ERROR);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                g.setTooltipForNextFrame(font, label("crystal_count", item.getHoverName(), owned, cost.getValue()), mouseX, mouseY);
            }
            index++;
        }
    }

    private int availableCrystals(String aspect) {
        int count = 0;
        for (var slot : menu.slots) {
            var stack = slot.getItem();
            if (slot.x >= 0 && stack.is(CrystalContent.ESSENCE.get()) && aspect.equals(CrystalContent.aspect(stack))) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private boolean inside(double x, double y) {
        return x >= leftPos + VIEW_X && x < leftPos + VIEW_X + VIEW_W
                && y >= topPos + VIEW_Y && y < topPos + VIEW_Y + VIEW_H;
    }

    private boolean hoverNode(double x, double y) {
        return graph.stream().anyMatch(button -> button.visible && button.isMouseOver(x, y));
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (inside(event.x(), event.y()) && !hoverNode(event.x(), event.y())) {
            dragging = true;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (name != null && name.isFocused() && event.key() != InputConstants.KEY_ESCAPE && event.key() != InputConstants.KEY_TAB) {
            name.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        panX += (float) dx;
        panY += (float) dy;
        positionNodes();
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (!dragging) return super.mouseReleased(event);
        dragging = false;
        return true;
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!inside(x, y)) return super.mouseScrolled(x, y, horizontal, vertical);
        float old = zoom;
        zoom = Math.clamp(zoom + (float) vertical * .1F, .5F, 1.75F);
        float relativeX = (float) x - leftPos - VIEW_X;
        float relativeY = (float) y - topPos - VIEW_Y;
        panX = relativeX - (relativeX - panX) * zoom / old;
        panY = relativeY - (relativeY - panY) * zoom / old;
        positionNodes();
        return true;
    }

    private static final class Icon extends Button {
        private final String icon;
        private boolean selected;
        private int choice;

        Icon(int x, int y, int size, String icon, OnPress press) {
            super(x, y, size, size, switch (icon) {
                case "impact" -> label("canvas_impact");
                case "socket" -> label("canvas_issue_7");
                default -> Component.translatable("focus.thaumcraft." + icon);
            }, press, DEFAULT_NARRATION);
            this.icon = icon;
            setTooltip(Tooltip.create(getMessage()));
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
            int rim = selected ? GOLD : isHovered ? MUTED : EDGE;
            g.fill(getX(), getY(), getX() + width, getY() + height, rim);
            g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, active ? BOARD : PANEL);
            if (icon.equals("socket")) {
                g.centeredText(net.minecraft.client.Minecraft.getInstance().font, Component.literal("+"),
                        getX() + width / 2, getY() + (height - 8) / 2, GOLD);
            } else {
                String sprite = icon.equals("none") || icon.equals("impact") ? "root" : icon;
                g.blit(RenderPipelines.GUI_TEXTURED, Identifier.parse("thaumcraft:textures/foci/" + sprite + ".png"),
                        getX() + 2, getY() + 2, 0, 0, width - 4, height - 4, 32, 32, 32, 32);
            }
        }
    }
}
