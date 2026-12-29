package local.expressivenav;

import dev.nextgram.plugin.v1.*;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.MainNavigationStyle;
import dev.nextgram.plugin.v1.ui.*;
import java.util.Locale;
import dev.nextgram.plugin.v1.android.*;

public final class ExpressiveNav extends AbstractNextGramPlugin {
    private PluginContext plugin;
    private Registration replacement, header;

    static String label(String ru, String en) {
        return "ru".equals(Locale.getDefault().getLanguage()) ? ru : en;
    }

    @Override public void onLoad(PluginContext context) {
        plugin = context;
        try {
            replacement = context.require(AndroidHost.class).screens()
                    .replace(ScreenKey.MAIN_NAVIGATION, NavScreen::new);
        } catch (PermissionDeniedException denied) {
            // Keep the native Material bar until screen replacement is granted.
        }
        try {
            header = context.require(AndroidHost.class).screens()
                    .addSlot(SlotKey.CHAT_LIST_HEADER, new ReadHeader());
        } catch (PermissionDeniedException denied) {
            // Navigation and preview remain available independently.
        }
        context.contributions().addSettingsEntry(SettingsEntry.builder("expressive-nav")
                .title(LocalizedText.of("Material Tools"))
                .subtitle(LocalizedText.of(label("Нижняя панель Material 3", "Material 3 bottom bar")))
                .icon(IconRef.asset("assets/icon.png"))
                .screen(Options::new).build());
    }

    @Override public void onStart() { apply(plugin); }
    @Override public void onUnload() {
        if (header != null) header.close();
        header = null;
        if (replacement != null) replacement.close();
        replacement = null;
        plugin = null;
    }

    static MainNavigationStyle style(boolean floating, boolean tall, boolean drag) {
        return new MainNavigationStyle(
                floating ? MainNavigationStyle.WIDTH_AUTO : MainNavigationStyle.WIDTH_FULL,
                tall ? 80 : 64,
                floating ? MainNavigationStyle.Placement.FLOATING : MainNavigationStyle.Placement.DOCKED,
                drag, MainNavigationStyle.VisualStyle.MATERIAL_3, floating ? 12 : 0);
    }

    private static AppearanceHost host(PluginContext context) {
        AppearanceHost appearance = context.require(AppearanceHost.class);
        appearance.mainNavigation().visualStyle();
        return appearance;
    }

    private static void apply(PluginContext context) {
        try {
            AppearanceHost appearance = host(context);
            PluginPreferences prefs = context.storage().global();
            appearance.setMainNavigation(style(prefs.getBoolean("floating", false),
                    prefs.getBoolean("tall", false), prefs.getBoolean("drag", true)));
        } catch (PermissionDeniedException | LinkageError unavailable) {
            // Options explains how to enable the appearance API.
        }
    }

    private static final class Options extends AbstractSettingsScreen {
        private SettingsContext settings;
        @Override public CharSequence title() { return "Material Tools"; }

        @Override public SettingsSpec build(SettingsContext context) {
            settings = context;
            SettingsSpec.Builder rows = SettingsSpec.builder()
                    .section("bar", label("Нижняя панель", "Bottom bar"));
            try {
                host(context.plugin());
            } catch (PermissionDeniedException denied) {
                return rows.infoRow(label("Разрешите изменение оформления и перезапустите NextGram.",
                        "Grant Appearance permission and restart NextGram.")).build();
            } catch (LinkageError old) {
                return rows.infoRow(label("Обновите NextGram для поддержки Material 3.",
                        "Update NextGram for Material 3 support.")).build();
            }
            Preview.attach(rows, context);
            return rows.section("tools", label("Чаты", "Chats"))
                    .switchRow("readAll", label("Галочка «Прочитать всё»", "Mark all as read"),
                            label("Вверху списка чатов. Требуются доступ к внутреннему API, списку чатов и действиям Telegram.",
                            "Above the chat list. Requires internal access, chat list and Telegram actions."), false)
                    .section("appearance", label("Панель Material", "Material bar"))
                    .switchRow("floating", label("Плавающая панель", "Floating bar"), false)
                    .switchRow("tall", label("Высота 80 dp вместо 64 dp", "Use 80 dp height instead of 64 dp"), false)
                    .switchRow("drag", label("Перетаскивание индикатора", "Drag indicator"), true)
                    .switchRow("news", label("Новости в конце", "News last"), false)
                    .switchRow("calls", label("В клиенте включены звонки", "Calls enabled in client"), false)
                    .infoRow(label("Включите «Новости», если эта вкладка доступна в NextGram. При этом звонки скрыты. Настройки доступны всегда.",
                            "Enable News if available in NextGram. News hides Calls. Settings is always available."))
                    .infoRow(label("Зажмите активную вкладку и сдвиньте палец к нужной вкладке.",
                            "Hold the active tab and slide to another tab.")).build();
        }

        @Override public void onChanged(String key) {
            if ("readAll".equals(key)) {
                ReadHeader.refresh(ReadHeader.enabled(settings.plugin()));
                return;
            }
            if (!"news".equals(key) && !"calls".equals(key)) apply(settings.plugin());
            NavScreen.refresh();
        }
    }
}
