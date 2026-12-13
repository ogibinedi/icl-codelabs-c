package com.icl.codelabs_c.presentation.theme;

public final class ThemePalette {
    public final String name;
    public final int statusBarBg;
    public final int topBarBg;
    public final int topBarBtnBg;
    public final int topBarBtnText;
    public final int runBtnBg;
    public final int runBtnText;
    public final int stopBtnBg;
    public final int stopBtnText;

    public final int editorBg;
    public final int editorText;
    public final int gutterBg;
    public final int gutterText;
    public final int gutterDivider;

    public final int activeLineBg;
    public final int activeGutterText;
    public final int bracketMatchBg;
    public final int bracketMatchBorder;
    public final int errorLineBg;
    public final int warningLineBg;
    public final int warningAccent;
    public final int searchMatchBg;
    public final int searchActiveMatchBg;
    public final int tabBarBg;
    public final int tabActiveBg;
    public final int tabActiveText;
    public final int tabInactiveBg;
    public final int tabInactiveText;
    public final int popupBg;
    public final int popupBorder;
    public final int popupSelectedBg;
    public final int popupSelectedText;

    public final int synKeyword;
    public final int synType;
    public final int synFunction;
    public final int synPreproc;
    public final int synString;
    public final int synNumber;
    public final int synComment;

    public final int symbolBarBg;
    public final int symbolBtnBg;
    public final int symbolBtnText;

    public final int termHeaderBg;
    public final int termHeaderText;
    public final int termBg;
    public final int termStdout;
    public final int termStderr;
    public final int termInputEcho;
    public final int termSystem;
    public final int termInputBg;
    public final int termInputText;
    public final int termInputHint;

    private ThemePalette(
            String name,
            int statusBarBg, int topBarBg, int topBarBtnBg, int topBarBtnText,
            int runBtnBg, int runBtnText, int stopBtnBg, int stopBtnText,
            int editorBg, int editorText, int gutterBg, int gutterText, int gutterDivider,
            int activeLineBg, int activeGutterText, int bracketMatchBg, int bracketMatchBorder,
            int errorLineBg, int warningLineBg, int warningAccent,
            int searchMatchBg, int searchActiveMatchBg,
            int tabBarBg, int tabActiveBg, int tabActiveText, int tabInactiveBg, int tabInactiveText,
            int popupBg, int popupBorder, int popupSelectedBg, int popupSelectedText,
            int synKeyword, int synType, int synFunction, int synPreproc, int synString, int synNumber, int synComment,
            int symbolBarBg, int symbolBtnBg, int symbolBtnText,
            int termHeaderBg, int termHeaderText, int termBg,
            int termStdout, int termStderr, int termInputEcho, int termSystem,
            int termInputBg, int termInputText, int termInputHint) {
        this.name = name;
        this.statusBarBg = statusBarBg;
        this.topBarBg = topBarBg;
        this.topBarBtnBg = topBarBtnBg;
        this.topBarBtnText = topBarBtnText;
        this.runBtnBg = runBtnBg;
        this.runBtnText = runBtnText;
        this.stopBtnBg = stopBtnBg;
        this.stopBtnText = stopBtnText;
        this.editorBg = editorBg;
        this.editorText = editorText;
        this.gutterBg = gutterBg;
        this.gutterText = gutterText;
        this.gutterDivider = gutterDivider;
        this.activeLineBg = activeLineBg;
        this.activeGutterText = activeGutterText;
        this.bracketMatchBg = bracketMatchBg;
        this.bracketMatchBorder = bracketMatchBorder;
        this.errorLineBg = errorLineBg;
        this.warningLineBg = warningLineBg;
        this.warningAccent = warningAccent;
        this.searchMatchBg = searchMatchBg;
        this.searchActiveMatchBg = searchActiveMatchBg;
        this.tabBarBg = tabBarBg;
        this.tabActiveBg = tabActiveBg;
        this.tabActiveText = tabActiveText;
        this.tabInactiveBg = tabInactiveBg;
        this.tabInactiveText = tabInactiveText;
        this.popupBg = popupBg;
        this.popupBorder = popupBorder;
        this.popupSelectedBg = popupSelectedBg;
        this.popupSelectedText = popupSelectedText;
        this.synKeyword = synKeyword;
        this.synType = synType;
        this.synFunction = synFunction;
        this.synPreproc = synPreproc;
        this.synString = synString;
        this.synNumber = synNumber;
        this.synComment = synComment;
        this.symbolBarBg = symbolBarBg;
        this.symbolBtnBg = symbolBtnBg;
        this.symbolBtnText = symbolBtnText;
        this.termHeaderBg = termHeaderBg;
        this.termHeaderText = termHeaderText;
        this.termBg = termBg;
        this.termStdout = termStdout;
        this.termStderr = termStderr;
        this.termInputEcho = termInputEcho;
        this.termSystem = termSystem;
        this.termInputBg = termInputBg;
        this.termInputText = termInputText;
        this.termInputHint = termInputHint;
    }

