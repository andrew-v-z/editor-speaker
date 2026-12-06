package ru.a.editor_speaker;

import static ru.a.editor_speaker.Settings.CHANGED;
import static ru.a.editor_speaker.Settings.CONTENT;
import static ru.a.editor_speaker.Settings.DOCUMENTS;
import static ru.a.editor_speaker.Settings.EDIT_FILE;
import static ru.a.editor_speaker.Settings.FOLDER;
import static ru.a.editor_speaker.Settings.HTML_FILE;
import static ru.a.editor_speaker.Settings.MATCH;
import static ru.a.editor_speaker.Settings.MODIFIED;
import static ru.a.editor_speaker.Settings.NEW_FILE;
import static ru.a.editor_speaker.Settings.PATH;
import static ru.a.editor_speaker.Settings.PREF_HIGHLIGHT;
import static ru.a.editor_speaker.Settings.PREF_PATHS;
import static ru.a.editor_speaker.Settings.PREF_SAVE;
import static ru.a.editor_speaker.Settings.PREF_SIZE;
import static ru.a.editor_speaker.Settings.PREF_SPEED;
import static ru.a.editor_speaker.Settings.PREF_SUGGEST;
import static ru.a.editor_speaker.Settings.PREF_THEME;
import static ru.a.editor_speaker.Settings.PREF_TYPE;
import static ru.a.editor_speaker.Settings.PREF_WRAP;
import static ru.a.editor_speaker.Settings.TEXT_HTML;
import static ru.a.editor_speaker.Settings.TEXT_PLAIN;
import static ru.a.editor_speaker.Settings.TEXT_WILD;
import static ru.a.editor_speaker.Settings.TOO_LARGE;

import android.Manifest;
import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.support.v4.content.FileProvider;
import android.text.Editable;
import android.text.InputType;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.ActionMode;
import android.view.ContextThemeWrapper;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.SubMenu;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SearchView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.ibm.icu.text.CharsetDetector;
import com.ibm.icu.text.CharsetMatch;

