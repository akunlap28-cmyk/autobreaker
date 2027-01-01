package id.autobreaker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class SettingsScreen extends Screen {
    private static final int ROWS = 5;

    private final String lookedAt;
    private final List<ButtonWidget> rows = new ArrayList<>();
    private List<String> results = List.of();
    private String query = "";
    private int page;

    public SettingsScreen(String lookedAt) {
        super(Text.translatable("autobreaker.settings"));
        this.lookedAt = lookedAt;
    }

    @Override
    protected void init() {
        ModConfig c = AutoBreakerMod.config;
        int left = width / 2 - 155;
        int right = width / 2 + 5;

        button(left, 22, 150, "Filter: " + c.filter, () -> {
            c.filter = c.filter == ModConfig.Filter.WHITELIST ? ModConfig.Filter.BLACKLIST : ModConfig.Filter.WHITELIST;
            page = 0;
        });
        button(right, 22, 150, "Mode: " + c.aim, () ->
                c.aim = c.aim == ModConfig.Aim.CROSSHAIR ? ModConfig.Aim.AREA : ModConfig.Aim.CROSSHAIR);

        button(left, 44, 20, "-", () -> c.range -= 0.5);
        button(left + 130, 44, 20, "+", () -> c.range += 0.5);
        button(right, 44, 20, "-", () -> c.intervalTicks -= 1);
        button(right + 130, 44, 20, "+", () -> c.intervalTicks += 1);

        TextFieldWidget search = new TextFieldWidget(textRenderer, left, 66, 310, 18, Text.translatable("autobreaker.search"));
        search.setMaxLength(100);
        search.setText(query);
        search.setChangedListener(text -> {
            query = text;
            page = 0;
            refresh();
        });
        addDrawableChild(search);

        rows.clear();
        for (int i = 0; i < ROWS; i++) {
            int index = i;
            rows.add(addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
                int n = page * ROWS + index;
                if (n < results.size()) {
                    c.toggle(results.get(n));
                    AutoBreakerMod.save();
                    refresh();
                }
            }).dimensions(left, 98 + i * 21, 310, 20).build()));
        }

        int bottom = 98 + ROWS * 21 + 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> { page--; refresh(); })
                .dimensions(left, bottom, 30, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> { page++; refresh(); })
                .dimensions(left + 34, bottom, 30, 20).build());
        ButtonWidget add = addDrawableChild(ButtonWidget.builder(Text.translatable("autobreaker.pick"), b -> {
            c.toggle(lookedAt);
            AutoBreakerMod.save();
            refresh();
        }).dimensions(left + 68, bottom, 150, 20).build());
        add.active = lookedAt != null;
        button(left + 222, bottom, 88, "HUD: " + (c.hud ? "ON" : "OFF"), () -> c.hud = !c.hud);
        refresh();
    }

    /** Tombol yang mengubah config lalu menyimpan dan menggambar ulang. */
    private void button(int x, int y, int w, String label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
            action.run();
            AutoBreakerMod.config.sanitize();
            AutoBreakerMod.save();
            clearAndInit();
        }).dimensions(x, y, w, 20).build());
    }

    /** Kosong = isi daftar aktif; terisi = cari di semua block (termasuk block mod). */
    private void refresh() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            results = new ArrayList<>(AutoBreakerMod.config.activeList());
        } else {
            results = Registries.BLOCK.getIds().stream().map(Identifier::toString)
                    .filter(id -> id.contains(q)).sorted().toList();
        }
        page = Math.max(0, Math.min(page, Math.max(0, (results.size() - 1) / ROWS)));
        for (int i = 0; i < rows.size(); i++) {
            int n = page * ROWS + i;
            ButtonWidget row = rows.get(i);
            row.visible = n < results.size();
            if (row.visible) {
                String id = results.get(n);
                boolean listed = AutoBreakerMod.config.activeList().contains(id);
                row.setMessage(Text.literal((listed ? "[x] " : "[ ] ") + id));
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        ModConfig c = AutoBreakerMod.config;
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("autobreaker.range", String.format(Locale.ROOT, "%.1f", c.range)), width / 2 - 80, 50, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("autobreaker.interval", c.intervalTicks), width / 2 + 80, 50, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("autobreaker.hint", c.filter.toString()), width / 2, 87, 0xFFAAAAAA);
    }

    @Override
    public void close() {
        AutoBreakerMod.save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
