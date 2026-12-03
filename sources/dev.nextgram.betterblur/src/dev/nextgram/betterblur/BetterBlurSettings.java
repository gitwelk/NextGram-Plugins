package dev.nextgram.betterblur;

import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class BetterBlurSettings extends AbstractSettingsScreen {

    private SettingsContext context;

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        this.context = context;
        int strength = context.preferences().getInt(
                BetterBlurPlugin.KEY_STRENGTH, BetterBlurPlugin.DEFAULT_STRENGTH);
        return SettingsSpec.builder()
                .section("blur", Strings.section())
                .sliderRow(
                        BetterBlurPlugin.KEY_STRENGTH,
                        Strings.strength(),
                        AppearanceHost.MIN_BLUR_STRENGTH,
                        strength,
                        AppearanceHost.MAX_BLUR_STRENGTH)
                .infoRow(Strings.hint())
                .buttonRow("reset", Strings.reset(), BetterBlurSettings::reset)
                .build();
    }

    @Override
    public void onChanged(String key) {
        if (context != null && BetterBlurPlugin.KEY_STRENGTH.equals(key)) {
            apply(context);
        }
    }

    private static void apply(SettingsContext settings) {
        int strength = settings.preferences().getInt(
                BetterBlurPlugin.KEY_STRENGTH, BetterBlurPlugin.DEFAULT_STRENGTH);
        settings.plugin().require(AppearanceHost.class).setBlurStrength(strength);
    }

    private static void reset(SettingsContext settings) {
        settings.preferences().put(BetterBlurPlugin.KEY_STRENGTH, BetterBlurPlugin.DEFAULT_STRENGTH);
        settings.preferences().apply();
        apply(settings);
        settings.ui().showBulletin(Strings.applied(BetterBlurPlugin.DEFAULT_STRENGTH));
    }
}