    public static ThemePalette byName(String name) {
        for (ThemePalette palette : ALL) {
            if (palette.name.equals(name)) {
                return palette;
            }
        }
        return CLASSIC_BLUE;
    }

    public static ThemePalette[] values() {
        return ALL.clone();
    }

    public ThemePalette next() {
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i] == this) {
                return ALL[(i + 1) % ALL.length];
            }
        }
        return DARK;
    }

    public static final ThemePalette CLASSIC_BLUE = new ThemePalette(
            "Classic Blue",
            0xFF000080, 0xFFC0C0C0, 0xFFDFDFDF, 0xFF000000,
            0xFF008800, 0xFFFFFFFF, 0xFFBB0000, 0xFFFFFFFF,
            0xFF0000AA, 0xFFFFFF55, 0xFF000088, 0xFF55FFFF, 0xFF55FFFF,
            0xFF0000CC, 0xFFFFFF55, 0xFF006677, 0xFF55FFFF,
            0x66CC0000, 0x55AA8800, 0xFFFFDD55,
            0x66AAAA00, 0xBBFF8800,
            0xFF000077, 0xFF0000AA, 0xFFFFFF55, 0xFF000060, 0xFF88CCCC,
            0xFF000060, 0xFF55FFFF, 0xFF006677, 0xFFFFFFFF,
            0xFFFFFFFF, 0xFF55FFFF, 0xFFFFCC55, 0xFF55FF55, 0xFF55FFAA, 0xFFFF55FF, 0xFFAAAAAA,
            0xFF00AAAA, 0xFF008080, 0xFFFFFFFF,
            0xFFC0C0C0, 0xFF000000, 0xFF000000,
            0xFFE8E8E8, 0xFFFF5555, 0xFFFFFF55, 0xFF55FFFF,
            0xFF141414, 0xFF55FF55, 0xFF777777
    );

    public static final ThemePalette DARK = new ThemePalette(
            "Dark",
            0xFF0D1117, 0xFF161B22, 0xFF21262D, 0xFFE6EDF3,
            0xFF238636, 0xFFFFFFFF, 0xFFDA3633, 0xFFFFFFFF,
            0xFF0D1117, 0xFFE6EDF3, 0xFF0A0E14, 0xFF6E7681, 0xFF30363D,
            0xFF161B22, 0xFFE6EDF3, 0xFF264F78, 0xFF58A6FF,
            0x44F85149, 0x44D29922, 0xFFD29922,
            0x559E6A03, 0x99F0883E,
            0xFF0D1117, 0xFF1F2937, 0xFFE6EDF3, 0xFF161B22, 0xFF8B949E,
            0xFF161B22, 0xFF30363D, 0xFF264F78, 0xFFFFFFFF,
            0xFFFF7B72, 0xFF79C0FF, 0xFFD2A8FF, 0xFFFFA657, 0xFFA5D6FF, 0xFF79C0FF, 0xFF8B949E,
            0xFF161B22, 0xFF21262D, 0xFFE6EDF3,
            0xFF161B22, 0xFFC9D1D9, 0xFF080B0F,
            0xFFE6EDF3, 0xFFFF7B72, 0xFF7EE787, 0xFF79C0FF,
            0xFF121820, 0xFFE6EDF3, 0xFF6E7681
    );

    public static final ThemePalette DRACULA = new ThemePalette(
            "Dracula",
            0xFF191A21, 0xFF21222C, 0xFF343746, 0xFFF8F8F2,
            0xFF50FA7B, 0xFF191A21, 0xFFFF5555, 0xFFFFFFFF,
            0xFF282A36, 0xFFF8F8F2, 0xFF21222C, 0xFF6272A4, 0xFF44475A,
            0xFF44475A, 0xFFF8F8F2, 0xFF44475A, 0xFF8BE9FD,
            0x44FF5555, 0x44FFB86C, 0xFFFFB86C,
            0x55F1FA8C, 0x99FF79C6,
            0xFF21222C, 0xFF44475A, 0xFFF8F8F2, 0xFF282A36, 0xFF6272A4,
            0xFF21222C, 0xFF6272A4, 0xFF44475A, 0xFFF8F8F2,
            0xFFFF79C6, 0xFF8BE9FD, 0xFF50FA7B, 0xFFFFB86C, 0xFFF1FA8C, 0xFFBD93F9, 0xFF6272A4,
            0xFF21222C, 0xFF343746, 0xFFF8F8F2,
            0xFF21222C, 0xFFF8F8F2, 0xFF191A21,
            0xFFF8F8F2, 0xFFFF5555, 0xFF50FA7B, 0xFF8BE9FD,
            0xFF21222C, 0xFFF8F8F2, 0xFF6272A4
    );

    public static final ThemePalette NORD = new ThemePalette(
            "Nord",
            0xFF242933, 0xFF2E3440, 0xFF3B4252, 0xFFECEFF4,
            0xFFA3BE8C, 0xFF2E3440, 0xFFBF616A, 0xFFECEFF4,
            0xFF2E3440, 0xFFD8DEE9, 0xFF292E39, 0xFF616E88, 0xFF434C5E,
            0xFF3B4252, 0xFFECEFF4, 0xFF434C5E, 0xFF88C0D0,
            0x44BF616A, 0x44EBCB8B, 0xFFEBCB8B,
            0x55EBCB8B, 0x9988C0D0,
            0xFF2E3440, 0xFF434C5E, 0xFFECEFF4, 0xFF2E3440, 0xFF616E88,
            0xFF3B4252, 0xFF4C566A, 0xFF434C5E, 0xFFECEFF4,
            0xFF81A1C1, 0xFF8FBCBB, 0xFF88C0D0, 0xFFD08770, 0xFFA3BE8C, 0xFFB48EAD, 0xFF616E88,
            0xFF2E3440, 0xFF3B4252, 0xFFD8DEE9,
            0xFF2E3440, 0xFFD8DEE9, 0xFF272C36,
            0xFFD8DEE9, 0xFFBF616A, 0xFFA3BE8C, 0xFF88C0D0,
            0xFF3B4252, 0xFFECEFF4, 0xFF616E88
    );

    public static final ThemePalette GRUVBOX = new ThemePalette(
            "Gruvbox Dark",
            0xFF1D2021, 0xFF3C3836, 0xFF504945, 0xFFEBDBB2,
            0xFFB8BB26, 0xFF282828, 0xFFFB4934, 0xFFFBF1C7,
            0xFF282828, 0xFFEBDBB2, 0xFF1D2021, 0xFF928374, 0xFF504945,
            0xFF3C3836, 0xFFFABD2F, 0xFF504945, 0xFF83A598,
            0x44FB4934, 0x44FABD2F, 0xFFFABD2F,
            0x55FABD2F, 0x99FE8019,
            0xFF1D2021, 0xFF504945, 0xFFEBDBB2, 0xFF282828, 0xFF928374,
            0xFF3C3836, 0xFF665C54, 0xFF504945, 0xFFEBDBB2,
            0xFFFB4934, 0xFFFABD2F, 0xFFB8BB26, 0xFFFE8019, 0xFFB8BB26, 0xFFD3869B, 0xFF928374,
            0xFF1D2021, 0xFF3C3836, 0xFFEBDBB2,
            0xFF1D2021, 0xFFEBDBB2, 0xFF1D2021,
            0xFFEBDBB2, 0xFFFB4934, 0xFFB8BB26, 0xFF83A598,
            0xFF3C3836, 0xFFEBDBB2, 0xFF928374
    );

    private static final ThemePalette[] ALL = {
            CLASSIC_BLUE, DARK, DRACULA, NORD, GRUVBOX
    };
}
