package npcdeath;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.math.BigDecimal;

public class DeathScreen extends AbstractContainerScreen<DeathMenu> {
    private EditBox power;
    private EditBox delay;
    private EditBox count;
    private EditBox effect;
    private EditBox message;
    private EditBox command;
    private final EditBox[] stats = new EditBox[4];
    private static final String[] STAT_KEYS = {"dealt", "taken", "speed", "size"};
    private static final String[] STAT_NAMES = {"Урон x", "Получает x", "Скорость x", "Размер x"};
    private boolean blocks;
    private boolean lightning;
    private boolean fire;

    public DeathScreen(DeathMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 320;
        imageHeight = 222;
        inventoryLabelY = 130;
        CompoundTag data = menu.config.data();
        blocks = data.getBoolean("blocks");
        lightning = data.getBoolean("lightning");
        fire = data.getBoolean("fire");
    }

    @EventBusSubscriber(modid = "npcdeath", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent
        public static void screens(RegisterMenuScreensEvent event) {
            event.register(NpcDeath.MENU.get(), DeathScreen::new);
        }
    }

    @Override
    protected void init() {
        CompoundTag data = menu.config.data();
        String p = power == null ? text(data.getDouble("power")) : power.getValue();
        String d = delay == null ? text(data.getDouble("delay")) : delay.getValue();
        String c = count == null ? String.valueOf(Math.max(1, data.getInt("count"))) : count.getValue();
        String e = effect == null ? data.getString("effect") : effect.getValue();
        String m = message == null ? data.getString("message") : message.getValue();
        String k = command == null ? data.getString("command") : command.getValue();
        super.init();
        power = field(18, p, "\\d*([.,]\\d*)?");
        delay = field(40, d, "\\d*([.,]\\d*)?");
        count = field(62, c, "\\d{0,2}");
        effect = text(72, e);
        message = text(104, m);
        command = text(136, k);
        for (int i = 0; i < 4; i++) {
            String old = stats[i] != null ? stats[i].getValue()
                    : data.contains(STAT_KEYS[i]) ? text(data.getDouble(STAT_KEYS[i])) : "1";
            EditBox box = text(i < 2 ? 170 : 202, old);
            box.setX(leftPos + 178 + (i % 2) * 70);
            box.setWidth(66);
            box.setMaxLength(12);
            box.setFilter(s -> s.matches("\\d*([.,]\\d*)?"));
            stats[i] = box;
        }
        addRenderableWidget(Button.builder(label("Блоки", blocks), b -> {
            blocks = !blocks;
            b.setMessage(label("Блоки", blocks));
        }).bounds(leftPos + 6, topPos + 108, 80, 20).build());
        addRenderableWidget(Button.builder(label("Молния", lightning), b -> {
            lightning = !lightning;
            b.setMessage(label("Молния", lightning));
        }).bounds(leftPos + 178, topPos + 18, 136, 20).build());
        addRenderableWidget(Button.builder(label("Огонь", fire), b -> {
            fire = !fire;
            b.setMessage(label("Огонь", fire));
        }).bounds(leftPos + 178, topPos + 40, 136, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Модель"), b -> {
            save();
            int id = menu.config.id();
            CompoundTag model = data.getCompound("model").copy();
            onClose();
            minecraft.setScreen(new ModelScreen(id, model));
        }).bounds(leftPos + 254, topPos + 2, 60, 14).build());
        addRenderableWidget(Button.builder(Component.literal("Сохранить"), b -> {
            save();
            onClose();
        }).bounds(leftPos + 90, topPos + 108, 80, 20).build());
    }

    private void save() {
        CompoundTag out = new CompoundTag();
        out.putDouble("power", number(power));
        out.putDouble("delay", number(delay));
        out.putInt("count", (int) number(count));
        out.putBoolean("blocks", blocks);
        out.putBoolean("lightning", lightning);
        out.putBoolean("fire", fire);
        out.putString("effect", effect.getValue());
        out.putString("message", message.getValue());
        out.putString("command", command.getValue());
        for (int i = 0; i < 4; i++) {
            // пустое поле = без изменений
            out.putDouble(STAT_KEYS[i], stats[i].getValue().isEmpty() ? 1 : number(stats[i]));
        }
        PacketDistributor.sendToServer(new NpcDeath.Config(menu.config.id(), out));
    }

    private EditBox text(int y, String value) {
        EditBox box = new EditBox(font, leftPos + 178, topPos + y, 136, 18, Component.empty());
        box.setMaxLength(256);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private EditBox field(int y, String value, String pattern) {
        EditBox box = new EditBox(font, leftPos + 90, topPos + y, 78, 18, Component.empty());
        box.setMaxLength(12);
        box.setFilter(s -> s.matches(pattern));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "да" : "нет"));
    }

    private static String text(double v) {
        return BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
    }

    private static double number(EditBox box) {
        try {
            return Double.parseDouble(box.getValue().replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // чтобы клавиша инвентаря не закрывала окно во время ввода
    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key != 256 && getFocused() instanceof EditBox box && box.canConsumeInput()) {
            box.keyPressed(key, scan, mods);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        menu.slots.forEach(s -> g.fill(leftPos + s.x - 1, topPos + s.y - 1,
                leftPos + s.x + 17, topPos + s.y + 17, 0xFF8B8B8B));
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 6, 0x404040, false);
        g.drawString(font, "Сила взрыва", 8, 23, 0x404040, false);
        g.drawString(font, "Задержка, с", 8, 45, 0x404040, false);
        g.drawString(font, "Сколько NPC", 8, 67, 0x404040, false);
        g.drawString(font, "Кристалл", 8, 90, 0x404040, false);
        g.drawString(font, "Эффект убийце (ID)", 178, 63, 0x404040, false);
        g.drawString(font, "Сообщение в чат", 178, 95, 0x404040, false);
        g.drawString(font, "Команда", 178, 127, 0x404040, false);
        for (int i = 0; i < 4; i++) {
            g.drawString(font, STAT_NAMES[i], 178 + (i % 2) * 70, i < 2 ? 160 : 192, 0x404040, false);
        }
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x404040, false);
    }
}
