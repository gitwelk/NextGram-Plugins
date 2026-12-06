package dev.nextgram.customizingpanels;

import java.util.Locale;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.MainNavigationStyle;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class CustomizingPanelsPlugin extends AbstractNextGramPlugin {

    static final String TITLE = "Customizing Panels";
    static final String MATERIAL = "Material Design 3";
    static final String GLASS = "Liquid Glass";
    static final String STYLE = "style";
    static final String DOCKED = "docked";
    static final String WIDTH = "width";
    static final String HEIGHT = "height";
    static final String MARGIN = "floating_margin";
    static final String DRAG = "drag_selection";

    private PluginContext context;

    @Override
    public void onLoad(PluginContext context) {
        this.context = context;
        context.contributions().addSettingsEntry(SettingsEntry.builder("bottom-bar")
                .title(LocalizedText.of(TITLE))
                .subtitle(LocalizedText.of(text("Bottom navigation bar", "Нижняя панель навигации")))
                .icon(IconRef.asset("assets/icon.png"))
                .screen(PanelSettings::new)
                .build());
    }

    @Override
    public void onStart() {
        apply(context);
    }

    @Override
    public void onUnload() {
        context = null;
    }

    static AppearanceHost appearance(PluginContext context) {
        AppearanceHost appearance = context.require(AppearanceHost.class);
        appearance.mainNavigation().visualStyle();
        return appearance;
    }

    static void apply(PluginContext context) {
        AppearanceHost host;
        try {
            host = appearance(context);
        } catch (PermissionDeniedException | LinkageError unavailable) {
            return;
        }

        PluginPreferences prefs = context.storage().global();
        int width = prefs.getInt(WIDTH, MainNavigationStyle.WIDTH_AUTO);
        if (width != MainNavigationStyle.WIDTH_AUTO && width != MainNavigationStyle.WIDTH_FULL) {
            width = boundedValue(prefs, WIDTH, width, 200, 4096);
        }
        int height = boundedValue(prefs, HEIGHT, MainNavigationStyle.DEFAULT_HEIGHT_DP, 48, 120);
        int margin = boundedValue(prefs, MARGIN, MainNavigationStyle.DEFAULT_FLOATING_MARGIN_DP,
                0, MainNavigationStyle.MAX_FLOATING_MARGIN_DP);

        host.setMainNavigation(new MainNavigationStyle(
                width, height,
                prefs.getBoolean(DOCKED, false) ? MainNavigationStyle.Placement.DOCKED : MainNavigationStyle.Placement.FLOATING,
                prefs.getBoolean(DRAG, false),
                MATERIAL.equals(prefs.getString(STYLE, GLASS))
                        ? MainNavigationStyle.VisualStyle.MATERIAL_3 : MainNavigationStyle.VisualStyle.LIQUID_GLASS,
                margin));
    }

    private static int boundedValue(PluginPreferences prefs, String key, int fallback, int min, int max) {
        int value = prefs.getInt(key, fallback);
        int bounded = Math.max(min, Math.min(max, value));
        if (bounded != value) {
            prefs.put(key, bounded);
        }
        return bounded;
    }

    static String text(String english, String russian) {
        return "ru".equals(Locale.getDefault().getLanguage()) ? russian : english;
    }
}
