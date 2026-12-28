package dev.nextgram.messagevault;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.MediaPlayer;
import android.media.ThumbnailUtils;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.PluginScreen;
import dev.nextgram.plugin.v1.android.ScreenContext;
import dev.nextgram.plugin.v1.android.ScreenInsets;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.host.GhostStats;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.snapshots.MessageKind;

public final class VaultArchiveScreen implements PluginScreen {

    private static final int PAGE_SIZE = 100;
    private static final int TYPE_DAY_HEADER = 0;
    private static final int TYPE_MESSAGE = 1;
    private static final long SEARCH_DEBOUNCE_MS = 250L;
    private static final int MAX_PREVIEW_PX = 1600;
    private static final int THUMB_TARGET_DP = 140;

    private enum Filter {
        ALL,
        TEXT,
        MEDIA,
        VOICE,
        FILES,
        STICKERS;

        String label() {
            switch (this) {
                case TEXT:
                    return VaultFormat.text("Text", "Текст");
                case MEDIA:
                    return VaultFormat.text("Media", "Медиа");
                case VOICE:
                    return VaultFormat.text("Voice", "Голосовые");
                case FILES:
                    return VaultFormat.text("Files", "Файлы");
                case STICKERS:
                    return VaultFormat.text("Stickers", "Стикеры");
                default:
                    return VaultFormat.text("All", "Все");
            }
        }

        boolean matches(GhostMessage message) {
            switch (this) {
                case TEXT:
                    return !message.hasMedia()
                            && message.kind() != MessageKind.STICKER
                            && message.kind() != MessageKind.VOICE
                            && message.kind() != MessageKind.PHOTO
                            && message.kind() != MessageKind.VIDEO
                            && message.kind() != MessageKind.GIF;
                case MEDIA:
                    return message.kind() == MessageKind.PHOTO
                            || message.kind() == MessageKind.VIDEO
                            || message.kind() == MessageKind.GIF
                            || VaultFormat.isRoundVideo(message)
                            || VaultFormat.isVideo(message);
                case VOICE:
                    return message.kind() == MessageKind.VOICE || VaultFormat.isAudio(message);
                case FILES:
                    return message.kind() == MessageKind.FILE
                            && !VaultFormat.isAudio(message)
                            && !VaultFormat.isVideo(message)
                            && !VaultFormat.isImage(message);
                case STICKERS:
                    return message.kind() == MessageKind.STICKER;
                default:
                    return true;
            }
        }
    }

    private static final class ListItem {
        final int type;
        final String dayLabel;
        final GhostMessage message;
        final boolean showDivider;

        static ListItem header(String label) {
            return new ListItem(TYPE_DAY_HEADER, label, null, false);
        }

        static ListItem message(GhostMessage message, boolean showDivider) {
            return new ListItem(TYPE_MESSAGE, null, message, showDivider);
        }

        private ListItem(int type, String dayLabel, GhostMessage message, boolean showDivider) {
            this.type = type;
            this.dayLabel = dayLabel;
            this.message = message;
            this.showDivider = showDivider;
        }
    }

    private static final class TabHolder {
        LinearLayout container;
        TextView label;
        View indicator;
    }

    private static final class ThemeColors {
        int windowBg;
        int sectionBg;
        int barBg;
        int barText;
        int dialogBg;
        int textPrimary;
        int textSecondary;
        int accent;
        int accentSoft;
        int divider;
        int danger;
        int ripple;
        boolean dark;
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<GhostMessage> loadedMessages = new ArrayList<>();
    private final List<ListItem> displayItems = new ArrayList<>();
    private final Map<Long, String> dialogCache = new HashMap<>();
    private final Map<Filter, TabHolder> tabViews = new HashMap<>();

    private LruCache<String, Bitmap> thumbCache;
    private ExecutorService executor;
    private ScreenContext context;
    private PluginContext plugin;
    private DeletedMessagesHost host;
    private ThemeColors colors = new ThemeColors();

    private LinearLayout root;
    private LinearLayout topBar;
    private LinearLayout titleRow;
    private LinearLayout searchRow;
    private TextView titleView;
    private TextView subtitleView;
    private EditText searchInput;
    private ImageView searchToggle;
    private ImageView clearAllButton;
    private ImageView backButton;
    private ImageView searchBackButton;
    private ImageView searchClearButton;
    private View topDivider;
    private HorizontalScrollView tabsScroll;
    private LinearLayout tabsRow;
    private LinearLayout chatFilterBar;
    private TextView chatFilterLabel;
    private ImageView chatFilterClose;
    private FrameLayout contentFrame;
    private ListView listView;
    private ProgressBar loadingView;
    private LinearLayout emptyView;
    private ImageView emptyIcon;
    private TextView emptyTitle;
    private TextView emptySubtitle;
    private TextView emptyResetButton;
    private FrameLayout footerContainer;
    private ProgressBar footerProgress;
    private ArchiveAdapter adapter;

    private int account = -1;
    private Filter activeFilter = Filter.ALL;
    private long filterDialogId = 0;
    private String searchQuery = "";
    private boolean searchOpen = false;
    private boolean hasMore = false;
    private boolean loading = false;
    private boolean loadingMore = false;
    private int loadedOffset = 0;
    private int loadGeneration = 0;
    private GhostStats currentStats;
    private Runnable pendingSearch;
    private int lastTopInset = 0;
    private int lastBottomInset = 0;
    private int lastLeftInset = 0;
    private int lastRightInset = 0;

    @Override
    public View onCreateView(ScreenContext context) {
        this.context = context;
        this.plugin = context.plugin();
        try {
            this.host = plugin.require(DeletedMessagesHost.class);
        } catch (PermissionDeniedException | LinkageError unavailable) {
            return createErrorView(VaultFormat.text(
                    "The deleted message vault is unavailable.",
                    "Хранилище удалённых сообщений недоступно."));
        }
        this.account = context.account() >= 0
                ? context.account()
                : plugin.accounts().current();

        int maxMemoryKb = (int) (Runtime.getRuntime().maxMemory() / 1024L);
        int cacheSizeKb = Math.max(2048, Math.min(8192, maxMemoryKb / 10));
        this.thumbCache = new LruCache<String, Bitmap>(cacheSizeKb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
        this.executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "nextgram-vault-ui");
            thread.setDaemon(true);
            return thread;
        });

        resolveColors();
        buildLayout(context.context());
        applyTheme();
        applyInsets();
        root.post(this::reconcileTopInset);

