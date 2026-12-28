package dev.nextgram.sesame;

import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class SesameSettings extends AbstractSettingsScreen {

    private SettingsContext context;

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        this.context = context;
        return SettingsSpec.builder()
                .section("unlock", Strings.unlockSection())
                .switchRow(
                        SesamePlugin.UNLOCK_ENABLED,
                        Strings.unlockRow(),
                        Strings.unlockHint(),
                        SesamePlugin.DEFAULT_UNLOCK_ENABLED,
                        IconRef.host("msg_permissions"))
                .section("actions", Strings.actionsSection())
                .switchRow(
                        SesamePlugin.SAVE_ENABLED,
                        Strings.saveRow(),
                        Strings.saveHint(),
                        true,
                        IconRef.host("msg_gallery"))
                .switchRow(
                        SesamePlugin.COPY_ENABLED,
                        Strings.copyRow(),
                        Strings.copyHint(),
                        true,
                        IconRef.host("msg_forward"))
                .section("sending", Strings.sendingSection())
                .switchRow(
                        SesamePlugin.SILENT,
                        Strings.silentRow(),
                        Strings.silentHint(),
                        false,
                        IconRef.host("msg_info"))
                .section("about", Strings.aboutSection())
                .infoRow(Strings.about())
                .infoRow(Strings.limits())
                .buttonRow(
                        "reset",
                        Strings.reset(),
                        this::reset,
                        IconRef.host("msg_delete"))
                .build();
    }

    @Override
    public void onChanged(String key) {
        if (context != null) {
            SesamePlugin.apply(context.plugin());
        }
    }

    private void reset(SettingsContext context) {
        context.preferences().clear();
        context.preferences().apply();
        SesamePlugin.apply(context.plugin());
        context.ui().showBulletin(Strings.resetDone());
    }
}
