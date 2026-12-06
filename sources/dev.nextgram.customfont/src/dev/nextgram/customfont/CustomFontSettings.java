package dev.nextgram.customfont;

import java.util.concurrent.CompletionException;

import dev.nextgram.plugin.v1.Media;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.capabilities.MediaKind;
import dev.nextgram.plugin.v1.capabilities.PickFileRequest;
import dev.nextgram.plugin.v1.host.FontHost;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class CustomFontSettings extends AbstractSettingsScreen {

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        PluginContext plugin = context.plugin();
        String current = CustomFontPlugin.hasStoredFont(plugin)
                ? CustomFontPlugin.storedName(plugin)
                : "";
        return SettingsSpec.builder()
                .section("font", Strings.sectionFont())
                .infoRow(Strings.current() + ": "
                        + (current.isEmpty() ? Strings.systemFont() : current))
                .buttonRow("choose_font", Strings.chooseFont(), CustomFontSettings::chooseFont)
                .buttonRow("reset_font", Strings.resetFont(), CustomFontSettings::resetFont)
                .infoRow(Strings.hint())
                .build();
    }

    private static void chooseFont(SettingsContext settings) {
        PluginContext plugin = settings.plugin();
        if (!plugin.permissions().isGranted(Permissions.UI_RESOURCES)
                || !plugin.permissions().isGranted(Permissions.MEDIA_READ)) {
            settings.ui().showBulletin(Strings.permissionRequired());
            return;
        }
        Media media = plugin.media();
        FontHost font = plugin.require(FontHost.class);
        media.pickFile(PickFileRequest.builder()
                        .kind(MediaKind.DOCUMENT)
                        .maxBytes(FontHost.MAX_FONT_BYTES)
                        .mimeTypes(new String[]{
                                "font/*",
                                "application/x-font-ttf",
                                "application/x-font-opentype",
                                "application/vnd.ms-opentype",
                                "application/octet-stream"
                        })
                        .build())
                .thenCompose(picked -> font.applyFromUri(picked.contentUri())
                        .thenRun(() -> {
                            saveName(plugin, picked.displayName());
                            CustomFontPlugin.refreshEntry(plugin);
                        }))
                .whenComplete((ignored, error) -> report(settings, error));
    }

    private static void resetFont(SettingsContext settings) {
        PluginContext plugin = settings.plugin();
        if (!plugin.permissions().isGranted(Permissions.UI_RESOURCES)) {
            settings.ui().showBulletin(Strings.permissionRequired());
            return;
        }
        PluginPreferences preferences = plugin.storage().global();
        preferences.remove(CustomFontPlugin.KEY_FONT_NAME);
        preferences.apply();
        plugin.require(FontHost.class).clear();
        CustomFontPlugin.refreshEntry(plugin);
        settings.ui().showBulletin(Strings.fontReset());
    }

    private static void saveName(PluginContext plugin, String name) {
        PluginPreferences preferences = plugin.storage().global();
        String stored = name != null && !name.isBlank() ? name : Strings.unnamedFont();
        preferences.put(CustomFontPlugin.KEY_FONT_NAME, stored);
        preferences.apply();
    }

    private static void report(SettingsContext settings, Throwable error) {
        if (error == null) {
            settings.ui().showBulletin(Strings.fontApplied());
            return;
        }
        String message = errorMessage(error);
        if (message != null && message.contains("E_CANCELLED")) {
            settings.ui().showBulletin(Strings.fontCancelled());
            return;
        }
        if (message != null
                && (message.contains("E_INVALID_ARGUMENT") || message.contains("Unsupported font"))) {
            settings.ui().showBulletin(Strings.unsupportedFont());
            return;
        }
        settings.plugin().logger().warn("font apply failed: " + message);
        settings.ui().showBulletin(Strings.fontFailed());
    }

    private static String errorMessage(Throwable error) {
        Throwable current = error;
        if (current instanceof CompletionException && current.getCause() != null) {
            current = current.getCause();
        }
        return current != null ? current.getMessage() : null;
    }
}
