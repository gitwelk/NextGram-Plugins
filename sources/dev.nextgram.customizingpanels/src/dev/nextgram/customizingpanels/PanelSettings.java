package dev.nextgram.customizingpanels;

import static dev.nextgram.customizingpanels.CustomizingPanelsPlugin.text;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.host.MainNavigationStyle;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

final class PanelSettings extends AbstractSettingsScreen {

    private SettingsContext context;

    @Override
    public CharSequence title() {
        return CustomizingPanelsPlugin.TITLE;
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        this.context = context;
        SettingsSpec.Builder spec = SettingsSpec.builder()
                .section("navigation", text("Bottom bar", "Нижняя панель"));
        try {
            CustomizingPanelsPlugin.appearance(context.plugin());
        } catch (PermissionDeniedException denied) {
            return spec.infoRow(text("Grant Appearance permission to customize the bar.",
                    "Разрешите плагину менять оформление, чтобы настроить панель.")).build();
        } catch (LinkageError unsupported) {
            return spec.infoRow(text("Update NextGram to a build with panel style support.",
                    "Обновите NextGram до сборки с поддержкой стилей панели.")).build();
        }

        boolean docked = context.preferences().getBoolean(CustomizingPanelsPlugin.DOCKED, false);
        spec.selectorRow(CustomizingPanelsPlugin.STYLE, text("Style", "Стиль"),
                        CustomizingPanelsPlugin.GLASS, CustomizingPanelsPlugin.GLASS, CustomizingPanelsPlugin.MATERIAL)
                .switchRow(CustomizingPanelsPlugin.DOCKED, text("Dock to bottom", "Закрепить у нижнего края"), false)
                .numberRow(CustomizingPanelsPlugin.WIDTH, text("Width (dp)", "Ширина (dp)"), MainNavigationStyle.WIDTH_AUTO)
                .infoRow(text("0 for automatic width, −1 for full width, or 200–4096 dp.",
                        "0 — автоширина, −1 — на всю ширину, 200–4096 dp — заданная ширина."))
                .numberRow(CustomizingPanelsPlugin.HEIGHT, text("Height (48–120 dp)", "Высота (48–120 dp)"),
                        MainNavigationStyle.DEFAULT_HEIGHT_DP);
        if (!docked) {
            spec.numberRow(CustomizingPanelsPlugin.MARGIN, text("Floating margin (0–24 dp)", "Отступ плавающей панели (0–24 dp)"),
                    MainNavigationStyle.DEFAULT_FLOATING_MARGIN_DP);
        }
        return spec.switchRow(CustomizingPanelsPlugin.DRAG, text("Drag the active tab indicator", "Перетаскивать индикатор вкладки"), false)
                .infoRow(text("Hold the active tab and slide to another tab to open it.",
                        "Удерживайте любую активную вкладку и перетащите индикатор на другую, чтобы открыть её."))
                .buttonRow("reset", text("Reset panel", "Сбросить настройки панели"), PanelSettings::reset)
                .build();
    }

    @Override
    public void onChanged(String key) {
        CustomizingPanelsPlugin.apply(context.plugin());
    }

    private static void reset(SettingsContext context) {
        PluginPreferences prefs = context.preferences();
        prefs.remove(CustomizingPanelsPlugin.STYLE);
        prefs.remove(CustomizingPanelsPlugin.DOCKED);
        prefs.remove(CustomizingPanelsPlugin.WIDTH);
        prefs.remove(CustomizingPanelsPlugin.HEIGHT);
        prefs.remove(CustomizingPanelsPlugin.MARGIN);
        prefs.remove(CustomizingPanelsPlugin.DRAG);
        prefs.apply();
        CustomizingPanelsPlugin.appearance(context.plugin()).resetMainNavigation();
    }
}
