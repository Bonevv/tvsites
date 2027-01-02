package com.example.tvsites;

import android.graphics.Rect;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputType;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.BaseAdapter;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.VideoSize;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
public class MainActivity extends Activity {

    // Хранилището в GitHub, откъдето се проверяват новите версии.
    private static final String UPDATE_REPO = "Bonevv/tvsites";

    // Адрес на текстов файл с настройки (сайтове и блокирани домейни).
    // Остави го празен, ако не искаш да го ползваш.
    private static final String CONFIG_URL = "";

    // Сайтове по подразбиране: {етикет, адрес, режим, група}. Режим: "" | "mobile" | "desktop"
    private static final String[][] DEFAULT_SITES = {
            {"GledaiTV", "https://www.gledaitv.fan/", "", "Телевизия"},
            {"GledaiTV Live", "https://www.gledaitv.live/", "", "Телевизия"},
            {"IPTV-BG", "https://iptv-bg.com/", "", "Телевизия"},
            {"Seir Sanduk", "https://www.seirsanduk.online/", "", "Телевизия"},
            {"BGNow", "https://www.bgnow.tv/en/category/movie/", "", "Телевизия"},
            {"bTV Плюс", "https://btvplus.bg/live/", "", "Официални · телевизия"},
            {"FilmiZip", "https://filmizip.com/", "", "Филми"},
            {"Filmi9", "https://filmi9.com/", "", "Филми"},
            {"ZenoPlay", "https://zenoplay.to/movies/", "", "Филми"},
            {"Всички филми", "https://vsichkifilmi.net/", "", "Филми"},
            {"FilmiZT", "https://filmizt.com/", "", "Филми"},
            {"FilmiFen", "https://filmifen.com/", "", "Филми"},
            {"BG Radio", "https://bg-radio.org/", "", "Радио"},
            {"RadiosBG", "https://www.radiosbg.com/", "", "Радио"},
    };

    // Вграден списък с рекламни и проследяващи домейни (заедно с поддомейните им).
    private static final String[] BLOCKED = {
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google.com", "google-analytics.com", "googletagmanager.com",
            "googletagservices.com", "adsystem.com", "amazon-adsystem.com",
            "trafficstars.com", "tsyndicate.com", "popads.net", "popcash.net",
            "propellerads.com", "propellerclick.com", "exoclick.com", "exosrv.com",
            "juicyads.com", "adsterra.com", "highperformanceformat.com",
            "onclickads.net", "ad-maven.com", "admaven.com", "clickadu.com",
            "hilltopads.net", "trafficjunky.net", "adnxs.com", "taboola.com",
            "outbrain.com", "criteo.com", "pubmatic.com", "rubiconproject.com",
            "openx.net", "adform.net", "smartadserver.com", "mgid.com",
            "revcontent.com", "adcash.com", "bidvertiser.com", "a-ads.com",
            "monetag.com", "richpush.co", "pushame.com", "realsrv.com",
            "an.yandex.ru", "mc.yandex.ru", "ads.yahoo.com", "adskeeper.com", "adsco.re",
            "adapex.io", "adsrvr.org", "casalemedia.com", "bidswitch.net",
            "sharethrough.com", "sovrn.com", "33across.com", "id5-sync.com",
            "contextweb.com", "teads.tv", "onetag-sys.com",
            // Още рекламни мрежи, изскачащи реклами и проследяване
            "profitablecpmrate.com", "profitablegatecpm.com", "effectivegatecpm.com",
            "revenuecpmgate.com", "clickadilla.com", "mondiad.com", "acscdn.com",
            "exdynsrv.com", "magsrv.com", "plugrush.com", "tubecorporate.com",
            "criteo.net", "moatads.com", "doubleverify.com", "adsafeprotected.com",
            "serving-sys.com", "advertising.com", "yieldmo.com", "lijit.com",
            "indexww.com", "3lift.com", "triplelift.com", "gumgum.com", "media.net",
            "everesttech.net", "demdex.net", "krxd.net", "bluekai.com", "rlcdn.com",
            "tapad.com", "agkn.com", "mathtag.com", "bidr.io", "2mdn.net",
            "scorecardresearch.com", "quantserve.com", "quantcount.com", "hotjar.com",
            "clarity.ms", "histats.com", "statcounter.com", "gemius.pl", "gemius.com",
            "adocean.pl", "adocean-global.com", "yadro.ru", "liveinternet.ru",
            "mixpanel.com", "facebook.net", "addthis.com", "sharethis.com",
    };

    // Същият списък като множество: проверката е мигновена, без обхождане на списъка.
    private static final HashSet<String> BLOCKED_SET = new HashSet<>();

    static {
        Collections.addAll(BLOCKED_SET, BLOCKED);
    }

    private static final String MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";
    private static final String DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";

    // JavaScript: пуска или спира първото видео в страницата.
    private static final String TOGGLE_JS =
            "(function(){var v=document.querySelector('video');"
                    + "if(v){if(v.paused){v.play();}else{v.pause();}return 'ok';}"
                    + "return 'none';})()";

    // JavaScript за полетата за въвеждане. tvInfo връща JSON за полето или празен текст.
    private static final String JS_INFO_FN =
            "function tvInfo(a){var tag=a.tagName,type=(a.getAttribute('type')||'text').toLowerCase();"
                    + "var ce=!!a.isContentEditable;"
                    + "var ok=(tag==='TEXTAREA')||ce||(tag==='INPUT'&&['text','search','email','url','tel',"
                    + "'number','password',''].indexOf(type)>=0);"
                    + "if(!ok||a.readOnly||a.disabled)return '';"
                    + "var hint=a.getAttribute('placeholder')||a.getAttribute('aria-label')||a.getAttribute('title')||'';"
                    + "var key=(a.name||'')+' '+(a.id||'')+' '+hint+' '+(typeof a.className==='string'?a.className:'');"
                    + "var s=(type==='search')||/search|query|keyword|търс|намери|(^|\\s)(q|s)(\\s|$)/i.test(key);"
                    + "return JSON.stringify({t:type,v:ce?(a.textContent||''):(a.value||''),h:hint,s:s,m:(tag==='TEXTAREA')});}";

    private static final String JS_ACTIVE_INFO =
            "(function(){" + JS_INFO_FN + "var a=document.activeElement;"
                    + "try{while(a&&a.tagName==='IFRAME'&&a.contentDocument&&a.contentDocument.activeElement)"
                    + "{a=a.contentDocument.activeElement;}}catch(e){}"
                    + "return a?tvInfo(a):'';})()";

    // Търси поле за търсене в страницата, фокусира го и връща информация за него.
    private static final String JS_FIND_SEARCH =
            "(function(){" + JS_INFO_FN
                    + "var l=document.querySelectorAll('input[type=search],input[name=s],input[name=q],"
                    + "input[name=search],input[name=query],input[name=keyword],input[id*=search i],"
                    + "input[class*=search i],input[placeholder*=search i],input[placeholder*=търс i]');"
                    + "for(var i=0;i<l.length;i++){var e=l[i];"
                    + "if(e.disabled||e.readOnly||e.type==='hidden')continue;"
                    + "if(!(e.offsetWidth||e.offsetHeight||e.getClientRects().length))continue;"
                    + "try{e.focus();e.scrollIntoView({block:'center'});}catch(x){}"
                    + "var r=tvInfo(e);if(r)return r;}"
                    + "return '';})()";

    // Записва текста в полето и (при търсене) го изпраща.
    private static String jsApplyText(String text, boolean submit) {
        return "(function(v,sub){var a=document.activeElement;"
                + "try{while(a&&a.tagName==='IFRAME'&&a.contentDocument&&a.contentDocument.activeElement)"
                + "{a=a.contentDocument.activeElement;}}catch(e){}"
                + "if(!a)return;"
                + "if(a.isContentEditable){a.textContent=v;}else{"
                + "var p=(a.tagName==='TEXTAREA')?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;"
                + "var d=Object.getOwnPropertyDescriptor(p,'value');"
                + "if(d&&d.set){d.set.call(a,v);}else{a.value=v;}}"
                + "a.dispatchEvent(new Event('input',{bubbles:true}));"
                + "a.dispatchEvent(new Event('change',{bubbles:true}));"
                + "if(sub){var f=a.form;"
                + "if(f){if(f.requestSubmit){f.requestSubmit();}else{f.submit();}}"
                + "else{['keydown','keypress','keyup'].forEach(function(t){"
                + "a.dispatchEvent(new KeyboardEvent(t,{key:'Enter',code:'Enter',keyCode:13,which:13,"
                + "bubbles:true,cancelable:true}));});}}"
                + "})(" + JSONObject.quote(text) + "," + (submit ? "true" : "false") + ")";
    }

    // Над този размер на кеша приложението пита дали да го изчисти.
    private static final long CACHE_ASK_BYTES = 150L * 1024 * 1024;
    private static final long CACHE_ASK_EVERY_MS = 6L * 60 * 60 * 1000;
    private static final long CACHE_AUTO_BYTES = 200L * 1024 * 1024;
    private static final long CACHE_WATCH_MS = 10L * 60 * 1000;
    // При смяна на канал/страница кешът на браузъра се чисти само ако е станал много голям.
    private static final long CACHE_BIG_BYTES = 500L * 1024 * 1024;
    private static final long CACHE_ZAP_EVERY_MS = 5L * 60 * 1000; // проверката е най-много веднъж на 5 мин.

    // Две нишки с нисък приоритет: IO за дневника и измерването на паметта, DISK за обхождане
    // на кеша. Главната нишка никога не чака диска, а гледането не се забавя от тези задачи.
    // Отделени са, за да не закъснява записът на събитията, докато се брои кешът.
    private static ThreadFactory lowPriority(final String name) {
        return new ThreadFactory() {
            @Override
            public Thread newThread(final Runnable r) {
                Thread t = new Thread(new Runnable() {
                    @Override
                    public void run() {
                        android.os.Process.setThreadPriority(
                                android.os.Process.THREAD_PRIORITY_BACKGROUND);
                        r.run();
                    }
                }, name);
                t.setDaemon(true);
                return t;
            }
        };
    }

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(lowPriority("tvs-io"));
    private static final ExecutorService DISK =
            Executors.newSingleThreadExecutor(lowPriority("tvs-disk"));

    private static void submit(ExecutorService ex, final Runnable r) {
        try {
            ex.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        r.run();
                    } catch (Throwable ignored) {
                        // една неуспешна задача не бива да спира приложението
                    }
                }
            });
        } catch (Throwable ignored) {
            // нишката е спряна (приложението се затваря)
        }
    }

    private static void bg(Runnable r) {
        submit(IO, r);
    }

    private static void disk(Runnable r) {
        submit(DISK, r);
    }

    // Докато гледаш сайт, на всеки 10 минути само записва размера на кеша в дневника.
    // Кешът НЕ се чисти по време на гледане: това трие парчетата на потока и картината засича.
    // Автоматичното чистене става при връщане към менюто (backToMenu -> scanCache).
    private final Runnable cacheWatch = new Runnable() {
        @Override
        public void run() {
            if (web == null) return; // сайтът е затворен: проверката приключва
            if (web.getVisibility() == View.VISIBLE) {
                disk(new Runnable() {
                    @Override
                    public void run() {
                        logEvent("Проверка: кеш " + mb(dirSize(getCacheDir())), true);
                    }
                });
            }
            root.postDelayed(this, CACHE_WATCH_MS);
        }
    };

    // Вика се при смяна на канал или нова страница: картината и без това се зарежда наново,
    // така че чистенето не прекъсва нищо. Пипа само кеша на браузъра (не програмата и обновленията).
    private long cacheZapAt;

    private void cacheCheckOnZap() {
        if (!autoCacheOn()) return;
        long now = SystemClock.uptimeMillis();
        if (cacheZapAt != 0 && now - cacheZapAt < CACHE_ZAP_EVERY_MS) return;
        cacheZapAt = now;
        disk(new Runnable() {
            @Override
            public void run() {
                final long cs = dirSize(getCacheDir());
                if (cs < CACHE_BIG_BYTES) return;
                logEvent("Смяна на канал: кешът е " + mb(cs) + ", чистя кеша на браузъра", true);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing()) clearWebCache();
                    }
                });
            }
        });
    }

    private void startWatch() {
        root.removeCallbacks(cacheWatch);
        root.postDelayed(cacheWatch, CACHE_WATCH_MS);
    }
    private final Handler ui = new Handler(Looper.getMainLooper());
    // Икони на сайтовете, вече прочетени от диска (само от главната нишка).
    private static final LruCache<String, Bitmap> ICONS = new LruCache<String, Bitmap>(2 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getByteCount(); }
    };

    // ---- нова версия, намерена при пускане ----
    private int updateAvail; // номер на по-нова версия (0 = няма)
    private String updateUrl;

    // ---- последни страници ----
    private static final int RECENT_MAX = 4;
    private String curSiteName = "";
    private final Runnable rememberTick = new Runnable() {
        @Override
        public void run() {
            rememberPage();
        }
    };

    // ---- таймер за заспиване (ръчен) ----
    private static final int[] SLEEP_MIN = {0, 15, 30, 45, 60, 90, 120};
    private long sleepAt; // кога спира (uptimeMillis); 0 = изключен
    private final Runnable sleepWarn = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || sleepAt == 0) return;
            tvAsk("Таймер за заспиване", "След 1 минута приложението ще спре.", "Остани още 30 мин", () -> setSleep(30), "Добре");
        }
    };
    private final Runnable sleepFire = new Runnable() {
        @Override
        public void run() {
            sleepAt = 0;
            tvDialogClose();
            logEvent("Таймерът за заспиване спря приложението");
            if (!isFinishing()) exitApp();
        }
    };
    // Версия на отворения сайт: "" (както е по подразбиране на устройството), "mobile" или "desktop".
    private String curMode = "";

    private static final int CURSOR_SIZE = 40;
    private static final int CURSOR_HIDE_MS = 4000;

    // ---- екрани ----
    private FrameLayout root;
    private TvPage menuHolder;
    private LinearLayout menu;
    private volatile WebView web;
    private LinearLayout websiteToolbar;
    private WebChromeClient chromeClient;
    private View customView;
    private WebChromeClient.CustomViewCallback customCallback;

    // ---- курсор ----
    private CursorView cursor;
    private float cx, cy;
    private boolean cursorIdle;
    private boolean cursorEnabled = true;
    private boolean okLongHandled;
    private final HashSet<String> cursorOff = new HashSet<>();
    private final Runnable hideCursor = new Runnable() {
        @Override
        public void run() {
            cursorIdle = true;
            updateState();
        }
    };

    // ---- състояние ----
    private String allowedHost;
    private boolean exiting;
    private boolean clearHistoryPending;
    private volatile String pageUrl;
    private String resumeUrl;
    private SharedPreferences prefs;
    private final ArrayList<String[]> sites = new ArrayList<>();

    // ---- обновяване ----
    private volatile boolean updCancel;
    private File pendingApk;

    // ---- блокиране ----
    private final CopyOnWriteArraySet<String> userBlocked = new CopyOnWriteArraySet<>();
    private final CopyOnWriteArraySet<String> userAllowed = new CopyOnWriteArraySet<>();
    private final CopyOnWriteArraySet<String> cfgBlocked = new CopyOnWriteArraySet<>();
    private final CopyOnWriteArraySet<String> cfgAllowed = new CopyOnWriteArraySet<>();

    // ---- журнал, статистика, намерени видео адреси ----
    private final HashMap<String, Integer> hostCounts = new HashMap<>();
    private final AtomicInteger reqTotal = new AtomicInteger();
    private final AtomicInteger reqBlocked = new AtomicInteger();
    private final LinkedHashMap<String, HashMap<String, String>> mediaPlaylists = new LinkedHashMap<>();
    private final LinkedHashMap<String, HashMap<String, String>> mediaFiles = new LinkedHashMap<>();
    private LinearLayout logPanel;
    private ListView logList;
    private BaseAdapter logAdapter;
    private final ArrayList<LogRow> logRows = new ArrayList<>();
    private String cacheSizeText;

    // ---- зареждане, подсказки, въвеждане на текст ----
    private View loadBar;
    private FrameLayout splash;
    private LinearLayout splashBox;
    private TextView hintChip;
    private Dialog textDialog;
    private final Runnable splashTimeout = new Runnable() {
        @Override
        public void run() {
            hideSplash();
        }
    };
    private final Runnable hideHint = new Runnable() {
        @Override
        public void run() {
            if (hintChip != null) {
                hintChip.animate().alpha(0f).setDuration(300).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        hintChip.setVisibility(View.GONE);
                    }
                }).start();
            }
        }
    };
    private final Runnable editableCheck = new Runnable() {
        @Override
        public void run() {
            if (webActive()) probeEditable(JS_ACTIVE_INFO, false);
        }
    };

    // Ред от панела с опции.
    private static class LogRow {
        static final int DOMAIN = 0, NOTE = 1;
        int kind;
        String icon, title, sub, state;
        int stateColor;
    }
    private final ArrayList<String> logKeys = new ArrayList<>();
    private TextView statsView;
    private boolean statsOn;
    private final Runnable statsTick = new Runnable() {
        @Override
        public void run() {
            updateStats();
            if (statsOn) root.postDelayed(this, 3000);
        }
    };

    // ---- родно пускане ----
    private FrameLayout nativeLayer;
    private SurfaceView nativeSurface;
    private TextView nativeStatus;
    private ExoPlayer player;
    private final Runnable hideNativeStatus = new Runnable() {
        @Override
        public void run() {
            if (nativeStatus != null) nativeStatus.setVisibility(View.GONE);
        }
    };
    private final Player.Listener nativeListener = new Player.Listener() {
        @Override public void onCues(androidx.media3.common.text.CueGroup cues){
            if(movieSubtitles!=null)movieSubtitles.setCues(cues.cues);
        }
        @Override
        public void onPlaybackStateChanged(int state) {
            if (state == Player.STATE_BUFFERING) {
                showNativeStatus("Зареждане...", 0);
            } else if (state == Player.STATE_READY) {
                showNativeStatus(null, 0);
                if(movieActive!=null){movieReady=true;movieSourceSucceeded();ui.removeCallbacks(movieStartTimeout);ui.removeCallbacks(movieOverallTimeout);}
            } else if (state == Player.STATE_ENDED) {
                if(movieActive!=null){movieFinished();return;}
                showNativeStatus(movieActive==null?"Края на видеото. Назад = към страницата":"Край на филма. Назад = към каталога", 0);
            }
        }

        @Override
        public void onPlayerError(PlaybackException error) {
            if(movieActive!=null){moviePlaybackError();return;}
            showNativeStatus("Не успя да се пусне този поток (" + tvErrInfo(error)
                    + "). Назад = към страницата", 0);
        }
    };

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Мерна единица на менюто (макет 1600x900).
        android.util.DisplayMetrics dm0 = getResources().getDisplayMetrics();
        U = Math.min(dm0.heightPixels, dm0.widthPixels * 9f / 16f) / 900f;
        installCrashLogger();
        logEvent("Приложението стартира (v" + installedName() + ") - " + deviceLine(), true);
        prefs = getSharedPreferences("tvsites", MODE_PRIVATE);
        loadLists();

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);

        menuHolder = new TvPage(this, U);
        menuHolder.setBackground(TvTheme.background());
        menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setClipChildren(false);
        menu.setClipToPadding(false);
        menuHolder.addView(menu, new ViewGroup.LayoutParams(MP, WC));
        root.addView(menuHolder, new FrameLayout.LayoutParams(MP, MP));

        appBar = new AppNavigation(this, U, this::showSection);
        menuHolder.setBar(appBar);
        appBar.setContentAction(this::focusSectionContent);
        appBar.setSearchAction(this::showSectionSearch);
        FrameLayout.LayoutParams nav = new FrameLayout.LayoutParams(MP, MP);
        root.addView(appBar, nav);

        // Настройки от последното успешно изтегляне или сайтовете по подразбиране.
        String cached = prefs.getString("config", null);
        if (cached != null) {
            applyConfig(cached);
        } else {
            useDefaultSites();
            fillMenu();
        }
        fetchConfig();
        hideSystemBars();
        scanCache(true);
        menu.post(new Runnable() {
            @Override
            public void run() {
                showLastCrash();
            }
        });
        // Една тиха проверка за нова версия при всяко пускане (след като менюто се е показало).
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!isFinishing()) checkUpdateQuiet();
            }
        }, 3000);
    }

    // ---------- Дневник на събитията (за диагностика) ----------

    private static final Object EVENT_LOCK = new Object();
    private static ArrayList<String> eventLines; // последните редове; пази се докато процесът живее

    // Пази последните ~40 събития във файл, за да се вижда какво е станало преди спиране.
    // Записът става на заден план. withMem добавя и паметта (измерва се във фоновата нишка).
    private void logEvent(String msg) {
        logEvent(msg, false);
    }

    private void logEvent(final String msg, final boolean withMem) {
        final long when = System.currentTimeMillis();
        bg(new Runnable() {
            @Override
            public void run() {
                writeEvent(when, withMem ? msg + " - " + memLine() : msg);
            }
        });
    }

    // Само докато се държи EVENT_LOCK.
    private ArrayList<String> eventsLocked() {
        if (eventLines == null) {
            eventLines = new ArrayList<>();
            try {
                File f = new File(getFilesDir(), "events.txt");
                if (f.exists()) {
                    for (String l : readAll(new java.io.FileInputStream(f)).split("\n")) {
                        if (!l.isEmpty()) eventLines.add(l);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return eventLines;
    }

    private void writeEvent(long when, String msg) {
        try {
            synchronized (EVENT_LOCK) {
                ArrayList<String> l = eventsLocked();
                l.add(new java.text.SimpleDateFormat("dd.MM HH:mm:ss", Locale.US)
                        .format(new java.util.Date(when)) + "  " + msg.replace('\n', ' '));
                while (l.size() > 40) l.remove(0);
                StringBuilder sb = new StringBuilder();
                for (String s : l) sb.append(s).append('\n');
                FileOutputStream fo = new FileOutputStream(new File(getFilesDir(), "events.txt"));
                fo.write(sb.toString().getBytes("UTF-8"));
                fo.close();
            }
        } catch (Throwable ignored) {
        }
    }

    // Мерането на PSS е скъпо (системата чете цялата карта на паметта на процеса),
    // затова се вика само от фоновата нишка и рядко.
    private long pssMb() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            android.os.Debug.MemoryInfo[] pm =
                    am.getProcessMemoryInfo(new int[]{android.os.Process.myPid()});
            if (pm != null && pm.length > 0) return pm[0].getTotalPss() / 1024L;
        } catch (Exception ignored) {
        }
        return 0;
    }

    private String memLine() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return "RAM своб. " + (mi.availMem / 1048576L) + "/" + (mi.totalMem / 1048576L)
                + " МБ, прил. " + pssMb() + " МБ" + (mi.lowMemory ? ", МАЛКО ПАМЕТ" : "");
    }

    // Кратко описание на устройството (за диагностиката).
    private String deviceLine() {
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        return Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE
                + ", екран " + dm.widthPixels + "x" + dm.heightPixels + " @" + dm.density
                + ", клас " + am.getMemoryClass() + " МБ"
                + (am.isLowRamDevice() ? ", МАЛКО RAM" : "");
    }

    private void showDiagnostics() {
        // Опашката е една, затова четенето идва след всички чакащи записи.
        bg(new Runnable() {
            @Override
            public void run() {
                StringBuilder sb = new StringBuilder();
                synchronized (EVENT_LOCK) {
                    ArrayList<String> l = eventsLocked();
                    for (int i = Math.max(0, l.size() - 10); i < l.size(); i++) {
                        sb.append(l.get(i)).append('\n');
                    }
                }
                final String txt = sb.length() == 0 ? "Още няма записани събития." : sb.toString();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing()) {
                            showInfo("Диагностика", deviceLine() + "\n" + browserLine() + "\n\nПоследни събития (най-новите са най-долу).\n\n" + txt);
                        }
                    }
                });
            }
        });
    }

    private int webVersion = -1;

    // Версията на вградения браузър: от нея зависи дали плеърите на сайтовете тръгват.
    private int browserVersion() {
        if (webVersion < 0) try {
            webVersion = TvTrouble.version(WebSettings.getDefaultUserAgent(this));
        } catch (RuntimeException e) {
            webVersion = 0;
        }
        return webVersion;
    }

    private String browserLine() {
        int version = browserVersion();
        return "Вграден браузър: " + (version == 0 ? "непознат" : "версия " + version)
                + (version > 0 && version < TvTrouble.OLD_BROWSER ? " (стар: обнови „Android System WebView“ от Google Play)" : "");
    }

    private long lastTrimLog;

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            ICONS.evictAll();
            tvLogoTrim();
        }
        if (level >= TRIM_MEMORY_RUNNING_LOW && web != null) {
            // Сигналите идват на серии: записваме най-много един на половин минута.
            long now = SystemClock.uptimeMillis();
            if (now - lastTrimLog > 30000) {
                lastTrimLog = now;
                logEvent("Системата сигнализира малко памет (ниво " + level + ")", true);
            }
        }
    }

    // ---------- Дневник на потоците (защо спира картината) ----------
    // Един ред на събитие във файл: време, вид, милисекунди, канал, сайт, текст.
    // B - спиране, което се оправи само; D - картината заседна или се скъса (смяна на поток);
    // F - опит, който не тръгна; N - хванат е нов поток; T - бавен старт; P - четене на програмата;
    // V - бавен запис на каналите; S - снимка на плеъра при заседване (редовете са разделени със знака ¦);
    // R - скок към живия край и дали след него картината тръгна. Пише се на заден план и не пречи на видеото.

    private static final Object JOURNAL_LOCK = new Object();
    private static final long JOURNAL_MAX_BYTES = 240L * 1024;       // над това най-старото се изтрива
    private static final int JOURNAL_KEEP = 800;                     // толкова най-нови реда остават
    private static final long JOURNAL_MAX_AGE = 30L * 24 * 3600 * 1000; // по-старо от 30 дни се изтрива
    private static boolean journalPruned;

    private String journalSite() {
        TvChan c = tvCur;
        if (c == null || c.srcs.isEmpty()) return "";
        int i = tvSrcNowIdx();
        if (i < 0 || i >= c.srcs.size()) i = 0;
        return c.srcs.get(i).site;
    }

    private void journal(String type, long ms, String text, boolean ram) {
        TvChan c = tvCur;
        boolean watching = tvMode && c != null;
        journalLine(type, ms, watching ? c.name : "", watching ? journalSite() : "", text, ram);
    }

    private void journalAt(String type, long ms, String chan, String site, String text) {
        journalLine(type, ms, chan, site, text, false);
    }

    private static String journalClean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ');
    }

    private void journalLine(final String type, final long ms, String chan, String site, String text,
                             final boolean ram) {
        final long when = System.currentTimeMillis();
        final String c = journalClean(chan), s = journalClean(site), t = journalClean(text);
        bg(new Runnable() {
            @Override
            public void run() {
                String full = t;
                if (ram) {
                    try {
                        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                        ((ActivityManager) getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
                        full = t + " · RAM своб. " + (mi.availMem / 1048576L) + " МБ" + (mi.lowMemory ? " (МАЛКО)" : "");
                    } catch (Throwable ignored) {
                        // без памет в реда
                    }
                }
                writeJournal(when + "\t" + type + "\t" + ms + "\t" + c + "\t" + s + "\t" + full);
            }
        });
    }

    // Само докато се държи JOURNAL_LOCK.
    private ArrayList<String> journalLinesLocked() {
        ArrayList<String> out = new ArrayList<>();
        try {
            File f = new File(getFilesDir(), "stream-journal.txt");
            if (f.exists()) {
                for (String l : readAll(new java.io.FileInputStream(f)).split("\n")) {
                    if (!l.isEmpty()) out.add(l);
                }
            }
        } catch (Throwable ignored) {
            // повреден запис: започва се отначало
        }
        return out;
    }

    private void writeJournal(String line) {
        try {
            synchronized (JOURNAL_LOCK) {
                File f = new File(getFilesDir(), "stream-journal.txt");
                // Първият запис след пускане на приложението чисти и по възраст; иначе - само по размер.
                boolean age = !journalPruned && f.length() > 0;
                journalPruned = true;
                if (age || f.length() > JOURNAL_MAX_BYTES) {
                    ArrayList<String> all = journalLinesLocked();
                    long oldest = System.currentTimeMillis() - JOURNAL_MAX_AGE;
                    // От най-новия към най-стария: остават до JOURNAL_KEEP реда и до 3/4 от най-големия размер,
                    // за да не се подрязва при всеки нов запис, когато снимките са дълги.
                    ArrayList<String> keep = new ArrayList<>();
                    long bytes = 0;
                    for (int i = all.size() - 1; i >= 0 && keep.size() < JOURNAL_KEEP; i--) {
                        String l = all.get(i);
                        int tab = l.indexOf('\t');
                        try {
                            if (tab > 0 && Long.parseLong(l.substring(0, tab)) < oldest) continue;
                        } catch (NumberFormatException ignored) {
                            continue; // повреден ред
                        }
                        bytes += l.getBytes(java.nio.charset.StandardCharsets.UTF_8).length + 1;
                        if (bytes > JOURNAL_MAX_BYTES / 4 * 3) break;
                        keep.add(l);
                    }
                    StringBuilder sb = new StringBuilder();
                    for (int i = keep.size() - 1; i >= 0; i--) sb.append(keep.get(i)).append('\n');
                    FileOutputStream fo = new FileOutputStream(f);
                    fo.write(sb.toString().getBytes("UTF-8"));
                    fo.close();
                }
                FileOutputStream fo = new FileOutputStream(f, true);
                fo.write((line + "\n").getBytes("UTF-8"));
                fo.close();
            }
        } catch (Throwable ignored) {
            // дневникът не бива да пречи на нищо
        }
    }

    private String journalBuf() {
        try {
            if (player != null) {
                return "в буфера " + Math.max(0, player.getBufferedPosition() - player.getCurrentPosition()) / 1000 + " сек";
            }
        } catch (Throwable ignored) {
            // без буфер в реда
        }
        return "";
    }

    @androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
    private String journalBps() {
        try {
            long bps = androidx.media3.exoplayer.upstream.DefaultBandwidthMeter.getSingletonInstance(this).getBitrateEstimate();
            if (bps > 0) return "скорост " + String.format(Locale.US, "%.1f", bps / 1e6) + " Мбит/с";
        } catch (Throwable ignored) {
            // без скорост в реда
        }
        return "";
    }

    private String journalPlayer() {
        String a = journalBuf(), b = journalBps();
        return a.isEmpty() ? b : b.isEmpty() ? a : a + " · " + b;
    }

    private long tvBufAt;       // от кога буферира плеърът (0 = не буферира)
    private String tvBufInfo = "";
    private long tvStartAt;     // кога потребителят е пуснал канала (за времето до първата картина)

    private static String journalDur(long ms) {
        if (ms < 1000) return "0," + (ms / 100) + " сек";
        long s = Math.round(ms / 1000.0);
        if (s < 60) return s + " сек";
        return (s / 60) + " мин " + (s % 60) + " сек";
    }

    private static String journalCut(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n - 1) + "…";
    }

    private void showJournal() {
        bg(new Runnable() {
            @Override
            public void run() {
                final ArrayList<String[]> rows = new ArrayList<>();
                synchronized (JOURNAL_LOCK) {
                    for (String l : journalLinesLocked()) {
                        String[] p = l.split("\t", 6);
                        if (p.length == 6) rows.add(p);
                    }
                }
                final String sum = journalSummary(rows);
                final String last = journalLast(rows, 10);
                final String snaps = journalSnapshots(rows, 2);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing()) journalDialog(sum, last, snaps);
                    }
                });
            }
        });
    }

    private String journalSummary(ArrayList<String[]> rows) {
        long from = System.currentTimeMillis() - 7L * 24 * 3600 * 1000;
        int b = 0, d = 0, f = 0, n = 0, t = 0, p = 0, pv = 0, v = 0, w = 0, used = 0;
        int rOk = 0, rNo = 0, rWin = 0;
        long bSum = 0, bMax = 0, tMax = 0, pMax = 0, pvMax = 0, vMax = 0, wSum = 0;
        HashMap<String, Integer> sites = new HashMap<>();
        int[] hours = new int[24];
        java.util.Calendar cal = java.util.Calendar.getInstance();
        for (String[] r : rows) {
            long when, ms;
            try {
                when = Long.parseLong(r[0]);
                ms = Long.parseLong(r[2]);
            } catch (NumberFormatException e) {
                continue;
            }
            if (when < from) continue;
            used++;
            String type = r[1];
            if (type.equals("B") || type.equals("D")) {
                if (type.equals("B")) {
                    b++;
                    bSum += ms;
                    bMax = Math.max(bMax, ms);
                } else {
                    d++;
                }
                String site = r[4].isEmpty() ? "?" : r[4];
                Integer old = sites.get(site);
                sites.put(site, old == null ? 1 : old + 1);
                cal.setTimeInMillis(when);
                hours[cal.get(java.util.Calendar.HOUR_OF_DAY)]++;
            } else if (type.equals("W")) {
                w++;
                wSum += ms;
            } else if (type.equals("F")) {
                f++;
            } else if (type.equals("N")) {
                n++;
            } else if (type.equals("T")) {
                t++;
                tMax = Math.max(tMax, ms);
            } else if (type.equals("P")) {
                p++;
                pMax = Math.max(pMax, ms);
                if (r[5].contains("при гледане")) {
                    pv++;
                    pvMax = Math.max(pvMax, ms);
                }
            } else if (type.equals("V")) {
                v++;
                vMax = Math.max(vMax, ms);
            } else if (type.equals("R")) {
                if (r[5].startsWith("тръгна")) rOk++;
                else if (r[5].startsWith("не тръгна")) rNo++;
                else rWin++;
            }
        }
        if (used == 0) return "Още няма записани събития. Дневникът се пълни, докато гледаш.";
        StringBuilder s = new StringBuilder();
        s.append("Последните 7 дни\n");
        s.append("Спирания, които се оправиха сами: ").append(b);
        if (b > 0) s.append(" (общо ").append(journalDur(bSum)).append(", най-дългото ").append(journalDur(bMax)).append(')');
        if (w > 0) s.append("\nПрекъсвания от сайта, изчакани без ново търсене: ").append(w).append(" (общо ").append(journalDur(wSum)).append(')');
        s.append("\nКартината заседна и се смени потокът: ").append(d);
        if (rOk + rNo > 0) {
            s.append("\nСкок към живия край при заседване: тръгна ").append(rOk).append(", не тръгна ").append(rNo);
        }
        if (rWin > 0) s.append("\nГрешка „изостанал от живия край“: ").append(rWin).append(" (лекувана със скок)");
        s.append("\nОпити, които не тръгнаха: ").append(f);
        s.append("\nХванати нови потоци: ").append(n);
        s.append("\nБавни стартове (над 5 сек): ").append(t);
        if (t > 0) s.append(", най-бавният ").append(journalDur(tMax));
        ArrayList<Map.Entry<String, Integer>> top = new ArrayList<>(sites.entrySet());
        Collections.sort(top, new java.util.Comparator<Map.Entry<String, Integer>>() {
            @Override
            public int compare(Map.Entry<String, Integer> x, Map.Entry<String, Integer> y) {
                return y.getValue() - x.getValue();
            }
        });
        if (!top.isEmpty()) {
            s.append("\n\nПо сайт: ");
            for (int i = 0; i < top.size() && i < 4; i++) {
                if (i > 0) s.append("  ·  ");
                s.append(top.get(i).getKey()).append(' ').append(top.get(i).getValue());
            }
            s.append("\nПо час: ");
            boolean firstH = true;
            boolean[] taken = new boolean[24];
            for (int k = 0; k < 4; k++) {
                int best = -1;
                for (int h = 0; h < 24; h++) {
                    if (!taken[h] && hours[h] > 0 && (best < 0 || hours[h] > hours[best])) best = h;
                }
                if (best < 0) break;
                taken[best] = true;
                if (!firstH) s.append("  ·  ");
                firstH = false;
                s.append(String.format(Locale.US, "%02d:00", best)).append(" – ").append(hours[best]);
            }
        }
        s.append("\n\nПрограма: ").append(p).append(" четения");
        if (p > 0) s.append(", най-дългото ").append(journalDur(pMax));
        s.append("\nОт тях при гледане: ").append(pv);
        if (pv > 0) s.append(", най-дългото ").append(journalDur(pvMax));
        s.append("\nЗапис на каналите над 50 мс: ").append(v);
        if (v > 0) s.append(", най-дългият ").append(journalDur(vMax));
        return s.toString();
    }

    private String journalLast(ArrayList<String[]> all, int count) {
        // Снимките на плеъра са дълги: те се показват отделно (journalSnapshots).
        ArrayList<String[]> rows = new ArrayList<>();
        for (String[] r : all) {
            if (!r[1].equals("S")) rows.add(r);
        }
        StringBuilder s = new StringBuilder();
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("dd.MM HH:mm:ss", Locale.US);
        for (int i = Math.max(0, rows.size() - count); i < rows.size(); i++) {
            String[] r = rows.get(i);
            long when;
            try {
                when = Long.parseLong(r[0]);
            } catch (NumberFormatException e) {
                continue;
            }
            String type = r[1];
            String label = type.equals("B") ? "спря" : type.equals("D") ? "смяна" : type.equals("F") ? "не тръгна"
                    : type.equals("N") ? "нов поток" : type.equals("T") ? "бавен старт" : type.equals("P") ? "програма"
                    : type.equals("V") ? "запис" : type.equals("R") ? "скок" : type.equals("W") ? "изчакване" : type;
            s.append(fmt.format(new java.util.Date(when))).append("  ").append(label);
            if (!r[2].equals("0")) {
                try {
                    s.append(' ').append(journalDur(Long.parseLong(r[2])));
                } catch (NumberFormatException ignored) {
                    // без време
                }
            }
            if (!r[3].isEmpty()) s.append("  ").append(r[3]);
            if (!r[4].isEmpty()) s.append(" (").append(r[4]).append(')');
            if (!r[5].isEmpty()) s.append("  ").append(journalCut(r[5], 100));
            s.append('\n');
        }
        return s.length() == 0 ? "Няма." : s.toString();
    }

    // Последните снимки на плеъра при заседване, най-новата първа.
    private String journalSnapshots(ArrayList<String[]> rows, int count) {
        StringBuilder s = new StringBuilder();
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("dd.MM HH:mm:ss", Locale.US);
        int shown = 0;
        for (int i = rows.size() - 1; i >= 0 && shown < count; i--) {
            String[] r = rows.get(i);
            if (!r[1].equals("S")) continue;
            long when;
            try {
                when = Long.parseLong(r[0]);
            } catch (NumberFormatException e) {
                continue;
            }
            shown++;
            s.append(fmt.format(new java.util.Date(when)));
            if (!r[3].isEmpty()) s.append("  ").append(r[3]);
            if (!r[4].isEmpty()) s.append(" (").append(r[4]).append(')');
            s.append('\n').append(r[5].replace("¦", "\n")).append("\n\n");
        }
        return s.toString().trim();
    }

    private void journalDialog(String summary, String last, String snaps) {
        journalDialog(summary, last, snaps, false);
    }

    private void journalDialog(String summary, String last, String snaps, boolean detailed) {
        LinearLayout card = tvCard("Дневник на потоците",
                detailed ? "Технически подробности · ↑ ↓ за превъртане" : "Прекъсвания и възстановяване през последните 7 дни");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        String overview = summary;
        if (!detailed) {
            String[] lines = summary.split("\n");
            StringBuilder compact = new StringBuilder();
            for (int i = 0; i < Math.min(3, lines.length); i++) compact.append(lines[i]).append("\n\n");
            overview = compact.toString().trim();
        }
        box.addView(text(overview, detailed ? 20 : 23, TvTheme.TEXT, tfMedium, false), lp(MP, WC));
        if (detailed) {
            box.addView(text("Последни събития", 22, TvTheme.BLUE_LIGHT, tfCondBold, true), lpTopW(MP, WC, u(18)));
            box.addView(text(last, 16, TvTheme.MUTED, tfMedium, false), lpTopW(MP, WC, u(8)));
        }
        if (detailed && !snaps.isEmpty()) {
            box.addView(text("Снимки при заседване (най-новата първа)", 22, T_SKY2, tfCondBold, true), lpTopW(MP, WC, u(18)));
            box.addView(text(snaps, 15, T_TEXT2, tfMedium, false), lpTopW(MP, WC, u(8)));
        }
        View text = tvLongText(card, box, 820, detailed ? 400 : 220, 18);
        card.addView(tvChoice(null, detailed ? "Назад към обобщението" : "Последни събития и подробности", null, 0, () -> {
            tvDialogClose(); journalDialog(summary, last, snaps, !detailed);
        }), lpTopW(MP, u(56), u(14)));
        View close = tvChoice(null, "Затвори", null, 1, this::tvDialogClose);
        card.addView(close, lpTopW(MP, u(62), u(14)));
        card.addView(tvChoice(null, "Изчисти дневника", null, 2, new Runnable() {
            @Override
            public void run() {
                synchronized (JOURNAL_LOCK) {
                    new File(getFilesDir(), "stream-journal.txt").delete();
                }
                tvDialogClose();
                Toast.makeText(MainActivity.this, "Дневникът е изчистен.", Toast.LENGTH_SHORT).show();
            }
        }), lpTopW(MP, u(62), u(10)));
        tvDialogShow(card, 900, text.isFocusable() ? text : close);
    }

    // ---------- Запис на неочаквано затваряне ----------

    // При неочаквано затваряне записва причината, за да я покажем следващия път.
    private void installCrashLogger() {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                try {
                    // Чакащите записи се довършват, после се записва причината (веднага, без опашка).
                    IO.shutdown();
                    IO.awaitTermination(700, TimeUnit.MILLISECONDS);
                } catch (Throwable ignored) {
                }
                try {
                    writeEvent(System.currentTimeMillis(), "ГРЕШКА: " + e);
                } catch (Throwable ignored) {
                }
                try {
                    java.io.StringWriter sw = new java.io.StringWriter();
                    e.printStackTrace(new java.io.PrintWriter(sw));
                    String txt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                            .format(new java.util.Date()) + "  v" + installedName() + "\n" + sw;
                    FileOutputStream fo = new FileOutputStream(new File(getFilesDir(), "crash.txt"));
                    fo.write(txt.getBytes("UTF-8"));
                    fo.close();
                } catch (Throwable ignored) {
                }
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
    }

    private void showLastCrash() {
        File f = new File(getFilesDir(), "crash.txt");
        if (!f.exists()) return;
        String txt = "";
        try {
            txt = readAll(new java.io.FileInputStream(f));
        } catch (Exception ignored) {
        }
        f.delete();
        if (txt.isEmpty() || isFinishing()) return;
        if (txt.length() > 1100) txt = txt.substring(0, 1100);
        showInfo("Приложението се затвори неочаквано",
                "Приложението спря неочаквано. Причина:\n\n" + txt);
    }

    // ---------- Настройки от текстов файл ----------

    private void useDefaultSites() {
        sites.clear();
        for (String[] s : DEFAULT_SITES) sites.add(s);
    }

    private static String readAll(InputStream in) throws java.io.IOException {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) {
            bo.write(buf, 0, n);
            if (bo.size() > 500000) break;
        }
        in.close();
        return bo.toString("UTF-8");
    }

    private void fetchConfig() {
        if (CONFIG_URL.isEmpty()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(CONFIG_URL).openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(8000);
                    if (c.getResponseCode() != 200) return;
                    final String text = readAll(c.getInputStream());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            prefs.edit().putString("config", text).apply();
                            applyConfig(text);
                        }
                    });
                } catch (Exception ignored) {
                    // няма връзка: остават последните запазени настройки
                }
            }
        }).start();
    }

    private void applyConfig(String text) {
        ArrayList<String[]> newSites = new ArrayList<>();
        cfgBlocked.clear();
        cfgAllowed.clear();
        for (String raw : text.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int i = line.indexOf(':');
            if (i < 0) continue;
            String key = line.substring(0, i).trim().toLowerCase(Locale.ROOT);
            String val = line.substring(i + 1).trim();
            if (key.equals("site")) {
                String[] p = val.split("\\|");
                if (p.length >= 2) {
                    String name = p[0].trim();
                    String url = p[1].trim();
                    String mode = p.length >= 3 ? p[2].trim().toLowerCase(Locale.ROOT) : "";
                    String group = p.length >= 4 ? p[3].trim() : "";
                    if (!name.isEmpty() && url.startsWith("http")) {
                        newSites.add(new String[]{name, url, mode, group});
                    }
                }
            } else if (key.equals("block")) {
                if (!val.isEmpty()) cfgBlocked.add(val.toLowerCase(Locale.ROOT));
            } else if (key.equals("allow")) {
                if (!val.isEmpty()) cfgAllowed.add(val.toLowerCase(Locale.ROOT));
            }
        }
        if (newSites.isEmpty()) {
            useDefaultSites();
        } else {
            sites.clear();
            sites.addAll(newSites);
        }
        blockCache.clear();
        fillMenu();
    }

    // ---------- Меню ----------

    private String[] findSite(String url, String name) {
        for (String[] s : sites) {
            if (s[1].equals(url)) return s;
        }
        // Последният адрес може да е вътрешна страница (резултати, филм): отваряме сайта му.
        String h = hostOf(url);
        for (String[] s : sites) {
            if (hostOf(s[1]).equals(h)) return s;
        }
        return new String[]{name, url, "", ""};
    }

    private static String hostOf(String url) {
        String h = Uri.parse(url).getHost();
        return h == null ? url : stripWww(h);
    }

    private static String initial(String name) {
        return name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private String installedName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    @SuppressWarnings("deprecation")
    private int installedCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private LinearLayout newRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        return row;
    }

    // ---------- Нов вид: мерна единица, шрифтове, иконки ----------

    // Макетът е чертан на 1600x900 "единици". U са пикселите за една единица, така че
    // менюто изглежда еднакво на всеки телевизор (720p, 1080p, 4K).
    private float U = 1f;
    private final Typeface tfCondBold = TvTheme.font(true), tfMedium = TvTheme.font(false);

    private static final int IC_CHIP = 0, IC_DB = 1, IC_MOON = 2, IC_CHECK = 3, IC_PLAY = 4,
            IC_CLOCK = 5, IC_REFRESH = 6, IC_TRASH = 7, IC_SPARK = 8, IC_PULSE = 9, IC_POWER = 10,
            IC_TV = 11, IC_FILM = 12, IC_RADIO = 13, IC_SEARCH = 14, IC_MONITOR = 15,
            IC_CURSOR = 16, IC_BARS = 17, IC_SHIELD = 18, IC_DOWN = 19, IC_SLIDERS = 20,
            IC_STAR = 21, IC_GRID = 22, IC_DICE = 23, IC_PLUS = 24, IC_HOME = 25, IC_PAUSE = 26, IC_PREVIOUS = 27, IC_NEXT = 28;

    // Иконка, нарисувана с няколко линии (без файлове). Координатите са на мрежа 24x24.
    private static class IconView extends View {
        private int kind;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final Path path2 = new Path();
        private final RectF rf = new RectF();

        IconView(Context c, int kind, int color) {
            super(c);
            this.kind = kind;
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        void show(int value) { if (kind != value) { kind = value; invalidate(); } }

        private void line(Canvas c, float x1, float y1, float x2, float y2) {
            c.drawLine(x1, y1, x2, y2, p);
        }

        private void poly(Canvas c, boolean close, float... xy) {
            path.reset();
            path.moveTo(xy[0], xy[1]);
            for (int i = 2; i + 1 < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
            if (close) path.close();
            c.drawPath(path, p);
        }

        private void rect(Canvas c, float l, float t, float r, float b, float rad) {
            rf.set(l, t, r, b);
            c.drawRoundRect(rf, rad, rad, p);
        }

        private void arc(Canvas c, float l, float t, float r, float b, float start, float sweep) {
            rf.set(l, t, r, b);
            c.drawArc(rf, start, sweep, false, p);
        }

        @Override
        protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight()) / 24f;
            if (s <= 0) return;
            c.save();
            c.scale(s, s);
            switch (kind) {
                case IC_CHIP:
                    rect(c, 6, 6, 18, 18, 2);
                    line(c, 9, 2, 9, 5);
                    line(c, 15, 2, 15, 5);
                    line(c, 9, 19, 9, 22);
                    line(c, 15, 19, 15, 22);
                    line(c, 2, 9, 5, 9);
                    line(c, 2, 15, 5, 15);
                    line(c, 19, 9, 22, 9);
                    line(c, 19, 15, 22, 15);
                    break;
                case IC_DB:
                    rf.set(5, 3, 19, 9);
                    c.drawOval(rf, p);
                    arc(c, 5, 9, 19, 15, 0, 180);
                    arc(c, 5, 15, 19, 21, 0, 180);
                    line(c, 5, 6, 5, 18);
                    line(c, 19, 6, 19, 18);
                    break;
                case IC_MOON:
                    path.reset();
                    path.addCircle(12, 12, 8, Path.Direction.CW);
                    path2.reset();
                    path2.addCircle(16.5f, 8.5f, 7f, Path.Direction.CW);
                    if (path.op(path2, Path.Op.DIFFERENCE)) c.drawPath(path, p);
                    break;
                case IC_CHECK:
                    poly(c, false, 5, 12.5f, 9.5f, 17, 19, 7.5f);
                    break;
                case IC_PLAY:
                    p.setStyle(Paint.Style.FILL_AND_STROKE);
                    poly(c, true, 7.5f, 4.5f, 7.5f, 19.5f, 19.5f, 12);
                    p.setStyle(Paint.Style.STROKE);
                    break;
                case IC_CLOCK:
                    c.drawCircle(12, 12, 9, p);
                    poly(c, false, 12, 7, 12, 12, 15, 14);
                    break;
                case IC_REFRESH:
                    arc(c, 4, 4, 20, 20, -35, 300);
                    poly(c, false, 20, 4, 20, 9, 15, 9);
                    break;
                case IC_TRASH:
                    line(c, 4, 7, 20, 7);
                    poly(c, false, 9, 7, 9, 4.5f, 15, 4.5f, 15, 7);
                    poly(c, false, 6.5f, 7, 7.4f, 19.5f, 16.6f, 19.5f, 17.5f, 7);
                    break;
                case IC_SPARK:
                    poly(c, true, 12, 3, 13.8f, 8.2f, 19, 10, 13.8f, 11.8f, 12, 17, 10.2f, 11.8f,
                            5, 10, 10.2f, 8.2f);
                    break;
                case IC_PULSE:
                    poly(c, false, 3, 12, 7, 12, 9.5f, 6, 13.5f, 18, 16, 12, 21, 12);
                    break;
                case IC_POWER:
                    line(c, 12, 3.5f, 12, 11.5f);
                    arc(c, 4.5f, 4.5f, 19.5f, 19.5f, -60, 300);
                    break;
                case IC_TV:
                    rect(c, 3, 5, 21, 17, 2);
                    line(c, 9, 21, 15, 21);
                    break;
                case IC_FILM:
                    rect(c, 3, 4, 21, 20, 2);
                    line(c, 3, 9, 21, 9);
                    line(c, 3, 15, 21, 15);
                    line(c, 8, 4, 8, 20);
                    line(c, 16, 4, 16, 20);
                    break;
                case IC_RADIO:
                    rect(c, 3, 9, 21, 20, 2);
                    line(c, 7, 9, 17, 4);
                    c.drawCircle(9, 14.5f, 2, p);
                    line(c, 14, 13, 18, 13);
                    line(c, 14, 16, 18, 16);
                    break;
                case IC_SEARCH:
                    c.drawCircle(11, 11, 6.5f, p);
                    line(c, 16, 16, 20.5f, 20.5f);
                    break;
                case IC_MONITOR:
                    rect(c, 3, 4, 21, 16, 2);
                    line(c, 8, 20, 16, 20);
                    line(c, 12, 16, 12, 20);
                    break;
                case IC_CURSOR:
                    poly(c, true, 6, 3, 18, 12, 12.8f, 13.2f, 16, 20, 13, 21.2f, 9.8f, 14.4f,
                            6, 18);
                    break;
                case IC_BARS:
                    line(c, 5, 20, 5, 10);
                    line(c, 12, 20, 12, 4);
                    line(c, 19, 20, 19, 13);
                    break;
                case IC_SHIELD:
                    path.reset();
                    path.moveTo(12, 3);
                    path.lineTo(20, 6);
                    path.lineTo(20, 11);
                    path.quadTo(20, 17, 12, 21);
                    path.quadTo(4, 17, 4, 11);
                    path.lineTo(4, 6);
                    path.close();
                    c.drawPath(path, p);
                    poly(c, false, 9, 12, 11, 14, 15, 10);
                    break;
                case IC_SLIDERS:
                    line(c, 4, 7, 20, 7);
                    line(c, 4, 12, 20, 12);
                    line(c, 4, 17, 20, 17);
                    c.drawCircle(9, 7, 2.2f, p);
                    c.drawCircle(15, 12, 2.2f, p);
                    c.drawCircle(8, 17, 2.2f, p);
                    break;
                case IC_DOWN:
                    line(c, 12, 4, 12, 15);
                    poly(c, false, 7, 11, 12, 16, 17, 11);
                    line(c, 5, 20, 19, 20);
                    break;
                case IC_STAR:
                    p.setStyle(Paint.Style.FILL_AND_STROKE);
                    p.setStrokeWidth(1f);
                    starPath(path);
                    c.drawPath(path, p);
                    p.setStrokeWidth(2f);
                    p.setStyle(Paint.Style.STROKE);
                    break;
                case IC_GRID:
                    rect(c, 4, 4, 10.5f, 10.5f, 1.6f);
                    rect(c, 13.5f, 4, 20, 10.5f, 1.6f);
                    rect(c, 4, 13.5f, 10.5f, 20, 1.6f);
                    rect(c, 13.5f, 13.5f, 20, 20, 1.6f);
                    break;
                case IC_DICE:
                    rect(c, 4, 4, 20, 20, 3.5f);
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(9, 9, 1.3f, p);
                    c.drawCircle(15, 9, 1.3f, p);
                    c.drawCircle(9, 15, 1.3f, p);
                    c.drawCircle(15, 15, 1.3f, p);
                    p.setStyle(Paint.Style.STROKE);
                    break;
                case IC_PAUSE:
                    p.setStrokeWidth(4f);
                    line(c, 8, 6, 8, 18);
                    line(c, 16, 6, 16, 18);
                    p.setStrokeWidth(2f);
                    break;
                case IC_PREVIOUS:
                case IC_NEXT:
                    if (kind == IC_PREVIOUS) c.scale(-1, 1, 12, 12);
                    p.setStyle(Paint.Style.FILL_AND_STROKE);
                    poly(c, true, 5.5f, 5.5f, 5.5f, 18.5f, 15.5f, 12);
                    p.setStyle(Paint.Style.STROKE);
                    line(c, 19, 5.5f, 19, 18.5f);
                    break;
                case IC_PLUS:
                    line(c, 12, 5, 12, 19);
                    line(c, 5, 12, 19, 12);
                    break;
                case IC_HOME:
                    poly(c, false, 4, 11.5f, 12, 4, 20, 11.5f);
                    poly(c, false, 6.5f, 10, 6.5f, 19.5f, 17.5f, 19.5f, 17.5f, 10);
                    poly(c, false, 10, 19.5f, 10, 14.5f, 14, 14.5f, 14, 19.5f);
                    break;
                default:
                    break;
            }
            c.restore();
        }
    }

    private int u(float units) {
        return Math.round(units * U);
    }

    private void ts(TextView t, float units) {
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, units * U);
    }

    private TextView text(String s, float sizeUnits, int color, Typeface tf, boolean oneLine) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        ts(t, sizeUnits);
        t.setTypeface(tf);
        if (oneLine) {
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
        }
        return t;
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private String freeMemText() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return (mi.availMem / 1048576L) + " МБ";
        } catch (Exception e) {
            return "-";
        }
    }

    private TextView capCache;
    private boolean versionOk;
    private View firstTile;

    // Само заглавната лента се прави наново (например когато се намери нова версия).
    private void refreshHeader() {
        if (appBar != null) appBar.setSection(appSection);
    }

    // ---------- Цветове и икони по вид сайтове ----------

    private static int family(String group) {
        String g = group.toLowerCase(Locale.forLanguageTag("bg"));
        if (g.contains("телев") || g.equals("тв") || g.contains("tv")) return 0;
        if (g.contains("филм") || g.contains("кино")) return 1;
        if (g.contains("радио")) return 2;
        return 3;
    }

    private static String groupOf(String[] s) {
        return (s.length > 3 && !s[3].isEmpty()) ? s[3] : "Сайтове";
    }

    // ---------- Плочки, панели и бутони ----------

    // Иконата на сайт: от паметта, от файл или от мрежата. Докато я няма, връща null, а waiter
    // се рисува пак, когато дойде. Сваля се веднъж и се пази във файловете на приложението (не в кеша).
    private final HashMap<String, ArrayList<View>> iconWaiters = new HashMap<>();
    private final HashMap<String, Long> iconMissing = new HashMap<>(); // кога не е дошла
    private static final ThreadPoolExecutor SITE_NET = new ThreadPoolExecutor(3, 3, 20, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), lowPriority("tvs-sites"));
    static { SITE_NET.allowCoreThreadTimeOut(true); }

    private Bitmap siteIcon(final String host, View waiter) {
        Bitmap hit = ICONS.get(host);
        if (hit != null) return hit;
        Long failed = iconMissing.get(host);
        if (failed != null && SystemClock.uptimeMillis() - failed < 5 * 60000) return null;
        ArrayList<View> waiting = iconWaiters.get(host);
        if (waiting != null) {
            if (!waiting.contains(waiter)) waiting.add(waiter);
            return null;
        }
        iconWaiters.put(host, new ArrayList<>(Collections.singletonList(waiter)));
        SITE_NET.execute(() -> {
            final Bitmap icon = readSiteIcon(host);
            ui.post(() -> {
                ArrayList<View> views = iconWaiters.remove(host);
                if (icon == null) { iconMissing.put(host, SystemClock.uptimeMillis()); return; }
                ICONS.put(host, icon);
                if (views != null) for (View v : views) v.invalidate();
            });
        });
        return null;
    }

    private Bitmap readSiteIcon(String host) {
        File file = new File(new File(getFilesDir(), "icons"), host + ".png");
        try {
            Bitmap saved = file.exists() ? BitmapFactory.decodeFile(file.getAbsolutePath()) : null;
            if (saved != null) return saved;
            byte[] data = siteBytes("https://www.google.com/s2/favicons?domain=" + Uri.encode(host) + "&sz=128", 400000);
            Bitmap icon = BitmapFactory.decodeByteArray(data, 0, data.length);
            if (icon != null) {
                file.getParentFile().mkdirs();
                try (FileOutputStream out = new FileOutputStream(file)) { out.write(data); }
            }
            return icon;
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    // Малък отговор от мрежата; само от фонова нишка.
    private static byte[] siteBytes(String address, int limit) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        try {
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "TVSites");
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            java.io.ByteArrayOutputStream result = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            try (InputStream in = c.getInputStream()) { while ((n = in.read(buffer)) > 0 && result.size() < limit) result.write(buffer, 0, n); }
            return result.toByteArray();
        } finally {
            c.disconnect();
        }
    }

    // Рисува картите на радиостанциите и на сайтовете.
    private ModuleBrowser tiles;
    private ModuleBrowser tiles() {
        if (tiles == null) tiles = new ModuleBrowser(this::siteIcon);
        return tiles;
    }

    private static long parseLong(String s) {
        try {
            return Long.parseLong(s);
        } catch (Exception e) {
            return 0;
        }
    }

    private TextView cacheSub;
    private TextView autoSub;

    private String autoSubText() {
        return autoCacheOn() ? "Включено, над 200 МБ" : "Изключено";
    }

    // ---------- Обединен каталог с филми ----------
    private MovieStore movieStore;
    private MovieBrowser movieBrowser;
    private final MovieBrowser.State movieState=new MovieBrowser.State();
    private MovieCatalog.Movie movieActive;
    private final ArrayList<MovieCatalog.Entry> moviePlan=new ArrayList<>();
    private int movieSourceIndex,movieGeneration;
    private boolean movieReady,movieEnded;
    private MovieHistory movieHistory;
    private long movieResume;
    private MovieResolver movieResolver;
    private MovieSitePlayer movieSitePlayer;
    private boolean movieOriginal,movieUseSite;
    private MovieResolver.Stream movieStream;
    private FrameLayout movieLoading;
    private TextView movieLoadingInfo;
    private long movieDeadline;
    private androidx.media3.ui.SubtitleView movieSubtitles;

    private void movieInit() {
        if (movieStore == null) movieStore = new MovieStore(this, this::movieCatalogChanged);
        if (movieHistory == null) movieHistory = new MovieHistory(prefs);
    }

    private void fillMoviesPage() {
        movieInit();
        menu.setPadding(0, u(98), 0, u(30));
        int height = root.getHeight() > 0 ? root.getHeight() : getResources().getDisplayMetrics().heightPixels;
        movieBrowser = new MovieBrowser(this, U, height - u(98 + 72 + 30), movieState, movieStore, movieHistory, new MovieBrowser.Actions() {
            @Override public void open(MovieCatalog.Movie movie, int language) { movieDetails(movie, language); }
            @Override public void hold(MovieHistory.Recent recent) { movieRecentOptions(recent); }
            @Override public void choose(String title, List<String> labels, int selected, MovieBrowser.Pick pick) { tvChoose(title, null, labels, selected, pick); }
            @Override public void search(String text, MovieBrowser.Typed typed) {
                tvAskText("Търсене", "Заглавие на филм или сериал, на български или в оригинал.", "Заглавие", text, InputType.TYPE_CLASS_TEXT, "Търси", value -> { typed.typed(value); return true; });
            }
        });
        menu.addView(movieBrowser, lp(MP, WC));
        firstTile = movieBrowser.first();
    }

    private void movieCatalogChanged() {
        if (!isFinishing() && appSection == SECTION_MOVIES && movieBrowser != null && movieActive == null) movieBrowser.refresh();
    }

    private void movieRecentOptions(final MovieHistory.Recent recent) {
        tvChoose(recent.movie.title(), recent.label(), Arrays.asList("Отвори", "Махни от „Продължи гледането“"), 0, i -> {
            if (i == 0) { movieDetails(recent.movie, 0); return; }
            movieHistory.forget(recent.movie);
            if (movieBrowser != null) movieBrowser.showHistory();
            if (homeShown()) homeMovies();
        });
    }

    // ---- страницата на един филм или сериал ----

    private MoviePage moviePage;            // отворената страница
    private MovieCatalog.Movie movieShown;  // какво показва тя
    private int movieLanguage, movieSeason;
    private boolean movieDetailsReady, moviePlaySoon;

    private void movieDetails(MovieCatalog.Movie movie, int language) {
        movieInit();
        final MoviePage page = new MoviePage(this, U, movie.main().series, movieHistory, new MoviePage.Actions() {
            @Override public void play() { moviePlay(); }
            @Override public void restart() { movieStart(movieShown, movieVersions(movieShown), 0); }
            @Override public void sources() { movieChooseSource(movieShown); }
            @Override public void season(int number) { movieOpenSeason(number, null); }
            @Override public void episode(MovieEpisodes.Choice c) { movieStart(c.movie, c.movie.sources, movieHistory.position(c.movie)); }
            @Override public void episodeOptions(MovieEpisodes.Choice c) { movieEpisodeOptions(c); }
        });
        showCover(page, false);
        moviePage = page; movieShown = movie; movieLanguage = language; movieDetailsReady = moviePlaySoon = false;
        movieShowPage("Зареждане на описанието и източниците…");
        if (movie.main().series) page.setEpisodes(null, null);
        page.focusPlay();
        movieStore.details(movie, updated -> {
            if (moviePage != page) return;
            movieShown = updated; movieDetailsReady = true;
            if (updated.main().series) {
                java.util.SortedSet<Integer> seasons = movieSeasons();
                org.json.JSONObject last = movieHistory.last(updated);
                int season = last == null ? Integer.MIN_VALUE : last.optInt("season", -1);
                if (!seasons.contains(season)) { season = seasons.isEmpty() ? -1 : seasons.last(); for (int n : seasons) if (n > 0) { season = n; break; } }
                movieOpenSeason(season, last == null ? null : last.optString("key"));
            }
            movieShowPage("");
            if (moviePlaySoon) moviePlay();
        });
    }

    // Версиите на избрания език, а ако няма такава - всички.
    private int movieSpoken(MovieCatalog.Movie movie) { return movie.versions(movieLanguage).isEmpty() ? MovieCatalog.ALL : movieLanguage; }
    private List<MovieCatalog.Entry> movieVersions(MovieCatalog.Movie movie) { return movie.versions(movieSpoken(movie)); }
    private java.util.SortedSet<Integer> movieSeasons() { return MovieEpisodes.seasons(movieShown, movieSpoken(movieShown)); }
    private List<MovieEpisodes.Choice> movieEpisodes(int season) {
        ArrayList<MovieEpisodes.Choice> out = new ArrayList<>();
        for (MovieEpisodes.Choice c : MovieEpisodes.choices(movieShown, movieSpoken(movieShown))) if (c.season == season) out.add(c);
        return out;
    }

    private void movieShowPage(String note) {
        MovieCatalog.Movie movie = movieShown;
        boolean series = movie.main().series, unlisted = series && movieDetailsReady && movieSeasons().isEmpty();
        long position = series ? 0 : movieHistory.position(movie);
        String label = position >= 30000 ? "▶  Продължи от " + MoviePage.time(position) : "▶  Гледай";
        org.json.JSONObject last = series ? movieHistory.last(movie) : null;
        if (unlisted) label = "▶  Плеърът на сайта";
        else if (last != null) label = last.optBoolean("ended") ? "▶  Следващ епизод" : "▶  Продължи" + (last.optInt("number") > 0 ? " епизод " + last.optInt("number") : "");
        if (note.isEmpty() && unlisted) note = "Сайтът не дава списък с епизоди. Епизодът се избира в неговия плеър.";
        else if (note.isEmpty() && movie.versions(movieLanguage).isEmpty()) note = "Няма версия с избрания език, показани са всички.";
        moviePage.show(movie, label, position >= 30000, series && !unlisted ? 0 : movieVersions(movie).size(), note);
    }

    private void movieOpenSeason(final int season, final String current) {
        final MoviePage page = moviePage;
        movieSeason = season;
        page.setSeasons(movieSeasons(), season);
        List<MovieEpisodes.Choice> list = movieEpisodes(season);
        boolean missing = false;
        for (MovieCatalog.Entry e : movieShown.sources) for (MovieCatalog.SeasonLink link : e.seasons) missing |= link.number == season && !link.loaded;
        page.setEpisodes(list.isEmpty() && missing ? null : list, current);
        if (missing) movieStore.seasonDetails(movieShown, season, updated -> {
            if (moviePage != page) return;
            movieShown = updated;
            if (movieSeason != season) return;
            page.setSeasons(movieSeasons(), season);
            List<MovieEpisodes.Choice> loaded = movieEpisodes(season);
            page.setEpisodes(loaded, current);
            page.setNote(loaded.isEmpty() ? "Епизодите не са достъпни в момента. Опитай пак по-късно или избери друг сезон." : "");
        });
    }

    private void moviePlay() {
        if (!movieDetailsReady) { moviePlaySoon = true; moviePage.setNote("Зарежда се и тръгва…"); return; }
        moviePlaySoon = false;
        MovieCatalog.Movie movie = movieShown;
        if (!movie.main().series || movieSeasons().isEmpty()) { movieStart(movie, movieVersions(movie), movieHistory.position(movie)); return; }
        org.json.JSONObject last = movieHistory.last(movie);
        if (last != null) { movieContinueSeries(movie, last); return; }
        List<MovieEpisodes.Choice> list = movieEpisodes(movieSeason);
        if (list.isEmpty()) moviePage.setNote("Епизодите още се зареждат.");
        else movieStart(list.get(0).movie, list.get(0).movie.sources, movieHistory.position(list.get(0).movie));
    }

    private void movieContinueSeries(MovieCatalog.Movie series, final org.json.JSONObject last) {
        final int season = last.optInt("season", -1);
        final MoviePage page = moviePage;
        page.setNote("Зарежда се и тръгва…");
        movieStore.seasonDetails(series, season, updated -> {
            if (moviePage != page) return;
            page.setNote("");
            for (MovieEpisodes.Choice c : MovieEpisodes.choices(updated, movieSpoken(updated))) if (c.key.equals(last.optString("key"))) {
                if (last.optBoolean("ended")) moviePlayNextFrom(c.movie, updated);
                else movieStart(c.movie, c.movie.sources, movieHistory.position(c.movie));
                return;
            }
            movieShown = updated;
            movieOpenSeason(season, null);
            page.setNote("Този епизод вече го няма в сайтовете. Избери друг.");
        });
    }

    private void movieEpisodeOptions(final MovieEpisodes.Choice c) {
        tvChoose(c.label(), null, Arrays.asList("Гледай", "Гледай отначало", "Избери източник"), 0, i -> {
            if (i == 2) movieChooseSource(c.movie);
            else movieStart(c.movie, c.movie.sources, i == 1 ? 0 : movieHistory.position(c.movie));
        });
    }

    private void movieChooseSource(final MovieCatalog.Movie movie) {
        final List<MovieCatalog.Entry> versions = movieVersions(movie);
        ArrayList<String> labels = new ArrayList<>();
        for (MovieCatalog.Entry e : versions) labels.add(MovieSources.Provider.valueOf(e.provider).label + "   ·   " + e.language());
        tvChoose("Източници", movie.title(), labels, -1, i -> movieStart(movie, Collections.singletonList(versions.get(i)), movieHistory.position(movie)));
    }

    // След гледане се връща страницата на филма над раздела, от който е пуснат.
    private void movieReturn(MovieCatalog.Movie watched) {
        showSection(appSection == SECTION_HOME ? SECTION_HOME : SECTION_MOVIES);
        movieDetails(watched.parent == null ? watched : watched.parent, movieLanguage);
        // Като се затвори и тя, фокусът е там, откъдето е отворена, а в „Начало“ - на „Продължи гледането“.
        coverFocus = homeShown() && homeContinue.getVisibility() == View.VISIBLE ? homeContinue : firstTile;
    }

    private void movieStart(MovieCatalog.Movie movie,List<MovieCatalog.Entry> plan,long position){
        closeCover();teardownSite();MovieArtwork.get(this).clear();movieStore.pause();ensureLayers();movieActive=movie;movieDeadline=SystemClock.uptimeMillis()+75000;moviePlan.clear();moviePlan.addAll(movieHistory.preferred(movie,plan));movieSourceIndex=-1;movieResume=position<30000?0:position;movieEnded=false;
        movieUseSite=!prefs.getString("movie:player","site").equals("native");
        ++movieGeneration;ui.postDelayed(movieOverallTimeout,75000);movieNextSource();
    }
    private void movieNextSource(){
        if(movieActive==null)return;
        movieCloseSitePlayer();
        tvDialogClose();
        if(movieResolver!=null){movieResolver.close();movieResolver=null;}
        ui.removeCallbacks(movieStartTimeout);ui.removeCallbacks(movieProgressTick);
        if(player!=null){player.removeListener(nativeListener);player.release();player=null;}
        if(movieSubtitles!=null){nativeLayer.removeView(movieSubtitles);movieSubtitles=null;}
        nativeLayer.setVisibility(View.GONE);movieReady=false;movieStream=null;
        if(++movieSourceIndex>=moviePlan.size() || SystemClock.uptimeMillis()>=movieDeadline){
            MovieCatalog.Movie failed=movieActive;closeNative(true);
            tvChoose("Филмът не тръгна","Никой от източниците не пусна видео. Опитай друг източник или по-късно.",Arrays.asList("Избери източник","Назад"),0,i->{if(i==0)movieChooseSource(failed);});return;
        }
        MovieCatalog.Entry source=moviePlan.get(movieSourceIndex);movieShowLoading(source);
        final int gen=++movieGeneration;
        if(movieUseSite && MovieResolver.media(source.embed)){
            HashMap<String,String> headers=new HashMap<>();headers.put("Referer",source.page.split("#")[0]);String cookie=CookieManager.getInstance().getCookie(source.embed);if(cookie!=null)headers.put("Cookie",cookie);
            movieHideLoading();movieStream=new MovieResolver.Stream(source.embed,headers,Collections.emptyList());startNativeVideo(source.embed,headers,DESKTOP_UA,true);ui.postDelayed(movieStartTimeout,20000);ui.postDelayed(movieProgressTick,5000);return;
        }
        if(movieUseSite){movieOpenSitePlayer(source,gen);return;}
        movieResolver=new MovieResolver(root,source,TV_PLAY_JS,this::isBlocked,new MovieResolver.Callback(){
            @Override public void found(MovieResolver.Stream stream){
                if(gen!=movieGeneration || movieActive==null)return;
                movieResolver=null;movieHideLoading();movieStream=stream;
                HashMap<String,String> headers=new HashMap<>(stream.headers);String ua=headers.remove("User-Agent");
                startNativeVideo(stream.url,headers,ua==null?DESKTOP_UA:ua,true);
                ui.postDelayed(movieStartTimeout,20000);ui.postDelayed(movieProgressTick,5000);
            }
            @Override public void progress(int secondsLeft){
                if(gen==movieGeneration && movieLoadingInfo!=null)movieLoadingInfo.setText("Търсене на видео · "+MovieSources.Provider.valueOf(source.provider).label+"\n"+source.language()+" · източник "+(movieSourceIndex+1)+" / "+moviePlan.size()+" · до "+secondsLeft+" сек.");
            }
            @Override public void failed(){if(gen==movieGeneration && movieActive!=null){movieResolver=null;movieNextSource();}}
        });
        movieResolver.start();
    }
    private void movieOpenSitePlayer(MovieCatalog.Entry source,int gen){
        movieOriginal=true;allowedHost=hostOf(source.embed.isEmpty()?source.page:source.embed);curSiteName=movieActive.title();curMode="desktop";
        cursorEnabled=true;cursorTemp=false;scrollMode=false;pageUrl=null;
        createWebView();applyUserAgent();if(source.embed.isEmpty())web.getSettings().setBlockNetworkImage(true);menuHolder.setVisibility(View.GONE);
        movieSitePlayer=new MovieSitePlayer(web,source,new MovieSitePlayer.Events(){
            @Override public void ready(){if(gen!=movieGeneration || !movieOriginal)return;movieReady=true;ui.removeCallbacks(movieOverallTimeout);movieHideLoading();hideSplash();if(customView==null)web.setVisibility(View.VISIBLE);web.requestFocus();movieSitePlayer.seek(movieResume);ui.postDelayed(movieProgressTick,5000);cx=root.getWidth()/2f;cy=root.getHeight()/2f;updateCursor();pokeCursor();updateState();Toast.makeText(MainActivity.this,"Стрелки: курсор · OK: клик · Двойно OK: скрол · MENU: опции",Toast.LENGTH_LONG).show();}
            @Override public void failed(){if(gen==movieGeneration && movieActive!=null)movieNextSource();}
            @Override public void captionsChanged(){}
            @Override public void playing(){if(gen==movieGeneration)movieSourceSucceeded();}
            @Override public void ended(){if(gen==movieGeneration)movieFinished();}
            @Override public void progress(int secondsLeft){if(gen==movieGeneration && movieLoadingInfo!=null)movieLoadingInfo.setText("Зареждане на плеъра · "+MovieSources.Provider.valueOf(source.provider).label+"\nИзточник "+(movieSourceIndex+1)+" / "+moviePlan.size()+" · до "+secondsLeft+" сек.");}
        });
        web.setVisibility(View.VISIBLE);if(movieLoading!=null)movieLoading.bringToFront();movieSitePlayer.start();updateState();
    }
    private void movieCloseSitePlayer(){
        if(movieSitePlayer!=null){movieSitePlayer.close();movieSitePlayer=null;}
        if(movieOriginal){
            movieOriginal=false;
            if(customView!=null && chromeClient!=null)chromeClient.onHideCustomView();
            destroyWeb();
        }
    }
    private void moviePlaybackOptions(){
        if(movieActive==null)return;
        ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
        labels.add("Субтитри от сайта");actions.add(this::movieShowCaptions);
        labels.add(movieOriginal?"Опитай собствения плеър":"Опитай оригиналния плеър");actions.add(()->{MovieCatalog.Movie movie=movieActive;ArrayList<MovieCatalog.Entry> plan=new ArrayList<>(moviePlan);boolean site=!movieOriginal;long position=movieSitePlayer!=null?movieSitePlayer.position():player==null?movieResume:player.getCurrentPosition();prefs.edit().putString("movie:player",site?"site":"native").apply();movieStart(movie,plan,position);});
        labels.add(movieOriginal?"Курсор / управление":"Качество на видеото");actions.add(()->{if(movieOriginal)toggleCursor();else tvQualityDialog();});
        labels.add("Друг източник");actions.add(()->{MovieCatalog.Movie movie=movieActive;closeNative(true);movieChooseSource(movie);});
        if(movieActive.parent!=null){
            labels.add("Следващ епизод");actions.add(()->moviePlayNextFrom(movieActive,movieActive.parent));
            labels.add("Автоматично следващ епизод: "+(prefs.getBoolean("movie:autoNext",false)?"включено":"изключено"));
            actions.add(()->{prefs.edit().putBoolean("movie:autoNext",!prefs.getBoolean("movie:autoNext",false)).apply();moviePlaybackOptions();});
        }
        labels.add(movieActive.parent==null?"Към страницата на филма":"Към сезоните и епизодите");actions.add(()->closeNative(true));
        tvChoose(movieActive.title(),null,labels,-1,i->{if(movieActive!=null)actions.get(i).run();});
    }
    private void movieSourceSucceeded(){if(movieActive!=null && movieSourceIndex>=0 && movieSourceIndex<moviePlan.size())movieHistory.succeeded(movieActive,moviePlan.get(movieSourceIndex));}
    private void movieFinished(){
        if(movieActive==null || movieEnded)return;movieEnded=true;movieSavePosition(true);
        if(movieActive.parent==null && !movieOriginal)showNativeStatus("Край на филма. Назад = към каталога",0);
        if(movieActive.parent!=null){
            if(prefs.getBoolean("movie:autoNext",false)){moviePlayNextFrom(movieActive,movieActive.parent);return;}
            tvChoose("Епизодът приключи",null,Arrays.asList("Следващ епизод","Към сезоните и епизодите"),0,i->{if(movieActive==null)return;if(i==0)moviePlayNextFrom(movieActive,movieActive.parent);else closeNative(true);});
        }
    }
    private void moviePlayNextFrom(MovieCatalog.Movie current,MovieCatalog.Movie series){
        MovieEpisodes.Choice next=MovieEpisodes.next(current,MovieEpisodes.choices(series,movieSpoken(series)));
        if(next!=null){movieStart(next.movie,next.movie.sources,movieHistory.position(next.movie));return;}
        for(int season:MovieEpisodes.seasons(series,movieSpoken(series)))if(season>current.season){
            final MovieCatalog.Movie playing=movieActive;final MoviePage page=moviePage;
            Toast.makeText(this,"Зареждане на "+MovieEpisodes.seasonLabel(season)+"…",Toast.LENGTH_SHORT).show();
            movieStore.seasonDetails(series,season,updated->{
                if(movieActive!=playing || moviePage!=page)return; // междувременно е избрано нещо друго
                for(MovieEpisodes.Choice choice:MovieEpisodes.choices(updated,movieSpoken(updated)))if(choice.season==season){movieStart(choice.movie,choice.movie.sources,movieHistory.position(choice.movie));return;}
                Toast.makeText(this,"Следващият сезон не е достъпен в момента",Toast.LENGTH_LONG).show();
            });return;
        }
        Toast.makeText(this,"Няма следващ епизод",Toast.LENGTH_LONG).show();
    }
    private void movieShowCaptions(){
        if(movieOriginal && movieSitePlayer!=null){
            MovieSitePlayer session=movieSitePlayer;session.refreshCaptions();
            ui.postDelayed(()->{
                if(movieSitePlayer!=session || !movieOriginal)return;
                List<MovieSitePlayer.Caption> tracks=session.captions();
                if(tracks.isEmpty()){
                    tvChoose("Субтитри от сайта","Този плеър има собствено меню CC / Субтитри. Избери в него с курсора и OK.",Arrays.asList("Отвори CC","Назад"),0,i->{if(i==0 && movieSitePlayer==session){session.openCaptionControls();pokeCursor();}});return;
                }
                ArrayList<String> labels=new ArrayList<>();labels.add("Изключени");
                for(MovieSitePlayer.Caption track:tracks)labels.add(track.label+(track.selected?" · избрани":""));
                labels.add("Отвори CC / субтитрите в плеъра");
                tvChoose("Субтитри от сайта",null,labels,-1,i->{
                    if(movieSitePlayer!=session)return;if(i==0)session.off();else if(i<=tracks.size())session.choose(tracks.get(i-1));else{session.openCaptionControls();pokeCursor();Toast.makeText(this,"Използвай CC / Субтитри в плеъра с курсора",Toast.LENGTH_LONG).show();}
                });
            },180);return;
        }
        if(player==null || vTrackSel==null)return;
        ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
        labels.add("Изключени");actions.add(()->{vTrackSel.setParameters(vTrackSel.buildUponParameters().clearOverridesOfType(androidx.media3.common.C.TRACK_TYPE_TEXT).setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT,true));if(movieSubtitles!=null)movieSubtitles.setCues(Collections.emptyList());});
        labels.add("Автоматично — български");actions.add(()->vTrackSel.setParameters(vTrackSel.buildUponParameters().clearOverridesOfType(androidx.media3.common.C.TRACK_TYPE_TEXT).setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT,false).setPreferredTextLanguage("bg")));
        for(androidx.media3.common.Tracks.Group group:player.getCurrentTracks().getGroups()){
            if(group.getType()!=androidx.media3.common.C.TRACK_TYPE_TEXT)continue;
            for(int i=0;i<group.length;i++){if(!group.isTrackSupported(i))continue;final int index=i;androidx.media3.common.Format format=group.getTrackFormat(i);
                String name=format.label;if(name==null || name.isEmpty())name=format.language==null?"Субтитри "+(i+1):new Locale(format.language).getDisplayLanguage(new Locale("bg"));
                labels.add(name+(group.isTrackSelected(i)?" · избрани":""));actions.add(()->vTrackSel.setParameters(vTrackSel.buildUponParameters().setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT,false).setOverrideForType(new androidx.media3.common.TrackSelectionOverride(group.getMediaTrackGroup(),Collections.singletonList(index)))));
            }
        }
        tvChoose("Субтитри",null,labels,-1,i->{if(player!=null && movieActive!=null)actions.get(i).run();});
    }

    private void movieShowLoading(MovieCatalog.Entry source){
        movieHideLoading();movieLoading=new FrameLayout(this);movieLoading.setBackgroundColor(TvTheme.BACKGROUND);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);box.setPadding(u(40),u(40),u(40),u(40));
        box.addView(text(movieActive.title(),34,TvTheme.TEXT,tfCondBold,true));
        TextView info=text((movieUseSite?"Зареждане на плеъра · ":"Търсене на видео · ")+MovieSources.Provider.valueOf(source.provider).label+"\n"+source.language()+" · "+(movieSourceIndex+1)+" / "+moviePlan.size(),22,TvTheme.MUTED,tfMedium,false);
        movieLoadingInfo=info;info.setGravity(Gravity.CENTER);box.addView(info,lpTopW(MP,WC,u(25)));
        if(movieSourceIndex+1<moviePlan.size())box.addView(tvDashboardPill(IC_PLAY,"Следващ източник",()->{++movieGeneration;movieNextSource();}),lpTopW(u(350),u(60),u(25)));
        View cancel=tvDashboardPill(IC_DOWN,"Назад към филмите",()->closeNative(true));box.addView(cancel,lpTopW(u(350),u(60),u(35)));
        movieLoading.addView(box,new FrameLayout.LayoutParams(MP,MP));root.addView(movieLoading,new FrameLayout.LayoutParams(MP,MP));
        menuHolder.setVisibility(View.GONE);if(appBar!=null)appBar.setVisibility(View.GONE);cancel.requestFocusFromTouch();
    }
    private void movieHideLoading(){movieLoadingInfo=null;if(movieLoading!=null){root.removeView(movieLoading);movieLoading=null;}}
    private final Runnable movieOverallTimeout=()->{if(movieActive!=null && !movieReady){movieSourceIndex=moviePlan.size();movieNextSource();}};
    private final Runnable movieStartTimeout=()->{if(movieActive!=null && !movieReady)movieNextSource();};
    private final Runnable movieProgressTick=new Runnable(){@Override public void run(){if(movieActive!=null){movieSavePosition(false);ui.postDelayed(this,15000);}}};
    private void moviePlaybackError(){
        ui.removeCallbacks(movieStartTimeout);
        if(!movieReady){movieNextSource();return;}
        movieSavePosition(false);MovieCatalog.Movie movie=movieActive;
        ArrayList<MovieCatalog.Entry> plan=new ArrayList<>(moviePlan);
        tvChoose("Видеото прекъсна","Мястото е запазено.",Arrays.asList("Опитай пак","Друг източник","Към страницата на филма"),0,i->{
            if(movieActive!=movie)return;if(i==0){movieStart(movie,plan,movieHistory.position(movie));return;}
            closeNative(true);if(i==1)movieChooseSource(movie);
        });
    }
    private void movieSavePosition(boolean ended){
        if(movieActive==null || !movieReady || (player==null && movieSitePlayer==null))return;
        if(movieSitePlayer!=null && movieSitePlayer.duration()<=0)return;
        long position=movieSitePlayer!=null?movieSitePlayer.position():player.getCurrentPosition(),duration=movieSitePlayer!=null?movieSitePlayer.duration():player.getDuration();
        boolean complete=ended || (duration>0 && position>30000 && duration-position<20000);
        movieHistory.save(movieActive,position,duration,complete);
    }
    private void movieStop(){
        movieSavePosition(false);++movieGeneration;ui.removeCallbacks(movieOverallTimeout);movieCloseSitePlayer();
        if(movieActive!=null)tvDialogClose();
        ui.removeCallbacks(movieStartTimeout);ui.removeCallbacks(movieProgressTick);
        if(movieResolver!=null){movieResolver.close();movieResolver=null;}
        movieHideLoading();if(movieSubtitles!=null && nativeLayer!=null){nativeLayer.removeView(movieSubtitles);movieSubtitles=null;}
        movieActive=null;moviePlan.clear();movieStream=null;movieReady=false;movieEnded=false;
    }

    private static final int SECTION_TV = 0, SECTION_MOVIES = 1, SECTION_RADIO = 2,
            SECTION_SITES = 3, SECTION_SETTINGS = 4, SECTION_HOME = 5;
    private int appSection = SECTION_HOME;
    private AppNavigation appBar;
    private boolean switchingSection;
    private View sectionFocus;
    private TvGuidePanel tvOverviewGuide, tvPlayerGuide;
    private boolean tvFavouritesOnly;
    private Dialog streamDialog;
    private boolean tvControlsOpen;
    private TvEpgPanel tvTimeline;

    private void showSectionMenu() {
        if (tvDialog != null && tvDialog.isShowing()) return;
        LinearLayout card = tvCard("Накъде?", null);
        int[] ids = {SECTION_HOME, SECTION_TV, AppNavigation.GUIDE, SECTION_MOVIES, SECTION_RADIO, SECTION_SITES, SECTION_SETTINGS};
        String[] names = {"Начало", "Телевизия", "Програма", "Видеотека", "Радио", "Сайтове", "Настройки"};
        int[] icons = {IC_HOME, IC_TV, IC_CLOCK, IC_FILM, IC_RADIO, IC_GRID, IC_SLIDERS};
        View first = null;
        LinearLayout row = null;
        boolean site = web != null && !tvCapturing && !tvSite;
        for (int i = 0; i < ids.length + (site ? 1 : 0); i++) {
            if (i % 4 == 0) { row = TvTheme.buttons(this); card.addView(row, lpTopW(MP, u(92), u(i == 0 ? 24 : 14))); }
            final int section = i < ids.length ? ids[i] : -1;
            View item = tvBarButton(i < ids.length ? icons[i] : IC_SLIDERS, i < ids.length ? names[i] : "За сайта", () -> {
                tvDialogClose();
                if (section < 0) showLog();
                else if (section == SECTION_TV && tvMode) { closeCover(); tvShowList(); }
                else showSection(section);
            });
            LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, MP, 1);
            if (i % 4 > 0) cell.leftMargin = u(14);
            row.addView(item, cell);
            if (section == appSection || first == null) first = item;
        }
        while (row.getChildCount() < 4) { LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, 1, 1); cell.leftMargin = u(14); row.addView(new View(this), cell); }
        tvDialogShow(card, 1120, first);
    }

    private void showSectionSearch() {
        if (appSection == SECTION_MOVIES && movieBrowser != null && cover == null) { movieBrowser.search(); return; }
        final boolean web = appSection == SECTION_SITES;
        tvAskText("Търсене", web ? null : "Канал, предаване, радио, филм или сериал.", web ? "Име на сайт" : "Какво търсиш?", "", InputType.TYPE_CLASS_TEXT, "Търси", value -> {
            if (value.isEmpty()) return false;
            ArrayList<String> labels = new ArrayList<>();
            ArrayList<Runnable> actions = new ArrayList<>();
            String query = value.toLowerCase(Locale.ROOT);
            if (web) {
                for (String[] site : sites) if (site[0].toLowerCase(Locale.ROOT).contains(query)) { labels.add(site[0]); actions.add(() -> openSite(site)); }
            } else {
                tvLoad();
                for (TvChan c : tvChans) if (c.name.toLowerCase(Locale.ROOT).contains(query)) { labels.add(c.name); actions.add(() -> tvWatch(c)); }
                searchProgramme(query, labels, actions);
                for (RadioStation s : RadioStation.everything(prefs)) if (s.name.toLowerCase(Locale.ROOT).contains(query)) { labels.add(s.name + "   ·   радио"); actions.add(() -> playRadio(s)); }
                labels.add("Търси „" + value + "“ във видеотеката");
                actions.add(() -> { movieState.clear(); movieState.query = value; showSection(SECTION_MOVIES); });
            }
            if (labels.isEmpty()) { Toast.makeText(this, "Няма намерени резултати", Toast.LENGTH_SHORT).show(); return false; }
            ui.post(() -> tvChoose("Намерено за „" + value + "“", null, labels, -1, i -> actions.get(i).run()));
            return true;
        });
    }

    // Предавания, в чието заглавие е търсеното: по едно на канал, най-много дванайсет.
    private void searchProgramme(String query, List<String> labels, List<Runnable> actions) {
        if (tvGuide == null) return;
        long now = System.currentTimeMillis();
        int found = 0;
        for (TvChan c : tvChans) {
            List<EpgGuide.Event> events = tvGuide.all(c.name);
            for (int i = EpgGuide.indexAt(events, now); i < events.size(); i++) {
                EpgGuide.Event event = events.get(i);
                if (!event.title.toLowerCase(Locale.ROOT).contains(query)) continue;
                labels.add(event.title + "   ·   " + c.name + ", " + (event.start <= now ? "сега" : TvEpgPanel.day(event.start, now) + " в " + tvClock(event.start)));
                actions.add(() -> tvProgrammeDialog(c, event));
                if (++found == 12) return;
                break;
            }
        }
    }

    // ---- цял екран над текущия раздел ----

    // Програмата по часове или страницата на филм. Разделът отдолу остава, както е бил,
    // и при затваряне се вижда пак, със същия фокус.
    private FrameLayout cover;
    private View coverFocus;
    private boolean coverBar; // лентата с разделите остава над него

    private void showCover(View content, boolean navigation) {
        closeCover();
        coverFocus = root.findFocus();
        if (tvOverviewGuide != null) tvOverviewGuide.rememberPosition();
        cover = new FrameLayout(this);
        cover.setBackground(TvTheme.background());
        cover.addView(content, new FrameLayout.LayoutParams(MP, MP));
        root.addView(cover, new FrameLayout.LayoutParams(MP, MP));
        coverBelow(View.INVISIBLE);
        coverBar = navigation;
        if (appBar != null && !tvMode) {
            appBar.setVisibility(navigation ? View.VISIBLE : View.GONE);
            appBar.setScrolled(0);
            appBar.bringToFront();
        }
    }

    // Каквото не се вижда, не се и рисува: под друг екран и докато върви канал.
    private void coverBelow(int visibility) {
        menu.setVisibility(visibility);
        if (tvPanel != null) for (int i = 0; i < tvPanel.getChildCount(); i++) tvPanel.getChildAt(i).setVisibility(visibility);
    }

    private void closeCover() {
        if (cover == null) return;
        if (tvDaysLoader != null) { tvDaysLoader.cancel(); tvDaysLoader = null; }
        tvTimeline = null;
        moviePage = null;
        root.removeView(cover);
        cover = null;
        coverBelow(tvMode ? View.INVISIBLE : View.VISIBLE);
        if (tvMode) {
            nativeLayer.setFocusableInTouchMode(true);
            nativeLayer.requestFocusFromTouch();
            return;
        }
        if (appBar != null) { appBar.setSection(appSection); appBar.setScrolled(tvPanelShown() ? 0 : menuHolder.getScrollY()); }
        updateState();
        if (tvPanelShown() && tvOverviewGuide != null) tvOverviewGuide.focusChannels();
        else if (coverFocus != null && coverFocus.isShown()) coverFocus.requestFocusFromTouch();
        else if (firstTile != null) firstTile.requestFocusFromTouch();
    }

    // Програмата на всички канали по часове. id е каналът, от който започва.
    private void tvShowTimeline(String id) {
        tvLoad();
        if (tvChans.isEmpty()) return;
        tvHideListNow();
        tvHideBannerNow();
        final TvEpgPanel panel = new TvEpgPanel(this, U, new TvEpgPanel.Actions() {
            @Override public void watch(String channel) { tvWatch(tvById(channel)); }
            @Override public void programme(String channel, EpgGuide.Event event) { tvProgrammeDialog(tvById(channel), event); }
            @Override public boolean reminded(String channel, EpgGuide.Event event) { return reminders().has(channel, event.start); }
            @Override public void logo(Canvas canvas, RectF edges, float radius, String name, View waiter) { tvDrawPlate(canvas, edges, radius, name, waiter, !tvMode); }
        });
        panel.setPadding(0, u(tvMode ? 24 : 104), 0, u(30));
        showCover(panel, true);
        tvTimeline = panel;
        if (appBar != null) appBar.setSection(AppNavigation.GUIDE);
        panel.setChannels(guideChannels(false), id != null ? id : tvMode && tvCur != null ? tvCur.id : prefs.getString("tvlast", ""));
        panel.setGuide(tvGuide, tvEpgError);
        panel.focusEvents();
        tvEpgLoad();
        tvDaysLoad();
        minuteTick();
    }

    // Пуска канала; ако вече върви, само се връща към картината.
    private void tvWatch(TvChan c) {
        if (c == null) return;
        closeCover();
        if (tvMode && tvCur == c && tvPlaying) { tvHideListNow(); tvFocusVideo(); tvShowBanner(4500, null); }
        else tvTuneUser(c, -1);
    }

    private void tvProgrammeDialog(){if(tvCur!=null)tvProgrammeDialog(tvCur,tvGuide==null?null:tvGuide.current(tvCur.name,System.currentTimeMillis()));}
    private void tvProgrammeDialog(final TvChan channel, final EpgGuide.Event event) {
        if (channel == null) return;
        long now = System.currentTimeMillis();
        LinearLayout card = tvCard(event == null ? channel.name : event.title,
                event == null ? "Няма програма за този канал." : channel.name + "   ·   " + TvEpgPanel.day(event.start, now) + "   ·   " + tvEventTime(event));
        if (event != null && !event.description.isEmpty()) {
            TextView about = text(event.description, 21, 0xFFCBD4DE, tfMedium, false);
            about.setMaxLines(7); about.setEllipsize(TextUtils.TruncateAt.END); about.setLineSpacing(0, 1.08f);
            card.addView(about, lpTopW(MP, WC, u(16)));
        }
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL); list.setClipChildren(false);
        View first = null;
        if (event != null && event.start > now) {
            final boolean set = reminders().has(channel.id, event.start);
            first = tvChoice(null, set ? "Махни напомнянето" : "Напомни ми", set ? null : "докато приложението е отворено", 1, () -> {
                tvDialogClose();
                reminders().toggle(channel.id, channel.name, event);
                reminderTick();
                if (tvTimeline != null) tvTimeline.refresh();
                Toast.makeText(this, set ? "Напомнянето е махнато" : "Ще ти напомня за „" + event.title + "“", Toast.LENGTH_LONG).show();
            });
            list.addView(first, lp(MP, u(62)));
        }
        View watch = tvChoice(null, "Гледай канала", null, first == null ? 1 : 0, () -> { tvDialogClose(); tvWatch(channel); });
        list.addView(watch, lpTopW(MP, u(62), first == null ? 0 : u(10)));
        if (tvTimeline == null) list.addView(tvChoice(null, "Цялата програма", null, 0, () -> { tvDialogClose(); tvShowTimeline(channel.id); }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Назад", null, 0, this::tvDialogClose), lpTopW(MP, u(62), u(10)));
        card.addView(list, lpTopW(MP, WC, u(24)));
        tvDialogShow(card, 860, first == null ? watch : first);
    }

    // ---- напомняне за предаване: само докато приложението е отворено ----

    private TvReminders reminders;
    private Dialog reminderDialog;
    private final Runnable reminderRun = this::reminderTick;

    private TvReminders reminders() {
        if (reminders == null) reminders = new TvReminders(prefs);
        return reminders;
    }

    private void reminderTick() {
        ui.removeCallbacks(reminderRun);
        if (isFinishing() || !memoryForeground) return;
        long now = System.currentTimeMillis();
        TvReminders.Item due = reminders().due(now);
        if (due != null) showReminder(due);
        if (!reminders().list().isEmpty()) ui.postDelayed(reminderRun, 20000);
    }

    private void showReminder(final TvReminders.Item item) {
        if (reminderDialog != null) reminderDialog.dismiss();
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout card = tvCard(item.title, item.channel + "   ·   " + (item.start > System.currentTimeMillis() ? "започва" : "започна") + " в " + tvClock(item.start));
        LinearLayout row = TvTheme.buttons(this);
        View watch = tvTextButton("▶  Гледай", 1, () -> {
            dialog.dismiss();
            tvLoad();
            TvChan c = tvById(item.id);
            if (c == null) { Toast.makeText(this, "Каналът вече не е в списъка", Toast.LENGTH_LONG).show(); return; }
            if (!tvMode) { teardownSite(); appSection = SECTION_TV; }
            tvWatch(c);
        });
        row.addView(watch, new LinearLayout.LayoutParams(0, u(60), 1f));
        LinearLayout.LayoutParams close = new LinearLayout.LayoutParams(0, u(60), 1f); close.leftMargin = u(14);
        row.addView(tvTextButton("Затвори", 0, dialog::dismiss), close);
        card.addView(row, lpTopW(MP, WC, u(22)));
        dialog.setContentView(card);
        final long shown = SystemClock.uptimeMillis();
        // Който точно в този миг натиска нещо друго, не трябва да смени канала, без да иска.
        dialog.setOnKeyListener((d, key, event) -> SystemClock.uptimeMillis() - shown < 1200);
        dialog.setOnDismissListener(d -> { if (reminderDialog == dialog) reminderDialog = null; hideSystemBars(); });
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setGravity(Gravity.TOP | Gravity.END);
            window.setLayout(u(620), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        reminderDialog = dialog;
        dialog.show();
        watch.requestFocus();
        ui.postDelayed(() -> { if (reminderDialog == dialog) dialog.dismiss(); }, 60000);
    }

    private void focusAppNavigation(){
        View focused=root.findFocus();if(focused!=null && appBar!=null && !appBar.hasFocus())sectionFocus=focused;
        if(tvOverviewGuide!=null)tvOverviewGuide.rememberPosition();
        if(appBar!=null)appBar.focusSelected();
    }

    private void focusSectionContent(){
        if(cover!=null){if(tvTimeline!=null)tvTimeline.focusFilters();else cover.requestFocus();}
        else if(tvPanelShown()){if(tvChans.isEmpty() || !tvFocusFilters())tvFocusContent();}
        else if(sectionFocus!=null && sectionFocus.isShown())sectionFocus.requestFocusFromTouch();
        else if(firstTile!=null)firstTile.requestFocusFromTouch();
    }

    private void showSection(int section) {
        tvCancelNumberEntry();
        if (isFinishing() || switchingSection) return;
        if (section == AppNavigation.GUIDE) {
            if (tvTimeline != null) { focusSectionContent(); return; }
            // Над отворен сайт, филм или радио няма програма: отдолу се отваря „Телевизия“.
            if (!tvMode && (web != null || nativeActive())) showSection(SECTION_TV);
            tvLoad();
            if (!tvChans.isEmpty()) { tvShowTimeline(null); return; }
            section = SECTION_TV;
        }
        closeCover();
        if(section==appSection && tvPanelShown()){
            focusSectionContent();return;
        }
        switchingSection = true;
        try {
            teardownSite();
            sectionFocus=null;
            refocusTag=null;
            appSection = section == SECTION_TV || section == SECTION_MOVIES || section == SECTION_HOME || section == SECTION_RADIO
                    || section == SECTION_SITES || section == SECTION_SETTINGS ? section : SECTION_HOME;
            if (appSection == SECTION_TV) tvShowPanel();
            else fillMenu();
            if (appBar != null) { appBar.setSection(appSection); appBar.setVisibility(View.VISIBLE); appBar.bringToFront(); }
        } finally { switchingSection = false; }
    }

    private String refocusTag; // филтърът, върху който фокусът остава след презареждане на страницата

    private void fillMenu() {
        if (menu == null) return;
        menu.removeAllViews();
        capCache = null; cacheSub = null; autoSub = null; memoryText = null; firstTile = null;
        if (appBar != null) appBar.setSection(appSection);
        boolean busy = tvMode || nativeActive() || web != null;
        if (appSection == SECTION_TV) {
            if (!busy) tvShowPanel();
            return;
        }
        if (!busy) menuHolder.setVisibility(View.VISIBLE);
        if (refocusTag == null) menuHolder.scrollTo(0, 0);
        homeHero = null;
        movieBrowser = null;
        menu.setPadding(u(54), u(124), u(54), u(56));
        if (appSection == SECTION_HOME) fillHomePage();
        else if (appSection == SECTION_MOVIES) fillMoviesPage();
        else if (appSection == SECTION_RADIO) fillRadioPage();
        else if (appSection == SECTION_SETTINGS) fillSettingsPage();
        else fillSitesPage();
        final String keepFocus = refocusTag;
        refocusTag = null;
        // Веднага, за да не избере системата друг ред, преди страницата да е подредена.
        if (keepFocus == null && cover == null && !busy && firstTile != null) firstTile.requestFocus();
        menu.post(() -> {
            if (cover != null || menuHolder.getVisibility() != View.VISIBLE) return;
            View target = keepFocus == null ? null : menu.findViewWithTag(keepFocus);
            if (target != null) target.requestFocus();
            else if (firstTile != null) firstTile.requestFocus();
        });
        updateState();
    }

    // ---------- „Начало“ ----------

    private TvHero homeHero;
    private TvShelf homeContinue, homeFavourites, homeNow, homeFilms;
    private List<MovieCatalog.Movie> homeNewest = Collections.emptyList();
    private TvChan homeChannel;

    // Без isShown(): при пускане и при връщане страницата се пълни, преди прозорецът да е видим.
    private boolean homeShown() {
        return appSection == SECTION_HOME && homeHero != null && !tvMode && web == null && !nativeActive()
                && menuHolder != null && menuHolder.getVisibility() == View.VISIBLE;
    }

    private void fillHomePage() {
        tvLoad();
        homeChannel = tvLastChan();
        menu.setPadding(0, u(112), 0, u(40)); // редовете с карти са широки колкото екрана
        homeHero = new TvHero(this, U, (canvas, edges, radius, name, waiter) -> tvDrawPlate(canvas, edges, radius, name, waiter, true));
        LinearLayout.LayoutParams wide = lp(MP, u(340));
        wide.leftMargin = wide.rightMargin = u(54);
        menu.addView(homeHero, wide);
        if (homeChannel == null) {
            homeHero.set("ЗАПОЧНИ ОТТУК", "Добави каналите си", "Избери ги от готовия списък или ги запази от сайт.", -1, "");
            firstTile = homeHero.addButton("Добави канали", true, () -> { showSection(SECTION_TV); tvAddFromSite(); });
        } else {
            firstTile = homeHero.addButton("▶  Гледай", true, () -> tvTuneUser(homeChannel, -1));
            homeHero.addButton("Програма", false, () -> tvShowTimeline(homeChannel.id));
        }
        firstTile.setTag("home:continue");
        TvShelf.Actions channels = new TvShelf.Actions() {
            @Override public void open(TvShelf.Card card) { tvTuneUser((TvChan) card.data, -1); }
            @Override public void hold(TvShelf.Card card) { homeChannelOptions((TvChan) card.data); }
        };
        MovieBrowser.Posters posters = new MovieBrowser.Posters(this, U);
        homeFavourites = homeShelf(new TvShelf(this, U, "Любими канали", 232, 130, 1,
                (canvas, edges, radius, card, row) -> tvDrawPlate(canvas, edges, radius, card.title, row, true), channels));
        homeContinue = homeShelf(new TvShelf(this, U, "Продължи гледането", 172, 258, 1, posters, new TvShelf.Actions() {
            @Override public void open(TvShelf.Card card) { movieDetails(((MovieHistory.Recent) card.data).movie, 0); }
            @Override public void hold(TvShelf.Card card) { movieRecentOptions((MovieHistory.Recent) card.data); }
        }));
        homeNow = homeShelf(new TvShelf(this, U, "Сега по телевизията", 296, 166, 1, this::homeDrawProgramme, channels));
        homeFilms = homeShelf(new TvShelf(this, U, "Нови филми", 172, 258, 1, posters, card -> movieDetails((MovieCatalog.Movie) card.data, 0)));
        homeMovies();
        minuteTick();
        IO.execute(() -> {
            List<MovieCatalog.Movie> list = MovieStore.newest(this);
            ui.post(() -> { homeNewest = list; if (homeHero != null) homeMovies(); });
        });
    }

    private void homeMovies() {
        if (movieHistory == null) movieHistory = new MovieHistory(prefs);
        List<TvShelf.Card> recent = MovieBrowser.cards(movieHistory.recent()), films = new ArrayList<>();
        for (MovieCatalog.Movie movie : homeNewest) films.add(MovieBrowser.card(movie, true));
        homeContinue.setCards(recent);
        homeContinue.setVisibility(recent.isEmpty() ? View.GONE : View.VISIBLE);
        homeFilms.setCards(films);
        homeFilms.setVisibility(films.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private TvShelf homeShelf(TvShelf shelf) {
        menu.addView(shelf, lpTopW(MP, WC, u(14)));
        return shelf;
    }

    // Карта на предаване: снимката му с логото на канала в ъгъла, а без снимка - само логото.
    private final Paint homePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF homeBox = new RectF();
    private void homeDrawProgramme(Canvas canvas, RectF edges, float radius, TvShelf.Card card, View row) {
        MovieArtwork.Picture picture = MovieArtwork.get(this).get(card.image, u(296), row);
        String name = ((TvChan) card.data).name;
        if (picture == null) { tvDrawPlate(canvas, edges, radius, name, row, true); return; }
        picture.draw(canvas, homePaint, edges, radius);
        float gap = 9 * U;
        homeBox.set(edges.left + gap, edges.top + gap, edges.left + gap + 80 * U, edges.top + gap + 45 * U);
        tvDrawPlate(canvas, homeBox, 7 * U, name, row, true);
    }

    // Това, което се мени с времето: предаванията и колко от тях е минало.
    private void homeRefresh() {
        long now = System.currentTimeMillis();
        if (homeChannel != null) {
            EpgGuide.Event event = homeEvent(homeChannel);
            homeHero.set(homeChannel.last > 0 ? "ПОСЛЕДНО ГЛЕДАН КАНАЛ" : "СЕГА ПО ТЕЛЕВИЗИЯТА", event == null ? homeChannel.name : event.title,
                    event == null ? "Телевизия на живо" : homeChannel.name + "   ·   " + tvEventTime(event) + "   ·   " + TvTheme.left(event.end - now),
                    event == null ? -1 : tvEventProgress(event) / 1000f, event == null ? "" : event.description);
            homeHero.setPicture(event == null ? "" : event.image, homeChannel.name);
        }
        ArrayList<TvChan> recent = new ArrayList<>(), others = new ArrayList<>();
        ArrayList<TvShelf.Card> favourites = new ArrayList<>(), live = new ArrayList<>();
        for (TvChan c : tvChans) {
            if (prefs.getBoolean("tvfav:" + c.id, false)) {
                EpgGuide.Event event = homeEvent(c);
                TvShelf.Card card = new TvShelf.Card(c.id, c.name, event == null ? "На живо" : event.title);
                card.data = c; if (event != null) card.progress = tvEventProgress(event) / 1000f;
                favourites.add(card);
            } else if (c != homeChannel) (c.last > 0 ? recent : others).add(c);
        }
        Collections.sort(recent, (a, b) -> Long.compare(b.last, a.last));
        recent.addAll(others);
        for (TvChan c : recent) {
            EpgGuide.Event event = homeEvent(c);
            if (event == null) continue;
            TvShelf.Card card = new TvShelf.Card(c.id, event.title, c.name + "  ·  до " + tvClock(event.end));
            card.data = c; card.image = event.image; card.progress = tvEventProgress(event) / 1000f;
            live.add(card);
            if (live.size() == 30) break;
        }
        // Без програма остават самите канали.
        if (live.isEmpty()) for (TvChan c : recent) {
            TvShelf.Card card = new TvShelf.Card(c.id, c.name, "");
            card.data = c; live.add(card);
            if (live.size() == 30) break;
        }
        homeFavourites.setCards(favourites);
        homeFavourites.setVisibility(favourites.isEmpty() ? View.GONE : View.VISIBLE);
        homeNow.setName(live.isEmpty() || live.get(0).progress < 0 ? "Канали" : "Сега по телевизията");
        homeNow.setCards(live);
        homeNow.setVisibility(live.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void homeChannelOptions(final TvChan c) {
        LinearLayout card = tvCard(c.name, null);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL); list.setClipChildren(false);
        final String key = "tvfav:" + c.id;
        final boolean favourite = prefs.getBoolean(key, false);
        View first = tvChoice(null, "Гледай", null, 1, () -> { tvDialogClose(); tvTuneUser(c, -1); });
        list.addView(first, lp(MP, u(62)));
        list.addView(tvChoice(null, favourite ? "Махни от любимите" : "Добави в любимите", null, 0, () -> {
            tvDialogClose(); prefs.edit().putBoolean(key, !favourite).apply(); if (homeShown()) homeRefresh();
        }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Програма на канала", null, 0, () -> { tvDialogClose(); tvShowTimeline(c.id); }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Управление на канала", "източници, име, номер", 0, () -> { tvDialogClose(); tvChannelMenu(c); }), lpTopW(MP, u(62), u(10)));
        card.addView(list, lpTopW(MP, WC, u(22)));
        tvDialogShow(card, 700, first);
    }

    private EpgGuide.Event homeEvent(TvChan channel) {
        return tvGuide == null ? null : tvGuide.current(channel.name, System.currentTimeMillis());
    }

    // В началото на всяка минута се обновяват предаванията на екрана, който се вижда.
    private final Runnable minuteRun = this::minuteTick;
    private void minuteTick() {
        ui.removeCallbacks(minuteRun);
        boolean home = homeShown();
        if (isFinishing() || !memoryForeground || !home && !tvPanelShown() && !tvListShown() && tvTimeline == null) return;
        if (home) homeRefresh();
        if (tvOverviewGuide != null) tvOverviewGuide.refresh();
        if (tvPlayerGuide != null) tvPlayerGuide.refresh();
        if (tvTimeline != null) tvTimeline.refresh();
        tvEpgLoad();
        ui.postDelayed(minuteRun, 60000 - System.currentTimeMillis() % 60000 + 150);
    }

    // Заглавие на страница и бутон вдясно.
    private void pageHead(String title, View action) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL); row.setClipChildren(false); row.setClipToPadding(false);
        row.setPadding(u(54), 0, u(54), 0);
        row.addView(text(title, 40, TvTheme.TEXT, tfCondBold, true), new LinearLayout.LayoutParams(0, WC, 1));
        if (action != null) { action.setOnFocusChangeListener(TvTheme::focus); row.addView(action, lp(WC, u(56))); }
        menu.addView(row, lp(MP, u(60)));
    }
    private TextView filterChip(String title, boolean selected, Runnable action) {
        TextView b = TvTheme.button(this, U, title, false, action);
        b.setFocusableInTouchMode(true);
        TvTheme.chip(b, U, selected);
        return b;
    }

    // ---------- „Сайтове“ ----------

    private void fillSitesPage() {
        menu.setPadding(0, u(120), 0, u(40));
        View address = TvTheme.button(this, U, "＋  Отвори адрес", false, this::askAddress);
        pageHead("Сайтове", address);
        ArrayList<TvShelf.Card> recent = new ArrayList<>();
        for (String[] page : loadRecent()) recent.add(ModuleBrowser.site(page, hostOf(page[1]), page[2]));
        siteRow("Последно отваряни", recent, card -> openRecent((String[]) card.data));
        String[] names = {"Телевизия", "Филми", "Радио", "Други"};
        for (int i = 0; i < names.length; i++) siteRow(names[i], i);
        if (firstTile == null) firstTile = address;
    }

    private void siteRow(String name, int family) {
        ArrayList<TvShelf.Card> cards = new ArrayList<>();
        for (String[] site : sites) if (family(groupOf(site)) == family) cards.add(ModuleBrowser.site(site, hostOf(site[1]), hostOf(site[1])));
        siteRow(name, cards, card -> openSite((String[]) card.data));
    }

    private void siteRow(String name, List<TvShelf.Card> cards, TvShelf.Actions actions) {
        if (cards.isEmpty()) return;
        TvShelf row = homeShelf(new TvShelf(this, U, name, ModuleBrowser.WIDTH, ModuleBrowser.HEIGHT, 0, tiles(), actions));
        row.setCards(cards);
        if (firstTile == null) firstTile = row;
    }

    private void askAddress() {
        tvAskText("Отвори сайт", null, "https://", "https://", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI, "Отвори", text -> {
            String url = text.startsWith("http://") || text.startsWith("https://") ? text : "https://" + text;
            if (Uri.parse(url).getHost() == null || Uri.parse(url).getHost().isEmpty()) return false;
            openSite(new String[]{hostOf(url), url, "", "Сайтове"});
            return true;
        });
    }

    // ---------- „Радио“ ----------

    private RadioStation radioStation; // станцията, която върви
    private RadioPage radioLayer;
    private TvShelf radioShelf;        // всички станции под нея
    private LinearLayout radioPlay, radioFavourite;
    private Player.Listener radioListener;
    private final ArrayList<TvShelf> radioRows = new ArrayList<>(); // етикетът е жанрът; без етикет: любимите

    private void fillRadioPage() {
        menu.setPadding(0, u(112), 0, u(40));
        RadioStation last = null;
        for (RadioStation s : RadioStation.everything(prefs)) if (s.id.equals(prefs.getString("radiolast", ""))) last = s;
        final RadioStation first = last != null ? last : RadioStation.queue(prefs).get(0);
        TvHero hero = new TvHero(this, U, (canvas, edges, radius, id, waiter) -> tiles().draw(canvas, edges, radius, first, hostOf(first.website), waiter));
        hero.set(last == null ? "РАДИО НА ЖИВО" : "ПОСЛЕДНО СЛУШАНА СТАНЦИЯ", first.name, first.genre, -1, "");
        hero.setPicture("", first.id);
        firstTile = hero.addButton("▶  Слушай", true, () -> playRadio(first));
        hero.addButton("＋  Добави станция", false, this::radioAdd);
        LinearLayout.LayoutParams wide = lp(MP, u(264)); wide.leftMargin = wide.rightMargin = u(54);
        menu.addView(hero, wide);
        TvShelf.Actions actions = new TvShelf.Actions() {
            @Override public void open(TvShelf.Card card) { playRadio((RadioStation) card.data); }
            @Override public void hold(TvShelf.Card card) { radioOptions((RadioStation) card.data); }
        };
        radioRows.clear();
        for (int i = -1; i < RadioStation.GENRES.length; i++) {
            String genre = i < 0 ? null : RadioStation.GENRES[i];
            TvShelf row = homeShelf(new TvShelf(this, U, genre == null ? "Любими станции" : genre, ModuleBrowser.WIDTH, ModuleBrowser.HEIGHT, 0, tiles(), actions));
            row.setTag(genre);
            radioRows.add(row);
        }
        radioFill();
        siteRow("Сайтове за радио", 2);
    }

    private void radioFill() {
        if (radioShelf != null) {
            radioShelf.setCards(radioCards(RadioStation.queue(prefs)));
            return;
        }
        for (TvShelf row : radioRows) {
            ArrayList<RadioStation> stations = new ArrayList<>();
            for (RadioStation s : RadioStation.everything(prefs)) if (row.getTag() == null ? RadioStation.favourite(prefs, s.id) : s.genre.equals(row.getTag())) stations.add(s);
            if (stations.isEmpty() && row.isFocused()) firstTile.requestFocusFromTouch();
            row.setCards(radioCards(stations));
            row.setVisibility(stations.isEmpty() ? View.GONE : View.VISIBLE);
        }
        keepInView();
    }

    private List<TvShelf.Card> radioCards(List<RadioStation> stations) {
        ArrayList<TvShelf.Card> cards = new ArrayList<>();
        for (RadioStation s : stations) cards.add(ModuleBrowser.station(s, hostOf(s.website), RadioStation.favourite(prefs, s.id)));
        return cards;
    }

    // След като над избрания ред се появи или изчезне друг, избраният пак се вижда целият.
    private void keepInView() {
        menu.post(() -> {
            View focused = menu.findFocus();
            if (focused == null) return;
            Rect edges = new Rect();
            focused.getDrawingRect(edges);
            focused.requestRectangleOnScreen(edges, true);
        });
    }

    private void radioToggleFavourite(RadioStation s) {
        prefs.edit().putBoolean("radiofav:" + s.id, !RadioStation.favourite(prefs, s.id)).apply();
        radioFill();
        radioPlaybackStatus();
    }

    // Задържане на OK върху станция или „Още“ при слушане.
    private void radioOptions(final RadioStation s) {
        final boolean playing = radioLayer != null, own = RadioStation.OWN.equals(s.genre);
        LinearLayout card = tvCard(s.name, s.genre), list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL); list.setClipChildren(false);
        if (!playing) list.addView(tvChoice(null, "Слушай", null, 1, () -> { tvDialogClose(); playRadio(s); }), lp(MP, u(62)));
        list.addView(tvChoice(null, RadioStation.favourite(prefs, s.id) ? "Махни от любимите" : "Добави в любимите", null, playing ? 1 : 0, () -> { tvDialogClose(); radioToggleFavourite(s); }), lpTopW(MP, u(62), playing ? 0 : u(10)));
        if (!s.website.isEmpty()) list.addView(tvChoice(null, "Отвори сайта", hostOf(s.website), 0, () -> { tvDialogClose(); openSite(new String[]{s.name, s.website, "", "Радио"}); }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Смени адреса на потока", prefs.contains("radio:" + s.id) ? "сменен" : null, 0, () -> { tvDialogClose(); radioAddress(s); }), lpTopW(MP, u(62), u(10)));
        if (playing) list.addView(tvChoice(null, "Всички раздели", null, 0, () -> { tvDialogClose(); showSectionMenu(); }), lpTopW(MP, u(62), u(10)));
        if (own && !playing) list.addView(tvChoice(null, "Премахни станцията", null, 2, () -> { tvDialogClose(); RadioStation.remove(prefs, s); radioFill(); }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Назад", null, 0, this::tvDialogClose), lpTopW(MP, u(62), u(10)));
        card.addView(list, lpTopW(MP, WC, u(22)));
        tvDialogShow(card, 720, list.getChildAt(0));
    }

    private static boolean webAddress(String text) {
        Uri uri = Uri.parse(text);
        return ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())) && uri.getHost() != null && !uri.getHost().isEmpty();
    }

    private void radioAddress(final RadioStation s) {
        final String original = s.streams.get(0);
        tvAskText("Адрес на потока", s.name + ". Ако го изтриеш, се връща вграденият адрес.", "https://", s.addresses(prefs).get(0), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI, "Запази и пусни", text -> {
            if (!text.isEmpty() && !webAddress(text)) { Toast.makeText(this, "Адресът трябва да започва с http:// или https://", Toast.LENGTH_LONG).show(); return false; }
            radioResolve(text, address -> {
                if (address.isEmpty() || address.equals(original)) prefs.edit().remove("radio:" + s.id).apply();
                else prefs.edit().putString("radio:" + s.id, address).apply();
                playRadio(s);
            });
            return true;
        });
    }

    // Адресите .pls и .m3u са списъци: потокът е записан вътре.
    private void radioResolve(final String address, final TvNameCb done) {
        if (!RadioStation.isList(address)) { ui.post(() -> done.done(address)); return; }
        SITE_NET.execute(() -> {
            String found = null;
            try { found = RadioStation.firstAddress(new String(siteBytes(address, 100000), "UTF-8")); } catch (Exception ignored) {}
            final String result = found == null ? address : found;
            ui.post(() -> { if (!isFinishing()) done.done(result); });
        });
    }

    // Нова станция: по име от отворения указател radio-browser.info или по адрес на поток.
    private void radioAdd() {
        tvAskText("Добави станция", "Напиши името на радиото или адреса на потока му.", "Име или https://…", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS, "Продължи", text -> {
            if (text.length() < 2) return false;
            if (webAddress(text)) radioResolve(text, this::radioName);
            else ui.post(() -> radioSearch(text));
            return true;
        });
    }

    private void radioName(final String stream) {
        tvAskText("Име на станцията", hostOf(stream), "Име", "", InputType.TYPE_CLASS_TEXT, "Добави и пусни", name -> {
            if (name.isEmpty()) return false;
            ui.post(() -> playRadio(RadioStation.add(prefs, name.length() > 40 ? name.substring(0, 40).trim() : name, stream, "")));
            return true;
        });
    }

    private void radioSearch(final String name) {
        LinearLayout card = tvCard("Търся „" + name + "“…", "В отворения указател radio-browser.info.");
        View cancel = tvTextButton("Отказ", 0, this::tvDialogClose);
        card.addView(cancel, lpTopW(MP, u(60), u(22)));
        tvDialogShow(card, 640, cancel);
        final Dialog asked = tvDialog;
        SITE_NET.execute(() -> {
            List<RadioStation> stations = null;
            for (String server : new String[]{"de1", "fi1"}) {
                try {
                    stations = RadioStation.found(new String(siteBytes("https://" + server + ".api.radio-browser.info/json/stations/search?hidebroken=true&order=votes&reverse=true&limit=60&name=" + Uri.encode(name), 2000000), "UTF-8"));
                    break;
                } catch (Exception ignored) {
                    // следващият сървър
                }
            }
            final List<RadioStation> found = stations;
            ui.post(() -> {
                if (isFinishing() || tvDialog != asked || asked == null) return; // отказано
                tvDialogClose();
                if (found == null) { showInfo("Добави станция", "Указателят не отговори. Опитай пак след малко или въведи адреса на потока."); return; }
                if (found.isEmpty()) { showInfo("Добави станция", "Няма намерена станция „" + name + "“. Опитай с друго изписване, например на латиница."); return; }
                ArrayList<String> labels = new ArrayList<>();
                for (RadioStation s : found) if (labels.size() < 20) labels.add(s.name + (s.genre.isEmpty() ? "" : "   ·   " + s.genre));
                tvChoose("Намерено за „" + name + "“", null, labels, -1, i -> {
                    RadioStation s = found.get(i);
                    playRadio(RadioStation.add(prefs, s.name, s.streams.get(0), s.website));
                });
            });
        });
    }

    // ---- слушане ----

    private int radioAddressAt, radioFails; // кой адрес се пробва и колко поредни неуспеха има
    private boolean radioGaveUp;
    private final Runnable radioRetryRun = this::radioStart;

    private void playRadio(RadioStation station) {
        if (radioLayer == null) radioOpen();
        radioStation = station;
        radioAddressAt = 0; radioFails = 0; radioGaveUp = false;
        prefs.edit().putString("radiolast", station.id).apply();
        radioLayer.show(station);
        radioStart();
        updateState();
    }

    @android.annotation.SuppressLint("UnsafeOptInUsageError")
    private void radioOpen() {
        teardownSite();
        ensureLayers();
        if (movieStore != null) movieStore.pause();
        appSection = SECTION_RADIO;
        menuHolder.setVisibility(View.GONE);
        nativeSurface.setVisibility(View.GONE);
        nativeLayer.setVisibility(View.VISIBLE);
        radioShelf = new TvShelf(this, U, "Станции", ModuleBrowser.WIDTH, ModuleBrowser.HEIGHT, 0, tiles(), new TvShelf.Actions() {
            @Override public void open(TvShelf.Card card) { if (card.data != radioStation) playRadio((RadioStation) card.data); }
            @Override public void hold(TvShelf.Card card) { radioToggleFavourite((RadioStation) card.data); }
        });
        radioFill();
        radioPlay = (LinearLayout) tvBarButton(IC_PAUSE, "Пауза", this::radioToggle);
        radioFavourite = (LinearLayout) tvBarButton(IC_STAR, "Любима", () -> { if (radioStation != null) radioToggleFavourite(radioStation); });
        radioLayer = new RadioPage(this, U, (canvas, edges, radius, id, waiter) -> { if (radioStation != null) tiles().draw(canvas, edges, radius, radioStation, hostOf(radioStation.website), waiter); }, radioShelf,
                radioPlay, tvBarButton(IC_PREVIOUS, "Предишна", () -> radioAdjacent(-1)), tvBarButton(IC_NEXT, "Следваща", () -> radioAdjacent(1)), radioFavourite,
                tvBarButton(IC_CLOCK, "Таймер", this::chooseSleep), tvBarButton(IC_SLIDERS, "Още", () -> { if (radioStation != null) radioOptions(radioStation); }));
        nativeLayer.addView(radioLayer, new FrameLayout.LayoutParams(MP, MP));
        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(12000).setReadTimeoutMs(15000).setUserAgent("TVSites Radio");
        DefaultLoadControl load = new DefaultLoadControl.Builder().setBufferDurationsMs(5000, 15000, 500, 1500)
                .setTargetBufferBytes(1024 * 1024).setPrioritizeTimeOverSizeThresholds(false).build();
        player = new ExoPlayer.Builder(this).setLoadControl(load).setMediaSourceFactory(new DefaultMediaSourceFactory(http)).build();
        radioListener = new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_READY) { radioFails = 0; radioGaveUp = false; }
                if (state == Player.STATE_ENDED) radioFailed();
                radioPlaybackStatus();
            }
            @Override public void onPlayWhenReadyChanged(boolean play, int reason) { radioPlaybackStatus(); }
            @Override public void onPlayerError(PlaybackException error) { radioFailed(); }
            @Override public void onMediaMetadataChanged(androidx.media3.common.MediaMetadata sent) {
                if (radioLayer != null && radioStation != null) radioLayer.setSong(radioStation.song(sent.title));
            }
        };
        player.addListener(radioListener);
        radioLayer.focusFirst();
    }

    private void radioStart() {
        ui.removeCallbacks(radioRetryRun);
        if (radioStation == null || player == null) return;
        List<String> addresses = radioStation.addresses(prefs);
        player.setMediaItem(MediaItem.fromUri(addresses.get(radioAddressAt % addresses.size())));
        player.prepare();
        player.setPlayWhenReady(true);
        radioPlaybackStatus();
    }

    // Потокът не се отвори или прекъсна: другите адреси на станцията, после пак отначало с по-дълго изчакване.
    private void radioFailed() {
        if (radioStation == null || player == null || radioGaveUp) return;
        int count = radioStation.addresses(prefs).size();
        radioFails++; radioAddressAt++;
        radioGaveUp = radioFails >= Math.max(4, 2 * count);
        ui.removeCallbacks(radioRetryRun);
        if (!radioGaveUp) ui.postDelayed(radioRetryRun, radioFails < count ? 300 : 2000L * (radioFails - count + 1));
        radioPlaybackStatus();
    }

    // След пауза продължава от това, което се излъчва сега.
    private void radioToggle() {
        if (player == null || radioStation == null) return;
        if (player.getPlayWhenReady() && !radioGaveUp) { ui.removeCallbacks(radioRetryRun); player.setPlayWhenReady(false); player.stop(); radioPlaybackStatus(); return; }
        radioFails = 0; radioGaveUp = false;
        radioStart();
    }

    private void radioAdjacent(int direction) {
        List<RadioStation> stations = RadioStation.queue(prefs);
        int at = 0;
        for (int i = 0; i < stations.size(); i++) if (stations.get(i).id.equals(radioStation.id)) at = i;
        playRadio(stations.get((at + direction + stations.size()) % stations.size()));
    }

    private void radioPlaybackStatus() {
        if (radioStation == null || player == null || radioLayer == null) return;
        boolean wanted = player.getPlayWhenReady() && !radioGaveUp, ready = player.getPlaybackState() == Player.STATE_READY;
        if (radioGaveUp) radioLayer.setState("Станцията не се отваря в момента. Избери друга или опитай пак.", TvTheme.WARNING, false);
        else if (!wanted) radioLayer.setState("ПАУЗА", TvTheme.MUTED, false);
        else if (ready) radioLayer.setState("НА ЖИВО", TvTheme.PLAYING, true);
        else radioLayer.setState(radioFails > 0 ? "Връзката прекъсна. Опитвам отново…" : "Свързване…", radioFails > 0 ? TvTheme.WARNING : TvTheme.MUTED, false);
        ((IconView) radioPlay.getChildAt(0)).show(wanted ? IC_PAUSE : IC_PLAY);
        ((TextView) radioPlay.getChildAt(1)).setText(wanted ? "Пауза" : "Пусни");
        boolean favourite = RadioStation.favourite(prefs, radioStation.id);
        TextView star = (TextView) radioFavourite.getChildAt(1);
        star.setText(favourite ? "В любими" : "Любима");
        star.setTextColor(favourite ? TvTheme.WARNING : TvTheme.TEXT);
    }

    // ---------- „Настройки“ ----------

    private void fillSettingsPage() {
        menu.setPadding(0, u(120), 0, u(56));
        pageHead("Настройки", null);
        String quality = qualityName(videoQuality());
        String[] names = {"Качество на видеото", "Таймер за заспиване", "Нова версия", "Изчисти кеша", "Автоматично чистене", "Дневник на потоците", "Диагностика", "Изход"};
        String[] now = {quality.substring(0, 1).toUpperCase(Locale.ROOT) + quality.substring(1), sleepAt == 0 ? "Изключен" : "Остават " + sleepLabel().toLowerCase(Locale.ROOT),
                updateAvail > 0 ? "Има версия 2." + updateAvail + ". Натисни OK за обновяване." : "Инсталирана е " + installedName() + ". Натисни OK за проверка.",
                cacheSizeText == null ? "Освобождава място" : "Заема " + cacheSizeText, autoSubText(), "Спирания, сайтове и часове", "Памет и състояние на приложението", "Затваря приложението"};
        int[] icons = {IC_MONITOR, IC_MOON, IC_REFRESH, IC_TRASH, IC_SPARK, IC_PULSE, IC_CHIP, IC_POWER};
        Runnable[] actions = {this::tvQualityDialog, this::chooseSleep, () -> { if (updateAvail > 0) askUpdate(updateAvail, updateUrl); else checkUpdate(); }, this::clearCacheNow,
                this::toggleAutoCache, this::showJournal, this::showDiagnostics, this::exitApp};
        LinearLayout row = null;
        for (int i = 0; i < names.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this); row.setClipChildren(false); row.setClipToPadding(false); row.setPadding(u(54), 0, u(54), 0);
                menu.addView(row, lpTopW(MP, u(112), u(i == 0 ? 26 : 18)));
            }
            int tint = updateAvail > 0 && i == 2 ? TvTheme.WARNING : TvTheme.BLUE_LIGHT;
            TextView state = text(now[i], 19, TvTheme.MUTED, tfMedium, true);
            View box = settingTile(icons[i], tint, names[i], state, actions[i]);
            if (i == 3) cacheSub = state;
            if (i == 4) autoSub = state;
            if (i == 6) memoryText = state;
            LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, MP, 1); if (i % 2 > 0) cell.leftMargin = u(18);
            row.addView(box, cell);
            if (firstTile == null) firstTile = box;
        }
        scanCache(false);
        menu.post(this::updateAppMemory);
    }

    // Плочка: икона, име и какво е включено сега.
    private View settingTile(int icon, int tint, String name, TextView state, final Runnable action) {
        LinearLayout box = new LinearLayout(this), texts = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL); box.setPadding(u(28), 0, u(22), 0);
        box.setFocusable(true); box.setClickable(true); box.setBackground(TvTheme.control(U, false)); box.setOnFocusChangeListener(TvTheme::focus);
        box.addView(new IconView(this, icon, tint), lp(u(32), u(32)));
        texts.setOrientation(LinearLayout.VERTICAL); texts.setDuplicateParentStateEnabled(true);
        texts.addView(text(name, 24, TvTheme.TEXT, tfCondBold, true));
        texts.addView(TvTheme.soft(state, tint == TvTheme.WARNING ? tint : TvTheme.MUTED), lpTopW(MP, WC, u(5)));
        LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(0, WC, 1); wide.leftMargin = u(22);
        box.addView(texts, wide);
        box.setOnClickListener(v -> action.run());
        return box;
    }

    private TvChan tvById(String id) {
        for (TvChan c : tvChans) if (c.id.equals(id)) return c;
        return null;
    }

    private TvGuidePanel newGuide(boolean overVideo) {
        return new TvGuidePanel(this, U, new TvGuidePanel.Actions() {
            @Override public void watch(String id) { tvWatch(tvById(id)); }
            @Override public void sources(String id) { TvChan c = tvById(id); if (c != null) tvChannelMenu(c); }
            @Override public void favourite(String id) {
                String key = "tvfav:" + id; prefs.edit().putBoolean(key, !prefs.getBoolean(key, false)).apply();
                if (overVideo) tvShowList(); else tvBuildContent();
            }
            @Override public void programme(String id, EpgGuide.Event event) { tvProgrammeDialog(tvById(id), event); }
            @Override public void timeline() { tvShowTimeline(overVideo ? tvPlayerGuide.selection() : tvOverviewGuide.selection()); }
            @Override public void menu() {
                if (overVideo) { tvListFavourites = !tvListFavourites; tvShowList(); }
                else if (!tvFocusFilters()) focusAppNavigation();
            }
            @Override public void retry() { tvGuideLoadedAt = 0; tvEpgLoad(); }
            @Override public void logo(Canvas canvas, RectF edges, float radius, String name, View waiter) { tvDrawPlate(canvas, edges, radius, name, waiter, !overVideo); }
        }, overVideo);
    }

    private ArrayList<TvGuidePanel.Channel> guideChannels(boolean filtered) {
        ArrayList<TvGuidePanel.Channel> out = new ArrayList<>();
        for (int i = 0; i < tvChans.size(); i++) {
            TvChan c = tvChans.get(i);
            boolean favourite = prefs.getBoolean("tvfav:" + c.id, false);
            if (filtered && tvFavouritesOnly && !favourite) continue;
            if (filtered && tvSel >= 0 && tvCatOfName(c.name) != tvSel) continue;
            out.add(new TvGuidePanel.Channel(c.id, c.name, favourite, i + 1));
        }
        return out;
    }

    // ---------- Последни страници ----------

    // Всеки ред във файла с настройките: адрес, сайт, време, заглавие (разделени с табулация).
    // Връща масиви {заглавие, адрес, сайт, време}, най-новата е първа.
    private ArrayList<String[]> loadRecent() {
        ArrayList<String[]> out = new ArrayList<>();
        String raw = prefs.getString("recent", "");
        for (String line : raw.split("\n")) {
            String[] p = line.split("\t", 4);
            if (p.length == 4 && p[0].startsWith("http")) {
                out.add(new String[]{p[3], p[0], p[1], p[2]});
            } else if (p.length == 3 && p[0].startsWith("http")) {
                out.add(new String[]{p[2], p[0], p[1], "0"});
            }
        }
        return out;
    }

    private static String oneLine(String s) {
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim();
    }

    // Заглавието на страницата без името на сайта накрая ("Филм - FilmiZip").
    private static String cleanTitle(String t, Uri uri) {
        if (t != null) {
            t = oneLine(t);
            int cut = -1;
            for (String sep : new String[]{" | ", " - ", " – ", " — ", " » ", " :: "}) {
                int i = t.lastIndexOf(sep);
                if (i > 8 && i > cut) cut = i;
            }
            if (cut > 0) t = t.substring(0, cut).trim();
        }
        if (t == null || t.length() < 2 || t.startsWith("http")) {
            String seg = uri.getLastPathSegment();
            t = seg == null ? String.valueOf(uri.getHost()) : seg.replace('-', ' ').replace('_', ' ');
        }
        if (t.length() > 70) t = t.substring(0, 67) + "...";
        return t;
    }

    // Запомня страницата, на която си в момента (вика се малко след всяка смяна на адреса,
    // при излизане от сайта и при изход). Началната страница на сайта не се записва.
    private void rememberPage() {
        if(movieOriginal)return;
        WebView w = web;
        if (w == null || allowedHost == null || menuHolder.getVisibility() == View.VISIBLE) return;
        String u = w.getUrl();
        if (u == null || !u.startsWith("http")) return;
        Uri uri = Uri.parse(u);
        String host = uri.getHost();
        if (host == null || !isOwnHost(host)) return;
        String path = uri.getPath();
        if ((path == null || path.isEmpty() || path.equals("/")) && uri.getQuery() == null) return;
        String title = cleanTitle(w.getTitle(), uri);
        String site = curSiteName.isEmpty() ? hostOf(u) : curSiteName;
        long now = System.currentTimeMillis();

        ArrayList<String[]> l = loadRecent();
        if (!l.isEmpty() && l.get(0)[1].equals(u) && l.get(0)[0].equals(title)
                && now - parseLong(l.get(0)[3]) < 120000L) return;
        for (int i = l.size() - 1; i >= 0; i--) {
            if (l.get(i)[1].equals(u)) l.remove(i);
        }
        l.add(0, new String[]{title, u, site, String.valueOf(now)});
        while (l.size() > RECENT_MAX) l.remove(l.size() - 1);
        StringBuilder sb = new StringBuilder();
        for (String[] e : l) {
            sb.append(e[1]).append('\t').append(oneLine(e[2])).append('\t')
                    .append(e[3]).append('\t').append(oneLine(e[0])).append('\n');
        }
        prefs.edit().putString("recent", sb.toString()).apply();
    }

    private void openRecent(String[] rec) {
        String[] s = findSite(rec[1], rec[2]);
        openSite(new String[]{s[0], rec[1], s.length > 2 ? s[2] : "", s.length > 3 ? s[3] : ""});
    }

    // ---------- Кеш ----------

    private static long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long s = 0;
        File[] l = f.listFiles();
        if (l != null) {
            for (File c : l) s += dirSize(c);
        }
        return s;
    }

    private static void deleteTree(File f, boolean keepSelf) {
        if (f == null || !f.exists()) return;
        File[] l = f.listFiles();
        if (l != null) {
            for (File c : l) deleteTree(c, false);
        }
        if (!keepSelf) f.delete();
    }

    private static String mb(long bytes) {
        return Math.round(bytes / 1048576.0) + " МБ";
    }

    private final AtomicBoolean scanBusy = new AtomicBoolean();
    private volatile boolean scanDecide;

    private void refreshCacheLabel() {
        scanCache(false);
    }

    // Смята размера на кеша на заден план (само едно измерване наведнъж) и го показва.
    // При decide=true решава и дали да чисти: автоматично над 200 МБ (ако е включено),
    // иначе пита над 150 МБ.
    private void scanCache(boolean decide) {
        if (decide) scanDecide = true;
        if (!scanBusy.compareAndSet(false, true)) return;
        disk(new Runnable() {
            @Override
            public void run() {
                long s = 0;
                try {
                    s = dirSize(getCacheDir());
                } finally {
                    scanBusy.set(false);
                }
                final long size = s;
                final boolean d = scanDecide;
                scanDecide = false;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        showCacheSize(size);
                        if (d) decideCache(size);
                    }
                });
            }
        });
    }

    private void showCacheSize(long size) {
        cacheSizeText = mb(size);
        if (cacheSub != null) cacheSub.setText("Заема " + cacheSizeText);
        if (capCache != null) capCache.setText(cacheSizeText);
        if (logShown()) refreshLog(Math.max(1, logList.getSelectedItemPosition()));
    }

    // Ако кешът е изчистен ръчно и е малък, не се прави нищо.
    private void decideCache(final long size) {
        if (menuHolder.getVisibility() != View.VISIBLE) return;
        if (autoCacheOn()) {
            if (size >= CACHE_AUTO_BYTES) clearCache(true);
            return;
        }
        if (size < CACHE_ASK_BYTES) return;
        long last = prefs.getLong("cacheAsk", 0);
        if (System.currentTimeMillis() - last < CACHE_ASK_EVERY_MS) return;
        prefs.edit().putLong("cacheAsk", System.currentTimeMillis()).apply();
        tvAsk("Кешът е голям", "Заема " + mb(size) + ". Да се изчисти ли? Няма да изтрие сайтовете и входовете ти.", "Изчисти", this::clearCacheNow, "Не сега");
    }

    // Сменя между нормална и мобилна версия за отворения сайт, запомня избора и презарежда.
    private void toggleSiteMode() {
        if (allowedHost == null || web == null) return;
        boolean toMobile = !"mobile".equals(curMode);
        prefs.edit().putString("mode:" + allowedHost, toMobile ? "mobile" : "normal").apply();
        curMode = toMobile ? "mobile" : "";
        web.getSettings().setUserAgentString(toMobile ? MOBILE_UA : null);
        Toast.makeText(this, toMobile ? "Мобилна версия" : "Нормална версия",
                Toast.LENGTH_SHORT).show();
        hideLog();
        web.reload();
    }

    private boolean autoCacheOn() {
        return prefs.getBoolean("autoCache", true);
    }

    private void toggleAutoCache() {
        boolean on = !autoCacheOn();
        prefs.edit().putBoolean("autoCache", on).apply();
        Toast.makeText(this, on ? "Автоматичното чистене е включено (над 200 МБ)"
                : "Автоматичното чистене е изключено", Toast.LENGTH_SHORT).show();
        if (autoSub != null) autoSub.setText(autoSubText());
    }

    private void clearCacheNow() {
        clearCache(false);
    }

    // Обхождането на файлове е на заден план; само самото WebView се чисти от главната нишка.
    private void clearCache(final boolean quiet) {
        final boolean keepUpdates = pendingApk != null;
        disk(new Runnable() {
            @Override
            public void run() {
                final long before = dirSize(getCacheDir());
                // Старият свален файл за актуализация вече не трябва, освен ако чака инсталиране.
                File[] l = getCacheDir().listFiles();
                if (l != null) {
                    for (File c : l) {
                        if (c.getName().equals("WebView")) continue;
                        if (c.getName().equals("updates") && keepUpdates) continue;
                        deleteTree(c, false);
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        clearWebCache();
                        // Браузърът трие на заден план, затова размерът се мери малко по-късно.
                        root.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                reportCleared(before, quiet);
                            }
                        }, 1500);
                    }
                });
            }
        });
    }

    private void clearWebCache() {
        if (web != null) {
            web.clearCache(true);
            return;
        }
        // Без отворена страница чистим през кратко живо WebView, за да е безопасно.
        try {
            WebView tmp = new WebView(this);
            tmp.clearCache(true);
            tmp.destroy();
        } catch (Throwable ignored) {
        }
    }

    private void reportCleared(final long before, final boolean quiet) {
        disk(new Runnable() {
            @Override
            public void run() {
                final long after = dirSize(getCacheDir());
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        Toast.makeText(MainActivity.this,
                                (quiet ? "Кешът е изчистен автоматично: " : "Изчистено: ")
                                        + mb(Math.max(0, before - after))
                                        + " (остава " + mb(after) + ")", Toast.LENGTH_LONG).show();
                        showCacheSize(after);
                    }
                });
            }
        });
    }

    // ---------- Отваряне на сайт ----------

    private void openSite(String[] site) {
        if (appBar != null) appBar.setVisibility(View.GONE);
        // Switching sections releases the previous section before creating a browser.
        tvReset();
        closeNative(false);
        destroyWeb();
        String url = site[1];
        String mode = site.length > 2 ? site[2] : "";
        allowedHost = Uri.parse(url).getHost();
        siteRaw = rawHost(allowedHost);
        siteReturn = null;
        cursorTemp = false;
        scrollMode = false;
        hovering = false;
        cancelOk();
        curSiteName = site[0];
        // Личният избор на потребителя (от журнала) е по-важен от настройката по подразбиране.
        String chosen = prefs.getString("mode:" + allowedHost, null);
        if (chosen != null) mode = chosen.equals("mobile") ? "mobile" : "";
        curMode = mode;
        cursorEnabled = allowedHost == null || !cursorOff.contains(allowedHost);
        clearHistoryPending = false;
        pageUrl = null;
        synchronized (hostCounts) {
            hostCounts.clear();
        }
        synchronized (mediaPlaylists) {
            mediaPlaylists.clear();
        }
        synchronized (mediaFiles) {
            mediaFiles.clear();
        }
        reqTotal.set(0);
        reqBlocked.set(0);
        prefs.edit().putString("lastUrl", url).putString("lastName", site[0]).apply();
        logEvent("Отворен сайт: " + site[0] + (curMode.isEmpty() ? "" : " (" + curMode + ")"), true);

        if (web == null) createWebView();
        applyUserAgent();

        menuHolder.setVisibility(View.GONE);
        showWebsiteToolbar();
        web.setVisibility(View.VISIBLE);
        startWatch();

        // Курсорът започва в средата на екрана.
        cx = (root.getWidth() > 0 ? root.getWidth() : 1920) / 2f;
        cy = (root.getHeight() > 0 ? root.getHeight() : 1080) / 2f;
        updateCursor();
        pokeCursor();

        showSplash(site[0], hostOf(site[1]));
        web.loadUrl(url);
        web.requestFocus();
    }

    // Мобилна или десктоп версия по сайт (според curMode).
    private void applyUserAgent() {
        String ua = null;
        if ("mobile".equals(curMode)) ua = MOBILE_UA;
        else if ("desktop".equals(curMode)) ua = DESKTOP_UA;
        web.getSettings().setUserAgentString(ua);
    }

    private void createWebView() {
        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        // Ненужни възможности: по-малко работа и по-малко повърхност за реклами.
        s.setGeolocationEnabled(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if(v!=web)return new WebResourceResponse("text/plain","utf-8",new java.io.ByteArrayInputStream(new byte[0]));
                String host = r.getUrl().getHost();
                reqTotal.incrementAndGet();
                if (host != null) {
                    synchronized (hostCounts) {
                        Integer c = hostCounts.get(host);
                        hostCounts.put(host, c == null ? 1 : c + 1);
                    }
                }
                // Празен отговор за блокираните домейни (скриптове, рамки, картинки).
                if ((tvRawPage || siteRaw) && host != null ? inSet(userBlocked, host) : isBlocked(host)) {
                    reqBlocked.incrementAndGet();
                    return new WebResourceResponse("text/plain", "utf-8",
                            new java.io.ByteArrayInputStream(new byte[0]));
                }
                maybeRecordMedia(r);
                TvSitePlayer page = tvSitePlayer;
                if (page != null) page.requested(r.getUrl().toString(), SystemClock.uptimeMillis());
                // Discovery only needs the addresses. A player in a cross-origin frame
                // must not decode media behind the native player.
                if (v == tvSearchWeb && tvSearchMedia(r)) {
                    return new WebResourceResponse("text/plain", "utf-8",
                            new java.io.ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(v, r);
            }

            @Override public boolean shouldOverrideUrlLoading(WebView v,String url){
                return movieOriginal && (!MovieResolver.http(url) || isBlocked(Uri.parse(url).getHost()));
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if(movieOriginal && movieSitePlayer!=null)return isBlocked(r.getUrl().getHost()) || !movieSitePlayer.allowsNavigation(r.getUrl().toString(),r.isForMainFrame());
                // Вътрешна връзка от страницата за грешка: "Към менюто".
                if ("tvsites".equals(r.getUrl().getScheme())) {
                    root.post(new Runnable() {
                        @Override
                        public void run() {
                            backToMenu();
                        }
                    });
                    return true;
                }
                // Блокира пренасочвания на главната страница към други домейни (реклами).
                String host = r.getUrl().getHost();
                return r.isForMainFrame() && host != null && allowedHost != null
                        && !isOwnHost(host);
            }

            @Override
            public void onPageStarted(WebView v, String u, Bitmap favicon) {
                if(v!=web)return;
                if (u != null && u.startsWith("http")) {
                    if (!tvCapturing && !tvSite && !movieOriginal) cacheCheckOnZap();
                    pageUrl = u;
                    // Нова страница: старите видео адреси вече не важат.
                    synchronized (mediaPlaylists) {
                        mediaPlaylists.clear();
                    }
                    synchronized (mediaFiles) {
                        mediaFiles.clear();
                    }
                }
            }

            // Вика се и при преходи вътре в сайта без ново зареждане. Страницата се запомня
            // след няколко секунди, ако си останал на нея (не при бързо прелистване).
            @Override
            public void doUpdateVisitedHistory(WebView v, String u, boolean isReload) {
                if(movieOriginal)return;
                ui.removeCallbacks(rememberTick);
                if (u != null && u.startsWith("http")) ui.postDelayed(rememberTick, 6000);
            }

            @Override
            public void onPageFinished(WebView v, String u) {
                if (v != web) return;
                if(movieOriginal && movieSitePlayer!=null){movieSitePlayer.pageReady();return;}
                // След връщане към менюто чистим историята, за да не се връщаме в празна страница.
                if (clearHistoryPending && "about:blank".equals(u)) {
                    v.clearHistory();
                    clearHistoryPending = false;
                }
                if (u != null && u.startsWith("http")) hideSplash();
                if (tvSite && tvSitePlayer != null) tvSitePlayer.show(); // презаредена страница: пак на цял екран
                if (tvCapturing && u != null && u.startsWith("http")) tvPageFinished(true);
            }

            // Страница с код 404 или 5xx (няма такъв филм там): минава на следващия източник.
            @Override
            public void onReceivedHttpError(WebView v, WebResourceRequest r,
                                            WebResourceResponse resp) {
                if(v!=web)return;
                if (r != null && resp != null && tvSitePlayer != null) tvSitePlayer.refused(r.getUrl().toString(), resp.getStatusCode(), "", SystemClock.uptimeMillis());
                if (r == null || resp == null || !r.isForMainFrame()) return;
                if(resp.getStatusCode()>=400 && movieOriginal && movieSitePlayer!=null){movieSitePlayer.failed();return;}
                if (resp.getStatusCode() >= 400 && tvCapturing) {
                    tvCaptureError("код " + resp.getStatusCode(), resp.getStatusCode());
                    return;
                }
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError err) {
                if(v!=web)return;
                String desc = err == null ? "" : String.valueOf(err.getDescription());
                if (r == null || desc.contains("ERR_ABORTED")) return;
                if (tvSitePlayer != null) tvSitePlayer.refused(r.getUrl().toString(), 0, desc, SystemClock.uptimeMillis());
                if (!r.isForMainFrame()) return;
                String u = r.getUrl().toString();
                if (!u.startsWith("http")) return;
                logEvent("Грешка при зареждане: " + r.getUrl().getHost() + " " + desc);
                if(movieOriginal && movieSitePlayer!=null){movieSitePlayer.failed();return;}
                if (tvCapturing) {
                    tvCaptureError(desc, 0);
                    return;
                }
                if (tvSite) return; // tvSiteRun минава на друг сайт, ако картината не се върне
                showErrorPage(v, u, desc);
            }

            // Системата е спряла процеса на страницата (най-често от липса на памет).
            // Без това приложението се затваря изцяло.
            @Override
            public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) {
                final boolean crashed = d != null && d.didCrash();
                root.post(new Runnable() {
                    @Override
                    public void run() {
                        if(v==web)recoverFromRendererLoss(crashed);
                    }
                });
                return true;
            }
        });

        chromeClient = new WebChromeClient() {
            @Override public boolean onConsoleMessage(android.webkit.ConsoleMessage message){
                if (tvSitePlayer != null) {
                    if (tvSitePlayer.console(message.message(), SystemClock.uptimeMillis())) return true;
                    if (message.messageLevel() == android.webkit.ConsoleMessage.MessageLevel.ERROR && nz(message.message()).contains("SyntaxError")) {
                        TvTrouble.Site site = tvSiteNow();
                        if (site != null) site.script = true;
                    }
                }
                return movieOriginal && movieSitePlayer!=null && movieSitePlayer.console(message.message());
            }
            @Override
            public void onShowCustomView(View view, CustomViewCallback cb) {
                if (tvCapturing || tvSite) {
                    // Страницата на канал: скрита е или вече е на цял екран под лентата на приложението.
                    cb.onCustomViewHidden();
                    return;
                }
                // Цял екран за видеото
                customView = view;
                customCallback = cb;
                root.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                web.setVisibility(View.GONE);
                if (cursor != null) cursor.bringToFront(); // курсорът е над видеото
                cursorIdle = true; // OK пуска/спира, докато не мръднеш със стрелка
                updateState();
            }

            @Override
            public void onHideCustomView() {
                if (customView == null) return;
                endSwipe(true);
                root.removeView(customView);
                customView = null;
                web.setVisibility(View.VISIBLE);
                if (customCallback != null) customCallback.onCustomViewHidden();
                updateState();
            }

            @Override
            public boolean onCreateWindow(WebView v, boolean d, boolean g, android.os.Message m) {
                return false; // без изскачащи прозорци
            }

            @Override
            public void onProgressChanged(WebView v, int p) {
                if(v!=web)return;
                if (loadBar == null) return;
                String u = v.getUrl();
                boolean real = u != null && u.startsWith("http");
                if (real && p < 100) {
                    loadBar.setVisibility(View.VISIBLE);
                    loadBar.setScaleX(p / 100f);
                } else {
                    loadBar.setVisibility(View.GONE);
                }
                if (real && p >= 60 && !movieOriginal) hideSplash();
            }
        };
        web.setWebChromeClient(chromeClient);

        // WebView е винаги веднага над менюто, под курсора и панелите.
        root.addView(web, 1, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Останалите слоеве се правят само веднъж (WebView може да се създава наново след срив).
        ensureLayers();
    }

    // Страницата е спряна от системата: връщаме се в менюто със съобщение вместо да се затваря всичко.
    private void recoverFromRendererLoss(boolean crashed) {
        if (web == null) return; // страницата вече е затворена
        if(movieOriginal){movieNextSource();return;}
        if (tvCapturing) {
            // Скритата страница за търсене на поток е спряна: пробва се следващата стъпка.
            tvCaptureError("страницата е спряна от системата", 0);
            return;
        }
        if (tvSite) {
            tvDropped("страницата е спряна от системата");
            return;
        }
        root.removeCallbacks(cacheWatch);
        endSwipe(true);
        if (customView != null) {
            root.removeView(customView);
            customView = null;
            customCallback = null;
        }
        logEvent("Страницата е спряна от системата" + (crashed ? " (срив)" : " (липса на памет)"));
        destroyWeb();
        backToMenu();
        showInfo("Страницата беше спряна",
                (crashed ? "Страницата се срина." : "Системата спря страницата, защото приставката остана без памет.")
                        + "\n\nОтвори сайта отново. Ако се повтаря, в Опции (задръж OK) смени "
                        + "\"Версия на сайта\" на мобилна - тя е по-лека.");
    }

    private static String stripWww(String host) {
        return host.startsWith("www.") ? host.substring(4) : host;
    }

    // Затваря WebView и освобождава паметта му (бисквитките остават записани).
    private void showWebsiteToolbar(){
        if(web==null || tvCapturing)return;
        if(websiteToolbar!=null)root.removeView(websiteToolbar);
        websiteToolbar=new LinearLayout(this);websiteToolbar.setGravity(Gravity.CENTER_VERTICAL);websiteToolbar.setPadding(u(32),0,u(32),0);websiteToolbar.setBackgroundColor(TvTheme.BACKGROUND);
        websiteToolbar.setClipChildren(false);websiteToolbar.setClipToPadding(false);
        TextView address=text(curSiteName+"   ·   "+(allowedHost==null?"":stripWww(allowedHost)),20,TvTheme.MUTED,tfMedium,true);
        address.setGravity(Gravity.CENTER_VERTICAL);address.setFocusable(true);address.setClickable(true);address.setPadding(u(20),0,u(20),0);address.setBackground(TvTheme.control(U,false));address.setOnClickListener(v->askAddress());
        View[] items={tvDashboardPill(IC_GRID,"Сайтове",()->showSection(SECTION_SITES)),tvDashboardPill(IC_REFRESH,"Презареди",()->{if(web!=null)web.reload();}),
                tvDashboardPill(IC_SHIELD,siteRaw?"Филтър: спрян":"Филтър",()->toggleSiteFilter()),address,
                tvDashboardPill(IC_CURSOR,"Курсор",()->toggleCursor()),tvDashboardPill(IC_SLIDERS,"Опции",()->showLog()),tvDashboardPill(IC_BARS,"Меню",()->showSectionMenu())};
        for(int i=0;i<items.length;i++){LinearLayout.LayoutParams il=items[i]==address?new LinearLayout.LayoutParams(0,u(50),1f):lp(WC,u(50));if(i>0)il.leftMargin=u(12);websiteToolbar.addView(items[i],il);}
        root.addView(websiteToolbar,new FrameLayout.LayoutParams(MP,u(86),Gravity.TOP));FrameLayout.LayoutParams page=(FrameLayout.LayoutParams)web.getLayoutParams();page.topMargin=u(86);web.setLayoutParams(page);
    }

    private volatile boolean siteRaw; // отвореният сайт е без филтъра за реклами

    private boolean rawHost(String host) {
        return host != null && prefs.getStringSet("rawHosts", Collections.<String>emptySet()).contains(stripWww(host));
    }

    // Плеърът на някои сайтове чака рекламите си и с филтъра остава на точки. Без него страницата е както на компютъра.
    private void toggleSiteFilter() {
        if (web == null || allowedHost == null) return;
        siteRaw = !siteRaw;
        HashSet<String> raw = new HashSet<>(prefs.getStringSet("rawHosts", Collections.<String>emptySet()));
        if (siteRaw) raw.add(stripWww(allowedHost));
        else raw.remove(stripWww(allowedHost));
        prefs.edit().putStringSet("rawHosts", raw).apply();
        logEvent("Филтърът за реклами е " + (siteRaw ? "спрян" : "пуснат") + " за " + allowedHost);
        Toast.makeText(this, siteRaw ? "Сайтът се отваря с рекламите си, както на компютъра." : "Рекламите на сайта пак се спират.", Toast.LENGTH_LONG).show();
        web.reload();
        showWebsiteToolbar();
        websiteToolbar.getChildAt(2).requestFocus();
    }

    private void destroyWeb() {
        siteRaw = false;
        WebView previous=web;web=null;
        if(websiteToolbar!=null){root.removeView(websiteToolbar);websiteToolbar=null;}
        if(previous==null)return;
        try{CookieManager.getInstance().flush();}catch(Exception ignored){}
        try{previous.stopLoading();}catch(Exception ignored){}
        try{previous.onPause();}catch(Exception ignored){}
        try{previous.setWebViewClient(null);previous.setWebChromeClient(null);}catch(Exception ignored){}
        try{root.removeView(previous);previous.removeAllViews();}catch(Exception ignored){}
        try{previous.destroy();}catch(Exception ignored){}
    }

    // Спира всичко, което върви в сайта, и изхвърля страницата напълно:
    // паметта се освобождава и всеки сайт започва на чисто.
    private void teardownSite() {
        tvReset();
        endSwipe(true);
        cancelOk();
        cursorTemp = false;
        scrollMode = false;
        hovering = false;
        if (cursor != null) cursor.setScroll(false);
        ui.removeCallbacks(rememberTick);
        rememberPage();
        root.removeCallbacks(cacheWatch);
        closeNative(false);
        if (logPanel != null) logPanel.setVisibility(View.GONE);
        if (customView != null && chromeClient != null) chromeClient.onHideCustomView();
        destroyWeb();
        menuHolder.setVisibility(View.VISIBLE);
        resetOverlays();
        updateState();
    }

    // Връща към менюто и спира всичко, което върви.
    private void backToMenu() {
        if (menuHolder.getVisibility() != View.VISIBLE) logEvent("Връщане към менюто");
        teardownSite();
        fillMenu();
        scanCache(true);
        Runnable back = siteReturn;
        siteReturn = null;
        if (back != null) back.run();
    }

    // Пълно затваряне: приложението и процесът му се прекратяват.
    private void exitApp() {
        logEvent("Изход с бутона");
        siteReturn = null;
        ui.removeCallbacks(rememberTick);
        rememberPage();
        exiting = true;
        root.removeCallbacks(cacheWatch);
        closeNative(false);
        if (web != null) {
            web.stopLoading();
            web.loadUrl("about:blank");
        }
        finishAndRemoveTask();
    }

    private boolean nativeActive() {
        return nativeLayer != null && nativeLayer.getVisibility() == View.VISIBLE;
    }

    private boolean webActive() {
        return web != null && web.getVisibility() == View.VISIBLE
                && customView == null && !logShown() && !nativeActive();
    }

    private void updateState() {
        if (appBar != null) {
            boolean viewing = movieActive!=null || tvMode || nativeActive() || (web != null && web.getVisibility() == View.VISIBLE) || customView != null;
            if (cover != null && !coverBar) viewing = true;
            appBar.setVisibility(viewing ? View.GONE : View.VISIBLE);
            if (!viewing) appBar.bringToFront();
            updateAppMemory();
        }
        if (cursor != null) {
            boolean can = webActive() || (customView != null && !logShown() && !nativeActive());
            cursor.setVisibility(can && cursorOn() && (!cursorIdle || scrollMode)
                    ? View.VISIBLE : View.GONE);
            if (!can && scrollMode) {
                scrollMode = false;
                endSwipe(true);
                cursor.setScroll(false);
            }
        }
        // Докато гледаш, екранът не заспива.
        boolean inSite = customView != null || nativeActive()
                || (web != null && web.getVisibility() == View.VISIBLE);
        // Флагът се сменя само при промяна. Всяка смяна кара системата да преизчислява
        // прозореца, а тук се минава при всяко натискане на стрелка (движение на курсора).
        if (inSite != keepOn) {
            keepOn = inSite;
            if (inSite) {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } else {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        }
    }

    private boolean keepOn;

    // ---------- Зареждане, грешки и подсказки ----------

    private void buildLoadingUi() {
        splash = new FrameLayout(this);
        splash.setBackground(TvTheme.background());
        splash.setVisibility(View.GONE);
        splashBox = new LinearLayout(this);
        splashBox.setOrientation(LinearLayout.VERTICAL);
        splashBox.setGravity(Gravity.CENTER_HORIZONTAL);
        splash.addView(splashBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        root.addView(splash, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        loadBar = new View(this);
        loadBar.setBackgroundColor(TvTheme.BLUE);
        loadBar.setPivotX(0f);
        loadBar.setScaleX(0f);
        loadBar.setVisibility(View.GONE);
        root.addView(loadBar, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));

        hintChip = text("", 21, TvTheme.TEXT, tfMedium, true);
        hintChip.setPadding(u(30), u(15), u(30), u(15));
        hintChip.setBackground(TvTheme.panel(u(12), 0xF0141C25, 0, 0));
        hintChip.setVisibility(View.GONE);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        hlp.bottomMargin = dp(44);
        root.addView(hintChip, hlp);
    }

    // Екран "Зареждане" с иконата на сайта, докато страницата се появи.
    private void showSplash(String name, String host) {
        if (splash == null) return;
        splashBox.removeAllViews();
        final TvShelf.Card card = ModuleBrowser.site(new String[]{name, ""}, host, host);
        final RectF edges = new RectF();
        splashBox.addView(new View(this) {
            @Override protected void onDraw(Canvas canvas) { edges.set(0, 0, getWidth(), getHeight()); tiles().picture(canvas, edges, 16 * U, card, this); }
        }, lp(u(432), u(240)));
        ProgressBar wait = new ProgressBar(this);
        wait.setIndeterminate(true);
        wait.getIndeterminateDrawable().setColorFilter(TvTheme.BLUE, PorterDuff.Mode.SRC_IN);
        splashBox.addView(wait, lpTopW(u(52), u(52), u(34)));
        splashBox.addView(text("Зареждане…", 22, TvTheme.MUTED, tfMedium, true), lpTopW(WC, WC, u(12)));

        splash.animate().cancel();
        splash.setAlpha(1f);
        splash.setVisibility(View.VISIBLE);
        root.removeCallbacks(splashTimeout);
        root.postDelayed(splashTimeout, 15000);
    }

    private void hideSplash() {
        root.removeCallbacks(splashTimeout);
        if (splash == null || splash.getVisibility() != View.VISIBLE) return;
        if (splash.getAlpha() < 0.99f) return; // вече се скрива
        splash.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
            @Override
            public void run() {
                splash.setVisibility(View.GONE);
                maybeShowHint();
            }
        }).start();
    }

    // Скрива всички временни слоеве (при връщане към менюто).
    private void resetOverlays() {
        root.removeCallbacks(splashTimeout);
        root.removeCallbacks(hideHint);
        if (splash != null) {
            splash.animate().cancel();
            splash.setVisibility(View.GONE);
        }
        if (hintChip != null) {
            hintChip.animate().cancel();
            hintChip.setVisibility(View.GONE);
        }
        if (loadBar != null) loadBar.setVisibility(View.GONE);
    }

    // Първите няколко пъти показва кратка подсказка как се управлява сайтът.
    private void maybeShowHint() {
        if (hintChip == null || web == null || web.getVisibility() != View.VISIBLE) return;
        if (menuHolder.getVisibility() == View.VISIBLE) return;
        int n = prefs.getInt("hintCount3", 0);
        if (n >= 4) return;
        prefs.edit().putInt("hintCount3", n + 1).apply();
        hintChip.setText("Назад  Към менюто        Задръж OK  Опции        Двойно OK  Превъртане");
        hintChip.animate().cancel();
        hintChip.setAlpha(0f);
        hintChip.setVisibility(View.VISIBLE);
        hintChip.animate().alpha(1f).setDuration(250).start();
        root.removeCallbacks(hideHint);
        root.postDelayed(hideHint, 7000);
    }

    // Приятелска страница вместо грозната грешка на браузъра.
    private void showErrorPage(WebView v, String url, String desc) {
        hideSplash();
        if (loadBar != null) loadBar.setVisibility(View.GONE);
        String u = TextUtils.htmlEncode(url);
        String html = "<!doctype html><html><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>"
                + "body{margin:0;min-height:100vh;display:flex;align-items:center;"
                + "justify-content:center;background:linear-gradient(135deg,#140c3a,#241261 55%,#0e1a55);"
                + "font-family:sans-serif;color:#fff;text-align:center}"
                + ".c{max-width:780px;padding:40px}"
                + ".i{font-size:80px;line-height:1;margin-bottom:16px}"
                + "h1{font-size:46px;margin:0 0 16px}"
                + "p{font-size:25px;color:#c9c3f5;line-height:1.45;margin:0 0 40px}"
                + "a{display:inline-block;margin:8px 12px;padding:22px 48px;border-radius:18px;"
                + "font-size:28px;font-weight:700;text-decoration:none;color:#fff;background:#3b3680;"
                + "border:4px solid transparent}"
                + "a.p{background:linear-gradient(90deg,#7c3aed,#d62bb8)}"
                + "a:focus{border-color:#ffb020;outline:none}"
                + "small{display:block;margin-top:44px;color:#7f87b8;font-size:17px}"
                + "</style></head><body><div class='c'><div class='i'>&#9888;</div>"
                + "<h1>Страницата не се зареди</h1>"
                + "<p>Провери дали приставката е свързана с интернет и опитай пак. "
                + "Ако проблемът остане, сайтът може да е временно недостъпен.</p>"
                + "<a class='p' href='" + u + "' autofocus>Опитай пак</a>"
                + "<a href='tvsites://menu'>Към менюто</a>"
                + "<small>" + TextUtils.htmlEncode(desc == null ? "" : desc) + "</small>"
                + "</div></body></html>";
        v.loadDataWithBaseURL(url, html, "text/html", "utf-8", url);
    }

    // ---------- Блокиране на домейни ----------

    // Проверка по домейна и по всичките му родителски домейни (a.b.c.com, b.c.com, c.com).
    private static boolean inSet(java.util.Set<String> set, String host) {
        if (set.isEmpty()) return false;
        String h = host;
        while (true) {
            if (set.contains(h)) return true;
            int i = h.indexOf('.');
            if (i < 0) return false;
            h = h.substring(i + 1);
        }
    }

    // Решението за всеки домейн се помни: една страница праща стотици заявки към едни и същи
    // домейни, а проверката се прави за всяка от тях.
    private final ConcurrentHashMap<String, Boolean> blockCache = new ConcurrentHashMap<>();

    private boolean isBlocked(String host) {
        if (host == null) return false;
        Boolean cached = blockCache.get(host);
        if (cached != null) return cached;
        boolean b;
        if (inSet(userAllowed, host)) b = false;
        else if (inSet(userBlocked, host)) b = true;
        else if (inSet(cfgAllowed, host)) b = false;
        else if (inSet(cfgBlocked, host)) b = true;
        else b = inSet(BLOCKED_SET, host);
        if (blockCache.size() > 3000) blockCache.clear();
        blockCache.put(host, b);
        return b;
    }

    private boolean isOwnHost(String host) {
        if (allowedHost == null) return false;
        String base = stripWww(allowedHost);
        if (host.equals(base) || host.endsWith("." + base)) return true;
        return false;
    }

    // Последните две части на адреса (пример.com), без да различава поддомейните.
    private static String siteBase(String host) {
        int last = host.lastIndexOf('.');
        if (last <= 0) return host;
        int prev = host.lastIndexOf('.', last - 1);
        return prev < 0 ? host : host.substring(prev + 1);
    }

    private void loadLists() {
        userBlocked.addAll(prefs.getStringSet("blocked", new HashSet<String>()));
        userAllowed.addAll(prefs.getStringSet("allowed", new HashSet<String>()));
        cursorOff.addAll(prefs.getStringSet("cursorOff", new HashSet<String>()));
        blockCache.clear();
    }

    private void saveLists() {
        prefs.edit()
                .putStringSet("blocked", new HashSet<String>(userBlocked))
                .putStringSet("allowed", new HashSet<String>(userAllowed))
                .putStringSet("cursorOff", new HashSet<String>(cursorOff))
                .apply();
    }

    private void toggleBlock(String host) {
        if (isBlocked(host)) {
            userBlocked.remove(host);
            userAllowed.add(host);
        } else {
            userAllowed.remove(host);
            userBlocked.add(host);
        }
        blockCache.clear();
        saveLists();
    }

    private void toggleCursor() {
        cursorEnabled = !cursorEnabled;
        if (allowedHost != null) {
            if (cursorEnabled) cursorOff.remove(allowedHost);
            else cursorOff.add(allowedHost);
            saveLists();
        }
        Toast.makeText(this, cursorEnabled
                ? "Курсорът е включен: стрелките го местят, OK кликва"
                : "Курсорът е изключен: стрелките местят фокуса по страницата, OK натиска",
                Toast.LENGTH_LONG).show();
        updateState();
    }

    // Запомня адресите на видео потоци, които страницата зарежда.
    // 1 = плейлист (.m3u8, .mpd), 2 = видео файл (.mp4), 0 = друго.
    // Без копиране на адреса: тази проверка минава за всяка заявка на страницата.
    private static int mediaKind(String url) {
        int kind = 0;
        for (int i = url.indexOf('.'); i >= 0; i = url.indexOf('.', i + 1)) {
            if (url.regionMatches(true, i, ".m3u8", 0, 5)
                    || url.regionMatches(true, i, ".mpd", 0, 4)) {
                return 1;
            }
            if (url.regionMatches(true, i, ".mp4", 0, 4)) kind = 2;
        }
        return kind;
    }

    private void maybeRecordMedia(WebResourceRequest r) {
        String url = r.getUrl().toString();
        int kind = mediaKind(url);
        if (kind == 0) return;
        LinkedHashMap<String, HashMap<String, String>> target =
                kind == 1 ? mediaPlaylists : mediaFiles;
        int cap = kind == 1 ? 15 : 10;
        HashMap<String, String> h = new HashMap<>();
        Map<String, String> rh = r.getRequestHeaders();
        if (rh != null) {
            for (Map.Entry<String, String> en : rh.entrySet()) {
                String k = en.getKey();
                if (k.equalsIgnoreCase("Referer")) h.put("Referer", en.getValue());
                else if (k.equalsIgnoreCase("Origin")) h.put("Origin", en.getValue());
                else if (k.equalsIgnoreCase("User-Agent")) h.put("User-Agent", en.getValue());
            }
        }
        String pu = pageUrl;
        if (!h.containsKey("Referer") && pu != null) h.put("Referer", pu);
        synchronized (target) {
            if (target.containsKey(url)) return;
            target.put(url, h);
            while (target.size() > cap) {
                String eldest = target.keySet().iterator().next();
                target.remove(eldest);
            }
        }
        // Скритото търсене на канал: след кратко изчакване се проверява новият поток.
        if (kind == 1 && tvCapturing) {
            ui.removeCallbacks(tvCheckRun);
            ui.postDelayed(tvCheckRun, 350);
        }
    }

    // ---------- Опции (плочки) и списък на домейните ----------

    private ScrollView optPage;
    private LinearLayout optBox;
    private LinearLayout domPage;
    private String optKey = "#reload";

    private void buildLogPanel() {
        logPanel = new LinearLayout(this);
        logPanel.setOrientation(LinearLayout.VERTICAL);
        logPanel.setBackground(TvTheme.background());

        // Страница 1: плочки с опции.
        optPage = new ScrollView(this);
        optPage.setFillViewport(true);
        optPage.setVerticalScrollBarEnabled(false);
        optPage.setClipChildren(false);
        optPage.setClipToPadding(false);
        optBox = new LinearLayout(this);
        optBox.setOrientation(LinearLayout.VERTICAL);
        optBox.setClipChildren(false); optBox.setClipToPadding(false);
        optBox.setPadding(u(64), u(40), u(64), u(26));
        optPage.addView(optBox, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        logPanel.addView(optPage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Страница 2: домейните, към които праща заявки страницата.
        domPage = new LinearLayout(this);
        domPage.setOrientation(LinearLayout.VERTICAL);
        domPage.setPadding(u(64), u(40), u(64), u(26));
        domPage.addView(text("Реклами и домейни", 44, TvTheme.TEXT, tfCondBold, true));
        domPage.addView(text("Натисни домейн, за да го блокираш или разрешиш. После презареди страницата.", 20, TvTheme.MUTED, tfMedium, true), lpTopW(MP, WC, u(4)));

        logList = new ListView(this);
        logList.setSelector(TvTheme.panel(u(10), TvTheme.FILL, 0, 0));
        logList.setDividerHeight(0);
        logList.setVerticalScrollBarEnabled(false);
        logAdapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return logRows.size();
            }

            @Override
            public Object getItem(int pos) {
                return logRows.get(pos);
            }

            @Override
            public long getItemId(int pos) {
                return pos;
            }

            @Override
            public boolean areAllItemsEnabled() {
                return false;
            }

            @Override
            public boolean isEnabled(int pos) {
                if (pos < 0 || pos >= logRows.size()) return false;
                return logRows.get(pos).kind == LogRow.DOMAIN;
            }

            @Override
            public View getView(int pos, View convertView, ViewGroup parent) {
                return buildLogRowView(logRows.get(pos));
            }
        };
        logList.setAdapter(logAdapter);
        logList.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                onLogItem(pos);
            }
        });
        LinearLayout.LayoutParams rows = new LinearLayout.LayoutParams(MP, 0, 1f);
        rows.topMargin = u(22);
        domPage.addView(logList, rows);
        domPage.addView(text("OK  Блокирай или разреши        Назад  Към опциите", 18, TvTheme.MUTED, tfMedium, true), lpTopW(WC, WC, u(14)));
        domPage.setVisibility(View.GONE);
        logPanel.addView(domPage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        logPanel.setVisibility(View.GONE);
        root.addView(logPanel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private boolean logShown() {
        return logPanel != null && logPanel.getVisibility() == View.VISIBLE;
    }

    private boolean domShown() {
        return domPage != null && domPage.getVisibility() == View.VISIBLE;
    }

    private void showLog() {
        if (web == null || logPanel == null) return;
        optKey = "#reload";
        domPage.setVisibility(View.GONE);
        optPage.setVisibility(View.VISIBLE);
        logPanel.setVisibility(View.VISIBLE);logPanel.bringToFront();
        buildOptions();
        refreshCacheLabel();
        updateState();
    }

    private void hideLog() {
        if (logPanel != null) logPanel.setVisibility(View.GONE);
        if (web != null) web.requestFocus();
        updateState();
    }

    private void showDomains() {
        optPage.setVisibility(View.GONE);
        domPage.setVisibility(View.VISIBLE);
        refreshDomains(0);
        logList.requestFocus();
    }

    // От списъка с домейни обратно към плочките.
    private void backToOptions() {
        domPage.setVisibility(View.GONE);
        optPage.setVisibility(View.VISIBLE);
        optKey = "#domains";
        buildOptions();
    }

    private static String shortName(String url) {
        Uri u = Uri.parse(url);
        String host = u.getHost() == null ? "" : u.getHost();
        String path = u.getPath() == null ? "" : u.getPath();
        int i = path.lastIndexOf('/');
        String tail = i >= 0 ? path.substring(i + 1) : path;
        String s = host + "/" + (tail.isEmpty() ? "..." : tail);
        return s.length() > 70 ? s.substring(0, 67) + "..." : s;
    }

    private void addNote(String text) {
        LogRow r = new LogRow();
        r.kind = LogRow.NOTE;
        r.title = text;
        logRows.add(r);
        logKeys.add("#none");
    }

    private void addDomain(String host, String sub, String state, int stateColor) {
        LogRow r = new LogRow();
        r.kind = LogRow.DOMAIN;
        r.title = host;
        r.sub = sub;
        r.state = state;
        r.stateColor = stateColor;
        logRows.add(r);
        logKeys.add(host);
    }

    private String sleepState() {
        return sleepAt == 0 ? "Изключен" : sleepLabel().toLowerCase(Locale.ROOT);
    }

    private View findByTag(View v, String key) {
        if (key.equals(v.getTag())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findByTag(g.getChildAt(i), key);
                if (r != null) return r;
            }
        }
        return null;
    }

    private void buildOptions() {
        if (optBox == null) return;
        View cur = optBox.findFocus();
        if (cur != null && cur.getTag() instanceof String) optKey = (String) cur.getTag();
        optBox.removeAllViews();

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tl = new LinearLayout(this);
        tl.setOrientation(LinearLayout.VERTICAL);
        tl.addView(text("Опции", 44, TvTheme.TEXT, tfCondBold, true));
        tl.addView(text((allowedHost == null ? "" : stripWww(allowedHost) + "  ·  ") + "Версия " + installedName(), 20, TvTheme.MUTED, tfMedium, true), lpTopW(MP, WC, u(4)));
        head.addView(tl, new LinearLayout.LayoutParams(0, WC, 1f));
        head.addView(text("Свободна памет  " + freeMemText() + "        Кеш  " + (cacheSizeText != null ? cacheSizeText : "…"), 20, TvTheme.MUTED, tfMedium, true));
        optBox.addView(head, lp(MP, WC));

        boolean pointer = cursorEnabled || cursorTemp;
        String[] keys = {"#reload", "#search", "#mode", "#cursor", "#sleep", "#stats", "#cache", "#autocache"};
        String[] names = {"Презареди", "Търси на сайта", "Версия на сайта", "Курсор", "Таймер за заспиване", "Статистика", "Изчисти кеша", "Автоматично чистене"};
        String[] now = {"Опитай страницата пак", "Отваря клавиатура", "mobile".equals(curMode) ? "Мобилна, по-лека" : "desktop".equals(curMode) ? "Десктоп" : "Нормална",
                !pointer ? "Изключен, стрелките избират" : cursorEnabled ? "Включен, стрелките го движат" : "Временно включен", sleepAt == 0 ? "Изключен" : "Остават " + sleepState(),
                statsOn ? "Включена, памет на екрана" : "Изключена", cacheSizeText == null ? "Освобождава място" : "Заема " + cacheSizeText, autoSubText()};
        int[] icons = {IC_REFRESH, IC_SEARCH, IC_MONITOR, IC_CURSOR, IC_MOON, IC_BARS, IC_TRASH, IC_SPARK};
        boolean[] on = {false, false, false, pointer, sleepAt != 0, statsOn, false, autoCacheOn()};
        LinearLayout row = null;
        for (int i = 0; i < keys.length; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this); row.setClipChildren(false); row.setClipToPadding(false);
                optBox.addView(row, lpTopW(MP, u(108), u(i == 0 ? 30 : 16)));
            }
            final String key = keys[i];
            View tile = settingTile(icons[i], on[i] ? TvTheme.PLAYING : TvTheme.BLUE_LIGHT, names[i], text(now[i], 18, TvTheme.MUTED, tfMedium, true), () -> runOption(key));
            tile.setTag(key);
            LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, MP, 1f); if (i % 4 > 0) cell.leftMargin = u(16);
            row.addView(tile, cell);
        }

        LinearLayout panels = new LinearLayout(this);
        panels.setClipChildren(false);
        panels.addView(buildVideoPanel(), new LinearLayout.LayoutParams(0, WC, 1.3f));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, WC, 1f);
        alp.leftMargin = u(16);
        panels.addView(buildAdsPanel(), alp);
        optBox.addView(panels, lpTopW(MP, WC, u(24)));
        optBox.addView(text("OK  Избор        Назад  Затвори", 18, TvTheme.MUTED, tfMedium, true), lpTopW(WC, WC, u(26)));

        optBox.post(new Runnable() {
            @Override
            public void run() {
                View f = findByTag(optBox, optKey);
                if (f == null) f = findByTag(optBox, "#reload");
                if (f != null) f.requestFocus();
            }
        });
    }

    private LinearLayout optPanel(int icon, String name) {
        LinearLayout p = new LinearLayout(this), title = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(u(26), u(22), u(26), u(26));
        p.setBackground(TvTheme.panel(u(16), TvTheme.SURFACE, 0, 0));
        p.setClipChildren(false); p.setClipToPadding(false);
        title.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams iclp = lp(u(24), u(24));
        iclp.rightMargin = u(12);
        title.addView(new IconView(this, icon, TvTheme.BLUE_LIGHT), iclp);
        title.addView(text(name, 24, TvTheme.TEXT, tfCondBold, true));
        p.addView(title);
        return p;
    }

    private View buildVideoPanel() {
        LinearLayout p = optPanel(IC_PLAY, "Видео на страницата");
        p.addView(tag(tvChoice(null, "Качество на родния плеър", qualityName(videoQuality()), 0, () -> runOption("#quality")), "#quality"), lpTopW(MP, u(58), u(18)));

        // Намерени видео потоци (най-новите най-отгоре), най-много 3.
        ArrayList<String> pl = new ArrayList<>();
        ArrayList<String> fl = new ArrayList<>();
        synchronized (mediaPlaylists) {
            pl.addAll(mediaPlaylists.keySet());
        }
        synchronized (mediaFiles) {
            fl.addAll(mediaFiles.keySet());
        }
        int shown = 0;
        for (int i = pl.size() - 1; i >= 0 && shown < 3; i--, shown++) {
            p.addView(mediaLine(pl.get(i), "Пусни"), lpTopW(MP, WC, u(12)));
        }
        for (int i = fl.size() - 1; i >= 0 && shown < 3; i--, shown++) {
            p.addView(mediaLine(fl.get(i), "Пусни файла"), lpTopW(MP, WC, u(12)));
        }
        if (shown == 0) {
            p.addView(text("Още няма намерено видео. Пусни канала или филма и отвори Опции пак.", 19, TvTheme.MUTED, tfMedium, false), lpTopW(MP, WC, u(16)));
        }
        return p;
    }

    private static View tag(View v, String key) {
        v.setTag(key);
        return v;
    }

    private View buildAdsPanel() {
        LinearLayout p = optPanel(IC_SHIELD, "Реклами и домейни");
        int domains;
        synchronized (hostCounts) {
            domains = hostCounts.size();
        }
        p.addView(text("Спрени са " + plural(reqBlocked.get(), "заявка", "заявки") + ". Страницата е ползвала " + plural(domains, "домейн", "домейна") + ".",
                19, TvTheme.MUTED, tfMedium, false), lpTopW(MP, WC, u(16)));
        p.addView(tag(tvTextButton("Виж домейните", 0, () -> runOption("#domains")), "#domains"), lpTopW(MP, u(58), u(20)));
        return p;
    }

    private void runOption(String key) {
        optKey = key;
        if (key.equals("#search")) {
            startSiteSearch();
        } else if (key.equals("#reload")) {
            hideLog();
            if (web != null) web.reload();
        } else if (key.equals("#cursor")) {
            if (cursorTemp) {
                cursorTemp = false;
                Toast.makeText(this, "Временният курсор е изключен", Toast.LENGTH_SHORT).show();
                updateState();
            } else {
                toggleCursor();
            }
            refreshLog(0);
        } else if (key.equals("#sleep")) {
            chooseSleep();
        } else if (key.equals("#mode")) {
            toggleSiteMode();
        } else if (key.equals("#cache")) {
            clearCacheNow();
        } else if (key.equals("#autocache")) {
            toggleAutoCache();
            refreshLog(0);
        } else if (key.equals("#stats")) {
            toggleStats();
            refreshLog(0);
        } else if (key.equals("#quality")) {
            tvQualityDialog();
        } else if (key.equals("#domains")) {
            showDomains();
        } else if (key.startsWith("#media:")) {
            hideLog();
            playNative(key.substring(7));
        } else if (key.startsWith("#tvsave:")) {
            tvSaveFlow(key.substring(8));
        }
    }

    // Обновява това, което е на екрана: плочките или списъка с домейни.
    private void refreshLog(int keepPos) {
        if (domShown()) refreshDomains(keepPos);
        else buildOptions();
    }

    private void refreshDomains(int keepPos) {
        logKeys.clear();
        logRows.clear();
        ArrayList<Map.Entry<String, Integer>> list = new ArrayList<>();
        synchronized (hostCounts) {
            for (Map.Entry<String, Integer> en : hostCounts.entrySet()) {
                list.add(new AbstractMap.SimpleEntry<String, Integer>(en.getKey(), en.getValue()));
            }
        }
        Collections.sort(list, (a, b) -> b.getValue() - a.getValue());
        if (list.isEmpty()) {
            addNote("Още няма заявки. Отвори страница и опитай пак.");
        }
        int n = 0;
        for (Map.Entry<String, Integer> en : list) {
            if (n++ >= 80) break;
            String h = en.getKey();
            if (isOwnHost(h)) {
                addDomain(h, en.getValue() + " заявки", "Самият сайт", TvTheme.BLUE_LIGHT);
            } else if (isBlocked(h)) {
                addDomain(h, en.getValue() + " заявки", "Блокиран", TvTheme.FAILURE);
            } else {
                addDomain(h, en.getValue() + " заявки", "Разрешен", TvTheme.PLAYING);
            }
        }
        logAdapter.notifyDataSetChanged();
        int pos = Math.max(0, Math.min(keepPos, logRows.size() - 1));
        logList.setSelection(pos);
    }

    private View buildLogRowView(LogRow r) {
        if (r.kind == LogRow.NOTE) return text(r.title, 22, TvTheme.MUTED, tfMedium, false);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(u(24), 0, u(24), 0);
        row.setMinimumHeight(u(60));
        row.addView(text(r.title, 23, TvTheme.TEXT, tfCondBold, true), new LinearLayout.LayoutParams(0, WC, 1f));
        row.addView(text(r.sub, 18, 0xFFC3CEDA, tfMedium, true), lp(u(180), WC));
        TextView state = text(r.state, 19, r.stateColor, tfCondBold, true);
        state.setGravity(Gravity.END);
        row.addView(state, lp(u(150), WC));
        return row;
    }

    // Избор от списъка с домейни.
    private void onLogItem(int pos) {
        if (pos < 0 || pos >= logKeys.size()) return;
        String key = logKeys.get(pos);
        if (key.equals("#none")) return;
        if (isOwnHost(key)) {
            Toast.makeText(this, "Това е самият сайт - не се блокира", Toast.LENGTH_SHORT).show();
            return;
        }
        toggleBlock(key);
        refreshDomains(pos);
    }

    // ---------- Таймер за заспиване (само ръчно, по желание) ----------

    private String sleepLabel() {
        if (sleepAt == 0) return "ИЗКЛ";
        long min = Math.max(1, (sleepAt - SystemClock.uptimeMillis() + 59999) / 60000);
        return min + " МИН";
    }

    private static String sleepText(int min) {
        if (min == 60) return "1 час";
        if (min == 90) return "1 час и 30 минути";
        if (min == 120) return "2 часа";
        return min + " минути";
    }

    private void chooseSleep() {
        List<String> labels = new ArrayList<>();
        for (int min : SLEEP_MIN) labels.add(min == 0 ? (sleepAt == 0 ? "Изключен" : "Изключи таймера") : sleepText(min));
        tvChoose("Таймер за заспиване", sleepAt == 0 ? "Приложението спира само след избраното време." : "Остават " + sleepLabel().toLowerCase(Locale.ROOT) + ".",
                labels, sleepAt == 0 ? 0 : -1, i -> setSleep(SLEEP_MIN[i]));
    }

    // Поставя таймера (0 = изключва го). Минута преди края пита дали да продължи.
    private void setSleep(int min) {
        ui.removeCallbacks(sleepWarn);
        ui.removeCallbacks(sleepFire);
        if (min <= 0) {
            sleepAt = 0;
            Toast.makeText(this, "Таймерът е изключен", Toast.LENGTH_SHORT).show();
        } else {
            long ms = min * 60000L;
            sleepAt = SystemClock.uptimeMillis() + ms;
            if (ms > 60000) ui.postDelayed(sleepWarn, ms - 60000);
            ui.postDelayed(sleepFire, ms);
            Toast.makeText(this, "Приложението ще спре след " + sleepText(min),
                    Toast.LENGTH_LONG).show();
        }
        logEvent("Таймер за заспиване: " + (min <= 0 ? "изключен" : min + " мин"));
        if (logShown()) refreshLog(Math.max(1, logList.getSelectedItemPosition()));
    }

    // ---------- Актуализации ----------

    private void showInfo(String title, String msg) {
        tvAsk(title, msg, "Добре", null, null);
    }

    private static class Release {
        int code;
        String apkUrl;
        String err;
    }

    // Пита GitHub за последната версия. Вика се само от фонова нишка.
    private Release fetchLatestRelease() {
        Release r = new Release();
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(
                    "https://api.github.com/repos/" + UPDATE_REPO + "/releases/latest")
                    .openConnection();
            c.setRequestProperty("Accept", "application/vnd.github+json");
            c.setRequestProperty("User-Agent", "TvSites");
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            int rc = c.getResponseCode();
            if (rc != 200) {
                r.err = "GitHub отговори с код " + rc
                        + (rc == 404 ? " (няма публикувана версия или хранилището не е публично)" : "");
            } else {
                JSONObject o = new JSONObject(readAll(c.getInputStream()));
                String digits = o.optString("tag_name", "").replaceAll("[^0-9]", "");
                r.code = digits.isEmpty() ? 0 : Integer.parseInt(digits);
                JSONArray assets = o.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.getJSONObject(i);
                        if (a.optString("name", "").endsWith(".apk")) {
                            r.apkUrl = a.optString("browser_download_url", null);
                            break;
                        }
                    }
                }
                if (r.apkUrl == null) r.err = "В последната версия няма APK файл.";
            }
        } catch (Exception e) {
            r.err = "Няма връзка или грешка при проверката.";
        } finally {
            if (c != null) c.disconnect();
        }
        return r;
    }

    // Проверява, когато потребителят го поиска (бутон "Обнови" или Опции).
    private void checkUpdate() {
        Toast.makeText(this, "Проверявам за нова версия...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Release r = fetchLatestRelease();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (r.err != null) {
                            showInfo("Проверка за актуализации", r.err);
                        } else if (r.code > installedCode()) {
                            askUpdate(r.code, r.apkUrl);
                        } else {
                            showInfo("Проверка за актуализации",
                                    "Имаш последната версия (" + installedName() + ").");
                        }
                    }
                });
            }
        }).start();
    }

    // Една тиха проверка при пускане: нищо не показва, освен ако има по-нова версия -
    // тогава излиза съобщение, а „Настройки“ я показва.
    private void checkUpdateQuiet() {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                final Release r = fetchLatestRelease();
                if (r.err != null) {
                    logEvent("Проверка за версия при пускане: " + r.err);
                    return;
                }
                if (r.code <= installedCode()) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            versionOk = true;
                            if (!isFinishing() && menuHolder.getVisibility() == View.VISIBLE) {
                                refreshHeader();
                            }
                        }
                    });
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        updateAvail = r.code;
                        updateUrl = r.apkUrl;
                        logEvent("Има нова версия 2." + r.code);
                        Toast.makeText(MainActivity.this, "Има нова версия 2." + r.code
                                + ". Обновява се от „Настройки“.", Toast.LENGTH_LONG).show();
                        if (menuHolder.getVisibility() == View.VISIBLE) refreshHeader();
                    }
                });
            }
        });
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private void askUpdate(final int latest, final String url) {
        tvAsk("Има нова версия", "Инсталирана: " + installedName() + "\nНова: 2." + latest + "\n\nДа се свали и инсталира ли?", "Да, обнови",
                () -> downloadUpdate(url, latest), "Не сега");
    }

    private void downloadUpdate(final String url, final int ver) {
        updCancel = false;
        LinearLayout card = tvCard("Сваляне на версия 2." + ver, null);
        final TextView progress = text("Свалям… 0%", 24, TvTheme.BLUE_LIGHT, tfMedium, true);
        card.addView(progress, lpTopW(MP, WC, u(12)));
        View cancel = tvTextButton("Отказ", 0, () -> { updCancel = true; tvDialogClose(); });
        card.addView(cancel, lpTopW(MP, u(60), u(24)));
        tvDialogShow(card, 620, cancel);
        final Dialog dlg = tvDialog;
        if (dlg != null) dlg.setOnCancelListener(d -> updCancel = true);
        new Thread(new Runnable() {
            @Override
            public void run() {
                File f = null;
                String err = null;
                try {
                    File dir = new File(getCacheDir(), "updates");
                    dir.mkdirs();
                    f = new File(dir, "update.apk");
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestProperty("User-Agent", "TvSites");
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(20000);
                    if (c.getResponseCode() != 200) {
                        throw new java.io.IOException("код " + c.getResponseCode());
                    }
                    final long total = c.getContentLength();
                    InputStream in = c.getInputStream();
                    FileOutputStream out = new FileOutputStream(f);
                    byte[] buf = new byte[16384];
                    long done = 0;
                    long lastUi = 0;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        if (updCancel) break;
                        out.write(buf, 0, n);
                        done += n;
                        long now = SystemClock.uptimeMillis();
                        if (now - lastUi > 400) {
                            lastUi = now;
                            final String msg = total > 0
                                    ? "Свалям… " + (done * 100 / total) + "%"
                                    : "Свалям… " + (done / 1048576) + " МБ";
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    progress.setText(msg);
                                }
                            });
                        }
                    }
                    out.close();
                    in.close();
                    if (!updCancel && total > 0 && done != total) {
                        throw new java.io.IOException("файлът е свален непълно");
                    }
                } catch (Exception e) {
                    err = "Неуспешно сваляне (" + e.getMessage() + ")";
                }
                final File fin = f;
                final String ferr = err;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (tvDialog == dlg) tvDialogClose();
                        if (updCancel) {
                            if (fin != null) fin.delete();
                        } else if (ferr != null) {
                            showInfo("Актуализация", ferr);
                        } else {
                            installApk(fin);
                        }
                    }
                });
            }
        }).start();
    }

    private boolean canInstallPackages() {
        return Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls();
    }

    private void installApk(File f) {
        if (f == null || !f.exists()) {
            showInfo("Актуализация", "Файлът за инсталиране липсва.");
            return;
        }
        if (!canInstallPackages()) {
            pendingApk = f;
            tvAsk("Нужно е разрешение", "Разреши на приложението да инсталира приложения. След като го разрешиш, върни се и инсталирането продължава.", "Към настройките", () -> {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
                } catch (Exception e) {
                    showInfo("Настройки", "Отвори ръчно: Настройки, Сигурност, Неизвестни източници, и разреши за това приложение.");
                }
            }, "Отказ");
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            showInfo("Актуализация", "Не може да се стартира инсталирането на тази система.");
        }
    }

    // ---------- Статистика ----------

    private void buildStatsView() {
        statsView = new TextView(this);
        statsView.setTextColor(TvTheme.TEXT); statsView.setTypeface(tfMedium); ts(statsView, 18);
        statsView.setBackgroundColor(0xB30A0E13);
        statsView.setPadding(u(16), u(8), u(16), u(8));
        statsView.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        root.addView(statsView, lp);
    }

    private void toggleStats() {
        statsOn = !statsOn;
        statsView.setVisibility(statsOn ? View.VISIBLE : View.GONE);
        root.removeCallbacks(statsTick);
        if (statsOn) {
            updateStats();
            root.postDelayed(statsTick, 3000);
        }
    }

    private void updateStats() {
        if (statsView == null) return;
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        long freeMb = mi.availMem / 1048576L;
        long totalMb = mi.totalMem / 1048576L;
        // Паметта на приложението (PSS) е скъпа за измерване: на заден план и на 10 секунди.
        long now = SystemClock.uptimeMillis();
        if (!statsPssBusy && (statsPssMb < 0 || now - statsPssAt > 10000)) {
            statsPssBusy = true;
            statsPssAt = now;
            bg(new Runnable() {
                @Override
                public void run() {
                    try {
                        statsPssMb = pssMb();
                    } finally {
                        statsPssBusy = false;
                    }
                }
            });
        }
        statsView.setText("Свободна RAM: " + freeMb + " / " + totalMb + " МБ   Приложение: "
                + (statsPssMb < 0 ? "..." : statsPssMb + " МБ")
                + "   Заявки: " + reqTotal.get() + " (блок. " + reqBlocked.get() + ")");
    }

    private boolean memoryForeground=true;
    private final Runnable appMemoryTick=()->updateAppMemory();
    private TextView memoryText; // в „Настройки“
    private void updateAppMemory() {
        ui.removeCallbacks(appMemoryTick);
        if (!memoryForeground || isFinishing() || memoryText == null || !memoryText.isShown()) return;
        showAppMemory();
        long now = SystemClock.uptimeMillis();
        if (!statsPssBusy && (statsPssMb < 0 || now - statsPssAt >= 10000)) {
            statsPssBusy = true; statsPssAt = now;
            bg(() -> { try { statsPssMb = pssMb(); } finally { statsPssBusy = false; } ui.post(this::showAppMemory); });
        }
        ui.postDelayed(appMemoryTick, 10000);
    }

    private void showAppMemory() {
        if (memoryText == null) return;
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);
        memoryText.setText((statsPssMb > 0 ? "Приложението ползва " + statsPssMb + " МБ, свободни са " : "Свободна памет: ") + info.availMem / 1048576L + " от " + info.totalMem / 1048576L + " МБ");
    }

    private volatile long statsPssMb = -1;
    private volatile boolean statsPssBusy;
    private long statsPssAt;

    // ---------- Родно пускане (ExoPlayer) ----------

    private void buildNativeLayer() {
        nativeLayer = new FrameLayout(this);
        nativeLayer.setBackgroundColor(Color.BLACK);
        nativeSurface = new SurfaceView(this);
        nativeLayer.addView(nativeSurface, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        nativeStatus = new TextView(this);
        nativeStatus.setTextColor(Color.WHITE);
        nativeStatus.setTextSize(22);
        nativeStatus.setBackgroundColor(0xAA000000);
        nativeStatus.setPadding(24, 12, 24, 12);
        nativeStatus.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM | Gravity.START;
        lp.setMargins(40, 0, 0, 40);
        nativeLayer.addView(nativeStatus, lp);
        nativeLayer.setVisibility(View.GONE);
        root.addView(nativeLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showNativeStatus(String msg, int hideAfterMs) {
        if (nativeStatus == null) return;
        nativeStatus.removeCallbacks(hideNativeStatus);
        if (msg == null) {
            nativeStatus.setVisibility(View.GONE);
            return;
        }
        nativeStatus.setText(msg);
        nativeStatus.setVisibility(View.VISIBLE);
        if (hideAfterMs > 0) nativeStatus.postDelayed(hideNativeStatus, hideAfterMs);
    }

    private void playNative(String url) {
        if (web == null) return;

        // Същите заглавки, с които страницата е поискала потока (Referer, Origin, бисквитки).
        HashMap<String, String> h = null;
        synchronized (mediaPlaylists) {
            h = mediaPlaylists.get(url);
        }
        if (h == null) {
            synchronized (mediaFiles) {
                h = mediaFiles.get(url);
            }
        }
        HashMap<String, String> props = new HashMap<>();
        String ua = web.getSettings().getUserAgentString();
        if (h != null) {
            props.putAll(h);
            String fromReq = props.remove("User-Agent");
            if (fromReq != null) ua = fromReq;
        }
        String cookie = CookieManager.getInstance().getCookie(url);
        if (cookie != null && !props.containsKey("Cookie")) props.put("Cookie", cookie);

        // Страницата се затваря напълно: паметта ѝ е нужна на плеъра, а при "Назад" се отваря пак.
        String cur = web.getUrl();
        resumeUrl = (cur != null && cur.startsWith("http")) ? cur : prefs.getString("lastUrl", null);
        if (customView != null && chromeClient != null) chromeClient.onHideCustomView();
        root.removeCallbacks(cacheWatch);
        ui.removeCallbacks(rememberTick);
        rememberPage();
        destroyWeb();

        closeNative(false);
        startNativeVideo(url,props,ua,false);
    }

    private void startNativeVideo(String url,Map<String,String> props,String ua,boolean movie) {
        nativeLayer.setVisibility(View.VISIBLE);
        nativeLayer.bringToFront();
        menuHolder.setVisibility(View.GONE);

        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15000)
                .setReadTimeoutMs(15000)
                .setUserAgent(ua);
        HashMap<String,String> requestProps=new HashMap<>(props);
        final String movieCookie=movie?requestProps.remove("Cookie"):null;
        http.setDefaultRequestProperties(requestProps);
        androidx.media3.datasource.DataSource.Factory videoData=http;
        if(movieCookie!=null){
            final String mediaHost=Uri.parse(url).getHost();
            videoData=new androidx.media3.datasource.ResolvingDataSource.Factory(http,spec ->
                    java.util.Objects.equals(mediaHost,spec.uri.getHost())
                            ?spec.withAdditionalHeaders(java.util.Collections.singletonMap("Cookie",movieCookie)):spec);
        }

        // По-малък буфер от стандартния (50 сек.): по-малко памет, а за телевизия 40 сек. стигат.
        DefaultLoadControl load = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(20000, 40000, 2000, 6000)
                .build();
        vTrackSel = new androidx.media3.exoplayer.trackselection.DefaultTrackSelector(this);
        applyQuality();
        player = new ExoPlayer.Builder(this)
                .setLoadControl(load)
                .setTrackSelector(vTrackSel)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(videoData))
                .build();
        player.setVideoSurfaceView(nativeSurface);
        player.addListener(nativeListener);

        MediaItem.Builder mib = new MediaItem.Builder().setUri(url);
        if(!movie)mib.setLiveConfiguration(liveCfg());
        if(movie && movieStream!=null){
            ArrayList<MediaItem.SubtitleConfiguration> subs=new ArrayList<>();
            for(String sub:movieStream.subtitles)subs.add(new MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub))
                    .setMimeType(sub.toLowerCase(Locale.ROOT).contains(".srt")?MimeTypes.APPLICATION_SUBRIP:MimeTypes.TEXT_VTT)
                    .setLanguage("bg").setSelectionFlags(androidx.media3.common.C.SELECTION_FLAG_DEFAULT).build());
            mib.setSubtitleConfigurations(subs);
            vTrackSel.setParameters(vTrackSel.buildUponParameters().setPreferredAudioLanguage("bg").setPreferredTextLanguage("bg"));
            movieSubtitles=new androidx.media3.ui.SubtitleView(this);
            nativeLayer.addView(movieSubtitles,new FrameLayout.LayoutParams(MP,MP));
            nativeStatus.bringToFront();
        }
        String low = url.toLowerCase(Locale.ROOT);
        if (low.contains(".m3u8")) mib.setMimeType(MimeTypes.APPLICATION_M3U8);
        else if (low.contains(".mpd")) mib.setMimeType(MimeTypes.APPLICATION_MPD);
        if(movie && movieStream!=null && !movieStream.mime.isEmpty())mib.setMimeType(movieStream.mime);
        player.setMediaItem(mib.build());
        if(movie && movieResume>0)player.seekTo(movieResume);
        player.prepare();
        player.setPlayWhenReady(true);

        showNativeStatus(movie?"Зареждане… OK = пауза, ◀ ▶ = превъртане, Назад = към филмите":"Зареждане...  (OK = пауза, задръж OK = качество, ◀ ▶ = превъртане, Назад = към страницата)", 5000);
        updateState();
    }

    // Ограничение на качеството на видеото: 0 = оригинал, 1 = до 720p, 2 = до 576p.
    private androidx.media3.exoplayer.trackselection.DefaultTrackSelector vTrackSel;
    private boolean okWasPlaying;

    private int videoQuality() {
        int q = prefs.getInt("vq", 0);
        return q < 0 || q > 3 ? 0 : q;
    }

    private void applyQuality() {
        if (vTrackSel == null) return;
        try {
            int q = videoQuality();
            androidx.media3.exoplayer.trackselection.DefaultTrackSelector.Parameters.Builder b =
                    vTrackSel.buildUponParameters();
            if (q == 1) b.setMaxVideoSize(1280, 720);
            else if (q == 2) b.setMaxVideoSize(1024, 576);
            else if (q == 3) b.setMaxVideoSize(854, 480);
            else b.clearVideoSizeConstraints();
            vTrackSel.setParameters(b);
        } catch (Exception ignored) {
            // качеството остава каквото е
        }
    }

    private static String qualityName(int q) {
        return q == 0 ? "оригинал" : q == 1 ? "до 720p" : q == 2 ? "до 576p" : "до 480p";
    }

    private void cycleQuality() {
        int q = (videoQuality() + 1) % 4;
        prefs.edit().putInt("vq", q).apply();
        applyQuality();
        showNativeStatus("Качество: " + qualityName(q), 2200);
    }

    private void closeNative(boolean backToPage) {
        MovieCatalog.Movie watched=movieActive;boolean wasMovie=watched!=null;
        movieStop();
        boolean wasRadio = radioStation != null;
        ui.removeCallbacks(radioRetryRun);
        if (player != null && radioListener != null) player.removeListener(radioListener);
        radioListener = null; radioStation = null; radioPlay = null; radioFavourite = null; radioShelf = null;
        if (radioLayer != null && nativeLayer != null) nativeLayer.removeView(radioLayer);
        radioLayer = null;
        if (nativeSurface != null) nativeSurface.setVisibility(View.VISIBLE);
        if (player != null) {
            player.removeListener(nativeListener);
            player.release();
            player = null;
        }
        if (nativeStatus != null) nativeStatus.removeCallbacks(hideNativeStatus);
        boolean wasActive = nativeActive();
        if (nativeLayer != null) nativeLayer.setVisibility(View.GONE);
        if (backToPage && (wasActive || wasMovie)) { if(wasMovie)movieReturn(watched); else if (wasRadio) showSection(SECTION_RADIO); else resumePage(); }
        updateState();
    }

    // След родния плеър страницата се създава наново и се зарежда от мястото, откъдето е тръгнала.
    private void resumePage() {
        String u = resumeUrl;
        if (u == null || u.isEmpty()) u = prefs.getString("lastUrl", null);
        if (u == null) {
            backToMenu();
            return;
        }
        if (web == null) createWebView();
        applyUserAgent();
        menuHolder.setVisibility(View.GONE);
        web.setVisibility(View.VISIBLE);
        startWatch();
        showSplash(prefs.getString("lastName", hostOf(u)), hostOf(u));
        web.loadUrl(u);
        web.requestFocus();
        pokeCursor();
    }

    // ---------- Курсор, управляван от дистанционното ----------

    private void updateCursor() {
        if (cursor == null) return;
        cursor.setX(cx - CURSOR_SIZE / 2f);
        cursor.setY(cy - CURSOR_SIZE / 2f);
    }

    // Показва курсора и го скрива след няколко секунди без движение.
    private void pokeCursor() {
        cursorIdle = false;
        updateState();
        root.removeCallbacks(hideCursor);
        root.postDelayed(hideCursor, CURSOR_HIDE_MS);
    }

    private void moveCursor(int keyCode, int repeat) {
        int w = root.getWidth();
        int h = root.getHeight();
        if (w <= 0 || h <= 0) return;
        // Колкото по-дълго държиш бутона, толкова по-бързо се движи.
        float step = 24 + Math.min(repeat, 15) * 8;
        float nx = cx;
        float ny = cy;
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:    ny -= step; break;
            case KeyEvent.KEYCODE_DPAD_DOWN:  ny += step; break;
            case KeyEvent.KEYCODE_DPAD_LEFT:  nx -= step; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: nx += step; break;
            default: return;
        }
        // На края на екрана страницата се превърта.
        if (ny < 0) { web.scrollBy(0, (int) ny); ny = 0; }
        if (ny > h - 1) { web.scrollBy(0, (int) (ny - (h - 1))); ny = h - 1; }
        if (nx < 0) { web.scrollBy((int) nx, 0); nx = 0; }
        if (nx > w - 1) { web.scrollBy((int) (nx - (w - 1)), 0); nx = w - 1; }
        cx = nx;
        cy = ny;
        updateCursor();
        // Истинско движение на мишката към страницата: плеърите показват лентата си.
        hoverAt(root, cx, cy);
        pokeCursor();
    }

    private void tapAt(final View target, final float x, final float y) {
        long t = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0);
        down.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        target.dispatchTouchEvent(down);
        down.recycle();
        final long downTime = t;
        target.postDelayed(new Runnable() {
            @Override
            public void run() {
                MotionEvent up = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(),
                        MotionEvent.ACTION_UP, x, y, 0);
                up.setSource(InputDevice.SOURCE_TOUCHSCREEN);
                target.dispatchTouchEvent(up);
                up.recycle();
            }
        }, 60);
    }

    // Режим превъртане: включва се с двойно OK там, където искаш да превъртиш (списък със
    // субтитри, качество и т.н. или цялата страница). Тогава стрелките нагоре и надолу
    // плъзгат под курсора като с пръст, наляво и надясно движат курсора, а едно OK или
    // Назад излизат от режима. Курсорът става оранжев със стрелки.
    private boolean scrollMode;
    // Курсор, включен временно с двойно OK, когато сайтът е в режим без курсор.
    private boolean cursorTemp;
    private boolean hovering;
    private long scrollExitAt;
    private final MotionEvent.PointerProperties[] mouseProps = {new MotionEvent.PointerProperties()};
    private final MotionEvent.PointerCoords[] mouseCoords = {new MotionEvent.PointerCoords()};

    // В цял екран курсорът е винаги на разположение (там няма какво друго да се управлява).
    private boolean cursorOn() {
        return cursorEnabled || cursorTemp || customView != null;
    }

    // Движение на мишка към страница или цял екран: плеърите показват лентата си.
    private void mouseEvent(View target, int action, float x, float y) {
        if (target == null) return;
        long t = SystemClock.uptimeMillis();
        MotionEvent.PointerProperties pp = mouseProps[0];
        pp.id = 0;
        pp.toolType = MotionEvent.TOOL_TYPE_MOUSE;
        MotionEvent.PointerCoords pc = mouseCoords[0];
        pc.clear();
        pc.x = x;
        pc.y = y;
        MotionEvent ev = MotionEvent.obtain(t, t, action, 1, mouseProps, mouseCoords,
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0);
        target.dispatchGenericMotionEvent(ev);
        ev.recycle();
    }

    private void hoverAt(View target, float x, float y) {
        mouseEvent(target, hovering ? MotionEvent.ACTION_HOVER_MOVE
                : MotionEvent.ACTION_HOVER_ENTER, x, y);
        hovering = true;
    }

    // ---- Превъртане като с пръст ----
    // Докато държиш стрелката, един непрекъснат допир се плъзга по екрана на мястото на
    // курсора (точно както при телефон), а когато я пуснеш, допирът се вдига.
    private boolean swiping;
    private View swipeTarget;
    private long swipeDownAt;
    private long swipeLastAt;
    private long swipeEndAt;
    private float swipeX;
    private float swipeY;
    private float swipeTravel;
    private final Runnable swipeEnd = new Runnable() {
        @Override
        public void run() {
            endSwipe(false);
        }
    };

    private void touch(View target, int action, long downAt, long at, float x, float y) {
        MotionEvent ev = MotionEvent.obtain(downAt, at, action, x, y, 0);
        ev.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        target.dispatchTouchEvent(ev);
        ev.recycle();
    }

    // dir: 1 = стрелка надолу (съдържанието върви нагоре), -1 = стрелка нагоре.
    private void swipeStep(View target, int dir, int rep) {
        if (target == null || target.getHeight() <= 0) return;
        if (swiping && (swipeTarget != target
                || Math.abs(swipeTravel) > target.getHeight() * 0.7f)) {
            endSwipe(false);
        }
        long now = SystemClock.uptimeMillis();
        if (!swiping) {
            // Първото плъзгане е дълго, за да надвиши прага на допира (иначе би станало клик).
            // При продължително държане (rep > 0) е по-късо, за да няма голям скок.
            swiping = true;
            swipeTarget = target;
            swipeX = cx;
            swipeY = cy;
            swipeTravel = 0;
            swipeDownAt = Math.max(now - 70, swipeEndAt + 1); // времето само расте
            swipeLastAt = swipeDownAt;
            touch(target, MotionEvent.ACTION_DOWN, swipeDownAt, swipeLastAt, swipeX, swipeY);
            int steps = rep == 0 ? 7 : 4;
            for (int i = 0; i < steps; i++) {
                float d = dir * 27f;
                swipeY -= d;
                swipeTravel -= d;
                swipeLastAt += 10;
                touch(target, MotionEvent.ACTION_MOVE, swipeDownAt, swipeLastAt, swipeX, swipeY);
            }
        } else {
            // Колкото по-дълго държиш, толкова по-бързо върти.
            float d = dir * (26f + Math.min(rep, 10) * 4f);
            swipeY -= d;
            swipeTravel -= d;
            swipeLastAt = Math.max(now, swipeLastAt + 1);
            touch(target, MotionEvent.ACTION_MOVE, swipeDownAt, swipeLastAt, swipeX, swipeY);
        }
        root.removeCallbacks(swipeEnd);
        root.postDelayed(swipeEnd, 220);
    }

    // Вдига допира (или го отменя). Без движение в последните 220 мс няма инерция.
    private void endSwipe(boolean cancel) {
        root.removeCallbacks(swipeEnd);
        if (!swiping) return;
        swiping = false;
        View t = swipeTarget;
        swipeTarget = null;
        if (t == null) return;
        long at = Math.max(SystemClock.uptimeMillis(), swipeLastAt + 1);
        swipeEndAt = at;
        touch(t, cancel ? MotionEvent.ACTION_CANCEL : MotionEvent.ACTION_UP,
                swipeDownAt, at, swipeX, swipeY);
    }

    private void setScrollMode(boolean on) {
        if (scrollMode == on) return;
        scrollMode = on;
        if (!on) {
            endSwipe(false);
            scrollExitAt = SystemClock.uptimeMillis();
        }
        if (cursor != null) cursor.setScroll(on);
        Toast.makeText(this, on ? "Превъртане: стрелки нагоре и надолу. Едно OK го спира."
                : "Превъртането е спряно", Toast.LENGTH_SHORT).show();
        pokeCursor();
    }

    // Двойно OK: включва превъртането. Ако сайтът е без курсор, първо включва курсора
    // временно (до излизане от сайта), за да го сложиш на мястото.
    private void doubleOk() {
        if (!cursorOn()) {
            cursorTemp = true;
            pokeCursor();
            Toast.makeText(this, "Курсорът е включен. Сложи го на списъка и натисни OK два пъти.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        setScrollMode(true);
    }

    // Задържане на OK: менюто с опции на страницата. От цял екран излизаме първо.
    private void openOptions() {
        if(movieOriginal){moviePlaybackOptions();return;}
        endSwipe(true);
        if (customView != null && chromeClient != null) chromeClient.onHideCustomView();
        showLog();
    }

    private void cursorArrow(View target, int code, int rep) {
        boolean vert = code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN;
        if (scrollMode && vert) {
            swipeStep(root, code == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1, rep);
            pokeCursor();
            return;
        }
        if (swiping) endSwipe(false);
        moveCursor(code, rep);
    }

    private void tapCenter() {
        View target = customView != null ? customView : web;
        if (target == null) return;
        tapAt(target, target.getWidth() / 2f, target.getHeight() / 2f);
    }

    // OK, когато курсорът е изключен: натиска фокусирания елемент на страницата.
    private void sendOkToWeb() {
        if (web == null) return;
        long t = SystemClock.uptimeMillis();
        web.dispatchKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 0));
        web.dispatchKeyEvent(new KeyEvent(t, t + 50, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER, 0));
    }

    private void togglePlayback() {
        if (web == null) return;
        web.evaluateJavascript(TOGGLE_JS, new android.webkit.ValueCallback<String>() {
            @Override
            public void onReceiveValue(String value) {
                // Ако няма <video> в самата страница (плеърът е в рамка), чукаме в средата.
                if (value != null && value.contains("none")) tapCenter();
            }
        });
    }

    // ---------- Въвеждане на текст (търсачки и полета) ----------

    // След клик проверява дали е фокусирано поле за текст и отваря собствено поле за въвеждане.
    private void checkEditableSoon() {
        root.removeCallbacks(editableCheck);
        root.postDelayed(editableCheck, 450);
    }

    private void probeEditable(String js, final boolean fromSearchButton) {
        if (web == null) return;
        web.evaluateJavascript(js, new android.webkit.ValueCallback<String>() {
            @Override
            public void onReceiveValue(String value) {
                handleEditableResult(value, fromSearchButton);
            }
        });
    }

    private void handleEditableResult(String value, boolean fromSearchButton) {
        String inner = "";
        try {
            if (value != null && !value.equals("null")) {
                inner = new JSONArray("[" + value + "]").getString(0);
            }
        } catch (Exception ignored) {
        }
        if (inner.isEmpty()) {
            if (fromSearchButton) {
                Toast.makeText(this, "Не намерих поле за търсене. Натисни лупата или полето с курсора.",
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        try {
            JSONObject o = new JSONObject(inner);
            showTextDialog(o.optString("t", "text"), o.optString("v", ""), o.optString("h", ""),
                    o.optBoolean("s", false), o.optBoolean("m", false));
        } catch (Exception ignored) {
        }
    }

    // Бутон "Търси на сайта" от опциите.
    private void startSiteSearch() {
        hideLog();
        probeEditable(JS_FIND_SEARCH, true);
    }

    // Собствено поле за въвеждане: работи надеждно на телевизор и показва клавиатурата.
    private void showTextDialog(String type, String current, String hint,
                                final boolean isSearch, boolean multi) {
        if (isFinishing()) return;
        if (textDialog != null && textDialog.isShowing()) return;
        final InputMethodManager imm =
                (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && web != null) imm.hideSoftInputFromWindow(web.getWindowToken(), 0);

        LinearLayout panel = tvCard(isSearch ? "Търсене" : "Въведи текст", "Напиши с клавиатурата. Ако не се показва, натисни OK върху полето.");
        int it = InputType.TYPE_CLASS_TEXT;
        if ("email".equals(type)) it |= InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
        else if ("url".equals(type)) it |= InputType.TYPE_TEXT_VARIATION_URI;
        else if ("password".equals(type)) it |= InputType.TYPE_TEXT_VARIATION_PASSWORD;
        else if ("number".equals(type) || "tel".equals(type)) it = InputType.TYPE_CLASS_NUMBER;
        if (multi) it |= InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        final EditText et = tvField(hint.isEmpty() && isSearch ? "Какво търсиш?" : hint, current, it);
        et.setImeOptions(isSearch ? EditorInfo.IME_ACTION_SEARCH : EditorInfo.IME_ACTION_DONE);
        et.setMinHeight(u(68));
        panel.addView(et, lpTopW(MP, WC, u(22)));

        final Dialog dlg = new Dialog(this);
        final Runnable confirm = new Runnable() {
            @Override
            public void run() {
                String text = et.getText().toString();
                dlg.dismiss();
                applyText(text, isSearch);
            }
        };
        et.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent ev) {
                boolean enter = ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER
                        && ev.getAction() == KeyEvent.ACTION_DOWN;
                if (actionId == EditorInfo.IME_ACTION_SEARCH
                        || actionId == EditorInfo.IME_ACTION_DONE
                        || actionId == EditorInfo.IME_ACTION_GO || enter) {
                    confirm.run();
                    return true;
                }
                return false;
            }
        });

        LinearLayout btns = TvTheme.buttons(this);
        btns.addView(tvTextButton(isSearch ? "Търси" : "Готово", 1, confirm), new LinearLayout.LayoutParams(0, MP, 1f));
        LinearLayout.LayoutParams no = new LinearLayout.LayoutParams(0, MP, 1f);
        no.leftMargin = u(16);
        btns.addView(tvTextButton("Отказ", 0, dlg::dismiss), no);
        panel.addView(btns, lpTopW(MP, u(64), u(24)));

        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg.setContentView(panel);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(u(820), ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
        }
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                textDialog = null;
                hideSystemBars();
                if (web != null) web.requestFocus();
            }
        });
        textDialog = dlg;
        dlg.show();
        et.requestFocus();
        et.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (imm != null && dlg.isShowing()) {
                    imm.showSoftInput(et, InputMethodManager.SHOW_IMPLICIT);
                }
            }
        }, 250);
    }

    private void applyText(String text, boolean submit) {
        if (web == null) return;
        web.evaluateJavascript(jsApplyText(text, submit), null);
        web.requestFocus();
        pokeCursor();
    }

    // ---------- Управление с дистанционно ----------

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        boolean playKey = code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                || code == KeyEvent.KEYCODE_MEDIA_PLAY
                || code == KeyEvent.KEYCODE_MEDIA_PAUSE;
        boolean okKey = code == KeyEvent.KEYCODE_DPAD_CENTER
                || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_NUMPAD_ENTER;

        // Чакащ клик се изпълнява веднага, ако е натиснат друг бутон (на мястото на курсора).
        if (okPending && down && !okKey) flushOk();
        if(hvLayer!=null){
            if(code==KeyEvent.KEYCODE_BACK){if(down && e.getRepeatCount()==0)hvStop(false);return true;}
            if(code==KeyEvent.KEYCODE_MENU || code==KeyEvent.KEYCODE_DPAD_UP || code==KeyEvent.KEYCODE_DPAD_DOWN
                    || code==KeyEvent.KEYCODE_DPAD_LEFT || code==KeyEvent.KEYCODE_DPAD_RIGHT)return true;
            return super.dispatchKeyEvent(e);
        }
        if (tvMoveChan != null) {
            if (!tvPanelShown() || tvOverviewGuide == null || tvMode) {
                tvMoveEnd();
            } else if (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (down) tvMoveStep(code == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                return true;
            } else if (okKey || code == KeyEvent.KEYCODE_BACK) {
                if (down && e.getRepeatCount() == 0) {
                    tvMoveEnd();
                    tvMoveSwallow = code;
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_MENU) {
                tvMoveEnd();
            }
        } else if (tvMoveSwallow >= 0 && code == tvMoveSwallow) {
            // Остатъкът от натискането, което приключи местенето, не трябва да пуска канал.
            if (!down) tvMoveSwallow = -1;
            return true;
        }
        if (tvMoveChan == null && tvNumberKey(e)) return true;
        if(code==KeyEvent.KEYCODE_CAPTIONS && movieActive!=null){if(down && e.getRepeatCount()==0)movieShowCaptions();return true;}
        if(code==KeyEvent.KEYCODE_MENU){if(down && e.getRepeatCount()==0){if(movieActive!=null && movieLoading==null)moviePlaybackOptions();else showSectionMenu();}return true;}
        if(cover!=null)return super.dispatchKeyEvent(e);

        // Моята телевизия: стрелките сменят канала, OK отваря списъка.
        if (tvPointer) {
            if (code == KeyEvent.KEYCODE_BACK) {
                if (!down) tvPointer(false);
                return true;
            }
        } else if (tvMode) {
            if (code == KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
            return tvKey(e);
        }

        if (radioStation != null && nativeActive()) {
            boolean first = down && e.getRepeatCount() == 0;
            if (playKey) { if (first) radioToggle(); return true; }
            if (code == KeyEvent.KEYCODE_CHANNEL_UP || code == KeyEvent.KEYCODE_MEDIA_NEXT) { if (first) radioAdjacent(1); return true; }
            if (code == KeyEvent.KEYCODE_CHANNEL_DOWN || code == KeyEvent.KEYCODE_MEDIA_PREVIOUS) { if (first) radioAdjacent(-1); return true; }
            return super.dispatchKeyEvent(e);
        }
        // Родният плеър: OK = пауза/пускане, наляво/надясно = превъртане.
        if (nativeActive()) {
            if (code == KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
            if (down && player != null) {
                if ((okKey || playKey) && e.getRepeatCount() == 0) {
                    okWasPlaying = player.getPlayWhenReady();
                    boolean play = !okWasPlaying;
                    player.setPlayWhenReady(play);
                    showNativeStatus(play ? "▶" : "❚❚  Пауза", 1200);
                } else if (okKey && e.getRepeatCount() == 10) {
                    // Задържане на OK: избор на качество (паузата от първото натискане се връща).
                    player.setPlayWhenReady(okWasPlaying);
                    tvQualityDialog();
                } else if (code == KeyEvent.KEYCODE_MENU) {
                    if (e.getRepeatCount() == 0) tvQualityDialog();
                } else if (code == KeyEvent.KEYCODE_DPAD_UP
                        || code == KeyEvent.KEYCODE_DPAD_DOWN) {
                    if (e.getRepeatCount() == 0) cycleQuality();
                } else if (code == KeyEvent.KEYCODE_DPAD_LEFT
                        || code == KeyEvent.KEYCODE_MEDIA_REWIND) {
                    player.seekBack();
                } else if (code == KeyEvent.KEYCODE_DPAD_RIGHT
                        || code == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) {
                    player.seekForward();
                }
            }
            return true;
        }

        // Видеото на страницата е на цял екран. Със стрелките се движи курсорът (за лентата
        // с времето, субтитрите и т.н.). Кратко OK: натиска там, където е курсорът, а при
        // скрит курсор пуска/спира. Двойно OK: превъртане на списък. Задържане на OK: опции.
        if (customView != null) {
            if (code == KeyEvent.KEYCODE_MENU) {
                if (down && e.getRepeatCount() == 0) openOptions();
                return true;
            }
            if (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
                    || code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (down) cursorArrow(customView, code, e.getRepeatCount());
                return true;
            }
            if (okKey) {
                handleOk(e);
                return true;
            }
            if (playKey && !e.isCanceled()) {
                if (down && e.getRepeatCount() == 0) togglePlayback();
                return true;
            }
            return super.dispatchKeyEvent(e);
        }

        // Страницата е отворена. С курсор: стрелките го местят, OK е клик.
        // Без курсор: стрелките местят фокуса по страницата, OK натиска.
        // Двойно OK: превъртане (при сайт без курсор - първо временен курсор).
        // Задържане на OK (или бутон Menu): менюто на страницата.
        if (webActive()) {
            if (code == KeyEvent.KEYCODE_MENU) {
                if (down && e.getRepeatCount() == 0) openOptions();
                return true;
            }
            if (cursorOn()) {
                switch (code) {
                    case KeyEvent.KEYCODE_DPAD_UP:
                    case KeyEvent.KEYCODE_DPAD_DOWN:
                    case KeyEvent.KEYCODE_DPAD_LEFT:
                    case KeyEvent.KEYCODE_DPAD_RIGHT:
                        if (down) cursorArrow(web, code, e.getRepeatCount());
                        return true;
                    default:
                        break;
                }
            }
            if (okKey) {
                handleOk(e);
                return true;
            }
            if (playKey) {
                if (down && e.getRepeatCount() == 0) togglePlayback();
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    // ---- OK: клик, двойно OK и задържане ----

    private static final int DOUBLE_OK_MS = 350;
    private boolean okPending;
    private boolean okWasIdle;
    private long okPassedAt;

    // Кратко OK с курсор: клик на мястото на курсора. Изпълнява се след кратко изчакване,
    // за да може второто натискане да се разпознае като двойно OK (иначе би кликнало два пъти).
    private final Runnable okSingle = new Runnable() {
        @Override
        public void run() {
            okPending = false;
            if (customView != null) {
                if (!okWasIdle) {
                    tapAt(root, cx, cy);
                    pokeCursor();
                } else {
                    togglePlayback();
                }
            } else if (webActive()) {
                if (okWasIdle) {
                    // Ако курсорът е бил скрит, първото натискане само го показва.
                    pokeCursor();
                } else {
                    tapAt(root, cx, cy);
                    pokeCursor();
                    checkEditableSoon();
                }
            }
        }
    };

    // Изпълнява чакащия клик веднага (когато веднага след него е натиснат друг бутон).
    private void flushOk() {
        if (!okPending) return;
        root.removeCallbacks(okSingle);
        okSingle.run();
    }

    private void cancelOk() {
        okPending = false;
        okPassedAt = 0;
        root.removeCallbacks(okSingle);
    }

    // OK в страница или на цял екран:
    //   кратко     - клик там, където е курсорът;
    //   двойно     - превъртане (едно OK го спира);
    //   задържане  - менюто с опции на страницата.
    private void handleOk(KeyEvent e) {
        long now = SystemClock.uptimeMillis();
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            if (e.getRepeatCount() == 0) {
                okLongHandled = false;
                // Второ натискане скоро след първото: двойно OK.
                if (okPending || (!cursorOn() && now - okPassedAt < DOUBLE_OK_MS)) {
                    cancelOk();
                    okLongHandled = true; // при отпускане не е нито клик, нито задържане
                    doubleOk();
                }
            } else if (!okLongHandled) {
                okLongHandled = true;
                cancelOk();
                openOptions();
            }
            return;
        }
        // Отпускане на бутона.
        boolean skip = okLongHandled || e.isCanceled();
        okLongHandled = false;
        if (skip) return;
        if (scrollMode) {
            setScrollMode(false);
        } else if (now - scrollExitAt < 600) {
            // Второ натискане веднага след спиране на превъртането: не е клик.
            return;
        } else if (!cursorOn()) {
            sendOkToWeb();
            checkEditableSoon();
            okPassedAt = now;
        } else {
            okPending = true;
            okWasIdle = cursorIdle;
            root.postDelayed(okSingle, DOUBLE_OK_MS);
        }
    }

    private void handleBack() {
        if(movieOriginal && !logShown()){closeNative(true);return;}
        if(movieLoading!=null){closeNative(true);return;}
        if(hvLayer!=null){hvStop(false);return;}
        if(cover!=null){closeCover();return;}
        if(tvMode && tvSearching){tvSearchCancel();return;}
        if (tvMode && !tvListShown() && tvControlsOpen) { tvHideBannerNow(); tvFocusVideo(); return; }
        if (scrollMode) {
            setScrollMode(false);
            return;
        }
        if (tvMode) {
            if (!tvListShown()) tvLeave(true);
            else if (tvPlayerGuide != null && tvPlayerGuide.detailsOpen()) tvPlayerGuide.closeDetails();
            else { tvHideListNow(); tvFocusVideo(); }
            return;
        }
        if (tvPanelShown()) {
            if(appBar!=null && !appBar.hasFocus()){focusAppNavigation();return;}
            if(tvSel!=TV_HOME || tvFavouritesOnly){tvSel=TV_HOME;tvFavouritesOnly=false;tvFill(null);}
            else showSection(SECTION_HOME);
            return;
        }
        if (nativeActive()) {
            closeNative(true);
            return;
        }
        if (logShown()) {
            if (domShown()) backToOptions();
            else hideLog();
            return;
        }
        if (customView != null) {
            chromeClient.onHideCustomView();
            return;
        }
        if (web != null && web.getVisibility() == View.VISIBLE) {
            if (web.canGoBack()) web.goBack();
            else backToMenu();
            return;
        }
        if (appSection == SECTION_MOVIES && movieBrowser != null && movieBrowser.back()) return;
        // От средата на дълга страница първо се връща най-горе.
        if (menuHolder.getScrollY() > u(200) && appBar != null && !appBar.hasFocus()) { menuHolder.smoothScrollTo(0, 0); focusAppNavigation(); return; }
        if (appSection != SECTION_HOME) { showSection(SECTION_HOME); return; }
        tvAsk("Изход от приложението?", "", "Изход", this::exitApp, "Остани");
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Задържането на Назад не трябва да връща няколко стъпки наведнъж.
            if (event.getRepeatCount() == 0) handleBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    protected void onPause() {
        super.onPause();
        tvCancelNumberEntry();
        endSwipe(true);
        if (web != null) web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        memoryForeground=true;updateAppMemory();
        reminderTick();
        if (web != null) web.onResume();
        hideSystemBars();
        // Менюто се подготвя при връщане, а не докато системата още сменя екрана.
        if (menuStale) {
            menuStale = false;
            fillMenu();
            scanCache(true);
        }
        // Ако чакаме разрешение за инсталиране и вече е дадено, продължаваме.
        if (pendingApk != null && canInstallPackages()) {
            File f = pendingApk;
            pendingApk = null;
            installApk(f);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        memoryForeground=false;ui.removeCallbacks(appMemoryTick);
        if(hvLayer!=null)hvStop(true);
        tvMoveEnd();
        // Когато излезеш (Home), всичко се спира и при връщане започваш от менюто.
        if (!exiting && !isFinishing() && !isChangingConfigurations()) {
            logEvent("Приложението е скрито (Home, друго приложение или угаснал екран)", true);
            siteReturn = null;
            tvDialogClose();
            closeCover();
            teardownSite();
            menuStale = true; // менюто се обновява при връщане (onResume)
        }
    }

    private boolean menuStale;
    private Runnable siteReturn; // къде се връщаме, когато излезем от сайта

    @Override
    protected void onDestroy() {
        if(hvLayer!=null)hvStop(true);
        if(movieStore!=null)movieStore.close();
        tvDialogClose();
        if(streamDialog!=null)streamDialog.dismiss();
        if(reminderDialog!=null)reminderDialog.dismiss();
        closeCover();
        ui.removeCallbacksAndMessages(null);
        tvReset();
        tvLogoTrim();
        if (tvLogoPool != null) tvLogoPool.shutdownNow();
        closeNative(false);
        if (web != null) {
            root.removeView(web);
            web.destroy();
            web = null;
        }
        super.onDestroy();
        // При Изход прекратяваме и процеса, за да не остава нищо на заден фон.
        if (exiting) {
            try {
                // Последните записи на събитията се довършват преди края.
                IO.shutdown();
                IO.awaitTermination(500, TimeUnit.MILLISECONDS);
            } catch (Throwable ignored) {
            }
            android.os.Process.killProcess(android.os.Process.myPid());
        }
    }

    // ---------- общи помощници ----------

    private static final float[] STAR_XY = {12f, 2.8f, 14.9f, 8.8f, 21.5f, 9.7f, 16.7f, 14.3f,
            17.9f, 20.8f, 12f, 17.7f, 6.1f, 20.8f, 7.3f, 14.3f, 2.5f, 9.7f, 9.1f, 8.8f};

    private static void starPath(Path p) {
        p.reset();
        p.moveTo(STAR_XY[0], STAR_XY[1]);
        for (int i = 2; i + 1 < STAR_XY.length; i += 2) p.lineTo(STAR_XY[i], STAR_XY[i + 1]);
        p.close();
    }

    private static final int MP = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WC = ViewGroup.LayoutParams.WRAP_CONTENT;

    private static ExecutorService newCheckPool() {
        ThreadPoolExecutor p = new ThreadPoolExecutor(4, 4, 20, TimeUnit.SECONDS,
                new LinkedBlockingQueue<Runnable>(), lowPriority("tvs-chk"));
        p.allowCoreThreadTimeOut(true);
        return p;
    }

    private static final ExecutorService CHKNET = newCheckPool();

    private LinearLayout.LayoutParams lpTopW(int w, int h, int topPx) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, h);
        l.topMargin = topPx;
        return l;
    }

    // ====================== МОЯТА ТЕЛЕВИЗИЯ ======================
    // Канали от няколко сайта. Всеки канал има един или повече източника (сайт и запазен поток).
    // Пускането минава по ред: запазеният поток -> нов поток, намерен през страницата на сайта ->
    // следващият източник -> чак накрая се отваря самият сайт.

    private static final int T_TEXT = TvTheme.TEXT;
    private static final int T_TEXT2 = TvTheme.MUTED;
    private static final int T_TEXT3 = TvTheme.MUTED;
    private static final int T_SKY2 = TvTheme.BLUE_LIGHT;
    private static final int T_INK = Color.WHITE;
    // Стъпки при пускане: запазен поток, търсене в страницата, плеърът на самия сайт.
    private static final int TV_DIRECT = 0, TV_CAPTURE = 1, TV_PAGE = 2;
    private static final int TV_OWN = -2, TV_HUNT = -3; // избрано вместо поток: плеърът на сайта, ново търсене
    private static final long TV_OWN_MS = 14L * 24 * 3600 * 1000; // толкова се помни, че сайтът върви само в своя плеър

    // Един източник на канала: от кой сайт е, на коя страница е гледан и кой поток е записан.
    private static class TvSrc {
        String site = "", page = "", stream = "", ref = "", org = "", ua = "", mode = "";
        long ok;     // кога последно е тръгнал
        int fails;   // колко гледания поред основният поток не е тръгнал или е заседнал
        long failAt; // кога последно основният поток е вдигнал неуспех (сайтът с пресен неуспех се пробва последен)
        int bad;     // колко проверки поред източникът не е отговорил
        long chk;    // кога е броена последната грешка/успех от проверка
        int own;     // кой плеър е избран: 0 = приложението решава, 1 = плеърът на сайта, 2 = нашият
        // Резервни потоци на същия сайт: {адрес, Referer, Origin, User-Agent, неуспехи поред}.
        final ArrayList<String[]> alts = new ArrayList<>();
    }

    private static final int TV_MAX_ALTS = 3; // до четири потока на сайт: 1 основен + 3 резервни

    private static class TvChan {
        String id = "", name = "";
        long last;   // кога последно е гледан
        final ArrayList<TvSrc> srcs = new ArrayList<>();
    }

    private final ArrayList<TvChan> tvChans = new ArrayList<>();
    private boolean tvLoaded;

    // Каналите, преместени в „Неработещи“: не се показват, не се пускат и не пречат. Пазят се отделно.
    private final ArrayList<TvChan> tvParked = new ArrayList<>();

    private void tvLoad() {
        if (tvLoaded) return;
        tvLoaded = true;
        tvChans.clear();
        tvParked.clear();
        tvParse(prefs.getString("tvchans", ""), tvChans);
        tvParse(prefs.getString("tvparked", ""), tvParked);
    }

    private void tvParse(String raw, ArrayList<TvChan> out) {
        if (raw == null || raw.isEmpty()) return;
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                TvChan c = new TvChan();
                c.id = o.optString("i");
                c.name = o.optString("n");
                c.last = o.optLong("t");
                JSONArray s = o.optJSONArray("s");
                if (s != null) {
                    for (int j = 0; j < s.length(); j++) {
                        JSONObject so = s.getJSONObject(j);
                        TvSrc x = new TvSrc();
                        x.site = so.optString("a");
                        x.page = so.optString("p");
                        x.stream = so.optString("u");
                        x.ref = so.optString("r");
                        x.org = so.optString("o");
                        x.ua = so.optString("g");
                        x.mode = so.optString("m");
                        x.ok = so.optLong("k");
                        x.fails = so.optInt("f");
                        x.failAt = so.optLong("l");
                        x.bad = so.optInt("b");
                        x.chk = so.optLong("c");
                        x.own = so.optInt("w");
                        JSONArray xa = so.optJSONArray("x");
                        if (xa != null) {
                            for (int k = 0; k < xa.length() && k < TV_MAX_ALTS; k++) {
                                JSONObject ao = xa.getJSONObject(k);
                                String au = ao.optString("u");
                                if (au.isEmpty()) continue;
                                x.alts.add(new String[]{au, ao.optString("r"), ao.optString("o"),
                                        ao.optString("g"), ao.optString("f", "0")});
                            }
                        }
                        c.srcs.add(x);
                    }
                }
                if (!c.id.isEmpty() && !c.name.isEmpty() && !c.srcs.isEmpty()) out.add(c);
            }
        } catch (Exception ignored) {
            // повреден запис: започва се с празен списък
        }
    }

    private JSONArray tvJson(ArrayList<TvChan> list) {
        JSONArray a = new JSONArray();
        try {
            for (TvChan c : list) {
                JSONObject o = new JSONObject();
                o.put("i", c.id);
                o.put("n", c.name);
                o.put("t", c.last);
                JSONArray s = new JSONArray();
                for (TvSrc x : c.srcs) {
                    JSONObject so = new JSONObject();
                    so.put("a", x.site);
                    so.put("p", x.page);
                    so.put("u", x.stream);
                    so.put("r", x.ref);
                    so.put("o", x.org);
                    so.put("g", x.ua);
                    so.put("m", x.mode);
                    so.put("k", x.ok);
                    so.put("f", x.fails);
                    if (x.failAt > 0) so.put("l", x.failAt);
                    if (x.bad > 0) so.put("b", x.bad);
                    if (x.chk > 0) so.put("c", x.chk);
                    if (x.own > 0) so.put("w", x.own);
                    if (!x.alts.isEmpty()) {
                        JSONArray xa = new JSONArray();
                        for (String[] al : x.alts) {
                            JSONObject ao = new JSONObject();
                            ao.put("u", al[0]);
                            ao.put("r", al[1]);
                            ao.put("o", al[2]);
                            ao.put("g", al[3]);
                            ao.put("f", al[4]);
                            xa.put(ao);
                        }
                        so.put("x", xa);
                    }
                    s.put(so);
                }
                o.put("s", s);
                a.put(o);
            }
        } catch (Exception ignored) {
            return null;
        }
        return a;
    }

    private void tvSave() {
        long t0 = SystemClock.uptimeMillis();
        JSONArray a = tvJson(tvChans);
        JSONArray b = tvJson(tvParked);
        if (a == null || b == null) return;
        prefs.edit().putString("tvchans", a.toString()).putString("tvparked", b.toString()).apply();
        long took = SystemClock.uptimeMillis() - t0;
        if (took >= 50) journalAt("V", took, "", "", "запис на каналите");
    }

    private TvChan tvFindParked(String name) {
        String k = tvKeyName(name);
        for (TvChan c : tvParked) {
            if (c.name.equalsIgnoreCase(name.trim()) || tvKeyName(c.name).equals(k)) return c;
        }
        return null;
    }

    // Преместването е на ръка. Каналът пази източниците и любимия си знак; от списъка се маха.
    private void tvParkAll(ArrayList<TvChan> list) {
        int n = 0;
        for (TvChan c : new ArrayList<>(list)) {
            if (!tvChans.contains(c)) continue;
            if (tvMode && tvCur == c) tvLeave(true);
            tvChans.remove(c);
            tvParked.add(c);
            n++;
        }
        if (n == 0) return;
        tvSave();
        String msg = plural(n, "канал е", "канала са") + " в неработещи. Връщат се сами, щом се намери работещ поток.";
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        logEvent("ТВ: " + plural(n, "канал", "канала") + " в неработещи", true);
        if (tvPanelShown()) tvFill(null);
    }

    private void tvUnpark(TvChan c) {
        if (!tvParked.remove(c)) return;
        for (TvSrc x : c.srcs) {
            x.bad = 0;
            x.chk = 0;
        }
        tvChans.add(c);
        tvSave();
    }

    private TvChan tvLastChan() {
        String id = prefs.getString("tvlast", "");
        for (TvChan c : tvChans) {
            if (c.id.equals(id)) return c;
        }
        return tvChans.isEmpty() ? null : tvChans.get(0);
    }

    private TvChan tvFindByName(String name) {
        for (TvChan c : tvChans) {
            if (c.name.equalsIgnoreCase(name.trim())) return c;
        }
        return null;
    }

    private static String plural(int n, String one, String many) {
        return n + " " + (n == 1 ? one : many);
    }

    // Всички сайтове за телевизия (групата "Телевизия"); ако няма такива - всички сайтове.
    private ArrayList<String[]> tvSites() {
        ArrayList<String[]> l = new ArrayList<>();
        for (String[] s : sites) {
            if (family(groupOf(s)) == 0) l.add(s);
        }
        if (l.isEmpty()) l.addAll(sites);
        return l;
    }

    // Предлага име на канала от заглавието на страницата ("bTV - гледай на живо - Сайт" -> "bTV").
    private static String tvGuessName(String title, Uri uri) {
        String t = title == null ? "" : oneLine(title);
        for (String sep : new String[]{" - ", " | ", " – ", " — ", " » ", " :: ", ": "}) {
            int i = t.indexOf(sep);
            if (i > 1) t = t.substring(0, i);
        }
        t = t.trim();
        String low = t.toLowerCase(Locale.ROOT);
        for (String w : new String[]{"гледай ", "гледайте ", "watch "}) {
            if (low.startsWith(w)) {
                t = t.substring(w.length()).trim();
                low = t.toLowerCase(Locale.ROOT);
            }
        }
        for (String w : new String[]{" на живо", " онлайн", " online", " live", " директно"}) {
            int k = low.indexOf(w);
            if (k > 1) {
                t = t.substring(0, k).trim();
                low = t.toLowerCase(Locale.ROOT);
            }
        }
        if (t.length() > 28) t = t.substring(0, 28).trim();
        String slug = tvSlugName(uri);
        String norm = t.toLowerCase(Locale.ROOT).replaceAll("[^a-zа-я0-9]", "");
        String host = uri == null || uri.getHost() == null ? ""
                : uri.getHost().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        boolean generic = norm.length() < 2
                || (!host.isEmpty() && (host.contains(norm) || norm.contains(host.replace("www", ""))))
                || norm.contains("телевизия") || norm.contains("канали") || norm.contains("програма");
        // Заглавието на много сайтове е общо (името на сайта): тогава името идва от адреса.
        if (generic && !slug.isEmpty()) return slug;
        return t.isEmpty() ? slug : t;
    }

    // "btv-comedy-online" -> "bTV Comedy"
    private static String tvSlugName(Uri uri) {
        String seg = uri == null ? null : uri.getLastPathSegment();
        if (seg == null) return "";
        int dot = seg.indexOf('.');
        if (dot > 0) seg = seg.substring(0, dot);
        StringBuilder sb = new StringBuilder();
        for (String w : seg.toLowerCase(Locale.ROOT).split("[-_+ ]+")) {
            if (w.isEmpty() || w.equals("online") || w.equals("live") || w.equals("tv")
                    && sb.length() == 0 || w.equals("gledai") || w.equals("watch")
                    || w.equals("live-stream") || w.equals("stream") || w.equals("kanal")
                    || w.equals("channel") || w.equals("onlayn")) {
                continue;
            }
            String out;
            if (w.equals("btv")) out = "bTV";
            else if (w.equals("tv") || w.equals("hd") || w.equals("bnt") || w.equals("hbo")
                    || w.equals("cnn") || w.equals("mtv") || w.equals("rtl") || w.equals("axn")
                    || w.equals("tlc") || w.equals("amc") || w.equals("bg") || w.equals("nat")
                    || w.equals("ntv") || w.equals("rt")) out = w.toUpperCase(Locale.ROOT);
            else out = Character.toUpperCase(w.charAt(0)) + w.substring(1);
            if (sb.length() > 0) sb.append(' ');
            sb.append(out);
        }
        String r = sb.toString().trim();
        if (r.length() > 28) r = r.substring(0, 28).trim();
        return r.length() < 2 ? "" : r;
    }

    // Страницата на канала може да се отваря сама само ако сочи точно към него
    // (не към началото на сайта, където каналът се избира с клик).
    private static boolean tvCapturable(TvSrc s) {
        if (s.page == null || !s.page.startsWith("http")) return false;
        Uri u = Uri.parse(s.page);
        String path = u.getPath();
        boolean root = path == null || path.isEmpty() || path.equals("/");
        return !root || u.getQuery() != null || u.getFragment() != null;
    }

    // ---- общи части на екраните ----

    private final View.OnFocusChangeListener tvFocus = TvTheme::focus;

    // Главен бутон: светлосин, с тъмен надпис.
    private LinearLayout tvPrimary(int icon, String label, float heightU, float textU,
                                   final Runnable action) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(u(28), 0, u(36), 0);
        b.setFocusable(true);
        b.setClickable(true);
        b.setBackground(TvTheme.control(U, true));
        LinearLayout.LayoutParams ilp = lp(u(textU + 2), u(textU + 2));
        ilp.rightMargin = u(14);
        b.addView(new IconView(this, icon, T_INK), ilp);
        b.addView(text(label, textU, T_INK, tfCondBold, true));
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        b.setOnFocusChangeListener(tvFocus);
        return b;
    }

    // Втори бутон: хапче с икона и надпис.
    private LinearLayout tvPill(int icon, String label, final Runnable action) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(u(icon >= 0 ? 20 : 26), 0, u(26), 0);
        b.setFocusable(true);
        b.setClickable(true);
        b.setBackground(TvTheme.control(U,false));
        if (icon >= 0) {
            LinearLayout.LayoutParams ilp = lp(u(22), u(22));
            ilp.rightMargin = u(10);
            b.addView(new IconView(this, icon, T_SKY2), ilp);
        }
        b.addView(text(label, 19, T_TEXT, tfMedium, true));
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        b.setOnFocusChangeListener(tvFocus);
        return b;
    }

    // ---- екранът „Телевизия“: филтри отгоре, каналите и подробностите под тях ----

    private FrameLayout tvPanel, tvBox;  // tvBox: списъкът или празното състояние
    private LinearLayout tvFilters;      // всички, любими и категориите
    private TextView tvHint;
    private View tvMain;                 // първият елемент в съдържанието: там отива фокусът
    private int tvSel = TV_HOME;         // всички канали или номер на категория

    private boolean tvPanelShown() {
        return tvPanel != null && tvPanel.getVisibility() == View.VISIBLE;
    }

    private void tvBuildPanel() {
        tvPanel = new FrameLayout(this);
        tvPanel.setBackground(TvTheme.background());
        tvPanel.setClipChildren(false);
        HorizontalScrollView filters = new HorizontalScrollView(this);
        filters.setHorizontalScrollBarEnabled(false);
        filters.setClipChildren(false);
        filters.setClipToPadding(false);
        filters.setPadding(u(54), u(12), u(54), u(12));
        tvFilters = TvTheme.buttons(this);
        filters.addView(tvFilters);
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(MP, u(72), Gravity.TOP);
        fl.topMargin = u(98);
        tvPanel.addView(filters, fl);
        tvBox = new FrameLayout(this);
        tvBox.setClipChildren(false);
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(MP, MP);
        bl.leftMargin = u(34); bl.rightMargin = u(54); bl.topMargin = u(176); bl.bottomMargin = u(48);
        tvPanel.addView(tvBox, bl);
        tvHint = text("", 17, TvTheme.MUTED, tfMedium, true);
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(WC, WC, Gravity.BOTTOM | Gravity.START);
        hl.leftMargin = u(56); hl.bottomMargin = u(13);
        tvPanel.addView(tvHint, hl);
        tvPanel.setVisibility(View.GONE);
        root.addView(tvPanel, new FrameLayout.LayoutParams(MP, MP));
    }

    private void tvShowPanel() {
        if (isFinishing()) return;
        appSection = SECTION_TV;
        if (appBar != null) { appBar.setSection(appSection); appBar.setScrolled(0); }
        if (tvMode) tvLeave(false);
        closeNative(false);
        destroyWeb();
        menuHolder.setVisibility(View.GONE);
        homeHero = null;
        tvLoad();
        if (tvPanel == null) tvBuildPanel();
        // Докато екранът е отгоре, менюто отдолу не взима фокус.
        menuHolder.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        tvPanel.setVisibility(View.VISIBLE);
        logEvent("Отворена Моята телевизия");
        tvLogoMissing.clear();
        tvLogoOffline = false;
        tvLogoErrRun = 0;
        // При връщане от гледане в категория фокусът отива на последния гледан канал.
        TvChan last = tvLastChan();
        tvFill(last == null ? null : last.id);
        minuteTick();
        updateState();
    }

    // Докато се гледа канал или се отваря друг екран, този екран не държи памет:
    // изгледите се махат, а логата се освобождават (на диска остават).
    private void tvPanelRelease() {
        closeCover();
        if (tvPanel != null) {
            tvPanel.setVisibility(View.GONE);
            tvBox.removeAllViews();
            tvFilters.removeAllViews();
        }
        tvOverviewGuide = null;
        tvMain = null;
        tvLogoTrim();
    }

    // Скрива екрана, без да връща фокуса в менюто (когато се отваря друг екран).
    private void tvHidePanelQuiet() {
        tvPanelRelease();
        menuHolder.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
    }

    private void tvHidePanel() {
        menuHolder.setVisibility(View.VISIBLE);
        tvSel = TV_HOME; // следващото отваряне от менюто започва от всички канали
        tvHidePanelQuiet();
        if (firstTile != null) firstTile.requestFocus();
        updateState();
    }

    private void tvFillFilters() {
        tvFilters.removeAllViews();
        if (tvChans.isEmpty()) return;
        int[] count = new int[TV_CAT_NAMES.length];
        int favourites = 0;
        for (TvChan c : tvChans) {
            count[tvCatOfName(c.name)]++;
            if (prefs.getBoolean("tvfav:" + c.id, false)) favourites++;
        }
        tvAddFilter("Всички  " + tvChans.size(), TV_HOME);
        if (favourites > 0 || tvFavouritesOnly) tvAddFilter("★  Любими", TV_FAVOURITES);
        for (int i = 0; i < count.length; i++) if (count[i] > 0) tvAddFilter(TV_CAT_NAMES[i], i);
        View add = filterChip("＋  Добави", false, this::tvAddFromSite);
        LinearLayout.LayoutParams lp = lp(WC, u(48)); lp.leftMargin = u(8);
        tvFilters.addView(add, lp);
        for (int i = 0; i < tvFilters.getChildCount(); i++) {
            View chip = tvFilters.getChildAt(i);
            chip.setPadding(u(18), 0, u(18), 0); // да се виждат всички наведнъж
            chip.setOnKeyListener((v, key, event) -> {
                if (key != KeyEvent.KEYCODE_DPAD_DOWN) return false;
                if (event.getAction() == KeyEvent.ACTION_DOWN) tvFocusContent(); // към същия канал, а не към подробностите вдясно
                return true;
            });
        }
    }

    private void tvAddFilter(String label, final int sel) {
        final boolean chosen = sel == TV_FAVOURITES ? tvFavouritesOnly : !tvFavouritesOnly && tvSel == sel;
        View chip = filterChip(label, chosen, () -> {
            tvFavouritesOnly = sel == TV_FAVOURITES;
            tvSel = tvFavouritesOnly ? TV_HOME : sel;
            for (int i = 0; i < tvFilters.getChildCount(); i++) {
                TextView v = (TextView) tvFilters.getChildAt(i);
                if (v.getTag() != null) TvTheme.chip(v, U, v.getTag().equals(sel));
            }
            tvBuildContent();
        });
        chip.setTag(sel);
        LinearLayout.LayoutParams lp = lp(WC, u(48));
        if (tvFilters.getChildCount() > 0) lp.leftMargin = u(8);
        tvFilters.addView(chip, lp);
    }

    // Фокусът отива на избрания филтър над списъка.
    private boolean tvFocusFilters() {
        if (!tvPanelShown() || tvFilters.getChildCount() == 0) return false;
        View chip = tvFilters.findViewWithTag(tvFavouritesOnly ? TV_FAVOURITES : tvSel);
        return (chip == null ? tvFilters.getChildAt(0) : chip).requestFocusFromTouch();
    }

    // Пълни екрана: празно състояние или списък. focusId е каналът, който да остане на фокус.
    private void tvFill(final String focusId) {
        tvFillFilters();
        tvBuildContent();
        if (focusId != null && tvOverviewGuide != null) tvOverviewGuide.setChannels(guideChannels(true), focusId);
        tvHint.setText(tvChans.isEmpty() ? "" : TV_HINT_NORMAL);
        tvPanel.post(() -> { if (tvPanelShown() && cover == null) tvFocusContent(); });
    }

    private String tvSrcNames(TvChan c) {
        StringBuilder sb = new StringBuilder();
        for (TvSrc s : c.srcs) {
            if (sb.length() > 0) sb.append("  ·  ");
            sb.append(s.site);
        }
        return sb.toString();
    }

    private void tvFocusContent() {
        if (tvOverviewGuide != null) tvOverviewGuide.focusChannels();
        else if (tvMain != null) tvMain.requestFocusFromTouch();
    }

    private void tvBuildContent() {
        String selected = tvOverviewGuide == null ? null : tvOverviewGuide.selection();
        tvBox.removeAllViews();
        tvOverviewGuide = null;
        if (tvChans.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL); empty.setGravity(Gravity.CENTER); empty.setClipChildren(false);
            empty.addView(text("Твоите канали са тук", 44, TvTheme.TEXT, tfCondBold, true), lp(WC, WC));
            empty.addView(text("Добави готовия списък или запази канал от познат сайт.", 23, TvTheme.MUTED, tfMedium, false), lpTopW(WC, WC, u(12)));
            tvMain = tvDashboardPill(IC_PLUS, "Добави канали", this::tvAddFromSite);
            empty.addView(tvMain, lpTopW(WC, u(58), u(28)));
            tvBox.addView(empty, new FrameLayout.LayoutParams(MP, MP));
            return;
        }
        tvOverviewGuide = newGuide(false);
        TvChan last = tvLastChan();
        tvOverviewGuide.setChannels(guideChannels(true), selected != null ? selected : last == null ? null : last.id);
        tvOverviewGuide.setGuide(tvGuide, tvEpgError);
        tvBox.addView(tvOverviewGuide, new FrameLayout.LayoutParams(MP, MP));
        tvMain = tvOverviewGuide;
    }

    private LinearLayout tvDashboardPill(int icon, String title, Runnable action) {
        LinearLayout button = tvPill(icon, title, action);
        // The shared focus border stays inside tight toolbar and dialog rows.
        button.setOnFocusChangeListener(null);
        button.setBackground(TvTheme.control(U,false));
        for (int i = 0; i < button.getChildCount(); i++) {
            View child = button.getChildAt(i);
            if (child instanceof TextView) ((TextView) child).setTextColor(TvTheme.TEXT);
        }
        return button;
    }

    // ---- програмата: една за цялото приложение, остава в паметта и докато се гледа ----

    private EpgLoader tvEpgLoader, tvDaysLoader;
    private EpgGuide tvGuide;
    private int tvEpgGeneration;
    private String tvEpgError;
    private long tvGuideLoadedAt;

    // Докато стартира канал, програмата не се чете: плеърът и кутията имат друга работа.
    private final Runnable tvEpgLoadRun = this::tvEpgLoad;

    private void tvEpgLoadSoon() {
        ui.removeCallbacks(tvEpgLoadRun);
        ui.postDelayed(tvEpgLoadRun, 6000);
    }

    private void tvEpgLoad() {
        ui.removeCallbacks(tvEpgLoadRun);
        final boolean video = tvMode;
        if (!video && !homeShown() && !tvPanelShown() && tvTimeline == null || tvChans.isEmpty() || tvEpgLoader != null) return;
        long age = SystemClock.elapsedRealtime() - tvGuideLoadedAt, hour = 60L * 60 * 1000;
        // Докато върви видео, нищо не се тегли: само се чете готов малък файл.
        if (tvGuide != null && age < (video ? 3 * hour : hour)) return;
        final int generation = ++tvEpgGeneration;
        ArrayList<String> names = new ArrayList<>();
        for (TvChan c : tvChans) names.add(c.name);
        tvEpgLoader = new EpgLoader();
        tvEpgLoader.setTiming((what, ms) -> journalAt("P", ms, "", "", what + (video ? " (при гледане)" : " (в менюто)")));
        final EpgLoader.Callback done = (guide, error, last) -> ui.post(() -> {
            if (generation != tvEpgGeneration || isFinishing()) return;
            if (last) {
                tvEpgLoader = null;
                // След неуспех се опитва отново по-скоро.
                tvGuideLoadedAt = SystemClock.elapsedRealtime() - (guide == null ? 50L * 60 * 1000 : 0);
            }
            if (guide != null) tvGuide = video ? guide.shortened(System.currentTimeMillis()) : guide;
            tvEpgError = tvGuide == null ? error : null;
            tvGuideChanged(last);
        });
        if (!video) tvEpgLoader.load(getCacheDir(), names, done);
        else if (tvGuide == null) tvEpgLoader.loadMini(getCacheDir(), done);
        else tvEpgLoader.loadDays(getCacheDir(), done);
    }

    private void tvGuideChanged(boolean last) {
        if (homeShown()) homeRefresh();
        if (tvOverviewGuide != null) tvOverviewGuide.setGuide(tvGuide, tvEpgError);
        if (tvPlayerGuide != null) tvPlayerGuide.setGuide(tvGuide, tvEpgError);
        if (tvTimeline != null) {
            if (!tvTimeline.hasDays()) tvTimeline.setGuide(tvGuide, tvEpgError);
            if (last) tvDaysLoad();
        }
        if (tvMode && tvCur != null && tvBanner != null && tvBanner.getVisibility() == View.VISIBLE) tvBannerRefresh();
    }

    // Трите дни се четат само за екрана с програмата по часове и се забравят, когато той се затвори.
    private void tvDaysLoad() {
        if (tvTimeline == null) return;
        if (tvDaysLoader != null) tvDaysLoader.cancel();
        final TvEpgPanel panel = tvTimeline;
        final EpgLoader loader = tvDaysLoader = new EpgLoader();
        loader.loadDays(getCacheDir(), (guide, error, last) -> ui.post(() -> {
            if (tvDaysLoader == loader) tvDaysLoader = null;
            if (guide != null && tvTimeline == panel) panel.setDays(guide);
        }));
    }

    // Спира четенето (преди видео); прочетената програма остава.
    private void tvEpgStop() {
        ui.removeCallbacks(tvEpgLoadRun);
        tvEpgGeneration++;
        if (tvEpgLoader != null) tvEpgLoader.cancel();
        tvEpgLoader = null;
    }

    private String tvClock(long time) {
        return new java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(new java.util.Date(time));
    }

    private String tvEventTime(EpgGuide.Event event) {
        return tvClock(event.start) + " – " + tvClock(event.end);
    }

    private int tvEventProgress(EpgGuide.Event e) {
        return (int) Math.max(0, Math.min(1000, (System.currentTimeMillis() - e.start) * 1000 / Math.max(1, e.end - e.start)));
    }

    // Отваря сайт, за да се запази канал от него. При "Назад" се връща към този екран.
    private void tvOpenSite(String[] site) {
        tvHidePanel();
        openSite(site);
        siteReturn = new Runnable() {
            @Override
            public void run() {
                tvShowPanel();
            }
        };
        Toast.makeText(this, "Пусни канал, задръж OK и в „Видео на страницата“ избери „Запази в Телевизия“",
                Toast.LENGTH_LONG).show();
    }

    // ---- прозорчета (запазване, преименуване, източници) ----

    private Dialog tvDialog;

    private void tvDialogClose() {
        Dialog d = tvDialog;
        tvDialog = null;
        if (d != null) {
            try {
                d.dismiss();
            } catch (Exception ignored) {
            }
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    // Карта на прозорче: заглавие и по желание пояснение под него.
    private LinearLayout tvCard(String title, String sub) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(u(40), u(32), u(40), u(34));
        card.setClipChildren(false); card.setClipToPadding(false);
        card.setBackground(TvTheme.panel(u(18), 0xFF141C25, 0, 0));
        TextView heading = text(title, 34, TvTheme.TEXT, tfCondBold, false);
        heading.setMaxLines(2); heading.setEllipsize(TextUtils.TruncateAt.END); heading.setLineSpacing(0, 0.96f);
        card.addView(heading);
        if (sub != null && !sub.isEmpty()) {
            TextView s = text(sub, 19, TvTheme.MUTED, tfMedium, false);
            s.setPadding(0, u(8), 0, 0);
            card.addView(s);
        }
        return card;
    }

    // Въпрос с един или два бутона. no = null: само съобщение.
    private void tvAsk(String title, String message, String yes, final Runnable action, String no) {
        LinearLayout card = tvCard(title, null);
        TextView about = text(message, 22, 0xFFCBD4DE, tfMedium, false);
        about.setLineSpacing(0, 1.08f);
        int width = message.length() > 300 ? 1080 : no == null ? 640 : 720;
        LinearLayout box = new LinearLayout(this);
        box.addView(about, lp(MP, WC));
        View text = message.isEmpty() ? null : tvLongText(card, box, width - 80, 480, 12);
        LinearLayout row = TvTheme.buttons(this);
        View first = tvTextButton(yes, 1, () -> { tvDialogClose(); if (action != null) action.run(); });
        first.setId(View.generateViewId());
        if (text != null) text.setNextFocusDownId(first.getId()); // след дългия текст идва главният бутон
        row.addView(first, new LinearLayout.LayoutParams(0, u(60), 1f));
        if (no != null) {
            LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, u(60), 1f); second.leftMargin = u(14);
            row.addView(tvTextButton(no, 0, this::tvDialogClose), second);
        }
        card.addView(row, lpTopW(MP, WC, u(24)));
        tvDialogShow(card, width, first);
    }

    // Текст в прозорец: който не се побира, се превърта със стрелките и избледнява на ръба, без да минава върху бутоните.
    private View tvLongText(LinearLayout card, LinearLayout box, int widthUnits, int mostUnits, int topUnits) {
        box.measure(View.MeasureSpec.makeMeasureSpec(u(widthUnits), View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
        int all = box.getMeasuredHeight(), most = u(mostUnits);
        ScrollView scroll = TvTheme.scroll(this, box, 0);
        scroll.setFocusable(all > most);
        scroll.setBackground(new StateListDrawable());
        scroll.setVerticalFadingEdgeEnabled(true); scroll.setFadingEdgeLength(u(40));
        card.addView(scroll, lpTopW(MP, Math.min(all, most), u(topUnits)));
        return scroll;
    }

    private void tvDialogShow(LinearLayout card, int widthUnits, final View focus) {
        if (isFinishing()) return;
        tvDialogClose();
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg.setContentView(card);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(u(widthUnits), ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
        }
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                if (tvDialog == dlg) tvDialog = null;
                hideSystemBars();
            }
        });
        tvDialog = dlg;
        dlg.show();
        // По-новите Android може да откажат избора преди първия кадър: тогава прозорецът сам започва оттук.
        if (focus != null && !focus.requestFocus() && Build.VERSION.SDK_INT >= 26) focus.setFocusedByDefault(true);
    }

    // Списък в прозорец: дългият се превърта, а светлината около избрания ред не се реже.
    private void tvScroll(LinearLayout card, LinearLayout list, int top) {
        int edge = u(18);
        list.measure(View.MeasureSpec.makeMeasureSpec(u(700), View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
        LinearLayout.LayoutParams lp = lpTopW(MP, Math.min(u(500), list.getMeasuredHeight()) + 2 * edge, u(top) - edge);
        lp.leftMargin = lp.rightMargin = lp.bottomMargin = -edge;
        card.addView(TvTheme.scroll(this, list, edge), lp);
    }

    // Ред за избор в прозорче. style: 0 обикновен, 1 главен (светлосин), 2 опасен (червеникав).
    private LinearLayout tvChoice(String num, String label, String right, int style,
                                  final Runnable action) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(u(24), 0, u(24), 0);
        r.setFocusable(true);
        r.setClickable(true);
        if (style == 1) {
            r.setBackground(TvTheme.control(U, true));
        } else if (style == 2) {
            r.setBackground(TvTheme.tinted(U, 0x26FF6576, 0x66FF6576));
        } else {
            r.setBackground(TvTheme.control(U, false));
        }
        int fg = style == 1 ? Color.WHITE : style == 2 ? TvTheme.FAILURE : T_TEXT;
        if (num != null) {
            r.addView(TvTheme.soft(text(num, 26, T_SKY2, tfCondBold, true), T_SKY2), lp(u(44), WC));
        }
        r.addView(TvTheme.soft(text(label, 24, fg, tfCondBold, true), fg), new LinearLayout.LayoutParams(0, WC, 1f));
        if (right != null) {
            TextView rt = TvTheme.soft(text(right, 18, T_TEXT3, tfMedium, true), T_TEXT3);
            LinearLayout.LayoutParams rl = lp(WC, WC);
            rl.leftMargin = u(14);
            r.addView(rt, rl);
        }
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        return r;
    }

    // Въпрос с един отговор от списък. selected е отбелязаният сега или -1.
    private void tvChoose(String title, String sub, List<String> labels, int selected, final MovieBrowser.Pick pick) {
        LinearLayout card = tvCard(title, sub);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        View focus = null;
        for (int i = 0; i < labels.size(); i++) {
            final int index = i;
            View row = tvChoice(null, labels.get(i), i == selected ? "✓" : null, i == selected ? 1 : 0, () -> { tvDialogClose(); pick.picked(index); });
            list.addView(row, lpTopW(MP, u(62), i == 0 ? 0 : u(10)));
            if (focus == null || i == selected) focus = row;
        }
        tvScroll(card, list, 24);
        tvDialogShow(card, 820, focus);
    }

    private EditText tvField(String hint, String value, int type) {
        EditText et = new EditText(this);
        et.setBackground(TvTheme.control(U, false));
        et.setPadding(u(22), u(10), u(22), u(10));
        et.setHint(hint);
        et.setTextColor(T_TEXT);
        et.setHintTextColor(T_TEXT3);
        ts(et, 28);
        et.setInputType(type);
        et.setTypeface(tfMedium);
        et.setText(value);
        et.setSelection(et.getText().length());
        return et;
    }

    // Прозорче с поле за текст. Затваря се, когато отговорът е приет (true).
    private interface TvText { boolean done(String text); }

    private void tvAskText(String title, String sub, String hint, String initial, int type, String okLabel, final TvText done) {
        LinearLayout card = tvCard(title, sub);
        final EditText et = tvField(hint, initial, type);
        et.setSingleLine(true);
        et.setImeOptions(EditorInfo.IME_ACTION_DONE);
        card.addView(et, lpTopW(MP, u(68), u(22)));
        final Runnable ok = () -> {
            Dialog asked = tvDialog;
            if (done.done(oneLine(et.getText().toString())) && tvDialog == asked) tvDialogClose();
        };
        et.setOnEditorActionListener((v, action, event) -> { ok.run(); return true; });
        LinearLayout btns = new LinearLayout(this);
        btns.setClipChildren(false);
        btns.addView(tvPrimary(IC_CHECK, okLabel, 64, 22, ok), lp(WC, u(64)));
        LinearLayout.LayoutParams cl = lp(WC, u(64));
        cl.leftMargin = u(14);
        btns.addView(tvPill(-1, "Отказ", this::tvDialogClose), cl);
        card.addView(btns, lpTopW(WC, u(64), u(22)));
        tvDialogShow(card, 760, et);
        final InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        et.postDelayed(() -> { if (imm != null && et.isShown()) imm.showSoftInput(et, InputMethodManager.SHOW_IMPLICIT); }, 150);
    }

    private interface TvNameCb {
        void done(String name);
    }

    private void tvAskName(String title, String sub, String initial, String okLabel, final TvNameCb cb) {
        tvAskText(title, sub, "Име на канала", initial, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS, okLabel, text -> {
            if (text.isEmpty()) { Toast.makeText(this, "Напиши име на канала", Toast.LENGTH_SHORT).show(); return false; }
            cb.done(text.length() > 40 ? text.substring(0, 40).trim() : text);
            return true;
        });
    }

    private interface TvNumCb {
        void done(int n);
    }

    private void tvAskNumber(String title, String sub, final int max, final TvNumCb cb) {
        tvAskText(title, sub, "Номер от 1 до " + max, "", InputType.TYPE_CLASS_NUMBER, "Премести", text -> {
            int n = text.matches("[0-9]{1,6}") ? Integer.parseInt(text) : 0;
            if (n < 1 || n > max) { Toast.makeText(this, "Напиши номер от 1 до " + max, Toast.LENGTH_SHORT).show(); return false; }
            cb.done(n);
            return true;
        });
    }

    // Ред във „Видео на страницата“: намереният поток и бутон за запазване като канал.
    private View mediaLine(String url, String label) {
        LinearLayout line = new LinearLayout(this);
        line.setClipChildren(false);
        line.addView(tag(tvChoice(null, label, shortName(url), 0, () -> runOption("#media:" + url)), "#media:" + url), new LinearLayout.LayoutParams(0, u(58), 1f));
        LinearLayout.LayoutParams save = lp(WC, u(58));
        save.leftMargin = u(12);
        line.addView(tag(tvTextButton("Запази в Телевизия", 0, () -> runOption("#tvsave:" + url)), "#tvsave:" + url), save);
        return line;
    }

    private void tvSaveFlow(final String streamUrl) {
        if (web == null) return;
        tvLoad();
        HashMap<String, String> h;
        synchronized (mediaPlaylists) {
            h = mediaPlaylists.get(streamUrl);
        }
        if (h == null) {
            synchronized (mediaFiles) {
                h = mediaFiles.get(streamUrl);
            }
        }
        final TvSrc src = new TvSrc();
        src.stream = streamUrl;
        if (h != null) {
            src.ref = nz(h.get("Referer"));
            src.org = nz(h.get("Origin"));
            src.ua = nz(h.get("User-Agent"));
        }
        if (src.ua.isEmpty()) src.ua = nz(web.getSettings().getUserAgentString());
        String cur = web.getUrl();
        if (cur == null || !cur.startsWith("http")) cur = pageUrl != null ? pageUrl : "";
        src.page = cur;
        src.site = curSiteName.isEmpty() ? (cur.isEmpty() ? "Сайт" : hostOf(cur)) : curSiteName;
        src.mode = curMode;
        final String guess = tvGuessName(web.getTitle(), cur.isEmpty() ? null : Uri.parse(cur));

        LinearLayout card = tvCard("Запази в Моята телевизия", null);
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.HORIZONTAL);
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.setPadding(u(22), 0, u(22), 0);
        GradientDrawable ig = new GradientDrawable();
        ig.setColor(0x0FFFFFFF);
        ig.setCornerRadius(u(18));
        ig.setStroke(Math.max(1, u(1)), 0x1AFFFFFF);
        info.setBackground(ig);
        info.addView(text("Сайт ", 18, T_TEXT2, tfMedium, true));
        info.addView(text(src.site, 18, T_TEXT, tfCondBold, true));
        info.addView(text("   ·   поток ", 18, T_TEXT2, tfMedium, true));
        info.addView(text(shortName(streamUrl), 18, T_TEXT, tfCondBold, true),
                new LinearLayout.LayoutParams(0, WC, 1f));
        card.addView(info, lpTopW(MP, u(64), u(16)));

        TextView lab = text("Към кой канал да се добави?", 18, T_TEXT3, tfMedium, true);
        lab.setPadding(0, u(22), 0, u(10));
        card.addView(lab);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout newRow = tvChoice("+", "Нов канал", null, 1, new Runnable() {
            @Override
            public void run() {
                tvAskName("Име на канала", "Така ще се вижда в списъка", guess, "Запази",
                        new TvNameCb() {
                            @Override
                            public void done(String name) {
                                tvStoreSource(null, name, src);
                            }
                        });
            }
        });
        list.addView(newRow, lp(MP, u(62)));
        for (int i = 0; i < tvChans.size(); i++) {
            final TvChan c = tvChans.get(i);
            list.addView(tvChoice(String.valueOf(i + 1), c.name,
                    plural(c.srcs.size(), "източник", "източника"), 0, new Runnable() {
                        @Override
                        public void run() {
                            tvDialogClose();
                            tvStoreSource(c, c.name, src);
                        }
                    }), lpTopW(MP, u(62), u(10)));
        }
        tvScroll(card, list, 24);
        tvDialogShow(card, 840, newRow);
    }

    private static boolean tvSameWebsite(TvSrc a,TvSrc b){
        if(a.site.equalsIgnoreCase(b.site))return true;
        String host=hostOf(a.page),other=hostOf(b.page);
        if(!host.isEmpty() && host.equalsIgnoreCase(other))return true;
        return mediaKind(b.page)!=0 && !host.isEmpty() && host.equalsIgnoreCase(hostOf(b.ref));
    }

    // 1 = записан, 0 = дубликат, -1 = всички места са заети от работещи потоци.
    // Няма разлика между ръчно добавени и намерени потоци: на сайт има най-много 1 основен + 3 резервни,
    // а се заменя само това, което не работи.
    private boolean tvBrokenStream(String url,int fails){
        return fails>0 || tvSessBad.contains(url);
    }

    private int tvKeepStream(TvChan channel,TvSrc source,String[] incoming){
        String active=tvMode && tvCur==channel?nz(tvTryUrl):"";
        String key=tvStreamKey(incoming[0]);
        boolean mainBroken=!source.stream.isEmpty() && !source.stream.equals(active) && tvBrokenStream(source.stream,source.fails);
        if(!source.stream.isEmpty() && key.equals(tvStreamKey(source.stream))){
            if(mainBroken){source.stream=incoming[0];source.ref=incoming[1];source.org=incoming[2];source.ua=incoming[3];source.fails=0;return 1;}
            return 0;
        }
        for(int i=0;i<source.alts.size();i++){
            String[] old=source.alts.get(i);
            if(key.equals(tvStreamKey(old[0]))){
                if(!old[0].equals(active) && tvBrokenStream(old[0],tvAltFails(old))){source.alts.set(i,incoming);return 1;}
                return 0;
            }
        }
        if(source.stream.isEmpty() || mainBroken){
            source.stream=incoming[0];source.ref=incoming[1];source.org=incoming[2];source.ua=incoming[3];source.fails=0;return 1;
        }
        int replace=-1,worst=0;
        for(int i=0;i<source.alts.size();i++){
            String[] old=source.alts.get(i);if(old[0].equals(active))continue;
            int failed=tvAltFails(old)+(tvSessBad.contains(old[0])?100:0);
            if(failed>worst){worst=failed;replace=i;}
        }
        if(replace>=0){source.alts.set(replace,incoming);return 1;}
        if(source.alts.size()>=TV_MAX_ALTS)return -1;
        source.alts.add(incoming);return 1;
    }

    private void tvAddStreamDialog(final TvChan channel,final int site,final Runnable done){
        if(site<0 || site>=channel.srcs.size())return;
        final TvSrc source=channel.srcs.get(site);
        tvDialogClose();
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(u(46),u(40),u(46),u(36));
        card.setBackground(TvTheme.panel(u(22),TvTheme.SURFACE,TvTheme.OUTLINE,U));
        card.addView(text("Добави поток · "+source.site,38,TvTheme.TEXT,tfCondBold,true));
        card.addView(text("Въведи директен HTTP или HTTPS адрес на потока.",21,TvTheme.MUTED,tfMedium,true),lpTopW(MP,WC,u(14)));
        card.addView(text("URL на потока",22,TvTheme.TEXT,tfCondBold,true),lpTopW(MP,WC,u(30)));
        final EditText input=new EditText(this);input.setSingleLine(true);input.setHint("https://example.com/live/channel.m3u8");
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setTextColor(TvTheme.TEXT);input.setHintTextColor(0xFF5F7898);ts(input,25);input.setTypeface(tfMedium);
        input.setPadding(u(24),u(12),u(24),u(12));input.setBackground(TvTheme.tinted(U,TvTheme.SURFACE_ALT,TvTheme.FOCUS));
        card.addView(input,lpTopW(MP,u(70),u(12)));
        LinearLayout info=new LinearLayout(this);info.setGravity(Gravity.CENTER_VERTICAL);
        final TextView badge=text("—",19,TvTheme.MUTED,tfCondBold,true);badge.setGravity(Gravity.CENTER);badge.setPadding(u(20),u(8),u(20),u(8));badge.setBackground(TvTheme.panel(u(10),TvTheme.BUTTON,0,0));
        info.addView(badge,lp(WC,WC));
        LinearLayout.LayoutParams hl=lp(WC,WC);hl.leftMargin=u(16);info.addView(text("Реалната проверка се извършва отделно.",20,TvTheme.MUTED,tfMedium,true),hl);
        card.addView(info,lpTopW(MP,WC,u(18)));
        input.addTextChangedListener(new android.text.TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            @Override public void onTextChanged(CharSequence s,int a,int b,int c){}
            @Override public void afterTextChanged(android.text.Editable e){
                String v=e.toString().trim().toLowerCase(Locale.ROOT);
                if(v.startsWith("https://")){badge.setText("HTTPS");badge.setTextColor(TvTheme.PLAYING);}
                else if(v.startsWith("http://")){badge.setText("HTTP");badge.setTextColor(TvTheme.WARNING);}
                else{badge.setText("—");badge.setTextColor(TvTheme.MUTED);}
            }
        });
        final Runnable save=()->{
            String url=input.getText().toString().trim();Uri uri=Uri.parse(url);
            if((!"https".equalsIgnoreCase(uri.getScheme()) && !"http".equalsIgnoreCase(uri.getScheme())) || nz(uri.getHost()).isEmpty()){
                input.setError("Въведи пълен HTTP или HTTPS адрес");return;
            }
            int saved=tvKeepStream(channel,source,new String[]{url,source.ref,source.org,source.ua,"0"});
            if(saved<0){input.setError("Всичките "+(TV_MAX_ALTS+1)+" потока работят. Премахни ненужния от управлението на канала.");return;}
            if(saved>0){tvSave();}
            tvBannerRefresh();tvDialogClose();if(done!=null)done.run();
        };
        input.setOnEditorActionListener((v,actionId,event)->{if(actionId==EditorInfo.IME_ACTION_DONE){save.run();return true;}return false;});
        LinearLayout actions=TvTheme.buttons(this);
        actions.addView(tvTextButton("✓  Запази",1,save),new LinearLayout.LayoutParams(u(260),u(62)));
        LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(u(260),u(62));cl.leftMargin=u(16);
        actions.addView(tvTextButton("Отказ",0,()->{tvDialogClose();if(done!=null)done.run();}),cl);
        card.addView(actions,lpTopW(MP,u(62),u(34)));
        tvDialogShow(card,1000,input);
    }

    // Записва източника в канала. Същото име = същият канал; същият сайт = заменя стария източник.
    // Избор на качество за родния плеър: оригинал или най-много 720p, 576p, 480p.
    private void tvQualityDialog() {
        if (tvSite) {
            tvShowBanner(3500, "Качеството се избира от плеъра на сайта");
            return;
        }
        LinearLayout card = tvCard("Качество на видеото",
                "По-ниското качество е по-леко за кутията. Важи за всички канали и филми.");
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        View first = null;
        int cur = videoQuality();
        for (int q = 0; q < 4; q++) {
            final int qq = q;
            LinearLayout row = tvChoice(null, q == 0 ? "Оригинал" : "До " + (q == 1 ? "720p"
                    : q == 2 ? "576p" : "480p"), q == cur ? "● избрано" : null,
                    q == cur ? 1 : 0, new Runnable() {
                        @Override
                        public void run() {
                            prefs.edit().putInt("vq", qq).apply();
                            applyQuality();
                            tvDialogClose();
                            Toast.makeText(MainActivity.this, "Качество: " + qualityName(qq),
                                    Toast.LENGTH_SHORT).show();
                            if (optBox != null && logShown() && !domShown()) buildOptions();
                        }
                    });
            list.addView(row, lpTopW(MP, u(62), q == 0 ? 0 : u(10)));
            if (q == cur) first = row;
        }
        if (first == null) first = list.getChildAt(0);
        card.addView(list, lpTopW(MP, WC, u(24)));
        tvDialogShow(card, 700, first);
    }

    private static boolean samePage(String a, String b) {
        return trimPage(a).equals(trimPage(b));
    }

    private static String trimPage(String u) {
        String s = u == null ? "" : u;
        int h = s.indexOf('#');
        if (h >= 0) s = s.substring(0, h);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s.toLowerCase(Locale.ROOT);
    }

    private void tvStoreSource(TvChan c, String name, TvSrc src) {
        if (c == null) c = tvFindByName(name);
        if (c == null) {
            // Каналът е в неработещи, а ти го добавяш пак: връща се в списъка и получава новия източник.
            TvChan pk = tvFindParked(name);
            if (pk != null) {
                tvUnpark(pk);
                c = pk;
            }
        }
        boolean created = false;
        if (c == null) {
            c = new TvChan();
            c.id = Long.toString(System.currentTimeMillis(), 36) + tvChans.size();
            c.name = name;
            tvChans.add(c);
            created = true;
        }
        boolean replaced = false;
        boolean extra = false;
        for (int i = 0; i < c.srcs.size(); i++) {
            TvSrc old = c.srcs.get(i);
            if (tvSameWebsite(old,src)) {
                if(!src.stream.isEmpty()){
                    int saved=tvKeepStream(c,old,new String[]{src.stream,src.ref,src.org,src.ua,"0"});
                    if(saved<0){Toast.makeText(this,"Този сайт вече има "+(TV_MAX_ALTS+1)+" работещи потока",Toast.LENGTH_LONG).show();return;}
                    extra=saved>0;
                }
                if(old.page.isEmpty())old.page=src.page;
                replaced = true;
                break;
            }
        }
        if (!replaced) c.srcs.add(src);
        tvSave();
        String msg = created ? "Запазено: „" + c.name + "“ е канал " + tvChans.size()
                : extra ? "Добавен резервен поток към " + src.site + " на „" + c.name + "“"
                : replaced ? "Обновен източник " + src.site + " на „" + c.name + "“"
                : "Добавен източник " + src.site + " към „" + c.name + "“";
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        logEvent("ТВ: " + msg);
    }

    // ---- промяна на канал (задържане на OK върху канал) ----

    // ---- местене на канал: на номер или с ↑ ↓ ----
    // Номерата са тези, които се виждат в списъка (при филтър - в него).

    private TvChan tvMoveChan;       // канал, който се мести със стрелките
    private boolean tvMoveDirty;
    private int tvMoveSwallow = -1;  // бутон, чието край на натискане след затваряне на режима се поглъща
    private final Runnable tvMoveSaveRun = new Runnable() {
        @Override
        public void run() {
            if (tvMoveDirty) {
                tvMoveDirty = false;
                tvSave();
            }
        }
    };
    private static final String TV_HINT_NORMAL = "OK  Гледай      Задръж OK  Управление      →  Подробности      ←  Категории      0–9  Номер на канал";

    private ArrayList<TvGuidePanel.Channel> tvShownList() {
        return guideChannels(tvPanelShown() && tvOverviewGuide != null && !tvMode);
    }

    private int tvShownPos(TvChan c) {
        ArrayList<TvGuidePanel.Channel> vis = tvShownList();
        for (int i = 0; i < vis.size(); i++) {
            if (vis.get(i).id.equals(c.id)) return i + 1;
        }
        return -1;
    }

    private void tvShowMoved(TvChan c) {
        if (tvPanelShown() && tvOverviewGuide != null) {
            tvOverviewGuide.setChannels(guideChannels(true), c.id);
            tvOverviewGuide.focusChannels();
        }
    }

    private void tvMoveToNumber(TvChan c, int n) {
        ArrayList<TvGuidePanel.Channel> vis = tvShownList();
        if (vis.isEmpty()) return;
        n = Math.max(1, Math.min(vis.size(), n));
        TvChan target = tvById(vis.get(n - 1).id);
        int from = tvChans.indexOf(c);
        int to = target == null ? -1 : tvChans.indexOf(target);
        if (from < 0 || to < 0 || from == to) return;
        tvChans.remove(from);
        tvChans.add(to, c);
        tvSave();
        Toast.makeText(this, "„" + c.name + "“ е на №" + n, Toast.LENGTH_SHORT).show();
        tvShowMoved(c);
    }

    private void tvMoveAsk(final TvChan c) {
        int max = tvShownList().size();
        int now = tvShownPos(c);
        if (max < 2) return;
        tvAskNumber("Премести „" + c.name + "“",
                (now > 0 ? "Сега е на №" + now + " от " + max + ". " : "") + "Напиши номера, на който да е.",
                max, new TvNumCb() {
                    @Override
                    public void done(int n) {
                        tvMoveToNumber(c, n);
                    }
                });
    }

    // Белязва канала: ↑ ↓ го местят с по едно място, OK или Назад приключват.
    private void tvMoveStart(TvChan c) {
        if (!tvPanelShown() || tvOverviewGuide == null || tvMode || tvShownPos(c) < 0) {
            Toast.makeText(this, "Каналът не е в списъка, който се вижда сега.", Toast.LENGTH_LONG).show();
            return;
        }
        tvMoveChan = c;
        tvMoveDirty = false;
        tvOverviewGuide.setChannels(guideChannels(true), c.id);
        tvOverviewGuide.focusChannels();
        if (tvHint != null) tvHint.setText("↑ ↓ Мести „" + c.name + "“    OK Готово");
        Toast.makeText(this, "Мести „" + c.name + "“ със ↑ ↓. OK приключва.", Toast.LENGTH_LONG).show();
    }

    private void tvMoveStep(int dir) {
        TvChan c = tvMoveChan;
        if (c == null || tvOverviewGuide == null) return;
        ArrayList<TvGuidePanel.Channel> vis = guideChannels(true);
        int p = -1;
        for (int i = 0; i < vis.size(); i++) {
            if (vis.get(i).id.equals(c.id)) p = i;
        }
        int q = p + dir;
        if (p < 0 || q < 0 || q >= vis.size()) return;
        TvChan other = tvById(vis.get(q).id);
        int a = tvChans.indexOf(c);
        int b = other == null ? -1 : tvChans.indexOf(other);
        if (a < 0 || b < 0) return;
        Collections.swap(tvChans, a, b);
        tvMoveDirty = true;
        tvOverviewGuide.rememberPosition();
        tvOverviewGuide.setChannels(guideChannels(true), c.id);
        tvOverviewGuide.focusChannels();
        ui.removeCallbacks(tvMoveSaveRun);
        ui.postDelayed(tvMoveSaveRun, 2000);
    }

    private void tvMoveEnd() {
        TvChan c = tvMoveChan;
        if (c == null) return;
        tvMoveChan = null;
        ui.removeCallbacks(tvMoveSaveRun);
        if (tvMoveDirty) {
            tvMoveDirty = false;
            tvSave();
        }
        if (tvHint != null) tvHint.setText(TV_HINT_NORMAL);
        int pos = tvShownPos(c);
        if (pos > 0) Toast.makeText(this, "„" + c.name + "“ е на №" + pos, Toast.LENGTH_SHORT).show();
    }

    private void tvChannelMenu(final TvChan c) {
        final int idx = tvChans.indexOf(c);
        if (idx < 0) return;
        LinearLayout card = tvCard(c.name, plural(c.srcs.size(), "източник", "източника")
                + ": " + tvSrcNames(c));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout first = tvChoice(null, "Преименувай", null, 0, new Runnable() {
            @Override
            public void run() {
                tvAskName("Преименувай канала", null, c.name, "Запази", new TvNameCb() {
                    @Override
                    public void done(String name) {
                        TvChan other = tvFindByName(name);
                        if (other == null) other = tvFindParked(name);
                        if (other != null && other != c) {
                            Toast.makeText(MainActivity.this, "Вече има канал с това име",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        c.name = name;
                        tvSave();
                        if (tvPanelShown()) tvFill(c.id);
                    }
                });
            }
        });
        list.addView(first, lp(MP, u(62)));
        final int shownPos = tvShownPos(c);
        list.addView(tvChoice(null, "Премести на номер", shownPos > 0 ? "сега №" + shownPos : null, 0, new Runnable() {
            @Override
            public void run() {
                tvMoveAsk(c);
            }
        }), lpTopW(MP, u(62), u(10)));
        if (tvPanelShown() && tvOverviewGuide != null && !tvMode) {
            list.addView(tvChoice(null, "Премести със ↑ ↓", "OK приключва", 0, new Runnable() {
                @Override
                public void run() {
                    tvDialogClose();
                    tvMoveStart(c);
                }
            }), lpTopW(MP, u(62), u(10)));
        }
        list.addView(tvChoice(null, "Обнови потоците", "пуска канала и търси още", 0, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
                if(tvMode && tvCur==c && tvPlaying)tvMoreStart(false);
                else{tvMoreChan=c;tvTuneUser(c,-1);}
            }
        }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Източници", String.valueOf(c.srcs.size()), 0, new Runnable() {
            @Override
            public void run() {
                tvSourcesDialog(c);
            }
        }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Премести в неработещи", "връща се сам, ако се оправи", 0, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
                ArrayList<TvChan> one = new ArrayList<>();
                one.add(c);
                tvParkAll(one);
            }
        }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Изтрий канала", null, 2, new Runnable() {
            @Override
            public void run() {
                tvConfirmDelete(c);
            }
        }), lpTopW(MP, u(62), u(10)));
        tvScroll(card, list, 24);
        tvDialogShow(card, 760, first);
    }

    private void tvConfirmDelete(final TvChan c) {
        LinearLayout card = tvCard("Да изтрия ли „" + c.name + "“?",
                "Каналът и запазените му източници ще се премахнат от списъка.");
        LinearLayout no = tvChoice(null, "Не, остави го", null, 1, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
            }
        });
        card.addView(no, lpTopW(MP, u(62), u(24)));
        card.addView(tvChoice(null, "Изтрий", null, 2, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
                boolean wasParked = tvParked.contains(c);
                tvChans.remove(c);
                tvParked.remove(c);
                prefs.edit().remove("tvfav:" + c.id).apply();
                tvSave();
                if (tvPanelShown()) tvFill(null);
                if (wasParked) tvParkedDialog();
            }
        }), lpTopW(MP, u(62), u(10)));
        tvDialogShow(card, 760, no);
    }

    private void tvSourcesDialog(final TvChan c) {
        LinearLayout card = tvCard("Източници на „" + c.name + "“",
                "Първият се пробва първи. Ако не тръгне, се минава на следващия.");
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        View first = null;
        for (int i = 0; i < c.srcs.size(); i++) {
            final int si = i;
            TvSrc s = c.srcs.get(i);
            String right = (i == 0 ? "основен" : "резервен") + " · "
                    + (s.stream.isEmpty() ? "без поток" : "с поток");
            LinearLayout r = tvChoice(String.valueOf(i + 1), s.site, right, 0, new Runnable() {
                @Override
                public void run() {
                    tvSourceMenu(c, si);
                }
            });
            if (first == null) first = r;
            list.addView(r, lpTopW(MP, u(62), i == 0 ? 0 : u(10)));
        }
        LinearLayout back = tvChoice(null, "Готово", null, 1, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
                if (tvPanelShown()) tvFill(c.id);
            }
        });
        list.addView(back, lpTopW(MP, u(62), u(18)));
        tvScroll(card, list, 24);
        tvDialogShow(card, 760, first != null ? first : back);
    }

    private void tvSourceMenu(final TvChan c, final int i) {
        if (i < 0 || i >= c.srcs.size()) return;
        TvSrc s = c.srcs.get(i);
        LinearLayout card = tvCard(s.site, s.stream.isEmpty() ? "Само страница, без записан поток"
                : "Поток: " + shortName(s.stream)
                + (s.alts.isEmpty() ? "" : "  ·  още " + plural(s.alts.size(), "резервен", "резервни")));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        View first = null;
        if (!s.stream.isEmpty()) {
            for (int k = -1; k < s.alts.size(); k++) {
                final int kk = k;
                String u = k < 0 ? s.stream : s.alts.get(k)[0];
                LinearLayout row = tvChoice(null, (k < 0 ? "Основен: " : "Резервен " + (k + 1) + ": ")
                        + shortName(u), tvStreamActive(c, i, k) ? "● пуска се" : null,
                        first == null ? 1 : 0, new Runnable() {
                    @Override
                    public void run() {
                        tvStreamMenu(c, i, kk);
                    }
                });
                list.addView(row, lpTopW(MP, u(62), first == null ? 0 : u(10)));
                if (first == null) first = row;
            }
        }
        LinearLayout addStream=tvChoice(null,"Добави поток",null,0,()->{tvDialogClose();tvAddStreamDialog(c,i,()->tvSourceMenu(c,i));});
        list.addView(addStream,lpTopW(MP,u(62),first==null?0:u(10)));if(first==null)first=addStream;
        if (i > 0) {
            LinearLayout mk = tvChoice(null, "Направи основен", null, 1, new Runnable() {
                @Override
                public void run() {
                    TvSrc x = c.srcs.remove(i);
                    c.srcs.add(0, x);
                    tvSave();
                    tvSourcesDialog(c);
                }
            });
            list.addView(mk, lpTopW(MP, u(62), first == null ? 0 : u(10)));
            if (first == null) first = mk;
        }
        if (c.srcs.size() > 1) {
            LinearLayout del = tvChoice(null, "Изтрий източника", null, 2, new Runnable() {
                @Override
                public void run() {
                    c.srcs.remove(i);
                    tvSave();
                    tvSourcesDialog(c);
                }
            });
            if (first == null) first = del;
            list.addView(del, lpTopW(MP, u(62), first == del ? 0 : u(10)));
        }
        LinearLayout back = tvChoice(null, "Назад", null, 0, new Runnable() {
            @Override
            public void run() {
                tvSourcesDialog(c);
            }
        });
        if (first == null) first = back;
        list.addView(back, lpTopW(MP, u(62), first == back ? 0 : u(10)));
        tvScroll(card, list, 24);
        tvDialogShow(card, 760, first);
    }

    private boolean tvStreamActive(TvChan c, int i, int k) {
        return tvMode && tvPlaying && !tvSite && tvCur == c && tvSrcNowIdx() == i && tvStreamNowIdx() == k + 1;
    }

    // Подробности за един поток (задържане на OK): точният източник и действията за него.
    private void tvStreamMenu(final TvChan c,final int i,final int k){
        if(i<0 || i>=c.srcs.size())return;
        final TvSrc s=c.srcs.get(i);
        if(k>=s.alts.size()){tvSourceMenu(c,i);return;}
        final String url=k<0?s.stream:s.alts.get(k)[0];
        final boolean live=tvMode && tvCur==c;
        final Runnable back=()->{tvDialogClose();if(live)tvStreamPicker();else tvSourceMenu(c,i);};
        LinearLayout card=tvCard("Подробности за потока",c.name+"  ·  "+s.site);
        String low=nz(url).toLowerCase(Locale.ROOT);
        String format=low.contains(".m3u8")?"HLS (.m3u8)":low.contains(".mpd")?"DASH (.mpd)":low.contains(".mp4")?"Видео файл (.mp4)":"Неизвестен";
        int failures=k<0?Math.max(0,s.fails):Math.max(0,tvAltFails(s.alts.get(k)));
        String check=tvStreamActive(c,i,k)?"Възпроизвежда се":tvSessBad.contains(url)?"Прекъснал в това гледане":"Няма данни";
        String shown=nz(url);int q=shown.indexOf('?');if(q>0)shown=shown.substring(0,q)+"?…";
        String[][] fields={{"Поток",k<0?"Основен поток":"Резервен поток "+(k+1)},{"Адрес",shown},{"Хост",hostOf(url)},
                {"Формат",format},{"Неуспешни опити",String.valueOf(failures)},{"Текуща проверка",check}};
        for(int j=0;j<fields.length;j++){
            LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);
            line.addView(text(fields[j][0],20,TvTheme.MUTED,tfMedium,true),new LinearLayout.LayoutParams(u(230),WC));
            line.addView(text(fields[j][1],22,TvTheme.TEXT,tfMedium,true),new LinearLayout.LayoutParams(0,WC,1f));
            card.addView(line,lpTopW(MP,WC,u(j==0?26:14)));
        }
        LinearLayout actions=TvTheme.buttons(this);
        TextView play=tvTextButton("▶  Пусни",1,()->{tvDialogClose();tvTuneStream(c,i,k);});
        actions.addView(play,new LinearLayout.LayoutParams(u(200),u(58)));
        if(k>=0){
            TextView main=tvTextButton("↑  Направи основен",0,()->{
                String[] al=s.alts.get(k);
                s.alts.set(k,new String[]{s.stream,s.ref,s.org,s.ua,"0"});
                s.stream=al[0];s.ref=al[1];s.org=al[2];s.ua=al[3];s.fails=0;
                tvSave();back.run();
            });
            LinearLayout.LayoutParams ml=new LinearLayout.LayoutParams(WC,u(58));ml.leftMargin=u(14);actions.addView(main,ml);
        }
        TextView delete=tvTextButton("Изтрий",2,()->{
            if(k>=0){s.alts.remove(k);}
            else if(!s.alts.isEmpty()){String[] al=s.alts.remove(0);s.stream=al[0];s.ref=al[1];s.org=al[2];s.ua=al[3];}
            else{s.stream="";s.ref="";s.org="";s.ua="";}
            s.fails=0;tvSave();back.run();
        });
        LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(WC,u(58));dl.leftMargin=u(14);actions.addView(delete,dl);
        TextView backBtn=tvTextButton("Назад",0,back);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(WC,u(58));bl.leftMargin=u(14);actions.addView(backBtn,bl);
        card.addView(actions,lpTopW(MP,u(58),u(28)));
        tvDialogShow(card,1040,play);
    }

    // "Добави от сайт": избор на сайт, който да се отвори.
    private void tvAddFromSite() {
        LinearLayout card = tvCard("Добави и провери",
                "Или отвори сайт, пусни канал, задръж OK и в „Видео на страницата“ избери „Запази в Телевизия“.");
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        View first = tvManageRows(list);
        for (final String[] site : tvSites()) {
            LinearLayout r = tvChoice(null, site[0], hostOf(site[1]), first == null ? 1 : 0,
                    new Runnable() {
                        @Override
                        public void run() {
                            tvDialogClose();
                            tvOpenSite(site);
                        }
                    });
            list.addView(r, lpTopW(MP, u(62), first == null ? 0 : u(10)));
            if (first == null) first = r;
        }
        tvScroll(card, list, 24);
        tvDialogShow(card, 720, first);
    }

    // ---- пускане на канал, смяна на канали ----

    private boolean tvMode;                 // гледаме или търсим канал
    private TvChan tvCur;                   // текущият канал
    private int tvStepGen;                  // номер на стъпката: закъснели събития се пренебрегват
    private int tvTryGen;                   // номер на опита с плеъра
    private final ArrayList<int[]> tvPlan = new ArrayList<>(); // {източник, вид}
    private int tvStep = -1;                // коя стъпка от плана върви
    private int tvFirstSrc;                 // кой източник е избран първи
    private boolean tvPlaying;              // има картина
    private boolean tvTrying;               // плеърът се пробва в момента
    private String tvTryUrl;
    private volatile boolean tvCapturing;   // скритата страница търси поток
    private int tvCapSrc;
    private int tvPokeN;
    private int tvRestarts;                 // колко пъти поред връзката се е скъсала
    private int tvSwitches;                 // колко пъти сме сменяли източника заради скъсване
    private long tvPlayedAt;
    private int tvZapIdx = -1;              // канал, към който се превключва
    private final HashSet<String> tvBad = new HashSet<>();
    private Player.Listener tvLis;
    // Запис на събитията на плеъра за дневника (StreamTrace) и скок към живия край при заседване.
    private StreamTrace trace;
    private ExoPlayer traceOn;          // плеърът, към който е закачен записът
    private int tvBufGen;               // номер на текущото буфериране
    private int tvSeekGen;              // за кое буфериране е насрочен скокът
    private boolean tvSeekTried;        // скокът е правен в този опит (най-много веднъж)
    private final TvPatience tvPatience = new TvPatience(); // колко още се чака същият поток
    private int tvRetryGen;             // за кой опит с плеъра е насрочено повторното пускане
    private String tvRetryWhy = "";     // защо се чака (за дневника)
    private long tvSeekAt;              // кога е направен скокът (0 = няма скок, който чака резултат)
    private long tvSeekPos;             // позицията, от която се мери дали картината върви след скока

    // Едно гледане = от избора на канала до следващия избор от потребителя. В него потоците, които
    // не тръгнаха или заседнаха, не се пробват пак, а търсенето в един сайт е най-много два пъти.
    private final HashSet<String> tvSessBad = new HashSet<>();
    private final HashMap<Integer, Integer> tvCapMap = new HashMap<>();
    private static final int TV_CAP_MAX = 2;               // търсения по страницата на сайт за едно гледане
    private static final int TV_MAX_RESTARTS = 8;          // най-много рестарти за едно гледане
    private final HashMap<Integer, Integer> tvPageMap = new HashMap<>();  // отваряния на плеъра на сайта за едно гледане
    private final HashMap<String, Integer> tvCuts = new HashMap<>();      // спирания по страница за едно гледане
    private final HashSet<String> tvSessOwn = new HashSet<>();            // страници, които в това гледане вървят в своя плеър
    private final TvTrouble tvTrouble = new TvTrouble();                  // защо сайтовете не тръгват
    private volatile TvSitePlayer tvSitePlayer;            // помощникът в страницата на канала
    private boolean tvPageOnly;                            // стъпката чака само плеъра на сайта
    private volatile boolean tvRawPage;                    // страницата е без филтъра за реклами, както на компютъра
    private long tvPageAt;                                 // кога е отворена
    private boolean tvPointer;                             // курсор върху плеъра на сайта
    private boolean tvSite;                                // картината е в плеъра на сайта
    private boolean tvSitePaused;
    private long tvSiteOkAt, tvPagePlaysAt;                // кога за последно е вървяла картината и откога върви
    private int tvSiteReloads;                             // презареждания едно след друго
    private long tvSiteReloadAt;
    private int tvLastCode;                                // с какъв код е отказан последният поток
    private boolean tvFailed;                              // нищо не тръгна: екранът казва защо и чака избор
    private static final long TV_STABLE_MS = 45000;        // толкова добра картина = потокът е здрав
    private static final long TV_SAVED_START_MS = 8000;    // колко се чака запазен поток да тръгне
    private static final long TV_STALL_MS = 15000;         // след толкова заседнала картина потокът се пуска наново
    private static final long TV_SEEK_MS = 5000;           // колко заседнала картина, преди да се опита скок към живия край
    private static final int TV_HTTP_TIMEOUT_MS = 8000;    // връзка/четене: по-малко от TV_STALL_MS, за да има време за повторен опит
    private static final long TV_FAIL_MEMORY = 6 * 3600 * 1000L; // толкова време сайтът с неуспех се пробва последен
    private String tvStableUrl = "";
    private int tvStableSi = -1;

    private int tvCapUsed(int si) {
        Integer v = tvCapMap.get(si);
        return v == null ? 0 : v;
    }

    private int tvPageUsed(int si) {
        Integer v = tvPageMap.get(si);
        return v == null ? 0 : v;
    }

    // Да върви ли каналът в плеъра на този сайт: избрано от потребителя или научено от прекъсванията.
    private boolean tvOwn(TvSrc s) {
        if (s.own != 0) return s.own == 1;
        String host = hostOf(s.page);
        return tvSessOwn.contains(s.page) || prefs.getInt("tvown:" + host, 0) >= 2
                && System.currentTimeMillis() - prefs.getLong("tvownat:" + host, 0) < TV_OWN_MS;
    }

    // Пуска канала направо в плеъра на сайта.
    private void tvTunePage(TvChan c, int src) { tvTuneStream(c, src, TV_OWN); }

    // Сменя плеъра: от нашия към този на сайта и обратно.
    private void tvOtherPlayer() {
        TvChan c = tvCur;
        int i = tvSrcNowIdx();
        if (c == null || i < 0 || i >= c.srcs.size()) return;
        TvSrc s = c.srcs.get(i);
        boolean opening = tvStep >= 0 && tvStep < tvPlan.size() && tvPlan.get(tvStep)[1] == TV_PAGE;
        if (!tvSite && !opening) {
            if (tvCapturable(s)) tvTunePage(c, i);
            else tvShowBanner(2500, "Няма друг поток на този сайт · → за друг сайт");
            return;
        }
        int k = s.stream.isEmpty() || tvBrokenStream(s.stream, s.fails) ? 0 : -1;
        while (k >= 0 && k < s.alts.size() && tvBrokenStream(s.alts.get(k)[0], tvAltFails(s.alts.get(k)))) k++;
        tvTuneStream(c, i, k < s.alts.size() && !s.stream.isEmpty() ? k : TV_HUNT);
    }

    private boolean tvIsBad(String u) {
        // Новата страница може да поднови бисквитките и заглавията за същия адрес.
        // Тук се пропускат само неуспешните опити от текущото зареждане.
        return tvBad.contains(u);
    }

    // Източник без пресен неуспех: нито заседнал поток скоро, нито провал на проверката.
    private static boolean tvSrcSound(TvSrc s) {
        if (s.bad > 0) return false;
        return s.fails == 0 || System.currentTimeMillis() - s.failAt > TV_FAIL_MEMORY;
    }

    // Скритата страница се "бутва" да пусне видеото: пуска <video> без звук и натиска големия бутон
    // за пускане, но само ако е върху самия плеър (не бутоните на другите канали в страницата).
    private static final String TV_PLAY_JS =
            "(function(){function go(d,n){try{"
                    + "var vs=d.querySelectorAll('video');"
                    + "for(var i=0;i<vs.length;i++){var v=vs[i];try{v.muted=true;var p=v.play();"
                    + "if(p&&p.catch){p.catch(function(){});}}catch(e){}}"
                    + "var R=null,ba=0,pl=d.querySelectorAll('video,iframe');"
                    + "for(var k=0;k<pl.length;k++){var q=pl[k].getBoundingClientRect(),"
                    + "a=q.width*q.height;if(a>ba){ba=a;R=q;}}"
                    + "if(R){var bs=d.querySelectorAll('.vjs-big-play-button,.jw-icon-display,"
                    + ".jw-display-icon-container,.plyr__control--overlaid,.ytp-large-play-button,"
                    + "[aria-label=\"Play\"],[title=\"Play\"]'),c=0;"
                    + "for(var j=0;j<bs.length&&c<2;j++){var r=bs[j].getBoundingClientRect(),"
                    + "x=(r.left+r.right)/2,y=(r.top+r.bottom)/2;"
                    + "if(r.width>4&&r.height>4&&x>=R.left&&x<=R.right&&y>=R.top&&y<=R.bottom)"
                    + "{bs[j].click();c++;}}}"
                    + "if(n<3){var fr=d.querySelectorAll('iframe');"
                    + "for(var m=0;m<fr.length;m++){try{if(fr[m].contentDocument)"
                    + "go(fr[m].contentDocument,n+1);}catch(e){}}}"
                    + "}catch(e){}}go(document,0);})()";

    private int tvSrcNowIdx() {
        if (tvStep >= 0 && tvStep < tvPlan.size()) return tvPlan.get(tvStep)[0];
        return tvFirstSrc;
    }

    private String tvLine() {
        TvChan c = tvCur;
        if (c == null || c.srcs.isEmpty()) return "";
        int i = tvSrcNowIdx();
        if (i < 0 || i >= c.srcs.size()) i = 0;
        String r = c.srcs.get(i).site + "  ·  сайт " + (i + 1) + " от " + c.srcs.size();
        int m = tvStreamCount();
        if (tvSite) r += "  ·  плеърът на сайта";
        else if (m > 1) r += "  ·  поток " + (tvStreamNowIdx() + 1) + " от " + m;
        return r;
    }

    // Слоевете (курсор, родният слой и др.) се правят само веднъж. Нужни са и без страница.
    private void ensureLayers() {
        if (cursor != null) return;
        cursor = new CursorView(this);
        root.addView(cursor, new FrameLayout.LayoutParams(CURSOR_SIZE, CURSOR_SIZE));
        buildLoadingUi();
        buildLogPanel();
        buildNativeLayer();
        buildStatsView();
    }

    private static int tvAltFails(String[] al) {
        try {
            return Integer.parseInt(al[4]);
        } catch (Exception e) {
            return 0;
        }
    }

    private int[] tvForce;
    private boolean tvPinned;   // {източник, -1 = основен поток | номер на резервния}

    // Пуска точно определен поток на източника (k = -1 основен, 0.. резервните).
    private void tvTuneStream(TvChan c, int src, int k) {
        tvForce = new int[]{src, k};
        tvTuneUser(c, src);
    }

    // Потоците на текущия източник: основният и резервните.
    // Кой поток на източника е в ход: 0 = основният, 1.. = резервните.
    private int tvStreamNowIdx() {
        if (tvCur == null) return 0;
        int i = tvSrcNowIdx();
        if (i < 0 || i >= tvCur.srcs.size()) return 0;
        TvSrc s = tvCur.srcs.get(i);
        String now = nz(tvTryUrl);
        for (int k = 0; k < s.alts.size(); k++) {
            if (s.alts.get(k)[0].equals(now)) return k + 1;
        }
        return 0;
    }

    private int tvStreamCount() {
        if (tvCur == null) return 0;
        int i = tvSrcNowIdx();
        if (i < 0 || i >= tvCur.srcs.size()) return 0;
        TvSrc s = tvCur.srcs.get(i);
        return s.stream.isEmpty() ? 0 : 1 + s.alts.size();
    }

    // ◀: следващият работещ поток на същия сайт. Ако друг работещ няма, каналът минава в плеъра на
    // самия сайт, а оттам обратно в нашия.
    private void tvSwitchStream(int dir) {
        TvChan c = tvCur;
        if (c == null) return;
        int m = tvStreamCount();
        int i = tvSrcNowIdx();
        if (!tvSite && m >= 2 && i >= 0 && i < c.srcs.size()) {
            TvSrc s = c.srcs.get(i);
            int idx = tvStreamNowIdx();
            for (int step = 1; step < m; step++) {
                int next = ((idx + dir * step) % m + m) % m;
                String url = next == 0 ? s.stream : s.alts.get(next - 1)[0];
                int fails = next == 0 ? s.fails : tvAltFails(s.alts.get(next - 1));
                if (tvBrokenStream(url, fails)) continue;
                tvShowBanner(2500, "Поток " + (next + 1) + " от " + m);
                tvTuneStream(c, i, next - 1);
                return;
            }
        }
        tvOtherPlayer();
    }

    // Избор на канал от потребителя (клик, смяна на източник): започва отначало.
    private void tvTuneUser(TvChan c, int firstSrc) {
        tvCancelNumberEntry();
        tvStartAt = SystemClock.uptimeMillis();
        tvRestarts = 0;
        tvSwitches = 0;
        tvSessBad.clear();
        tvCapMap.clear();
        tvPageMap.clear();
        tvCuts.clear();
        tvSessOwn.clear();
        tvTrouble.reset();
        if (tvMoreChan != null && tvMoreChan != c) tvMoreChan = null;
        tvTune(c, firstSrc);
    }

    // Пуска канала. firstSrc е източникът, с който да започне (-1 = основният).
    private void tvTune(TvChan c, int firstSrc) {
        closeCover();
        if (c == null || c.srcs.isEmpty() || isFinishing()) return;
        cacheCheckOnZap();
        ensureLayers();
        tvBuildOsd();
        if (!tvMode && player != null) closeNative(false); // чужд плеър (не е на телевизията)
        ui.removeCallbacks(tvZapGo);
        tvZapIdx = -1;
        tvStopAttempt(false);
        tvStepGen++;
        if(!tvMode && web!=null)destroyWeb();
        tvMode = true;
        tvCur = c;
        tvPlaying = false;
        int n = c.srcs.size();
        int first = firstSrc >= 0 && firstSrc < n ? firstSrc : 0;
        if (firstSrc < 0 && !tvSrcSound(c.srcs.get(first))) {
            // Основният сайт скоро е имал неуспех: започва се със сайт без пресен неуспех, ако има такъв.
            for (int i = 0; i < n; i++) {
                if (tvSrcSound(c.srcs.get(i))) {
                    first = i;
                    break;
                }
            }
        }
        tvFirstSrc = first;
        // План: за всеки източник първо запазените потоци, после търсене през страницата му.
        // Потоците, които в това гледане вече не тръгнаха или заседнаха, се прескачат.
        tvPlan.clear();
        ArrayList<Integer> order = new ArrayList<>();
        order.add(tvFirstSrc);
        // Сайтовете с пресен неуспех се пробват последни.
        for (int i = 0; i < n; i++) {
            if (i != tvFirstSrc && tvSrcSound(c.srcs.get(i))) order.add(i);
        }
        for (int i = 0; i < n; i++) {
            if (i != tvFirstSrc && !tvSrcSound(c.srcs.get(i))) order.add(i);
        }
        for (int i : order) {
            TvSrc s = c.srcs.get(i);
            boolean cap = tvCapturable(s);
            boolean capOk = cap && tvCapUsed(i) < TV_CAP_MAX;
            // Сайт, чиито адреси изтичат: каналът остава в неговия плеър, както в браузъра на компютъра.
            if (cap && tvOwn(s) && tvPageUsed(i) < TV_CAP_MAX) tvPlan.add(new int[]{i, TV_PAGE});
            // Поток, който няколко пъти поред не е тръгнал, вероятно е изтекъл: веднага към търсене.
            if (!s.stream.isEmpty() && !tvSessBad.contains(s.stream) && (s.fails < 3 || !cap)) {
                tvPlan.add(new int[]{i, TV_DIRECT, -1});
            }
            // Резервните потоци на същата страница се пробват, преди да се търси или смени сайтът.
            if (!s.stream.isEmpty()) {
                for (int k = 0; k < s.alts.size(); k++) {
                    if (!tvSessBad.contains(s.alts.get(k)[0])) tvPlan.add(new int[]{i, TV_DIRECT, k});
                }
            }
            if (capOk) tvPlan.add(new int[]{i, TV_CAPTURE});
        }
        // Последна възможност преди отказ: страницата без филтъра за реклами, точно както на компютъра.
        int raw = 0;
        for (int i : order) {
            if (raw >= 2 || !tvCapturable(c.srcs.get(i)) || c.srcs.get(i).own == 2 || tvPageUsed(i) >= TV_CAP_MAX) continue;
            tvPlan.add(new int[]{i, TV_PAGE, 1});
            raw++;
        }
        if (tvForce != null && tvForce[0] >= 0 && tvForce[0] < n) {
            // Избран поток (от менюто или със ▲▼): пробва се пръв, дори да е бил отбелязан за счупен.
            TvSrc fs = c.srcs.get(tvForce[0]);
            if (tvForce[1] == TV_OWN || tvForce[1] == TV_HUNT) {
                tvPlan.add(0, new int[]{tvForce[0], tvForce[1] == TV_OWN ? TV_PAGE : TV_CAPTURE});
            } else if (!fs.stream.isEmpty() && tvForce[1] < fs.alts.size()) {
                tvPlan.add(0, new int[]{tvForce[0], TV_DIRECT, tvForce[1]});
            }
        }
        // Потокът е избран от потребителя: редът на потоците не се променя.
        tvPinned = tvForce != null;
        tvForce = null;
        tvStep = -1;
        // Докато се гледа, екранът със списъка не държи памет (изгледи и лога).
        tvPanelRelease();
        coverBelow(View.INVISIBLE);
        MovieArtwork.get(this).clear();
        if (movieStore != null) movieStore.pause();
        tvEpgStop();
        tvEpgLoadSoon(); // програмата се зарежда чак когато картината вече върви
        menuHolder.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        nativeLayer.setVisibility(View.VISIBLE);
        tvHideListNow();
        tvHideBannerNow();
        tvWaitShow(c);
        updateState();
        logEvent("ТВ: пускам " + c.name, true);
        tvNextStep();
    }

    // Спира текущия опит: плеърът (или се освобождава) и скритата страница.
    private void tvStopAttempt(boolean release) {
        ui.removeCallbacks(tvStepTimeout);
        ui.removeCallbacks(tvTryTimeout);
        ui.removeCallbacks(tvCheckRun);
        ui.removeCallbacks(tvPokeRun);
        ui.removeCallbacks(tvPokeFallback);
        ui.removeCallbacks(tvStallRun);
        ui.removeCallbacks(tvSeekRun);
        ui.removeCallbacks(tvSeekCheckRun);
        ui.removeCallbacks(tvRetryRun);
        tvSeekAt = 0;
        ui.removeCallbacks(tvStableRun);
        // Търсенето на още потоци (ако върви) се прекратява; закъснелият му резултат се пренебрегва.
        tvSearchGen++;
        tvSearching = false;
        tvSearchChecking = false;
        tvSearchTune = false;
        tvSearchWeb = null;
        tvSearchPanelHide();
        if(tvSearchTask!=null){tvSearchTask.cancel(true);tvSearchTask=null;}
        TV_SEARCH_NET.purge();
        ui.removeCallbacks(tvSearchEndRun);
        ui.removeCallbacks(tvSearchProbeTimeout);
        ui.removeCallbacks(tvMoreStartRun);
        tvTryGen++;
        tvTrying = false;
        if (player != null) {
            if (tvLis != null) player.removeListener(tvLis);
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            if (release) {
                try {
                    player.release();
                } catch (Exception ignored) {
                }
                player = null;
                traceOn = null;
            }
        }
        tvLis = null;
        ui.removeCallbacks(tvPageTick);
        ui.removeCallbacks(tvSiteRun);
        ui.removeCallbacks(tvSiteUncover);
        if (tvCapturing || tvSite) {
            tvNoteSite();
            tvCapturing = false;
            tvSiteHide();
            tvDropWeb();
            tvRawPage = false;
        }
    }

    // Затваря скритата страница (и цял екран, ако тя е поискала такъв).
    private void tvDropWeb() {
        if (customView != null && chromeClient != null) chromeClient.onHideCustomView();
        if (tvSitePlayer != null) tvSitePlayer.close();
        tvSitePlayer = null;
        destroyWeb();
    }

    // ---- каналът в плеъра на сайта ----

    private void tvStartPage(TvSrc s, int si, boolean raw) {
        tvPageMap.put(si, tvPageUsed(si) + 1);
        tvCapturing = true;
        tvPageOnly = true;
        tvRawPage = raw || tvRawKnown(s);
        tvTrouble.site(s.site).raw |= tvRawPage;
        tvReloaded = false;
        tvCapSrc = si;
        tvBad.clear();
        tvTrying = false;
        tvOpenHidden(s, false);
        tvArmStep(30000);
    }

    // Плеърът на този сайт вече е тръгвал само с рекламите си. След две седмици пак се пробва с филтъра.
    private boolean tvRawKnown(TvSrc s) {
        return rawHost(hostOf(s.page)) || System.currentTimeMillis() < prefs.getLong("tvraw:" + hostOf(s.page), 0);
    }

    // Плеърът на сайта чака рекламите си: страницата се отваря без филтъра, както в браузъра на компютъра.
    private void tvOpenRaw() {
        TvSrc s = tvCur.srcs.get(tvCapSrc);
        tvTrouble.site(s.site).raw = true;
        logEvent("ТВ: плеърът на сайта не тръгва с филтъра за реклами, отварям страницата без него");
        tvWaitText("Отварям страницата без филтъра за реклами…");
        tvRawPage = true;
        tvReloaded = true;
        tvPokeN = 0;
        tvOpenHidden(s, false);
        tvArmStep(30000);
    }

    // Вместо плеър сайтът показва надпис, че канала го няма: веднага към следващия сайт, а този днес се пробва последен.
    private void tvSiteGone() {
        TvSrc s = tvCur.srcs.get(tvCapSrc);
        tvTrouble.site(s.site).said = tvSitePlayer.said();
        logEvent("ТВ: " + s.site + " пише „" + tvSitePlayer.said() + "“");
        long now = System.currentTimeMillis();
        if (s.bad == 0 || now - s.chk > TV_CHK_GAP) {
            s.bad++;
            s.chk = now;
            tvSave();
        }
        tvNextStep();
    }

    private boolean tvSitePlays() {
        return tvSitePlayer != null && tvSitePlayer.playing(SystemClock.uptimeMillis());
    }

    // Може ли страницата, която се търси в момента, да излезе отпред.
    private boolean tvSiteReady() {
        return tvCapturing && !tvSearching && tvSitePlays() && tvCur != null && tvCapSrc >= 0 && tvCapSrc < tvCur.srcs.size()
                && (tvPageOnly || tvCur.srcs.get(tvCapSrc).own != 2);
    }

    // Докато се чака: ако плеърът на сайта вече показва картина, а нашият не може, излиза той.
    private final Runnable tvPageTick = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || !tvCapturing || tvSearching || tvPlaying || tvSitePlayer == null) return;
            tvSitePlayer.refresh();
            long now = SystemClock.uptimeMillis();
            if (!tvSiteReady()) tvPagePlaysAt = 0;
            else if (tvPagePlaysAt == 0) tvPagePlaysAt = now;
            boolean oursFailed = tvPageOnly || !tvBad.isEmpty() && !tvTrying;
            if (tvPagePlaysAt != 0 && (oursFailed || tvSitePlayer.channel(now) && now - tvPagePlaysAt >= (tvTrying ? 9000 : 5000))) {
                tvSiteShow();
                return;
            }
            if (!tvTrying && tvSitePlayer.gone(now)) {
                tvSiteGone();
                return;
            }
            if (tvPageOnly && !tvRawPage && !tvSitePlayer.loading(now) && (tvSitePlayer.wantsAdverts() || now - tvPageAt >= 15000)) {
                tvOpenRaw();
                return;
            }
            if (!tvTrying && tvSitePlayer.hopeless(now)) {
                logEvent("ТВ: сайтът отказва потока (код " + tvSitePlayer.code() + ")");
                tvNextStep();
                return;
            }
            ui.postDelayed(this, 1000);
        }
    };

    // Страницата излиза отпред на цял екран и остава отворена, докато гледаш: потокът си го подновява тя.
    private void tvSiteShow() {
        if (!tvMode || tvSite || web == null || tvSitePlayer == null) return;
        ui.removeCallbacks(tvStepTimeout);
        ui.removeCallbacks(tvTryTimeout);
        ui.removeCallbacks(tvCheckRun);
        ui.removeCallbacks(tvPokeRun);
        ui.removeCallbacks(tvPokeFallback);
        ui.removeCallbacks(tvPageTick);
        tvTryGen++;
        tvTrying = false;
        tvTryUrl = "";
        tvReleasePlayer(); // декодерът на устройството трябва на страницата
        tvCapturing = false;
        tvSite = true;
        tvPlaying = true;
        tvSitePaused = false;
        tvSiteReloads = 0;
        tvSiteReloadAt = 0;
        tvMoreChan = null;
        WebSettings settings = web.getSettings();
        settings.setBlockNetworkImage(false);
        settings.setLoadsImagesAutomatically(true);
        nativeSurface.setVisibility(View.GONE);
        nativeLayer.setBackgroundColor(Color.TRANSPARENT);
        tvSitePlayer.show();
        TvSrc s = tvCur.srcs.get(tvCapSrc);
        s.ok = tvCur.last = System.currentTimeMillis();
        s.bad = 0;
        tvSave();
        prefs.edit().putString("tvlast", tvCur.id).apply();
        tvPlayedAt = tvSiteOkAt = SystemClock.uptimeMillis();
        if (tvRawPage && !tvRawKnown(s)) prefs.edit().putLong("tvraw:" + hostOf(s.page), System.currentTimeMillis() + TV_OWN_MS).apply();
        logEvent("ТВ: " + tvCur.name + " върви в плеъра на " + s.site + (tvRawPage ? " (без филтъра за реклами)" : ""), true);
        journal("N", 0, "каналът върви в плеъра на сайта", false);
        if (tvStartAt != 0) {
            long took = SystemClock.uptimeMillis() - tvStartAt;
            tvStartAt = 0;
            if (took >= 5000) journal("T", took, "до първата картина", false);
        }
        ui.postDelayed(tvSiteUncover, 700); // докато плеърът се разпъне
        updateState();
        ui.postDelayed(tvSiteRun, 3000);
    }

    private final Runnable tvSiteUncover = new Runnable() {
        @Override
        public void run() {
            if (!tvSite) return;
            tvWaitHide();
            tvShowBanner(5000, "Каналът върви в плеъра на сайта" + (tvRawPage ? " и с неговите реклами" : ""));
        }
    };

    // Курсор върху плеъра на сайта: за бутон „Затвори“, звук или качество, които са само в страницата.
    private void tvPointer(boolean on) {
        if (tvPointer == on || on && (!tvSite || web == null)) return;
        tvPointer = on;
        tvHideBannerNow();
        nativeLayer.setVisibility(on ? View.GONE : View.VISIBLE);
        cursorTemp = on; // дори курсорът да е изключен за този сайт
        if (on) {
            cx = root.getWidth() / 2f;
            cy = root.getHeight() / 2f;
            updateCursor();
            pokeCursor();
            Toast.makeText(this, "Стрелките движат курсора, OK натиска.\nНазад – край на курсора.", Toast.LENGTH_LONG).show();
        } else tvFocusVideo();
        updateState();
    }

    private void tvSiteHide() {
        if (!tvSite) return;
        tvPointer(false);
        tvSite = false;
        nativeSurface.setVisibility(View.VISIBLE);
        nativeLayer.setBackgroundColor(Color.BLACK);
    }

    // Плеърът на сайта сам се оправя след прекъсване. Намесата е рядка: до две презареждания, после друг сайт.
    private final Runnable tvSiteRun = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || !tvSite || tvSitePlayer == null || web == null) return;
            tvSitePlayer.refresh();
            long now = SystemClock.uptimeMillis();
            long still = now - tvSiteOkAt;
            boolean reloaded = tvSiteReloadAt > tvSiteOkAt; // след последната картина страницата вече е отворена наново
            if (tvSitePaused || tvSitePlays()) {
                if (still >= 6000 && !tvSitePaused) {
                    journal("B", still, reloaded ? "плеърът на сайта тръгна след презареждане" : "плеърът на сайта продължи сам", true);
                    if (tvWait.getVisibility() == View.VISIBLE) ui.postDelayed(tvSiteUncover, 700);
                    else tvShowBanner(1800, null);
                }
                if (now - tvSiteReloadAt > 120000) tvSiteReloads = 0;
                tvSiteOkAt = now;
            } else if (reloaded ? now - tvSiteReloadAt >= 40000 || tvSitePlayer.gone(now) : still >= 30000 && tvSiteReloads >= 2) {
                tvDropped("плеърът на сайта спря");
                return;
            } else if (!reloaded && still >= 30000) {
                tvSiteReloads++;
                tvSiteReloadAt = now;
                logEvent("ТВ: плеърът на сайта спря, презареждам страницата");
                tvHideBannerNow();
                tvWaitShow(tvCur);
                tvWaitText("Сайтът спря. Отварям го отново…");
                web.reload();
            } else if (!reloaded && still >= 6000) {
                if (tvSitePlayer.paused()) tvSitePlayer.pause(false); // спрян от страницата, не от дистанционното
                tvShowBanner(0, "Сайтът зарежда…");
            }
            ui.postDelayed(this, 3000);
        }
    };

    // Какво се случи в страницата: за обяснението, ако каналът не тръгне.
    private void tvNoteSite() {
        TvSitePlayer page = tvSitePlayer;
        if (page == null || tvCur == null || tvCapSrc < 0 || tvCapSrc >= tvCur.srcs.size()) return;
        TvTrouble.Site site = tvTrouble.site(tvCur.srcs.get(tvCapSrc).site);
        site.lists += page.lists();
        site.parts += page.parts();
        if (page.code() > 0) site.streamCode = page.code();
        if (site.net.isEmpty()) site.net = page.net();
    }

    private TvTrouble.Site tvSiteNow() {
        int i = tvSrcNowIdx();
        return tvCur == null || i < 0 || i >= tvCur.srcs.size() ? null : tvTrouble.site(tvCur.srcs.get(i).site);
    }

    // Сайт, който спира вече тръгнал поток, сменя адресите му. Отворената страница ги подновява сама.
    private void tvLearnCut(TvSrc s, long ran) {
        if (!tvCapturable(s) || s.own == 2) return;
        Integer before = tvCuts.get(s.page);
        int cuts = before == null ? 1 : before + 1;
        tvCuts.put(s.page, cuts);
        boolean expired = ran >= 20000 && (TvPatience.of(tvLastCode) == TvPatience.Trouble.REFUSED || tvLastCode == 404);
        if (!expired && cuts < 2) return;
        tvSessOwn.add(s.page);
        if (!expired) return;
        String key = "tvown:" + hostOf(s.page);
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).putLong("tvownat:" + hostOf(s.page), System.currentTimeMillis()).apply();
        logEvent("ТВ: адресът на потока изтече (код " + tvLastCode + "), минавам на плеъра на " + s.site);
    }

    private void tvReleasePlayer() {
        if (player == null) return;
        if (tvLis != null) player.removeListener(tvLis);
        tvLis = null;
        try {
            player.release();
        } catch (Exception ignored) {
            // вече е освободен
        }
        player = null;
        traceOn = null;
    }

    // Картината се побира в екрана със запазени пропорции (4:3 каналите не се разтягат).
    private void tvFitVideo(VideoSize vs) {
        if (nativeSurface == null || nativeLayer == null || vs == null) return;
        if (vs.width <= 0 || vs.height <= 0) return;
        int lw = nativeLayer.getWidth();
        int lh = nativeLayer.getHeight();
        if (lw <= 0 || lh <= 0) return;
        float ratio = vs.width * Math.max(vs.pixelWidthHeightRatio, 0.1f) / vs.height;
        int w = lw;
        int h = lh;
        if (lw / (float) lh > ratio) w = Math.round(lh * ratio);
        else h = Math.round(lw / ratio);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w, h, Gravity.CENTER);
        nativeSurface.setLayoutParams(p);
    }

    private void tvFullVideo() {
        if (nativeSurface == null) return;
        nativeSurface.setLayoutParams(new FrameLayout.LayoutParams(MP, MP));
    }

    private void tvNextStep() {
        tvStopAttempt(false);
        tvStepGen++;
        tvStep++;
        tvPokeN = 0;
        if (tvCur == null || tvStep >= tvPlan.size()) {
            // Нищо не тръгна: източниците се отбелязват (най-много веднъж на 6 часа), за да излезе в „Без работещ поток“.
            if (tvCur != null && !tvCur.srcs.isEmpty()) {
                long nowF = System.currentTimeMillis();
                boolean mark = false;
                for (TvSrc x : tvCur.srcs) {
                    if (x.chk == 0 || nowF - x.chk > TV_CHK_GAP) {
                        x.bad++;
                        x.chk = nowF;
                        mark = true;
                    }
                }
                if (mark) tvSave();
            }
            tvFail();
            return;
        }
        int[] st = tvPlan.get(tvStep);
        TvSrc s = tvCur.srcs.get(st[0]);
        tvRefreshWait();
        if (st[1] == TV_DIRECT) {
            int alt = st.length > 2 ? st[2] : -1;
            if (alt >= 0 && alt < s.alts.size()) {
                String[] al = s.alts.get(alt);
                TvSrc t = new TvSrc();
                t.stream = al[0];
                t.ref = al[1];
                t.org = al[2];
                t.ua = al[3];
                tvWaitText("Пробвам резервен поток от " + s.site + "…");
                tvTryUrl(t.stream, tvHeadersOf(t), tvUaOf(t), st[0], false);
            } else {
                tvWaitText("Пускам запазения поток от " + s.site + "…");
                tvTryUrl(s.stream, tvHeadersOf(s), tvUaOf(s), st[0], false);
            }
        } else if (st[1] == TV_PAGE) {
            TvTrouble.Site known = tvTrouble.find(s.site);
            if (st.length > 2 && known != null && (known.closed() || known.raw)) {
                tvNextStep();
                return;
            }
            tvWaitText("Отварям плеъра на " + s.site + "…");
            tvStartPage(s, st[0], st.length > 2);
        } else {
            tvWaitText(s.stream.isEmpty() ? "Търся канала в " + s.site + "…"
                    : "Запазеният поток не тръгна. Търся нов в " + s.site + "…");
            tvStartCapture(s, st[0]);
        }
    }

    // Заглавията на заявката към потока. Бисквитките не са тук: за всяка заявка (плейлист и части)
    // се вземат наново от бисквитките на страницата и се обновяват от отговорите (TvCookies).
    private HashMap<String, String> tvHeadersOf(TvSrc s) {
        HashMap<String, String> p = new HashMap<>();
        if (!s.ref.isEmpty()) p.put("Referer", s.ref);
        if (!s.org.isEmpty()) p.put("Origin", s.org);
        tvCommonHeaders(p, s.stream);
        return p;
    }

    // По-пълни заглавия, като в истинския браузър: приемани типове, език и откъде идва заявката.
    private static void tvCommonHeaders(HashMap<String, String> p, String url) {
        if (!p.containsKey("Accept")) p.put("Accept", "*/*");
        if (!p.containsKey("Accept-Language")) {
            p.put("Accept-Language", "bg-BG,bg;q=0.9,en-US;q=0.8,en;q=0.7");
        }
        String org = p.get("Origin");
        if (org == null || org.isEmpty() || url == null || !url.startsWith("http")) return;
        String oh = nz(Uri.parse(org).getHost()).toLowerCase(Locale.ROOT);
        String uh = nz(Uri.parse(url).getHost()).toLowerCase(Locale.ROOT);
        if (oh.isEmpty() || uh.isEmpty()) return;
        String rel = "cross-site";
        if (oh.equals(uh)) rel = "same-origin";
        else if (siteBase(oh).equals(siteBase(uh))) rel = "same-site";
        p.put("Sec-Fetch-Site", rel);
        p.put("Sec-Fetch-Mode", "cors");
        p.put("Sec-Fetch-Dest", "empty");
    }

    // Родният плеър ползва същите бисквитки като скритата страница и ги обновява от отговорите:
    // някои сайтове сменят бисквитката при всеки плейлист и режат връзката, ако не я върнеш.
    private static class TvCookies extends java.net.CookieHandler {
        @Override
        public java.util.Map<String, java.util.List<String>> get(java.net.URI uri,
                java.util.Map<String, java.util.List<String>> requestHeaders) {
            java.util.Map<String, java.util.List<String>> m = new HashMap<>();
            try {
                String ck = CookieManager.getInstance().getCookie(uri.toString());
                if (ck != null && !ck.isEmpty()) m.put("Cookie", java.util.Collections.singletonList(ck));
            } catch (Exception ignored) {
                // без бисквитки
            }
            return m;
        }

        @Override
        public void put(java.net.URI uri, java.util.Map<String, java.util.List<String>> responseHeaders) {
            if (responseHeaders == null) return;
            try {
                CookieManager cm = CookieManager.getInstance();
                for (java.util.Map.Entry<String, java.util.List<String>> en : responseHeaders.entrySet()) {
                    String k = en.getKey();
                    if (k == null || !(k.equalsIgnoreCase("Set-Cookie")
                            || k.equalsIgnoreCase("Set-Cookie2"))) {
                        continue;
                    }
                    for (String v : en.getValue()) cm.setCookie(uri.toString(), v);
                }
            } catch (Exception ignored) {
                // бисквитката не се записва
            }
        }
    }

    private static boolean tvCookiesOn;

    private static void tvCookiesInstall() {
        if (tvCookiesOn) return;
        tvCookiesOn = true;
        try {
            java.net.CookieHandler.setDefault(new TvCookies());
        } catch (Exception ignored) {
            // остават заглавията от записа
        }
    }

    private String tvUaOf(TvSrc s) {
        if (!s.ua.isEmpty()) return s.ua;
        try {
            return WebSettings.getDefaultUserAgent(this);
        } catch (Exception e) {
            return MOBILE_UA;
        }
    }

    // Пуска адрес в родния плеър. Ако тръгне (има картина), опитът е успешен.
    private void tvTryUrl(final String url, HashMap<String, String> props, String ua,
                          final int si, final boolean viaCapture) {
        if (player != null && tvLis != null) player.removeListener(tvLis);
        tvLis = null;
        ui.removeCallbacks(tvTryTimeout);
        final int my = ++tvTryGen;
        tvBufAt = 0;
        tvSeekTried = false;
        tvPatience.reset();
        tvRetryWhy = "";
        tvLastCode = 0;
        tvSeekAt = 0;
        ui.removeCallbacks(tvRetryRun);
        ui.removeCallbacks(tvSeekRun);
        ui.removeCallbacks(tvSeekCheckRun);
        tvTrying = true;
        tvTryUrl = url;
        final HashMap<String, String> fprops = props;
        final String fua = ua;
        try {
            tvCookiesInstall();
            DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(TV_HTTP_TIMEOUT_MS)
                    .setReadTimeoutMs(TV_HTTP_TIMEOUT_MS)
                    .setUserAgent(ua);
            http.setDefaultRequestProperties(props);
            if (player == null) {
                // По-малък буфер: по-малко памет, а за телевизия няколко секунди стигат.
                DefaultLoadControl load=tvLoadControl();
                vTrackSel = new androidx.media3.exoplayer.trackselection.DefaultTrackSelector(this);
                applyQuality();
                player = new ExoPlayer.Builder(this).setLoadControl(load)
                        .setTrackSelector(vTrackSel).build();
                player.setVideoSurfaceView(nativeSurface);
            }
            tvTraceAttach();
            // Докато се проверява поток, намерен през страницата, плеърът е без звук:
            // страницата може да свири сама и два звука заедно не трябва да се чуват.
            player.setVolume(viaCapture ? 0f : 1f);
            tvLis = new Player.Listener() {
                @Override
                public void onPlaybackStateChanged(int state) {
                    if (my != tvTryGen || !tvMode) return;
                    if (state == Player.STATE_READY) {
                        tvReady(url, fprops, fua, si, viaCapture);
                    } else if (state == Player.STATE_BUFFERING) {
                        if (tvPlaying) tvBuffering();
                    } else if (state == Player.STATE_ENDED) {
                        if (!tvWaitSame(TvPatience.Trouble.BUSY, "потокът свърши")) tvTryFailed("потокът свърши");
                    }
                }

                @Override
                public void onPlayerError(PlaybackException error) {
                    if (my != tvTryGen || !tvMode) return;
                    boolean behind = error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW;
                    String info = tvErrInfo(error);
                    tvLastCode = tvErrCode(error);
                    if (!tvWaitSame(behind ? TvPatience.Trouble.BEHIND : TvPatience.of(tvErrCode(error)), info)) tvTryFailed(info);
                }

                @Override
                public void onVideoSizeChanged(VideoSize vs) {
                    if (my != tvTryGen || !tvMode) return;
                    tvFitVideo(vs);
                }
            };
            player.addListener(tvLis);
            MediaItem.Builder mib = new MediaItem.Builder().setUri(url).setLiveConfiguration(liveCfg());
            String low = url.toLowerCase(Locale.ROOT);
            if (low.contains(".m3u8")) mib.setMimeType(MimeTypes.APPLICATION_M3U8);
            else if (low.contains(".mpd")) mib.setMimeType(MimeTypes.APPLICATION_MPD);
            else if (viaCapture && !low.contains(".mp4")) mib.setMimeType(MimeTypes.APPLICATION_M3U8);
            player.setMediaSource(new DefaultMediaSourceFactory(http).createMediaSource(mib.build()));
            player.prepare();
            player.setPlayWhenReady(true);
            tvTryTimeoutGen = my;
            // Запазеният поток или тръгва бързо, или не си струва да се чака: хванатият през
            // страницата има малко повече време, а филмът - най-много.
            ui.postDelayed(tvTryTimeout, viaCapture ? 15000 : TV_SAVED_START_MS);
        } catch (Exception e) {
            tvTryFailed("грешка " + e.getClass().getSimpleName());
        }
    }

    // Източникът определя безопасното отстояние според своя плейлист.
    private static MediaItem.LiveConfiguration liveCfg() {
        return TvPlaybackPolicy.liveConfiguration();
    }

    @androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
    private DefaultLoadControl tvLoadControl(){
        return (new DefaultLoadControl.Builder().setBufferDurationsMs(15000,30000,1500,6000).setTargetBufferBytes(32*1024*1024).setPrioritizeTimeOverSizeThresholds(true)).build();
    }

    // Картината вече е вървяла и спря: първо се чака и се пуска пак същият поток, както прави плеърът на сайта.
    // false = чакано е достатъчно (или още не е имало картина) и е време за друг поток.
    private boolean tvWaitSame(TvPatience.Trouble trouble, String why) {
        if (player == null || !tvPlaying && trouble != TvPatience.Trouble.BEHIND) return false;
        long now = SystemClock.uptimeMillis(), in = tvPatience.retryIn(trouble, tvHasSpare(), now);
        if (in == TvPatience.STOP) return false;
        if (trouble == TvPatience.Trouble.BEHIND) {
            journal("R", 0, "изостанал от живия край (BEHIND_LIVE_WINDOW): скок и ново приготвяне", false);
            logEvent("ТВ: изостанал от живия край, скачам към него");
        } else {
            if (tvRetryWhy.isEmpty()) logEvent("ТВ: сайтът прекъсна (" + why + "), чакам същия поток");
            tvRetryWhy = why;
            tvShowBanner(0, "Сайтът прекъсна за малко. Изчаквам…");
        }
        if (tvPlaying) tvBuffering();
        tvRetryGen = tvTryGen;
        ui.removeCallbacks(tvRetryRun);
        ui.postDelayed(tvRetryRun, in);
        return true;
    }

    private final Runnable tvRetryRun = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || player == null || tvRetryGen != tvTryGen) return;
            try {
                player.seekToDefaultPosition();
                player.prepare();
            } catch (Exception e) {
                tvTryFailed("грешка " + e.getClass().getSimpleName());
            }
        }
    };

    // Има ли в плана друг запазен поток, който може да тръгне веднага.
    private boolean tvHasSpare() {
        if (tvCur == null) return false;
        for (int k = Math.max(0, tvStep + 1); k < tvPlan.size(); k++) {
            int[] st = tvPlan.get(k);
            TvSrc s = tvCur.srcs.get(st[0]);
            int alt = st.length > 2 ? st[2] : -1;
            String url = st[1] != TV_DIRECT || alt >= s.alts.size() ? "" : alt < 0 ? s.stream : s.alts.get(alt)[0];
            if (!url.isEmpty() && !tvSessBad.contains(url)) return true;
        }
        return false;
    }

    private int tvTryTimeoutGen;
    private final Runnable tvTryTimeout = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || !tvTrying || tvTryTimeoutGen != tvTryGen) return;
            tvTryFailed("потокът не тръгна навреме");
        }
    };

    private int tvTimeoutGen;
    private final Runnable tvStepTimeout = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || tvPlaying || tvTimeoutGen != tvStepGen) return;
            if (tvSiteReady()) {
                tvSiteShow();
                return;
            }
            logEvent(tvPageOnly ? "ТВ: плеърът на сайта не тръгна навреме" : "ТВ: не намерих поток навреме");
            if (tvCapturing && tvPageOnly && tvCur != null) {
                String host = hostOf(tvCur.srcs.get(tvCapSrc).page);
                prefs.edit().remove("tvown:" + host).remove("tvraw:" + host).apply();
            }
            tvNextStep();
        }
    };

    private void tvArmStep(long ms) {
        ui.removeCallbacks(tvStepTimeout);
        tvTimeoutGen = tvStepGen;
        ui.postDelayed(tvStepTimeout, ms);
    }

    // Опитът с плеъра не е успял.
    private void tvTryFailed(String why) {
        if (!tvMode) return;
        logEvent("ТВ: опитът не успя (" + why + ")");
        if (!tvPlaying) journal("F", 0, why, false);
        if (tvPlaying) {
            tvDropped(why);
            return;
        }
        TvTrouble.Site site = tvSiteNow();
        // Отказът на запазен адрес не говори нищо (може просто да е стар), а на току-що взет от страницата - да.
        if (site != null && tvCapturing && tvLastCode > 0) site.streamCode = tvLastCode;
        // В това гледане потокът, който не тръгна, не се пробва втори път.
        if (tvTryUrl != null && !tvTryUrl.isEmpty()) tvSessBad.add(tvTryUrl);
        if (tvCapturing) {
            // Намереният в страницата адрес не е тръгнал: пробва се следващият.
            tvBad.add(nz(tvTryUrl));
            ui.removeCallbacks(tvTryTimeout);
            tvTryGen++;
            tvTrying = false;
            if (player != null) {
                if (tvLis != null) player.removeListener(tvLis);
                try {
                    player.stop();
                } catch (Exception ignored) {
                }
            }
            tvLis = null;
            if (tvSiteReady()) {
                tvSiteShow();
                return;
            }
            tvWaitText("Този поток не тръгна. Търся друг…");
            ui.postDelayed(tvCheckRun, 200);
            return;
        }
        if (tvStep >= 0 && tvStep < tvPlan.size() && tvCur != null) {
            int[] st = tvPlan.get(tvStep);
            // Само основният поток се брои за счупен; резервните са допълнение.
            if (st[1] == TV_DIRECT && (st.length < 3 || st[2] < 0)) {
                TvSrc ms = tvCur.srcs.get(st[0]);
                ms.fails++;
                ms.failAt = System.currentTimeMillis();
                tvSave();
            } else if (st[1] == TV_DIRECT && st[2] >= 0) {
                TvSrc fs = tvCur.srcs.get(st[0]);
                if (st[2] < fs.alts.size()) {
                    String[] al = fs.alts.get(st[2]);
                    int f = tvAltFails(al) + 1;
                    if (f >= 3) {
                        // Резервен поток, който три пъти поред не тръгва, се маха.
                        fs.alts.remove(st[2]);
                        logEvent("ТВ: махнах счупен резервен поток от " + fs.site);
                    } else {
                        al[4] = String.valueOf(f);
                    }
                    tvSave();
                }
            }
        }
        tvNextStep();
    }

    // Картината тръгна.
    private void tvReady(String url, HashMap<String, String> props, String ua, int si,
                         boolean viaCapture) {
        tvPatience.up(SystemClock.uptimeMillis());
        ui.removeCallbacks(tvRetryRun);
        if (tvPlaying) {
            // Върнало се е от буфериране.
            ui.removeCallbacks(tvStallRun);
            ui.removeCallbacks(tvSeekRun);
            if (tvSeekAt != 0) {
                // След скока: успехът се отчита чак след 3 секунди реално вървене, не при самото READY.
                try {
                    tvSeekPos = player != null ? player.getCurrentPosition() : 0;
                } catch (Exception e) {
                    tvSeekPos = 0;
                }
                ui.removeCallbacks(tvSeekCheckRun);
                ui.postDelayed(tvSeekCheckRun, 3000);
            }
            if (tvBufAt != 0) {
                long dur = SystemClock.uptimeMillis() - tvBufAt;
                String before = tvBufInfo, waited = tvRetryWhy;
                tvBufAt = 0;
                tvRetryWhy = "";
                if (!waited.isEmpty()) {
                    journal("W", dur, "изчаках същия поток и той тръгна (" + waited + ")", true);
                    logEvent("ТВ: същият поток тръгна пак след " + journalDur(dur));
                } else if (dur >= 800) journal("B", dur, "започна: " + before + " → сега: " + journalPlayer(), true);
            }
            if(tvSearchWeb!=null)return;
            tvShowBanner(1800, null);
            return;
        }
        if (tvCur == null || si < 0 || si >= tvCur.srcs.size()) return;
        if (viaCapture && player != null) {
            // Рекламата или кратко клипче в страницата не е канал: каналът е на живо.
            boolean live = player.isCurrentMediaItemLive() || player.isCurrentMediaItemDynamic()
                    || player.getDuration() == C.TIME_UNSET;
            if (!live) {
                tvTryFailed("не е на живо");
                return;
            }
        }
        tvPlaying = true;
        tvTrying = false;
        tvSessBad.remove(url);
        ui.removeCallbacks(tvStepTimeout);
        ui.removeCallbacks(tvTryTimeout);
        ui.removeCallbacks(tvCheckRun);
        ui.removeCallbacks(tvPokeRun);
        TvSrc s = tvCur.srcs.get(si);
        long now = System.currentTimeMillis();
        s.bad = 0;
        boolean fresh = false;
        if (!viaCapture && !tvPinned && !s.stream.equals(url)) {
            // Тръгна резервен поток: става основен, старият основен отива в резервните.
            for (int k = 0; k < s.alts.size(); k++) {
                String[] al = s.alts.get(k);
                if (al[0].equals(url)) {
                    // Броячът на неуспехите върви със самия поток.
                    int altFails = tvAltFails(al);
                    String[] oldMain = {s.stream, s.ref, s.org, s.ua, String.valueOf(s.fails)};
                    s.alts.set(k, oldMain);
                    s.stream = al[0];
                    s.ref = al[1];
                    s.org = al[2];
                    s.ua = al[3];
                    s.fails = altFails;
                    break;
                }
            }
        }
        if (viaCapture) {
            // Новият поток се запомня: следващия път тръгва направо.
            fresh = !s.stream.isEmpty() && !s.stream.equals(url);
            // Същият поток с нов знак (token) в адреса е същият поток: старите копия не са резервни.
            String newKey = tvStreamKey(url);
            for (int k = s.alts.size() - 1; k >= 0; k--) {
                String au = s.alts.get(k)[0];
                if (au.equals(url) || tvStreamKey(au).equals(newKey)) s.alts.remove(k);
            }
            // Старият основен поток отива в резервните, освен ако е счупен (3 пъти поред)
            // или е същият поток с по-стар знак.
            if (fresh && s.fails < 3 && !tvStreamKey(s.stream).equals(newKey)) {
                s.alts.add(0, new String[]{s.stream, s.ref, s.org, s.ua, String.valueOf(s.fails)});
            }
            // Счупените резервни се махат; когато са повече от 3, отпада най-счупеният.
            for (int k = s.alts.size() - 1; k >= 0; k--) {
                if (tvAltFails(s.alts.get(k)) >= 3) s.alts.remove(k);
            }
            while (s.alts.size() > TV_MAX_ALTS) {
                int worst = 0;
                for (int k = 1; k < s.alts.size(); k++) {
                    if (tvAltFails(s.alts.get(k)) >= tvAltFails(s.alts.get(worst))) worst = k;
                }
                s.alts.remove(worst);
            }
            s.stream = url;
            s.ref = nz(props.get("Referer"));
            s.org = nz(props.get("Origin"));
            s.ua = nz(ua);
            s.fails = 0; // нов поток: започва с чист лист
            tvCapturing = false;
            tvDropWeb();
        }
        // The page is destroyed before native audio is enabled.
        if (player != null) player.setVolume(1f);
        s.ok = now;
        tvPlayedAt = SystemClock.uptimeMillis();
        // Неуспехите на потока се зачеркват чак след доста добра картина, а не при първия кадър:
        // така поток, който тръгва и заседва, не се лекува сам.
        tvStableUrl = url;
        tvStableSi = si;
        ui.removeCallbacks(tvStableRun);
        ui.postDelayed(tvStableRun, TV_STABLE_MS);
        tvCur.last = now;
        tvSave();
        prefs.edit().putString("tvlast", tvCur.id).apply();
        logEvent("ТВ: тръгна " + tvCur.name + " от " + s.site + (viaCapture ? " (нов поток)" : ""), true);
        if (viaCapture) journal("N", 0, fresh ? "старият поток не тръгна, записан е нов" : "поток от страницата на сайта", false);
        if (tvStartAt != 0) {
            long took = SystemClock.uptimeMillis() - tvStartAt;
            tvStartAt = 0;
            if (took >= 5000) journal("T", took, "до първата картина", false);
        }
        tvWaitHide();
        tvShowBanner(5000, fresh ? "Запазеният поток не тръгна. Намерих нов и го записах." : null);
        updateState();
        if (tvMoreChan == tvCur) {
            // „Обнови потоците“ от менюто: каналът тръгна, сега се търсят още потоци в сайта му.
            tvMoreChan = null;
            ui.removeCallbacks(tvMoreStartRun);
            ui.postDelayed(tvMoreStartRun, 3500);
        }
    }

    private final Runnable tvMoreStartRun = new Runnable() {
        @Override
        public void run() {
            if (tvMode && tvPlaying) tvMoreStart(false);
        }
    };

    private final Runnable tvStallRun = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || !tvPlaying) return;
            String info = "";
            try {
                if (player != null) {
                    info = ", в буфера " + Math.max(0, player.getBufferedPosition()
                            - player.getCurrentPosition()) / 1000 + " сек.";
                }
            } catch (Exception ignored) {
                // без подробност в записа
            }
            long now = SystemClock.uptimeMillis();
            tvTraceJournal(((now - tvBufAt) / 1000) + " сек. буфериране" + (tvSeekAt != 0 ? " (след скока)" : ""), false);
            long left = tvPatience.left(tvHasSpare(), now);
            if (left > 2000 && player != null) {
                // Връзката може да е увиснала: същият поток се пуска наново с нови връзки.
                if (tvRetryWhy.isEmpty()) logEvent("ТВ: картината заседна" + info + ", пускам същия поток наново");
                tvRetryWhy = "заседна";
                tvRetryGen = tvTryGen;
                player.stop();
                ui.removeCallbacks(tvRetryRun);
                ui.post(tvRetryRun);
                ui.postDelayed(this, Math.min(left, TV_STALL_MS));
                return;
            }
            tvDropped("потокът заседна" + info);
        }
    };

    private final Runnable tvStableRun = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || !tvPlaying || tvCur == null) return;
            if (tvStableSi < 0 || tvStableSi >= tvCur.srcs.size()) return;
            TvSrc s = tvCur.srcs.get(tvStableSi);
            boolean changed = false;
            if (s.stream.equals(tvStableUrl)) {
                if (s.fails != 0) {
                    s.fails = 0;
                    changed = true;
                }
            } else {
                for (String[] al : s.alts) {
                    if (al[0].equals(tvStableUrl) && tvAltFails(al) != 0) {
                        al[4] = "0";
                        changed = true;
                    }
                }
            }
            if (changed) tvSave();
        }
    };

    private void tvBuffering() {
        boolean fresh = tvBufAt == 0;
        tvPatience.down(SystemClock.uptimeMillis());
        if (fresh) {
            tvBufAt = SystemClock.uptimeMillis();
            tvBufInfo = journalPlayer() + (tvSearchWeb != null ? " · върви търсене" : "");
            tvBufGen++;
            try {
                if (trace != null && player != null) trace.bufferingStarted(player);
            } catch (Throwable ignored) {
                // записът не бива да пречи на видеото
            }
        }
        if(tvSearchWeb!=null)return;
        if (tvRetryWhy.isEmpty()) tvShowBanner(0, "Зареждане…");
        // На живо картина, която не помръдва TV_STALL_MS (15 сек.), е заседнала: tvStallRun решава
        // дали потокът да се пусне наново или е чакано достатъчно. Срокът се брои от първото буфериране.
        if (fresh) {
            ui.removeCallbacks(tvStallRun);
            ui.postDelayed(tvStallRun, TV_STALL_MS);
            tvSeekGen = tvBufGen;
            ui.removeCallbacks(tvSeekRun);
            ui.postDelayed(tvSeekRun, TV_SEEK_MS);
        }
    }

    // Закача записа на събитията към плеъра (веднъж за всеки плеър) и го нулира за новия опит.
    @androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
    private void tvTraceAttach() {
        try {
            if (player == null) return;
            if (trace == null) trace = new StreamTrace();
            if (traceOn != player) {
                if (traceOn != null) {
                    try {
                        traceOn.removeAnalyticsListener(trace);
                    } catch (Throwable ignored) {
                        // старият плеър може вече да е освободен
                    }
                }
                player.addAnalyticsListener(trace);
                traceOn = player;
            }
            trace.reset();
        } catch (Throwable ignored) {
            // записът не бива да пречи на видеото
        }
    }

    // Снимка на плеъра в дневника (вид S). Събира се в паметта, записът е на заден план.
    private void tvTraceJournal(String when, boolean full) {
        try {
            if (trace == null || player == null) return;
            String snap = trace.snapshot(player, when, full);
            journal("S", tvBufAt != 0 ? SystemClock.uptimeMillis() - tvBufAt : 0, snap, false);
        } catch (Throwable ignored) {
            // записът не бива да пречи на видеото
        }
    }

    // 5 секунди буфериране: първо снимка, после (само на живо, веднъж за спиране) скок към живия край.
    private final Runnable tvSeekRun = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || !tvPlaying || tvBufAt == 0 || player == null || tvSeekGen != tvBufGen) return;
            ExoPlayer p = player;
            boolean live = false, can = false, buffering = false, forward = false;
            try {
                live = p.isCurrentMediaItemLive();
                can = p.isCommandAvailable(Player.COMMAND_SEEK_TO_DEFAULT_POSITION);
                buffering = p.getPlaybackState() == Player.STATE_BUFFERING;
                androidx.media3.common.Timeline timeline = p.getCurrentTimeline();
                if (!timeline.isEmpty()) {
                    androidx.media3.common.Timeline.Window window = new androidx.media3.common.Timeline.Window();
                    timeline.getWindow(p.getCurrentMediaItemIndex(), window);
                    forward = TvPlaybackPolicy.shouldSeekForward(p.getCurrentPosition(), window.getDefaultPositionMs());
                }
            } catch (Exception ignored) {
                // непознато състояние: без скок
            }
            String why = !buffering ? "вече не буферира" : !live ? "не е на живо"
                    : !can ? "скокът не е позволен" : !forward ? "целта не е напред, запазвам буфера"
                    : tvSeekTried ? "скокът вече е правен в този опит" : "";
            tvTraceJournal("5 сек. буфериране" + (why.isEmpty() ? " — правя скок към живия край" : " — без скок: " + why), true);
            if (!why.isEmpty()) return;
            tvSeekTried = true;
            tvSeekAt = SystemClock.uptimeMillis();
            tvSeekPos = 0;
            logEvent("ТВ: картината заседна, скачам към живия край");
            try {
                p.seekToDefaultPosition();
            } catch (Exception e) {
                tvSeekDone(false, "грешка " + e.getClass().getSimpleName());
            }
        }
    };

    // 3 секунди след като плеърът пак е READY: върви ли наистина (позицията е мръднала поне с 2 сек.)?
    private final Runnable tvSeekCheckRun = new Runnable() {
        @Override
        public void run() {
            if (tvSeekAt == 0) return;
            boolean ok = false;
            String note = "";
            try {
                long moved = player != null ? player.getCurrentPosition() - tvSeekPos : 0;
                boolean ready = tvMode && tvPlaying && player != null && player.getPlaybackState() == Player.STATE_READY;
                ok = ready && moved >= 2000;
                note = (ready ? "READY" : "не е READY") + ", позицията +" + (moved / 1000) + " сек след 3 сек";
            } catch (Exception ignored) {
                // без подробности
            }
            tvSeekDone(ok, note);
        }
    };

    private void tvSeekDone(boolean ok, String note) {
        if (tvSeekAt == 0) return;
        long ms = SystemClock.uptimeMillis() - tvSeekAt;
        tvSeekAt = 0;
        ui.removeCallbacks(tvSeekCheckRun);
        journal("R", ms, (ok ? "тръгна след скока" : "не тръгна и след скока") + (note.isEmpty() ? "" : " · " + note), false);
        logEvent("ТВ: " + (ok ? "картината тръгна след скока към живия край" : "скокът към живия край не помогна"));
    }

    // Отбелязва заседнал поток: в това гледане не се пробва пак, а неуспехът му се записва
    // (три такива в отделни гледания и резервният поток се маха, основният се търси наново).
    private void tvMarkStall(TvChan c, int si, String url, long ranMs) {
        if (url == null || url.isEmpty() || si < 0 || si >= c.srcs.size()) return;
        if (!tvSessBad.add(url)) return; // в това гледане вече е отбелязан
        TvSrc s = c.srcs.get(si);
        int count = 0;
        boolean known = false;
        if (s.stream.equals(url)) {
            s.fails++;
            s.failAt = System.currentTimeMillis();
            count = s.fails;
            known = true;
        } else {
            for (int k = 0; k < s.alts.size(); k++) {
                String[] al = s.alts.get(k);
                if (!al[0].equals(url)) continue;
                int f = tvAltFails(al) + 1;
                count = f;
                known = true;
                if (f >= 3) {
                    s.alts.remove(k);
                    logEvent("ТВ: махнах нестабилен резервен поток от " + s.site);
                } else {
                    al[4] = String.valueOf(f);
                }
                break;
            }
        }
        if (known) tvSave();
        logEvent("ТВ: потокът " + shortName(url) + " заседна след " + (ranMs / 1000) + " сек. (" + s.site
                + ", неуспех " + count + " от 3)");
    }

    // При прекъсване първо се пробват запазените резерви за същия канал.
    // Само кратките неуспешни опити влошават трайната оценка на потока.
    // Възстановяването на филмите запазва досегашното поведение.
    private void tvDropped(String why) {
        long now = SystemClock.uptimeMillis();
        long ran = now - tvPlayedAt;
        if (ran > 120000) {
            tvRestarts = 0;
            tvSwitches = 0;
            tvPageMap.clear();
        }
        if (tvSite) tvPageMap.put(tvSrcNowIdx(), TV_CAP_MAX); // страницата вече е презареждана: ред е на друго
        tvRestarts++;
        TvChan c = tvCur;
        if (c == null) return;
        int cur = tvSrcNowIdx();
        logEvent("ТВ: връзката се скъса (" + why + "), опит " + tvRestarts + ", вървя " + (ran / 1000) + " сек.");
        long bufMs = tvBufAt != 0 ? now - tvBufAt : 0;
        tvBufAt = 0;
        String afterSeek = "";
        if (tvSeekAt != 0) {
            afterSeek = " · след скока към живия край";
            tvSeekDone(false, "картината не тръгна до 10-ата секунда");
        }
        journal("D", bufMs, why + afterSeek + " · вървя " + (ran / 1000) + " сек · опит " + tvRestarts + " · " + journalBps(), true);
        // Докато върви търсенето на още потоци, скритата страница може да натовари кутията и картината
        // да заседне заради нея: тогава потокът не се обвинява.
        boolean searchBusy = now < tvSearchBusyUntil;
        if (ran < TV_STABLE_MS && !searchBusy && !tvSite) tvMarkStall(c, cur, nz(tvTryUrl), ran);
        if (!tvSite && cur >= 0 && cur < c.srcs.size()) tvLearnCut(c.srcs.get(cur), ran);
        // Even a stream that ran well must yield to its alternatives after failure.
        // Only the short failures above affect persistent reliability counters.
        if(!nz(tvTryUrl).isEmpty())tvSessBad.add(tvTryUrl);
        if (tvRestarts <= TV_MAX_RESTARTS) tvTune(c, cur);
        else tvFail();
    }

    // Нищо не тръгна: екранът казва защо и какво може да се направи.
    private void tvFail() {
        if (tvCur == null || tvWait == null) {
            tvGiveUp();
            return;
        }
        tvStopAttempt(true);
        tvStepGen++;
        tvStep = tvPlan.size();
        tvPlaying = false;
        tvWaitShow(tvCur);
        tvFailed = true;
        String why = tvTrouble.text();
        tvWaitSpin.setVisibility(View.GONE);
        tvWaitMsg.setText(why);
        tvWaitMsg.setTextColor(TvTheme.TEXT);
        tvWaitHint.setText("OK  Опитай пак     ←  Отвори сайта" + (tvCur.srcs.size() > 1 ? "     →  Друг сайт" : "")
                + "     ↑ ↓  Друг канал     Назад  Списък");
        logEvent("ТВ: " + tvCur.name + " не тръгна: " + why.replace('\n', ' '));
        updateState();
    }

    // Отваря самия сайт на основния източник с курсора.
    private void tvGiveUp() {
        final TvChan c = tvCur;
        int idx = tvFirstSrc;
        tvLeave(false);
        if (c == null || c.srcs.isEmpty()) {
            tvShowPanel();
            return;
        }
        if (idx < 0 || idx >= c.srcs.size()) idx = 0;
        TvSrc s = c.srcs.get(idx);
        String page = s.page;
        if (page == null || !page.startsWith("http")) {
            String[] found = null;
            for (String[] st : sites) {
                if (st[0].equals(s.site)) found = st;
            }
            if (found == null) {
                Toast.makeText(this, "„" + c.name + "“ не тръгна.", Toast.LENGTH_LONG).show();
                tvShowPanel();
                return;
            }
            page = found[1];
        }
        logEvent("ТВ: отварям сайта " + s.site + " за " + c.name, true);
        openSite(new String[]{s.site, page, s.mode, "Телевизия"});
        siteReturn = new Runnable() {
            @Override
            public void run() {
                tvShowPanel();
            }
        };
    }

    // Излиза от гледането: спира всичко. showPanel връща към списъка с канали.
    private void tvLeave(boolean showPanel) {
        tvCancelNumberEntry();
        closeCover();
        if(streamDialog!=null)streamDialog.dismiss();
        boolean was = tvMode;
        tvMode = false;
        coverBelow(View.VISIBLE);
        tvBufAt = 0;
        tvEpgStop();
        ui.removeCallbacks(tvZapGo);
        ui.removeCallbacks(tvBannerHideRun);
        ui.removeCallbacks(tvClockRun);
        tvMoreChan = null;
        tvZapIdx = -1;
        tvStepGen++;
        tvStopAttempt(true);
        tvFullVideo();
        if (nativeLayer != null) nativeLayer.setVisibility(View.GONE);
        tvHideWaitNow();
        tvHideBannerNow();
        tvHideListNow();
        menuHolder.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        updateState();
        if (showPanel && was) tvShowPanel();
    }

    // Вика се при връщане към менюто или излизане от приложението.
    private void tvReset() {
        tvMoveEnd();
        if (tvMode) tvLeave(false);
        tvEpgStop();
        if (tvPanelShown()) tvHidePanelQuiet();
        tvDialogClose();
    }

    // ---- търсене на нов поток през страницата на сайта (скрита, под екрана за чакане) ----

    private void tvStartCapture(TvSrc s, int si) {
        tvCapturing = true;
        tvPageOnly = tvRawPage = false;
        tvReloaded = false;
        tvCapSrc = si;
        tvBad.clear();
        tvTrying = false;
        tvCapMap.put(si, tvCapUsed(si) + 1);
        tvOpenHidden(s, false);
        tvArmStep(25000);
    }

    // Отваря страницата на източника в скритата страница. Вика се и от търсенето на още потоци
    // (quiet = плеърът на канала свири през това време: страницата не бива да пуска звук сама).
    private void tvOpenHidden(TvSrc s, boolean quiet) {
        String url = s.page;
        allowedHost = Uri.parse(url).getHost();
        cursorTemp = false;
        scrollMode = false;
        hovering = false;
        cancelOk();
        curSiteName = s.site;
        String mode = s.mode;
        String chosen = prefs.getString("mode:" + allowedHost, null);
        if (chosen != null) mode = chosen.equals("mobile") ? "mobile" : "";
        curMode = mode;
        cursorEnabled = allowedHost == null || !cursorOff.contains(allowedHost);
        clearHistoryPending = false;
        pageUrl = null;
        synchronized (hostCounts) {
            hostCounts.clear();
        }
        synchronized (mediaPlaylists) {
            mediaPlaylists.clear();
        }
        synchronized (mediaFiles) {
            mediaFiles.clear();
        }
        reqTotal.set(0);
        reqBlocked.set(0);
        logEvent((tvPageOnly && !quiet ? "ТВ: отварям плеъра на " : "ТВ: търся поток през ") + s.site, true);
        if (web == null) createWebView();
        applyUserAgent();
        tvNoImages(web);
        tvSearchWeb=quiet?web:null;
        if (!quiet) {
            if (tvSitePlayer != null) tvSitePlayer.close();
            tvSitePlayer = new TvSitePlayer(web);
            tvSitePlayer.attach();
            tvPagePlaysAt = 0;
            tvPageAt = SystemClock.uptimeMillis();
            tvTrouble.browser(browserVersion());
            tvTrouble.site(s.site);
            ui.removeCallbacks(tvPageTick);
            ui.postDelayed(tvPageTick, 1000);
        }
        if (quiet) {
            try {
                web.getSettings().setMediaPlaybackRequiresUserGesture(true);
            } catch (Exception ignored) {
                // остава позволеното самопускане
            }
        }
        web.setVisibility(View.VISIBLE);
        web.loadUrl(url);
        // Ако страницата не съобщи, че е готова (реклами, които висят), "буткането" започва пак.
        ui.removeCallbacks(tvPokeFallback);
        ui.postDelayed(tvPokeFallback, 8000);
    }

    // Скритата страница никой не я гледа: без картинки тя се зарежда по-бързо и товари по-малко.
    private static void tvNoImages(WebView w) {
        try {
            WebSettings ws = w.getSettings();
            ws.setLoadsImagesAutomatically(false);
            ws.setBlockNetworkImage(true);
        } catch (Exception ignored) {
            // настройката не се прилага: страницата се зарежда с картинки
        }
    }

    private final Runnable tvPokeFallback = new Runnable() {
        @Override
        public void run() {
            if (tvMode && tvCapturing) tvPageFinished(false);
        }
    };

    // Страницата се е заредила: започва да се "буткат" плеърите да тръгнат.
    private void tvPageFinished(boolean loaded) {
        if(loaded && tvSearching && !tvSearchPageReady){
            tvSearchPageReady=true;tvPokeN=0;ui.removeCallbacks(tvPokeRun);tvSearchPhase(1);
            ui.removeCallbacks(tvSearchEndRun);
            ui.postDelayed(tvSearchEndRun,Math.max(0,Math.min(TV_SEARCH_MS,tvSearchDeadline-SystemClock.uptimeMillis())));
        }
        if (tvPokeN > 0 || !tvCapturing) return;
        tvPokeN = 1;
        ui.removeCallbacks(tvPokeRun);
        ui.postDelayed(tvPokeRun, 1200);
    }

    private final Runnable tvPokeRun = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || !tvCapturing || web == null || (tvPlaying && !tvSearching)) return;
            int n = tvPokeN++;
            if (!tvTrying) {
                web.evaluateJavascript(TV_MUTE_JS, null);
                if(tvSearching)tvSearchNextSource();
                web.evaluateJavascript(TV_PLAY_JS, null);
                tvScanResources();
                // Страница, която виси или не е показала плеър: едно презареждане често я оправя.
                if (n == 4 && !tvReloaded && !tvHasCandidate()) {
                    tvReloaded = true;
                    logEvent("ТВ: презареждам страницата (няма поток)");
                    try {
                        web.reload();
                    } catch (Exception ignored) {
                        // страницата не може да се презареди
                    }
                    tvPokeN = 1;
                }
                // Плеър в чужда рамка не се достига със скрипт: натискаме върху него като потребител.
                if (tvSearching || (n == 3 || n == 6) && !tvSitePlays()) tvTapPlayer();
            }
            if (n < 9) ui.postDelayed(this, n < 3 ? 2300 : 3500);
        }
    };

    // Кодът, с който е отказал сървърът (403, 404...), или 0.
    private static int tvErrCode(PlaybackException e) {
        Throwable t = e;
        for (int i = 0; t != null && i < 6; i++, t = t.getCause()) {
            if (t instanceof androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException) {
                return ((androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException) t).responseCode;
            }
        }
        return 0;
    }

    private static String tvErrInfo(PlaybackException e) {
        int code = tvErrCode(e);
        return e.getErrorCodeName() + (code == 0 ? "" : ", HTTP " + code);
    }

    private boolean tvReloaded;

    private boolean tvHasCandidate() {
        synchronized (mediaPlaylists) {
            for (String u : mediaPlaylists.keySet()) {
                if (!tvIsBad(u)) return true;
            }
        }
        return false;
    }

    // Адреси на плейлисти, които не завършват на .m3u8 (напр. playlist.php), се виждат в списъка на заредените ресурси.
    private static final String TV_RES_JS =
            "(function(){try{var o=[],e=performance.getEntriesByType('resource');"
                    + "for(var i=0;i<e.length;i++){var n=e[i].name;"
                    + "if(/\\.(js|css|png|jpe?g|gif|svg|webp|woff2?|ico|ts|m4s|aac|mp4)(\\?|$)/i.test(n))continue;"
                    + "if(/m3u8|\\.mpd|playlist|manifest|chunklist|master|hls/i.test(n))o.push(n);}"
                    + "return o.slice(-6).join('\\n');}catch(x){return '';}})()";

    private void tvScanResources() {
        final WebView w = web;
        if (w == null) return;
        w.evaluateJavascript(TV_RES_JS, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String v) {
                if (!tvMode || !tvCapturing || web != w || v == null || v.length() < 6) return;
                String t = v.substring(1, v.length() - 1).replace("\\n", "\n").replace("\\/", "/")
                        .replace("\\u0026", "&");
                boolean added = false;
                for (String u : t.split("\n")) {
                    u = u.trim();
                    if (!u.startsWith("http")) continue;
                    synchronized (mediaPlaylists) {
                        if (mediaPlaylists.containsKey(u) || mediaPlaylists.size() >= 15) continue;
                        HashMap<String, String> h = new HashMap<>();
                        String pu = w.getUrl();
                        if (pu != null) h.put("Referer", pu);
                        mediaPlaylists.put(u, h);
                        added = true;
                    }
                }
                if (added) ui.postDelayed(tvCheckRun, 300);
            }
        });
    }

    // Намира най-големия плеър (видео или рамка) и връща центъра му като дял от видимата част.
    private static final String TV_RECT_JS =
            "(function(){try{var best='',ba=0,e=document.querySelectorAll('video,iframe');"
                    + "var W=window.innerWidth,H=window.innerHeight;"
                    + "for(var i=0;i<e.length;i++){var r=e[i].getBoundingClientRect();"
                    + "var l=Math.max(r.left,0),t=Math.max(r.top,0),"
                    + "rr=Math.min(r.right,W),b=Math.min(r.bottom,H);"
                    + "var w=rr-l,h=b-t;"
                    + "if(w>120&&h>80&&w*h>ba){ba=w*h;"
                    + "best=((l+rr)/2/W).toFixed(3)+','+((t+b)/2/H).toFixed(3);}}"
                    + "return best;}catch(x){return '';}})()";

    private void tvTapPlayer() {
        final WebView w = web;
        if (w == null) return;
        w.evaluateJavascript(TV_RECT_JS, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String v) {
                if (!tvMode || !tvCapturing || tvTrying || web != w || v == null) return;
                String t = v.replace("\"", "").trim();
                int k = t.indexOf(',');
                if (k < 1) return;
                try {
                    float fx = Float.parseFloat(t.substring(0, k));
                    float fy = Float.parseFloat(t.substring(k + 1));
                    tapAt(w, fx * w.getWidth(), fy * w.getHeight());
                } catch (NumberFormatException ignored) {
                    // няма достоверен център: не се натиска
                }
            }
        });
    }

    // Страницата е заредена с грешка: няма смисъл да се чака.
    private void tvCaptureError(String why, int code) {
        logEvent("ТВ: страницата не се зареди (" + why + ")");
        if (!tvSearching && tvCur != null && tvCapSrc >= 0 && tvCapSrc < tvCur.srcs.size()) {
            TvTrouble.Site site = tvTrouble.site(tvCur.srcs.get(tvCapSrc).site);
            if (code > 0) site.pageCode = code; else site.failed = true;
        }
        if (tvSearching) {
            // Търсенето на още потоци: каналът си свири, няма стъпка за прескачане.
            ui.post(tvSearchEndRun);
            return;
        }
        final int gen = tvStepGen;
        ui.post(new Runnable() {
            @Override
            public void run() {
                // Две грешки подред (код и мрежа) не трябва да прескачат две стъпки.
                if (tvMode && tvCapturing && !tvTrying && gen == tvStepGen) tvNextStep();
            }
        });
    }

    private final Runnable tvCheckRun = new Runnable() {
        @Override
        public void run() {
            tvCheck();
        }
    };

    // Проверява дали страницата вече е поискала видео поток и пробва най-вероятния.
    private void tvCheck() {
        if (!tvMode || !tvCapturing || tvPageOnly || tvTrying || tvPlaying || tvCur == null) return;
        if (tvCapSrc < 0 || tvCapSrc >= tvCur.srcs.size()) return;
        TvSrc s = tvCur.srcs.get(tvCapSrc);
        String pref = s.stream.isEmpty() ? "" : hostOf(s.stream);
        String cand = null;
        HashMap<String, String> h = null;
        synchronized (mediaPlaylists) {
            String first = null;
            HashMap<String, String> firstH = null;
            for (Map.Entry<String, HashMap<String, String>> en : mediaPlaylists.entrySet()) {
                String u = en.getKey();
                if (tvIsBad(u)) continue;
                if (first == null) {
                    first = u;
                    firstH = en.getValue();
                }
                if (!pref.isEmpty() && hostOf(u).equals(pref)) {
                    cand = u;
                    h = en.getValue();
                    break;
                }
            }
            if (cand == null) {
                cand = first;
                h = firstH;
            }
        }
        if (cand == null) return;
        HashMap<String, String> props = new HashMap<>();
        String ua = null;
        if (h != null) {
            if (h.get("Referer") != null) props.put("Referer", h.get("Referer"));
            if (h.get("Origin") != null) props.put("Origin", h.get("Origin"));
            ua = h.get("User-Agent");
        }
        if (ua == null && web != null) ua = web.getSettings().getUserAgentString();
        if (ua == null) ua = MOBILE_UA;
        tvCommonHeaders(props, cand);
        tvWaitText("Намерих поток, пускам…");
        tvTryUrl(cand, props, ua, tvCapSrc, true);
    }

    // ---- екраните върху видеото: чакане, табела с канала, списък ----

    private FrameLayout tvWait;
    private TextView tvWaitName, tvWaitNow, tvWaitMsg;
    private TvPlate tvWaitPlate;
    private LinearLayout tvWaitChips;
    private TvPlayerBar tvBanner;
    private FrameLayout tvListBox;
    private final Runnable tvBannerHideRun = new Runnable() {
        @Override
        public void run() {
            tvHideBanner();
        }
    };

    private void tvBuildOsd() {
        if (tvWait != null) return;
        // Екран за чакане: лого и име на канала, какво се опитва, и по един етикет за всеки източник.
        tvWait = new FrameLayout(this);
        tvWait.setBackground(TvTheme.background());
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(u(80), 0, u(80), 0);
        tvWaitPlate = new TvPlate(this);
        c.addView(tvWaitPlate, lp(u(300), u(168)));
        tvWaitName = text("", 54, TvTheme.TEXT, tfCondBold, true);
        tvWaitName.setGravity(Gravity.CENTER);
        c.addView(tvWaitName, lpTopW(MP, WC, u(26)));
        tvWaitNow = text("", 24, TvTheme.BLUE_LIGHT, tfMedium, true);
        tvWaitNow.setGravity(Gravity.CENTER);
        c.addView(tvWaitNow, lpTopW(MP, WC, u(4)));
        tvWaitSpin = new ProgressBar(this);
        tvWaitSpin.setIndeterminate(true);
        tvWaitSpin.getIndeterminateDrawable().setColorFilter(TvTheme.FOCUS, PorterDuff.Mode.SRC_IN);
        c.addView(tvWaitSpin, lpTopW(u(56), u(56), u(34)));
        tvWaitMsg = text("", 22, TvTheme.MUTED, tfMedium, false);
        tvWaitMsg.setGravity(Gravity.CENTER);
        tvWaitMsg.setLineSpacing(u(6), 1f);
        c.addView(tvWaitMsg, lpTopW(MP, WC, u(14)));
        tvWaitChips = new LinearLayout(this);
        tvWaitChips.setOrientation(LinearLayout.HORIZONTAL);
        tvWaitChips.setGravity(Gravity.CENTER);
        c.addView(tvWaitChips, lpTopW(MP, WC, u(26)));
        tvWait.addView(c, new FrameLayout.LayoutParams(MP, WC, Gravity.CENTER));
        tvWaitHint = text("", 17, TvTheme.MUTED, tfMedium, true);
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(WC, WC,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        hl.bottomMargin = u(40);
        tvWait.addView(tvWaitHint, hl);
        tvWait.setVisibility(View.GONE);
        nativeLayer.addView(tvWait, new FrameLayout.LayoutParams(MP, MP));

        tvBuildBanner();
        tvListBox = new FrameLayout(this);
        // Списъкът е отляво, а картината остава видима отдясно.
        GradientDrawable shade = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xF70A0E13, 0xF00A0E13, 0xE40A0E13, 0xB00A0E13, 0x5C0A0E13, 0x1A0A0E13, TvTheme.BACKGROUND & 0xFFFFFF});
        View left = new View(this); left.setBackground(shade);
        tvListBox.addView(left, new FrameLayout.LayoutParams(u(1400), MP));
        tvListBox.setVisibility(View.GONE);
        nativeLayer.addView(tvListBox, new FrameLayout.LayoutParams(MP, MP));
    }

    // Долната лента на плеъра: „Сега“, „Следва“ и след ОК бутоните.
    private void tvBuildBanner() {
        View streams = tvBarButton(IC_PULSE, "Потоци", this::tvStreamPicker);
        streams.setOnLongClickListener(v -> { if (tvCur != null) tvChannelMenu(tvCur); return true; });
        View favourite = tvBarButton(IC_STAR, "Любим", () -> {
            if (tvCur == null) return;
            String key = "tvfav:" + tvCur.id;
            prefs.edit().putBoolean(key, !prefs.getBoolean(key, false)).apply(); tvShowBanner(0, null);
        });
        tvStreamControl = (TextView) ((LinearLayout) streams).getChildAt(1);
        tvFavouriteControl = (TextView) ((LinearLayout) favourite).getChildAt(1);
        tvBanner = new TvPlayerBar(this, U, (canvas, edges, radius, name, waiter) -> tvDrawPlate(canvas, edges, radius, name, waiter, false),
                tvBarButton(IC_BARS, "Канали", this::tvShowList), tvBarButton(IC_CLOCK, "Програма", this::tvProgrammeDialog), streams,
                tvBarButton(IC_MONITOR, "Качество", this::tvQualityDialog), favourite, tvBarButton(IC_SLIDERS, "Още", this::tvPlayerSettings));
        tvBanner.setVisibility(View.GONE);
        nativeLayer.addView(tvBanner, new FrameLayout.LayoutParams(MP, MP));
    }

    // Голям бутон от долния ред: иконка и надпис в средата.
    private View tvBarButton(int icon,String label,Runnable action){
        LinearLayout b=new LinearLayout(this);b.setOrientation(LinearLayout.HORIZONTAL);b.setGravity(Gravity.CENTER);b.setPadding(u(10),0,u(10),0);
        b.setFocusable(true);b.setClickable(true);b.setBackground(TvTheme.control(U,false));
        LinearLayout.LayoutParams il=lp(u(24),u(24));il.rightMargin=u(11);b.addView(new IconView(this,icon,TvTheme.BLUE_LIGHT),il);
        TextView t=text(label,21,TvTheme.TEXT,tfCondBold,true);t.setSingleLine(true);b.addView(t);
        b.setContentDescription(label);
        b.setOnClickListener(v->action.run());
        b.setOnFocusChangeListener(TvTheme::focus);
        return b;
    }

    // „Още“ в лентата на плеъра: пауза, управление на канала, всички раздели.
    private void tvPlayerSettings(){
        final TvChan c=tvCur;if(c==null)return;
        LinearLayout card=tvCard(c.name,tvLine());
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout first=tvChoice(null,(tvSite?!tvSitePaused:player!=null && player.getPlayWhenReady())?"Пауза":"Пусни",null,1,()->{tvDialogClose();tvTogglePause();});
        list.addView(first,lp(MP,u(62)));
        int now=tvSrcNowIdx();
        if(now>=0 && now<c.srcs.size() && tvCapturable(c.srcs.get(now)))
            list.addView(tvChoice(null,tvSite?"Мини на нашия плеър":"Мини на плеъра на сайта",null,0,()->{tvDialogClose();tvOtherPlayer();}),lpTopW(MP,u(62),u(10)));
        if(tvSite)list.addView(tvChoice(null,"Курсор",null,0,()->{tvDialogClose();tvPointer(true);}),lpTopW(MP,u(62),u(10)));
        list.addView(tvChoice(null,"Управление на канала",null,0,()->{tvDialogClose();tvChannelMenu(c);}),lpTopW(MP,u(62),u(10)));
        list.addView(tvChoice(null,"Всички раздели",null,0,()->{tvDialogClose();showSectionMenu();}),lpTopW(MP,u(62),u(10)));
        list.addView(tvChoice(null,"Назад",null,0,()->tvDialogClose()),lpTopW(MP,u(62),u(10)));
        card.addView(list,lpTopW(MP,WC,u(24)));
        tvDialogShow(card,640,first);
    }

    private TextView tvFavouriteControl, tvStreamControl;
    private String tvBannerStatus;
    private long tvBannerStatusUntil;

    private void tvFadeIn(View v) {
        if (v == null) return;
        v.animate().cancel();
        if (v.getVisibility() != View.VISIBLE) {
            v.setAlpha(0f);
            v.setVisibility(View.VISIBLE);
        }
        v.animate().alpha(1f).setDuration(180).start();
        if (v == tvBanner) tvClockTick();
    }

    // Часът и предаването в лентата се обновяват в началото на всяка минута, само докато тя се вижда.
    private final Runnable tvClockRun = new Runnable() {
        @Override
        public void run() {
            tvClockTick();
        }
    };

    private void tvClockTick() {
        ui.removeCallbacks(tvClockRun);
        if (tvBanner == null || tvBanner.getVisibility() != View.VISIBLE) return;
        tvBannerRefresh();
        ui.postDelayed(tvClockRun, 60000 - System.currentTimeMillis() % 60000 + 150);
    }

    private void tvFadeOut(final View v) {
        if (v == null || v.getVisibility() != View.VISIBLE) return;
        v.animate().cancel();
        v.animate().alpha(0f).setDuration(260).withEndAction(new Runnable() {
            @Override
            public void run() {
                if (v.getAlpha() < 0.05f) v.setVisibility(View.GONE);
            }
        }).start();
    }

    private void tvHideNow(View v) {
        if (v == null) return;
        v.animate().cancel();
        v.setVisibility(View.GONE);
        v.setAlpha(1f);
    }

    private void tvHideWaitNow() {
        tvHideNow(tvWait);
    }

    private void tvHideBannerNow() {
        tvControlsOpen=false;
        ui.removeCallbacks(tvBannerHideRun);
        tvBannerStatus=null;tvBannerStatusUntil=0;
        tvHideNow(tvBanner);
    }

    private void tvHideListNow() {
        tvHideNow(tvListBox);
        if (tvListBox != null && tvListBox.getChildCount() > 1) tvListBox.removeViewAt(1); // остава само сянката
        tvPlayerGuide = null;
    }

    private boolean tvListShown() {
        return tvListBox != null && tvListBox.getVisibility() == View.VISIBLE;
    }

    // Екранът за чакане: показва се докато каналът не тръгне.
    private void tvWaitShow(TvChan c) {
        tvWait.animate().cancel();
        tvWait.setAlpha(1f);
        tvWait.setVisibility(View.VISIBLE);
        EpgGuide.Event event = tvGuide == null ? null : tvGuide.current(c.name, System.currentTimeMillis());
        tvWaitPlate.setChan(c.name);
        tvWaitName.setText(c.name);
        tvWaitNow.setText(event == null ? "Канал " + (tvChans.indexOf(c) + 1) : event.title + "   ·   " + tvEventTime(event));
        tvFailed = false;
        tvWaitSpin.setVisibility(View.VISIBLE);
        tvWaitMsg.setText("");
        tvWaitMsg.setTextColor(TvTheme.MUTED);
        tvWaitHint.setText("OK  Отвори сайта     ←  Друг поток     →  Друг сайт     Назад  Отказ");
        tvRefreshWait();
    }

    private ProgressBar tvWaitSpin;
    private TextView tvWaitHint;

    private void tvWaitHide() {
        tvFadeOut(tvWait);
    }

    private void tvWaitText(String s) {
        if (tvWaitMsg != null) tvWaitMsg.setText(s);
    }

    // По един етикет за всеки източник: чака, търси или не е тръгнал.
    private void tvRefreshWait() {
        if (tvWaitChips == null || tvCur == null) return;
        tvWaitChips.removeAllViews();
        int n = tvCur.srcs.size();
        int cur = tvStep >= 0 && tvStep < tvPlan.size() ? tvPlan.get(tvStep)[0] : -1;
        int curKind = tvStep >= 0 && tvStep < tvPlan.size() ? tvPlan.get(tvStep)[1] : TV_DIRECT;
        int shown = Math.min(n, 4);
        for (int i = 0; i < shown; i++) {
            boolean has = false, later = false;
            for (int k = 0; k < tvPlan.size(); k++) {
                if (tvPlan.get(k)[0] != i) continue;
                has = true;
                if (k > tvStep) later = true;
            }
            int state;
            String word;
            TvTrouble.Site trouble = tvTrouble.find(tvCur.srcs.get(i).site);
            if (i == cur) {
                state = 1;
                word = curKind == TV_DIRECT ? "пускам" : curKind == TV_PAGE ? "отварям" : "търся";
            } else if (!has) {
                state = 2;
                word = "няма поток";
            } else if (later) {
                state = 0;
                word = "чака";
            } else {
                state = 2;
                word = trouble == null ? "не тръгна" : trouble.word();
            }
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setPadding(u(20), 0, u(22), 0);
            chip.setBackground(TvTheme.panel(u(22), state == 1 ? 0xFF16364F : 0x99182029, 0, 0));
            GradientDrawable dg = new GradientDrawable();
            dg.setShape(GradientDrawable.OVAL);
            dg.setColor(state == 1 ? TvTheme.FOCUS : state == 2 ? TvTheme.FAILURE : TvTheme.MUTED);
            View dot = new View(this);
            dot.setBackground(dg);
            LinearLayout.LayoutParams dl = lp(u(10), u(10));
            dl.rightMargin = u(10);
            chip.addView(dot, dl);
            chip.addView(text(tvCur.srcs.get(i).site + "  ·  " + word, 18,
                    state == 1 ? TvTheme.TEXT : TvTheme.MUTED, tfMedium, true));
            LinearLayout.LayoutParams cl = lp(WC, u(44));
            if (i > 0) cl.leftMargin = u(12);
            tvWaitChips.addView(chip, cl);
        }
        if (n > shown) {
            TextView more = text("+" + (n - shown), 18, TvTheme.MUTED, tfMedium, true);
            LinearLayout.LayoutParams ml = lp(WC, u(44));
            ml.leftMargin = u(12);
            more.setGravity(Gravity.CENTER);
            tvWaitChips.addView(more, ml);
        }
    }

    // Лентата с канала и предаването. hideMs = 0: остава, докато не бъде скрита.
    private void tvShowBanner(long hideMs, String status) {
        if (tvBanner == null || tvCur == null) return;
        if (tvControlsOpen) hideMs = 0;
        tvBannerStatus = status;
        tvBannerStatusUntil = status == null ? 0 : hideMs > 0 ? SystemClock.uptimeMillis() + hideMs : Long.MAX_VALUE;
        tvBannerRefresh();
        tvFadeIn(tvBanner);
        ui.removeCallbacks(tvBannerHideRun);
        if (hideMs > 0) ui.postDelayed(tvBannerHideRun, hideMs);
    }

    private void tvBannerRefresh() {
        TvChan c = tvZapIdx >= 0 && tvZapIdx < tvChans.size() ? tvChans.get(tvZapIdx) : tvCur;
        if (c == null) return;
        if (tvBannerStatus != null && SystemClock.uptimeMillis() >= tvBannerStatusUntil) tvBannerStatus = null;
        long now = System.currentTimeMillis();
        EpgGuide.Event event = tvGuide == null ? null : tvGuide.current(c.name, now), next = null;
        if (tvGuide != null) for (EpgGuide.Event e : tvGuide.forChannel(c.name, now)) if (e.start > now) { next = e; break; }
        boolean favourite = prefs.getBoolean("tvfav:" + c.id, false);
        tvBanner.show(tvChans.indexOf(c) + 1, c.name, favourite, event, next, now);
        String line = tvBannerStatus != null ? tvBannerStatus : tvControlsOpen ? tvLine() : "";
        tvBanner.setStatus(line, line.startsWith("Не намерих") || line.contains("не тръгна") || line.startsWith("Няма") ? TvTheme.WARNING
                : line.startsWith("Нов поток") || line.startsWith("Добавих") ? TvTheme.PLAYING : TvTheme.BLUE_LIGHT);
        tvBanner.setControls(tvControlsOpen);
        tvFavouriteControl.setText(favourite ? "В любими" : "Любим");
        tvFavouriteControl.setTextColor(favourite ? TvTheme.WARNING : TvTheme.TEXT);
        int count = tvSite ? 0 : tvStreamCount();
        tvStreamControl.setText(count > 1 ? "Потоци " + (tvStreamNowIdx() + 1) + "/" + count : "Потоци");
    }

    private void tvShowControls() {
        tvControlsOpen = true;
        tvShowBanner(0, null);
        tvBanner.focusFirst();
        tvControlsKeep();
    }

    // Бутоните се скриват сами, когато известно време не се натиска нищо.
    private void tvControlsKeep() {
        ui.removeCallbacks(tvBannerHideRun);
        ui.postDelayed(tvBannerHideRun, 12000);
    }

    private void tvHideBanner() {
        if (tvControlsOpen && (tvDialog != null && tvDialog.isShowing() || streamDialog != null && streamDialog.isShowing() || cover != null)) { tvControlsKeep(); return; }
        if (tvControlsOpen) tvFocusVideo();
        tvControlsOpen = false;
        ui.removeCallbacks(tvBannerHideRun);
        tvFadeOut(tvBanner);
    }

    private void tvFocusVideo() {
        nativeLayer.setFocusableInTouchMode(true);
        nativeLayer.requestFocusFromTouch();
    }

    // Смяна на канала със стрелките: табелата показва избрания веднага, а пускането
    // започва, когато спреш да натискаш.
    private void tvZap(int dir) {
        int n = tvChans.size();
        if (n < 2 || tvCur == null) {
            tvShowBanner(2500, "Няма друг канал");
            return;
        }
        int base = tvZapIdx >= 0 ? tvZapIdx : tvChans.indexOf(tvCur);
        tvZapIdx = ((base + dir) % n + n) % n;
        TvChan t = tvChans.get(tvZapIdx);
        tvBannerStatus=t.srcs.get(0).site+" · сайт 1 от "+t.srcs.size();tvBannerStatusUntil=SystemClock.uptimeMillis()+2500;
        tvBannerRefresh();
        tvFadeIn(tvBanner);
        ui.removeCallbacks(tvBannerHideRun);
        ui.removeCallbacks(tvZapGo);
        ui.postDelayed(tvZapGo, 320);
    }

    private final Runnable tvZapGo = new Runnable() {
        @Override
        public void run() {
            if (!tvMode || tvZapIdx < 0 || tvZapIdx >= tvChans.size()) return;
            TvChan t = tvChans.get(tvZapIdx);
            tvZapIdx = -1;
            if (t == tvCur && tvPlaying) {
                // Върнал си се на същия канал: не се пуска наново.
                tvShowBanner(3000, null);
                return;
            }
            tvTuneUser(t, -1);
        }
    };

    // Ляво и дясно: същият канал от друг сайт.
    private void tvSwitchSource(int dir) {
        TvChan c = tvCur;
        if (c == null) return;
        int n = c.srcs.size();
        if (n < 2) {
            tvShowBanner(2500, "Каналът има само един източник");
            return;
        }
        int next = ((tvSrcNowIdx() + dir) % n + n) % n;
        tvTuneUser(c, next);
    }

    private void tvTogglePause() {
        if (tvSite) {
            if (!tvSitePlayer.pause(!tvSitePaused)) {
                tvShowBanner(2500, "Този сайт не позволява пауза оттук");
                return;
            }
            tvSitePaused = !tvSitePaused;
            tvSiteOkAt = SystemClock.uptimeMillis();
            tvShowBanner(2500, tvSitePaused ? "❚❚  Пауза" : "▶  Пуснато");
            return;
        }
        if (player == null || !tvPlaying) return;
        boolean play = !player.getPlayWhenReady();
        player.setPlayWhenReady(play);
        tvShowBanner(2500, play ? "▶  Пуснато" : "❚❚  Пауза");
    }

    // Меню „Потоци“: вляво сайтовете на канала, вдясно основният и резервните потоци на избрания.
    private void tvStreamPicker(){
        final TvChan channel=tvCur;
        if(channel==null || channel.srcs.isEmpty())return;
        if(streamDialog!=null && streamDialog.isShowing())streamDialog.dismiss();
        final int[] selected={Math.max(0,Math.min(tvSrcNowIdx(),channel.srcs.size()-1))};
        final ArrayList<View> siteViews=new ArrayList<>();
        final View[] preferred={null};
        final View[] firstAction={null};
        final LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(u(40),u(30),u(40),u(26));panel.setClipChildren(false);panel.setClipToPadding(false);
        panel.setBackground(TvTheme.panel(u(18),0xFF141C25,0,0));
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text("Потоци",36,TvTheme.TEXT,tfCondBold,true));
        LinearLayout.LayoutParams of=new LinearLayout.LayoutParams(0,WC,1f);of.leftMargin=u(20);
        top.addView(text(channel.name,26,TvTheme.BLUE_LIGHT,tfCondBold,true),of);
        boolean onAir=tvMode && tvPlaying && tvCur==channel;
        top.addView(text(onAir?"●  На живо":"●  Не върви",20,onAir?TvTheme.PLAYING:TvTheme.WARNING,tfCondBold,true));
        panel.addView(top,lp(MP,WC));
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout sitesPanel=new LinearLayout(this);sitesPanel.setOrientation(LinearLayout.VERTICAL);
        final int edge=u(16);body.setClipChildren(false);
        LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(u(310)+2*edge,MP);sl.leftMargin=sl.topMargin=sl.rightMargin=sl.bottomMargin=-edge;
        body.addView(TvTheme.scroll(this,sitesPanel,edge),sl);
        final LinearLayout right=new LinearLayout(this);right.setOrientation(LinearLayout.VERTICAL);right.setClipChildren(false);
        LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(0,MP,1f);rl.leftMargin=u(34);body.addView(right,rl);
        panel.addView(body,lpTopW(MP,u(500),u(24)));
        final Runnable[] fill={null};
        final Runnable paintSites=()->{
            for(int j=0;j<siteViews.size();j++)siteViews.get(j).setBackground(TvTheme.control(U,j==selected[0]));
        };
        fill[0]=()->{
            right.removeAllViews();preferred[0]=null;firstAction[0]=null;
            final int si=selected[0];
            final TvSrc source=channel.srcs.get(si);
            boolean here=tvMode && tvPlaying && tvCur==channel && tvSrcNowIdx()==si;
            LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(text(source.site,34,TvTheme.TEXT,tfCondBold,true),new LinearLayout.LayoutParams(0,WC,1f));
            if(here){TextView badge=text("Активен сайт",18,TvTheme.PLAYING,tfCondBold,true);badge.setPadding(u(14),u(6),u(14),u(6));badge.setBackground(TvTheme.panel(u(8),0x3327D3A0,0,0));head.addView(badge,lp(WC,WC));}
            right.addView(head,lp(MP,WC));
            String last=source.ok>0?"Последно успешно гледане: "+android.text.format.DateFormat.format("dd.MM.yyyy HH:mm",source.ok):"Последно успешно гледане: няма данни";
            right.addView(text(last,19,TvTheme.MUTED,tfMedium,true),lpTopW(MP,WC,u(8)));
            LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);
            int count=0;
            for(int k=-1;k<source.alts.size();k++){
                final int streamIndex=k;
                String url=k<0?source.stream:source.alts.get(k)[0];
                if(url==null || url.trim().isEmpty())continue;
                int failures=k<0?Math.max(0,source.fails):Math.max(0,tvAltFails(source.alts.get(k)));
                boolean active=tvStreamActive(channel,si,k);
                String status;int color;
                if(active){status="Възпроизвежда се";color=TvTheme.PLAYING;}
                else if(failures>0){status=failures==1?"1 неуспех":failures+" неуспеха";color=TvTheme.FAILURE;}
                else if(tvSessBad.contains(url)){status="Прекъсна сега";color=TvTheme.WARNING;}
                else{status="Непроверен";color=TvTheme.MUTED;}
                LinearLayout row=tvStreamRow(k<0?"Основен поток":"Резервен поток "+(k+1),hostOf(url),status,color,active,
                        ()->{if(streamDialog!=null)streamDialog.dismiss();tvTuneStream(channel,si,streamIndex);},
                        ()->{if(streamDialog!=null)streamDialog.dismiss();tvStreamMenu(channel,si,streamIndex);});
                row.setOnKeyListener((v,key,event)->{
                    if(event.getAction()==KeyEvent.ACTION_DOWN && key==KeyEvent.KEYCODE_DPAD_LEFT)return siteViews.get(selected[0]).requestFocus();
                    return false;
                });
                rows.addView(row,lpTopW(MP,WC,u(count==0?0:10)));
                if(preferred[0]==null || active)preferred[0]=row;
                count++;
            }
            if(count==0){
                LinearLayout empty=new LinearLayout(this);empty.setOrientation(LinearLayout.VERTICAL);empty.setPadding(u(26),u(22),u(26),u(22));
                empty.setBackground(TvTheme.panel(u(12),0xFF1A232D,0,0));
                empty.addView(text("Без записан поток",26,TvTheme.TEXT,tfCondBold,true));
                empty.addView(text("Добави адрес или потърси от сайта.",20,TvTheme.MUTED,tfMedium,false),lpTopW(MP,WC,u(10)));
                rows.addView(empty,lp(MP,WC));
            }
            if(tvCapturable(source)){
                boolean active=here && tvSite;
                String status=active?"Възпроизвежда се":source.own==1?"Винаги":source.own==2?"Изключен":tvOwn(source)?"Пръв":"";
                LinearLayout row=tvStreamRow("Плеърът на сайта","Страницата остава отворена, както на компютъра",status,active?TvTheme.PLAYING:TvTheme.MUTED,active,
                        ()->{if(streamDialog!=null)streamDialog.dismiss();tvTunePage(channel,si);},
                        ()->{if(streamDialog!=null)streamDialog.dismiss();tvOwnMenu(channel,si);});
                row.setOnKeyListener((v,key,event)->{
                    if(event.getAction()==KeyEvent.ACTION_DOWN && key==KeyEvent.KEYCODE_DPAD_LEFT)return siteViews.get(selected[0]).requestFocus();
                    return false;
                });
                rows.addView(row,lpTopW(MP,WC,u(10)));
                if(preferred[0]==null || active)preferred[0]=row;
            }
            LinearLayout.LayoutParams svl=new LinearLayout.LayoutParams(MP,0,1f);svl.topMargin=u(18)-edge;svl.leftMargin=svl.rightMargin=-edge;
            right.addView(TvTheme.scroll(this,rows,edge),svl);
            LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER_VERTICAL);actions.setClipChildren(false);
            View add=tvBarButton(IC_PLUS,"Добави поток",()->{if(streamDialog!=null)streamDialog.dismiss();tvAddStreamDialog(channel,si,()->tvStreamPicker());});
            View more=tvBarButton(IC_REFRESH,"Намери още",()->{
                if(streamDialog!=null)streamDialog.dismiss();
                if(tvMode && tvCur==channel && tvSrcNowIdx()==si && tvPlaying)tvMoreStart(false);
                else{tvMoreChan=channel;tvTuneUser(channel,si);}
            });
            ArrayList<View> bar=new ArrayList<>();bar.add(add);bar.add(more);
            if(source.page!=null && (source.page.startsWith("https://") || source.page.startsWith("http://"))){
                bar.add(tvBarButton(IC_MONITOR,"Отвори сайт",()->{
                    if(streamDialog!=null)streamDialog.dismiss();
                    tvOpenSite(new String[]{source.site,source.page,source.mode,"Телевизия"});
                }));
            }
            for(int j=0;j<bar.size();j++){
                View b=bar.get(j);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(0,u(58),1f);if(j>0)bl.leftMargin=u(12);actions.addView(b,bl);
                if(j==0){
                    firstAction[0]=b;
                    b.setOnKeyListener((v,key,event)->{
                        if(event.getAction()==KeyEvent.ACTION_DOWN && key==KeyEvent.KEYCODE_DPAD_LEFT)return siteViews.get(selected[0]).requestFocus();
                        return false;
                    });
                }
            }
            right.addView(actions,lpTopW(MP,u(58),u(16)));
        };
        for(int i=0;i<channel.srcs.size();i++){
            final int idx=i;
            TvSrc s=channel.srcs.get(i);
            int cnt=(s.stream!=null && !s.stream.isEmpty()?1:0)+s.alts.size();
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(u(22),u(13),u(22),u(13));
            card.setFocusable(true);card.setFocusableInTouchMode(true);card.setClickable(true);
            card.addView(text(s.site,25,TvTheme.TEXT,tfCondBold,true));
            int note=cnt==0?TvTheme.WARNING:TvTheme.MUTED;
            card.addView(TvTheme.soft(text(cnt==0?"Без записан поток":cnt==1?"1 поток":cnt+" потока",19,note,tfMedium,true),note),lpTopW(MP,WC,u(4)));
            card.setOnFocusChangeListener((v,has)->{
                if(has && selected[0]!=idx){selected[0]=idx;paintSites.run();fill[0].run();}
            });
            card.setOnClickListener(v->{View t=preferred[0]!=null?preferred[0]:firstAction[0];if(t!=null)t.requestFocus();});
            card.setOnKeyListener((v,key,event)->{
                if(event.getAction()==KeyEvent.ACTION_DOWN && key==KeyEvent.KEYCODE_DPAD_RIGHT){
                    View t=preferred[0]!=null?preferred[0]:firstAction[0];
                    return t!=null && t.requestFocus();
                }
                return false;
            });
            siteViews.add(card);
            sitesPanel.addView(card,lpTopW(MP,WC,u(i==0?0:10)));
        }
        paintSites.run();
        fill[0].run();
        panel.addView(text("OK  Избор      ◀ ▶  Смяна на панел      Задръж OK  Управление      Назад  Затвори",18,TvTheme.MUTED,tfMedium,true),lpTopW(MP,WC,u(18)));
        final Dialog dialog=new Dialog(this);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);dialog.setContentView(panel);
        streamDialog=dialog;
        dialog.setOnDismissListener(d->{if(streamDialog==dialog)streamDialog=null;hideSystemBars();});
        dialog.show();
        if(dialog.getWindow()!=null){
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            int screenWidth=getResources().getDisplayMetrics().widthPixels;
            dialog.getWindow().setLayout(Math.min(u(1180),screenWidth-u(40)),WC);
        }
        siteViews.get(selected[0]).requestFocus();
    }

    // Кога каналът да върви в плеъра на сайта (задържане на OK върху реда му).
    private void tvOwnMenu(final TvChan c,final int i){
        final TvSrc s=c.srcs.get(i);
        LinearLayout card=tvCard("Плеърът на сайта",c.name+"  ·  "+s.site);
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);
        String[] names={"Когато нашият не може","Винаги","Никога"};View first=null;
        for(int k=0;k<names.length;k++){
            final int own=k;
            LinearLayout row=tvChoice(null,names[k],s.own==k?"● избрано":null,s.own==k?1:0,()->{
                s.own=own;tvSave();tvDialogClose();
                if(tvMode && tvCur==c)tvStreamPicker();
            });
            list.addView(row,lpTopW(MP,u(62),u(k==0?0:10)));
            if(s.own==k)first=row;
        }
        card.addView(list,lpTopW(MP,WC,u(24)));
        tvDialogShow(card,700,first);
    }

    // Ред с поток: име, хост и състояние вдясно. OK пуска, задържане на OK показва подробности.
    private LinearLayout tvStreamRow(String title,String host,String status,int statusColor,boolean active,Runnable onPlay,Runnable onDetails){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(u(24),u(14),u(24),u(14));row.setMinimumHeight(u(88));
        row.setFocusable(true);row.setFocusableInTouchMode(true);row.setClickable(true);row.setLongClickable(true);
        row.setBackground(TvTheme.control(U,false));
        LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);line.setDuplicateParentStateEnabled(true);
        line.addView(text((active?"▶   ":"")+title,25,TvTheme.TEXT,tfCondBold,true),new LinearLayout.LayoutParams(0,WC,1f));
        line.addView(TvTheme.soft(text(status,20,statusColor,tfMedium,true),statusColor),lp(WC,WC));
        row.addView(line,lp(MP,WC));
        row.addView(TvTheme.soft(text(host,20,TvTheme.MUTED,tfMedium,true),TvTheme.MUTED),lpTopW(MP,WC,u(6)));
        row.setContentDescription(title+". "+host+". "+status+". OK за гледане. Задръж OK за подробности.");
        row.setOnClickListener(v->onPlay.run());
        row.setOnLongClickListener(v->{onDetails.run();return true;});
        return row;
    }

    // Обикновен бутон с текст за прозорчетата. style: 0 обикновен, 1 главен (син), 2 опасен.
    private TextView tvTextButton(String label,int style,Runnable action){
        TextView b=TvTheme.tint(text(label,23,TvTheme.TEXT,tfCondBold,true),style==2?TvTheme.FAILURE:TvTheme.TEXT);
        b.setGravity(Gravity.CENTER);b.setPadding(u(26),0,u(26),0);b.setFocusable(true);b.setFocusableInTouchMode(true);b.setClickable(true);
        b.setBackground(style==1?TvTheme.control(U,true):style==2?TvTheme.tinted(U,0x26FF6576,0x66FF6576):TvTheme.control(U,false));
        b.setOnClickListener(v->action.run());
        return b;
    }

    // Списъкът на каналите върху видеото: отляво, за да се вижда картината. ← показва само любимите.
    private boolean tvListFavourites;
    private void tvShowList() {
        if (tvChans.isEmpty() || tvListBox == null || !tvMode) return;
        tvHideBannerNow(); ui.removeCallbacks(tvZapGo); tvZapIdx = -1;
        tvHideListNow();
        ArrayList<TvGuidePanel.Channel> all = guideChannels(false), favourites = new ArrayList<>();
        for (TvGuidePanel.Channel c : all) if (c.favourite) favourites.add(c);
        if (favourites.isEmpty()) tvListFavourites = false;
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setClipChildren(false); content.setClipToPadding(false);
        content.setPadding(u(34), u(30), u(34), u(26));
        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(u(20), 0, 0, 0);
        header.addView(text(tvListFavourites ? "★  Любими" : "Канали", 34, TvTheme.TEXT, tfCondBold, true));
        LinearLayout.LayoutParams other = lp(WC, WC); other.leftMargin = u(26);
        if (!favourites.isEmpty()) header.addView(text(tvListFavourites ? "←  Всички" : "←  Любими", 21, TvTheme.MUTED, tfMedium, true), other);
        content.addView(header, lp(MP, u(52)));
        tvPlayerGuide = newGuide(true);
        tvPlayerGuide.setChannels(tvListFavourites ? favourites : all, tvCur == null ? null : tvCur.id);
        tvPlayerGuide.setGuide(tvGuide, tvEpgError);
        if (tvCur != null) tvPlayerGuide.setPlaying(tvCur.id);
        LinearLayout.LayoutParams panel = new LinearLayout.LayoutParams(MP, 0, 1f); panel.topMargin = u(10); content.addView(tvPlayerGuide, panel);
        TextView hint = text("OK  Гледай     →  Подробности     0–9  Номер     Назад  Затвори", 17, TvTheme.MUTED, tfMedium, true);
        hint.setPadding(u(20), 0, 0, 0); content.addView(hint, lpTopW(MP, WC, u(12)));
        tvListBox.addView(content, new FrameLayout.LayoutParams(MP, MP));
        tvListBox.setAlpha(1f); tvListBox.setVisibility(View.VISIBLE); tvListBox.bringToFront();
        tvPlayerGuide.focusChannels();
        minuteTick();
    }

    private final ChannelNumberInput tvNumberInput = new ChannelNumberInput();
    private ChannelNumberOverlay tvNumberOverlay;
    private int tvNumberSwallow = -1;
    private final Runnable tvNumberHide = () -> {
        if (tvNumberOverlay != null) tvNumberOverlay.setVisibility(View.GONE);
    };
    private final Runnable tvNumberCommit = () -> {
        if (!tvNumberContext() || !tvNumberInput.pending()) { tvCancelNumberEntry(); return; }
        long remaining = tvNumberInput.remainingMs(SystemClock.uptimeMillis());
        if (remaining > 0) { ui.postDelayed(this.tvNumberCommit, remaining); return; }
        tvConfirmNumberEntry();
    };

    private boolean tvNumberContext() {
        if (getCurrentFocus() instanceof EditText || (tvDialog != null && tvDialog.isShowing())
                || (streamDialog != null && streamDialog.isShowing())) return false;
        return !isFinishing() && hasWindowFocus() && (tvMode || tvPanelShown()
                || (appSection == SECTION_HOME && web == null && !nativeActive()
                && menuHolder != null && menuHolder.isShown()));
    }

    private void tvCancelNumberEntry() {
        tvNumberInput.clear();
        ui.removeCallbacks(tvNumberCommit);
        ui.removeCallbacks(tvNumberHide);
        if (tvNumberOverlay != null) tvNumberOverlay.setVisibility(View.GONE);
    }

    private void tvPreviewNumberEntry() {
        if (tvNumberOverlay == null) {
            tvNumberOverlay = new ChannelNumberOverlay(this, U);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(u(450), WC, Gravity.TOP | Gravity.END);
            lp.topMargin = u(116); lp.rightMargin = u(54);
            root.addView(tvNumberOverlay, lp);
        }
        int index = tvNumberInput.channelIndex(tvChans.size());
        tvNumberOverlay.show(tvNumberInput.digits(), index < 0 ? null : tvChans.get(index).name);
        tvNumberOverlay.bringToFront();
    }

    private void tvConfirmNumberEntry() {
        String digits = tvNumberInput.digits();
        int index = tvNumberInput.commit(tvChans.size());
        ui.removeCallbacks(tvNumberCommit);
        if (index < 0) {
            if (tvNumberOverlay != null) tvNumberOverlay.show(digits, null);
            ui.postDelayed(tvNumberHide, 1200);
            return;
        }
        TvChan channel = tvChans.get(index);
        tvCancelNumberEntry();
        if (tvMode && channel == tvCur && tvPlaying) {
            closeCover(); tvHideListNow(); tvHideBannerNow();
            tvFocusVideo();
            tvShowBanner(2500, null);
        } else tvTuneUser(channel, -1);
    }

    private boolean tvNumberKey(KeyEvent event) {
        int code = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (code == tvNumberSwallow) {
            if (down && event.getRepeatCount() == 0) tvNumberSwallow = -1;
            else { if (event.getAction() == KeyEvent.ACTION_UP) tvNumberSwallow = -1; return true; }
        }
        if (!tvNumberContext()) { tvCancelNumberEntry(); return false; }
        int digit = ChannelNumberInput.digitForKeyCode(code);
        if (digit >= 0) {
            if (down && event.getRepeatCount() == 0 && !event.isCanceled()) {
                tvLoad();
                if (tvNumberInput.append(digit, tvChans.size(), SystemClock.uptimeMillis())) {
                    ui.removeCallbacks(tvZapGo); tvZapIdx = -1;
                    ui.removeCallbacks(tvNumberCommit); ui.removeCallbacks(tvNumberHide);
                    tvPreviewNumberEntry();
                    ui.postDelayed(tvNumberCommit, ChannelNumberInput.TIMEOUT_MS);
                }
            }
            return true;
        }
        if (!tvNumberInput.pending()) return false;
        boolean confirm = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
        if (confirm || code == KeyEvent.KEYCODE_BACK) {
            if (down && event.getRepeatCount() == 0) {
                tvNumberSwallow = code;
                if (confirm) tvConfirmNumberEntry(); else tvCancelNumberEntry();
            }
            return true;
        }
        if (down && code != KeyEvent.KEYCODE_VOLUME_UP && code != KeyEvent.KEYCODE_VOLUME_DOWN
                && code != KeyEvent.KEYCODE_VOLUME_MUTE) tvCancelNumberEntry();
        return false;
    }

    // Клавиши, докато се гледа канал (списъкът върху видеото сам си взима стрелките и OK).
    private boolean tvKey(KeyEvent e) {
        int code = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        // Задържане на OK: избор на качество.
        if (down && !tvFailed && e.getRepeatCount() == 10 && (code == KeyEvent.KEYCODE_DPAD_CENTER
                || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER)) {
            tvHideListNow();
            tvQualityDialog();
            return true;
        }
        if (tvListShown()) return super.dispatchKeyEvent(e);
        if (tvControlsOpen && (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT || code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
                || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER)) {
            tvControlsKeep();
            return super.dispatchKeyEvent(e);
        }
        // Звукът се оправя от системата.
        if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN
                || code == KeyEvent.KEYCODE_VOLUME_MUTE) {
            return super.dispatchKeyEvent(e);
        }
        if (!down) return true;
        int rep = e.getRepeatCount();
        boolean okKey = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_CHANNEL_UP:
            case KeyEvent.KEYCODE_MEDIA_NEXT:
            case KeyEvent.KEYCODE_PAGE_UP:
                if (rep == 0 || rep % 5 == 0) tvZap(1);
                break;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_CHANNEL_DOWN:
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
            case KeyEvent.KEYCODE_PAGE_DOWN:
                if (rep == 0 || rep % 5 == 0) tvZap(-1);
                break;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (rep == 0 && tvFailed) tvGiveUp();
                else if (rep == 0) tvSwitchStream(1);
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (rep == 0) tvSwitchSource(1);
                break;
            case KeyEvent.KEYCODE_MENU:
                if (rep == 0) tvShowList();
                break;
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_PLAY:
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
                if (rep == 0) tvTogglePause();
                break;
            default:
                if (okKey && rep == 0) {
                    if (tvFailed) {
                        tvTuneUser(tvCur, tvFirstSrc);
                    } else if (!tvPlaying && tvWait != null && tvWait.getVisibility() == View.VISIBLE) {
                        // Чака се дълго: OK отваря самия сайт, там каналът може да се пусне на ръка.
                        if (tvCapturing && tvCapSrc >= 0) tvFirstSrc = tvCapSrc;
                        tvGiveUp();
                    } else {
                        tvShowControls();
                    }
                }
                break;
        }
        return true;
    }

    // ---- готов списък канали, проверка на линковете, неработещи ----

    // Име = линк1, линк2 ... (gledaitv.fan, gledaitv.live, iptv-bg.com, seirsanduk, bgnow.tv)
    private static final String TV_LIST = ""
        + "БНТ 1 = https://www.gledaitv.fan/bnt-1-live-tv.html, https://www.gledaitv.live/watch-tv/64/bnt-1-online, https://iptv-bg.com/bnt-1-online/, https://www.seirsanduk.online/hd-bnt-1-hd-online, https://www.bgnow.tv/en/watch/bnt-1/\n"
        + "БНТ 2 = https://www.gledaitv.fan/bnt-2-live-tv.html, https://www.gledaitv.live/watch-tv/63/bnt-2-online, https://iptv-bg.com/bnt-2-online/, https://www.seirsanduk.online/bnt-2-online, https://www.bgnow.tv/en/watch/bnt-2/\n"
        + "БНТ 3 = https://www.gledaitv.fan/bnt-3-live-tv.html, https://www.gledaitv.live/watch-tv/62/bnt-3-online, https://iptv-bg.com/bnt-3-online/, https://www.seirsanduk.online/hd-bnt-3-hd-online, https://www.bgnow.tv/en/watch/bnt-3/\n"
        + "БНТ 4 = https://www.gledaitv.fan/bnt-4-live-tv.html, https://www.gledaitv.live/watch-tv/42/bnt-4-online, https://iptv-bg.com/bnt-4-online/, https://www.seirsanduk.online/bnt-4-online, https://www.bgnow.tv/en/watch/bnt-4/\n"
        + "bTV = https://www.gledaitv.fan/btv-live-tv.html, https://www.gledaitv.live/watch-tv/61/btv-online, https://iptv-bg.com/btv/, https://www.seirsanduk.online/hd-btv-hd-online, https://www.bgnow.tv/en/watch/btv/\n"
        + "Nova = https://www.gledaitv.fan/nova-live-tv.html, https://www.gledaitv.live/watch-tv/60/nova-tv-online, https://iptv-bg.com/nova-tv-online/, https://www.seirsanduk.online/hd-nova-tv-hd-online, https://www.bgnow.tv/en/watch/nova/\n"
        + "Diema = https://www.gledaitv.fan/diema-live-tv.html, https://www.gledaitv.live/watch-tv/52/diema-online, https://iptv-bg.com/diema-online/, https://www.seirsanduk.online/hd-diema-hd-online, https://www.bgnow.tv/en/watch/diema/\n"
        + "Diema Family = https://www.gledaitv.fan/diema-family-live-tv.html, https://www.gledaitv.live/watch-tv/51/diema-family-online, https://iptv-bg.com/diema-family-online/, https://www.seirsanduk.online/hd-diema-family-hd-online, https://www.bgnow.tv/en/watch/diema-family/\n"
        + "Kino Nova = https://www.gledaitv.fan/kino-nova-live-tv.html, https://www.gledaitv.live/watch-tv/44/kino-nova-online, https://iptv-bg.com/kino-nova-online/, https://www.seirsanduk.online/hd-kino-nova-hd-online, https://www.bgnow.tv/en/watch/kino-nova/\n"
        + "City TV = https://www.gledaitv.fan/city-tv-live-tv.html, https://www.gledaitv.live/watch-tv/41/city-tv-online, https://iptv-bg.com/city-tv-online/, https://www.seirsanduk.online/city-tv-online, https://www.bgnow.tv/en/watch/city-tv/\n"
        + "Bulgaria On Air = https://www.gledaitv.fan/bulgaria-on-air-live-tv.html, https://www.gledaitv.live/watch-tv/79/bulgaria-on-air, https://iptv-bg.com/bg-on-air-online/, https://www.seirsanduk.online/bulgaria-on-air-online, https://www.bgnow.tv/en/watch/bulgaria-on-air/\n"
        + "Bulgaria On Air TV = https://www.gledaitv.fan/bulgaria-on-air-tv-live-tv.html\n"
        + "Kanal 3 = https://www.gledaitv.fan/kanal-3-live-tv.html, https://iptv-bg.com/kanal-3-online/, https://www.seirsanduk.online/kanal-3-online, https://www.bgnow.tv/en/watch/kanal-3/\n"
        + "Evrokom = https://www.gledaitv.fan/evrokom-live-tv.html, https://www.gledaitv.live/watch-tv/80/eurocom-online, https://iptv-bg.com/evrokom-online/, https://www.seirsanduk.online/evrokom-online\n"
        + "Balkanika TV = https://www.gledaitv.fan/balkanika-tv-live-tv.html, https://www.gledaitv.live/watch-tv/73/balkanika-tv-online, https://iptv-bg.com/balkanika-online/, https://www.bgnow.tv/en/watch/balkanika-tv/\n"
        + "FEN TV = https://www.gledaitv.fan/fen-tv-live-tv.html, https://www.gledaitv.live/watch-tv/74/fen-tv-online, https://iptv-bg.com/fen-tv-online/, https://www.bgnow.tv/en/watch/fen-tv/\n"
        + "Kanal 0 = https://www.gledaitv.fan/kanal-0-live-tv.html\n"
        + "Agro = https://www.gledaitv.fan/agro-live-tv.html\n"
        + "TVN = https://www.gledaitv.fan/tvn-live-tv.html\n"
        + "Skat TV = https://iptv-bg.com/skat-tv-online/, https://www.seirsanduk.online/skat-online\n"
        + "TV Evropa = https://iptv-bg.com/tv-evropa-online/\n"
        + "BIT = https://iptv-bg.com/bit-online/\n"
        + "Alfa TV = https://iptv-bg.com/alfa-tv-online/\n"
        + "Bulgaria 24 = https://www.gledaitv.fan/bulgaria-24-live-tv.html\n"
        + "BFM = https://www.gledaitv.fan/bfm-live-tv.html\n"
        + "France 24 = https://www.gledaitv.fan/france-24-live-tv.html\n"
        + "Deutsche Welle = https://www.gledaitv.fan/deutsche-welle-live-tv.html\n"
        + "Bloomberg = https://iptv-bg.com/bloomberg-online/, https://www.seirsanduk.online/bloomberg-tv-online\n"
        + "Russia Today = https://iptv-bg.com/russia-today-online/\n"
        + "Euronews Bulgaria = https://www.seirsanduk.online/hd-euronews-bulgaria-hd-online\n"
        + "Nova News = https://www.seirsanduk.online/hd-nova-news-hd-online, https://www.bgnow.tv/en/watch/nova-news/\n"
        + "TRT Haber = https://www.bgnow.tv/en/watch/trt-haber/\n"
        + "Habertürk TV = https://www.bgnow.tv/en/watch/haberturk-tv/\n"
        + "CNN Türk = https://www.bgnow.tv/en/watch/cnn-turk/\n"
        + "NTV = https://www.bgnow.tv/en/watch/ntv/\n"
        + "Diema Sport = https://www.gledaitv.fan/diema-sport-live-tv.html, https://www.gledaitv.live/watch-tv/13/diema-sport-online, https://iptv-bg.com/diema-sport-online/, https://www.seirsanduk.online/hd-diema-sport-hd-online\n"
        + "Diema Sport 2 = https://www.gledaitv.fan/diema-sport-2-live-tv.html, https://www.gledaitv.live/watch-tv/12/diema-sport-2-online, https://iptv-bg.com/diema-sport-2-online/, https://www.seirsanduk.online/hd-diema-sport-2-hd-online\n"
        + "Diema Sport 3 = https://www.gledaitv.fan/diema-sport-3-live-tv.html, https://www.gledaitv.live/watch-tv/38/diema-sport-3-online, https://iptv-bg.com/diema-sport-3-online/, https://www.seirsanduk.online/hd-diema-sport-3-hd-online\n"
        + "Nova Sport = https://www.gledaitv.fan/nova-sport-live-tv.html, https://www.gledaitv.live/watch-tv/32/nova-sport-online, https://iptv-bg.com/nova-sport-online/, https://www.seirsanduk.online/hd-nova-sport-hd-online, https://www.bgnow.tv/en/watch/nova-sport/\n"
        + "Max Sport 1 = https://www.gledaitv.fan/max-sport-1-live-tv.html, https://www.gledaitv.live/watch-tv/9/max-sport-bg-1-online, https://iptv-bg.com/max-sport-1-online/, https://www.seirsanduk.online/hd-max-sport-1-hd-online\n"
        + "Max Sport 2 = https://www.gledaitv.fan/max-sport-2-live-tv.html, https://www.gledaitv.live/watch-tv/10/max-sport-2-bg-online, https://iptv-bg.com/max-sport-2-online/, https://www.seirsanduk.online/hd-max-sport-2-hd-online\n"
        + "Max Sport 3 = https://www.gledaitv.fan/max-sport-3-live-tv.html, https://www.gledaitv.live/watch-tv/11/max-sport-3-bg-online, https://iptv-bg.com/max-sport-3-online/, https://www.seirsanduk.online/hd-max-sport-3-hd-online\n"
        + "Max Sport 4 = https://www.gledaitv.fan/max-sport-4-live-tv.html, https://www.gledaitv.live/watch-tv/65/max-sport-4-bg-online, https://iptv-bg.com/max-sport-4-online/, https://www.seirsanduk.online/hd-max-sport-4-hd-online\n"
        + "Eurosport 1 BG = https://www.gledaitv.fan/eurosport-1-bg-live-tv.html, https://www.gledaitv.live/watch-tv/33/eurosport-1-online, https://iptv-bg.com/eurosport-online/, https://www.seirsanduk.online/hd-eurosport-1-hd-online, https://www.bgnow.tv/en/watch/eurosport-1/\n"
        + "Eurosport 2 BG = https://www.gledaitv.fan/eurosport-2-bg-live-tv.html, https://www.gledaitv.live/watch-tv/34/eurosport-2-online, https://iptv-bg.com/eurosport-2-online/, https://www.seirsanduk.online/hd-eurosport-2-hd-online, https://www.bgnow.tv/en/watch/eurosport-2/\n"
        + "Match Futbol 1 = https://www.gledaitv.fan/match-futbol-1-live-tv.html\n"
        + "Match Futbol 2 = https://www.gledaitv.fan/match-futbol-2-live-tv.html\n"
        + "Match Futbol 3 = https://www.gledaitv.fan/match-futbol-3-live-tv.html\n"
        + "Ring BG = https://www.gledaitv.fan/ring-bg-live-tv.html, https://www.gledaitv.live/watch-tv/31/ring-bg-online, https://iptv-bg.com/ring-bg-online/, https://www.seirsanduk.online/hd-ring-bg-hd-online, https://www.bgnow.tv/en/watch/ring/\n"
        + "Sila = https://www.gledaitv.fan/sila-live-tv.html\n"
        + "FITE = https://www.gledaitv.fan/fite-live-tv.html\n"
        + "BEK Sports = https://www.gledaitv.fan/bek-sports-live-tv.html\n"
        + "beIN Sports = https://www.gledaitv.fan/bein-sports-live-tv.html\n"
        + "Sports TV = https://www.gledaitv.fan/sports-tv-live-tv.html\n"
        + "TJK TV = https://www.gledaitv.fan/tjk-tv-live-tv.html\n"
        + "TRT Spor = https://www.gledaitv.fan/trt-spor-live-tv.html, https://www.bgnow.tv/en/watch/trt-spor/\n"
        + "Arena Sport 1 = https://iptv-bg.com/arena-sport-1-online/\n"
        + "Arena Sport 2 = https://iptv-bg.com/arena-sport-2-online/\n"
        + "Arena Sport 3 = https://iptv-bg.com/arena-sport-3-online/\n"
        + "Arena Sport 4 = https://iptv-bg.com/arena-sport-4-online/\n"
        + "bTV Action = https://www.gledaitv.fan/btv-action-live-tv.html, https://www.gledaitv.live/watch-tv/56/btv-action-online, https://iptv-bg.com/btv-action/, https://www.seirsanduk.online/hd-btv-action-hd-online, https://www.bgnow.tv/en/watch/btv-action/\n"
        + "bTV Cinema = https://www.gledaitv.fan/btv-cinema-live-tv.html, https://www.gledaitv.live/watch-tv/55/btv-cinema-online, https://iptv-bg.com/btv-cinema-online/, https://www.seirsanduk.online/btv-cinema-online, https://www.bgnow.tv/en/watch/btv-cinema/\n"
        + "bTV Comedy = https://www.gledaitv.fan/btv-comedy-live-tv.html, https://www.gledaitv.live/watch-tv/54/btv-comedy-online, https://iptv-bg.com/btv-comedy-online/, https://www.seirsanduk.online/hd-btv-comedy-hd-online, https://www.bgnow.tv/en/watch/btv-comedy/\n"
        + "bTV Lady = https://www.gledaitv.fan/btv-lady-live-tv.html, https://www.gledaitv.live/watch-tv/53/btv-lady-online, https://iptv-bg.com/btv-lady-online/\n"
        + "Star Channel = https://www.gledaitv.fan/star-channel-live-tv.html, https://www.seirsanduk.online/hd-star-channel-hd-online, https://www.bgnow.tv/en/watch/star-channel/\n"
        + "Star Life = https://www.gledaitv.fan/star-life-live-tv.html, https://www.seirsanduk.online/hd-star-life-hd-online, https://www.bgnow.tv/en/watch/star-life/\n"
        + "Star Crime = https://www.gledaitv.fan/star-crime-live-tv.html, https://www.seirsanduk.online/hd-star-crime-hd-online, https://www.bgnow.tv/en/watch/star-crime/\n"
        + "AXN = https://www.gledaitv.fan/axn-live-tv.html, https://www.gledaitv.live/watch-tv/59/axn-online, https://www.seirsanduk.online/axn-online, https://www.bgnow.tv/en/watch/axn/\n"
        + "AMC = https://www.gledaitv.fan/amc-live-tv.html, https://www.gledaitv.live/watch-tv/66/amc-online, https://iptv-bg.com/amc-online/\n"
        + "Epic Drama = https://www.gledaitv.fan/epic-drama-live-tv.html, https://www.gledaitv.live/watch-tv/75/epic-drama-online, https://www.seirsanduk.online/hd-epic-drama-hd-online\n"
        + "Filmbox Stars = https://www.gledaitv.fan/filmbox-stars-live-tv.html\n"
        + "Filmbox Extra = https://www.gledaitv.fan/filmbox-extra-live-tv.html, https://www.gledaitv.live/watch-tv/49/film-box-extra-online\n"
        + "Movie Star = https://www.gledaitv.fan/movie-star-live-tv.html, https://www.gledaitv.live/watch-tv/43/movie-star-online, https://iptv-bg.com/movie-star-online/\n"
        + "Scream = https://www.gledaitv.fan/scream-live-tv.html\n"
        + "FOX TV = https://www.gledaitv.fan/fox-tv-live-tv.html, https://www.gledaitv.live/watch-tv/47/fox-online, https://iptv-bg.com/fox-online/\n"
        + "AXN Black = https://www.gledaitv.live/watch-tv/58/axn-black-online, https://iptv-bg.com/axn-black-online/, https://www.seirsanduk.online/axn-black-online\n"
        + "AXN White = https://www.gledaitv.live/watch-tv/57/axn-white-online, https://iptv-bg.com/axn-white-online/, https://www.seirsanduk.online/axn-white-online\n"
        + "FilmBox = https://www.gledaitv.live/watch-tv/50/film-box-online\n"
        + "FilmBox Plus = https://www.gledaitv.live/watch-tv/48/film-box-plus-online\n"
        + "Fox Crime = https://www.gledaitv.live/watch-tv/45/fox-crime-online, https://iptv-bg.com/fox-crime-online/\n"
        + "Fox Life = https://www.gledaitv.live/watch-tv/46/fox-life-online, https://iptv-bg.com/fox-life-online/\n"
        + "CBS Reality = https://iptv-bg.com/csb-reality-online/\n"
        + "Comedy Central = https://iptv-bg.com/comedy-central-online/\n"
        + "TV1000 = https://iptv-bg.com/tv1000-online/\n"
        + "Cinemax 2 = https://iptv-bg.com/cinemax-2-online/\n"
        + "Cinemax = https://iptv-bg.com/cinemax-online/\n"
        + "HBO 3 = https://iptv-bg.com/hbo-3-online/\n"
        + "HBO 2 = https://iptv-bg.com/hbo-2-online/\n"
        + "HBO = https://iptv-bg.com/hbo-online/\n"
        + "Btv Story = https://www.seirsanduk.online/btv-story-online, https://www.bgnow.tv/en/watch/btv-story/\n"
        + "National Geographic = https://www.gledaitv.fan/national-geographic-live-tv.html, https://www.gledaitv.live/watch-tv/23/national-geographic-channel, https://iptv-bg.com/nat-geo-online/, https://www.seirsanduk.online/hd-nat-geo-hd-online, https://www.bgnow.tv/en/watch/national-geographic-channel/\n"
        + "Nat Geo Wild = https://www.gledaitv.fan/nat-geo-wild-live-tv.html, https://www.gledaitv.live/watch-tv/24/nat-geo-wild-online, https://iptv-bg.com/nat-geo-wild-online/, https://www.seirsanduk.online/hd-nat-geo-wild-hd-online, https://www.bgnow.tv/en/watch/nat-geo-wild/\n"
        + "Discovery Channel = https://www.gledaitv.fan/discovery-channel-live-tv.html, https://www.gledaitv.live/watch-tv/18/discovery-channel-online, https://iptv-bg.com/discovery-channel-online/, https://www.seirsanduk.online/hd-discovery-channel-hd-online, https://www.bgnow.tv/en/watch/discovery-channel/\n"
        + "Investigation Discovery = https://www.gledaitv.fan/investigation-discovery-live-tv.html, https://www.gledaitv.live/watch-tv/22/investigation-discovery-online, https://www.bgnow.tv/en/watch/investigation-discovery/\n"
        + "Animal Planet = https://www.gledaitv.fan/animal-planet-live-tv.html, https://www.gledaitv.live/watch-tv/17/animal-planet-online, https://iptv-bg.com/animal-planet-online/, https://www.bgnow.tv/en/watch/animal-planet/\n"
        + "Viasat Nature = https://www.gledaitv.fan/viasat-nature-live-tv.html, https://www.gledaitv.live/watch-tv/28/viasat-nature-online, https://iptv-bg.com/viasat-nature-online/, https://www.bgnow.tv/en/watch/viasat-nature/\n"
        + "Viasat Explore = https://www.gledaitv.fan/viasat-explore-live-tv.html, https://www.gledaitv.live/watch-tv/26/viasat-explore-online, https://iptv-bg.com/viasat-explorer-online/, https://www.seirsanduk.online/hd-viasat-explore-hd-online\n"
        + "Travel Channel = https://www.gledaitv.fan/travel-channel-live-tv.html, https://www.gledaitv.live/watch-tv/82/travel-channel-online, https://iptv-bg.com/travel-channel-online/, https://www.seirsanduk.online/hd-travel-channel-hd-online, https://www.seirsanduk.online/travel-tv-online, https://www.bgnow.tv/en/watch/travel-channel/\n"
        + "TLC BG = https://www.gledaitv.fan/tlc-bg-live-tv.html, https://www.gledaitv.live/watch-tv/36/tlc-online, https://iptv-bg.com/tlc-online/, https://www.seirsanduk.online/tlc-online, https://www.bgnow.tv/en/watch/tlc/\n"
        + "TLC = https://www.gledaitv.fan/tlc-live-tv.html\n"
        + "DMAX = https://www.gledaitv.fan/dmax-live-tv.html\n"
        + "Docubox = https://www.gledaitv.fan/docubox-live-tv.html, https://www.gledaitv.live/watch-tv/19/docubox-online\n"
        + "24 Kitchen = https://www.gledaitv.fan/24-kitchen-live-tv.html, https://www.gledaitv.live/watch-tv/35/24-kitchen-online, https://iptv-bg.com/24kitchen-online/, https://www.seirsanduk.online/hd-24-kitchen-hd-online, https://www.bgnow.tv/en/watch/24-kitchen/\n"
        + "TRT Belgesel = https://www.gledaitv.fan/trt-belgesel-live-tv.html\n"
        + "Code Fashion = https://www.gledaitv.fan/code-fashion-live-tv.html, https://www.gledaitv.live/watch-tv/78/code-fashion-tv-online, https://www.seirsanduk.online/hd-code-fashion-tv-hd-online, https://www.bgnow.tv/en/watch/code-fashion/\n"
        + "Code Health = https://www.gledaitv.fan/code-health-live-tv.html, https://www.bgnow.tv/en/watch/code-health/\n"
        + "VTK = https://www.gledaitv.fan/vtk-live-tv.html, https://www.seirsanduk.online/vtk-online\n"
        + "Cartoon Network = https://www.gledaitv.fan/cartoon-network-live-tv.html, https://www.gledaitv.live/watch-tv/16/cartoon-network-online, https://iptv-bg.com/cartoon-network-online/, https://www.seirsanduk.online/cartoon-network-online, https://www.bgnow.tv/en/watch/cartoon-network/\n"
        + "Cartoonito = https://www.gledaitv.fan/cartoonito-live-tv.html, https://www.bgnow.tv/en/watch/cartoonito/\n"
        + "Disney Channel = https://www.gledaitv.fan/disney-channel-live-tv.html, https://www.gledaitv.live/watch-tv/15/disney-channel-online, https://iptv-bg.com/disney-channel-online/, https://www.seirsanduk.online/disney-channel-online, https://www.bgnow.tv/en/watch/disney-channel/\n"
        + "Nick Jr = https://www.gledaitv.fan/nick-jr-live-tv.html, https://www.gledaitv.live/watch-tv/29/nick-jr-online, https://www.seirsanduk.online/nick-jr-online\n"
        + "Nickelodeon = https://www.gledaitv.fan/nickelodeon-live-tv.html, https://www.gledaitv.live/watch-tv/14/nickelodeon-online, https://iptv-bg.com/nickelodeon-online/, https://www.seirsanduk.online/nickelodeon-online, https://www.bgnow.tv/en/watch/nickelodeon/\n"
        + "Nick Toons = https://www.gledaitv.fan/nick-toons-live-tv.html, https://www.gledaitv.live/watch-tv/30/nicktoons-online, https://www.seirsanduk.online/nicktoons-online, https://www.bgnow.tv/en/watch/nicktoons/\n"
        + "Nick Jr RU = https://www.gledaitv.fan/nick-jr-ru-live-tv.html\n"
        + "Nickelodeon RU = https://www.gledaitv.fan/nickelodeon-ru-live-tv.html\n"
        + "Carousel = https://www.gledaitv.fan/carousel-live-tv.html\n"
        + "TRT Cocuk = https://www.gledaitv.fan/trt-cocuk-live-tv.html, https://www.bgnow.tv/en/watch/trt-cocuk/\n"
        + "Baby TV = https://iptv-bg.com/baby-tv-online/\n"
        + "Duck TV = https://iptv-bg.com/duck-tv-online/\n"
        + "Disney Junior = https://iptv-bg.com/disney-junior-online/\n"
        + "E Kids = https://iptv-bg.com/ekids-online/, https://www.seirsanduk.online/e-kids-online\n"
        + "Boomerang = https://iptv-bg.com/boomerang-tv-online/\n"
        + "MTV 00s = https://www.gledaitv.fan/mtv-00s-live-tv.html\n"
        + "MTV Hits = https://www.gledaitv.fan/mtv-hits-live-tv.html, https://iptv-bg.com/mtv-hits-online/\n"
        + "The Voice = https://www.gledaitv.fan/the-voice-live-tv.html, https://www.gledaitv.live/watch-tv/4/the-voice-online, https://iptv-bg.com/the-voice-online/, https://www.seirsanduk.online/the-voice-online, https://www.bgnow.tv/en/watch/the-voice/\n"
        + "Planeta HD BG = https://www.gledaitv.fan/planeta-hd-bg-live-tv.html, https://www.gledaitv.live/watch-tv/40/planeta-hd-online, https://iptv-bg.com/planeta-hd-online/, https://iptv-bg.com/planeta-tv-online/, https://www.seirsanduk.online/hd-planeta-hd-online, https://www.bgnow.tv/en/watch/planeta-hd/\n"
        + "Planeta Folk = https://www.gledaitv.fan/planeta-folk-live-tv.html, https://www.gledaitv.live/watch-tv/39/planeta-folk-online, https://iptv-bg.com/planeta-folk-online/, https://www.seirsanduk.online/planeta-folk-online\n"
        + "Power Turk = https://www.gledaitv.fan/power-turk-live-tv.html, https://www.bgnow.tv/en/watch/power-turk-tv/\n"
        + "Kral Pop TV = https://www.gledaitv.fan/kral-pop-tv-live-tv.html, https://www.bgnow.tv/en/watch/kral-pop-tv/\n"
        + "TRT Muzik = https://www.gledaitv.fan/trt-muzik-live-tv.html\n"
        + "Tatlises TV = https://www.gledaitv.fan/tatlises-tv-live-tv.html\n"
        + "Byeaz TV = https://www.gledaitv.fan/byeaz-tv-live-tv.html\n"
        + "Pervyy Kanal = https://www.gledaitv.fan/pervyy-kanal-live-tv.html\n"
        + "Russia 1 = https://www.gledaitv.fan/russia-1-live-tv.html\n"
        + "RU TV = https://www.gledaitv.fan/ru-tv-live-tv.html\n"
        + "1 HD TV = https://www.gledaitv.fan/1-hd-tv-live-tv.html\n"
        + "TRT 1 = https://www.gledaitv.fan/trt-1-live-tv.html, https://www.gledaitv.live/watch-tv/71/trt-1-online, https://www.bgnow.tv/en/watch/trt-1/\n"
        + "ATV = https://www.gledaitv.fan/atv-live-tv.html, https://www.gledaitv.live/watch-tv/68/atv-online, https://www.bgnow.tv/en/watch/atv/\n"
        + "Kanal D = https://www.gledaitv.fan/kanal-d-live-tv.html, https://www.gledaitv.live/watch-tv/67/kanal-d-online, https://www.bgnow.tv/en/watch/kanal-d/\n"
        + "Show TV = https://www.gledaitv.fan/show-tv-live-tv.html, https://www.gledaitv.live/watch-tv/69/show-tv-online, https://www.bgnow.tv/en/watch/show-tv/\n"
        + "Star TV = https://www.gledaitv.fan/star-tv-live-tv.html, https://www.gledaitv.live/watch-tv/70/star-tv-online, https://www.bgnow.tv/en/watch/star-tv/\n"
        + "Yaban TV = https://www.gledaitv.fan/yaban-tv-live-tv.html\n"
        + "ARD = https://www.gledaitv.fan/ard-live-tv.html\n"
        + "ZDF = https://www.gledaitv.fan/zdf-live-tv.html\n"
        + "RTL = https://www.gledaitv.fan/rtl-live-tv.html\n"
        + "PRO 7 = https://www.gledaitv.fan/pro-7-live-tv.html\n"
        + "WDR = https://www.gledaitv.fan/wdr-live-tv.html\n"
        + "Bayerischer Rundfunk = https://www.gledaitv.fan/bayerischer-rundfunk-live-tv.html\n"
        + "TV5 Monde = https://www.gledaitv.fan/tv5-monde-live-tv.html\n"
        + "C8 FR = https://www.gledaitv.fan/c8-fr-live-tv.html\n"
        + "Euronews = https://www.gledaitv.live/watch-tv/81/euronews-online, https://www.bgnow.tv/en/watch/euronews/\n"
        + "7/8 TV = https://iptv-bg.com/7-8-tv-online/, https://www.seirsanduk.online/hd-78-tv-hd-online\n"
        + "Fashion TV = https://iptv-bg.com/fashion-tv-online/\n"
        + "Max One = https://www.seirsanduk.online/hd-max-one-hd-online\n"
        + "Now TV = https://www.bgnow.tv/en/watch/now-tv/\n"
        + "TV1 = https://www.bgnow.tv/en/watch/tv1/\n"
        + "Minika GO = https://www.bgnow.tv/en/watch/minika-go/\n"
        + "Discovery Science = https://www.gledaitv.live/watch-tv/20/discovery-science-online\n"
        + "History Channel = https://www.gledaitv.live/watch-tv/21/history-channel-online, https://iptv-bg.com/history-tv-online/, https://www.bgnow.tv/en/watch/history-channel/\n"
        + "Viasat History = https://www.gledaitv.live/watch-tv/27/viasat-history-online, https://iptv-bg.com/viasat-history-online/, https://www.bgnow.tv/en/watch/viasat-history/\n"
        + "Food Network = https://www.seirsanduk.online/hd-food-network-hd-online, https://www.bgnow.tv/en/watch/food-network/\n"
        + "Id Xtra = https://www.seirsanduk.online/hd-id-xtra-hd-online\n"
        + "A Spor = https://www.gledaitv.live/watch-tv/76/a-spor-online, https://www.bgnow.tv/en/watch/a-spor/\n"
        + "BEIN SPORTS HABER = https://www.gledaitv.live/watch-tv/77/bein-sports-haber-online, https://www.bgnow.tv/en/watch/bein-sports-haber/\n"
        + "FOX TV (TR) = https://www.gledaitv.live/watch-tv/72/fox-tv-tr-online\n"
        + "BG Music Channel = https://iptv-bg.com/bg-music-channel-online/\n"
        + "Box TV = https://iptv-bg.com/box-tv-online/\n"
        + "Magic TV = https://iptv-bg.com/magic-tv-online/\n"
        + "DSTV = https://iptv-bg.com/dstv-online/, https://www.seirsanduk.online/dstv-online\n"
        + "Tiankov Folk = https://iptv-bg.com/tiankov-folk-online/\n"
        + "Fen Folk = https://iptv-bg.com/fen-folk-online/\n"
        + "Sunrise Music = https://iptv-bg.com/sunrise-music-online/\n"
        + "Mezzo = https://iptv-bg.com/mezzo-online/\n"
        + "VH1 = https://iptv-bg.com/vh1-online/\n"
        + "MTV Rocks = https://iptv-bg.com/mtv-rocks-online/\n"
        + "MTV = https://iptv-bg.com/mtv-online/\n"
        + "Folklor Tv = https://www.seirsanduk.online/folklor-tv-online\n"
        + "Rodina Tv = https://www.seirsanduk.online/rodina-tv-online\n"
        + "Tiankov Tv = https://www.seirsanduk.online/tiankov-tv-online\n";

    private static final String TV_CHK_UA = "Mozilla/5.0 (Linux; Android 11; TV) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/120.0 Safari/537.36";
    private static final long TV_CHK_GAP = 6L * 3600 * 1000;

    private static String tvKeyName(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private TvChan tvFindLoose(String name) {
        TvChan c = tvFindByName(name);
        if (c != null) return c;
        String k = tvKeyName(name);
        for (TvChan x : tvChans) {
            if (tvKeyName(x.name).equals(k)) return x;
        }
        return null;
    }

    // Добавя само липсващото: нови канали и нови сайтове към вече съществуващи канали.
    // cats: кои пакети (категории) да се добавят; останалите канали от списъка се прескачат.
    private void tvImportList(Set<Integer> cats) {
        int newCh = 0, newLinks = 0;
        for (String line : TV_LIST.split("\n")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int eq = line.indexOf(" = ");
            if (eq <= 0) continue;
            String name = line.substring(0, eq).trim();
            if (!cats.contains(tvCatOfName(name))) continue;
            TvChan c = tvFindLoose(name);
            if (c == null && tvFindParked(name) != null) continue; // в неработещи е: не се създава втори
            boolean created = false;
            if (c == null) {
                c = new TvChan();
                c.id = Long.toString(System.currentTimeMillis(), 36) + tvChans.size();
                c.name = name;
                created = true;
            }
            int added = 0;
            for (String u : line.substring(eq + 3).split(",\\s*")) {
                u = u.trim();
                if (!u.startsWith("http")) continue;
                String host = hostOf(u);
                boolean have = false;
                for (TvSrc x : c.srcs) {
                    if (samePage(x.page, u) || x.site.equalsIgnoreCase(host)
                            || (x.page != null && x.page.startsWith("http")
                            && hostOf(x.page).equalsIgnoreCase(host))) {
                        have = true;
                        break;
                    }
                }
                if (have) continue;
                TvSrc s = new TvSrc();
                s.site = host;
                s.page = u;
                c.srcs.add(s);
                added++;
            }
            if (added == 0) continue;
            newLinks += added;
            if (created) {
                tvChans.add(c);
                newCh++;
            }
        }
        tvSave();
        String msg = newCh + " нови канала, " + newLinks + " нови линка";
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        logEvent("ТВ: списък - " + msg);
        if (tvPanelShown()) tvFill(null);
    }

    // Колко канала от готовия списък има във всеки пакет (категория).
    private int[] tvListCatCounts() {
        int[] cnt = new int[TV_CAT_NAMES.length];
        for (String line : TV_LIST.split("\n")) {
            int eq = line.indexOf(" = ");
            if (eq > 0) cnt[tvCatOfName(line.substring(0, eq).trim())]++;
        }
        return cnt;
    }

    // Избраните пакети се помнят; първия път е избран само „Български“.
    private HashSet<Integer> tvImportCatsLoad() {
        HashSet<Integer> out = new HashSet<>();
        for (String v : prefs.getStringSet("tvImportCats", Collections.singleton("0"))) {
            try {
                int i = Integer.parseInt(v);
                if (i >= 0 && i < TV_CAT_NAMES.length) out.add(i);
            } catch (NumberFormatException ignored) {
                // стар или повреден запис
            }
        }
        return out;
    }

    private void tvImportCatsSave(Set<Integer> cats) {
        HashSet<String> v = new HashSet<>();
        for (int i : cats) v.add(String.valueOf(i));
        prefs.edit().putStringSet("tvImportCats", v).apply();
    }

    // Избор на пакети (Български, Спорт, Филми...) с отметки. На слаба кутия по-малко канали = по-леко.
    private void tvImportAsk() {
        LinearLayout card = tvCard("Добави готов списък канали",
                "Избери пакетите с OK. Добавят се само липсващите канали и линкове от тях. "
                        + "Твоите канали и потоци не се пипат.");
        final HashSet<Integer> cats = tvImportCatsLoad();
        final int[] cnt = tvListCatCounts();
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        View first = null;
        int rows = 0;
        for (int i = 0; i < TV_CAT_NAMES.length; i++) {
            if (cnt[i] == 0) continue;
            final int cat = i;
            final LinearLayout[] row = new LinearLayout[1];
            row[0] = tvChoice(null, TV_CAT_NAMES[i], "", 0, new Runnable() {
                @Override
                public void run() {
                    if (!cats.remove(cat)) cats.add(cat);
                    tvImportMark(row[0], cats.contains(cat), cnt[cat]);
                }
            });
            tvImportMark(row[0], cats.contains(cat), cnt[i]);
            list.addView(row[0], rows == 0 ? lp(MP, u(62)) : lpTopW(MP, u(62), u(10)));
            if (first == null) first = row[0];
            rows++;
        }
        tvScroll(card, list, 24);
        LinearLayout yes = tvChoice(null, "Добави избраните", null, 1, new Runnable() {
            @Override
            public void run() {
                if (cats.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Избери поне един пакет", Toast.LENGTH_SHORT).show();
                    return;
                }
                tvImportCatsSave(cats);
                tvDialogClose();
                tvImportList(cats);
            }
        });
        LinearLayout no = tvChoice(null, "Назад", null, 0, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
            }
        });
        card.addView(yes, lpTopW(MP, u(62), u(20)));
        card.addView(no, lpTopW(MP, u(62), u(10)));
        tvDialogShow(card, 760, first != null ? first : yes);
    }

    // Отметка и брой канали вдясно на реда на пакета.
    private void tvImportMark(LinearLayout row, boolean on, int count) {
        View v = row.getChildAt(row.getChildCount() - 1);
        if (v instanceof TextView) {
            ((TextView) v).setText((on ? "✓  " : "") + count + " канала");
            ((TextView) v).setTextColor(on ? TvTheme.BLUE_LIGHT : T_TEXT3);
        }
        row.setBackground(TvTheme.control(U, on));
    }

    // ---- "не работи" ----

    private static boolean tvDead(TvChan c) {
        if (c.srcs.isEmpty()) return false;
        for (TvSrc s : c.srcs) {
            if (s.bad < 3) return false;
        }
        return true;
    }

    // Не е отговорил при последната проверка (всички източници).
    private static boolean tvFailing(TvChan c) {
        if (c.srcs.isEmpty()) return false;
        for (TvSrc s : c.srcs) {
            if (s.bad < 1) return false;
        }
        return true;
    }

    private static int tvMinBad(TvChan c) {
        int m = 99;
        for (TvSrc s : c.srcs) m = Math.min(m, s.bad);
        return m == 99 ? 0 : m;
    }

    private static class ChkJob {
        TvChan c;
        TvSrc s;
        volatile boolean good;
    }

    private volatile int chkGen;
    private int chkDone;
    private TextView chkTv;

    // Проверява дали записаният поток или страницата отговарят. Не пуска канал.
    private static boolean tvProbe(String url, String ref, String org, String ua, boolean stream) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", ua == null || ua.isEmpty() ? TV_CHK_UA : ua);
            if (ref != null && !ref.isEmpty()) c.setRequestProperty("Referer", ref);
            if (org != null && !org.isEmpty()) c.setRequestProperty("Origin", org);
            int rc = c.getResponseCode();
            if (rc >= 400) return false;
            InputStream in = c.getInputStream();
            byte[] buf = new byte[4096];
            int n = 0, r;
            while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
            String ct = c.getContentType();
            String head = new String(buf, 0, n, "UTF-8");
            if (stream) {
                if (head.startsWith("#EXTM3U") || head.contains("#EXTINF")) return true;
                if (ct != null && ct.toLowerCase(Locale.ROOT).contains("text/html")) return false;
                return n > 0;
            }
            return n >= 200;
        } catch (Exception e) {
            return false;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static boolean tvProbeSrc(TvSrc s) {
        if (s.stream != null && !s.stream.isEmpty()
                && tvProbe(s.stream, s.ref, s.org, s.ua, true)) return true;
        if (s.page != null && s.page.startsWith("http")) return tvProbe(s.page, "", "", "", false);
        return false;
    }

    private void tvCheckAll() {
        final ArrayList<ChkJob> jobs = new ArrayList<>();
        for (TvChan c : tvChans) {
            for (TvSrc s : c.srcs) {
                ChkJob j = new ChkJob();
                j.c = c;
                j.s = s;
                jobs.add(j);
            }
        }
        if (jobs.isEmpty()) {
            Toast.makeText(this, "Още няма канали за проверка", Toast.LENGTH_LONG).show();
            return;
        }
        final int gen = ++chkGen;
        chkDone = 0;
        final int total = jobs.size();
        LinearLayout card = tvCard("Проверявам каналите",
                "Проверява се само дали линковете отговарят. Каналите не се пускат.");
        chkTv = text("0 от " + total, 24, T_TEXT, tfMedium, true);
        card.addView(chkTv, lpTopW(MP, WC, u(20)));
        LinearLayout stop = tvChoice(null, "Спри", null, 2, new Runnable() {
            @Override
            public void run() {
                chkGen++;
                tvDialogClose();
            }
        });
        card.addView(stop, lpTopW(MP, u(62), u(24)));
        tvDialogShow(card, 760, stop);
        for (final ChkJob j : jobs) {
            CHKNET.execute(new Runnable() {
                @Override
                public void run() {
                    if (gen != chkGen) return;
                    final boolean ok = tvProbeSrc(j.s);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (gen != chkGen) return;
                            j.good = ok;
                            chkDone++;
                            if (chkTv != null) chkTv.setText(chkDone + " от " + total);
                            if (chkDone >= total) tvCheckFinish(jobs);
                        }
                    });
                }
            });
        }
    }

    private void tvCheckFinish(ArrayList<ChkJob> jobs) {
        int good = 0;
        for (ChkJob j : jobs) {
            if (j.good) good++;
        }
        tvDialogClose();
        if (good == 0 && jobs.size() >= 5) {
            // Нищо не отговаря: най-вероятно няма интернет. Нищо не се отбелязва като счупено.
            LinearLayout card = tvCard("Нищо не отговаря",
                    "Провери интернета на кутията и опитай пак. Каналите не са отбелязани като неработещи.");
            LinearLayout ok = tvChoice(null, "Добре", null, 1, new Runnable() {
                @Override
                public void run() {
                    tvDialogClose();
                }
            });
            card.addView(ok, lpTopW(MP, u(62), u(24)));
            tvDialogShow(card, 760, ok);
            return;
        }
        long now = System.currentTimeMillis();
        for (ChkJob j : jobs) {
            if (j.good) {
                j.s.bad = 0;
                j.s.chk = now;
            } else if (j.s.chk == 0 || now - j.s.chk > TV_CHK_GAP) {
                j.s.bad++;
                j.s.chk = now;
            }
        }
        tvSave();
        int failing = 0, dead = 0;
        for (TvChan c : tvChans) {
            if (tvFailing(c)) failing++;
            if (tvDead(c)) dead++;
        }
        String sub = "Отговарят " + good + " от " + jobs.size() + " източника.\n"
                + (failing == 0 ? "Всички канали имат поне един работещ източник."
                : failing + " канала нямат работещ източник"
                + (dead > 0 ? " (" + dead + " са се провалили 3 пъти)." : ".")
                + "\nМожеш да ги преместиш в „Неработещи“: там не пречат и се връщат сами, щом се намери работещ поток.");
        LinearLayout card = tvCard("Проверката свърши", sub);
        View first;
        if (failing > 0) {
            first = tvChoice(null, "Без работещ поток", String.valueOf(failing), 1, new Runnable() {
                @Override
                public void run() {
                    tvDeadDialog();
                }
            });
            card.addView(first, lpTopW(MP, u(62), u(24)));
        } else {
            first = null;
        }
        LinearLayout done = tvChoice(null, "Готово", null, first == null ? 1 : 0, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
                if (tvPanelShown()) tvFill(null);
            }
        });
        card.addView(done, lpTopW(MP, u(62), first == null ? u(24) : u(10)));
        tvDialogShow(card, 760, first != null ? first : done);
        if (tvPanelShown()) tvFill(null);
    }

    private void tvDeadDialog() {
        final ArrayList<TvChan> bad = new ArrayList<>();
        for (TvChan c : tvChans) {
            if (tvFailing(c)) bad.add(c);
        }
        LinearLayout card = tvCard("Канали без работещ поток",
                bad.isEmpty() ? "Няма такива канали."
                        : "Няма работещ източник при последната проверка. 3 неуспеха = „не работи“.\n"
                        + "Нищо не се мести само: решаваш ти.");
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        View first = null;
        for (final TvChan c : bad) {
            LinearLayout r = tvChoice(null, c.name, "проверки: " + Math.min(3, tvMinBad(c)) + "/3",
                    tvDead(c) ? 2 : 0, new Runnable() {
                        @Override
                        public void run() {
                            tvChannelMenu(c);
                        }
                    });
            list.addView(r, lpTopW(MP, u(62), first == null ? 0 : u(10)));
            if (first == null) first = r;
        }
        int dead = 0;
        for (TvChan c : bad) {
            if (tvDead(c)) dead++;
        }
        if (dead > 0) {
            LinearLayout mv = tvChoice(null, "Премести " + dead + " с 3 неуспеха в неработещи", null, 1,
                    new Runnable() {
                        @Override
                        public void run() {
                            ArrayList<TvChan> mvl = new ArrayList<>();
                            for (TvChan c : tvChans) {
                                if (tvDead(c)) mvl.add(c);
                            }
                            tvDialogClose();
                            tvParkAll(mvl);
                        }
                    });
            list.addView(mv, lpTopW(MP, u(62), first == null ? 0 : u(18)));
            if (first == null) first = mv;
        }
        if (bad.size() > dead) {
            LinearLayout mv2 = tvChoice(null, "Премести всички " + bad.size() + " в неработещи", null, 0,
                    new Runnable() {
                        @Override
                        public void run() {
                            tvDialogClose();
                            tvParkAll(bad);
                        }
                    });
            list.addView(mv2, lpTopW(MP, u(62), first == null ? 0 : u(10)));
            if (first == null) first = mv2;
        }
        LinearLayout reset = tvChoice(null, "Занули проверките", "всички пак са „работят“", 0,
                new Runnable() {
                    @Override
                    public void run() {
                        for (TvChan c : tvChans) {
                            for (TvSrc s : c.srcs) {
                                s.bad = 0;
                                s.chk = 0;
                            }
                        }
                        tvSave();
                        tvDialogClose();
                        if (tvPanelShown()) tvFill(null);
                    }
                });
        list.addView(reset, lpTopW(MP, u(62), first == null ? 0 : u(10)));
        if (first == null) first = reset;
        LinearLayout back = tvChoice(null, "Затвори", null, 0, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
            }
        });
        list.addView(back, lpTopW(MP, u(62), u(10)));
        tvScroll(card, list, 24);
        tvDialogShow(card, 760, first);
    }

    // Редовете за списък и проверка най-горе в "Добави". Връща първия за фокус.
    private View tvManageRows(LinearLayout list) {
        LinearLayout a = tvChoice(null, "Добави готов списък", "само липсващите", 1, new Runnable() {
            @Override
            public void run() {
                tvImportAsk();
            }
        });
        list.addView(a, lp(MP, u(62)));
        LinearLayout b = tvChoice(null, "Провери всички канали", "работят ли линковете", 0,
                new Runnable() {
                    @Override
                    public void run() {
                        tvCheckAll();
                    }
                });
        list.addView(b, lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Обнови потоците", "намира нови потоци", 0, new Runnable() {
            @Override
            public void run() {
                hvAsk();
            }
        }), lpTopW(MP, u(62), u(10)));
        int f = 0;
        for (TvChan c : tvChans) {
            if (tvFailing(c)) f++;
        }
        if (f > 0) {
            list.addView(tvChoice(null, "Без работещ поток", String.valueOf(f), 0, new Runnable() {
                @Override
                public void run() {
                    tvDeadDialog();
                }
            }), lpTopW(MP, u(62), u(10)));
        }
        if (!tvParked.isEmpty()) {
            list.addView(tvChoice(null, "Неработещи", String.valueOf(tvParked.size()), 0, new Runnable() {
                @Override
                public void run() {
                    tvParkedDialog();
                }
            }), lpTopW(MP, u(62), u(10)));
        }
        return a;
    }

    // ---- „Неработещи“: канали, които не пречат в списъка и се връщат сами ----

    private void tvParkedDialog() {
        LinearLayout card = tvCard("Неработещи",
                tvParked.isEmpty() ? "Няма канали тук."
                        : plural(tvParked.size(), "канал", "канала")
                        + " не се показват и не се пускат. При „Обнови потоците“ се проверяват"
                        + " и ако се намери работещ поток, се връщат в списъка сами.");
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        View first = null;
        for (final TvChan c : tvParked) {
            LinearLayout r = tvChoice(null, c.name, plural(c.srcs.size(), "сайт", "сайта"), 0, new Runnable() {
                @Override
                public void run() {
                    tvParkedMenu(c);
                }
            });
            list.addView(r, lpTopW(MP, u(62), first == null ? 0 : u(10)));
            if (first == null) first = r;
        }
        if (!tvParked.isEmpty()) {
            hvChoice(list, "Провери сега", hvBuild(3), 1, true);
            list.addView(tvChoice(null, "Върни всички в списъка", null, 0, new Runnable() {
                @Override
                public void run() {
                    ArrayList<TvChan> all = new ArrayList<>(tvParked);
                    for (TvChan c : all) tvUnpark(c);
                    tvDialogClose();
                    Toast.makeText(MainActivity.this, "Върнати в списъка: " + all.size(),
                            Toast.LENGTH_LONG).show();
                    if (tvPanelShown()) tvFill(null);
                }
            }), lpTopW(MP, u(62), u(10)));
        }
        LinearLayout back = tvChoice(null, "Затвори", null, 0, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
            }
        });
        list.addView(back, lpTopW(MP, u(62), u(10)));
        if (first == null) first = back;
        tvScroll(card, list, 24);
        tvDialogShow(card, 760, first);
    }

    private void tvParkedMenu(final TvChan c) {
        LinearLayout card = tvCard(c.name, "Неработещ канал · " + tvSrcNames(c));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout first = tvChoice(null, "Върни в списъка", null, 1, new Runnable() {
            @Override
            public void run() {
                tvUnpark(c);
                Toast.makeText(MainActivity.this, "„" + c.name + "“ е пак в списъка.",
                        Toast.LENGTH_LONG).show();
                if (tvPanelShown()) tvFill(null);
                tvParkedDialog();
            }
        });
        list.addView(first, lp(MP, u(62)));
        list.addView(tvChoice(null, "Провери сега", "търси работещ поток", 0, new Runnable() {
            @Override
            public void run() {
                ArrayList<HvJob> jobs = new ArrayList<>();
                for (int i = 0; i < c.srcs.size(); i++) {
                    if (!tvCapturable(c.srcs.get(i))) continue;
                    HvJob j = new HvJob();
                    j.c = c;
                    j.si = i;
                    jobs.add(j);
                }
                if (jobs.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Няма страница, която да се провери.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                hvStart(jobs, "Неработещ канал");
            }
        }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Изтрий канала", null, 2, new Runnable() {
            @Override
            public void run() {
                tvConfirmDelete(c);
            }
        }), lpTopW(MP, u(62), u(10)));
        list.addView(tvChoice(null, "Назад", null, 0, new Runnable() {
            @Override
            public void run() {
                tvParkedDialog();
            }
        }), lpTopW(MP, u(62), u(10)));
        card.addView(list, lpTopW(MP, WC, u(24)));
        tvDialogShow(card, 760, first);
    }

    // ====================== МАСОВО ОБНОВЯВАНЕ НА ПОТОЦИТЕ ======================
    // Само когато го поискаш и само докато този екран е отворен. Една по една, всяка запазена страница
    // на канал (канал + сайт) се отваря в скрита страница, събират се видео адресите, които тя иска,
    // и се проверяват. Неработещите потоци на сайта се заменят с намерените. Нови канали не се
    // добавят. „Спри“, Назад или излизане от приложението спират всичко.

    private static final class HvJob {
        TvChan c;
        int si;
    }

    private final ArrayList<HvJob> hvJobs = new ArrayList<>();
    private final HashSet<String> hvTouched = new HashSet<>();
    private final LinkedHashMap<String, HashMap<String, String>> hvPlaylists = new LinkedHashMap<>();
    private final HashSet<String> hvSelectors = new HashSet<>();
    private int hvPos, hvGen, hvAdded, hvEmpty, hvPages, hvPoke, hvReturned;
    private boolean hvRunning, hvPageReady, hvEnding, hvSelecting;
    private long hvReadyAt, hvNextAt;
    private volatile long hvNewAt;
    private volatile boolean hvGone; // главната страница е изчезнала (404/410)
    private volatile String hvPageUrl = "";
    private WebView hvWeb;
    private FrameLayout hvLayer, hvHost;
    private TextView hvLine, hvCount, hvSub;
    private ProgressBar hvBar;
    private Future<?> hvTask;

    private boolean hvNeeds(TvSrc s) {
        if (s.stream.isEmpty() || s.fails > 0) return true;
        for (String[] al : s.alts) if (tvAltFails(al) > 0) return true;
        return false;
    }

    private ArrayList<HvJob> hvBuild(int scope) {
        ArrayList<HvJob> out = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 0 && scope == 3) continue; // само неработещите
            if (pass == 1 && scope == 1) continue; // „без поток“ не рови в неработещите
            for (TvChan c : pass == 0 ? tvChans : tvParked) {
                if (scope == 0 && !prefs.getBoolean("tvfav:" + c.id, false)) continue;
                for (int i = 0; i < c.srcs.size(); i++) {
                    TvSrc s = c.srcs.get(i);
                    if (!tvCapturable(s)) continue;
                    if (scope == 1 && !hvNeeds(s)) continue;
                    HvJob j = new HvJob();
                    j.c = c;
                    j.si = i;
                    out.add(j);
                }
            }
        }
        return out;
    }

    private LinearLayout hvChoice(LinearLayout card, final String label, final ArrayList<HvJob> jobs,
                                  int style, boolean first) {
        String right = jobs.isEmpty() ? "няма" : jobs.size() + " стр. · около " + Math.max(1, jobs.size() * 35 / 60) + " мин";
        LinearLayout row = tvChoice(null, label, right, style, new Runnable() {
            @Override
            public void run() {
                if (jobs.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Няма какво да се обнови тук.", Toast.LENGTH_LONG).show();
                    return;
                }
                hvStart(jobs, label);
            }
        });
        card.addView(row, lpTopW(MP, u(62), u(first ? 22 : 10)));
        return row;
    }

    private void hvAsk() {
        if (isFinishing() || hvRunning) return;
        if (tvMode) {
            Toast.makeText(this, "Първо излез от гледането.", Toast.LENGTH_LONG).show();
            return;
        }
        LinearLayout card = tvCard("Обнови потоците",
                "Всяка страница на канал се отваря скрито за около половин минута и неработещите потоци се заменят с нови. "
                        + "Нови канали не се добавят. Канал от „Неработещи“ се връща в списъка, ако му се намери работещ поток. "
                        + "Върви само докато си на този екран.");
        LinearLayout first = hvChoice(card, "Любими", hvBuild(0), 1, true);
        hvChoice(card, "Без поток или неработещи", hvBuild(1), 0, false);
        if (!tvParked.isEmpty()) hvChoice(card, "Само неработещите", hvBuild(3), 0, false);
        hvChoice(card, "Всички канали", hvBuild(2), 0, false);
        card.addView(tvChoice(null, "Назад", null, 0, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
            }
        }), lpTopW(MP, u(62), u(18)));
        tvDialogShow(card, 820, first);
    }

    private void hvStart(ArrayList<HvJob> jobs, String scope) {
        if (hvRunning || jobs.isEmpty() || tvMode) return;
        tvDialogClose();
        hvJobs.clear();
        hvJobs.addAll(jobs);
        hvPos = 0;
        hvAdded = 0;
        hvReturned = 0;
        hvEmpty = 0;
        hvPages = 0;
        hvTouched.clear();
        hvRunning = true;
        ++hvGen;
        tvSessBad.clear();
        hvBuildLayer();
        logEvent("ТВ: обновявам потоците (" + scope + "), страници: " + jobs.size(), true);
        hvNext();
    }

    private TextView hvCentered(String s, int size, int color, Typeface face, int topU) {
        TextView t = text(s, size, color, face, true);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void hvBuildLayer() {
        hvLayer = new FrameLayout(this);
        hvLayer.setBackgroundColor(TvTheme.BACKGROUND);
        hvLayer.setKeepScreenOn(true);
        hvHost = new FrameLayout(this);
        hvHost.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        hvLayer.addView(hvHost, new FrameLayout.LayoutParams(MP, MP));
        LinearLayout cover = new LinearLayout(this);
        cover.setOrientation(LinearLayout.VERTICAL);
        cover.setGravity(Gravity.CENTER);
        cover.setBackground(TvTheme.background());
        cover.setClickable(true);
        cover.setPadding(u(120), u(60), u(120), u(60));
        cover.addView(hvCentered("Обновявам потоците", 44, TvTheme.TEXT, tfCondBold, 0), lp(MP, WC));
        hvLine = hvCentered("", 26, TvTheme.BLUE_LIGHT, tfMedium, 0);
        cover.addView(hvLine, lpTopW(MP, WC, u(22)));
        hvBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        hvBar.setMax(Math.max(1, hvJobs.size()));
        try {
            hvBar.getProgressDrawable().setColorFilter(TvTheme.BLUE, PorterDuff.Mode.SRC_IN);
        } catch (Exception ignored) {
            // цветът на лентата остава по подразбиране
        }
        cover.addView(hvBar, lpTopW(u(900), u(12), u(28)));
        hvCount = hvCentered("", 28, TvTheme.TEXT, tfCondBold, 0);
        cover.addView(hvCount, lpTopW(MP, WC, u(20)));
        hvSub = hvCentered("", 21, TvTheme.MUTED, tfMedium, 0);
        cover.addView(hvSub, lpTopW(MP, WC, u(10)));
        View stop = tvDashboardPill(IC_POWER, "Спри", new Runnable() {
            @Override
            public void run() {
                hvStop(false);
            }
        });
        cover.addView(stop, lpTopW(WC, u(60), u(34)));
        cover.addView(hvCentered("Страниците се отварят скрито. Назад или „Спри“ спират обновяването.", 18,
                TvTheme.MUTED, tfMedium, 0), lpTopW(MP, WC, u(22)));
        hvLayer.addView(cover, new FrameLayout.LayoutParams(MP, MP));
        root.addView(hvLayer, new FrameLayout.LayoutParams(MP, MP));
        stop.requestFocus();
    }

    private void hvUi(HvJob job) {
        if (hvLayer == null || hvLine == null) return;
        int total = hvJobs.size();
        if (job != null) hvLine.setText(job.c.name + "  •  " + job.c.srcs.get(job.si).site);
        hvCount.setText(Math.min(hvPos + (job != null ? 1 : 0), total) + " от " + total);
        hvBar.setProgress(hvPos);
        hvSub.setText("Нови потоци: " + hvAdded + "   ·   канали с промени: " + hvTouched.size()
                + (hvReturned > 0 ? "   ·   върнати: " + hvReturned : ""));
    }

    private final Runnable hvNextRun = new Runnable() {
        @Override
        public void run() {
            hvNext();
        }
    };

    private void hvNext() {
        if (!hvRunning) return;
        hvClosePage();
        if (hvPos >= hvJobs.size()) {
            hvFinish(false, false);
            return;
        }
        final HvJob job = hvJobs.get(hvPos);
        final TvSrc s = job.c.srcs.get(job.si);
        hvUi(job);
        final int gen = ++hvGen;
        hvPageReady = false;
        hvEnding = false;
        hvSelecting = false;
        hvPoke = 0;
        hvNextAt = 0;
        hvGone = false;
        hvSelectors.clear();
        synchronized (hvPlaylists) {
            hvPlaylists.clear();
        }
        hvPageUrl = s.page;
        try {
            hvWeb = hvMakeWeb(s);
            hvHost.addView(hvWeb, new FrameLayout.LayoutParams(MP, MP));
            hvNewAt = SystemClock.uptimeMillis();
            hvWeb.loadUrl(s.page);
        } catch (Exception e) {
            logEvent("ТВ: страницата не се отвори (" + e.getClass().getSimpleName() + ")");
            hvClosePage();
            hvJobDone(gen, job, new ArrayList<String[]>(), 0, new boolean[0], false);
            return;
        }
        ui.removeCallbacks(hvTick);
        ui.postDelayed(hvTick, 2000);
        ui.removeCallbacks(hvPageTimeout);
        ui.postDelayed(hvPageTimeout, 22000);
    }

    private WebResourceResponse hvBlank() {
        return new WebResourceResponse("text/plain", "utf-8", new java.io.ByteArrayInputStream(new byte[0]));
    }

    private WebView hvMakeWeb(final TvSrc s) {
        final WebView w = new WebView(this);
        w.setBackgroundColor(Color.BLACK);
        w.setFocusable(false);
        w.setFocusableInTouchMode(false);
        WebSettings st = w.getSettings();
        st.setJavaScriptEnabled(true);
        st.setDomStorageEnabled(true);
        st.setGeolocationEnabled(false);
        st.setAllowFileAccess(false);
        st.setAllowContentAccess(false);
        st.setMediaPlaybackRequiresUserGesture(false);
        st.setSupportMultipleWindows(false);
        st.setJavaScriptCanOpenWindowsAutomatically(false);
        st.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        st.setUseWideViewPort(true);
        st.setLoadWithOverviewMode(true);
        String host = Uri.parse(s.page).getHost();
        String mode = s.mode;
        String chosen = host == null ? null : prefs.getString("mode:" + host, null);
        if (chosen != null) mode = chosen.equals("mobile") ? "mobile" : "";
        st.setUserAgentString("mobile".equals(mode) ? MOBILE_UA : "desktop".equals(mode) ? DESKTOP_UA : null);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(w, true);
        tvNoImages(w);
        final String own = host == null ? "" : stripWww(host);
        w.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if (v != hvWeb) return hvBlank();
                if (isBlocked(r.getUrl().getHost())) return hvBlank();
                hvRecord(r);
                // Нужни са само адресите: самото видео не се тегли.
                if (tvSearchMedia(r)) return hvBlank();
                return super.shouldInterceptRequest(v, r);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String sch = r.getUrl().getScheme();
                if (!"http".equals(sch) && !"https".equals(sch)) return true;
                String h = r.getUrl().getHost();
                return r.isForMainFrame() && h != null && !own.isEmpty()
                        && !(h.equals(own) || h.endsWith("." + own));
            }

            @Override
            public void onPageFinished(WebView v, String u) {
                if (v != hvWeb || hvPageReady || u == null || !u.startsWith("http")) return;
                hvPageReady = true;
                hvReadyAt = SystemClock.uptimeMillis();
                hvNewAt = hvReadyAt;
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError err) {
                if (v != hvWeb || r == null || !r.isForMainFrame()) return;
                String d = err == null ? "" : String.valueOf(err.getDescription());
                if (d.contains("ERR_ABORTED")) return;
                hvEndSoon();
            }

            @Override
            public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse resp) {
                if (v != hvWeb || r == null || resp == null || !r.isForMainFrame()) return;
                if (resp.getStatusCode() == 404 || resp.getStatusCode() == 410) hvGone = true;
                if (resp.getStatusCode() >= 400) hvEndSoon();
            }

            @Override
            public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) {
                hvEndSoon();
                return true;
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback cb) {
                cb.onCustomViewHidden();
            }
        });
        return w;
    }

    // Запомня адресите на плейлисти (с Referer, Origin и User-Agent на заявката), които страницата иска.
    private void hvRecord(WebResourceRequest r) {
        String url = r.getUrl().toString();
        if (mediaKind(url) != 1) return;
        HashMap<String, String> h = new HashMap<>();
        Map<String, String> rh = r.getRequestHeaders();
        if (rh != null) {
            for (Map.Entry<String, String> en : rh.entrySet()) {
                String k = en.getKey();
                if (k.equalsIgnoreCase("Referer")) h.put("Referer", en.getValue());
                else if (k.equalsIgnoreCase("Origin")) h.put("Origin", en.getValue());
                else if (k.equalsIgnoreCase("User-Agent")) h.put("User-Agent", en.getValue());
            }
        }
        String pu = hvPageUrl;
        if (!h.containsKey("Referer") && pu != null && !pu.isEmpty()) h.put("Referer", pu);
        synchronized (hvPlaylists) {
            if (hvPlaylists.containsKey(url)) return;
            hvPlaylists.put(url, h);
            while (hvPlaylists.size() > 15) {
                hvPlaylists.remove(hvPlaylists.keySet().iterator().next());
            }
        }
        hvNewAt = SystemClock.uptimeMillis();
    }

    private void hvEndSoon() {
        final int g = hvGen;
        ui.post(new Runnable() {
            @Override
            public void run() {
                if (g == hvGen) hvEnd();
            }
        });
    }

    private final Runnable hvPageTimeout = new Runnable() {
        @Override
        public void run() {
            if (hvRunning && !hvEnding) hvEnd();
        }
    };

    // „Бутане“ на страницата: без звук, пуска плейъра, натиска върху него и сменя източника.
    private final Runnable hvTick = new Runnable() {
        @Override
        public void run() {
            final WebView w = hvWeb;
            if (!hvRunning || w == null || hvEnding) return;
            long now = SystemClock.uptimeMillis();
            int n = hvPoke++;
            if (hvPageReady) {
                w.evaluateJavascript(TV_MUTE_JS, null);
                w.evaluateJavascript(TV_PLAY_JS, null);
                hvScan(w);
                if (n % 2 == 1) hvNextSource(w);
                if (n == 1 || n == 4 || n == 7) hvTap(w);
            }
            int got;
            synchronized (hvPlaylists) {
                got = hvPlaylists.size();
            }
            long sinceReady = hvPageReady ? now - hvReadyAt : 0;
            boolean enough = hvPageReady && got > 0 && sinceReady >= 10000 && now - hvNewAt >= 6000;
            boolean late = hvPageReady && sinceReady >= 26000;
            if (enough || late) {
                hvEnd();
                return;
            }
            ui.postDelayed(this, 2500);
        }
    };

    private void hvScan(final WebView w) {
        final int gen = hvGen;
        w.evaluateJavascript(TV_RES_JS, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String v) {
                if (!hvRunning || w != hvWeb || gen != hvGen || v == null || v.length() < 6) return;
                String t = v.substring(1, v.length() - 1).replace("\\n", "\n").replace("\\/", "/")
                        .replace("\\u0026", "&");
                for (String u : t.split("\n")) {
                    u = u.trim();
                    if (!u.startsWith("http")) continue;
                    synchronized (hvPlaylists) {
                        if (hvPlaylists.containsKey(u) || hvPlaylists.size() >= 15) continue;
                        HashMap<String, String> h = new HashMap<>();
                        String pu = w.getUrl();
                        if (pu != null) h.put("Referer", pu);
                        hvPlaylists.put(u, h);
                    }
                    hvNewAt = SystemClock.uptimeMillis();
                }
            }
        });
    }

    private void hvNextSource(final WebView w) {
        final int gen = hvGen;
        if (hvSelecting || SystemClock.uptimeMillis() < hvNextAt || hvSelectors.size() >= 6) return;
        hvSelecting = true;
        w.evaluateJavascript(TV_NEXT_SOURCE_JS.replace("__SEEN__", new JSONArray(hvSelectors).toString()),
                new ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        if (w != hvWeb || gen != hvGen) return;
                        hvSelecting = false;
                        if (value == null) return;
                        try {
                            String key = new JSONArray("[" + value + "]").optString(0);
                            if (!key.isEmpty()) {
                                hvSelectors.add(key);
                                hvNextAt = SystemClock.uptimeMillis() + 5000;
                            }
                        } catch (Exception ignored) {
                            // няма друг източник за натискане
                        }
                    }
                });
    }

    private void hvTap(final WebView w) {
        final int gen = hvGen;
        w.evaluateJavascript(TV_RECT_JS, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String v) {
                if (!hvRunning || w != hvWeb || gen != hvGen || v == null) return;
                String t = v.replace("\"", "").trim();
                int k = t.indexOf(',');
                if (k < 1) return;
                try {
                    float fx = Float.parseFloat(t.substring(0, k));
                    float fy = Float.parseFloat(t.substring(k + 1));
                    tapAt(w, fx * w.getWidth(), fy * w.getHeight());
                } catch (NumberFormatException ignored) {
                    // няма достоверен център: не се натиска
                }
            }
        });
    }

    private final Runnable hvProbeTimeout = new Runnable() {
        @Override
        public void run() {
            if (!hvRunning || hvPos >= hvJobs.size()) return;
            if (hvTask != null) hvTask.cancel(true);
            hvJobDone(hvGen, hvJobs.get(hvPos), new ArrayList<String[]>(), 0, new boolean[0], false);
        }
    };

    // Времето за страницата изтече: тя се затваря, а запазените и намерените потоци се проверяват.
    private void hvEnd() {
        if (!hvRunning || hvEnding || hvPos >= hvJobs.size()) return;
        hvEnding = true;
        ui.removeCallbacks(hvTick);
        ui.removeCallbacks(hvPageTimeout);
        final int gen = hvGen;
        final HvJob job = hvJobs.get(hvPos);
        final TvSrc s = job.c.srcs.get(job.si);
        final boolean loaded = hvPageReady;
        final ArrayList<String> urls = new ArrayList<>();
        final HashMap<String, HashMap<String, String>> hs = new HashMap<>();
        synchronized (hvPlaylists) {
            for (Map.Entry<String, HashMap<String, String>> en : hvPlaylists.entrySet()) {
                urls.add(en.getKey());
                hs.put(en.getKey(), en.getValue());
            }
        }
        hvClosePage();
        final ArrayList<String[]> own = new ArrayList<>();
        if (!s.stream.isEmpty()) own.add(new String[]{s.stream, s.ref, s.org, s.ua});
        for (String[] al : s.alts) own.add(new String[]{al[0], al[1], al[2], al[3]});
        final String ua = tvUaOf(s);
        // Без отговор от страницата (няма интернет, сайтът не работи) нищо не се отбелязва за счупено.
        final boolean check = loaded || !urls.isEmpty();
        hvTask = TV_SEARCH_NET.submit(new Runnable() {
            @Override
            public void run() {
                final boolean[] alive = new boolean[own.size()];
                final HashSet<String> known = new HashSet<>();
                long dl = SystemClock.uptimeMillis() + 15000;
                for (int i = 0; i < own.size(); i++) {
                    alive[i] = true; // непроверен = жив
                    if (!check || SystemClock.uptimeMillis() > dl || Thread.currentThread().isInterrupted()) continue;
                    String[] o = own.get(i);
                    HashMap<String, String> oh = new HashMap<>();
                    if (!o[1].isEmpty()) oh.put("Referer", o[1]);
                    if (!o[2].isEmpty()) oh.put("Origin", o[2]);
                    String[] res = tvFetchPlaylist(o[0], oh, o[3].isEmpty() ? ua : o[3], SystemClock.uptimeMillis() + 6000);
                    alive[i] = res != null && (res[1].contains("#EXTM3U") || res[1].contains("<MPD"));
                }
                for (int i = 0; i < own.size(); i++) {
                    if (alive[i]) known.add(tvStreamKey(own.get(i)[0]));
                }
                final ArrayList<String[]> found = urls.isEmpty() ? new ArrayList<String[]>()
                        : tvSearchProbe(urls, hs, known, ua);
                final int cand = urls.size();
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        hvJobDone(gen, job, found, cand, alive, check);
                    }
                });
            }
        });
        ui.removeCallbacks(hvProbeTimeout);
        ui.postDelayed(hvProbeTimeout, 15000 + TV_SEARCH_PROBE_MS + 8000);
    }

    private void hvJobDone(int gen, HvJob job, ArrayList<String[]> found, int candidates,
                           boolean[] alive, boolean checked) {
        if (!hvRunning || gen != hvGen) return;
        hvGen++;
        ui.removeCallbacks(hvProbeTimeout);
        hvTask = null;
        TvSrc s = job.c.srcs.get(job.si);
        boolean changed = false;
        int have = (s.stream.isEmpty() ? 0 : 1) + s.alts.size();
        if (checked && alive.length == have) {
            long now = System.currentTimeMillis();
            int k = 0;
            if (!s.stream.isEmpty()) {
                if (!alive[k]) {
                    if (s.fails == 0) {
                        s.fails = 1;
                        s.failAt = now;
                        changed = true;
                    }
                } else if (s.fails != 0) {
                    s.fails = 0;
                    changed = true;
                }
                k++;
            }
            for (String[] al : s.alts) {
                int f = tvAltFails(al);
                if (!alive[k]) {
                    if (f == 0) {
                        al[4] = "1";
                        changed = true;
                    }
                } else if (f != 0) {
                    al[4] = "0";
                    changed = true;
                }
                k++;
            }
        }
        int added = 0;
        for (String[] f : found) {
            if (tvKeepStream(job.c, s, new String[]{f[0], f[1], f[2], f[3], "0"}) > 0) added++;
        }
        if (added > 0) {
            hvAdded += added;
            hvTouched.add(job.c.id);
            changed = true;
        }
        // Работи ли източникът: намерен е нов проверен поток или запазеният още отговаря.
        // Неработещ канал се връща само с нов проверен поток, за да не се върти напразно.
        boolean parked = tvParked.contains(job.c);
        boolean live = false;
        if (checked) {
            for (boolean b : alive) {
                if (b) live = true;
            }
        }
        boolean good = !found.isEmpty() || (live && !parked);
        long nowT = System.currentTimeMillis();
        if (good) {
            if (s.bad != 0) {
                s.bad = 0;
                s.chk = nowT;
                changed = true;
            }
        } else if ((checked || hvGone) && (s.chk == 0 || nowT - s.chk > TV_CHK_GAP)) {
            s.bad++;
            s.chk = nowT;
            changed = true;
        }
        if (parked && !found.isEmpty()) {
            tvParked.remove(job.c);
            tvChans.add(job.c);
            hvReturned++;
            hvTouched.add(job.c.id);
            changed = true;
            logEvent("ТВ: „" + job.c.name + "“ се върна от неработещи", true);
        }
        if (candidates == 0) hvEmpty++;
        if (changed) tvSave();
        hvPages++;
        hvPos++;
        hvUi(null);
        ui.removeCallbacks(hvNextRun);
        ui.postDelayed(hvNextRun, 300);
    }

    private void hvClosePage() {
        ui.removeCallbacks(hvTick);
        WebView w = hvWeb;
        hvWeb = null;
        if (w == null) return;
        try {
            w.stopLoading();
        } catch (Exception ignored) {
            // страницата вече е затворена
        }
        try {
            if (hvHost != null) hvHost.removeView(w);
        } catch (Exception ignored) {
            // вече е махната
        }
        try {
            w.destroy();
        } catch (Exception ignored) {
            // вече е унищожена
        }
    }

    private void hvStop(boolean silent) {
        hvFinish(true, silent);
    }

    private void hvFinish(boolean stopped, boolean silent) {
        if (!hvRunning && hvLayer == null) return;
        hvRunning = false;
        hvGen++;
        ui.removeCallbacks(hvNextRun);
        ui.removeCallbacks(hvTick);
        ui.removeCallbacks(hvPageTimeout);
        ui.removeCallbacks(hvProbeTimeout);
        if (hvTask != null) {
            hvTask.cancel(true);
            hvTask = null;
        }
        TV_SEARCH_NET.purge();
        hvClosePage();
        if (hvLayer != null) {
            try {
                root.removeView(hvLayer);
            } catch (Exception ignored) {
                // слоят вече е махнат
            }
        }
        hvLayer = null;
        hvHost = null;
        hvLine = null;
        hvCount = null;
        hvSub = null;
        hvBar = null;
        logEvent("ТВ: обновяването на потоците " + (stopped ? "е спряно" : "приключи") + ": страници " + hvPages
                + " от " + hvJobs.size() + ", нови потоци " + hvAdded + ", върнати " + hvReturned, true);
        if (tvPanelShown()) tvFill(null);
        if (silent || isFinishing()) return;
        LinearLayout card = tvCard(stopped ? "Спряно" : "Готово",
                "Проверени страници: " + hvPages + " от " + hvJobs.size()
                        + "\nНови потоци: " + hvAdded
                        + "\nКанали с промени: " + hvTouched.size()
                        + (hvReturned > 0 ? "\nВърнати от неработещи: " + hvReturned : "")
                        + "\nСтраници без видео адреси: " + hvEmpty);
        LinearLayout ok = tvChoice(null, "Добре", null, 1, new Runnable() {
            @Override
            public void run() {
                tvDialogClose();
            }
        });
        card.addView(ok, lpTopW(MP, u(62), u(24)));
        tvDialogShow(card, 760, ok);
    }

    // ====================== ОЩЕ ПОТОЦИ ПРИ НУЖДА ======================
    // Само докато каналът се гледа и само когато си поискал: ◀ без друг поток на сайта, или
    // „Обнови потоците“ в менюто на канала. Скритата страница на сайта се отваря за кратко, събират
    // се плейлистите, които тя поиска, и всеки се проверява с една малка заявка: истински ли е,
    // на живо ли е, и не е ли просто вариант (качество) на поток, който вече имаме. Новите
    // стават резервни потоци на сайта (до три общо с основния).

    private boolean tvSearching;
    private boolean tvSearchChecking;
    private boolean tvSearchPageReady;

    // ---- прозорче „Търсене на още потоци“: показва на кой етап е търсенето ----
    private LinearLayout tvSearchPanel;
    private TextView[] tvSearchRows;
    private TextView tvSearchPanelSub;
    private int tvSearchPhaseNow=-1;
    private static final String[] TV_SEARCH_PHASES={"Отваря се страницата","Търсят се възможни видео адреси","Проверяват се плейлистите","Запис на новите потоци"};
    private final Runnable tvSearchPanelHideRun=new Runnable(){@Override public void run(){tvSearchPanelHide();}};

    private void tvSearchPanelShow(String site,String channel){
        if(nativeLayer==null)return;
        ui.removeCallbacks(tvSearchPanelHideRun);
        if(tvSearchPanel==null){
            tvSearchPanel=new LinearLayout(this);tvSearchPanel.setOrientation(LinearLayout.VERTICAL);tvSearchPanel.setPadding(u(30),u(24),u(30),u(22));
            tvSearchPanel.setBackground(TvTheme.panel(u(18),0xF20E1F35,TvTheme.OUTLINE,U));
            tvSearchPanel.addView(text("Търсене на още потоци",30,TvTheme.TEXT,tfCondBold,true));
            tvSearchPanelSub=text("",20,TvTheme.MUTED,tfMedium,true);tvSearchPanel.addView(tvSearchPanelSub,lpTopW(MP,WC,u(6)));
            ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setIndeterminate(true);
            bar.getIndeterminateDrawable().setColorFilter(TvTheme.BLUE,PorterDuff.Mode.SRC_IN);
            tvSearchPanel.addView(bar,lpTopW(MP,u(10),u(16)));
            tvSearchRows=new TextView[TV_SEARCH_PHASES.length];
            for(int i=0;i<tvSearchRows.length;i++){tvSearchRows[i]=text("",22,TvTheme.MUTED,tfMedium,true);tvSearchPanel.addView(tvSearchRows[i],lpTopW(MP,WC,u(i==0?18:10)));}
            tvSearchPanel.addView(text("Назад — отказ",18,TvTheme.MUTED,tfMedium,true),lpTopW(MP,WC,u(18)));
            tvSearchPanel.setFocusable(false);
            FrameLayout.LayoutParams l=new FrameLayout.LayoutParams(u(600),WC,Gravity.TOP|Gravity.END);l.topMargin=u(110);l.rightMargin=u(48);
            nativeLayer.addView(tvSearchPanel,l);
        }
        tvSearchPanelSub.setText(site+"  •  "+channel);
        tvSearchPanel.setVisibility(View.VISIBLE);
        tvSearchPhase(0);
    }

    private void tvSearchPhase(int phase){
        if(tvSearchPanel==null || tvSearchRows==null)return;
        tvSearchPhaseNow=phase;
        for(int i=0;i<tvSearchRows.length;i++){
            String mark=i<phase?"✓":i==phase?"…":"○";
            tvSearchRows[i].setText(mark+"   "+TV_SEARCH_PHASES[i]);
            tvSearchRows[i].setTextColor(i<phase?TvTheme.PLAYING:i==phase?TvTheme.FOCUS:TvTheme.MUTED);
        }
    }

    private void tvSearchPanelHide(){
        ui.removeCallbacks(tvSearchPanelHideRun);
        if(tvSearchPanel!=null)tvSearchPanel.setVisibility(View.GONE);
        tvSearchPhaseNow=-1;
    }

    // Назад по време на търсене: спира го, а каналът си продължава.
    private void tvSearchCancel(){
        tvSearchGen++;
        tvSearching=false;tvSearchChecking=false;tvSearchTune=false;tvCapturing=false;
        ui.removeCallbacks(tvPokeRun);ui.removeCallbacks(tvPokeFallback);
        ui.removeCallbacks(tvSearchEndRun);ui.removeCallbacks(tvSearchProbeTimeout);
        if(web!=null && web==tvSearchWeb)tvDropWeb();
        tvSearchWeb=null;
        if(tvSearchTask!=null){tvSearchTask.cancel(true);tvSearchTask=null;}
        TV_SEARCH_NET.purge();
        tvSearchPanelHide();
        tvShowBanner(2500,"Търсенето е спряно");
    }
    private long tvSearchDeadline;
    private volatile WebView tvSearchWeb;
    private Future<?> tvSearchTask;
    private static final ThreadPoolExecutor TV_SEARCH_NET = new ThreadPoolExecutor(0,1,15,TimeUnit.SECONDS,
            new LinkedBlockingQueue<Runnable>(),lowPriority("tvs-stream"));
    private int tvSearchSi = -1;
    private boolean tvSearchTune;                // след търсенето да се мине на първия нов поток
    private int tvSearchGen;
    private TvChan tvMoreChan;                   // канал, за който от менюто е поискано търсене след пускане
    private final HashSet<String> tvSearchSelectors = new HashSet<>();
    private long tvSearchNextAt;
    private boolean tvSearchSelecting;
    private static final long TV_SEARCH_MS = 30000;
    private static final long TV_SEARCH_PROBE_MS = 24000;
    private long tvSearchBusyUntil;              // до кога скритата страница може да натоварва кутията

    private static boolean tvSearchMedia(WebResourceRequest request){
        Uri uri=request.getUrl();
        if(mediaKind(uri.toString())!=0)return true;
        String path=nz(uri.getPath()).toLowerCase(Locale.ROOT);
        if(path.matches(".*\\.(ts|m4s|aac|mp3|webm|ogg|m4a)$"))return true;
        Map<String,String> headers=request.getRequestHeaders();
        if(headers!=null)for(Map.Entry<String,String> header:headers.entrySet()){
            if("Range".equalsIgnoreCase(header.getKey()))return true;
            if("Sec-Fetch-Dest".equalsIgnoreCase(header.getKey())
                    && ("audio".equalsIgnoreCase(header.getValue()) || "video".equalsIgnoreCase(header.getValue())))return true;
        }
        return false;
    }

    // Страницата е без звук; текущият поток продължава в родния плеър.
    private static final String TV_MUTE_JS =
            "(function(){try{function m(){if(window.__tvsitesSound)return;var a=document.querySelectorAll('video,audio');"
                    + "for(var i=0;i<a.length;i++){try{a[i].muted=true;a[i].volume=0;}catch(e){}}}"
                    + "m();if(!window.__tvm){window.__tvm=1;"
                    + "document.addEventListener('play',function(e){if(window.__tvsitesSound)return;try{e.target.muted=true;"
                    + "e.target.volume=0;}catch(x){}},true);"
                    + "var t=0;new MutationObserver(function(){if(t)return;"
                    + "t=setTimeout(function(){t=0;m();},500);}).observe(document.documentElement,"
                    + "{childList:true,subtree:true});}}catch(e){}})()";

    private static final String TV_NEXT_SOURCE_JS = "(function(seen){\n  var chosen='';\n  function walk(d,depth){\n    if(chosen || depth>3)return;\n    try{\n      var items=d.querySelectorAll('button,a,[role=\"button\"],input[type=\"button\"],input[type=\"submit\"],option,[data-player],[data-source],[data-server],[data-stream]');\n      for(var i=0;i<items.length;i++){\n        var e=items[i],label=(e.getAttribute('aria-label')||e.textContent||e.value||'').replace(/\\s+/g,' ').trim();\n        var marked=e.getAttribute('data-player')||e.getAttribute('data-source')||e.getAttribute('data-server')||e.getAttribute('data-stream')||'';\n        if(!/^(?:пле(?:йъ|й|ъ|е)?р|player|поток|stream|източник|source|сървър|server)\\s*[#№:_-]?\\s*(?:[1-6]|[a-f])(?:\\s*(?:hd|sd|резервен|backup))?$/i.test(label) && !/^[1-6]$/.test(marked))continue;\n        var r=e.getBoundingClientRect();if(e.tagName!=='OPTION' && (r.width<2 || r.height<2))continue;\n        var key=(d.URL||'').split('?')[0]+'|'+label+'|'+marked;\n        if(seen.indexOf(key)>=0)continue;\n        chosen=key;\n        if(e.tagName==='OPTION'){e.parentNode.value=e.value;e.parentNode.dispatchEvent(new Event('change',{bubbles:true}));}else e.click();\n        return;\n      }\n      var frames=d.querySelectorAll('iframe');\n      for(var n=0;n<frames.length&&!chosen;n++){try{if(frames[n].contentDocument)walk(frames[n].contentDocument,depth+1);}catch(ignored){}}\n    }catch(ignored){}\n  }\n  walk(document,0);return chosen;\n})(__SEEN__)\n";

    private void tvSearchNextSource(){
        final WebView page=tvSearchWeb;final int generation=tvSearchGen;
        if(page==null || !tvSearching || tvSearchChecking || tvSearchSelecting
                || SystemClock.uptimeMillis()<tvSearchNextAt || tvSearchSelectors.size()>=6)return;
        tvSearchSelecting=true;
        page.evaluateJavascript(TV_NEXT_SOURCE_JS.replace("__SEEN__",new JSONArray(tvSearchSelectors).toString()),value->{
            if(page!=tvSearchWeb || generation!=tvSearchGen)return;
            tvSearchSelecting=false;
            if(value==null)return;
            try{String key=new JSONArray("["+value+"]").optString(0);if(!key.isEmpty()){
                tvSearchSelectors.add(key);tvSearchNextAt=SystemClock.uptimeMillis()+5000;
            }}catch(Exception ignored){}
        });
    }

    private void tvMoreStart(boolean thenTune) {
        TvChan c = tvCur;
        if (!tvMode || c == null) return;
        if (tvSearching) {
            tvSearchTune = tvSearchTune || thenTune;
            tvShowBanner(0, "Още търся потоци…");
            return;
        }
        int si = tvSrcNowIdx();
        if (si < 0 || si >= c.srcs.size()) return;
        TvSrc s = c.srcs.get(si);
        if (tvSite) {
            // Страницата вече е отворена и се гледа: търсенето минава през нашия плеър.
            tvMoreChan = c;
            tvTuneStream(c, si, TV_HUNT);
            return;
        }
        if (!tvPlaying || tvCapturing || !tvCapturable(s)) {
            tvShowBanner(2500, "Няма друг поток на този сайт · → за друг сайт");
            return;
        }
        tvSearching = true;
        tvSearchChecking = false;
        tvSearchPageReady=false;
        tvSearchDeadline=SystemClock.uptimeMillis()+60000;
        tvSearchBusyUntil = tvSearchDeadline + TV_SEARCH_PROBE_MS + 500;
        tvSearchSi = si;
        tvSearchTune = thenTune;
        tvSearchSelectors.clear();
        tvSearchNextAt=0;
        tvSearchSelecting=false;
        ++tvSearchGen;
        tvCapturing = true;
        tvReloaded = true; // страницата не се презарежда: плеърът свири и търсенето е кратко
        tvCapSrc = si;
        tvTrying = false;
        ui.removeCallbacks(tvStallRun);
        ui.removeCallbacks(tvSeekRun);
        tvPokeN = 0;
        logEvent("ТВ: търся още потоци в " + s.site, true);
        tvShowBanner(0, "Търся още потоци…");
        tvSearchPanelShow(s.site, c.name);
        try {
            tvOpenHidden(s, true);
        } catch (Exception e) {
            logEvent("ТВ: търсенето не започна (" + e.getClass().getSimpleName() + ")");
            tvSearchEnd();
            return;
        }
        ui.removeCallbacks(tvSearchEndRun);
        ui.postDelayed(tvSearchEndRun,Math.max(0,tvSearchDeadline-SystemClock.uptimeMillis()));
    }

    private final Runnable tvSearchEndRun = new Runnable() {
        @Override
        public void run() {
            tvSearchEnd();
        }
    };

    // Времето за търсене изтече: страницата се затваря, а намерените плейлисти се проверяват.
    private void tvSearchEnd() {
        ui.removeCallbacks(tvSearchEndRun);
        if (!tvSearching || tvSearchChecking) return;
        final TvChan c = tvCur;
        final int si = tvSearchSi;
        final boolean thenTune = tvSearchTune;
        final int gen = tvSearchGen;
        tvSearchChecking = true;
        final ArrayList<String> urls = new ArrayList<>();
        final HashMap<String, HashMap<String, String>> hs = new HashMap<>();
        synchronized (mediaPlaylists) {
            for (Map.Entry<String, HashMap<String, String>> en : mediaPlaylists.entrySet()) {
                urls.add(en.getKey());
                hs.put(en.getKey(), en.getValue());
            }
        }
        tvCapturing = false;
        ui.removeCallbacks(tvPokeRun);
        ui.removeCallbacks(tvPokeFallback);
        if(web==tvSearchWeb)tvDropWeb();
        tvSearchWeb=null;
        if (!tvMode || c == null || si < 0 || si >= c.srcs.size()) return;
        TvSrc s = c.srcs.get(si);
        // Известните потоци не се дублират; резервите могат да идват от различен CDN.
        final HashSet<String> known = new HashSet<>();
        if (!s.stream.isEmpty() && (s.stream.equals(tvTryUrl)
                || (s.fails == 0 && !tvSessBad.contains(s.stream)))) {
            known.add(tvStreamKey(s.stream));
        }
        for (String[] al : s.alts) {
            if (al[0].equals(tvTryUrl) || (tvAltFails(al) == 0 && !tvSessBad.contains(al[0]))) {
                known.add(tvStreamKey(al[0]));
            }
        }
        final String ua = tvUaOf(s);
        if (urls.isEmpty()) {
            tvSearchDone(c, si, new ArrayList<String[]>(), 0, thenTune, gen);
            return;
        }
        tvShowBanner(0, "Проверявам намерените потоци…");
        tvSearchPhase(2);
        final int cand = urls.size();
        ui.postDelayed(tvSearchProbeTimeout,TV_SEARCH_PROBE_MS+500);
        tvSearchTask=TV_SEARCH_NET.submit(new Runnable() {
            @Override
            public void run() {
                final ArrayList<String[]> found = tvSearchProbe(urls, hs, known, ua);
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        tvSearchDone(c, si, found, cand, thenTune, gen);
                    }
                });
            }
        });
    }

    private final Runnable tvSearchProbeTimeout=()->{
        if(!tvSearching || !tvSearchChecking)return;
        tvSearchDone(tvCur,tvSearchSi,new ArrayList<String[]>(),0,tvSearchTune,tvSearchGen);
    };

    // Проверява плейлистите един по един. Връща {адрес, Referer, Origin, User-Agent} на всеки нов,
    // истински и отделен поток. Работи в отделна нишка.
    private ArrayList<String[]> tvSearchProbe(ArrayList<String> urls,
                                              HashMap<String, HashMap<String, String>> hs,
                                              HashSet<String> known,
                                              String defUa) {
        ArrayList<String[]> out = new ArrayList<>();
        HashSet<String> covered = new HashSet<>();
        long deadline=SystemClock.uptimeMillis()+TV_SEARCH_PROBE_MS;
        int tried = 0;
        for (String u : urls) {
            if (Thread.currentThread().isInterrupted() || SystemClock.uptimeMillis()>=deadline
                    || out.size() >= TV_MAX_ALTS + 1 || tried >= 10) break;
            String key = tvStreamKey(u);
            boolean isKnown = known.contains(key);
            // Вариант (качество) на плейлист, който вече сме видели: не е отделен поток.
            if (!isKnown && covered.contains(key)) continue;
            String host = hostOf(u);
            if (isBlocked(host)) continue;
            tried++;
            HashMap<String, String> h = hs.get(u);
            String ua = h != null && h.get("User-Agent") != null ? h.get("User-Agent") : defUa;
            String[] r = tvFetchPlaylist(u, h, ua,deadline);
            if (r == null) continue;
            String t = r[1].trim();
            if (t.startsWith("﻿")) t = t.substring(1);
            boolean valid = false;
            if (t.startsWith("#EXTM3U")) {
                if (t.contains("#EXT-X-STREAM-INF")) {
                    // Главен плейлист: качествата му не са отделни потоци.
                    tvCoverVariants(t, r[0], covered);
                    covered.add(key);
                    valid = true;
                } else if (t.contains("#EXTINF") && !t.contains("#EXT-X-ENDLIST")) {
                    valid = true; // плейлист на живо, без главен (или главният не е хванат)
                }
            } else if (t.contains("<MPD") && t.contains("type=\"dynamic\"")) {
                valid = true;
            }
            if (!valid || isKnown) continue;
            String ref = h != null ? nz(h.get("Referer")) : "";
            String org = h != null ? nz(h.get("Origin")) : "";
            out.add(new String[]{u, ref, org, ua});
            covered.add(key);
        }
        return out;
    }

    // Адресите на качествата и записите в главния плейлист се отбелязват като „вече покрити“.
    private static void tvCoverVariants(String text, String baseUrl, HashSet<String> covered) {
        java.net.URL base;
        try {
            base = new java.net.URL(baseUrl);
        } catch (Exception e) {
            return;
        }
        boolean next = false;
        for (String raw : text.split("\n")) {
            String ln = raw.trim();
            if (ln.isEmpty()) continue;
            if (ln.startsWith("#")) {
                if (ln.startsWith("#EXT-X-STREAM-INF")) next = true;
                int q = ln.indexOf("URI=\"");
                if (q >= 0) {
                    int e = ln.indexOf('"', q + 5);
                    if (e > q) tvCoverOne(base, ln.substring(q + 5, e), covered);
                }
                continue;
            }
            if (next) {
                tvCoverOne(base, ln, covered);
                next = false;
            }
        }
    }

    private static void tvCoverOne(java.net.URL base, String ref, HashSet<String> covered) {
        try {
            covered.add(tvStreamKey(new java.net.URL(base, ref).toString()));
        } catch (Exception ignored) {
            // неразбираем адрес: не се отбелязва
        }
    }

    // Ключ на потока без временните параметри за достъп и качеството:
    // същият поток с нов знак (token) е същият поток.
    private static String tvStreamKey(String url) {
        if (url == null) return "";
        try {
            Uri u = Uri.parse(url);
            StringBuilder sb = new StringBuilder(nz(u.getHost()).toLowerCase(Locale.ROOT));
            if(u.getPort()!=-1)sb.append(':').append(u.getPort());
            for (String seg : nz(u.getPath()).split("/")) {
                if (seg.isEmpty()) continue;
                sb.append('/').append(seg);
            }
            ArrayList<String> parameters=new ArrayList<>(u.getQueryParameterNames());Collections.sort(parameters);
            for(String parameter:parameters){String name=parameter.toLowerCase(Locale.ROOT);
                if(!name.matches("token|access_token|auth|authorization|signature|sig|sign|expires|expiry|exp|hdnea|hmac|hash|session|sessionid|quality|resolution|bitrate|bandwidth|_=.*|_")){
                    sb.append('&').append(parameter).append('=');for(String value:u.getQueryParameters(parameter))sb.append(value).append(',');
                }
            }
            return sb.toString();
        } catch (Exception e) {
            return url;
        }
    }

    // Малка заявка за плейлиста: {краен адрес, текст} или null.
    private static String[] tvFetchPlaylist(String url, HashMap<String, String> h, String ua,long deadline) {
        java.net.HttpURLConnection con = null;
        try {
            con = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            int timeout=(int)Math.max(1,Math.min(6000,deadline-SystemClock.uptimeMillis()));
            con.setConnectTimeout(timeout);
            con.setReadTimeout(timeout);
            con.setInstanceFollowRedirects(true);
            con.setRequestProperty("User-Agent", ua);
            HashMap<String, String> p = new HashMap<>();
            if (h != null) {
                if (h.get("Referer") != null) p.put("Referer", h.get("Referer"));
                if (h.get("Origin") != null) p.put("Origin", h.get("Origin"));
            }
            tvCommonHeaders(p, url);
            for (Map.Entry<String, String> en : p.entrySet()) {
                con.setRequestProperty(en.getKey(), en.getValue());
            }
            con.setRequestProperty("Accept-Encoding", "identity");
            int code = con.getResponseCode();
            if (code < 200 || code >= 300) return null;
            InputStream in = con.getInputStream();
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while (bo.size()<200000 && !Thread.currentThread().isInterrupted()
                    && SystemClock.uptimeMillis()<deadline && (n=in.read(buf))>0)bo.write(buf,0,n);
            in.close();
            if(Thread.currentThread().isInterrupted() || SystemClock.uptimeMillis()>=deadline)return null;
            return new String[]{con.getURL().toString(), bo.toString("UTF-8")};
        } catch (Exception e) {
            return null;
        } finally {
            if (con != null) con.disconnect();
        }
    }

    // Резултатът от търсенето: новите потоци стават резервни; ако е натиснато ◀ - първият се пуска.
    private void tvSearchDone(TvChan c, int si, ArrayList<String[]> found, int candidates,
                              boolean thenTune, int gen) {
        if (gen != tvSearchGen || !tvSearching || !tvMode || tvCur != c || si < 0 || si >= c.srcs.size()) return;
        thenTune=thenTune || tvSearchTune;
        tvSearching=false;tvSearchChecking=false;tvSearchTune=false;
        ui.removeCallbacks(tvSearchProbeTimeout);
        tvSearchPhase(3);
        ui.removeCallbacks(tvSearchPanelHideRun);ui.postDelayed(tvSearchPanelHideRun,1400);
        if(tvSearchTask!=null){tvSearchTask.cancel(true);tvSearchTask=null;}
        TvSrc s = c.srcs.get(si);
        int added = 0;
        int full=0;
        String firstNew=null;
        for(String[] f:found){int saved=tvKeepStream(c,s,new String[]{f[0],f[1],f[2],f[3],"0"});if(saved>0){added++;if(firstNew==null)firstNew=f[0];}else if(saved<0)full++;}
        if (added > 0) tvSave();
        logEvent("ТВ: още потоци в " + s.site + ": страницата поиска " + candidates
                + " плейлиста, нови потоци " + added);
        if (added == 0) {
            tvShowBanner(3500, full>0?"Всичките "+(TV_MAX_ALTS+1)+" потока работят":"Не намерих нов работещ поток · → за друг сайт");
            return;
        }
        int newIdx=-2;
        if(firstNew!=null){
            if(s.stream.equals(firstNew))newIdx=-1;
            else for(int k=0;k<s.alts.size();k++)if(s.alts.get(k)[0].equals(firstNew)){newIdx=k;break;}
        }
        if (thenTune && newIdx>=-1) {
            tvShowBanner(2500, "Нов поток · " + s.site);
            tvTuneStream(c, si, newIdx);
        } else {
            tvShowBanner(4000, "Добавих " + added + (added == 1 ? " нов поток" : " нови потока")
                    + " към " + s.site);
        }
    }
    // ====================== НОВИЯТ ВИД: лога, категории, плочки ======================
    // Логата се теглят само докато е отворен екранът „Моята телевизия“, по веднъж за всяко лого,
    // и остават на кутията. Докато се гледа канал, нищо не се тегли и екранът не държи памет.

    private static final int TV_HOME = -1, TV_FAVOURITES = -2;

    // ---- таблици: категория и лого по име на канал ----

    private HashMap<String, Integer> tvCatMap;
    private HashMap<String, String[]> tvLogoMap;

    private void tvTablesInit() {
        if (tvCatMap != null) return;
        HashMap<String, Integer> cm = new HashMap<>();
        for (int i = 0; i < TV_CAT_DATA.length; i++) {
            for (String n : TV_CAT_DATA[i].split("\\|")) cm.put(tvKeyName(n), i);
        }
        HashMap<String, String[]> lm = new HashMap<>();
        for (String line : TV_LOGO_DATA.split("\n")) {
            int a = line.indexOf('=');
            if (a <= 0) continue;
            String path = line.substring(a + 1);
            String flag = "";
            int b = path.indexOf('=');
            if (b > 0) {
                flag = path.substring(b + 1);
                path = path.substring(0, b);
            }
            lm.put(tvKeyName(line.substring(0, a)), new String[]{path, flag});
        }
        tvLogoMap = lm;
        tvCatMap = cm;
    }

    // Категория на канал по името му; всичко непознато (и твоите канали) е „Други“.
    private int tvCatOfName(String name) {
        tvTablesInit();
        Integer i = tvCatMap.get(tvKeyName(name));
        return i == null ? TV_CAT_NAMES.length - 1 : i;
    }

    // Какво се рисува върху плочката на един канал.
    private static class TvPic {
        String name = "";
        int cat;                   // категория (цветът на плочката с име)
        String path;               // път до логото или null, ако няма
        boolean light;             // светла плочка (за тъмни лога)
        StaticLayout lay;          // оформеното име (за плочка без лого)
        TextPaint tp;
        float layW, layH;          // за какъв размер е оформено
    }

    private TvPic tvPicFor(String name) {
        tvTablesInit();
        String key = tvKeyName(name);
        TvPic p = new TvPic();
        p.name = name;
        Integer ci = tvCatMap.get(key);
        p.cat = ci == null ? TV_CAT_NAMES.length - 1 : ci;
        String[] lg = tvLogoMap.get(key);
        if (lg != null) {
            p.path = lg[0];
            p.light = lg[1].equals("L");
        }
        return p;
    }

    // ---- логата: теглят се веднъж, пазят се във файл, а в паметта стоят само видимите ----

    private LruCache<String, Bitmap> tvLogoCache;
    private ThreadPoolExecutor tvLogoPool;
    private final HashMap<String, ArrayList<View>> tvLogoWait = new HashMap<>();
    private final HashSet<String> tvLogoFailed = new HashSet<>();   // не се изтегли (до рестарт)
    private final HashSet<String> tvLogoMissing = new HashSet<>();  // няма на кутията (проверено без мрежа)
    private boolean tvLogoLogged;
    private volatile int tvLogoErrRun;          // неуспешни теглия поред (мрежата не отговаря)
    private volatile int tvLogoGeneration;
    private volatile boolean tvLogoOffline;     // няма връзка: логата не се теглят до следващото отваряне

    // Логото от паметта. Ако го няма, зареждането почва (веднъж) и view се прерисува, когато е готово.
    // net: позволено ли е теглене от интернет (на екрана със списъка - да; докато се гледа - не).
    private Bitmap tvLogoGet(String path, View waiter, boolean net) {
        if (tvLogoCache == null) {
            tvLogoCache = new LruCache<String, Bitmap>(4 * 1024 * 1024) {
                @Override
                protected int sizeOf(String k, Bitmap b) {
                    return b.getByteCount();
                }
            };
        }
        Bitmap b = tvLogoCache.get(path);
        if (b != null) return b;
        if (tvLogoGone(path, net)) return null;
        ArrayList<View> w = tvLogoWait.get(path);
        if (w == null) {
            w = new ArrayList<>();
            tvLogoWait.put(path, w);
            tvLogoJob(path, net);
        }
        if (waiter != null && !w.contains(waiter)) w.add(waiter);
        return null;
    }

    private boolean tvLogoGone(String path, boolean net) {
        return tvLogoFailed.contains(path) || (!net && tvLogoMissing.contains(path));
    }

    private void tvLogoJob(final String path, final boolean net) {
        if (tvLogoPool == null) {
            ThreadPoolExecutor ex = new ThreadPoolExecutor(3, 3, 4, TimeUnit.SECONDS,
                    new LinkedBlockingQueue<Runnable>(), new ThreadFactory() {
                @Override
                public Thread newThread(final Runnable r) {
                    Thread t = new Thread(new Runnable() {
                        @Override
                        public void run() {
                            android.os.Process.setThreadPriority(
                                    android.os.Process.THREAD_PRIORITY_BACKGROUND);
                            r.run();
                        }
                    }, "tv-logo");
                    t.setDaemon(true);
                    return t;
                }
            });
            ex.allowCoreThreadTimeOut(true);
            tvLogoPool = ex;
        }
        final int generation = tvLogoGeneration;
        final File dir = new File(getFilesDir(), "tvlogos");
        final int maxW = u(172);
        final int maxH = u(96);
        tvLogoPool.execute(new Runnable() {
            @Override
            public void run() {
                if (generation != tvLogoGeneration) return;
                Bitmap b = null;
                int st = 0; // 0 е готово, 1 няма на кутията, 2 не се изтегли
                try {
                    File f = new File(dir, path.replace('/', '_'));
                    if (!f.exists() || f.length() < 40) {
                        if (!net) st = 1;
                        else if (tvLogoOffline) st = 2;
                        else if (!(dir.isDirectory() || dir.mkdirs()) || !tvLogoDownload(path, f)) st = 2;
                    }
                    if (st == 0) {
                        b = tvLogoDecode(f, maxW, maxH);
                        if (b == null) {
                            f.delete();
                            st = net ? 2 : 1;
                        }
                    }
                } catch (Throwable t) {
                    st = 2;
                }
                final Bitmap fb = b;
                final int fst = st;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (generation == tvLogoGeneration && !isFinishing()) tvLogoDone(path, fb, fst);
                    }
                });
            }
        });
    }

    private void tvLogoDone(String path, Bitmap b, int st) {
        ArrayList<View> w = tvLogoWait.remove(path);
        if (b != null) {
            // Ако никой вече не чака (екранът е затворен), логото не се държи в паметта.
            if (w != null && !w.isEmpty() && tvLogoCache != null) tvLogoCache.put(path, b);
        } else if (st == 2) {
            tvLogoFailed.add(path);
            if (!tvLogoLogged) {
                tvLogoLogged = true;
                logEvent("Лого: не се изтегли " + path);
            }
        } else {
            tvLogoMissing.add(path);
        }
        if (w != null) {
            for (View v : w) {
                if (v.isAttachedToWindow()) v.invalidate();
            }
        }
    }

    // Освобождава паметта на логата (екранът се затваря или започва гледане).
    private void tvLogoTrim() {
        tvLogoGeneration++;
        tvLogoWait.clear();
        if (tvLogoPool != null) tvLogoPool.getQueue().clear();
        if (tvLogoCache != null) tvLogoCache.evictAll();
    }

    // Тегли логото (първо от GitHub, после от огледало) и го записва стегнато до 360 px.
    private boolean tvLogoDownload(String path, File out) {
        String[] urls = {
                "https://raw.githubusercontent.com/tv-logo/tv-logos/" + TV_LOGO_SHA + "/" + path,
                "https://cdn.jsdelivr.net/gh/tv-logo/tv-logos@" + TV_LOGO_SHA + "/" + path};
        for (String us : urls) {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(us).openConnection();
                c.setConnectTimeout(5000);
                c.setReadTimeout(8000);
                c.setRequestProperty("User-Agent", TV_CHK_UA);
                if (c.getResponseCode() != 200) continue;
                InputStream in = c.getInputStream();
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > 3000000) break;
                }
                in.close();
                if (bo.size() > 3000000 || bo.size() < 60) continue;
                if (tvLogoSave(bo.toByteArray(), out)) {
                    tvLogoErrRun = 0;
                    return true;
                }
            } catch (java.net.UnknownHostException | java.net.SocketTimeoutException
                    | java.net.ConnectException t) {
                // Няма връзка: втори адрес не се пробва, а след три такива поред - и следващите логата.
                if (++tvLogoErrRun >= 3) tvLogoOffline = true;
                return false;
            } catch (Throwable t) {
                // следва другият адрес
            } finally {
                if (c != null) c.disconnect();
            }
        }
        return false;
    }

    // Реже прозрачните краища, смалява до 360 px и записва като PNG.
    private boolean tvLogoSave(byte[] data, File out) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        if (o.outWidth <= 0 || o.outHeight <= 0) return false;
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= 360) sample *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        o.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap b = BitmapFactory.decodeByteArray(data, 0, data.length, o);
        if (b == null) return false;
        int w = b.getWidth();
        int h = b.getHeight();
        int[] row = new int[w];
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            b.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                if ((row[x] >>> 24) > 8) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    maxY = y;
                }
            }
        }
        if (maxX < 0) return false; // празна картинка
        Bitmap c = b;
        if (minX > 0 || minY > 0 || maxX < w - 1 || maxY < h - 1) {
            c = Bitmap.createBitmap(b, minX, minY, maxX - minX + 1, maxY - minY + 1);
        }
        float s = 360f / Math.max(c.getWidth(), c.getHeight());
        if (s < 1f) {
            c = Bitmap.createScaledBitmap(c, Math.max(1, Math.round(c.getWidth() * s)),
                    Math.max(1, Math.round(c.getHeight() * s)), true);
        }
        File tmp = new File(out.getParentFile(), out.getName() + "." + Thread.currentThread().getId() + ".tmp");
        FileOutputStream fo = new FileOutputStream(tmp);
        try {
            c.compress(Bitmap.CompressFormat.PNG, 100, fo);
        } finally {
            fo.close();
        }
        return tmp.renameTo(out);
    }

    // Чете записаното лого, смалено до размера, с който се показва.
    private Bitmap tvLogoDecode(File f, int maxW, int maxH) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        if (o.outWidth <= 0 || o.outHeight <= 0) return null;
        int sample = 1;
        while (o.outWidth / (sample * 2) >= maxW && o.outHeight / (sample * 2) >= maxH) sample *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        Bitmap b = BitmapFactory.decodeFile(f.getPath(), o);
        if (b == null) return null;
        float s = Math.min(1f, Math.min(maxW / (float) b.getWidth(), maxH / (float) b.getHeight()));
        if (s < 1f) {
            b = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * s)),
                    Math.max(1, Math.round(b.getHeight() * s)), true);
        }
        return b;
    }

    // ---- рисуване на плочките (общи за всички; само от главната нишка) ----

    private final HashMap<String, TvPic> tvPics = new HashMap<>();
    private final Paint tvPlatePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF tvPlateBox = new RectF();

    private static int tvMix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    // Плочка с логото на канала, а когато няма лого - с името му. Всички екрани рисуват каналите с нея.
    // net: позволено ли е теглене от интернет (в менюто - да, докато се гледа - не).
    private void tvDrawPlate(Canvas cv, RectF box, float radius, String name, View waiter, boolean net) {
        TvPic pic = tvPics.get(name);
        if (pic == null) tvPics.put(name, pic = tvPicFor(name));
        Bitmap logo = pic.path == null ? null : tvLogoGet(pic.path, waiter, net);
        Paint p = tvPlatePaint;
        // Тъмна плочка, светла за тъмни лога или с цвета на категорията под името.
        p.setColor(logo == null ? tvMix(TvTheme.SURFACE_ALT, TV_CAT_COLORS[pic.cat], 0.22f) : pic.light ? 0xFFEFF3F8 : 0xFF1D2834);
        cv.drawRoundRect(box, radius, radius, p);
        if (logo == null) {
            // Докато логото се чака, името е по-бледо.
            tvDrawName(cv, pic, box, pic.path != null && !tvLogoGone(pic.path, net) ? 0x66F4F6F9 : TvTheme.TEXT);
            return;
        }
        float aspect = logo.getWidth() / (float) logo.getHeight();
        float room = box.width() * (aspect > 4.5f ? 0.86f : 0.74f), tall = box.height() * (aspect < 1.35f ? 0.76f : 0.62f);
        float scale = Math.min(room / logo.getWidth(), tall / logo.getHeight());
        float w = logo.getWidth() * scale / 2f, h = logo.getHeight() * scale / 2f;
        tvPlateBox.set(box.centerX() - w, box.centerY() - h, box.centerX() + w, box.centerY() + h);
        p.setColor(Color.WHITE);
        cv.drawBitmap(logo, null, tvPlateBox, p);
    }

    // Името на канала върху плочка без лого: до два реда, шрифтът се смалява, докато се събере, без да реже думи.
    private void tvDrawName(Canvas cv, TvPic pic, RectF box, int color) {
        float scale = pic.lay == null ? 0 : box.width() / pic.layW, tall = pic.lay == null ? 0 : box.height() / pic.layH;
        if (scale < 0.95f || scale > 1.05f || tall < 0.95f || tall > 1.05f) {
            if (pic.tp == null) {
                pic.tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
                pic.tp.setTypeface(tfCondBold);
            }
            int room = Math.max(1, Math.round(box.width() * 0.86f));
            for (float size = box.height() * 0.34f; ; size *= 0.92f) {
                pic.tp.setTextSize(size);
                float widest = 0;
                for (String word : pic.name.split(" ")) widest = Math.max(widest, pic.tp.measureText(word));
                pic.lay = new StaticLayout(pic.name, pic.tp, room, Layout.Alignment.ALIGN_CENTER, 0.98f, 0f, false);
                if (widest <= room && pic.lay.getLineCount() <= 2 && pic.lay.getHeight() <= box.height() * 0.84f || size < box.height() * 0.13f) break;
            }
            pic.layW = box.width(); pic.layH = box.height(); scale = 1f;
        }
        pic.tp.setColor(color);
        cv.save();
        cv.translate(box.centerX(), box.centerY());
        cv.scale(scale, scale);
        cv.translate(-pic.lay.getWidth() / 2f, -pic.lay.getHeight() / 2f);
        pic.lay.draw(cv);
        cv.restore();
    }

    // Само плочката (за лентата върху картината).
    private class TvPlate extends View {
        private final RectF box = new RectF();
        private String name = "";
        TvPlate(Context ctx) { super(ctx); }
        void setChan(String value) { if (!value.equals(name)) { name = value; invalidate(); } }
        @Override
        protected void onDraw(Canvas cv) {
            if (name.isEmpty()) return;
            box.set(0, 0, getWidth(), getHeight());
            tvDrawPlate(cv, box, 10 * U, name, this, !tvMode);
        }
    }

    // ---- таблици: лога и категории по име на канал ----
    private static final String TV_LOGO_SHA = "d32e347bb7c4c640dceec23957802ad9182f58a6";
    private static final String[] TV_CAT_NAMES = {"Български", "Новини", "Спорт", "Филми и сериали", "Документални", "Детски", "Музика", "Чужди", "Други"};
    private static final int[] TV_CAT_COLORS = {0xFF4C8DFF, 0xFFF87171, 0xFF34D399, 0xFFA78BFA, 0xFFFBBF24, 0xFFFB923C, 0xFFF472B6, 0xFF94A3B8, 0xFF2DD4BF};
    // Имената на готовите канали по категория (последната категория „Други“ е за всичко останало).
    private static final String[] TV_CAT_DATA = {
        "БНТ 1|БНТ 2|БНТ 3|БНТ 4|bTV|Nova|Diema|Diema Family|City TV|Kanal 3|Kanal 0|Agro|TVN|Skat TV|TV Evropa|BIT|Alfa TV",
        "Bulgaria On Air|Bulgaria On Air TV|Bulgaria 24|BFM|France 24|Deutsche Welle|Bloomberg|Russia Today|Euronews Bulgaria|Nova News|TRT Haber|Habertürk TV|CNN Türk|NTV|Euronews",
        "Diema Sport|Diema Sport 2|Diema Sport 3|Nova Sport|Max Sport 1|Max Sport 2|Max Sport 3|Max Sport 4|Eurosport 1 BG|Eurosport 2 BG|Match Futbol 1|Match Futbol 2|Match Futbol 3|Ring BG|Sila|FITE|BEK Sports|beIN Sports|Sports TV|TJK TV|TRT Spor|Arena Sport 1|Arena Sport 2|Arena Sport 3|Arena Sport 4|A Spor|BEIN SPORTS HABER",
        "Kino Nova|bTV Action|bTV Cinema|bTV Comedy|bTV Lady|Star Channel|Star Life|Star Crime|AXN|AMC|Epic Drama|Filmbox Stars|Filmbox Extra|Movie Star|Scream|FOX TV|AXN Black|AXN White|FilmBox|FilmBox Plus|Fox Crime|Fox Life|CBS Reality|Comedy Central|TV1000|Cinemax 2|Cinemax|HBO 3|HBO 2|HBO|Btv Story",
        "National Geographic|Nat Geo Wild|Discovery Channel|Investigation Discovery|Animal Planet|Viasat Nature|Viasat Explore|Travel Channel|TLC BG|TLC|DMAX|Docubox|24 Kitchen|TRT Belgesel|Code Fashion|Code Health|VTK|Discovery Science|History Channel|Viasat History|Food Network|Id Xtra",
        "Cartoon Network|Cartoonito|Disney Channel|Nick Jr|Nickelodeon|Nick Toons|Nick Jr RU|Nickelodeon RU|Carousel|TRT Cocuk|Baby TV|Duck TV|Disney Junior|E Kids|Boomerang|Minika GO",
        "Evrokom|Balkanika TV|FEN TV|MTV 00s|MTV Hits|The Voice|Planeta HD BG|Planeta Folk|Power Turk|Kral Pop TV|TRT Muzik|Tatlises TV|Byeaz TV|BG Music Channel|Box TV|Magic TV|DSTV|Tiankov Folk|Fen Folk|Sunrise Music|Mezzo|VH1|MTV Rocks|MTV|Folklor Tv|Rodina Tv|Tiankov Tv",
        "Pervyy Kanal|Russia 1|RU TV|1 HD TV|TRT 1|ATV|Kanal D|Show TV|Star TV|Yaban TV|ARD|ZDF|RTL|PRO 7|WDR|Bayerischer Rundfunk|TV5 Monde|C8 FR|7/8 TV|Fashion TV|Max One|Now TV|TV1|FOX TV (TR)",
    };
    // Име=път на логото в хранилището tv-logo/tv-logos; „=L“ значи светла плочка (тъмно лого).
    private static final String TV_LOGO_DATA = ""
        + "БНТ 1=countries/bulgaria/bnt-1-bg.png\n"
        + "БНТ 2=countries/bulgaria/bnt-2-bg.png\n"
        + "БНТ 3=countries/bulgaria/bnt-3-bg.png\n"
        + "БНТ 4=countries/bulgaria/bnt-4-bg.png\n"
        + "bTV=countries/bulgaria/btv-bg.png\n"
        + "Nova=countries/bulgaria/nova-bg.png\n"
        + "Diema=countries/bulgaria/diema-bg.png\n"
        + "Diema Family=countries/bulgaria/diema-family-bg.png\n"
        + "Kino Nova=countries/bulgaria/kino-nova-bg.png\n"
        + "City TV=countries/bulgaria/city-tv-bg.png\n"
        + "Bulgaria On Air=countries/bulgaria/bulgaria-on-air-bg.png\n"
        + "Bulgaria On Air TV=countries/bulgaria/bulgaria-on-air-bg.png\n"
        + "Evrokom=countries/bulgaria/evrokom-bg.png\n"
        + "Agro=countries/bulgaria/agro-tv-bg.png\n"
        + "Skat TV=countries/bulgaria/skat-bg.png=L\n"
        + "Bulgaria 24=countries/bulgaria/bulgaria-24-bg.png\n"
        + "France 24=countries/international/france-24-int.png\n"
        + "Bloomberg=countries/bulgaria/bloomberg-tv-bulgaria-bg.png\n"
        + "Russia Today=countries/international/russia-today-int.png\n"
        + "Euronews Bulgaria=countries/international/euro-news-int.png\n"
        + "Nova News=countries/bulgaria/nova-news-bg.png\n"
        + "TRT Haber=countries/turkey/trt-haber-hd-tr.png\n"
        + "NTV=countries/turkey/ntv-tr.png\n"
        + "Diema Sport=countries/bulgaria/diema-sport-hd-bg.png\n"
        + "Diema Sport 2=countries/bulgaria/diema-sport2-hd-bg.png\n"
        + "Diema Sport 3=countries/bulgaria/diema-sport3-hd-bg.png\n"
        + "Nova Sport=countries/bulgaria/nova-sport-bg.png\n"
        + "Max Sport 1=countries/bulgaria/max-sport-1-bg.png\n"
        + "Max Sport 2=countries/bulgaria/max-sport-2-bg.png\n"
        + "Max Sport 3=countries/bulgaria/max-sport-3-bg.png\n"
        + "Max Sport 4=countries/bulgaria/max-sport-4-bg.png\n"
        + "Eurosport 1 BG=countries/germany/eurosport-1-de.png\n"
        + "Eurosport 2 BG=countries/germany/eurosport-2-de.png\n"
        + "Match Futbol 1=countries/russia/match-futbol-1-ru.png\n"
        + "Match Futbol 2=countries/russia/match-futbol-2-ru.png\n"
        + "Match Futbol 3=countries/russia/match-futbol-3-ru.png\n"
        + "Ring BG=countries/bulgaria/ring-bg.png\n"
        + "FITE=countries/international/fite-tv-int.png\n"
        + "beIN Sports=countries/international/beinsports/old/stacked/bein-sports-4k-int.png\n"
        + "TJK TV=countries/turkey/tjk-tv-tr.png\n"
        + "TRT Spor=countries/turkey/trt-spor-hd-tr.png\n"
        + "Arena Sport 1=countries/world-europe/arena-sport/arena-sport-1-eu.png\n"
        + "Arena Sport 2=countries/world-europe/arena-sport/arena-sport-2-eu.png\n"
        + "Arena Sport 3=countries/world-europe/arena-sport/arena-sport-3-eu.png\n"
        + "Arena Sport 4=countries/world-europe/arena-sport/arena-sport-4-eu.png\n"
        + "bTV Action=countries/bulgaria/btv-action-bg.png\n"
        + "bTV Cinema=countries/bulgaria/btv-cinema-bg.png\n"
        + "bTV Comedy=countries/bulgaria/btv-comedy-bg.png\n"
        + "bTV Lady=countries/bulgaria/btv-lady-bg.png=L\n"
        + "Star Channel=countries/bulgaria/star-channel-bg.png\n"
        + "Star Life=countries/bulgaria/star-life-bg.png\n"
        + "Star Crime=countries/bulgaria/star-crime-bg.png\n"
        + "AXN=countries/romania/axn-ro.png\n"
        + "AMC=countries/romania/amc-ro.png\n"
        + "Epic Drama=countries/romania/epic-drama-ro.png\n"
        + "Filmbox Stars=countries/international/filmbox-stars-int.png\n"
        + "Filmbox Extra=countries/international/filmbox-extra-hd-int.png\n"
        + "Movie Star=countries/bulgaria/movie-star-bg.png=L\n"
        + "AXN Black=countries/germany/axn-black-de.png\n"
        + "AXN White=countries/germany/axn-white-de.png\n"
        + "FilmBox=countries/international/filmbox-hd-int.png\n"
        + "FilmBox Plus=countries/international/filmbox-plus-int.png\n"
        + "Fox Crime=countries/turkey/fox-crime-tr.png\n"
        + "Fox Life=countries/international/fox-life-int.png\n"
        + "CBS Reality=countries/romania/cbs-reality-ro.png\n"
        + "Comedy Central=countries/germany/comedy-central-de.png\n"
        + "TV1000=countries/romania/tv1000-ro.png\n"
        + "Cinemax 2=countries/romania/cinemax2-ro.png\n"
        + "Cinemax=countries/romania/cinemax-ro.png\n"
        + "HBO 3=countries/romania/hbo3-ro.png\n"
        + "HBO 2=countries/romania/hbo2-ro.png\n"
        + "HBO=countries/romania/hbo-ro.png\n"
        + "National Geographic=countries/germany/hd/national-geographic-hd-de.png\n"
        + "Nat Geo Wild=countries/serbia/national-geographic-wild-rs.png\n"
        + "Discovery Channel=countries/germany/discovery-channel-de.png\n"
        + "Investigation Discovery=countries/international/investigation-discovery-int.png\n"
        + "Animal Planet=countries/international/animal-planet-int.png\n"
        + "Viasat Nature=countries/romania/viasat-nature-ro.png\n"
        + "Viasat Explore=countries/romania/viasat-explore-ro.png=L\n"
        + "TLC BG=countries/international/tlc-int.png\n"
        + "TLC=countries/international/tlc-int.png\n"
        + "DMAX=countries/germany/dmax-de.png\n"
        + "Docubox=countries/international/docubox-hd-int.png\n"
        + "24 Kitchen=countries/bulgaria/24-kitchen-bg.png\n"
        + "TRT Belgesel=countries/turkey/trt-belgesel-tr.png\n"
        + "Code Fashion=countries/bulgaria/code-fashion-bg.png\n"
        + "Code Health=countries/bulgaria/code-health-bg.png\n"
        + "Cartoon Network=countries/international/cartoon-network-hd-int.png\n"
        + "Cartoonito=countries/united-kingdom/cartoonito-uk.png\n"
        + "Disney Channel=countries/international/disney-channel-int.png\n"
        + "Nick Jr=countries/germany/nick-jr-de.png\n"
        + "Nickelodeon=countries/germany/nickelodeon-de.png\n"
        + "Nick Toons=countries/germany/nick-toons-de.png\n"
        + "TRT Cocuk=countries/turkey/trt-cocuk-tr.png\n"
        + "Baby TV=countries/serbia/baby-tv-rs.png\n"
        + "Duck TV=countries/world-europe/duck-tv-eu.png\n"
        + "E Kids=countries/bulgaria/ekids-bg.png\n"
        + "Boomerang=countries/germany/boomerang-de.png\n"
        + "MTV 00s=countries/world-europe/mtv-00s-eu.png\n"
        + "MTV Hits=countries/serbia/mtv-hits-rs.png\n"
        + "The Voice=countries/bulgaria/the-voice-bg.png\n"
        + "Planeta HD BG=countries/bulgaria/planeta-bg.png=L\n"
        + "Planeta Folk=countries/bulgaria/planeta-folk-bg.png\n"
        + "Power Turk=countries/turkey/powerturk-tr.png\n"
        + "Kral Pop TV=countries/turkey/kral-pop-tr.png\n"
        + "TRT Muzik=countries/turkey/trt-muzik-tr.png\n"
        + "Tatlises TV=countries/turkey/tatlises-tv-tr.png\n"
        + "TRT 1=countries/turkey/trt-1-hd-tr.png\n"
        + "ATV=countries/turkey/atv-tr.png\n"
        + "Kanal D=countries/turkey/kanal-d-tr.png\n"
        + "Show TV=countries/turkey/show-tr.png\n"
        + "Yaban TV=countries/turkey/yaban-tr.png\n"
        + "ARD=countries/germany/ard-de.png\n"
        + "ZDF=countries/germany/hd/zdf-hd-de.png\n"
        + "RTL=countries/germany/hd/rtl-hd-de.png\n"
        + "WDR=countries/germany/hd/wdr-hd-de.png\n"
        + "TV5 Monde=countries/international/tv5-monde-int.png\n"
        + "Euronews=countries/international/euro-news-int.png\n"
        + "7/8 TV=countries/bulgaria/7-8-tv-bg.png\n"
        + "Fashion TV=countries/international/fashion-tv-int.png\n"
        + "Now TV=countries/turkey/now-tr.png\n"
        + "TV1=countries/turkey/tv1-tr.png\n"
        + "Minika GO=countries/turkey/minika-go-tr.png\n"
        + "Discovery Science=countries/serbia/discovery-science-rs.png\n"
        + "History Channel=countries/germany/hd/history-hd-de.png\n"
        + "Viasat History=countries/romania/viasat-history-ro.png=L\n"
        + "Food Network=countries/serbia/food-network-rs.png=L\n"
        + "A Spor=countries/turkey/a-spor-tr.png\n"
        + "BEIN SPORTS HABER=countries/international/beinsports/old/stacked/bein-sports-haber-int.png\n"
        + "Magic TV=countries/bulgaria/magic-tv-bg.png\n"
        + "DSTV=countries/bulgaria/dstv-bg.png\n"
        + "Fen Folk=countries/bulgaria/fen-folk-tv-bg.png\n"
        + "Mezzo=countries/france/mezzo-fr.png\n"
        + "VH1=countries/united-kingdom/vh1-uk.png=L\n"
        + "MTV Rocks=countries/united-kingdom/mtv-rocks-uk.png\n"
        + "MTV=countries/germany/hd/mtv-hd-de.png\n"
        + "Folklor Tv=countries/bulgaria/folklor-tv-bg.png\n"
        + "Rodina Tv=countries/bulgaria/tv-rodina-bg.png\n"
        + "BG Music Channel=countries/bulgaria/bg-muic-channel-bg.png\n"
        + "Balkanika TV=countries/bulgaria/balkanika-music-television-bg.png\n"
        + "Carousel=countries/bulgaria/karusel-bg.png\n"
        ;
    // ---- плочките в менюто ----

    // Малък кръг, който служи за курсор.
    private static class CursorView extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dark = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path arrows = new Path();
        private boolean scroll;

        // В режим превъртане курсорът е оранжев със стрелки нагоре и надолу.
        void setScroll(boolean on) {
            scroll = on;
            fill.setColor(on ? 0xFFF59E0B : 0xCCFFFFFF);
            invalidate();
        }

        CursorView(Context c) {
            super(c);
            fill.setColor(0xCCFFFFFF);
            stroke.setColor(Color.BLACK);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(4);
            dark.setColor(0xFF1F1300);
            dark.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float r = getWidth() / 2f;
            canvas.drawCircle(r, r, r - 4, fill);
            canvas.drawCircle(r, r, r - 4, stroke);
            if (scroll) {
                float k = r / 20f;
                arrows.reset();
                arrows.moveTo(r, r - 13 * k);
                arrows.lineTo(r - 7 * k, r - 3.5f * k);
                arrows.lineTo(r + 7 * k, r - 3.5f * k);
                arrows.close();
                arrows.moveTo(r, r + 13 * k);
                arrows.lineTo(r - 7 * k, r + 3.5f * k);
                arrows.lineTo(r + 7 * k, r + 3.5f * k);
                arrows.close();
                canvas.drawPath(arrows, dark);
            }
        }
    }
}