import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.lang.ref.WeakReference;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Editor extends Activity implements TextToSpeech.OnInitListener {

    private final static String LOG_TAG = "myLogs";
    public static SharedPreferences prefs;
    private TextToSpeech tts;
    private android.media.session.MediaSession mediaSession;
    private android.media.AudioManager audioManager;
    private android.media.MediaPlayer mediaPlayer;
    private boolean isScreenDimmedNow = false;
    private android.media.AudioFocusRequest audioFocusRequest; // Для Android 8.0+
    public final static Pattern PATTERN_CHARS =
            Pattern.compile("[\\(\\)\\[\\]\\{\\}\\<\\>\"'`]");
    public final static String BRACKET_CHARS = "([{<";

    public final static String HTML_HEAD =
            "<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n" +
                    "<meta name=\"viewport\" content=\"width=device-width, " +
                    "initial-scale=1.0\">\n</head>\n<body>\n";
    public final static String HTML_TAIL = "\n</body>\n</html>\n";
    public final static String FILE_PROVIDER =
            "ru.a.editor_speaker.fileprovider";
    public final static String OPEN_NEW =
            "ru.a.editor_speaker.OPEN_NEW";

    public final static String CC_EXT =
            "\\.(c(c|pp|xx|\\+\\+)?|go|h|java|js|kt|m|py|swift)";

    public final static String HTML_EXT = "\\.html?";

    public final static String CSS_EXT = "\\.css?";

    public final static String ORG_EXT = "\\.org";

    public final static String MD_EXT = "\\.md";

    public final static String SH_EXT = "\\.sh";

    // Syntax patterns
    public final static Pattern KEYWORDS = Pattern.compile
            ("\\b(abstract|and|arguments|as(m|sert|sociativity)?|auto|break|" +
                    "case|catch|chan|char|class|con(st|tinue|venience)|continue|" +
                    "de(bugger|f|fault|fer|in|init|l|lete)|didset|do(ne)?|dynamic" +
                    "(type)?|el(if|se)|enum|esac|eval|ex(cept|ec|plicit|port|" +
                    "tends|tension|tern)|fal(lthrough|se)|fi(nal|nally)?|for|" +
                    "friend|from|fun(c(tion)?)?|get|global|go(to)?|if|" +
                    "im(plements|port)|in(fix|it|line|out|stanceof|terface|" +
                    "ternal)?|is|lambda|lazy|left|let|local|map|mut(able|ating)|" +
                    "namespace|native|new|nil|none|nonmutating|not|null|" +
                    "operator|optional|or|override|package|pass|postfix|" +
                    "pre(cedence|fix)|print|private|prot(ected|ocol)|public|" +
                    "raise|range|register|required|return|right|select|self|" +
                    "set|signed|sizeof|static|strictfp|struct|subscript|super|" +
                    "switch|synchronized|template|th(en|is|rows?)|transient|" +
                    "true|try|type(alias|def|id|name|of)?|un(ion|owned|signed)|" +
                    "using|va(l|r)|virtual|void|volatile|weak|wh(en|ere|ile)|willset|" +
                    "with|yield)\\b", Pattern.MULTILINE);

    public final static Pattern TYPES = Pattern.compile
            ("\\b(j?bool(ean)?|(u|j)?(byte|char|double|float|int(eger)?|" +
                    "long|short))\\b", Pattern.MULTILINE);

    public final static Pattern ANNOTATION =
            Pattern.compile("@\\b[A-Za-z]+\\b", Pattern.MULTILINE);

    public final static Pattern CC_COMMENT = Pattern.compile
            ("//.*$|(\"(?:\\\\[^\"]|\\\\\"|.)*?\")|(?s)/\\*.*?\\*/",
                    Pattern.MULTILINE);

    public final static Pattern CLASS = Pattern.compile
            ("\\b[A-Z][A-Za-z0-9_]+\\b", Pattern.MULTILINE);

    public final static Pattern CONSTANT = Pattern.compile
            ("\\b(([A-Z][A-Z0-9_]+)|(k[A-Z][A-Za-z0-9]+))\\b",
                    Pattern.MULTILINE);

    public final static Pattern OPERATOR = Pattern.compile
            ("[+-=:;<>|!%^&*/?]+", Pattern.MULTILINE);

    public final static Pattern NUMBER = Pattern.compile
            ("\\b\\d+(\\.\\d*)?(e(\\+|\\-)?\\d+)?\\b",
                    Pattern.MULTILINE);

    public final static Pattern QUOTED = Pattern.compile
            // "'([^\\\\']+|\\\\([btnfr\"'\\\\]|" +
            // "[0-3]?[0-7]{1,2}|u[0-9a-fA-F]{4}))*'|" +
                    ("\"([^\\\\\"]+|\\\\([btnfr\"'\\\\]|" +
                                    "[0-3]?[0-7]{1,2}|u[0-9a-fA-F]{4}))*\"",
                            Pattern.MULTILINE);

    public final static Pattern HTML_TAGS = Pattern.compile
            ("\\b(html|base|head|link|meta|style|title|body|address|article|" +
                            "aside|footer|header|h\\d|hgroup|main|nav|section|blockquote|dd|" +
                            "dir|div|dl|dt|figcaption|figure|hr|li|ol|p|pre|ul|a|abbr|" +
                            "b|bdi|bdo|br|cite|code|data|dfn|em|i|kbd|mark|q|rb|rp|rt|rtc|" +
                            "ruby|s|samp|small|span|strong|sub|sup|time|tt|u|var|wbr|area|" +
                            "audio|img|map|track|video|applet|embed|iframe|noembed|object|" +
                            "param|picture|source|canvas|noscript|script|del|ins|caption|" +
                            "col|colgroup|table|tbody|td|tfoot|th|thead|tr|button|datalist|" +
                            "fieldset|form|input|label|legend|meter|optgroup|option|output|" +
                            "progress|select|textarea|details|dialog|menu|menuitem|summary|" +
                            "content|element|shadow|slot|template|acronym|basefont|" +
                            "bgsound|big|blink|center|command|font|" +
                            "frame|frameset|image|isindex|keygen|listing|marquee|" +
                            "multicol|nextid|nobr|noframes|plaintext|spacer|" +
                            "strike|xmp|doctype)\\b",
                    Pattern.MULTILINE | Pattern.CASE_INSENSITIVE);

    public final static Pattern HTML_ATTRS = Pattern.compile
            ("\\b(accept|accesskey|action|align|allow|alt|async|" +
                            "auto(capitalize|complete|focus|play)|background|" +
                            "bgcolor|border|buffered|challenge|charset|checked|cite|" +
                            "class|code(base)?|color|cols|colspan|content(" +
                            "editable)?|contextmenu|controls|coords|crossorigin|" +
                            "csp|data|datetime|decoding|def(ault|er)|dir|dirname|" +
                            "disabled|download|draggable|dropzone|enctype|enterkeyhint|" +
                            "equiv|for|form(action|novalidate)?|headers|height|" +
                            "hidden|high|href(lang)?|http|icon|id|importance|" +
                            "inputmode|integrity|intrinsicsize|ismap|itemprop|keytype|" +
                            "kind|label|lang|language|list|loading|loop|low|manifest|" +
                            "max|maxlength|media|method|min|minlength|multiple|muted|" +
                            "name|novalidate|open|optimum|pattern|ping|placeholder|" +
                            "poster|preload|property|radiogroup|readonly|referrerpolicy|" +
                            "rel|required|reversed|rows|rowspan|sandbox|scope|scoped|" +
                            "selected|shape|size|sizes|slot|span|spellcheck|src|srcdoc|" +
                            "srclang|srcset|start|step|style|summary|tabindex|target|" +
                            "title|translate|type|usemap|value|width|wrap)\\b",
                    Pattern.MULTILINE);

    public final static Pattern HTML_COMMENT =
            Pattern.compile("<!--.*?-->", Pattern.MULTILINE);

    public final static Pattern CSS_STYLES = Pattern.compile
            ("\\b(action|active|additive|adjust|after|align|all|alternates|" +
                            "animation|annotation|area|areas|as|asian|attachment|attr|" +
                            "auto|backdrop|backface|background|basis|before|behavior|" +
                            "bezier|bidi|blend|block|blur|border|both|bottom|box|break|" +
                            "brightness|calc|caps|caption|caret|cells|center|ch|change|" +
                            "character|charset|checked|child|circle|clamp|clear|clip|" +
                            "cm|collapse|color|column|columns|combine|composite|conic|" +
                            "content|contrast|count|counter|counters|cross|cubic|cue|" +
                            "cursor|decoration|default|deg|delay|dir|direction|" +
                            "disabled|display|dpcm|dpi|dppx|drop|duration|east|element|" +
                            "ellipse|em|emphasis|empty|enabled|end|env|events|ex|face|" +
                            "fade|fallback|family|feature|fill|filter|first|fit|flex|" +
                            "float|flow|focus|font|format|forms|fr|frames|fullscreen|" +
                            "function|gap|grad|gradient|grayscale|grid|grow|hanging|" +
                            "height|historical|hover|hsl|hsla|hue|hyphens|hz|image|import|" +
                            "in|increment|indent|indeterminate|index|inherit|initial|" +
                            "inline|inset|inside|invalid|invert|isolation|items|" +
                            "iteration|justify|khz|kerning|keyframes|lang|language|" +
                            "last|layout|leader|left|letter|ligatures|line|linear|link|" +
                            "list|local|margin|mask|matrix|matrix3d|max|media|min|" +
                            "minmax|mix|mm|mode|ms|name|namespace|negative|none|not|nth|" +
                            "numeric|object|of|offset|only|opacity|optical|optional|" +
                            "order|orientation|origin|ornaments|orphans|out|outline|" +
                            "outset|outside|overflow|override|pad|padding|page|path|pc|" +
                            "perspective|place|placeholder|play|pointer|polygon|" +
                            "position|prefix|property|pt|punctuation|px|q|quotes|rad|" +
                            "radial|radius|range|read|rect|relative|rem|rendering|repeat|" +
                            "repeating|required|reset|resize|revert|rgb|rgba|right|" +
                            "root|rotate|rotate3d|rotatex|rotatey|rotatez|row|rows|" +
                            "rule|s|saturate|scale|scale3d|scalex|scaley|scalez|scope|" +
                            "scroll|scrollbar|selection|self|sepia|set|settings|shadow|" +
                            "shape|shrink|side|size|sizing|skew|skewx|skewy|slice|" +
                            "slotted|snap|source|space|spacing|span|speak|src|start|" +
                            "state|static|steps|stop|stretch|style|styleset|stylistic|suffix|" +
                            "supports|swash|symbols|synthesis|system|tab|table|target|" +
                            "template|text|threshold|timing|top|touch|transform|" +
                            "transition|translate|translate3d|translatex|translatey|" +
                            "translatez|turn|type|underline|unicode|unset|upright|url|" +
                            "user|valid|values|var|variant|variation|vertical|vh|" +
                            "viewport|visibility|visited|vmax|vmin|vw|weight|white|" +
                            "widows|width|will|word|wrap|write|writing|x|y|z|zoom)\\b",
                    Pattern.MULTILINE);

    public final static Pattern CSS_HEX = Pattern.compile
            ("#\\b[A-Fa-f0-9]+\\b", Pattern.MULTILINE);

    public final static Pattern ORG_HEADER = Pattern.compile
            ("(^\\*+ +.+$)|(^#\\+.+$)", Pattern.MULTILINE);

    public final static Pattern ORG_LINK = Pattern.compile
            ("\\[\\[.*?\\]\\]", Pattern.MULTILINE);

    public final static Pattern ORG_EMPH = Pattern.compile
            ("(([*~/+=]+)\\b(\\w| )+?\\b\\2)|(\\b(_{1,2})(\\w| )+?\\5\\b)",
                    Pattern.MULTILINE);

    public final static Pattern ORG_COMMENT = Pattern.compile
            ("(^# .*$)|(@@.*?@@)", Pattern.MULTILINE);

    public final static Pattern MD_HEADER = Pattern.compile
            ("(^.+\\s+-+$)|(^.+\\s+=+$)|(^#+ +.+$)", Pattern.MULTILINE);

    public final static Pattern MD_LINK = Pattern.compile
            ("(\\!?\\[.+\\] *\\(.+\\))|(!?\\[.+\\] *\\[.+\\])|" +
                    "( *\\[.+\\]: +.+$)", Pattern.MULTILINE);

    public final static Pattern MD_EMPH = Pattern.compile
            ("(([*~]{1,2})\\b(\\w| )+?\\b\\2)|(\\b(_{1,2})(\\w| )+?\\5\\b)",
                    Pattern.MULTILINE);

    public final static Pattern MD_CODE = Pattern.compile
            ("(^ {4,}.+$)|(`.+?`)", Pattern.MULTILINE);

    public final static Pattern SH_VAR = Pattern.compile
            ("(\\$\\b\\w+\\b)|(\\$\\{.+?\\})|(\\$\\(.+?\\))", Pattern.MULTILINE);

    public final static Pattern SH_COMMENT = Pattern.compile
            ("#.*$", Pattern.MULTILINE);

    private final static double KEYBOARD_RATIO = 0.25;

    private final static int MENU_SIZE = 192;
    private final static int FOLDER_OFFSET = 0x7d000000;
    private final static int POSITION_DELAY = 128;
    private final static int UPDATE_DELAY = 128;
    private final static int FIND_DELAY = 128;
    private final static int MAX_PATHS = 20;

    private final static int REQUEST_READ = 1;
    private final static int REQUEST_SAVE = 2;
    private final static int REQUEST_OPEN = 3;

    private final static int OPEN_DOCUMENT   = 1;
    private final static int CREATE_DOCUMENT = 2;
    private final static int SPEECH_CHECK_CODE = 147;
    private final static int RECOGN_CHECK_CODE = 148;

    private final static int LIGHT = 1;
    private final static int DARK  = 2;
    private final static int BLACK = 3;
    private final static int RETRO = 4;

    private final static int TINY   = 8;
    private final static int SMALL  = 12;
    private final static int MEDIUM = 18;
    private final static int LARGE  = 24;
    private final static int HUGE  =  32;

    private final static int NORMAL = 1;
    private final static int MONO   = 2;

    private final static int NO_SYNTAX   = 0;
    private final static int CC_SYNTAX   = 1;
    private final static int HTML_SYNTAX = 2;
    private final static int CSS_SYNTAX  = 3;
    private final static int ORG_SYNTAX  = 4;
    private final static int MD_SYNTAX   = 5;
    private final static int SH_SYNTAX   = 6;
    private final static int DEF_SYNTAX  = 7;
    private final static int MaxL = TextToSpeech.getMaxSpeechInputLength()-200;
    private boolean speaking_in_progress = false;
    private boolean MicEnabled;
    private boolean isTalking = false;
    private boolean save_file_props_on_stop = true;
    private boolean comma = false;
    private int frame_num;
    private int file_shift;

    private Uri uri;
    private File file;
    private String path;
    private Uri content;
    private String match;
    private EditText textEdit;
    private TextView customView;
    private MenuItem searchItem;
    private SearchView searchView;
    private ScrollView scrollView;
    private Runnable updateCharCount;
    private Runnable updateHighlight;

    private ScaleGestureDetector scaleDetector;

    private ArrayList<Book> recentBooks;

    private boolean highlight = false;

    private boolean save_var = false;
    private boolean wrap = false;
    private boolean suggest = true;

    private boolean changed = false;
    private long modified;

    private int speed;
    private int theme = DARK;
    private int size = MEDIUM;
    private int type = MONO;

    private int syntax;

    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        hideDefaultControls(this);
    }

    public static void hideDefaultControls(final Activity activity) {
//        activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FORCE_NOT_FULLSCREEN);
//        activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);

        final Window window = activity.getWindow();

        if (window == null)    return;
        final View decorView = window.getDecorView();
        int uiOptions = decorView.getSystemUiVisibility();
        uiOptions |= View.SYSTEM_UI_FLAG_LOW_PROFILE | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
//        uiOptions |= View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR |
//        View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        decorView.setSystemUiVisibility(uiOptions);
    }

    // onCreate
    @SuppressLint("InvalidWakeLockTag")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        prefs = getSharedPreferences("settings", Context.MODE_PRIVATE);

        save_var = prefs.getBoolean(PREF_SAVE, false);
        wrap = prefs.getBoolean(PREF_WRAP, true);
        suggest = prefs.getBoolean(PREF_SUGGEST, true);
        highlight = prefs.getBoolean(PREF_HIGHLIGHT, false);

        theme = prefs.getInt(PREF_THEME, DARK);
        size = prefs.getInt(PREF_SIZE, SMALL);
        type = prefs.getInt(PREF_TYPE, MONO);
        speed = prefs.getInt(PREF_SPEED, 135);

        Set<String> hs = prefs.getStringSet(PREF_PATHS, new HashSet<>());
        Set<String> pathSet = new HashSet<>(hs);
        recentBooks = new ArrayList<>();
        if (pathSet.size()>0) {
            for (String data : pathSet) {
                String[] items = data.split("\\^");
                recentBooks.add(new Book(Long.parseLong(items[0]), items[1], Integer.parseInt(items[2]), Integer.parseInt(items[3])));
            }
        }
        FileUtils.sortRecentByDateNewestToOldest(recentBooks);

        switch (theme)  {
            case LIGHT:
                setTheme(R.style.AppTheme);
                break;
            case DARK:
                setTheme(R.style.AppDarkTheme);
                break;
            case BLACK:
                setTheme(R.style.AppBlackTheme);
                break;
            case RETRO:
                setTheme(R.style.AppRetroTheme);
                break;
        }

        if (wrap)
            setContentView(R.layout.wrap);
        else
            setContentView(R.layout.edit);

        textEdit = findViewById(R.id.text);
        scrollView = findViewById(R.id.vscroll);

        Objects.requireNonNull(getActionBar()).setSubtitle(match);

        updateCharCount = this::wordCountText_orBTcharge;

        PackageManager packManager = getPackageManager();
        List<ResolveInfo> intActivities = packManager.queryIntentActivities
                (new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH), 0);
        if (intActivities.size() != 0) {
            MicEnabled = true;
            Intent checkTTSIntent = new Intent();
            checkTTSIntent.setAction(TextToSpeech.Engine.ACTION_CHECK_TTS_DATA);
            startActivityForResult(checkTTSIntent, RECOGN_CHECK_CODE);
        } else {
            MicEnabled = false;
            Toast.makeText(this, "М-мда, не поддерживается у вас :(", Toast.LENGTH_LONG).show();
        }
        invalidateOptionsMenu();

        if (!suggest)
            textEdit.setInputType(InputType.TYPE_CLASS_TEXT |
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                    InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);

        setSizeAndTypeface(size, type);

        Intent intent = getIntent();
        Uri uri = intent.getData();

        switch (Objects.requireNonNull(intent.getAction()))  {
            case Intent.ACTION_EDIT:
            case Intent.ACTION_VIEW:
                if ((savedInstanceState == null) && (uri != null))
                    readFile(uri);

                getActionBar().setDisplayHomeAsUpEnabled(true);
                break;

            case Intent.ACTION_SEND:
                if (savedInstanceState == null) {
                    // Get uri
                    uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
                    // Get text
                    String text = intent.getStringExtra(Intent.EXTRA_TEXT);
                    if (uri != null)
                        readFile(uri);
                    else if (text != null) {
                        newFile(text);
                        changed = true;
                    } else
                        defaultFile();
                }
                break;

            case OPEN_NEW:
                if (savedInstanceState == null) {
                    newFile(true);
                    textEdit.postDelayed(this::editClicked, UPDATE_DELAY);
                }
                break;

            case Intent.ACTION_MAIN:
                if (savedInstanceState == null)
                    alertDialog(R.string.appName, R.string.getlastfile,
                        R.string.ok, R.string.cancel, (dialog, id) -> {
                            switch (id) {
                                case DialogInterface.BUTTON_NEGATIVE:
                                    match = getString(R.string.detect);

                                    if (recentBooks.size()>0) {
                                        String name = recentBooks.get(0).getn();
                                        File file = new File(name);
                                        // Check absolute file
                                        if (!file.isAbsolute())
                                            file = new File(Environment.getExternalStorageDirectory(), name);
                                        // Check it exists
                                        Uri uri_local;
                                        if (file.exists()) {
                                            uri_local = Uri.fromFile(file);
                                            readFile(uri_local);
                                        } else
                                            defaultFile();
                                    } else defaultFile();
                                    break;
                                case DialogInterface.BUTTON_POSITIVE:
                                    defaultFile();
                            }
                        }
                    );
        }

        setListeners();

        android.hardware.SensorManager sensorManager = (android.hardware.SensorManager) getSystemService(Context.SENSOR_SERVICE);