        if (account < 0) {
            showEmpty(
                    VaultFormat.text("No active account", "Нет активного аккаунта"),
                    VaultFormat.text("Open a Telegram account and try again.",
                            "Откройте аккаунт Telegram и попробуйте снова."),
                    false);
        } else {
            reload(true);
        }
        return root;
    }

    private void resolveColors() {
        boolean dark = context != null && context.isDark();
        colors.dark = dark;
        colors.windowBg = color(AppearancePalette.WINDOW_BACKGROUND, dark ? 0xFF17212B : 0xFFFFFFFF);
        colors.sectionBg = color(AppearancePalette.WINDOW_BACKGROUND_GRAY, dark ? 0xFF0E1621 : 0xFFF2F4F7);
        colors.barBg = color(AppearancePalette.ACTION_BAR_BACKGROUND,
                color(AppearancePalette.DIALOG_BACKGROUND, dark ? 0xFF17212B : 0xFFFFFFFF));
        colors.barText = color(AppearancePalette.ACTION_BAR_TEXT,
                color(AppearancePalette.TEXT_PRIMARY, dark ? 0xFFFFFFFF : 0xFF1C232B));
        colors.dialogBg = color(AppearancePalette.DIALOG_BACKGROUND, dark ? 0xFF1D2733 : 0xFFFFFFFF);
        colors.textPrimary = color(AppearancePalette.TEXT_PRIMARY, dark ? 0xFFF2F5F8 : 0xFF1A222B);
        colors.textSecondary = color(AppearancePalette.TEXT_SECONDARY, dark ? 0xFF8B9BAE : 0xFF6B7785);
        colors.accent = color(AppearancePalette.ACCENT, 0xFF3E88C8);
        colors.accentSoft = withAlpha(colors.accent, dark ? 44 : 26);
        colors.divider = color(AppearancePalette.DIVIDER, dark ? 0x22FFFFFF : 0x18000000);
        colors.danger = color(AppearancePalette.DANGER, 0xFFE53935);
        colors.ripple = withAlpha(colors.textPrimary, dark ? 28 : 18);
    }

    private void buildLayout(Context ctx) {
        root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        topBar = new LinearLayout(ctx);
        topBar.setOrientation(LinearLayout.VERTICAL);

        FrameLayout barContent = new FrameLayout(ctx);
        int barHeight = dp(56);

        titleRow = new LinearLayout(ctx);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(dp(4), 0, dp(4), 0);

        backButton = iconButton(ctx, VaultIcons.Type.BACK);
        backButton.setContentDescription(VaultFormat.text("Back", "Назад"));
        backButton.setOnClickListener(v -> {
            if (!onBackPressed() && context != null) {
                context.requestClose();
            }
        });
        titleRow.addView(backButton, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout titles = new LinearLayout(ctx);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(8), 0, dp(6), 0);

        titleView = new TextView(ctx);
        titleView.setText(VaultFormat.text("Deleted messages", "Удалённые"));
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(titleView);

        subtitleView = new TextView(ctx);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        subtitleView.setSingleLine(true);
        subtitleView.setEllipsize(TextUtils.TruncateAt.END);
        subtitleView.setText(VaultFormat.text("Loading…", "Загрузка…"));
        titles.addView(subtitleView);

        titleRow.addView(titles, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        searchToggle = iconButton(ctx, VaultIcons.Type.SEARCH);
        searchToggle.setContentDescription(VaultFormat.text("Search", "Поиск"));
        searchToggle.setOnClickListener(v -> openSearch());
        titleRow.addView(searchToggle, new LinearLayout.LayoutParams(dp(44), dp(44)));

        clearAllButton = iconButton(ctx, VaultIcons.Type.TRASH);
        clearAllButton.setContentDescription(VaultFormat.text("Clear vault", "Очистить хранилище"));
        clearAllButton.setOnClickListener(v -> confirmClearVault());
        titleRow.addView(clearAllButton, new LinearLayout.LayoutParams(dp(44), dp(44)));

        barContent.addView(titleRow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, barHeight));

        searchRow = new LinearLayout(ctx);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(dp(4), 0, dp(4), 0);
        searchRow.setVisibility(View.GONE);

        searchBackButton = iconButton(ctx, VaultIcons.Type.BACK);
        searchBackButton.setContentDescription(VaultFormat.text("Close search", "Закрыть поиск"));
        searchBackButton.setOnClickListener(v -> closeSearch());
        searchRow.addView(searchBackButton, new LinearLayout.LayoutParams(dp(48), dp(48)));

        searchInput = new EditText(ctx);
        searchInput.setSingleLine(true);
        searchInput.setBackground(null);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        searchInput.setHint(VaultFormat.text("Search…", "Поиск…"));
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.setPadding(dp(8), dp(8), dp(8), dp(8));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String next = s != null ? s.toString() : "";
                searchClearButton.setVisibility(next.isEmpty() ? View.GONE : View.VISIBLE);
                scheduleSearch(next);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                if (pendingSearch != null) {
                    mainHandler.removeCallbacks(pendingSearch);
                    pendingSearch = null;
                }
                String next = searchInput.getText() != null
                        ? searchInput.getText().toString().trim() : "";
                if (!next.equals(searchQuery)) {
                    searchQuery = next;
                    reload(true);
                }
                return true;
            }
            return false;
        });
        searchRow.addView(searchInput, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        searchClearButton = iconButton(ctx, VaultIcons.Type.CLOSE);
        searchClearButton.setVisibility(View.GONE);
        searchClearButton.setContentDescription(VaultFormat.text("Clear query", "Очистить"));
        searchClearButton.setOnClickListener(v -> searchInput.setText(""));
        searchRow.addView(searchClearButton, new LinearLayout.LayoutParams(dp(44), dp(44)));

        barContent.addView(searchRow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, barHeight));

        topBar.addView(barContent, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, barHeight));

        tabsScroll = new HorizontalScrollView(ctx);
        tabsScroll.setHorizontalScrollBarEnabled(false);
        tabsScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        tabsRow = new LinearLayout(ctx);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        tabsRow.setGravity(Gravity.BOTTOM);
        tabsRow.setPadding(dp(8), 0, dp(8), 0);
        tabViews.clear();
        for (Filter filter : Filter.values()) {
            TabHolder tab = new TabHolder();
            tab.container = new LinearLayout(ctx);
            tab.container.setOrientation(LinearLayout.VERTICAL);
            tab.container.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            tab.container.setOnClickListener(v -> selectFilter(filter));

            tab.label = new TextView(ctx);
            tab.label.setText(filter.label());
            tab.label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            tab.label.setTypeface(Typeface.DEFAULT_BOLD);
            tab.label.setSingleLine(true);
            tab.label.setPadding(dp(14), dp(10), dp(14), dp(9));
            tab.container.addView(tab.label, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            tab.indicator = new View(ctx);
            LinearLayout.LayoutParams indLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(3));
            indLp.leftMargin = dp(10);
            indLp.rightMargin = dp(10);
            tab.container.addView(tab.indicator, indLp);

            tabsRow.addView(tab.container, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            tabViews.put(filter, tab);
        }
        tabsScroll.addView(tabsRow);
        topBar.addView(tabsScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        topDivider = new View(ctx);
        topBar.addView(topDivider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.5f))));

        chatFilterBar = new LinearLayout(ctx);
        chatFilterBar.setOrientation(LinearLayout.HORIZONTAL);
        chatFilterBar.setGravity(Gravity.CENTER_VERTICAL);
        chatFilterBar.setPadding(dp(16), dp(7), dp(8), dp(7));
        chatFilterBar.setVisibility(View.GONE);
        chatFilterLabel = new TextView(ctx);
        chatFilterLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        chatFilterLabel.setTypeface(Typeface.DEFAULT_BOLD);
        chatFilterLabel.setSingleLine(true);
        chatFilterLabel.setEllipsize(TextUtils.TruncateAt.END);
        chatFilterBar.addView(chatFilterLabel, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        chatFilterClose = iconButton(ctx, VaultIcons.Type.CLOSE);
        chatFilterClose.setOnClickListener(v -> clearChatFilter());
        chatFilterBar.addView(chatFilterClose, new LinearLayout.LayoutParams(dp(34), dp(34)));
        topBar.addView(chatFilterBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(topBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        contentFrame = new FrameLayout(ctx);

        listView = new ListView(ctx);
        listView.setDivider(null);
        listView.setDividerHeight(0);
        listView.setSelector(new ColorDrawable(Color.TRANSPARENT));
        listView.setCacheColorHint(Color.TRANSPARENT);
        listView.setClipToPadding(false);
        listView.setVerticalScrollBarEnabled(true);
        listView.setScrollingCacheEnabled(false);

        footerContainer = new FrameLayout(ctx);
        footerContainer.setPadding(0, dp(14), 0, dp(18));
        footerProgress = new ProgressBar(ctx);
        footerContainer.addView(footerProgress, new FrameLayout.LayoutParams(
                dp(24), dp(24), Gravity.CENTER));
        footerContainer.setVisibility(View.GONE);
        listView.addFooterView(footerContainer, null, false);

        adapter = new ArchiveAdapter(ctx);
        listView.setAdapter(adapter);
        listView.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(AbsListView view, int scrollState) {
            }

            @Override
            public void onScroll(AbsListView view, int firstVisibleItem, int visibleItemCount, int totalItemCount) {
                if (hasMore && !loading && !loadingMore && totalItemCount > 0
                        && firstVisibleItem + visibleItemCount >= totalItemCount - 6) {
                    loadMore();
                }
            }
        });
        contentFrame.addView(listView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        loadingView = new ProgressBar(ctx);
        loadingView.setVisibility(View.GONE);
        contentFrame.addView(loadingView, new FrameLayout.LayoutParams(
                dp(34), dp(34), Gravity.CENTER));

        emptyView = new LinearLayout(ctx);
        emptyView.setOrientation(LinearLayout.VERTICAL);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(dp(32), dp(24), dp(32), dp(48));
        emptyView.setVisibility(View.GONE);

        emptyIcon = new ImageView(ctx);
        emptyIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(72), dp(72));
        iconLp.bottomMargin = dp(16);
        emptyView.addView(emptyIcon, iconLp);

        emptyTitle = new TextView(ctx);
        emptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        emptyTitle.setTypeface(Typeface.DEFAULT_BOLD);
        emptyTitle.setGravity(Gravity.CENTER);
        emptyView.addView(emptyTitle);

        emptySubtitle = new TextView(ctx);
        emptySubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        emptySubtitle.setGravity(Gravity.CENTER);
        emptySubtitle.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(6);
        emptyView.addView(emptySubtitle, subLp);

        emptyResetButton = new TextView(ctx);
        emptyResetButton.setText(VaultFormat.text("Reset filters", "Сбросить фильтры"));
        emptyResetButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        emptyResetButton.setTypeface(Typeface.DEFAULT_BOLD);
        emptyResetButton.setPadding(dp(18), dp(10), dp(18), dp(10));
        emptyResetButton.setVisibility(View.GONE);
        emptyResetButton.setOnClickListener(v -> resetAllFilters());
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resetLp.topMargin = dp(16);
        emptyView.addView(emptyResetButton, resetLp);

        contentFrame.addView(emptyView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(contentFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.setOnApplyWindowInsetsListener((view, windowInsets) -> {
            int bottom = windowInsets.getSystemWindowInsetBottom();
            int top = windowInsets.getSystemWindowInsetTop();
            int left = windowInsets.getSystemWindowInsetLeft();
            int right = windowInsets.getSystemWindowInsetRight();
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = windowInsets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = windowInsets.getInsets(WindowInsets.Type.ime());
                top = sys.top;
                left = sys.left;
                right = sys.right;
                bottom = Math.max(sys.bottom, ime.bottom);
            }
            applyInsetsValues(left, top, right, bottom);
            return windowInsets;
        });
    }

    private void applyInsets() {
        if (context == null || root == null) {
            return;
        }
        ScreenInsets insets = context.insets();
        if (insets == null) {
            return;
        }
        int top = Math.max(insets.statusBar(), insets.top());
        int bottom = Math.max(Math.max(insets.navigationBar(), insets.bottom()), insets.ime());
        applyInsetsValues(insets.left(), top, insets.right(), bottom);
    }

    private void applyInsetsValues(int left, int top, int right, int bottom) {
        lastLeftInset = left;
        lastTopInset = top;
        lastRightInset = right;
        lastBottomInset = bottom;
        reconcileTopInset();
    }

    private void reconcileTopInset() {
        if (root == null || topBar == null) {
            return;
        }
        int appliedTop = lastTopInset;
        if (root.isAttachedToWindow()) {
            int[] location = new int[2];
            root.getLocationOnScreen(location);
            // avoidance of double top inset when older hosts offset the fragment below the status bar
            if (location[1] >= Math.max(1, lastTopInset - dp(2))) {
                appliedTop = 0;
            }
        }
        topBar.setPadding(lastLeftInset, appliedTop, lastRightInset, 0);
        if (listView != null) {
            listView.setPadding(lastLeftInset, 0, lastRightInset, lastBottomInset + dp(12));
        }
    }

    private void applyTheme() {
        if (root == null) {
            return;
        }
        root.setBackgroundColor(colors.windowBg);
        topBar.setBackgroundColor(colors.barBg);
        topDivider.setBackgroundColor(colors.divider);
        titleView.setTextColor(colors.barText);
        subtitleView.setTextColor(colors.textSecondary);
        searchInput.setTextColor(colors.barText);
        searchInput.setHintTextColor(withAlpha(colors.textSecondary, 180));

        tintButton(backButton, VaultIcons.Type.BACK, colors.barText);
        tintButton(searchToggle, VaultIcons.Type.SEARCH, colors.barText);
        tintButton(clearAllButton, VaultIcons.Type.TRASH, colors.textSecondary);
        tintButton(searchBackButton, VaultIcons.Type.BACK, colors.barText);
        tintButton(searchClearButton, VaultIcons.Type.CLOSE, colors.textSecondary);
        tintButton(chatFilterClose, VaultIcons.Type.CLOSE, colors.accent);

        chatFilterBar.setBackgroundColor(colors.accentSoft);
        chatFilterLabel.setTextColor(colors.accent);

        styleTabs();

        GradientDrawable emptyCircle = new GradientDrawable();
        emptyCircle.setShape(GradientDrawable.OVAL);
        emptyCircle.setColor(colors.accentSoft);
        emptyIcon.setBackground(emptyCircle);
        int emptyPad = dp(20);
        emptyIcon.setPadding(emptyPad, emptyPad, emptyPad, emptyPad);
        emptyIcon.setImageDrawable(VaultIcons.of(VaultIcons.Type.ARCHIVE, colors.accent, density()));
        emptyTitle.setTextColor(colors.textPrimary);
        emptySubtitle.setTextColor(colors.textSecondary);
        emptyResetButton.setTextColor(colors.accent);
        emptyResetButton.setBackground(pillRipple(colors.accentSoft, dp(18)));

        if (Build.VERSION.SDK_INT >= 21) {
            ColorStateList accentTint = ColorStateList.valueOf(colors.accent);
            loadingView.setIndeterminateTintList(accentTint);
            footerProgress.setIndeterminateTintList(accentTint);
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void styleTabs() {
        for (Map.Entry<Filter, TabHolder> entry : tabViews.entrySet()) {
            boolean selected = entry.getKey() == activeFilter;
            TabHolder tab = entry.getValue();
            tab.label.setTextColor(selected ? colors.accent : colors.textSecondary);
            tab.container.setBackground(new RippleDrawable(
                    ColorStateList.valueOf(colors.ripple), null, new ColorDrawable(Color.WHITE)));
            if (selected) {
                GradientDrawable ind = new GradientDrawable();
                ind.setColor(colors.accent);
                float r = dp(2);
                ind.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
                tab.indicator.setBackground(ind);
                tab.indicator.setVisibility(View.VISIBLE);
            } else {
                tab.indicator.setVisibility(View.INVISIBLE);
            }
        }
    }

    private void selectFilter(Filter filter) {
        if (activeFilter == filter) {
            return;
        }
        activeFilter = filter;
        styleTabs();
        rebuildDisplayItems(true);
        if (hasMore && displayItems.isEmpty() && !loading && !loadingMore) {
            loadMore();
        }
    }

    private void filterByChat(long dialogId) {
        if (filterDialogId == dialogId) {
            return;
        }
        filterDialogId = dialogId;
        String chatTitle = resolveDialogTitle(dialogId);
        chatFilterLabel.setText(VaultFormat.text("Chat: ", "Чат: ") + chatTitle);
        chatFilterBar.setVisibility(View.VISIBLE);
        reload(true);
    }

    private void clearChatFilter() {
        if (filterDialogId == 0) {
            return;
        }
        filterDialogId = 0;
        chatFilterBar.setVisibility(View.GONE);
        reload(true);
    }

    private void resetAllFilters() {
        boolean needsReload = filterDialogId != 0 || !searchQuery.isEmpty();
        activeFilter = Filter.ALL;
        filterDialogId = 0;
        chatFilterBar.setVisibility(View.GONE);
        styleTabs();
        if (searchOpen) {
            closeSearch();
            return;
        }
        searchQuery = "";
        if (needsReload) {
            reload(true);
        } else {
            rebuildDisplayItems(true);
        }
    }

    private void openSearch() {
        if (searchOpen) {
            return;
        }
        searchOpen = true;
        titleRow.setVisibility(View.GONE);
        searchRow.setVisibility(View.VISIBLE);
        searchInput.requestFocus();
        InputMethodManager imm = (InputMethodManager) context.context()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void closeSearch() {
        if (!searchOpen) {
            return;
        }
        searchOpen = false;
        if (pendingSearch != null) {
            mainHandler.removeCallbacks(pendingSearch);
            pendingSearch = null;
        }
        hideKeyboard();
        boolean hadQuery = !searchQuery.isEmpty();
        searchQuery = "";
        searchInput.setText("");
        searchRow.setVisibility(View.GONE);
        titleRow.setVisibility(View.VISIBLE);
        if (hadQuery) {
            reload(true);
        }
    }

    private void hideKeyboard() {
        if (context == null || searchInput == null) {
            return;
        }
        InputMethodManager imm = (InputMethodManager) context.context()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        }
    }

    private void scheduleSearch(String raw) {
        if (pendingSearch != null) {
            mainHandler.removeCallbacks(pendingSearch);
        }
        String trimmed = raw.trim();
        pendingSearch = () -> {
            pendingSearch = null;
            if (context == null || trimmed.equals(searchQuery)) {
                return;
            }
            searchQuery = trimmed;
            reload(true);
        };
        mainHandler.postDelayed(pendingSearch, SEARCH_DEBOUNCE_MS);
    }

    private void reload(boolean showSpinner) {
        if (context == null || host == null || account < 0) {
            return;
        }
        final int generation = ++loadGeneration;
        final String query = searchQuery;
        final long dialogId = filterDialogId;
        loading = true;
        loadingMore = false;
        loadedOffset = 0;
        hasMore = false;
        if (showSpinner && loadedMessages.isEmpty()) {
            loadingView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
        footerContainer.setVisibility(View.GONE);

        execute(() -> {
            GhostStats stats = safeStats();
            List<GhostMessage> batch = fetchPage(query, dialogId, 0);
            Map<Long, String> resolvedTitles = resolveTitlesFor(batch);
            mainHandler.post(() -> {
                if (context == null || generation != loadGeneration) {
                    return;
                }
                loading = false;
                loadingView.setVisibility(View.GONE);
                currentStats = stats;
                dialogCache.putAll(resolvedTitles);
                loadedMessages.clear();
                loadedMessages.addAll(batch);
                loadedOffset = batch.size();
                hasMore = batch.size() >= PAGE_SIZE;
                rebuildDisplayItems(true);
                if (hasMore && displayItems.isEmpty()) {
                    loadMore();
                }
            });
        });
    }

    private void loadMore() {
        if (context == null || host == null || account < 0 || loading || loadingMore || !hasMore) {
            return;
        }
        final int generation = loadGeneration;
        final String query = searchQuery;
        final long dialogId = filterDialogId;
        final int offset = loadedOffset;
        loadingMore = true;
        footerContainer.setVisibility(View.VISIBLE);

        execute(() -> {
            List<GhostMessage> batch = fetchPage(query, dialogId, offset);
            Map<Long, String> resolvedTitles = resolveTitlesFor(batch);
            mainHandler.post(() -> {
                if (context == null || generation != loadGeneration) {
                    return;
                }
                loadingMore = false;
                footerContainer.setVisibility(View.GONE);
                dialogCache.putAll(resolvedTitles);
                loadedMessages.addAll(batch);
                loadedOffset += batch.size();
                hasMore = batch.size() >= PAGE_SIZE;
                rebuildDisplayItems(false);
                if (hasMore && displayItems.isEmpty()) {
                    loadMore();
                }
            });
        });
    }

    private List<GhostMessage> fetchPage(String query, long dialogId, int offset) {
        try {
            if (!query.isEmpty()) {
                List<GhostMessage> found = host.search(account, query, offset, PAGE_SIZE);
                if (dialogId == 0) {
                    return found;
                }
                List<GhostMessage> filtered = new ArrayList<>();
                for (GhostMessage message : found) {
                    if (message.dialogId() == dialogId) {
                        filtered.add(message);
                    }
                }
                return filtered;
            }
            return host.list(account, dialogId, offset, PAGE_SIZE);
        } catch (RuntimeException error) {
            return Collections.emptyList();
        }
    }

    private GhostStats safeStats() {
        try {
            return host.stats();
        } catch (RuntimeException error) {
            return null;
        }
    }

    private Map<Long, String> resolveTitlesFor(List<GhostMessage> messages) {
        Map<Long, String> resolved = new HashMap<>();
        for (GhostMessage message : messages) {
            long dialogId = message.dialogId();
            if (dialogCache.containsKey(dialogId) || resolved.containsKey(dialogId)) {
                continue;
            }
            resolved.put(dialogId, lookupDialogTitle(dialogId));
        }
        return resolved;
    }

    private String resolveDialogTitle(long dialogId) {
        String cached = dialogCache.get(dialogId);
        if (cached != null) {
            return cached;
        }
        String title = lookupDialogTitle(dialogId);
        dialogCache.put(dialogId, title);
        return title;
    }

    private String lookupDialogTitle(long dialogId) {
        if (plugin != null) {
            try {
                DialogSnapshot snapshot = plugin.chats().getDialog(account, dialogId);
                if (snapshot != null && snapshot.title() != null && !snapshot.title().isEmpty()) {
                    return snapshot.title();
                }
            } catch (RuntimeException ignored) {
            }
        }
        return dialogId > 0
                ? VaultFormat.text("Private chat", "Личный чат")
                : VaultFormat.text("Chat", "Чат");
    }

    private void rebuildDisplayItems(boolean scrollToTop) {
        displayItems.clear();
        List<GhostMessage> matching = new ArrayList<>();
        for (GhostMessage message : loadedMessages) {
            if (activeFilter.matches(message)) {
                matching.add(message);
            }
        }

        String lastDayKey = null;
        for (int i = 0; i < matching.size(); i++) {
            GhostMessage message = matching.get(i);
            String key = VaultFormat.dayKey(message.date());
            if (!key.equals(lastDayKey)) {
                displayItems.add(ListItem.header(VaultFormat.formatDayHeader(message.date())));
                lastDayKey = key;
            }
            boolean showDivider = i + 1 < matching.size()
                    && key.equals(VaultFormat.dayKey(matching.get(i + 1).date()));
            displayItems.add(ListItem.message(message, showDivider));
        }

        int messageCount = matching.size();
        updateSubtitle(messageCount);
        adapter.notifyDataSetChanged();

        if (messageCount == 0 && !loading && !loadingMore) {
            boolean filtered = activeFilter != Filter.ALL || filterDialogId != 0 || !searchQuery.isEmpty();
            if (filtered) {
                showEmpty(
                        VaultFormat.text("Nothing found", "Ничего не найдено"),
                        VaultFormat.text("Try a different filter or search query.",
                                "Попробуйте другой фильтр или поисковый запрос."),
                        true);
            } else {
                showEmpty(
                        VaultFormat.text("No deleted messages yet", "Здесь пока пусто"),
                        VaultFormat.text("Deleted messages and already downloaded media will appear here automatically.",
                                "Удалённые сообщения и уже загруженные медиа появятся здесь автоматически."),
                        false);
            }
        } else {
            emptyView.setVisibility(View.GONE);
            listView.setVisibility(View.VISIBLE);
            if (scrollToTop && listView.getCount() > 0) {
                listView.setSelection(0);
            }
        }
    }

    private void updateSubtitle(int visibleCount) {
        if (subtitleView == null) {
            return;
        }
        boolean filtered = activeFilter != Filter.ALL || filterDialogId != 0 || !searchQuery.isEmpty();
        if (filtered) {
            subtitleView.setText(VaultFormat.text("Found: ", "Найдено: ")
                    + VaultFormat.pluralMessages(visibleCount));
            return;
        }
        if (currentStats != null) {
            subtitleView.setText(VaultFormat.pluralMessages(currentStats.count())
                    + " · " + VaultFormat.formatBytes(currentStats.bytes()));
            return;
        }
        subtitleView.setText(VaultFormat.pluralMessages(visibleCount));
    }

    private void showEmpty(String title, String subtitle, boolean showReset) {
        listView.setVisibility(View.GONE);
        emptyView.setVisibility(View.VISIBLE);
        emptyTitle.setText(title);
        emptySubtitle.setText(subtitle);
        emptyResetButton.setVisibility(showReset ? View.VISIBLE : View.GONE);
    }

    private void confirmDelete(GhostMessage message) {
        showConfirmDialog(
                VaultFormat.text("Delete message?", "Удалить сообщение?"),
                VaultFormat.text(
                        "It will be permanently removed from the vault.",
                        "Оно будет навсегда удалено из хранилища."),
                VaultFormat.text("Delete", "Удалить"),
                () -> delete(message));
    }

    private void confirmClearVault() {
        if (context == null || host == null) {
            return;
        }
        if (loadedMessages.isEmpty() && (currentStats == null || currentStats.count() == 0)) {
            toast(VaultFormat.text("Vault is already empty", "Хранилище уже пусто"));
            return;
        }
        showConfirmDialog(
                VaultFormat.text("Clear vault?", "Очистить хранилище?"),
                VaultFormat.text(
                        "All saved deleted messages and media files will be removed.",
                        "Все сохранённые удалённые сообщения и медиафайлы будут удалены."),
                VaultFormat.text("Clear", "Очистить"),
                () -> host.clear().thenRun(() -> mainHandler.post(() -> {
                    if (context == null) {
                        return;
                    }
                    if (thumbCache != null) {
                        thumbCache.evictAll();
                    }
                    loadedMessages.clear();
                    currentStats = new GhostStats(0, 0, 0, 0);
                    hasMore = false;
                    loadedOffset = 0;
                    toast(VaultFormat.text("Vault cleared", "Хранилище очищено"));
                    rebuildDisplayItems(true);
                })));
    }

    private void showConfirmDialog(String title, String message, String positiveLabel, Runnable onConfirm) {
        if (context == null) {
            return;
        }
        Context ctx = context.context();
        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(20), dp(22), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(colors.dialogBg);
        box.setBackground(bg);

        TextView titleView = new TextView(ctx);
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(colors.textPrimary);
        box.addView(titleView);

        TextView bodyView = new TextView(ctx);
        bodyView.setText(message);
        bodyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        bodyView.setTextColor(colors.textSecondary);
        bodyView.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyLp.topMargin = dp(10);
        bodyLp.bottomMargin = dp(14);
        box.addView(bodyView, bodyLp);

        LinearLayout buttons = new LinearLayout(ctx);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        TextView cancelBtn = dialogTextButton(ctx, VaultFormat.text("Cancel", "Отмена"), colors.accent);
        cancelBtn.setOnClickListener(v -> dialog.dismiss());
        buttons.addView(cancelBtn);

        TextView confirmBtn = dialogTextButton(ctx, positiveLabel, colors.danger);
        LinearLayout.LayoutParams confirmLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        confirmLp.leftMargin = dp(6);
        confirmBtn.setOnClickListener(v -> {
            dialog.dismiss();
            onConfirm.run();
        });
        buttons.addView(confirmBtn, confirmLp);
        box.addView(buttons);

        FrameLayout outer = new FrameLayout(ctx);
        int side = dp(24);
        outer.setPadding(side, 0, side, 0);
        outer.addView(box, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.setContentView(outer);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private TextView dialogTextButton(Context ctx, String label, int color) {
        TextView btn = new TextView(ctx);
        btn.setText(label);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(color);
        btn.setPadding(dp(14), dp(10), dp(14), dp(10));
        btn.setBackground(pillRipple(Color.TRANSPARENT, dp(10)));
        return btn;
    }

    private void delete(GhostMessage message) {
        if (host == null) {
            return;
        }
        host.delete(message.account(), message.dialogId(), message.messageId())
                .thenRun(() -> mainHandler.post(() -> {
                    if (context == null) {
                        return;
                    }
                    loadedMessages.remove(message);
                    if (message.mediaPath() != null && thumbCache != null) {
                        thumbCache.remove(message.mediaPath());
                    }
                    if (currentStats != null) {
                        currentStats = new GhostStats(
                                Math.max(0, currentStats.count() - 1),
                                Math.max(0, currentStats.bytes() - Math.max(0, message.mediaSize())),
                                currentStats.oldestDeletedAt(),
                                currentStats.newestDeletedAt());
                    }
                    toast(VaultFormat.text("Deleted", "Удалено"));
                    rebuildDisplayItems(false);
                }));
    }

    private void copyText(GhostMessage message) {
        String content = messageContentText(message);
        if (content == null || content.isEmpty() || context == null) {
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) context.context()
                .getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Message Vault", content));
            toast(VaultFormat.text("Copied", "Скопировано"));
        }
    }

    private void openChat(GhostMessage message) {
        if (context == null || message.dialogId() == 0) {
            return;
        }
        try {
            context.navigation().openChat(message.dialogId());
        } catch (RuntimeException error) {
            toast(VaultFormat.text("Could not open chat", "Не удалось открыть чат"));
        }
    }

    private void showMessageSheet(GhostMessage message) {
        if (context == null) {
            return;
        }
        Context ctx = context.context();
        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable sheetBg = new GradientDrawable();
        sheetBg.setColor(colors.dialogBg);
        float r = dp(18);
        sheetBg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(sheetBg);
        sheet.setPadding(0, dp(8), 0, Math.max(dp(10), lastBottomInset));

        View handle = new View(ctx);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setCornerRadius(dp(2));
        handleBg.setColor(withAlpha(colors.textSecondary, 90));
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(36), dp(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = dp(10);
        sheet.addView(handle, handleLp);

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(4), dp(16), dp(10));

        String chatTitle = resolveDialogTitle(message.dialogId());
        TextView avatar = new TextView(ctx);
        avatar.setGravity(Gravity.CENTER);
        avatar.setTextColor(Color.WHITE);
        avatar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        avatar.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable avatarBg = new GradientDrawable();
        avatarBg.setShape(GradientDrawable.OVAL);
        avatarBg.setColor(VaultFormat.avatarColor(message.dialogId()));
        avatar.setBackground(avatarBg);
        avatar.setText(VaultFormat.initials(chatTitle));
        header.addView(avatar, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout headerText = new LinearLayout(ctx);
        headerText.setOrientation(LinearLayout.VERTICAL);
        headerText.setPadding(dp(12), 0, 0, 0);

        TextView heading = new TextView(ctx);
        heading.setText(chatTitle);
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setTextColor(colors.textPrimary);
        heading.setSingleLine(true);
        heading.setEllipsize(TextUtils.TruncateAt.END);
        headerText.addView(heading);

        String sender = message.outgoing()
                ? VaultFormat.text("You", "Вы")
                : (!message.senderName().isEmpty() ? message.senderName() : String.valueOf(message.senderId()));
        TextView meta = new TextView(ctx);
        meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        meta.setTextColor(colors.textSecondary);
        meta.setText(sender + " · " + VaultFormat.kindLabel(message)
                + (message.hasMedia() ? " · " + VaultFormat.formatBytes(message.mediaSize()) : ""));
        headerText.addView(meta);
        header.addView(headerText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sheet.addView(header);

        TextView dates = new TextView(ctx);
        dates.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        dates.setTextColor(colors.textSecondary);
        dates.setPadding(dp(16), 0, dp(16), dp(10));
        StringBuilder dateText = new StringBuilder();
        dateText.append(VaultFormat.text("Sent: ", "Отправлено: "))
                .append(VaultFormat.formatDateTime(message.date() * 1000L));
        if (message.deletedAt() > 0) {
            dateText.append("  ·  ").append(VaultFormat.text("Deleted: ", "Удалено: "))
                    .append(VaultFormat.formatDateTime(message.deletedAt()));
        }
        dates.setText(dateText.toString());
        sheet.addView(dates);

        String content = messageContentText(message);
        if (content != null && !content.isEmpty()) {
            ScrollView textScroll = new ScrollView(ctx);
            TextView body = new TextView(ctx);
            body.setText(content);
            body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            body.setTextColor(colors.textPrimary);
            body.setTextIsSelectable(true);
            body.setLineSpacing(dp(2), 1f);
            body.setPadding(dp(16), dp(4), dp(16), dp(12));
            textScroll.addView(body);
            sheet.addView(textScroll, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        View sep = new View(ctx);
        sep.setBackgroundColor(colors.divider);
        sheet.addView(sep, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.5f))));

        if (message.hasMedia()) {
            boolean playable = VaultFormat.isAudio(message) || VaultFormat.isVideo(message);
            sheet.addView(sheetAction(ctx,
                    playable ? VaultIcons.Type.PLAY : VaultIcons.Type.FILE,
                    playable ? VaultFormat.text("Play media", "Воспроизвести") : VaultFormat.text("Open media", "Открыть медиа"),
                    colors.textPrimary, () -> {
                        dialog.dismiss();
                        openMedia(message);
                    }));
        }
        if (content != null && !content.isEmpty()) {
            sheet.addView(sheetAction(ctx, VaultIcons.Type.COPY,
                    VaultFormat.text("Copy text", "Копировать текст"),
                    colors.textPrimary, () -> {
                        dialog.dismiss();
                        copyText(message);
                    }));
        }
        sheet.addView(sheetAction(ctx, VaultIcons.Type.CHAT,
                VaultFormat.text("Go to chat", "Перейти в чат"),
                colors.textPrimary, () -> {
                    dialog.dismiss();
                    openChat(message);
                }));
        sheet.addView(sheetAction(ctx, VaultIcons.Type.SEARCH,
                filterDialogId == message.dialogId()
                        ? VaultFormat.text("Show all chats", "Показать все чаты")
                        : VaultFormat.text("Filter by this chat", "Только из этого чата"),
                colors.textPrimary, () -> {
                    dialog.dismiss();
                    if (filterDialogId == message.dialogId()) {
                        clearChatFilter();
                    } else {
                        filterByChat(message.dialogId());
                    }
                }));
        sheet.addView(sheetAction(ctx, VaultIcons.Type.TRASH,
                VaultFormat.text("Delete from vault", "Удалить из хранилища"),
                colors.danger, () -> {
                    dialog.dismiss();
                    confirmDelete(message);
                }));

        dialog.setContentView(sheet);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private View sheetAction(Context ctx, VaultIcons.Type iconType, String label, int color, Runnable action) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(13), dp(18), dp(13));
        row.setBackground(new RippleDrawable(
                ColorStateList.valueOf(colors.ripple), null, new ColorDrawable(Color.WHITE)));

        ImageView icon = new ImageView(ctx);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setImageDrawable(VaultIcons.of(iconType, color, density()));
        row.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));

        TextView text = new TextView(ctx);
        text.setText(label);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        text.setTextColor(color);
        text.setPadding(dp(20), 0, 0, 0);
        row.addView(text, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        row.setOnClickListener(v -> action.run());
        return row;
    }

    private void openMedia(GhostMessage message) {
        String path = message.mediaPath();
        if (path == null || context == null) {
            return;
        }
        File file = new File(path);
        if (!file.isFile()) {
            toast(VaultFormat.text("Media file is no longer available.", "Медиафайл больше недоступен."));
            return;
        }
        if (VaultFormat.isAudio(message)) {
            openAudio(message, path);
            return;
        }
        if (VaultFormat.isVideo(message)) {
            openVideo(message, path);
            return;
        }
        if (VaultFormat.isAnimatedSticker(message)) {
            toast(VaultFormat.text(
                    "Animated stickers are saved and displayed in the chat.",
                    "Анимированный стикер сохранён и отображается в чате."));
            return;
        }
        if (!VaultFormat.isImage(message)) {
            showMessageSheet(message);
            return;
        }
        execute(() -> {
            Bitmap bitmap = decodeSampledBitmap(path, MAX_PREVIEW_PX);
            mainHandler.post(() -> {
                if (context == null) {
                    if (bitmap != null) {
                        bitmap.recycle();
                    }
                    return;
                }
                if (bitmap == null) {
                    toast(VaultFormat.text(
                            "This media format cannot be previewed.",
                            "Этот формат медиа нельзя показать."));
                    return;
                }
                showImageDialog(message, bitmap);
            });
        });
    }

    private void showImageDialog(GhostMessage message, Bitmap bitmap) {
        Context ctx = context.context();
        Dialog dialog = new Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout viewer = new FrameLayout(ctx);
        viewer.setBackgroundColor(Color.BLACK);

        ImageView image = new ImageView(ctx);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImageBitmap(bitmap);
        viewer.addView(image, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));

        LinearLayout header = buildMediaTopBar(ctx, message, dialog::dismiss);
        viewer.addView(header, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        String caption = message.caption();
        TextView capView = null;
        if (caption != null && !caption.isEmpty()) {
            capView = new TextView(ctx);
            capView.setText(caption);
            capView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            capView.setTextColor(Color.WHITE);
            capView.setLineSpacing(dp(2), 1f);
            capView.setPadding(dp(16), dp(14), dp(16), Math.max(dp(18), lastBottomInset + dp(12)));
            GradientDrawable scrim = new GradientDrawable(
                    GradientDrawable.Orientation.BOTTOM_TOP,
                    new int[]{0xCC000000, 0x00000000});
            capView.setBackground(scrim);
            viewer.addView(capView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        }

        final TextView captionRef = capView;
        final boolean[] chromeVisible = {true};
        viewer.setOnClickListener(v -> {
            chromeVisible[0] = !chromeVisible[0];
            int visibility = chromeVisible[0] ? View.VISIBLE : View.GONE;
            header.setVisibility(visibility);
            if (captionRef != null) {
                captionRef.setVisibility(visibility);
            }
        });

        dialog.setContentView(viewer);
        configureFullscreenDialog(dialog);
        dialog.setOnDismissListener(d -> image.setImageDrawable(null));
        dialog.show();
    }

    private void openVideo(GhostMessage message, String path) {
        Context ctx = context.context();
        Dialog dialog = new Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout viewer = new FrameLayout(ctx);
        viewer.setBackgroundColor(Color.BLACK);

        VideoView video = new VideoView(ctx);
        MediaController controller = new MediaController(ctx);
        controller.setAnchorView(video);
        video.setMediaController(controller);
        video.setVideoPath(path);
        viewer.addView(video, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));

        ProgressBar spinner = new ProgressBar(ctx);
        if (Build.VERSION.SDK_INT >= 21) {
            spinner.setIndeterminateTintList(ColorStateList.valueOf(Color.WHITE));
        }
        viewer.addView(spinner, new FrameLayout.LayoutParams(dp(38), dp(38), Gravity.CENTER));

        LinearLayout header = buildMediaTopBar(ctx, message, dialog::dismiss);
        viewer.addView(header, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        video.setOnPreparedListener(mp -> {
            spinner.setVisibility(View.GONE);
            mp.setLooping(message.kind() == MessageKind.GIF || VaultFormat.isRoundVideo(message));
            video.start();
        });
        video.setOnErrorListener((mp, what, extra) -> {
            spinner.setVisibility(View.GONE);
            toast(VaultFormat.text("Could not play video.", "Не удалось воспроизвести видео."));
            return true;
        });

        dialog.setContentView(viewer);
        configureFullscreenDialog(dialog);
        dialog.setOnDismissListener(d -> {
            video.stopPlayback();
            video.suspend();
        });
        dialog.show();
    }

    private LinearLayout buildMediaTopBar(Context ctx, GhostMessage message, Runnable onClose) {
        LinearLayout bar = new LinearLayout(ctx);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(4), Math.max(dp(10), lastTopInset), dp(8), dp(14));
        GradientDrawable scrim = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xBB000000, 0x00000000});
        bar.setBackground(scrim);

        ImageView close = new ImageView(ctx);
        close.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = dp(11);
        close.setPadding(pad, pad, pad, pad);
        close.setImageDrawable(VaultIcons.of(VaultIcons.Type.BACK, Color.WHITE, density()));
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(Color.WHITE);
        close.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), null, mask));
        close.setOnClickListener(v -> onClose.run());
        bar.addView(close, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout titles = new LinearLayout(ctx);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(8), 0, dp(8), 0);

        String sender = message.outgoing()
                ? VaultFormat.text("You", "Вы")
                : (!message.senderName().isEmpty() ? message.senderName() : resolveDialogTitle(message.dialogId()));
        TextView name = new TextView(ctx);
        name.setText(sender);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(Color.WHITE);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(name);

        TextView date = new TextView(ctx);
        date.setText(VaultFormat.formatDateTime(message.date() * 1000L)
                + (message.hasMedia() ? " · " + VaultFormat.formatBytes(message.mediaSize()) : ""));
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        date.setTextColor(0xCCFFFFFF);
        titles.addView(date);

        bar.addView(titles, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return bar;
    }

    private void configureFullscreenDialog(Dialog dialog) {
        Window window = dialog.getWindow();
        if (window == null) {
            return;
        }
        window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        if (Build.VERSION.SDK_INT >= 21) {
            window.setStatusBarColor(0x88000000);
            window.setNavigationBarColor(0x88000000);
        }
    }

    private void openAudio(GhostMessage message, String path) {
        Context ctx = context.context();
        MediaPlayer player = new MediaPlayer();
        try {
            player.setDataSource(path);
            player.prepare();
        } catch (Exception error) {
            player.release();
            toast(VaultFormat.text("Cannot play this audio file.", "Не удалось воспроизвести аудиофайл."));
            return;
        }

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final int totalMs = Math.max(1, player.getDuration());
        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable sheetBg = new GradientDrawable();
        sheetBg.setColor(colors.dialogBg);
        float r = dp(18);
        sheetBg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(sheetBg);
        sheet.setPadding(dp(20), dp(10), dp(20), Math.max(dp(16), lastBottomInset + dp(10)));

        View handle = new View(ctx);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setCornerRadius(dp(2));
        handleBg.setColor(withAlpha(colors.textSecondary, 90));
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(36), dp(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = dp(14);
        sheet.addView(handle, handleLp);

        TextView title = new TextView(ctx);
        title.setText(VaultFormat.kindLabel(message));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(colors.textPrimary);
        sheet.addView(title);

        String subtitleText = resolveDialogTitle(message.dialogId())
                + " · " + VaultFormat.formatDateTime(message.date() * 1000L);
        TextView subtitle = new TextView(ctx);
        subtitle.setText(subtitleText);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        subtitle.setTextColor(colors.textSecondary);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(2);
        subLp.bottomMargin = dp(16);
        sheet.addView(subtitle, subLp);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView playButton = new ImageView(ctx);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(colors.accent);
        playButton.setBackground(new RippleDrawable(
                ColorStateList.valueOf(0x44FFFFFF), circle, circle));
        playButton.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int btnPad = dp(11);
        playButton.setPadding(btnPad, btnPad, btnPad, btnPad);
        playButton.setImageDrawable(VaultIcons.of(VaultIcons.Type.PAUSE, Color.WHITE, density()));
        row.addView(playButton, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout barCol = new LinearLayout(ctx);
        barCol.setOrientation(LinearLayout.VERTICAL);
        barCol.setPadding(dp(12), 0, 0, 0);

        SeekBar seekBar = new SeekBar(ctx);
        seekBar.setMax(totalMs);
        if (Build.VERSION.SDK_INT >= 21) {
            ColorStateList accentTint = ColorStateList.valueOf(colors.accent);
            seekBar.setThumbTintList(accentTint);
            seekBar.setProgressTintList(accentTint);
        }
        barCol.addView(seekBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView timeView = new TextView(ctx);
        timeView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        timeView.setTextColor(colors.textSecondary);
        timeView.setText("0:00 / " + VaultFormat.formatDuration(totalMs));
        timeView.setPadding(dp(10), dp(2), 0, 0);
        barCol.addView(timeView);

        row.addView(barCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sheet.addView(row);

        LinearLayout footer = new LinearLayout(ctx);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END);
        LinearLayout.LayoutParams footLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footLp.topMargin = dp(14);
        TextView closeBtn = dialogTextButton(ctx, VaultFormat.text("Close", "Закрыть"), colors.accent);
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        footer.addView(closeBtn);
        sheet.addView(footer, footLp);

        final boolean[] released = {false};
        final boolean[] dragging = {false};
        final Runnable[] ticker = new Runnable[1];
        ticker[0] = () -> {
            if (released[0]) {
                return;
            }
            try {
                if (player.isPlaying() && !dragging[0]) {
                    int pos = player.getCurrentPosition();
                    seekBar.setProgress(pos);
                    timeView.setText(VaultFormat.formatDuration(pos) + " / "
                            + VaultFormat.formatDuration(totalMs));
                }
            } catch (IllegalStateException ignored) {
                return;
            }
            mainHandler.postDelayed(ticker[0], 150L);
        };

        playButton.setOnClickListener(v -> {
            if (released[0]) {
                return;
            }
            try {
                if (player.isPlaying()) {
                    player.pause();
                    playButton.setImageDrawable(VaultIcons.of(VaultIcons.Type.PLAY, Color.WHITE, density()));
                } else {
                    player.start();
                    playButton.setImageDrawable(VaultIcons.of(VaultIcons.Type.PAUSE, Color.WHITE, density()));
                }
            } catch (IllegalStateException ignored) {
            }
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) {
                    timeView.setText(VaultFormat.formatDuration(progress) + " / "
                            + VaultFormat.formatDuration(totalMs));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                dragging[0] = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                dragging[0] = false;
                if (!released[0]) {
                    try {
                        player.seekTo(bar.getProgress());
                    } catch (IllegalStateException ignored) {
                    }
                }
            }
        });

        player.setOnCompletionListener(mp -> {
            if (released[0]) {
                return;
            }
            seekBar.setProgress(0);
            timeView.setText("0:00 / " + VaultFormat.formatDuration(totalMs));
            playButton.setImageDrawable(VaultIcons.of(VaultIcons.Type.PLAY, Color.WHITE, density()));
        });

        dialog.setContentView(sheet);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.setOnDismissListener(d -> {
            released[0] = true;
            mainHandler.removeCallbacks(ticker[0]);
            try {
                if (player.isPlaying()) {
                    player.stop();
                }
            } catch (IllegalStateException ignored) {
            }
            player.release();
        });
        dialog.show();
        player.start();
        mainHandler.post(ticker[0]);
    }

    private void bindThumbnail(ImageView target, GhostMessage message) {
        String path = message.mediaPath();
        target.setTag(path);
        target.setImageDrawable(null);
        if (path == null || thumbCache == null) {
            return;
        }
        Bitmap cached = thumbCache.get(path);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }
        final int targetPx = dp(THUMB_TARGET_DP);
        final boolean video = VaultFormat.isVideo(message);
        execute(() -> {
            Bitmap bitmap = video
                    ? createVideoThumb(path)
                    : decodeSampledBitmap(path, targetPx);
            if (bitmap == null) {
                return;
            }
            LruCache<String, Bitmap> cache = thumbCache;
            if (cache != null) {
                cache.put(path, bitmap);
            }
            mainHandler.post(() -> {
                if (context != null && path.equals(target.getTag())) {
                    target.setImageBitmap(bitmap);
                }
            });
        });
    }

    private static Bitmap createVideoThumb(String path) {
        try {
            return ThumbnailUtils.createVideoThumbnail(
                    path, MediaStore.Images.Thumbnails.MINI_KIND);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Bitmap decodeSampledBitmap(String path, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            int sample = 1;
            int longest = Math.max(bounds.outWidth, bounds.outHeight);
            while (longest / sample > maxSide) {
                sample *= 2;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeFile(path, options);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String messageContentText(GhostMessage message) {
        if (message.text() != null && !message.text().isEmpty()) {
            return message.text();
        }
        if (message.caption() != null && !message.caption().isEmpty()) {
            return message.caption();
        }
        return null;
    }

    private ImageView iconButton(Context ctx, VaultIcons.Type type) {
        ImageView button = new ImageView(ctx);
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = dp(11);
        button.setPadding(pad, pad, pad, pad);
        button.setImageDrawable(VaultIcons.of(type, colors.barText, density()));
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(Color.WHITE);
        button.setBackground(new RippleDrawable(
                ColorStateList.valueOf(colors.ripple), null, mask));
        return button;
    }

    private void tintButton(ImageView view, VaultIcons.Type type, int color) {
        if (view != null) {
            view.setImageDrawable(VaultIcons.of(type, color, density()));
        }
    }

    private Drawable pillRipple(int bgColor, int radiusPx) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(radiusPx);
        shape.setColor(bgColor);
        return new RippleDrawable(ColorStateList.valueOf(colors.ripple), shape, shape);
    }

    private void execute(Runnable task) {
        ExecutorService exec = executor;
        if (exec != null && !exec.isShutdown()) {
            exec.execute(task);
        }
    }

    private TextView createErrorView(String text) {
        TextView view = new TextView(context.context());
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        view.setGravity(Gravity.CENTER);
        int pad = dp(24);
        view.setPadding(pad, pad, pad, pad);
        return view;
    }

    private int color(String token, int fallback) {
        try {
            return context.appearance().themeColor(token, fallback);
        } catch (RuntimeException error) {
            return fallback;
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    private float density() {
        return context != null ? context.density() : 1f;
    }

    private int dp(float value) {
        return Math.round(value * density());
    }

    private void toast(CharSequence text) {
        if (context != null) {
            Toast.makeText(context.context(), text, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        applyInsets();
        if (root != null) {
            root.post(this::reconcileTopInset);
        }
    }

    @Override
    public void onPause() {
        hideKeyboard();
    }

    @Override
    public void onDestroyView() {
        if (pendingSearch != null) {
            mainHandler.removeCallbacks(pendingSearch);
            pendingSearch = null;
        }
        mainHandler.removeCallbacksAndMessages(null);
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
        if (thumbCache != null) {
            thumbCache.evictAll();
            thumbCache = null;
        }
        dialogCache.clear();
        context = null;
        plugin = null;
        host = null;
        listView = null;
        root = null;
    }

    @Override
    public boolean onBackPressed() {
        if (searchOpen) {
            closeSearch();
            return true;
        }
        if (filterDialogId != 0) {
            clearChatFilter();
            return true;
        }
        return false;
    }

    @Override
    public void onThemeChanged() {
        if (context != null) {
            resolveColors();
            applyTheme();
        }
    }

    private final class ArchiveAdapter extends BaseAdapter {

        private final Context ctx;

        ArchiveAdapter(Context ctx) {
            this.ctx = ctx;
        }

        @Override
        public int getCount() {
            return displayItems.size();
        }

        @Override
        public ListItem getItem(int position) {
            return displayItems.get(position);
        }

        @Override
        public long getItemId(int position) {
            ListItem item = displayItems.get(position);
            if (item.type == TYPE_DAY_HEADER) {
                return item.dayLabel.hashCode();
            }
            return item.message.dialogId() * 31L + item.message.messageId();
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int position) {
            return displayItems.get(position).type;
        }

        @Override
        public boolean isEnabled(int position) {
            return false;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ListItem item = displayItems.get(position);
            if (item.type == TYPE_DAY_HEADER) {
                return bindHeader(convertView, item.dayLabel);
            }
            return bindRow(convertView, item.message, item.showDivider);
        }

        private View bindHeader(View convertView, String label) {
            TextView text;
            if (convertView instanceof FrameLayout && convertView.getTag() instanceof TextView) {
                text = (TextView) convertView.getTag();
            } else {
                FrameLayout wrap = new FrameLayout(ctx);
                wrap.setPadding(dp(16), dp(7), dp(16), dp(7));
                text = new TextView(ctx);
                text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                text.setTypeface(Typeface.DEFAULT_BOLD);
                wrap.addView(text, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                wrap.setTag(text);
                convertView = wrap;
            }
            convertView.setBackgroundColor(colors.sectionBg);
            text.setText(label);
            text.setTextColor(colors.textSecondary);
            return convertView;
        }

        private View bindRow(View convertView, GhostMessage message, boolean showDivider) {
            RowHolder holder;
            if (convertView != null && convertView.getTag() instanceof RowHolder) {
                holder = (RowHolder) convertView.getTag();
            } else {
                holder = createRowHolder();
                convertView = holder.root;
                convertView.setTag(holder);
            }

            holder.content.setBackground(new RippleDrawable(
                    ColorStateList.valueOf(colors.ripple), null, new ColorDrawable(Color.WHITE)));

            String chatTitle = resolveDialogTitle(message.dialogId());
            GradientDrawable avatarBg = new GradientDrawable();
            avatarBg.setShape(GradientDrawable.OVAL);
            avatarBg.setColor(VaultFormat.avatarColor(message.dialogId()));
            holder.avatar.setBackground(avatarBg);
            holder.avatar.setText(VaultFormat.initials(chatTitle));

            holder.chatTitle.setText(chatTitle);
            holder.chatTitle.setTextColor(colors.textPrimary);

            holder.time.setText(VaultFormat.formatTime(message.date()));
            holder.time.setTextColor(colors.textSecondary);

            holder.preview.setText(buildPreview(message, chatTitle));
            holder.preview.setTextColor(colors.textSecondary);

            boolean showThumb = message.hasMedia()
                    && (VaultFormat.isImage(message) || VaultFormat.isVideo(message));
            if (showThumb) {
                holder.thumbFrame.setVisibility(View.VISIBLE);
                GradientDrawable placeholder = new GradientDrawable();
                placeholder.setCornerRadius(dp(8));
                placeholder.setColor(withAlpha(colors.textSecondary, colors.dark ? 30 : 20));
                holder.thumbFrame.setBackground(placeholder);
                holder.thumbImage.setScaleType(message.kind() == MessageKind.STICKER
                        ? ImageView.ScaleType.FIT_CENTER
                        : ImageView.ScaleType.CENTER_CROP);
                bindThumbnail(holder.thumbImage, message);
                holder.playOverlay.setVisibility(VaultFormat.isVideo(message) ? View.VISIBLE : View.GONE);
                holder.thumbFrame.setOnClickListener(v -> openMedia(message));
            } else {
                holder.thumbFrame.setVisibility(View.GONE);
                holder.thumbImage.setTag(null);
                holder.thumbImage.setImageDrawable(null);
            }

            holder.divider.setBackgroundColor(colors.divider);
            holder.divider.setVisibility(showDivider ? View.VISIBLE : View.GONE);

            holder.content.setOnClickListener(v -> showMessageSheet(message));
            holder.content.setOnLongClickListener(v -> {
                showMessageSheet(message);
                return true;
            });

            return holder.root;
        }

        private CharSequence buildPreview(GhostMessage message, String chatTitle) {
            SpannableStringBuilder sb = new SpannableStringBuilder();
            String sender = message.outgoing()
                    ? VaultFormat.text("You", "Вы")
                    : message.senderName();
            if (sender != null && !sender.isEmpty() && (message.outgoing() || !sender.equals(chatTitle))) {
                sb.append(sender).append(": ");
                int spanColor = message.outgoing() ? colors.accent : colors.textPrimary;
                sb.setSpan(new ForegroundColorSpan(spanColor), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }

            String text = messageContentText(message);
            if (message.hasMedia()) {
                int labelStart = sb.length();
                String kind = VaultFormat.kindLabel(message);
                if (message.kind() == MessageKind.FILE && message.mediaName() != null
                        && !message.mediaName().isEmpty()) {
                    sb.append(message.mediaName());
                } else {
                    sb.append(kind);
                }
                if (text == null || text.isEmpty()) {
                    if (message.mediaSize() > 0) {
                        sb.append(" · ").append(VaultFormat.formatBytes(message.mediaSize()));
                    }
                    sb.setSpan(new ForegroundColorSpan(colors.accent),
                            labelStart, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else {
                    sb.setSpan(new ForegroundColorSpan(colors.accent),
                            labelStart, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.append(", ").append(text);
                }
            } else if (text != null && !text.isEmpty()) {
                sb.append(text);
            } else {
                int labelStart = sb.length();
                sb.append(VaultFormat.isAnimatedSticker(message)
                        ? VaultFormat.text("Animated sticker", "Анимированный стикер")
                        : VaultFormat.kindLabel(message));
                sb.setSpan(new ForegroundColorSpan(colors.accent),
                        labelStart, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            return sb;
        }

        private RowHolder createRowHolder() {
            RowHolder h = new RowHolder();
            h.root = new LinearLayout(ctx);
            h.root.setOrientation(LinearLayout.VERTICAL);

            h.content = new LinearLayout(ctx);
            h.content.setOrientation(LinearLayout.HORIZONTAL);
            h.content.setGravity(Gravity.CENTER_VERTICAL);
            h.content.setPadding(dp(12), dp(10), dp(14), dp(10));

            h.avatar = new TextView(ctx);
            h.avatar.setGravity(Gravity.CENTER);
            h.avatar.setTextColor(Color.WHITE);
            h.avatar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            h.avatar.setTypeface(Typeface.DEFAULT_BOLD);
            h.content.addView(h.avatar, new LinearLayout.LayoutParams(dp(48), dp(48)));

            LinearLayout textCol = new LinearLayout(ctx);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setPadding(dp(12), 0, dp(8), 0);

            LinearLayout topLine = new LinearLayout(ctx);
            topLine.setOrientation(LinearLayout.HORIZONTAL);
            topLine.setGravity(Gravity.CENTER_VERTICAL);

            h.chatTitle = new TextView(ctx);
            h.chatTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            h.chatTitle.setTypeface(Typeface.DEFAULT_BOLD);
            h.chatTitle.setSingleLine(true);
            h.chatTitle.setEllipsize(TextUtils.TruncateAt.END);
            topLine.addView(h.chatTitle, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            h.time = new TextView(ctx);
            h.time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            timeLp.leftMargin = dp(8);
            topLine.addView(h.time, timeLp);

            textCol.addView(topLine);

            h.preview = new TextView(ctx);
            h.preview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            h.preview.setLineSpacing(dp(1.5f), 1f);
            h.preview.setMaxLines(3);
            h.preview.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            prevLp.topMargin = dp(2);
            textCol.addView(h.preview, prevLp);

            h.content.addView(textCol, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            h.thumbFrame = new FrameLayout(ctx);
            int cornerPx = dp(8);
            h.thumbFrame.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerPx);
                }
            });
            h.thumbFrame.setClipToOutline(true);
            h.thumbImage = new ImageView(ctx);
            h.thumbFrame.addView(h.thumbImage, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            h.playOverlay = new ImageView(ctx);
            GradientDrawable playCircle = new GradientDrawable();
            playCircle.setShape(GradientDrawable.OVAL);
            playCircle.setColor(0x99000000);
            h.playOverlay.setBackground(playCircle);
            int playPad = dp(6);
            h.playOverlay.setPadding(playPad, playPad, playPad - dp(1), playPad);
            h.playOverlay.setImageDrawable(VaultIcons.of(VaultIcons.Type.VIDEO_PLAY, Color.WHITE, density()));
            h.thumbFrame.addView(h.playOverlay, new FrameLayout.LayoutParams(
                    dp(24), dp(24), Gravity.CENTER));
            h.content.addView(h.thumbFrame, new LinearLayout.LayoutParams(dp(48), dp(48)));

            h.root.addView(h.content, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            h.divider = new View(ctx);
            LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.5f)));
            divLp.leftMargin = dp(72);
            h.root.addView(h.divider, divLp);
            return h;
        }
    }

    private static final class RowHolder {
        LinearLayout root;
        LinearLayout content;
        TextView avatar;
        TextView chatTitle;
        TextView time;
        TextView preview;
        FrameLayout thumbFrame;
        ImageView thumbImage;
        ImageView playOverlay;
        View divider;
    }
}
