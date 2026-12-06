package com.dsh.ac4;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.input.InputManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;

/**
 * 液态玻璃启动器 v3
 * 布局：纵向 [内容 weight=1][底部导航]——导航在布局流里，不再浮在内容上，
 * 从根上消掉「大下巴」与遮挡问题。
 */
public class MainActivity extends Activity {
    static final int INK = 0xFFF2F5FF, MUT = 0xB0C2CCF0, WHITE = 0xFFFFFFFF;
    static final int MINT = 0xFF6FE7C0, WARN = 0xFFFF9C8A, GOLD = 0xFFF2D98C, BLUE = 0xFF7EA9FF;

    FrameLayout content;
    LinearLayout tabs;
    String page = "home";
    String cfgLang = "zh-CN";
    int cfgFps = 0, cfgScale = 100;
    boolean cfgThermal = true, cfgUpscale = false, cfgHidePad = true, cfgLsfg = false, cfgFpsUi = true;
    TextView padLog;
    final Deque<String> ev = new ArrayDeque<>();

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        loadCfg();
        full();
        build();
        go("home");
        ask();
        warmUp();
    }

    /** 后台把自检跑一遍，避免第一次进启动页卡住 */
    void warmUp() {
        new Thread(() -> {
            try {
                Core.resetCache();
                Core.checkDataCached(getApplicationContext());
                Core.spvCount(getApplicationContext());
                runOnUiThread(() -> { if ("launch".equals(page)) go("launch"); });
            } catch (Throwable ignored) {}
        }).start();
    }

    int dp(float v) { return (int)(v*getResources().getDisplayMetrics().density + .5f); }

    /** 多语文本：中/英/俄/日/韩/法/德/阿，未提供的语言回落英语 */
    int langIdx() {
        switch (cfgLang) {
            case "en": return 1;
            case "ru": return 2;
            case "ja": return 3;
            case "ko": return 4;
            case "fr": return 5;
            case "de": return 6;
            default: return 0;
        }
    }
    String s(String... L) {
        int i = langIdx();
        if (i < L.length && L[i] != null) return L[i];
        return L.length > 1 ? L[1] : L[0];
    }

    /** 游戏菜单语言代码 */
    String menuCode() {
        switch (cfgLang) {
            case "en": return "en";
            case "ru": return "ru";
            case "ja": return "ja";
            case "ko": return "ko";
            case "fr": return "fr";
            case "de": return "de";
            default: return "zh-CN";
        }
    }
    /** 游戏语音语言代码（没有对应语音包时回落英语） */
    String soundCode() {
        switch (cfgLang) {
            case "ru": return "rus";
            case "ja": return "jap";
            case "fr": return "fre";
            case "de": return "ger";
            default: return "en";
        }
    }

    void full() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
              | View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    void loadCfg() {
        SharedPreferences sp = getSharedPreferences("cfg", 0);
        cfgFps = sp.getInt("fps", 0); cfgScale = sp.getInt("scale", 100);
        cfgThermal = sp.getBoolean("thermal", true); cfgUpscale = sp.getBoolean("upscale", false);
        cfgHidePad = sp.getBoolean("hide_overlay", true);
        cfgLang = sp.getString("lang", "zh-CN");
    }
    void saveCfg() {
        getSharedPreferences("cfg", 0).edit().putInt("fps", cfgFps).putInt("scale", cfgScale)
                .putBoolean("thermal", cfgThermal).putBoolean("upscale", cfgUpscale)
                .putBoolean("hide_overlay", cfgHidePad).putString("lang", cfgLang).apply();
    }

    void build() {
        FrameLayout root = new FrameLayout(this);
        root.addView(new Bg(this), new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        content = new FrameLayout(this);
        col.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));

        tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x26FFFFFF); g.setCornerRadius(dp(28)); g.setStroke(dp(1), 0x44FFFFFF);
        tabs.setBackground(g);
        tabs.setPadding(dp(6), dp(6), dp(6), dp(6));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, dp(56));
        tp.setMargins(dp(24), dp(6), dp(24), dp(12));
        col.addView(tabs, tp);

        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    void go(String key) {
        page = key;
        View v;
        switch (key) {
            case "launch": v = pageLaunch(); break;
            case "pad": v = pagePad(); break;
            case "save": v = pageSave(); break;
            case "about": v = pageAbout(); break;
            default: v = pageHome(); break;
        }
        ScrollView sv = new ScrollView(this);
        sv.setPadding(dp(26), dp(20), dp(26), dp(16));
        sv.addView(v);
        content.removeAllViews();
        content.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        rebuild();
    }

    void rebuild() {
        tabs.removeAllViews();
        String[][] d = {
            {"home", s("总览","Overview","Обзор","概要","개요","Aperçu","Übersicht","نظرة عامة")},
            {"launch", s("启动","Play","Запуск","起動","실행","Jouer","Starten","تشغيل")},
            {"pad", s("手柄","Gamepad","Геймпад","パッド","패드","Manette","Gamepad","يد تحكم")},
            {"save", s("存档","Saves","Сейвы","セーブ","세이브","Sauvegardes","Spielstände","حفظ")},
            {"about", s("关于","About","О игре","情報","정보","À propos","Info","حول")}};
        for (String[] x : d) {
            TextView t = new TextView(this);
            t.setText(x[1]); t.setGravity(Gravity.CENTER); t.setTextSize(13f);
            boolean on = x[0].equals(page);
            t.setTextColor(on ? 0xFF0B1420 : WHITE);
            GradientDrawable g = new GradientDrawable();
            g.setColor(on ? 0x88A9C7FF : 0x00000000); g.setCornerRadius(dp(22));
            t.setBackground(g);
            t.setOnClickListener(v -> go(x[0]));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.setMargins(dp(3), 0, dp(3), 0);
            tabs.addView(t, lp);
        }
    }

    // ---- 组件 ----
    LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    View gap(int h) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h))); return v; }
    TextView label(String s) { TextView t = new TextView(this); t.setText(s); t.setTextColor(0x99C2CCF0); t.setTextSize(11f); t.setPadding(0,0,0,dp(8)); return t; }
    TextView body(String s, int c, float z) { TextView t = new TextView(this); t.setText(s); t.setTextColor(c); t.setTextSize(z); t.setLineSpacing(dp(4),1f); return t; }
    View row(String k, String v, int c) {
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setPadding(0,dp(5),0,dp(5));
        TextView a = new TextView(this); a.setText(k); a.setTextColor(MUT); a.setTextSize(12f); a.setWidth(dp(110));
        TextView b = new TextView(this); b.setText(v); b.setTextColor(c); b.setTextSize(12.5f);
        r.addView(a); r.addView(b); return r;
    }
    View card(View... cs) {
        LinearLayout b = col(); b.setPadding(dp(20),dp(16),dp(20),dp(16));
        for (View c : cs) b.addView(c);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x22FFFFFF); g.setCornerRadius(dp(24)); g.setStroke(dp(1), 0x44FFFFFF);
        b.setBackground(g); return b;
    }
    TextView btn(String s, Runnable r) {
        TextView b = new TextView(this); b.setText(s); b.setTextColor(WHITE); b.setTextSize(13f);
        b.setGravity(Gravity.CENTER); b.setPadding(dp(16),dp(11),dp(16),dp(11));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x24FFFFFF); g.setCornerRadius(dp(22)); g.setStroke(dp(1), 0x55FFFFFF);
        b.setBackground(g); b.setOnClickListener(v -> r.run()); return b;
    }
    TextView bigBtn(String s, Runnable r) {
        TextView b = new TextView(this); b.setText(s); b.setTextColor(0xFF08131F);
        b.setTextSize(16f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setGravity(Gravity.CENTER);
        b.setPadding(dp(18),dp(15),dp(18),dp(15));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF8ED0FF, 0xFFB9A6FF});
        g.setCornerRadius(dp(26)); b.setBackground(g); b.setOnClickListener(v -> r.run()); return b;
    }
    View seg(String title, String[] labels, int[] vals, int cur, java.util.function.IntConsumer cb) {
        LinearLayout box = col(); box.addView(label(title));
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < labels.length; i++) {
            final int val = vals[i]; boolean on = val == cur;
            TextView t = new TextView(this);
            t.setText(labels[i]); t.setTextSize(11.5f); t.setGravity(Gravity.CENTER);
            t.setPadding(dp(10),dp(8),dp(10),dp(8));
            GradientDrawable g = new GradientDrawable();
            g.setColor(on ? 0x66A9C7FF : 0x1AFFFFFF); g.setCornerRadius(dp(16));
            g.setStroke(dp(1), on ? 0x99FFFFFF : 0x33FFFFFF);
            t.setBackground(g); t.setTextColor(on ? 0xFF0B1420 : WHITE);
            t.setOnClickListener(v -> cb.accept(val));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,-2,1);
            if (i > 0) lp.leftMargin = dp(6);
            r.addView(t, lp);
        }
        box.addView(r); return box;
    }
    void tip(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    void ask() {
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            try { startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getPackageName()))); } catch (Throwable ignored) {}
        }
    }

    // ---- 页面 ----
    View pageHome() {
        LinearLayout p = col();
        TextView h = new TextView(this);
        h.setText("刺客信条 IV"); h.setTextColor(INK); h.setTextSize(26f);
        h.setTypeface(Typeface.DEFAULT_BOLD); p.addView(h);
        p.addView(body(s("黑旗　·　Android 原生移植","Black Flag · Android native port",
                "Чёрный флаг · нативный порт","ブラックフラッグ · Android ネイティブ移植",
                "블랙 플래그 · 안드로이드 네이티브 이식",
                "Black Flag · portage natif Android","Black Flag · nativer Android-Port",
                "بلاك فلاغ · نقل أصلي لأندرويد"), MUT, 12.5f));
        p.addView(gap(14));
        File rom = Core.romfs();
        boolean eng = Core.engineBundled(this);
        p.addView(card(
                row(s("引擎","Engine","Движок","エンジン","엔진","Moteur","Engine","المحرّك"),
                        eng ? s("已内置","Bundled","Встроен","内蔵","내장됨","Intégré","Enthalten","مضمّن")
                            : s("缺失","Missing","Отсутствует","なし","없음","Absent","Fehlt","مفقود"),
                        eng ? MINT : WARN),
                row(s("镜像","Image","Образ","イメージ","이미지","Image","Abbild","الصورة"),
                        rom != null ? rom.getName()
                            : s("未找到","Not found","Не найден","未検出","없음","Introuvable","Nicht gefunden","غير موجود"),
                        rom != null ? MINT : WARN),
                row(s("处理器","SoC","Процессор","SoC","SoC","SoC","SoC","المعالج"), cpu(), INK),
                row(s("内存 / 存储","RAM / Storage","Память","メモリ / 容量","메모리 / 저장",
                        "RAM / Stockage","RAM / Speicher","الذاكرة / التخزين"), ram() + " · " + storage(), INK)));
        p.addView(gap(10));
        p.addView(card(body(s("镜像需放在 /storage/emulated/0/ 根目录；首次启动加载着色器较慢，黑屏 1~3 分钟属正常。",
                "The .romfs must sit in /storage/emulated/0/. First launch loads shaders slowly; a 1–3 min black screen is normal.",
                "Образ .romfs должен лежать в /storage/emulated/0/. Первый запуск долго грузит шейдеры: чёрный экран 1–3 мин — норма.",
                "イメージは /storage/emulated/0/ 直下に置いてください。初回はシェーダー読み込みで黒画面が1〜3分続きます。",
                ".romfs 는 /storage/emulated/0/ 최상위에 두세요. 첫 실행은 셰이더 로딩으로 1~3분 검은 화면이 정상입니다.",
                "Le fichier .romfs doit être placé à la racine /storage/emulated/0/. Le premier lancement compile les shaders : un écran noir de 1 à 3 min est normal.",
                "Die .romfs-Datei muss unter /storage/emulated/0/ liegen. Beim ersten Start werden Shader geladen: 1–3 Minuten schwarzer Bildschirm sind normal.",
                "يجب وضع ملف ‎.romfs في جذر ‎/storage/emulated/0/. عند أول تشغيل يتم تحميل الشيدرات، وشاشة سوداء من ١ إلى ٣ دقائق أمر طبيعي."), MUT, 11f)));
        return p;
    }
    String cpu() {
        String s = Build.SOC_MODEL == null ? "" : Build.SOC_MODEL;
        return s.isEmpty() || "unknown".equalsIgnoreCase(s) ? Build.HARDWARE : s;
    }
    String ram() {
        try {
            android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
            ((android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
            return String.format(Locale.US, "%.1f GB", mi.totalMem / 1073741824.0);
        } catch (Throwable t) { return "?"; }
    }
    String storage() {
        try {
            android.os.StatFs st = new android.os.StatFs(Environment.getExternalStorageDirectory().getAbsolutePath());
            return (st.getAvailableBytes() / 1073741824L) + " GB 可用";
        } catch (Throwable t) { return "?"; }
    }

    static final String[] LANGS = {"zh-CN", "en", "ru", "ja", "ko", "fr", "de"};
    static final String[] LANG_LABELS = {"中文", "English", "Русский", "日本語", "한국어",
            "Français", "Deutsch"};

    int langIndex() {
        for (int i = 0; i < LANGS.length; i++) if (LANGS[i].equals(cfgLang)) return i;
        return 0;
    }

    void setLang(int idx) {
        cfgLang = LANGS[idx];
        saveCfg();
        go("launch");
    }

    View pageLaunch() {
        LinearLayout p = col();
        LinearLayout lang = col();
        lang.addView(label(s("语言（启动器 + 游戏）","Language (launcher + game)",
                "Язык (лончер + игра)","言語（ランチャー＋ゲーム）","언어(런처+게임)",
                "Langue (lanceur + jeu)","Sprache (Launcher + Spiel)","اللغة (المشغّل واللعبة)")));
        lang.addView(seg("", LANG_LABELS, new int[]{0,1,2,3,4,5,6}, langIndex(),
                v -> setLang(v)));
        lang.addView(body(s("会同时切换启动器界面与游戏内的菜单/语音语言。",
                "Switches both the launcher UI and the in-game menu/voice language.",
                "Переключает и интерфейс лончера, и язык меню/озвучки в игре.",
                "ランチャーUIとゲーム内メニュー／音声の両方を切り替えます。",
                "런처 UI와 게임 내 메뉴/음성 언어를 함께 바꿉니다.",
                "Change à la fois l'interface du lanceur et la langue du jeu (menus et voix).",
                "Ändert sowohl die Launcher-Oberfläche als auch die Spielsprache (Menüs und Stimmen).",
                "يغيّر واجهة المشغّل ولغة اللعبة (القوائم والأصوات) معًا."), MUT, 10.5f));
        p.addView(card(lang));
        p.addView(gap(10));

        LinearLayout chk = col();
        boolean checked = Core.checked();
        String miss = checked ? Core.checkDataCached(this) : "";
        boolean ok = checked && miss.isEmpty();
        chk.addView(row(s("运行文件自检","Self-check","Проверка файлов","ファイル検査","파일 검사"),
                !checked ? s("检测中…","Checking…","Проверка…","検査中…","검사 중…")
                         : ok ? s("通过","OK","OK","OK","OK")
                              : s("缺失","Missing","Отсутствует","不足","누락"),
                !checked ? MUT : ok ? MINT : WARN));
        if (!checked) {
            chk.addView(body("\n" + s("正在后台检查运行文件，稍等…","Checking runtime files in the background…",
                    "Проверяю файлы в фоне…","バックグラウンドで検査中…","백그라운드에서 검사 중…",
                    "Vérification en arrière-plan…","Prüfe im Hintergrund…"), MUT, 11f));
        } else if (!ok) {
            chk.addView(body("\n" + s("缺少以下运行文件，游戏会红屏自检失败：\n",
                    "These runtime files are missing; the game will show a red self-test screen:\n",
                    "Не хватает файлов, игра покажет красный экран:\n",
                    "動作ファイルが不足しています（赤い画面になります）：\n",
                    "다음 런타임 파일이 없어 빨간 화면이 뜹니다:\n",
                    "Fichiers manquants, le jeu affichera un écran rouge :\n",
                    "Diese Dateien fehlen, das Spiel zeigt einen roten Bildschirm:\n")
                    + miss
                    + s("需要从移植包中把 code/ spv/ driver/ 三个目录放到：\n",
                        "Copy code/ spv/ driver/ from the port package into:\n",
                        "Скопируйте code/ spv/ driver/ из пакета порта в:\n",
                        "移植パッケージから code/ spv/ driver/ を以下へコピーしてください：\n",
                        "이식 패키지에서 code/ spv/ driver/ 를 다음 위치로 복사하세요:\n",
                        "Copiez code/ spv/ driver/ du paquet du portage vers :\n",
                        "Kopieren Sie code/ spv/ driver/ aus dem Port-Paket nach:\n")
                    + Core.gameRoot(this).getAbsolutePath(), MUT, 11f));
            chk.addView(gap(8));
            chk.addView(btn(s("从移植包 APK 导入运行文件（推荐）",
                            "Import runtime files from the port APK (recommended)",
                            "Импортировать файлы из APK порта (рекомендуется)",
                            "移植パッケージのAPKから取り込む（推奨）",
                            "이식 패키지 APK에서 가져오기 (권장)",
                            "Importer depuis l'APK du portage (conseillé)",
                            "Aus dem Port-APK importieren (empfohlen)"), this::pickPortApk));
            chk.addView(gap(6));
            chk.addView(btn(s("复制目标路径","Copy target path","Скопировать путь","パスをコピー",
                            "경로 복사","Copier le chemin","Pfad kopieren"), () -> {
                ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                        .setPrimaryClip(android.content.ClipData.newPlainText(
                                "path", Core.gameRoot(this).getAbsolutePath()));
                tip(s("路径已复制","Path copied","Путь скопирован","パスをコピーしました",
                        "경로 복사됨","Chemin copié","Pfad kopiert"));
            }));
        } else {
            chk.addView(body("\n" + s("着色器 " + Core.spvCount(this) + " 个，可以启动。",
                    "Shaders: " + Core.spvCount(this) + " — ready to launch.",
                    "Шейдеров: " + Core.spvCount(this) + " — можно запускать.",
                    "シェーダー " + Core.spvCount(this) + " 個、起動できます。",
                    "셰이더 " + Core.spvCount(this) + "개, 실행 가능.",
                    "Shaders : " + Core.spvCount(this) + " — prêt à lancer.",
                    "Shader: " + Core.spvCount(this) + " — startklar."), MUT, 11f));
        }
        p.addView(card(chk));
        p.addView(gap(10));
        LinearLayout pick = col();
        pick.addView(btn(s("选择镜像文件（.romfs / .img）","Pick the image file (.romfs / .img)",
                        "Выбрать образ (.romfs / .img)","イメージを選ぶ（.romfs / .img）",
                        "이미지 선택 (.romfs / .img)","Choisir l'image (.romfs / .img)",
                        "Image auswählen (.romfs / .img)"), this::pickRomfs));
        String uri = Core.savedUri(this);
        if (!uri.isEmpty()) {
            pick.addView(body("\n" + s("已手动指定镜像","Image set manually","Образ задан вручную",
                    "手動で指定済み","수동 지정됨","Image choisie","Bild manuell gewählt") + "\n" + uri,
                    MUT, 10f));
        }
        p.addView(card(pick));
        p.addView(gap(10));
        p.addView(label(s("启动","Play","Запуск","起動","실행")));
        p.addView(card(bigBtn(s("▶   启动游戏","▶   Launch game","▶   Запустить игру",
                        "▶   ゲーム開始","▶   게임 실행","▶   Lancer le jeu","▶   Spiel starten",
                        "▶   بدء اللعبة"), this::launch), gap(6),
                body(s("首次启动较慢，之后会快很多。","First launch is slow; later ones are much faster.",
                        "Первый запуск долгий, дальше намного быстрее.",
                        "初回は遅いですが、次回からは速くなります。",
                        "첫 실행만 느리고 이후에는 훨씬 빠릅니다.",
                        "Le premier lancement est lent, les suivants beaucoup plus rapides.",
                        "Der erste Start dauert lange, danach geht es viel schneller.",
                        "أول تشغيل بطيء، وما بعده أسرع بكثير."), MUT, 11f)));
        p.addView(gap(10));
        LinearLayout perf = col();
        perf.addView(label(s("性能","Performance","Производительность","性能","성능",
                "Performances","Leistung","الأداء")));
        perf.addView(seg(s("帧率上限","FPS cap","Лимит FPS","FPS上限","FPS 제한",
                "Limite FPS","FPS-Limit","حد الإطارات"),
                new String[]{s("跟随","Auto","Авто","自動","자동","Auto","Auto","تلقائي"), "30", "60"}, new int[]{0,30,60}, cfgFps,
                v -> { cfgFps = v; saveCfg(); go("launch"); }));
        perf.addView(seg(s("渲染分辨率","Render scale","Масштаб рендера","描画解像度","렌더 해상도",
                "Échelle de rendu","Render-Skalierung","دقة العرض"),
                new String[]{"100%","85%","70%"}, new int[]{100,85,70}, cfgScale,
                v -> { cfgScale = v; saveCfg(); go("launch"); }));
        perf.addView(seg(s("热保护降帧","Thermal cap","Тепловой лимит","熱制御","열 보호",
                "Limite thermique","Thermo-Limit","حد حراري"),
                new String[]{s("开（推荐）","On (recommended)","Вкл (реком.)","オン（推奨）","켜기(권장)",
                        "Activé (conseillé)","An (empfohlen)","مفعّل (موصى به)"),
                        s("关","Off","Выкл","オフ","끄기","Désactivé","Aus","معطّل")}, new int[]{1,0}, cfgThermal?1:0,
                v -> { cfgThermal = v==1; saveCfg(); go("launch"); }));
        perf.addView(btn(s("授予悬浮窗权限（帧率显示需要）","Grant overlay permission (needed for FPS)",
                        "Разрешить поверх окон (для FPS)","オーバーレイ権限を許可（FPS表示用）",
                        "오버레이 권한 허용 (FPS 표시)","Autoriser la superposition (FPS)",
                        "Overlay-Berechtigung erteilen (für FPS)"), () -> {
                    try {
                        startActivity(new Intent(
                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                android.net.Uri.parse("package:" + getPackageName())));
                    } catch (Throwable t) {
                        tip(s("请到系统设置里授予「显示在其它应用上层」",
                                "Grant \"Display over other apps\" in system settings",
                                "Выдайте разрешение «Поверх других приложений»",
                                "「他のアプリの上に表示」を許可してください",
                                "\"다른 앱 위에 표시\"를 허용하세요",
                                "Autorisez « Superposer aux autres applis »",
                                "Erlauben Sie \"Über anderen Apps anzeigen\""));
                    }
                }));
        perf.addView(seg(s("帧率显示","Show FPS","Показ FPS","FPS 表示","FPS 표시",
                "Afficher les FPS","FPS anzeigen"),
                new String[]{s("关","Off","Выкл","オフ","끄기","Désactivé","Aus"),
                        s("开","On","Вкл","オン","켜기","Activé","An")},
                new int[]{0,1}, cfgFpsUi?1:0, v -> { cfgFpsUi = v==1; saveCfg(); go("launch"); }));
        perf.addView(seg(s("插帧 LSFG","LSFG frame-gen","LSFG-интерполяция","LSFG フレーム生成","LSFG 프레임 생성",
                "LSFG (interpolation)","LSFG-Bildgenerierung"),
                new String[]{s("关","Off","Выкл","オフ","끄기","Désactivé","Aus"),
                        s("开","On","Вкл","オン","켜기","Activé","An")},
                new int[]{0,1}, cfgLsfg?1:0, v -> { cfgLsfg = v==1; saveCfg(); go("launch"); }));
        perf.addView(seg(s("升采样加速","Upscaler","Апскейлер","アップスケール","업스케일",
                "Upscaling","Upscaling","تحسين الحجم"),
                new String[]{s("关","Off","Выкл","オフ","끄기","Désactivé","Aus","معطّل"),
                        s("开","On","Вкл","オン","켜기","Activé","An","مفعّل")}, new int[]{0,1}, cfgUpscale?1:0,
                v -> { cfgUpscale = v==1; saveCfg(); go("launch"); }));
        p.addView(card(perf));
        return p;
    }

    void pickPortApk() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, 1002);
        } catch (Throwable t) { tip("无法打开选择器"); }
    }

    void importApk(final Uri uri) {
        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(s("正在导入运行文件","Importing runtime files","Импорт файлов",
                        "取り込み中","가져오는 중","Importation","Importiere"))
                .setMessage("0%")
                .setCancelable(false)
                .show();
        final TextView tv = (TextView) dlg.findViewById(android.R.id.message);
        new Thread(() -> {
            try {
                Core.importFromApk(this, uri, (done, total) -> runOnUiThread(() -> {
                    if (tv != null) tv.setText(total > 0 ? (done * 100 / Math.max(total, 1)) + "%" : done + "");
                }));
                runOnUiThread(() -> {
                    dlg.dismiss();
                    Core.resetCache();
                    tip(s("导入完成，可以启动","Import done — ready to launch","Импорт завершён",
                            "取り込み完了","가져오기 완료","Importation terminée","Import fertig"));
                    go("launch");
                });
            } catch (Throwable t) {
                runOnUiThread(() -> {
                    dlg.dismiss();
                    tip(s("导入失败：","Import failed: ","Ошибка импорта: ","取り込み失敗：",
                            "가져오기 실패: ","Échec : ","Fehler: ") + t.getClass().getSimpleName());
                });
            }
        }).start();
    }

    void pickRomfs() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, 1001);
        } catch (Throwable t) {
            tip(s("无法打开文件选择器","Cannot open the file picker","Не удалось открыть выбор файла",
                    "ファイル選択を開けません","파일 선택기를 열 수 없음",
                    "Impossible d'ouvrir le sélecteur","Dateiauswahl nicht möglich"));
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 1002 && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                getContentResolver().takePersistableUriPermission(data.getData(),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable ignored) {}
            importApk(data.getData());
            return;
        }
        if (req == 1001 && res == RESULT_OK && data != null && data.getData() != null) {
            String u = data.getData().toString();
            try {
                getContentResolver().takePersistableUriPermission(data.getData(),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable ignored) {}
            Core.saveUri(this, u);
            tip(s("已记住这个镜像","Image remembered","Образ запомнен","イメージを記憶しました",
                    "이미지 기억됨","Image mémorisée","Bild gemerkt"));
            go("launch");
        }
    }

    /**
     * LSFG 插帧层：把层包放到 /sdcard/AC4Launcher/lsfg/ 即可。
     * 需要的文件：层 .so、层 .json，以及写有层名的 layer_name.txt（一行）。
     */
    void applyLsfg() {
        try {
            File dir = new File(Environment.getExternalStorageDirectory(), "AC4Launcher/lsfg");
            if (!cfgLsfg || !dir.isDirectory()) return;
            String layer = null;
            File nameFile = new File(dir, "layer_name.txt");
            if (nameFile.isFile()) {
                try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(nameFile))) {
                    layer = r.readLine();
                }
            }
            if (layer == null || layer.trim().isEmpty()) {
                File[] js = dir.listFiles((d, n) -> n.endsWith(".json"));
                if (js != null && js.length > 0) layer = js[0].getName().replace(".json", "");
            }
            if (layer == null || layer.trim().isEmpty()) {
                android.util.Log.w("AC4", "LSFG: 未找到层名（放一个 layer_name.txt）");
                return;
            }
            android.system.Os.setenv("VK_LAYER_PATH", dir.getAbsolutePath(), true);
            android.system.Os.setenv("VK_INSTANCE_LAYERS", layer.trim(), true);
            android.system.Os.setenv("LSFG_LAYER_PATH", dir.getAbsolutePath(), true);
            android.util.Log.i("AC4", "LSFG 层已注入: " + layer.trim() + " @ " + dir);
        } catch (Throwable t) {
            android.util.Log.w("AC4", "LSFG 注入失败", t);
        }
    }

    /** 游戏把语言记在存档的 OPTIONS 里，改语言时必须让它重建，否则参数被忽略 */
    void resetOptionsOnLangChange() {
        try {
            String want = menuCode();
            String last = getSharedPreferences("cfg", 0).getString("last_lang", "");
            if (want.equals(last)) return;
            File saves = Core.saves(this);
            for (String sub : new String[]{"010044700DEB0000", "010044700DEB0000.work"}) {
                File f = new File(new File(saves, sub), "ASSASSINSCREED3OPTIONS");
                if (f.isFile()) f.delete();
            }
            getSharedPreferences("cfg", 0).edit().putString("last_lang", want).apply();
        } catch (Throwable ignored) {}
    }

    void launch() {
        String picked = Core.savedUri(this);
        File rom = Core.romfs();
        if (rom == null && picked.isEmpty()) {
            tip(s("未找到镜像：请放到 /storage/emulated/0/ 根目录，或点「选择镜像文件」",
                    "Image not found: put it in /storage/emulated/0/ or use \"Pick the image file\"",
                    "Образ не найден: положите в /storage/emulated/0/ или выберите вручную",
                    "イメージがありません：/storage/emulated/0/ 直下に置くか手動で選択してください",
                    "이미지가 없습니다: /storage/emulated/0/ 에 두거나 직접 선택하세요",
                    "Image introuvable : placez-la à la racine /storage/emulated/0/ ou choisissez-la",
                    "Bild nicht gefunden: nach /storage/emulated/0/ legen oder manuell wählen"));
            return;
        }
        String missing = Core.checkDataCached(this);
        if (!missing.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle(s("运行文件缺失","Runtime files missing","Файлы отсутствуют",
                            "動作ファイル不足","런타임 파일 누락","Fichiers manquants","Dateien fehlen"))
                    .setMessage(s("缺少：\n", "Missing:\n", "Отсутствует:\n", "不足:\n",
                            "누락:\n", "Manquant :\n", "Fehlt:\n") + missing
                            + "\n" + s("把移植包的 code / spv / driver 目录放到：\n",
                            "Copy code / spv / driver from the port package into:\n",
                            "Скопируйте code / spv / driver в:\n",
                            "code / spv / driver を以下へコピー:\n",
                            "code / spv / driver 를 다음 위치로 복사:\n",
                            "Copiez code / spv / driver vers :\n",
                            "Kopieren Sie code / spv / driver nach:\n")
                            + Core.gameRoot(this).getAbsolutePath())
                    .setPositiveButton(s("知道了","OK","Понятно","了解","확인",
                            "Compris","Verstanden"), null).show();
            return;
        }
        try {
            android.os.ParcelFileDescriptor pfd;
            long romLen;
            if (rom != null) {
                pfd = android.os.ParcelFileDescriptor.open(
                        rom, android.os.ParcelFileDescriptor.MODE_READ_ONLY);
                romLen = rom.length();
            } else {
                pfd = getContentResolver().openFileDescriptor(Uri.parse(picked), "r");
                romLen = pfd.getStatSize();
                if (romLen <= 0) romLen = 10L << 30;
            }
            if (pfd == null) { tip("无法打开镜像"); return; }
            android.system.Os.setenv("DM_ROMFS", "fd:" + pfd.getFd() + ":0:" + romLen, true);
            File drv = new File(Core.gameRoot(this), "driver/libvulkan_freedreno.so");
            if (drv.isFile()) android.system.Os.setenv("DM_VK_DRIVER", drv.getAbsolutePath(), true);
            File spv = new File(Core.gameRoot(this), "spv");
            if (spv.isDirectory()) android.system.Os.setenv("DM_SPV_DIR", spv.getAbsolutePath(), true);
            Core.launchParam(this, menuCode(), soundCode());
            resetOptionsOnLangChange();
            Core.defaults(new File(Core.gameRoot(this), "defaults.txt"));
            android.system.Os.setenv("DM_FPS_TARGET", String.valueOf(cfgFps), true);
            android.system.Os.setenv("DM_RENDER_SCALE", String.format(Locale.US, "%.2f", cfgScale/100f), true);
            android.system.Os.setenv("DM_THERMAL_CAP", cfgThermal ? "1" : "0", true);
            android.system.Os.setenv("DM_VK_UPSCALER_SQUARE", cfgUpscale ? "1" : "0", true);
            android.system.Os.setenv("DM_PRESENT_HZ", "60", true);
            applyLsfg();
            android.system.Os.setenv("DM_FPS_UI", cfgFpsUi ? "1" : "0", true);
            startActivity(new Intent(this, GameActivity.class));
        } catch (Throwable t) { tip("启动失败：" + t.getClass().getSimpleName()); }
    }

    View pagePad() {
        LinearLayout p = col();
        p.addView(label(s("手柄","Gamepad","Геймпад","パッド","패드","Manette","Gamepad","يد التحكم")));
        p.addView(card(body(padList(), INK, 12f)));
        p.addView(gap(10));
        LinearLayout live = col();
        live.addView(label(s("按键测试（在启动器里按手柄）","Button test (press the pad here)",
                "Тест кнопок (нажмите на геймпаде)","ボタンテスト（ランチャー上で押す）",
                "버튼 테스트(런처에서 누르세요)","Test des boutons (appuyez sur la manette)",
                "Tastentest (Gamepad hier drücken)","اختبار الأزرار (اضغط على اليد هنا)")));
        padLog = body(s("等待输入…","Waiting for input…","Ожидание ввода…","入力待ち…","입력 대기…",
                "En attente d'entrée…","Warte auf Eingabe…","بانتظار الإدخال…"), MINT, 11.5f);
        live.addView(padLog);
        p.addView(card(live));
        p.addView(gap(10));
        p.addView(card(seg(s("连接手柄时","When a pad is connected","Когда подключён геймпад",
                        "パッド接続時","패드 연결 시","Quand une manette est connectée",
                        "Wenn ein Gamepad verbunden ist","عند توصيل يد التحكم"),
                new String[]{s("隐藏屏幕按钮","Hide touch buttons","Скрыть кнопки","タッチボタンを隠す",
                        "터치 버튼 숨김","Masquer les boutons tactiles","Touch-Tasten ausblenden",
                        "إخفاء أزرار اللمس"),
                        s("保留","Keep them","Оставить","表示を維持","유지","Les garder","Behalten","إبقاؤها")},
                new int[]{1,0}, cfgHidePad?1:0, v -> {
                    cfgHidePad = v==1;
                    saveCfg(); go("pad");
                })));
        return p;
    }

    String padList() {
        InputManager im = (InputManager) getSystemService(INPUT_SERVICE);
        StringBuilder sb = new StringBuilder(); boolean any = false;
        if (im != null) for (int id : im.getInputDeviceIds()) {
            InputDevice d = im.getInputDevice(id);
            if (d == null || d.isVirtual()) continue;
            int src = d.getSources();
            boolean pad = (src & InputDevice.SOURCE_JOYSTICK) != 0
                    || ((src & InputDevice.SOURCE_GAMEPAD) != 0 && !d.getMotionRanges().isEmpty());
            if (!pad) continue;
            any = true;
            sb.append("· ").append(d.getName()).append('\n');
        }
        return any ? sb.toString() : s("未检测到手柄。有线请直连，蓝牙请先配对。",
                "No gamepad detected. Connect by cable, or pair it over Bluetooth first.",
                "Геймпад не найден. Подключите кабелем или сначала спарьте по Bluetooth.",
                "ゲームパッドが見つかりません。有線接続か、Bluetoothでペアリングしてください。",
                "게임패드가 없습니다. 유선으로 연결하거나 블루투스로 먼저 페어링하세요.",
                "Aucune manette détectée. Branchez-la en filaire ou appairez-la en Bluetooth.",
                "Kein Gamepad gefunden. Per Kabel anschließen oder zuerst per Bluetooth koppeln.",
                "لم يتم العثور على يد تحكم. وصّلها بكابل أو اقرنها عبر البلوتوث أولًا.");
    }

    View pageSave() {
        LinearLayout p = col();
        p.addView(label(s("存档","Saves","Сейвы","セーブ","세이브","Sauvegardes","Spielstände","الحفظ")));
        p.addView(card(row(s("当前存档","Current saves","Текущие сейвы","現在のセーブ","현재 세이브",
                        "Sauvegardes actuelles","Aktuelle Spielstände","الحفظ الحالي"),
                        Core.count(Core.saves(this)) + s(" 个文件"," files"," файлов"," ファイル"," 파일",
                                " fichiers"," Dateien"," ملفات"), INK),
                body("\n" + s("每次启动前会自动快照到 /sdcard/AC4Launcher/saves/（保留 8 份）。",
                        "Each launch snapshots saves to /sdcard/AC4Launcher/saves/ (last 8 kept).",
                        "Перед каждым запуском сейвы копируются в /sdcard/AC4Launcher/saves/ (хранятся 8).",
                        "起動前に /sdcard/AC4Launcher/saves/ へ自動バックアップ（8件まで保持）。",
                        "실행 전마다 /sdcard/AC4Launcher/saves/ 로 자동 백업(8개 보관).",
                        "Chaque lancement copie les sauvegardes dans /sdcard/AC4Launcher/saves/ (8 dernières conservées).",
                        "Bei jedem Start werden Spielstände nach /sdcard/AC4Launcher/saves/ kopiert (die letzten 8 bleiben).",
                        "كل تشغيل ينسخ الحفظ إلى /sdcard/AC4Launcher/saves/ (يبقى آخر ٨)."), MUT, 11f)));
        p.addView(gap(10));
        LinearLayout ops = col();
        TextView b1 = btn(s("立即备份","Back up now","Сделать бэкап","今すぐバックアップ","지금 백업",
                "Sauvegarder","Jetzt sichern","نسخ احتياطي الآن"), this::backup);
        TextView b2 = btn(s("选择备份恢复","Restore a backup","Восстановить","バックアップを復元","백업 복원",
                "Restaurer","Wiederherstellen","استعادة نسخة"), this::pickRestore);
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0,-2,1); l1.rightMargin = dp(8);
        r.addView(b1, l1); r.addView(b2, new LinearLayout.LayoutParams(0,-2,1));
        ops.addView(r); p.addView(card(ops));
        return p;
    }

    void backup() {
        try {
            File src = Core.saves(this);
            if (Core.count(src) == 0) { tip("还没有存档"); return; }
            String ts = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
            File dst = new File(Core.backups(), ts);
            Core.copy(src, dst);
            tip("已备份 " + Core.count(dst) + " 个文件");
        } catch (Throwable t) { tip("备份失败"); }
    }
    void pickRestore() {
        File[] fs = Core.backups().listFiles();
        if (fs == null || fs.length == 0) { tip("没有备份"); return; }
        Arrays.sort(fs, (a,b) -> b.getName().compareTo(a.getName()));
        String[] names = new String[fs.length];
        for (int i = 0; i < fs.length; i++) names[i] = fs[i].getName() + "（" + Core.count(fs[i]) + "）";
        new AlertDialog.Builder(this).setTitle("选择要恢复的备份")
                .setItems(names, (d,i) -> {
                    try { Core.rm(Core.saves(this)); Core.copy(fs[i], Core.saves(this)); tip("已恢复"); }
                    catch (Throwable t) { tip("恢复失败"); }
                }).setNegativeButton("取消", null).show();
    }

    View pageAbout() {
        LinearLayout p = col();
        TextView creed = new TextView(this);
        creed.setText("NOTHING IS TRUE, EVERYTHING IS PERMITTED.");
        creed.setTypeface(Typeface.SERIF, Typeface.BOLD);
        creed.setTextColor(GOLD); creed.setTextSize(14f); creed.setLetterSpacing(.08f);
        p.addView(creed);
        p.addView(body(s("万物皆虚，万物皆允","Nothing is true, everything is permitted",
                "Ничто не истинно, всё дозволено","万物は虚ろにして、すべては許される",
                "모든 것은 허무하고, 모든 것은 허락된다",
                "Rien n'est vrai, tout est permis","Nichts ist wahr, alles ist erlaubt",
                "لا شيء حقيقي، كل شيء مباح"), MUT, 12f));
        p.addView(gap(12));

        LinearLayout story = col();
        story.addView(label(s("故事","Story","Сюжет","ストーリー","스토리","Histoire","Geschichte","القصة")));
        story.addView(body(
                s("1715 年，加勒比海，海盗的黄金时代。你扮演爱德华·肯威——野心勃勃的私掠者，"
                + "后来成为令整片海域闻风丧胆的海盗，也是前作主角康纳的祖父。\n\n"
                + "现代线：戴斯蒙德已在《刺客信条 3》结局牺牲自己、放出朱诺。"
                + "你是 Abstergo Entertainment 的无名员工，戴着头显回放爱德华的记忆。",
                  "1715, the Caribbean, the golden age of piracy. You play Edward Kenway — an ambitious "
                + "privateer who became the most feared pirate in these waters, and the grandfather of "
                + "AC3's Connor.\n\nModern day: Desmond sacrificed himself and released Juno at the end "
                + "of Assassin's Creed III. You are an unnamed Abstergo Entertainment employee, replaying "
                + "Edward's memories through an Animus headset.",
                  "1715 год, Карибское море, золотой век пиратства. Вы играете за Эдварда Кенуэя — "
                + "амбициозного капера, ставшего самым грозным пиратом этих вод и дедом Коннора из AC3.\n\n"
                + "Современность: в финале Assassin's Creed III Десмонд пожертвовал собой и выпустил Юнону. "
                + "Вы — безымянный сотрудник Abstergo Entertainment и просматриваете воспоминания Эдварда.",
                  "1715年、カリブ海、海賊の黄金時代。あなたはエドワード・ケンウェイ——野心的な私掠船長で、"
                + "やがて海域随一の海賊となり、AC3のコナー（康納）の祖父でもある人物を演じます。\n\n"
                + "現代編：デズモンドは『アサシン クリード III』の結末で自らを犠牲にし、ジュノを解き放ちました。"
                + "あなたは Abstergo Entertainment の無名の社員で、アニムスでエドワードの記憶を再生します。",
                  "1715년, 카리브해, 해적의 황금시대. 당신은 에드워드 켄웨이 — 야심찬 사략선장이자 "
                + "이 바다에서 가장 두려운 해적이 된 인물, AC3 코너의 할아버지입니다.\n\n"
                + "현대편: 데스몬드는 『어쌔신 크리드 III』 결말에서 스스로를 희생해 주노를 풀어놓았습니다. "
                + "당신은 Abstergo Entertainment의 무명 직원으로 아님스로 에드워드의 기억을 재생합니다.",
                  "1715, aux Caraïbes, l'âge d'or de la piraterie. Vous incarnez Edward Kenway, corsaire "
                + "ambitieux devenu le pirate le plus redouté de ces eaux, et grand-père de Connor (AC3).\n\n"
                + "Époque moderne : Desmond s'est sacrifié et a libéré Juno à la fin d'Assassin's Creed III. "
                + "Vous êtes un employé anonyme d'Abstergo Entertainment qui revit les souvenirs d'Edward.",
                  "1715, Karibik, das goldene Zeitalter der Piraterie. Sie spielen Edward Kenway – einen "
                + "ehrgeizigen Kaperer, der zum gefürchtetsten Piraten dieser Gewässer wurde und Connors "
                + "Großvater ist.\n\nModerne: Desmond opferte sich am Ende von Assassin's Creed III und "
                + "befreite Juno. Sie sind ein namenloser Abstergo-Entertainment-Mitarbeiter im Animus.",
                  "١٧١٥، البحر الكاريبي، العصر الذهبي للقراصنة. تلعب دور إدوارد كينواي، قرصان طموح صار "
                + "أكثر قراصنة هذه المياه إثارة للرعب، وهو جدّ كونر بطل AC3.\n\n"
                + "العصر الحديث: ضحّى ديزموند بنفسه وأطلق جونو في نهاية Assassin's Creed III. "
                + "أنت موظف مجهول في Abstergo Entertainment تعيد عيش ذكريات إدوارد."),
                INK, 12f));
        p.addView(card(story));
        p.addView(gap(10));

        LinearLayout egg = col();
        egg.addView(label(s("彩蛋","Easter eggs","Пасхалки","イースターエッグ","이스터 에그",
                "Clins d'œil","Easter Eggs","أسرار مخفية")));
        egg.addView(eggItem(
                s("安托恰残骸：巨乌贼 vs 白鲸","The Antocha wreck: squid vs. whale",
                  "Обломки «Анточи»: кальмар против кита","アントーシャの残骸：ダイオウイカ vs クジラ",
                  "안토차 잔해: 대왕오징어 vs 고래","L'épave Antocha : calmar contre baleine",
                  "Das Antocha-Wrack: Kalmar gegen Wal","حطام أنتوكا: الحبار مقابل الحوت"),
                s("约 630,600 的沉船，游到破损窗边等几秒触发，致敬《白鲸记》。",
                  "At the wreck near 630,600, swim to the broken window and wait a few seconds — a Moby-Dick homage.",
                  "У обломков в районе 630,600 подплывите к разбитому окну и подождите — отсылка к «Моби Дику».",
                  "座標630,600付近の沈没船で、壊れた窓辺で数秒待つと発生。『白鯨』へのオマージュ。",
                  "좌표 630,600 부근 난파선에서 부서진 창가로 가 몇 초 기다리면 발생. 『모비 딕』 오마주.",
                  "À l'épave vers 630,600, nagez vers la fenêtre brisée et attendez : hommage à Moby Dick.",
                  "Am Wrack bei 630,600 zum zerbrochenen Fenster schwimmen und warten – Hommage an Moby Dick.",
                  "عند الحطام قرب 630,600 اسبح إلى النافذة المكسورة وانتظر قليلًا — تحية لرواية موبي ديك.")));
        egg.addView(eggItem(
                s("致敬《猴岛小英雄》","Monkey Island nod","Отсылка к Monkey Island",
                  "『モンキーアイランド』へのオマージュ","『몽키 아일랜드』 오마주",
                  "Clins d'œil à Monkey Island","Anspielung auf Monkey Island",
                  "إشارة إلى Monkey Island"),
                s("拿骚街头脏话；Mancome Seepgood 是 Guybrush Threepwood 的谐音。",
                  "Nassau street banter; Mancome Seepgood is a pun on Guybrush Threepwood.",
                  "Ругательства на улицах Нассау; Mancome Seepgood — каламбур на Guybrush Threepwood.",
                  "ナッソーの街角の悪態。Mancome Seepgood は Guybrush Threepwood のもじり。",
                  "나소 거리의 욕설. Mancome Seepgood 는 Guybrush Threepwood 의 말장난.",
                  "Les insultes des rues de Nassau ; Mancome Seepgood est un calembour sur Guybrush Threepwood.",
                  "Flüche in den Straßen von Nassau; Mancome Seepgood ist ein Wortspiel mit Guybrush Threepwood.",
                  "سباب أهل ناسو؛ وMancome Seepgood تلاعب باسم Guybrush Threepwood.")));
        egg.addView(eggItem(
                s("西班牙主力舰的荒诞结局","The Spanish flagship's absurd fate",
                  "Абсурдный финал испанского флагмана","スペイン主力艦の不条理な結末",
                  "스페인 주력함의 황당한 결말","Le sort absurde du vaisseau amiral espagnol",
                  "Das absurde Ende des spanischen Flaggschiffs","نهاية غريبة لسفينة إسبانيا الرئيسية"),
                s("抢来的战舰触礁搁浅在新手岛，船边藏着宝藏。",
                  "The captured warship runs aground on the starter island, with treasure hidden beside it.",
                  "Захваченный корабль садится на мель у стартового острова, рядом спрятан клад.",
                  "奪った戦艦は初心者島で座礁し、船のそばに宝が隠されている。",
                  "빼앗은 전함은 초보자 섬에 좌초되고, 배 옆에 보물이 숨겨져 있습니다.",
                  "Le navire capturé s'échoue près de l'île de départ, avec un trésor caché à côté.",
                  "Das erbeutete Schiff strandet an der Startinsel; daneben liegt ein versteckter Schatz.",
                  "السفينة المسروقة تجنح قرب جزيرة البداية، وبجانبها كنز مخفي.")));
        p.addView(card(egg));
        p.addView(gap(10));

        LinearLayout decl = col();
        decl.addView(label(s("声明","Credits","Информация","情報","정보","Crédits","Angaben","إقرار")));
        decl.addView(row(s("源码来源","Source","Исходники","ソース","소스","Source","Quelle","المصدر"),
                s("未知","Unknown","Неизвестно","不明","알 수 없음","Inconnu","Unbekannt","غير معروف"), INK));
        decl.addView(row(s("版本","Version","Версия","バージョン","버전","Version","Version","الإصدار"),
                "0.7 " + s("插帧优化版","frame-gen build","с интерполяцией","フレーム生成版",
                        "프레임 생성판","interpolation","Bildgenerierung"), GOLD));
        decl.addView(row(s("改进制作","Made by","Автор","制作","제작","Réalisé par","Erstellt von","إعداد"),
                "B站 haoannn", MINT));
        decl.addView(row(s("交流群","Group","Группа","グループ","그룹","Groupe","Gruppe","المجموعة"),
                "640897668", BLUE));
        decl.addView(gap(6));
        decl.addView(body(s("源码为制作人早期在外网发现的，原作者不明；认识作者欢迎联系补署名。",
                "The source was found online by the porter; the original author is unknown. Contact us to add credit.",
                "Исходники найдены автором порта в сети, оригинальный автор неизвестен. Напишите, чтобы добавить подпись.",
                "ソースは制作者が海外で発見したもので、原作者は不明です。ご存知の方はご連絡ください。",
                "소스는 제작자가 해외에서 발견했으며 원작자는 불명입니다. 아시는 분은 연락 주세요.",
                "Le code source a été trouvé en ligne par le porteur ; l'auteur original est inconnu. Contactez-nous pour ajouter un crédit.",
                "Der Quellcode wurde vom Porter im Netz gefunden; der ursprüngliche Autor ist unbekannt. Melden Sie sich für einen Credit.",
                "وُجد الكود المصدري على الإنترنت بواسطة الناقل، والمؤلف الأصلي غير معروف. تواصل معنا لإضافة الاسم."), MUT, 11f));
        decl.addView(gap(6));
        decl.addView(body(s("如果手头有闲钱可以赞助，会加速下一代改进开发。",
                "If you have spare change, a donation speeds up the next round of work.",
                "Если есть лишние деньги, донат ускорит следующую доработку.",
                "余裕があればご支援いただけると次回の改善が早まります。",
                "여유가 있으시면 후원이 다음 개선을 앞당깁니다.",
                "Un don accélère la prochaine série d'améliorations.",
                "Eine Spende beschleunigt die nächste Runde Verbesserungen.",
                "التبرع يسرّع الجولة القادمة من التحسينات."), 0xCCF2D98C, 11f));
        decl.addView(gap(8));
        decl.addView(btn(s("❤　赞赏支持","❤  Support","❤  Поддержать","❤　支援する","❤  후원",
                "❤　Soutenir","❤　Unterstützen","❤　الدعم"), this::showDonate));
        p.addView(card(decl));
        return p;
    }
    View eggItem(String t, String d) {
        LinearLayout b = col();
        TextView title = new TextView(this);
        title.setText(t); title.setTextColor(GOLD); title.setTextSize(12.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        b.addView(title);
        b.addView(body(d, MUT, 11.5f));
        b.setPadding(0, dp(6), 0, dp(2));
        return b;
    }
    void showDonate() {
        LinearLayout box = col(); box.setPadding(dp(16), dp(16), dp(16), dp(8));
        TextView t = new TextView(this);
        t.setText(s("如果喜欢我移植的游戏，别忘了请我喝杯奶茶 🧋",
                "If you enjoy the ports, buy me a bubble tea 🧋",
                "Если нравятся порты — угостите меня чаем с молоком 🧋",
                "移植が気に入ったら、ミルクティーをごちそうしてください 🧋",
                "이식작이 마음에 든다면 밀크티 한 잔 부탁드립니다 🧋",
                "Si les portages vous plaisent, offrez-moi un thé au lait 🧋",
                "Wenn die Ports gefallen, spendieren Sie mir einen Milchtee 🧋",
                "إن أعجبتك المنقولات، اهدني كوب شاي بالحليب 🧋"));
        t.setTextColor(INK); t.setTextSize(13f); box.addView(t);
        try {
            File f = new File(Environment.getExternalStorageDirectory(), "AC4Launcher/donate.png");
            Bitmap bmp = null;
            if (f.isFile()) {
                BitmapFactory.Options o = new BitmapFactory.Options(); o.inSampleSize = 2;
                bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            }
            if (bmp != null) {
                ImageView iv = new ImageView(this); iv.setImageBitmap(bmp); iv.setAdjustViewBounds(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(220), -2);
                lp.gravity = Gravity.CENTER_HORIZONTAL; lp.topMargin = dp(10);
                box.addView(iv, lp);
            }
        } catch (Throwable ignored) {}
        TextView th = new TextView(this);
        th.setText("\n" + s("再次感谢各位义父的支持","Thanks again for the support",
                "Спасибо всем за поддержку","改めて、支援に感謝します","다시 한 번 감사드립니다",
                "Merci encore pour votre soutien","Nochmals danke für die Unterstützung",
                "شكرًا مجددًا على الدعم"));
        th.setTextColor(GOLD); th.setTextSize(12f); th.setGravity(Gravity.CENTER);
        box.addView(th);
        new AlertDialog.Builder(this).setView(box)
                .setPositiveButton(s("关闭","Close","Закрыть","閉じる","닫기",
                        "Fermer","Schließen","إغلاق"), null).show();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if ("pad".equals(page) && e.getDevice() != null
                && (e.getDevice().getSources() & InputDevice.SOURCE_GAMEPAD) != 0) {
            String s = KeyEvent.keyCodeToString(e.getKeyCode())
                    + (e.getAction()==KeyEvent.ACTION_DOWN ? " ↓" : " ↑");
            ev.addLast(s); while (ev.size() > 6) ev.removeFirst();
            if (padLog != null) {
                StringBuilder b = new StringBuilder();
                for (String x : ev) b.append(x).append('\n');
                padLog.setText(b.toString());
            }
        }
        return super.dispatchKeyEvent(e);
    }
}