// Берем датчик света (тип 5), который точно активен в системе
        android.hardware.Sensor lightSensor = sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_LIGHT);

        if (sensorManager != null && lightSensor != null) {
            // Регистрируем proximityListener напрямую в onCreate
            sensorManager.registerListener(proximityListener, lightSensor, android.hardware.SensorManager.SENSOR_DELAY_NORMAL);
//            Log.d(LOG_TAG, "СВЕТ: Датчик успешно запущен из onCreate");
        }

//        android.hardware.SensorManager sm = (android.hardware.SensorManager) getSystemService(SENSOR_SERVICE);
//        java.util.List<android.hardware.Sensor> list = sm.getSensorList(android.hardware.Sensor.TYPE_ALL);
//        for (android.hardware.Sensor s : list) {
//            Log.d(LOG_TAG, "ДАТЧИК: " + s.getName() + " тип: " + s.getType());
//        }
    }

    // setListeners
    private void setListeners() {
        scaleDetector = new ScaleGestureDetector(this, new ScaleListener());

        if (textEdit != null)  {
            textEdit.addTextChangedListener(new TextWatcher() {
                // afterTextChanged
                @Override
                public void afterTextChanged(Editable s) {
                    if (!changed && (tts == null || !tts.isSpeaking())) {
                        changed = true;
                        invalidateOptionsMenu();
                    }

                    if (updateHighlight != null) {
                        textEdit.removeCallbacks(updateHighlight);
                        textEdit.postDelayed(updateHighlight, UPDATE_DELAY);
                    }

                    if (updateCharCount != null) {
                        textEdit.removeCallbacks(updateCharCount);
                        textEdit.postDelayed(updateCharCount, UPDATE_DELAY);
                    }
                }

                // beforeTextChanged
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                    if (searchItem != null && searchItem.isActionViewExpanded()) {
                        final CharSequence query = searchView.getQuery();

                        textEdit.postDelayed(() -> {
                            if (searchItem != null && searchItem.isActionViewExpanded()) {
                                if (query != null)
                                    searchView.setQuery(query, false);
                            }
                        }, UPDATE_DELAY);
                    }
                }

                // onTextChanged
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}
            });

            // onFocusChange
            textEdit.setOnFocusChangeListener((v, hasFocus) -> {
                // Hide keyboard
                InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (!hasFocus)
                    manager.hideSoftInputFromWindow(v.getWindowToken(), 0);

                if (updateHighlight != null) {
                    textEdit.removeCallbacks(updateHighlight);
                    textEdit.postDelayed(updateHighlight, UPDATE_DELAY);
                }
            });

            textEdit.setOnClickListener(v -> {
                Objects.requireNonNull(getActionBar()).setDisplayHomeAsUpEnabled(false);
                isScreenDimmedNow = false;
                v.setAlpha(1f);
            });
            // onLongClick
            textEdit.setOnLongClickListener(v -> {
                if (textEdit.length()<4000)
                    shareFile(textEdit.getText().toString());
                return false;
            });

            textEdit.getViewTreeObserver().addOnGlobalLayoutListener(
                    new ViewTreeObserver.OnGlobalLayoutListener() {
                        private boolean keyboard;

                        // onGlobalLayout
                        @Override
                        public void onGlobalLayout() {
                            if (updateHighlight != null) {
                                int rootHeight = scrollView.getRootView().getHeight();
                                int height = scrollView.getHeight();

                                boolean shown = (((rootHeight - height) / (double) rootHeight) > KEYBOARD_RATIO);

                                if (shown != keyboard) {
                                    if (!shown) {
                                        textEdit.removeCallbacks(updateHighlight);
                                        textEdit.postDelayed(updateHighlight, UPDATE_DELAY);
                                    }
                                    keyboard = shown;
                                }
                            }
                        }
                    });
        }

        if (scrollView != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                // onScrollChange
                scrollView.setOnScrollChangeListener((v, x, y, oldX, oldY) -> {
                    if (updateHighlight != null) {
                        textEdit.removeCallbacks(updateHighlight);
                        textEdit.postDelayed(updateHighlight, UPDATE_DELAY);
                    }
                });
            else
                // onScrollChange
                scrollView.getViewTreeObserver().addOnScrollChangedListener(() -> {
                    if (updateHighlight != null) {
                        textEdit.removeCallbacks(updateHighlight);
                        textEdit.postDelayed(updateHighlight, UPDATE_DELAY);
                    }
                });
        }
    }

    protected void onStop() {
        super.onStop();
        isTalking = false;
        if (tts !=null) {
            tts.stop();
            tts.shutdown();
        }

        // Stop highlighting
        textEdit.removeCallbacks(updateHighlight);
        textEdit.removeCallbacks(updateCharCount);

        SharedPreferences.Editor editor = prefs.edit();

        editor.putBoolean(PREF_SAVE, save_var);
        editor.putBoolean(PREF_WRAP, wrap);
        editor.putBoolean(PREF_SUGGEST, suggest);
        editor.putBoolean(PREF_HIGHLIGHT, highlight);
        editor.putInt(PREF_THEME, theme);
        editor.putInt(PREF_SIZE, size);
        editor.putInt(PREF_TYPE, type);

         if (save_file_props_on_stop)  saveFileProps(path);
        // Sort in reverse order, remove old
        FileUtils.sortRecentByDateNewestToOldest(recentBooks);
        while (true) {
            if (recentBooks.size() > MAX_PATHS) recentBooks.remove(recentBooks.get(recentBooks.size()-1));
            else break;
        }

        Set<String> bookSet = new HashSet<>();
        for (Book book: recentBooks) {
            File file = new File(book.getn());
            // Check absolute file
            if (!file.isAbsolute())
                file = new File(Environment.getExternalStorageDirectory(), book.getn());
            if (file.exists())
                bookSet.add(book.mdate +"^"+book.getn()+"^"+ book.getshift()+"^"+ book.getpos());
        }
        editor.putStringSet(PREF_PATHS, bookSet).apply();

        // Save file
        if (changed && save_var && save_file_props_on_stop)
            saveFile();
    }

    @Override
    protected void onStart() {
        super.onStart();
        Intent checkTTSIntent = new Intent();
        checkTTSIntent.setAction(TextToSpeech.Engine.ACTION_CHECK_TTS_DATA);
        startActivityForResult(checkTTSIntent, SPEECH_CHECK_CODE);
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    // onSaveInstanceState
    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putParcelable(CONTENT, content);
        outState.putLong(MODIFIED, modified);
        outState.putBoolean(CHANGED, changed);
        outState.putString(MATCH, match);
        outState.putString(PATH, path);
    }

    // onRestoreInstanceState
    @Override
    public void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);

        path = savedInstanceState.getString(PATH);
        changed = savedInstanceState.getBoolean(CHANGED);
        match = savedInstanceState.getString(MATCH);
        modified = savedInstanceState.getLong(MODIFIED);
        content = savedInstanceState.getParcelable(CONTENT);
        invalidateOptionsMenu();

        file = new File(path);
        uri = Uri.fromFile(file);

        if (content != null)
            setTitle(FileUtils.getDisplayName(this, content, null, null));
        else
            setTitle(uri.getLastPathSegment());
        if (match == null)
            match = "UTF-8";
        Objects.requireNonNull(getActionBar()).setSubtitle(match);

        checkHighlight();

        if (file.lastModified() > modified)
            alertDialog(R.string.appName, R.string.changedReload,
                R.string.reload, R.string.cancel, (dialog, id) -> {
                    if (id == DialogInterface.BUTTON_NEGATIVE) {
                        readFile(uri);
                    }
                });
    }

    // onCreateOptionsMenu
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main_menu, menu);
        // Set up search view
        searchItem = menu.findItem(R.id.search);
        searchView = (SearchView) searchItem.getActionView();
        // Set up search view options and listener
        if (searchView != null) {
            searchView.setSubmitButtonEnabled(true);
            searchView.setImeOptions(EditorInfo.IME_ACTION_GO);
            searchView.setOnQueryTextListener(new QueryTextListener());
        }

        return true;
    }

    // onPrepareOptionsMenu
    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        if (isTalking) {
            isTalking = false;
            tts.stop();
        }

        // Show find all item
        menu.findItem(R.id.findAll).setVisible(searchItem.isActionViewExpanded());

        menu.findItem(R.id.mic).setVisible(true);
        menu.findItem(R.id.mic).setEnabled(MicEnabled);
        menu.findItem(R.id.speak).setVisible(true);

        menu.findItem(R.id.newFile).setVisible(!changed && !searchItem.isActionViewExpanded());
        menu.findItem(R.id.save).setVisible(changed && !searchItem.isActionViewExpanded());

        menu.findItem(R.id.autoSave).setChecked(save_var);
        menu.findItem(R.id.wrap).setChecked(wrap);
        menu.findItem(R.id.suggest).setChecked(suggest);
        menu.findItem(R.id.highlight).setChecked(highlight);

        switch (theme) {
            case LIGHT:
                menu.findItem(R.id.light).setChecked(true);
                break;
            case DARK:
                menu.findItem(R.id.dark).setChecked(true);
                break;
            case BLACK:
                menu.findItem(R.id.black).setChecked(true);
                break;
            case RETRO:
                menu.findItem(R.id.retro).setChecked(true);
                break;
        }

        switch (size) {
            case SMALL:
                menu.findItem(R.id.small).setChecked(true);
                break;
            case MEDIUM:
                menu.findItem(R.id.medium).setChecked(true);
                break;
            case LARGE:
                menu.findItem(R.id.large).setChecked(true);
                break;
        }

        switch (type) {
            case MONO:
                menu.findItem(R.id.mono).setChecked(true);
                break;
            case NORMAL:
                menu.findItem(R.id.normal).setChecked(true);
                break;
        }

        // Get the charsets
        Set<String> keySet = Charset.availableCharsets().keySet();
        // Get the submenu
        MenuItem item = menu.findItem(R.id.charset);
        item.setTitle(match);
        SubMenu sub = item.getSubMenu();
        sub.clear();
        // Add charsets contained in both sets
        sub.add(Menu.NONE, R.id.charsetItem, Menu.NONE, R.string.detect);
        for (String s : keySet) sub.add(Menu.NONE, R.id.charsetItem, Menu.NONE, s);

        // Get the submenu
        item = menu.findItem(R.id.openRecentMenu);
        sub = item.getSubMenu();
        sub.clear();

        for(Book book: recentBooks) {
            String path_l = book.getn();
            // Remove path prefix
            assert path_l != null;
            String name = path_l.replaceFirst(Environment.getExternalStorageDirectory().getPath() + File.separator, "");
            // Create items
            File file = new File(name);
            // Check absolute file
            if (!file.isAbsolute())
                file = new File(Environment.getExternalStorageDirectory(), name);
            if (file.exists())
                sub.add(Menu.NONE, R.id.fileItem, Menu.NONE,
                    TextUtils.ellipsize (file.getName(), new TextPaint(), MENU_SIZE, TextUtils.TruncateAt.MIDDLE)).setTitleCondensed(file.getName());
        }

        // Add clear list item
        sub.add(Menu.NONE, R.id.clearList, Menu.NONE, R.string.clearList);

        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // 1. Отключаем и освобождаем Bluetooth-сессию
        if (mediaSession != null) {
            mediaSession.setActive(false);
            mediaSession.release();
        }

        // 2. Полностью глушим и выгружаем TTS-движок
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
        }
    }

     private final android.hardware.SensorEventListener proximityListener = new android.hardware.SensorEventListener() {
        @Override
        public void onSensorChanged(android.hardware.SensorEvent event) {
            float lux = event.values[0];
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            View v_scroll = findViewById(R.id.text);

            if (lux < 5.0f) {
                if (!isScreenDimmedNow) {
                    isScreenDimmedNow = true;
                    v_scroll.setAlpha(0f);
                }
            } else {
                if (isScreenDimmedNow) {
                    isScreenDimmedNow = false;
                    v_scroll.setAlpha(1f);
                }
            }
        }

        @Override
        public void onAccuracyChanged(android.hardware.Sensor sensor, int accuracy) {
        }
    };

    // onOptionsItemSelected
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                onBackPressed();
                break;
            case R.id.search:
                invalidateOptionsMenu();
                break;
            case R.id.speak:
                frame_num = 0;
                isTalking = !isTalking;
                if (isTalking) {
                    InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                    manager.hideSoftInputFromWindow(textEdit.getWindowToken(), 0);
                }
                speak();
                break;
            case R.id.mic:
                newMic();
                break;
            case R.id.newFile:
                newFile(true);
                break;
            case R.id.open:
                if (!Objects.equals(match, getString(R.string.detect)))
                    match = getString(R.string.detect);
                openFile();
                break;
            case R.id.save:
                saveCheck();
                break;
            case R.id.saveAs:
                saveAs();
                break;
            case R.id.clearList:
                clearList();
                break;
            case R.id.findAll:
                findAll();
                break;
            case R.id.viewMarkdown:
                viewMarkdown();
                break;
            case R.id.autoSave:
                autoSaveClicked(item);
                break;
            case R.id.wrap:
                wrapClicked(item);
                break;
            case R.id.suggest:
                suggestClicked(item);
                break;
            case R.id.highlight:
                highlightClicked(item);
                break;
            case R.id.light:
                lightClicked(item);
                break;
            case R.id.dark:
                darkClicked(item);
                break;
            case R.id.black:
                blackClicked(item);
                break;
            case R.id.retro:
                retroClicked(item);
                break;
            case R.id.small:
                smallClicked(item);
                break;
            case R.id.medium:
                mediumClicked(item);
                break;
            case R.id.large:
                largeClicked(item);
                break;
            case R.id.mono:
                monoClicked(item);
                break;
            case R.id.normal:
                normalClicked(item);
                break;
            case R.id.speak_prop:
                setVoiceClicked();
                break;
            case R.id.fileItem:
                match = getString(R.string.detect);
                openRecent(item);
                break;
            case R.id.charsetItem:
                setCharset(item);
                break;
        }

        // Close text search
        if (searchItem != null && searchItem.isActionViewExpanded() &&
                item.getItemId() != R.id.findAll)
            searchItem.collapseActionView();
        return true;
    }

    // onBackPressed
    @Override
    public void onBackPressed() {
        if (tts !=null && tts.isSpeaking() && isTalking) {
            tts.stop();
            return;
        }
        if (changed)
            alertDialog(R.string.appName, R.string.modified,
                    R.string.save_string, R.string.discard_string, (dialog, id) -> {
                        switch (id) {
                            case DialogInterface.BUTTON_NEGATIVE:
                                saveFile();
                                break;
                            case DialogInterface.BUTTON_POSITIVE:
                                finish();
                        }
                    });
        else
            finish();
    }

    // onActivityResult
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode == RESULT_CANCELED)
            return;

        switch (requestCode) {
            //returned from TTS data check
            case RECOGN_CHECK_CODE:
                //check speech recognition result
                if (resultCode == RESULT_OK) {
                    ArrayList<String> suggestedWords = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    assert suggestedWords != null;
                    String byf = textEdit.getText() + "\n" + suggestedWords.get(0);
                    textEdit.setText(byf);
                    invalidateOptionsMenu();
                }
                break;

            case SPEECH_CHECK_CODE:
                if (resultCode == TextToSpeech.Engine.CHECK_VOICE_DATA_PASS)
                    tts = new TextToSpeech(this, this);
                else {//data not installed, prompt the user to install it
                    //intent will take user to TTS download page in Google Play
                    Intent installTTSIntent = new Intent();
                    installTTSIntent.setAction(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
                    startActivity(installTTSIntent);
                }
                break;

            case OPEN_DOCUMENT:
                content = data.getData();
                readFile(content);
                break;

            case CREATE_DOCUMENT:
                content = data.getData();
                setTitle(FileUtils.getDisplayName(this, content, null, null));
                saveFile();
                break;
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode==79) {
            frame_num = 0;
            isTalking = !isTalking;
            speak();
            return true;
        } else if (event.isCtrlPressed()) { // Check Ctrl key
            switch (keyCode) {
                // Edit, View
                case KeyEvent.KEYCODE_E:
                    editClicked();
                    break;
                // New
                case KeyEvent.KEYCODE_N:
                    newFile(true);
                    break;
                // Open
                case KeyEvent.KEYCODE_O:
                    openFile();
                    break;
                // Save, Save as
                case KeyEvent.KEYCODE_S:
                    if (event.isShiftPressed())
                        saveAs();
                    else
                        saveCheck();
                    break;
                default:
                    return super.onKeyDown(keyCode, event);
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    // dispatchTouchEvent
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        return super.dispatchTouchEvent(event);
    }

    private void editClicked() {
        // Set editable with or without suggestions
        if (suggest)
            textEdit.setInputType(InputType.TYPE_CLASS_TEXT |
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        else
            textEdit.setInputType(InputType.TYPE_CLASS_TEXT |
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                    InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);

        // Change size and typeface temporarily as workaround for yet
        // another obscure feature of some versions of android
        textEdit.setTextSize((size == TINY)? HUGE: TINY);
        textEdit.setTextSize(size);
        textEdit.setTypeface((type == NORMAL)?
                Typeface.MONOSPACE:
                Typeface.DEFAULT, Typeface.NORMAL);
        textEdit.setTypeface((type == NORMAL)?
                Typeface.DEFAULT:
                Typeface.MONOSPACE, Typeface.NORMAL);
        // Update boolean
    }

    private void newMic() {
        // writing from microphone
        newFile(false);

        Intent listenIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        listenIntent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE,
                Objects.requireNonNull(getClass().getPackage()).getName());
        listenIntent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Диктуйте!");
        //set speech model
        listenIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        listenIntent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 10);

        startActivityForResult(listenIntent, RECOGN_CHECK_CODE);
    }

    // newFile
    private void newFile(boolean realNew) {
        save_file_props_on_stop = false;
        // Check if file changed
        if (changed)
            alertDialog(R.string.newFile, R.string.modified,
                    R.string.save_string, R.string.discard_string, (dialog, id) -> {
                        switch (id) {
                            case DialogInterface.BUTTON_NEGATIVE:
                                saveFile();
                                newFile(null);
                                break;
                            case DialogInterface.BUTTON_POSITIVE:
                                if (realNew) newFile(null);
                                break;
                        }
                        invalidateOptionsMenu();
                    });
        else if (realNew)
            newFile(null);

        invalidateOptionsMenu();
    }

    // newFile
    private void newFile(String text) {
        if (text != null)
            textEdit.setText(text);
        else {
            textEdit.setText("");
            changed = false;
        }

        file = getNewFile();
        uri = Uri.fromFile(file);
        path = uri.getPath();

        setTitle(uri.getLastPathSegment());
        match = "UTF-8";
        Objects.requireNonNull(getActionBar()).setSubtitle(match);
    }

    // getNewFile
    private File getNewFile() {
        File documents = new File(Environment.getExternalStorageDirectory(), DOCUMENTS);
        return new File(documents, NEW_FILE);
    }

    // getDefaultFile
    private File getDefaultFile() {
        File documents = new File(Environment.getExternalStorageDirectory(), DOCUMENTS);
        if (documents.exists())    return new File(documents, EDIT_FILE);
        else return null;
    }

    // defaultFile
    private void defaultFile() {
        file = getDefaultFile();
        if (file==null) {
            newFile(true);
            textEdit.postDelayed(this::editClicked, UPDATE_DELAY);
        }

        uri = Uri.fromFile(file);
        path = uri.getPath();

        if (file.exists())
            readFile(uri);
        else {
            setTitle(uri.getLastPathSegment());
            match = "UTF-8";
            Objects.requireNonNull(getActionBar()).setSubtitle(match);
        }
    }

    // setCharset
    private void setCharset(MenuItem item) {
        match = item.getTitle().toString();
        Objects.requireNonNull(getActionBar()).setSubtitle(match);
    }

    // alertDialog
    private void alertDialog(int title, int message,
                             int positiveButton, int negativeButton,
                             DialogInterface.OnClickListener listener) {
        AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, R.style.AlertDialogCustom));
        builder.setTitle(title);
        builder.setMessage(message);
        builder.setCancelable(false);

        // Add the buttons
        builder.setNegativeButton(positiveButton, listener);
        builder.setPositiveButton(negativeButton, listener);

        // Create the AlertDialog
        builder.show();
    }

    // alertDialog
    private void alertDialog(int title, String message, int neutralButton) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(title);
        builder.setMessage(message);

        // Add the buttons
        builder.setNeutralButton(neutralButton, null);

        // Create the AlertDialog
        builder.show();
    }

    Book findByPath(String s) {
        for (Book book: recentBooks)
            if (book.getn().equals(s))  return book;
        return null;
    }

    // save path and positions
    private void saveFileProps(String path) {
        if (path == null)
            return;

        // Save the current position
        Book b;
        if ((b=findByPath(path)) != null)  recentBooks.remove(b);
        recentBooks.add(new Book(new Date().getTime(), path, scrollView.getScrollY(), textEdit.getSelectionStart()));
        FileUtils.sortRecentByDateNewestToOldest(recentBooks);
    }

    // save text reading coordinates
    private void checkForPrecedingFile() {
        File file = new File(path);
        // Check absolute file
        if (!file.isAbsolute())
            file = new File(Environment.getExternalStorageDirectory(), path);
        // Check it exists
        if (file.exists()) {
            saveFileProps(path);
        }
    }

    // openRecent
    private void openRecent(MenuItem item) {
        // Get path from condensed title
        String name = item.getTitleCondensed().toString();
        for(Book book: recentBooks) {
            String path_l = book.getn();
            assert path_l != null;
            String name1 = path_l.replaceFirst(Environment.getExternalStorageDirectory().getPath() + File.separator, "");
            File file = new File(name1);
            if (file.getName().equals(name)) name=name1;
        }
        File file = new File(name);

        // Check absolute file
        if (!file.isAbsolute())
            file = new File(Environment.getExternalStorageDirectory(), name);
        // Check it exists
        if (file.exists()) {
            Uri uri = Uri.fromFile(file);

            if (changed)
                alertDialog(R.string.openRecent_string, R.string.modified,
                        R.string.save_string, R.string.discard_string, (dialog, id) -> {
                            switch (id) {
                                case DialogInterface.BUTTON_NEGATIVE:
                                    saveFile();
                                    checkForPrecedingFile();
                                    readFile(uri);
                                    break;
                                case DialogInterface.BUTTON_POSITIVE:
                                    changed = false;
                                    readFile(uri);
                            }
                        });
            else {
                checkForPrecedingFile();
                readFile(uri);
            }
        }
    }

    // saveAs
    private void saveAs() {
        // Remove path prefix
        String name =
                path.replaceFirst(Environment
                        .getExternalStorageDirectory()
                        .getPath() + File.separator, "");
        // Open dialog
        saveAsDialog(name, (dialog, id) -> {
            switch (id) {
                case DialogInterface.BUTTON_POSITIVE:
                    EditText text = ((Dialog) dialog).findViewById(R.id.pathText);
                    String string = text.getText().toString();

                    // Ignore empty string
                    if (string.isEmpty())
                        return;

                    file = new File(string);

                    // Check absolute file
                    if (!file.isAbsolute())
                        file = new File(Environment.getExternalStorageDirectory(), string);

                    // Set interface title
                    uri = Uri.fromFile(file);
                    String title = uri.getLastPathSegment();
                    setTitle(title);

                    path = file.getPath();
                    content = null;
                    saveFile();
                    break;

                case DialogInterface.BUTTON_NEUTRAL:
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                        intent.setType(TEXT_WILD);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        startActivityForResult(intent, CREATE_DOCUMENT);
                    }
            }
        });
    }

    // saveAsDialog
    private void saveAsDialog(String path,
                              DialogInterface.OnClickListener listener) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.save_string);
        builder.setMessage(R.string.choose);

        // Add the buttons
        builder.setPositiveButton(R.string.save_string, listener);
        builder.setNegativeButton(R.string.cancel, listener);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT)
            builder.setNeutralButton(R.string.storage, listener);

        // Create edit text
        LayoutInflater inflater = (LayoutInflater) builder.getContext()
                .getSystemService(LAYOUT_INFLATER_SERVICE);
        View view = inflater.inflate(R.layout.save_path, null);
        builder.setView(view);

        // Create the AlertDialog
        AlertDialog dialog = builder.show();
        TextView text = dialog.findViewById(R.id.pathText);
        text.setText(path);
    }

    // clearList
    private void clearList() {
        recentBooks.clear();
    }

    // findAll
    public void findAll() {
        // Get search string
        String search = searchView.getQuery().toString();

        FindTask findTask = new FindTask(this);
        findTask.execute(search);
    }

    // viewMarkdown
    private void viewMarkdown() {
        String text = textEdit.getText().toString();

        // Use commonmark
        Parser parser = Parser.builder().build();
        Node document = parser.parse(text);
        HtmlRenderer renderer = HtmlRenderer.builder().build();

        String html = renderer.render(document);

        File file = new File(getCacheDir(), HTML_FILE);
        file.deleteOnExit();

        try (FileWriter writer = new FileWriter(file)) {
            // Add HTML header and footer to make a valid page.
            writer.write(HTML_HEAD);
            writer.write(html);
            writer.write(HTML_TAIL);
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            // Get file provider uri
            Uri uri = FileProvider.getUriForFile (this, FILE_PROVIDER, file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, TEXT_HTML);
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // autoSaveClicked
    private void autoSaveClicked(MenuItem item) {
        save_var = !save_var;
        item.setChecked(save_var);
    }

    // wrapClicked
    private void wrapClicked(MenuItem item) {
        wrap = !wrap;
        item.setChecked(wrap);
        reCreate();
    }

    // suggestClicked
    private void suggestClicked(MenuItem item) {
        suggest = !suggest;
        item.setChecked(suggest);

        if (suggest)
            textEdit.setRawInputType(InputType.TYPE_CLASS_TEXT |
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        else
            textEdit.setRawInputType(InputType.TYPE_CLASS_TEXT |
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                    InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        reCreate();
    }

    // highlightClicked
    private void highlightClicked(MenuItem item) {
        highlight = !highlight;
        item.setChecked(highlight);

        checkHighlight();
    }

    // lightClicked
    private void lightClicked(MenuItem item) {
        theme = LIGHT;
        item.setChecked(true);
        reCreate();
    }

    // darkClicked
    private void darkClicked(MenuItem item) {
        theme = DARK;
        item.setChecked(true);
        reCreate();
    }

    // blackClicked
    private void blackClicked(MenuItem item) {
        theme = BLACK;
        item.setChecked(true);
        reCreate();
    }

    // retroClicked
    private void retroClicked(MenuItem item) {
        theme = RETRO;
        item.setChecked(true);
        reCreate();
    }

    // smallClicked
    private void smallClicked(MenuItem item) {
        size = SMALL;
        item.setChecked(true);

        textEdit.setTextSize(size);
    }

    // mediumClicked
    private void mediumClicked(MenuItem item) {
        size = MEDIUM;
        item.setChecked(true);

        textEdit.setTextSize(size);
    }

    // largeClicked
    private void largeClicked(MenuItem item) {
        size = LARGE;
        item.setChecked(true);

        textEdit.setTextSize(size);
    }

    // monoClicked
    private void monoClicked(MenuItem item) {
        type = MONO;
        item.setChecked(true);

        textEdit.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
    }

    // normalClicked
    private void normalClicked(MenuItem item) {
        type = NORMAL;
        item.setChecked(true);

        textEdit.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
    }

    // setSizeAndTypeface
    private void setSizeAndTypeface(int size, int type) {
        // Set size
        textEdit.setTextSize(size);

        // Set type
        switch (type) {
            case MONO:
                textEdit.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
                break;
            case NORMAL:
                textEdit.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
                break;
        }
    }

    // aboutClicked
    @SuppressLint("SetTextI18n")
    @TargetApi(Build.VERSION_CODES.O)
    private void setVoiceClicked() {
        LinearLayout.LayoutParams lParams;
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.appName);

        builder.setMessage("\nSet voice speed");

        LinearLayout.LayoutParams lpView = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);

        LinearLayout linear=new LinearLayout(this);
        linear.setOrientation(LinearLayout.HORIZONTAL);
        linear.setLayoutParams(lpView);
        linear.setWeightSum(1);
        TextView p = new TextView(this);
        p.setLayoutParams(lpView);
        p.setText(speed+"%");
        p.setPadding(10, 10, 10, 10);

        SeekBar seek=new SeekBar(this);
        seek.setMax(250);
        seek.setMin(80);
        seek.setKeyProgressIncrement(1);
        seek.setLayoutParams(lpView);
        lParams = (LinearLayout.LayoutParams) seek.getLayoutParams();
        lParams.weight = 1f;
        linear.addView(seek);
        linear.addView(p);
        builder.setView(linear);
        seek.setProgress(speed);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser){
                p.setText(progress+"%");
                speed = progress;
            }
            public void onStartTrackingTouch(SeekBar arg0) {}
            public void onStopTrackingTouch(SeekBar seekBar) {
                tts.setSpeechRate(seekBar.getProgress()/100f);
                tts.speak("Тестовая фраза для оценки скорости речи", TextToSpeech.QUEUE_FLUSH, null, null);
            }
        });
        // Button OK
        builder.setPositiveButton("OK", (dialog, which) -> {
            speed = seek.getProgress();
            prefs.edit().putInt(PREF_SPEED, speed).apply();
            tts.setSpeechRate(speed/100f);
            dialog.dismiss();
        });
        builder.create();
        builder.show();
    }

    // recreate
    private void reCreate() {
        if (Build.VERSION.SDK_INT != Build.VERSION_CODES.M)
            recreate();
    }

    // openFile
    private void openFile() {
        // Check if file changed
        if (changed)
            alertDialog(R.string.open, R.string.modified,
                    R.string.save_string, R.string.discard_string, (dialog, id) -> {
                        switch (id) {
                            case DialogInterface.BUTTON_NEGATIVE:
                                saveFile();
                                getFile();
                                break;
                            case DialogInterface.BUTTON_POSITIVE:
                                changed = false;
                                getFile();
                        }
                    });
        else
            getFile();

    }

    // getFile
    private void getFile() {
        // Check permissions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[] {Manifest.permission.WRITE_EXTERNAL_STORAGE,
                                Manifest.permission.READ_EXTERNAL_STORAGE}, REQUEST_OPEN);
                return;
            }
        }

        // Open parent folder
        File dir = file.getParentFile();
        getFile(dir);
    }

    // getFile
    private void getFile(File dir) {
        // Get list of files
        List<File> fileList = getList(dir);

        // Get list of folders
        List<String> dirList = new ArrayList<>();
        dirList.add(File.separator);
        dirList.addAll(Uri.fromFile(dir).getPathSegments());

        // Pop up dialog
        openDialog(dirList, fileList, (dialog, which) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT &&
                    DialogInterface.BUTTON_NEUTRAL == which) {
                // Use storage
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.setType(TEXT_WILD);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(intent, OPEN_DOCUMENT);
                return;
            }

            if (FOLDER_OFFSET <= which) {
                File file = new File(File.separator);
                for (int i = 0; i <= which - FOLDER_OFFSET; i++)
                    file = new File(file, dirList.get(i));
                if (file.isDirectory())
                    getFile(file);
                return;
            }

            File selection = fileList.get(which);
            if (selection.isDirectory())
                getFile(selection);
            else
                readFile(Uri.fromFile(selection));
        });
    }

    // getList
    private List<File> getList(File dir) {
        List<File> list;
        File[] files = dir.listFiles();
        // Check files
        if (files == null) {
            // Create a list with just the parent folder and the
            // external storage folder
            list = new ArrayList<>();
            if (dir.getParentFile() == null)
                list.add(dir);
            else
                list.add(dir.getParentFile());

            list.add(Environment.getExternalStorageDirectory());

            return list;
        }

        // Sort the files
        Arrays.sort(files);
        // Create a list
        list = new ArrayList<>(Arrays.asList(files));
        // Remove hidden files
        Iterator<File> iterator = list.iterator();
        while (iterator.hasNext())  {
            File item = iterator.next();
            if (item.getName().startsWith("."))
                iterator.remove();
        }

        // Add parent folder
        if (dir.getParentFile() == null)
            list.add(0, dir);
        else
            list.add(0, dir.getParentFile());

        return list;
    }

    // openDialog
    private void openDialog(List<String> dirList, List<File> fileList,
                            DialogInterface.OnClickListener listener) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(FOLDER);

        // Add the adapter
        FileAdapter adapter = new FileAdapter(builder.getContext(), fileList);
        builder.setAdapter(adapter, listener);

        // Add storage button
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT)
            builder.setNeutralButton(R.string.storage, listener);
        // Add cancel button
        builder.setNegativeButton(R.string.cancel, null);

        // Create the Dialog
        AlertDialog dialog = builder.create();
        dialog.show();

        // Find the content view
        View view = dialog.findViewById(android.R.id.content);
        // Find the title view
        while (view instanceof ViewGroup)
            view = ((ViewGroup)view).getChildAt(0);
        // Get the parent view
        ViewGroup parent = (ViewGroup) view.getParent();
        // Replace content with scroll view
        parent.removeAllViews();
        HorizontalScrollView scroll = new HorizontalScrollView(dialog.getContext());
        parent.addView(scroll);
        // Add a row of folder buttons
        LinearLayout layout = new LinearLayout(dialog.getContext());
        scroll.addView(layout);
        for (String dir: dirList) {
            Button button = new Button(dialog.getContext());
            button.setId(dirList.indexOf(dir) + FOLDER_OFFSET);
            button.setText(dir);
            button.setOnClickListener((v) -> {
                listener.onClick(dialog, v.getId());
                dialog.dismiss();
            });
            layout.addView(button);
        }

        // Scroll to the end
        scroll.postDelayed(() -> scroll.fullScroll(View.FOCUS_RIGHT), POSITION_DELAY);
    }

    // onRequestPermissionsResult
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        switch (requestCode) {
            case REQUEST_SAVE:
                for (int i = 0; i < grantResults.length; i++)
                    if (permissions[i].equals(Manifest.permission.WRITE_EXTERNAL_STORAGE) &&
                            grantResults[i] == PackageManager.PERMISSION_GRANTED)
                        // Granted, save file
                        saveFile();
                break;

            case REQUEST_READ:
                for (int i = 0; i < grantResults.length; i++)
                    if (permissions[i].equals(Manifest.permission.READ_EXTERNAL_STORAGE) &&
                            grantResults[i] == PackageManager.PERMISSION_GRANTED)
                        // Granted, read file
                        readFile(uri);
                break;

            case REQUEST_OPEN:
                for (int i = 0; i < grantResults.length; i++)
                    if (permissions[i].equals(Manifest.permission.READ_EXTERNAL_STORAGE) &&
                            grantResults[i] == PackageManager.PERMISSION_GRANTED)
                        // Granted, open file
                        getFile();
                break;
        }
    }

    // readFile
    private CharSequence readFile(File file) {
        StringBuilder text = new StringBuilder();
        // Open file
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            try (BufferedReader reader = new BufferedReader
                    (new InputStreamReader(new BufferedInputStream(Files.newInputStream(file.toPath()))))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    text.append(line);
                    text.append(System.getProperty("line.separator"));
                }

                return text;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        return text;
    }

    // readFile
    private void readFile(Uri uri) {
        if (uri == null)   return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)  {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]
                                { Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE },
                        REQUEST_READ);
                this.uri = uri;
                return;
            }
        }

        long size;
        if (CONTENT.equalsIgnoreCase(uri.getScheme()))
            size = FileUtils.getSize(this, uri, null, null);
        else {
            File file = new File(uri.getPath());
            size = file.length();
        }

        Log.d(LOG_TAG, "Size " + size);

        if (size > TOO_LARGE)  {
            String large = getString(R.string.tooLarge);
            large = String.format(large, FileUtils.getReadableFileSize(size));
            alertDialog(R.string.appName, large, R.string.ok);
            return;
        }

        // Stop highlighting
        textEdit.removeCallbacks(updateHighlight);
        textEdit.removeCallbacks(updateCharCount);

        Log.d(LOG_TAG, "Uri: " + uri);

        // Attempt to resolve content uri
        if (CONTENT.equalsIgnoreCase(uri.getScheme())) {
            content = uri;
            uri = resolveContent(uri);
        } else
            content = null;

        Log.d(LOG_TAG, "Uri: " + uri);

        // Read into new file if unresolved
        if (CONTENT.equalsIgnoreCase(uri.getScheme())) {
            file = getNewFile();
            Uri defaultUri = Uri.fromFile(file);
            path = defaultUri.getPath();

            setTitle(FileUtils.getDisplayName(this, content, null, null));
        } else {// Read file
            this.uri = uri;
            path = uri.getPath();
            file = new File(path);

            setTitle(uri.getLastPathSegment());
        }

        textEdit.setText(R.string.loading);

        ReadTask read = new ReadTask(this);
        read.execute(uri);

        changed = false;
        modified = file.lastModified();
        save_file_props_on_stop = true;

        invalidateOptionsMenu();
    }

    // resolveContent
    private Uri resolveContent(Uri uri) {
        String path = FileUtils.getPath(this, uri);

        if (path != null) {
            File file = new File(path);
            if (file.canRead())
                uri = Uri.fromFile(file);
        }

        return uri;
    }

    // saveCheck
    private void saveCheck() {
        Uri uri = Uri.fromFile(file);
        Uri newUri = Uri.fromFile(getNewFile());
        if (Objects.equals(newUri.getPath(), uri.getPath()))
            saveAs();
        else
            saveFile();
    }

    // saveFile
    private void saveFile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]
                        {Manifest.permission.WRITE_EXTERNAL_STORAGE,
                                Manifest.permission.READ_EXTERNAL_STORAGE}, REQUEST_SAVE);
                return;
            }
        }

        // Stop highlighting
        textEdit.removeCallbacks(updateHighlight);
        textEdit.removeCallbacks(updateCharCount);

        save_file_props_on_stop = true;

        if (file.lastModified() > modified)
            alertDialog(R.string.appName, R.string.changedOverwrite,
                    R.string.overwrite, R.string.cancel, (dialog, id) -> {
                        if (id == DialogInterface.BUTTON_NEGATIVE) {
                            saveFile(file);
                        }
                    });
        else {
            if (content == null)
                saveFile(file);
            else {
                saveFile(content);
                content = null;
            }
        }
    }

    // saveFile
    private void saveFile(File file) {
        CharSequence text = textEdit.getText();
        write(text, file);
    }

    // saveFile
    private void saveFile(Uri uri) {
        CharSequence text = textEdit.getText();
        try (OutputStream outputStream = getContentResolver().openOutputStream(uri, "rwt")) {
            write(text, outputStream);
        } catch (Exception e) {
            alertDialog(R.string.appName, e.getMessage(), R.string.ok);
            e.printStackTrace();
        }
    }

    // write
    private void write(CharSequence text, File file) {
        file.getParentFile().mkdirs();

        String charset = "UTF-8";
        if (match != null && !match.equals(getString(R.string.detect)))
            charset = match;

        try (BufferedWriter writer = new BufferedWriter
                (new OutputStreamWriter(new FileOutputStream(file), charset))) {
            writer.append(text);
            writer.flush();
        } catch (Exception e) {
            alertDialog(R.string.appName, e.getMessage(), R.string.ok);
            e.printStackTrace();
            return;
        }

        changed = false;
        invalidateOptionsMenu();
        modified = file.lastModified();
        saveFileProps(file.getPath());
    }

    // write
    private void write(CharSequence text, OutputStream os) {
        String charset = "UTF-8";
        if (match != null && !match.equals(getString(R.string.detect)))
            charset = match;

        try (BufferedWriter writer =
                     new BufferedWriter(new OutputStreamWriter(os, charset))) {
            writer.append(text);
            writer.flush();
        } catch (Exception e) {
            alertDialog(R.string.appName, e.getMessage(), R.string.ok);
            e.printStackTrace();
            return;
        }

        changed = false;
        invalidateOptionsMenu();
    }

    // checkHighlight
    private void checkHighlight() {
        // No syntax
        syntax = NO_SYNTAX;

        // Check extension
        if (highlight && file != null) {
            String ext = FileUtils.getExtension(file.getName());
            if (ext != null) {
                String type = FileUtils.getMimeType(file);
                if (ext.matches(CC_EXT))
                    syntax = CC_SYNTAX;
                else if (ext.matches(HTML_EXT))
                    syntax = HTML_SYNTAX;
                else if (ext.matches(CSS_EXT))
                    syntax = CSS_SYNTAX;
                else if (ext.matches(ORG_EXT))
                    syntax = ORG_SYNTAX;
                else if (ext.matches(MD_EXT))
                    syntax = MD_SYNTAX;
                else if (ext.matches(SH_EXT))
                    syntax = SH_SYNTAX;
                else if (!TEXT_PLAIN.equals(type))
                    syntax = DEF_SYNTAX;
                else
                    syntax = NO_SYNTAX;

                // Add callback
                if (textEdit != null && syntax != NO_SYNTAX) {
                    if (updateHighlight == null)
                        updateHighlight = this::highlightText;

                    textEdit.removeCallbacks(updateHighlight);
                    textEdit.postDelayed(updateHighlight, UPDATE_DELAY);

                    return;
                }
            }
        }

        // Remove highlighting
        if (updateHighlight != null) {
            assert textEdit != null;
            textEdit.removeCallbacks(updateHighlight);
            textEdit.postDelayed(updateHighlight, UPDATE_DELAY);

            updateHighlight = null;
        }
    }

    // highlightText
    private void highlightText() {
        // Get visible extent
        int top = scrollView.getScrollY();
        int height = scrollView.getHeight();

        int line = textEdit.getLayout().getLineForVertical(top);
        int start = textEdit.getLayout().getLineStart(line);
        int first = textEdit.getLayout().getLineStart(line + 1);

        line = textEdit.getLayout().getLineForVertical(top + height);
        int end = textEdit.getLayout().getLineEnd(line);
        int last = (line == 0)? end:
                textEdit.getLayout().getLineStart(line - 1);

        // Move selection if outside range
        if (textEdit.getSelectionStart() < start)
            textEdit.setSelection(first);

        if (textEdit.getSelectionStart() > end)
            textEdit.setSelection(last);

        // Get editable
        Editable editable = textEdit.getEditableText();

        // Get current spans
        ForegroundColorSpan[] spans =
                editable.getSpans(start, end, ForegroundColorSpan.class);
        // Remove spans
        for (ForegroundColorSpan span: spans)
            editable.removeSpan(span);

        Matcher matcher;

        switch (syntax) {
            case NO_SYNTAX:
                // Get current spans
                spans = editable.getSpans(0, editable.length(),
                        ForegroundColorSpan.class);
                // Remove spans
                for (ForegroundColorSpan span: spans)
                    editable.removeSpan(span);
                break;

            case CC_SYNTAX:
                matcher = KEYWORDS.matcher(editable);
                matcher.region(start, end);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(TYPES);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.MAGENTA);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(CLASS);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.BLUE);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(NUMBER);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.YELLOW);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(ANNOTATION);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(CONSTANT);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.LTGRAY);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(OPERATOR);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(CC_COMMENT);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.RED);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                break;

            case HTML_SYNTAX:
                matcher = HTML_TAGS.matcher(editable);
                matcher.region(start, end);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(HTML_ATTRS);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.MAGENTA);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(QUOTED);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.RED);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(HTML_COMMENT);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.RED);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                break;

            case CSS_SYNTAX:
                matcher = CSS_STYLES.matcher(editable);
                matcher.region(start, end);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(CSS_HEX);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.MAGENTA);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(CC_COMMENT);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.RED);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                break;

            case ORG_SYNTAX:
                matcher = ORG_HEADER.matcher(editable);
                matcher.region(start, end);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.BLUE);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }


                matcher.region(start, end).usePattern(ORG_EMPH);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.MAGENTA);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(ORG_LINK);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(ORG_COMMENT);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.RED);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                break;

            case MD_SYNTAX:
                matcher = MD_HEADER.matcher(editable);
                matcher.region(start, end);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.BLUE);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(MD_LINK);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(MD_EMPH);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.MAGENTA);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(MD_CODE);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                break;

            case SH_SYNTAX:
                matcher = KEYWORDS.matcher(editable);
                matcher.region(start, end);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(NUMBER);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.YELLOW);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(CONSTANT);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.LTGRAY);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(SH_VAR);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.MAGENTA);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(OPERATOR);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(QUOTED);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.RED);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(SH_COMMENT);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.RED);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                break;

            case DEF_SYNTAX:
                matcher = KEYWORDS.matcher(editable);
                matcher.region(start, end);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.CYAN);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(TYPES);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.MAGENTA);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(CLASS);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.BLUE);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(NUMBER);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.YELLOW);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(CONSTANT);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.LTGRAY);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                matcher.region(start, end).usePattern(QUOTED);
                while (matcher.find()) {
                    ForegroundColorSpan span = new ForegroundColorSpan(Color.RED);

                    // Highlight it
                    editable.setSpan(span, matcher.start(), matcher.end(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                break;
        }
    }

    private void wordCountText_orBTcharge() {
        android.app.ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            String s1 = (String) actionBar.getSubtitle();
            if (s1 != null) {
                s1 = (s1.contains(",")) ? s1.substring(0, s1.indexOf(",")) : s1;
                s1 = s1 + String.format(Locale.getDefault(), ", %d", textEdit.length());
                actionBar.setSubtitle(s1);
            }
        }
    }

    // onActionModeStarted
    @Override
    public void onActionModeStarted(ActionMode mode) {
        super.onActionModeStarted(mode);

        // If there's a file
        if (file != null) {
            // Get the mime type
            String type = FileUtils.getMimeType(file);
            // If the type is not text/plain
            if (!TEXT_PLAIN.equals(type)) {
                // Get the start and end of the selection
                int start = textEdit.getSelectionStart();
                int end = textEdit.getSelectionEnd();
                // And the text
                CharSequence text = textEdit.getText();

                // Get a pattern and a matcher for delimiter
                // characters
                Matcher matcher = PATTERN_CHARS.matcher(text);

                // Find the first match after the end of the selection
                if (matcher.find(end)) {
                    // Update the selection end
                    end = matcher.start();

                    // Get the matched char
                    char c = text.charAt(end);

                    // Check for opening brackets
                    if (BRACKET_CHARS.indexOf(c) == -1) {
                        switch (c) {
                            // Check for close brackets and look for
                            // the open brackets
                            case ')':
                                c = '(';
                                break;
                            case ']':
                                c = '[';
                                break;
                            case '}':
                                c = '{';
                                break;
                            case '>':
                                c = '<';
                                break;
                        }

                        String string = text.toString();
                        // Do reverse search
                        start = string.lastIndexOf(c, start) + 1;

                        // Check for included newline
                        if (start > string.lastIndexOf('\n', end))
                            // Update selection
                            textEdit.setSelection(start, end);
                    }
                }
            }
        }
    }

    // loadText
    private void loadText(CharSequence text) {
        if (textEdit != null) {
            textEdit.setText(text);
            textEdit.requestFocus();
        }
        changed = false;
        // Check for saved position
        assert textEdit != null;
        for (Book book: recentBooks)
            if (book.mname.equals(path)) {
                textEdit.postDelayed(() -> scrollView.smoothScrollTo(0, book.getshift()), POSITION_DELAY);
                book.mdate = new Date().getTime();
                textEdit.setSelection(book.getpos());
                break;
            }

        // Sort in reverse order, remove old
        FileUtils.sortRecentByDateNewestToOldest(recentBooks);
        while (true) {
            if (recentBooks.size() > MAX_PATHS) recentBooks.remove(recentBooks.get(recentBooks.size()-1));
            else break;
        }

        // Check highlighting
        checkHighlight();

        // Dismiss keyboard
        textEdit.clearFocus();

        // Update menu
        invalidateOptionsMenu();
    }

    private void speak() {
        tts.stop();
        Log.d(LOG_TAG, "speak "+isTalking);
        if (!isTalking) return;

        String spkr;
        speaking_in_progress = true;
        if (textEdit.length() == 0 ) return;
        int strt = (textEdit.length()<MaxL && textEdit.getSelectionStart()==textEdit.length())? 0 :textEdit.getSelectionStart();
        int rend = textEdit.getSelectionEnd();
        if (frame_num++ > 0) {
            if (comma) {
                strt = textEdit.getText().toString().indexOf(",", strt);
            } else {
                int mem1 = textEdit.getText().toString().indexOf(".", strt);
                int mem2 = textEdit.getText().toString().indexOf("?", strt);
                strt = Math.min((mem1==-1)?rend:mem1, (mem2==-1)?rend:mem2);
                mem1 = textEdit.getText().toString().indexOf("!", strt);
                strt = Math.min(strt, (mem1==-1)?rend:mem1);
            }
            comma = false;
            if ((strt+1)<=textEdit.length()) strt++;
        }
        if (rend <= strt) {
            rend = Math.min(textEdit.length(), (strt + MaxL));
            rend = Math.max(textEdit.getText().toString().lastIndexOf(".", rend), textEdit.getText().toString().lastIndexOf("?", rend));
            rend = Math.max(rend, textEdit.getText().toString().lastIndexOf("!", rend));
            if (textEdit.length()>=(file_shift+MaxL) && rend <= strt) {
                rend = Math.min(textEdit.length(), (strt + MaxL));
                rend = textEdit.getText().toString().lastIndexOf(",", rend);
                comma = true;
            }
            if (rend==-1)   rend = textEdit.length();
            else if ((rend+1)<=textEdit.length()) rend++;
            if (textEdit.length()<MaxL)
                if (rend<strt) rend = textEdit.length();
                else if (rend==strt && rend<textEdit.length()) rend = textEdit.length();
                else if (rend<textEdit.length()) rend = textEdit.length();
        }

        spkr = textEdit.getText().toString().substring(strt, rend).replaceAll("[.]+", ",");
//        Log.d(LOG_TAG, spkr);
        file_shift = strt;
        if (textEdit.length()<=MaxL)   speaking_in_progress=false;
        else if (textEdit.length()<=(file_shift+MaxL)) speaking_in_progress=false;
        if (spkr.length() > 0) tts.speak(spkr, TextToSpeech.QUEUE_FLUSH, null, "ID");
        textEdit.requestFocus();
    }
    private void initMediaSession() {
        if (mediaSession != null) return;

        // Создаем сессию
        mediaSession = new android.media.session.MediaSession(this, "MyTTSReaderSession");
        //mediaSession.setFlags(android.media.session.MediaSession.FLAG_HANDLES_MEDIA_BUTTONS |
        //        android.media.session.MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);

        // Слушаем нажатия кнопок на BT-наушниках
        mediaSession.setCallback(new android.media.session.MediaSession.Callback() {
            @Override
            public void onPlay() {
//                Log.d(LOG_TAG, "utterance started");
                super.onPlay();
                if(isTalking) {
                    isTalking = false;
                    stopSpeaking();
                }
                else {
                    isTalking = true;
                    startSpeaking();
                }
            }

            @Override
            public void onPause() {
//                Log.d(LOG_TAG, "utterance onPause");
                super.onPause();
                if(isTalking) {
                    isTalking = false;
                    stopSpeaking();
                }
                else {
                    isTalking = true;
                    startSpeaking();
                }
            }
            @Override
            public void onSkipToNext() {
//                Log.d(LOG_TAG, "utterance onSkipToNext");
                super.onSkipToNext();
                if(isTalking) {
                    isTalking = false;
                    stopSpeaking();
                }
                else {
                    isTalking = true;
                    startSpeaking();
                }
            }
            @Override
            public void onSkipToPrevious() {
//                Log.d(LOG_TAG, "utterance onSkipToPrevious");
                super.onSkipToPrevious();
                if(isTalking) {
                    isTalking = false;
                    stopSpeaking();
                }
                else {
                    isTalking = true;
                    startSpeaking();
                }
            }
        });

        // Настраиваем доступные кнопкам действия (Воспроизведение и Пауза)
        updatePlaybackState(android.media.session.PlaybackState.STATE_PAUSED);
        mediaPlayer = android.media.MediaPlayer.create(this, R.raw.s);
        mediaPlayer.setLooping(true);
        mediaPlayer.start(); // Запуск тишины активирует BT-кнопки
        mediaSession.setActive(true);
        if (android.os.Build.VERSION.SDK_INT >= 26) requestAudioFocusOreo();
    }

    private void startSpeaking() {
        int result;

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            // Вызываем новый метод, написанный без устаревшего кода
            result = requestAudioFocusOreo();
        } else {
            // Вызываем старый метод, написанный специально для старых версий
            result = requestAudioFocusLegacy();
        }

        if (result == android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
//            mediaSession.setActive(true);
            updatePlaybackState(android.media.session.PlaybackState.STATE_PLAYING);

            speak();
        }
    }

    private void stopSpeaking() {
        if (tts != null && tts.isSpeaking()) {
            tts.stop();
        }
        updatePlaybackState(android.media.session.PlaybackState.STATE_PAUSED);

        // Освобождаем фокус без предупреждений
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            if (audioFocusRequest != null) {
                audioManager.abandonAudioFocusRequest(audioFocusRequest);
            }
        } else {
            abandonAudioFocusLegacy();
        }
    }

