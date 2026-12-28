package dev.secondly.plugin;

import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.HostIcons;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

/** Settings screen: two independent switches with host vector icons. */
final class SecondlySettingsScreen extends AbstractSettingsScreen {
    private final SecondlyPlugin plugin;

    SecondlySettingsScreen(SecondlyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public CharSequence title() {
        return "Secondly";
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        PluginPreferences preferences = context.preferences();
        plugin.refreshSettings(preferences);
        return SettingsSpec.builder()
                .section("time", "Время")
                .switchRow(
                        SettingsState.KEY_MESSAGE_SECONDS,
                        "Секунды во времени сообщений",
                        "Показывать секунды: 13:47:29 вместо 13:47",
                        SettingsState.DEFAULT_MESSAGE_SECONDS,
                        IconRef.host(HostIcons.MSG_INFO)
                )
                .switchRow(
                        SettingsState.KEY_ONLINE_SECONDS,
                        "Секунды времени в сети",
                        "Показывать секунды в статусе «был(а) в сети»",
                        SettingsState.DEFAULT_ONLINE_SECONDS,
                        IconRef.host(HostIcons.MSG_STATS)
                )
                .infoRow("Изменения применяются сразу, перезапуск не нужен.")
                .build();
    }

    @Override
    public void onChanged(String key) {
        plugin.refreshSettings(null);
    }
}
