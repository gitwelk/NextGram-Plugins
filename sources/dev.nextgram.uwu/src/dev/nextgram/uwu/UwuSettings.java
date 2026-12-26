package dev.nextgram.uwu;

import java.util.Collections;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class UwuSettings extends AbstractSettingsScreen {

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        int level = UwuPlugin.clamp(
                context.preferences().getInt(UwuPlugin.KEY_LEVEL, UwuPlugin.DEFAULT_LEVEL));
        SettingsSpec.Builder builder = SettingsSpec.builder()
                .section("cute", Strings.section())
                .sliderRow(
                        UwuPlugin.KEY_LEVEL,
                        Strings.levelTitle(),
                        UwuPlugin.MIN_LEVEL,
                        level,
                        UwuPlugin.MAX_LEVEL)
                .infoRow(Strings.currentLevel(level))
                .infoRow(Strings.tierHint(level));

        if (!context.plugin().permissions().isGranted(Permissions.MESSAGES_SEND)) {
            builder.infoRow(Strings.permissionHint());
        }

        builder.buttonRow("preview", Strings.previewButton(), settings -> {
            int current = UwuPlugin.clamp(settings.preferences().getInt(
                    UwuPlugin.KEY_LEVEL, UwuPlugin.DEFAULT_LEVEL));
            CuteTransformer.Result preview = CuteTransformer.transform(
                    Strings.previewSample(), Collections.emptyList(), current);
            settings.ui().showBulletin(
                    preview != null ? preview.text() : Strings.previewSample());
        });
        builder.buttonRow("reset", Strings.resetButton(), settings -> {
            settings.preferences().put(UwuPlugin.KEY_LEVEL, UwuPlugin.DEFAULT_LEVEL);
            settings.preferences().apply();
            settings.ui().showBulletin(Strings.resetDone());
        });
        builder.section("about", Strings.aboutSection())
                .infoRow(Strings.howItWorks());
        return builder.build();
    }
}