// --- Новые вспомогательные методы, которые разделяют логику по версиям API ---
    @android.annotation.TargetApi(android.os.Build.VERSION_CODES.O)
    private int requestAudioFocusOreo() {
        android.media.AudioAttributes playbackAttributes = new android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                .build();

        audioFocusRequest = new android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(playbackAttributes)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build();

        return audioManager.requestAudioFocus(audioFocusRequest);
    }

    private int requestAudioFocusLegacy() {
        // Этот метод будет вызываться только на старых устройствах
        return audioManager.requestAudioFocus(focusChangeListener,
                android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.AUDIOFOCUS_GAIN);
    }

    private void abandonAudioFocusLegacy() {
        audioManager.abandonAudioFocus(focusChangeListener);
    }

    // Метод обновляет состояние для системы (чтобы наушники знали, горит сейчас Плей или Пауза)
    private void updatePlaybackState(int state) {
        if (mediaSession == null) return;
        long actions = android.media.session.PlaybackState.ACTION_PLAY |
                android.media.session.PlaybackState.ACTION_PAUSE |
                android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT |
                android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS |
                android.media.session.PlaybackState.ACTION_STOP;
        android.media.session.PlaybackState playbackState = new android.media.session.PlaybackState.Builder()
                .setActions(actions)
                .setState(state, android.media.session.PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1.0f)
                .build();
        mediaSession.setPlaybackState(playbackState);
    }

    // Если вам звонят или другое приложение включает звук — ставим TTS на паузу
    private final android.media.AudioManager.OnAudioFocusChangeListener focusChangeListener = focusChange -> {
        if (focusChange == android.media.AudioManager.AUDIOFOCUS_LOSS ||
                focusChange == android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            stopSpeaking();
        }
    };

    @Override
    public void onInit(int initStatus) {
        //if successful, set locale
        if (initStatus == TextToSpeech.SUCCESS) {
            tts.setLanguage(Locale.getDefault());//***choose your own locale here***
            tts.setSpeechRate(speed / 100f);
            textEdit.setCursorVisible(true);
            // Инициализируем управление кнопками наушников
            audioManager = (android.media.AudioManager) getSystemService(Context.AUDIO_SERVICE);
            initMediaSession();
        }
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {

            @Override
            public void onStart(String utteranceId) {
//                Log.d(LOG_TAG, "utterance started");
            }

            @Override
            public void onDone(String utteranceId) {

                if (speaking_in_progress) {
                    try {
                        Thread.sleep(55);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                    speak();
//                    Log.d(LOG_TAG, "utterance done ");
                } else
                    isTalking = false;
            }

            @Override
            public void onError(String utteranceId) {
//                Log.d(LOG_TAG, "utterance error");
            }

            @Override
            public void onRangeStart(String utteranceId, final int start, final int end, int frame) {
                runOnUiThread(() -> {
//                    Spannable textWithHighlights = new SpannableString(textEdit.getText().toString().substring(0,10000));
//                    textWithHighlights.setSpan(new ForegroundColorSpan(Color.YELLOW),
//                            file_shift + start, file_shift + end,
//                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
//                    textEdit.setText(textWithHighlights);
                    textEdit.setSelection(file_shift + start);
                });
            }
        });
    }

    // QueryTextListener
    private class QueryTextListener implements SearchView.OnQueryTextListener {
        private final BackgroundColorSpan span = new BackgroundColorSpan(Color.YELLOW);
        private Editable editable;
        private Matcher matcher;
        private int index;
        private int height;

        // onQueryTextChange
        @Override
        public boolean onQueryTextChange(String newText) {
            // Use regex search and spannable for highlighting
            height = scrollView.getHeight();
            editable = textEdit.getEditableText();

            // Reset the index and clear highlighting
            if (newText.length() == 0) {
                index = 0;
                editable.removeSpan(span);
                return false;
            }

            // Check pattern
            try {
                Pattern pattern = Pattern.compile(newText, Pattern.MULTILINE | Pattern.CASE_INSENSITIVE);
                matcher = pattern.matcher(editable);
            } catch (Exception e) {
                return false;
            }

            // Find text
            if (matcher.find(index)) {
                // Get index
                index = matcher.start();

                // Check layout
                if (textEdit.getLayout() == null)
                    return false;

                // Get text position
                int line = textEdit.getLayout().getLineForOffset(index);
                int pos =  textEdit.getLayout().getLineBaseline(line);

                // Scroll to it
                scrollView.smoothScrollTo(0, pos - height / 2);

                // Highlight it
                editable.setSpan(span, matcher.start(), matcher.end(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else
                index = 0;

            return true;
        }

        // onQueryTextSubmit
        @Override
        public boolean onQueryTextSubmit(String query) {
            // Find next text
            if (matcher.find()) {
                // Get index
                index = matcher.start();

                // Get text position
                int line = textEdit.getLayout().getLineForOffset(index);
                int pos = textEdit.getLayout().getLineBaseline(line);

                // Scroll to it
                scrollView.smoothScrollTo(0, pos - height / 2);

                // Highlight it
                editable.setSpan(span, matcher.start(), matcher.end(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else {
                matcher.reset();
                index = 0;
            }

            return true;
        }
    }

    // ScaleListener
    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        // onScale
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            size *= detector.getScaleFactor();
            size = Math.max(TINY, Math.min(size, HUGE));
            textEdit.setTextSize(size);
            invalidateOptionsMenu();

            return true;
        }
    }

    // FindTask
    private static class FindTask extends AsyncTask<String, Void, List<File>> {
        private final WeakReference<Editor> editorWeakReference;
        private String search;

        // FindTask
        public FindTask(Editor editor) {
            editorWeakReference = new WeakReference<>(editor);
        }

        // doInBackground
        @Override
        protected List<File> doInBackground(String... params) {
            // Create a list of matches
            List<File> matchList = new ArrayList<>();
            final Editor editor = editorWeakReference.get();
            if (editor == null)
                return matchList;

            search = params[0];
            // Check pattern
            Pattern pattern;
            try {
                pattern = Pattern.compile(search, Pattern.MULTILINE);
            } catch (Exception e) {
                return matchList;
            }

            // Get entry list
            List<File> entries = new ArrayList<>();
            for (Book book: editor.recentBooks) {
                File entry = new File(book.getn());
                entries.add(entry);
            }

            // Check the entries
            for (File file : entries) {
                CharSequence content = editor.readFile(file);
                Matcher matcher = pattern.matcher(content);
                if (matcher.find())
                    matchList.add(file);
            }

            return matchList;
        }

        // onPostExecute
        @Override
        protected void onPostExecute(List<File> matchList) {
            final Editor editor = editorWeakReference.get();
            if (editor == null)
                return;

            // Build dialog
            AlertDialog.Builder builder = new AlertDialog.Builder(editor);
            builder.setTitle(R.string.findAll);

            // If found populate dialog
            if (!matchList.isEmpty()) {
                List<String> choiceList = new ArrayList<>();
                for (File file : matchList) {
                    // Remove path prefix
                    String path = file.getPath();
                    String name = path.replaceFirst(Environment
                                    .getExternalStorageDirectory()
                                    .getPath() + File.separator, "");

                    choiceList.add(name);
                }

                String[] choices = choiceList.toArray(new String[0]);
                builder.setItems(choices, (dialog, which) -> {
                    File file = matchList.get(which);
                    Uri uri = Uri.fromFile(file);
                    // Open the entry chosen
                    editor.readFile(uri);

                    // Put the search text back - why it
                    // disappears I have no idea or why I have to
                    // do it after a delay
                    editor.searchView.postDelayed(() ->
                            editor.searchView.setQuery(search, false), FIND_DELAY);
                });
            }

            builder.setNegativeButton(android.R.string.cancel, null);
            builder.show();
        }
    }

    // ReadTask
    private static class ReadTask extends AsyncTask<Uri, Void, CharSequence> {
        private final WeakReference<Editor> editorWeakReference;

        public ReadTask(Editor editor) {
            editorWeakReference = new WeakReference<>(editor);
        }

        // doInBackground
        @Override
        protected CharSequence doInBackground(Uri... uris) {
            StringBuilder stringBuilder = new StringBuilder();
            final Editor editor = editorWeakReference.get();
            if (editor == null)
                return stringBuilder;

            // Default UTF-8
            if (editor.match == null) {
                editor.match = editor.getString(R.string.detect);
                editor.runOnUiThread(() ->
                        Objects.requireNonNull(editor.getActionBar()).setSubtitle(editor.match));
            }

            try (BufferedInputStream in = new BufferedInputStream
                    (editor.getContentResolver().openInputStream(uris[0]))) {
                // Create reader
                BufferedReader reader;
                if (editor.match.equals(editor.getString(R.string.detect))) {
                    // Detect charset, using UTF-8 hint
                    CharsetMatch match = new CharsetDetector().setDeclaredEncoding("UTF-8")
                            .setText(in).detect();

                    if (match != null) {
                        editor.match = match.getName();
                        editor.runOnUiThread(() ->
                                Objects.requireNonNull(editor.getActionBar()).setSubtitle(editor.match));
                        reader = new BufferedReader(match.getReader());
                    } else
                        reader = new BufferedReader (new InputStreamReader(in));

                    if (match != null)
                        Log.d(LOG_TAG, "Charset " + editor.match);
                } else
                    reader = new BufferedReader (new InputStreamReader(in, editor.match));

                String line;
                while ((line = reader.readLine()) != null) {
                    stringBuilder.append(line);
                    stringBuilder.append(System.getProperty("line.separator"));
                }
            } catch (Exception e) {
                editor.runOnUiThread(() -> editor.alertDialog(R.string.appName, e.getMessage(), R.string.ok));
                e.printStackTrace();
            }

            return stringBuilder;
        }

        // onPostExecute
        @Override
        protected void onPostExecute(CharSequence result) {
            final Editor editor = editorWeakReference.get();
            if (editor == null)
                return;
            editor.loadText(result);
        }
    }

    private void shareFile(String out) {
        try {
            Intent intent = new Intent();
            intent.setAction(Intent.ACTION_SEND);
            intent.putExtra(Intent.EXTRA_TEXT, out);
            intent.setType("text/*");
            startActivity(Intent.createChooser(intent, getResources().getString(R.string.share_chooser)));
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
