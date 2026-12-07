package com.glowingcat;

import javax.swing.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.datatransfer.*;
import java.awt.dnd.*;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.regex.*;
import org.fife.ui.rsyntaxtextarea.*;
import org.fife.ui.rtextarea.*;
import com.glowingcat.aichat.AIChatPanel;
import com.glowingcat.aichat.AIChatPreferences;
import com.glowingcat.aichat.AIChatPreferencesDialog;

public class CodegenApp {
    /**
     * Finds a versioned jar (e.g. Codegen-1.2.1.jar) in the given directory.
     * Returns the highest version if several are present, or null if none exist.
     */
    static java.io.File findVersionedJar(java.io.File dir, String prefix) {
        java.io.File[] jars = dir.listFiles((d, n) -> n.startsWith(prefix + "-") && n.endsWith(".jar"));
        if (jars == null || jars.length == 0) return null;
        java.io.File best = jars[0];
        for (java.io.File f : jars) {
            if (compareVersions(jarVersion(f.getName(), prefix), jarVersion(best.getName(), prefix)) > 0) best = f;
        }
        return best;
    }

    private static String jarVersion(String name, String prefix) {
        return name.substring(prefix.length() + 1, name.length() - 4);
    }

    private static int compareVersions(String a, String b) {
        String[] pa = a.split("[.\\-]");
        String[] pb = b.split("[.\\-]");
        for (int i = 0; i < Math.max(pa.length, pb.length); i++) {
            String sa = i < pa.length ? pa[i] : "0";
            String sb = i < pb.length ? pb[i] : "0";
            int c;
            if (sa.matches("\\d+") && sb.matches("\\d+")) c = Long.compare(Long.parseLong(sa), Long.parseLong(sb));
            else c = sa.compareTo(sb);
            if (c != 0) return c;
        }
        return 0;
    }

    private static final boolean IS_MAC = System.getProperty("os.name").toLowerCase().contains("mac");
    private static final boolean IS_WINDOWS = System.getProperty("os.name").toLowerCase().contains("win");
    private static boolean splashShown = false;
    // Track app instances for file-open routing
    private static final java.util.List<CodegenApp> instances = new java.util.ArrayList<>();
    // File to open on startup (from command-line args or macOS OpenFilesHandler before GUI is ready)
    private static volatile Path pendingFile = null;

    // Path to the Codegen lib directory
    private static final String CODEGEN_CLASSPATH = System.getProperty("codegen.classpath",
        resolveLibPath());

    private static String resolveLibPath() {
        // Try to find lib/ relative to the jar/class location
        try {
            java.net.URL url = CodegenApp.class.getProtectionDomain().getCodeSource().getLocation();
            if (url != null) {
                java.io.File codeLoc = new java.io.File(url.toURI());
                java.io.File baseDir;
                if (codeLoc.isDirectory()) {
                    // Running from target/classes — go up to project root
                    baseDir = codeLoc.getParentFile().getParentFile();
                } else {
                    // Running from a jar — lib/ is next to the jar
                    baseDir = codeLoc.getParentFile();
                }
                java.io.File libDir = new java.io.File(baseDir, "lib");
                if (libDir.isDirectory()) return libDir.getAbsolutePath() + "/*";
                // jpackage layout: all jars are siblings in the same directory (app/)
                if (findVersionedJar(baseDir, "Codegen") != null) return baseDir.getAbsolutePath() + "/*";
            }
        } catch (Exception ignored) {}
        // Try app.home system property (set by jpackage launchers)
        String appHome = System.getProperty("app.home");
        if (appHome != null) {
            java.io.File appDir = new java.io.File(appHome, "app");
            if (appDir.isDirectory()) return appDir.getAbsolutePath() + "/*";
        }
        // Fallback: try current working directory
        java.io.File cwdLib = new java.io.File("lib");
        if (cwdLib.isDirectory()) return cwdLib.getAbsolutePath() + "/*";
        return "lib/*";
    }

    private JFrame frame;
    private RSyntaxTextArea codeEditor;
    private EditorPanel editorPanel;
    private TerminalPanel console;
    private JTextField argsField;
    private Path currentFile;
    private AppSettings settings;
    private boolean undoInProgress = false;
    private final java.util.Deque<String> undoStack = new java.util.ArrayDeque<>();
    private final java.util.Deque<String> redoStack = new java.util.ArrayDeque<>();
    private static final int MAX_UNDO = 200;
    private String lastSavedText = "";
    private boolean modified = false;
    private JMenuItem saveItem;
    private JMenuItem undoItem, redoItem;
    private FindReplaceDialog findReplaceDialog;
    private File lastDirectory;
    private JSplitPane mainSplit;
    private JMenuBar menuBar;
    private JToolBar consoleToolBar;
    private volatile Thread runThread;
    private volatile Process currentProcess;
    private JMenuItem stopItem;
    private AIChatPanel aiChatPanel;
    private AIChatPreferences aiPreferences;
    private JSplitPane aiSplit;
    private PreviewPanel previewPanel;
    private JSplitPane editorPreviewSplit;

    public static void main(String[] args) {
        if (!IS_WINDOWS && !IS_MAC) {
            checkXWayland();
            // Set WM_CLASS so Linux taskbar matches the .desktop file when pinned.
            // jpackage sets StartupWMClass=codegenide-CodegenApp in the .desktop file.
            // We must set the toolkit's app class name to match.
            try {
                var xToolkit = Toolkit.getDefaultToolkit();
                var awtAppClassNameField = xToolkit.getClass().getDeclaredField("awtAppClassName");
                awtAppClassNameField.setAccessible(true);
                awtAppClassNameField.set(xToolkit, "codegenide-CodegenApp");
            } catch (Exception ignored) {}
        }
        if (IS_MAC) {
            System.setProperty("apple.laf.useScreenMenuBar", "true");
            System.setProperty("apple.awt.application.name", "CodegenIDE");
            // Register macOS file-open handler for double-click on .src files
            Desktop.getDesktop().setOpenFileHandler(e -> {
                java.util.List<File> files = e.getFiles();
                if (files != null && !files.isEmpty()) {
                    Path path = files.get(0).toPath();
                    if (path.toString().endsWith(".src")) {
                        SwingUtilities.invokeLater(() -> openFileInInstance(path));
                    }
                }
            });
        }
        // Handle command-line file argument (used on Linux/Windows file association)
        if (args.length > 0) {
            Path path = Path.of(args[0]);
            if (path.toString().endsWith(".src") && Files.exists(path)) {
                pendingFile = path;
            }
        }
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new CodegenApp().createAndShowGUI());
    }

    void createAndShowGUI() {
        settings = AppSettings.load();
        frame = new JFrame("CodegenIDE");

        // Set window icon (critical for Linux taskbar/pinning)
        var iconUrl = CodegenApp.class.getClassLoader().getResource("app_icon_256.png");
        if (iconUrl != null) {
            frame.setIconImage(new ImageIcon(iconUrl).getImage());
        }

        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (promptSaveIfNeeded()) {
                    saveWindowState();
                    frame.dispose();
                    exitIfLastWindow();
                }
            }
        });

        frame.setJMenuBar(createMenuBar());
        frame.add(createMainPanel(), BorderLayout.CENTER);

        applySettings();

        // Restore window size
        frame.setSize(settings.windowWidth, settings.windowHeight);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        // Restore divider positions after frame is visible and laid out
        // Use nested invokeLater to ensure all layout passes have completed
        SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> {
            if (settings.mainDivider > 0) mainSplit.setDividerLocation(settings.mainDivider);
            editorPreviewSplit.setDividerLocation(settings.editorPreviewDivider);
            if (settings.aiVisible && settings.aiDivider > 0) aiSplit.setDividerLocation(settings.aiDivider);
            // Show splash screen on startup if not licensed
            if (!splashShown && !LicenseDialog.isLicensed(settings)) {
                splashShown = true;
                SplashScreen.show();
            }
        }));

        // Register this instance for file-open routing
        instances.add(this);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                instances.remove(CodegenApp.this);
            }
        });

        // Set up drag-and-drop of .src files onto the editor
        setupEditorDragAndDrop();

        // Load pending file from command-line argument (first window only)
        if (pendingFile != null) {
            Path fileToOpen = pendingFile;
            pendingFile = null;
            loadFile(fileToOpen);
        }
    }

    private void applySettings() {
        Font font = new Font(settings.fontName, Font.PLAIN, settings.fontSize);
        editorPanel.setEditorFont(font);
        console.setFont(settings.fontName, settings.fontSize);
        console.setColors(settings.consoleFg, settings.consoleBg);
        if (consoleToolBar != null) {
            for (Component c : consoleToolBar.getComponents()) c.setFont(font);
        }
        SyntaxScheme scheme = codeEditor.getSyntaxScheme();
        scheme.getStyle(Token.IDENTIFIER).foreground = settings.colors[0];
        scheme.getStyle(Token.RESERVED_WORD).foreground = settings.colors[1];
        scheme.getStyle(Token.RESERVED_WORD).font = font.deriveFont(Font.BOLD);
        scheme.getStyle(Token.FUNCTION).foreground = settings.colors[2];
        scheme.getStyle(Token.FUNCTION).font = font.deriveFont(Font.BOLD);
        scheme.getStyle(Token.COMMENT_EOL).foreground = settings.colors[3];
        scheme.getStyle(Token.COMMENT_MULTILINE).foreground = settings.colors[3];
        scheme.getStyle(Token.COMMENT_DOCUMENTATION).foreground = settings.colors[3];
        scheme.getStyle(Token.LITERAL_STRING_DOUBLE_QUOTE).foreground = settings.colors[4];
        scheme.getStyle(Token.LITERAL_CHAR).foreground = settings.colors[4];
        scheme.getStyle(Token.LITERAL_NUMBER_DECIMAL_INT).foreground = settings.colors[5];
        scheme.getStyle(Token.LITERAL_NUMBER_HEXADECIMAL).foreground = settings.colors[5];
        scheme.getStyle(Token.RESERVED_WORD_2).foreground = settings.colors[6];
        scheme.getStyle(Token.VARIABLE).foreground = settings.colors[7];
        scheme.getStyle(Token.VARIABLE).font = font.deriveFont(Font.BOLD);
        scheme.getStyle(Token.DATA_TYPE).foreground = settings.colors[8];
        scheme.getStyle(Token.OPERATOR).foreground = settings.colors[9];
        scheme.getStyle(Token.LITERAL_NUMBER_FLOAT).foreground = settings.colors[5];
        scheme.getStyle(Token.LITERAL_BACKQUOTE).foreground = settings.colors[4];
        scheme.getStyle(Token.REGEX).foreground = settings.colors[4];
        scheme.getStyle(Token.PREPROCESSOR).foreground = settings.colors[2];
        scheme.getStyle(Token.SEPARATOR).foreground = settings.colors[9];
        scheme.getStyle(Token.COMMENT_KEYWORD).foreground = settings.colors[3];
        scheme.getStyle(Token.COMMENT_MARKUP).foreground = settings.colors[3];
        Color errorColor = new Color(0xB8, 0x9B, 0x00); // slightly dark yellow
        scheme.getStyle(Token.ERROR_IDENTIFIER).foreground = errorColor;
        scheme.getStyle(Token.ERROR_NUMBER_FORMAT).foreground = errorColor;
        scheme.getStyle(Token.ERROR_STRING_DOUBLE).foreground = errorColor;
        scheme.getStyle(Token.ERROR_CHAR).foreground = errorColor;
        codeEditor.setSyntaxScheme(scheme);
        codeEditor.setForeground(settings.colors[0]);
        codeEditor.revalidate();
        codeEditor.repaint();
        if (aiChatPanel != null) aiChatPanel.updateFont();
        if (previewPanel != null) {
            previewPanel.setEditorFont(font);
            previewPanel.setSyntaxScheme(scheme, settings.colors[0]);
        }
    }

    private JMenuBar createMenuBar() {
        menuBar = new JMenuBar();

        Runnable aboutAction = () -> AboutDialog.show(frame, settings);
        Runnable settingsAction = () -> {
            SettingsDialog.show(frame, codeEditor, console, settings);
            applySettings();
        };
        Runnable aiSettingsAction = () -> {
            AIChatPreferencesDialog dlg = new AIChatPreferencesDialog(frame, aiPreferences);
            dlg.setVisible(true);
            if (dlg.isConfirmed()) {
                dlg.applyTo(aiPreferences);
                aiPreferences.save();
                if (aiChatPanel != null) aiChatPanel.updateFont();
            }
        };
        Runnable quitAction = () -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JFrame && w.isVisible()) {
                    w.dispatchEvent(new WindowEvent(w, WindowEvent.WINDOW_CLOSING));
                    if (w.isVisible()) return;
                }
            }
            System.exit(0);
        };

        if (IS_MAC) {
            Desktop desktop = Desktop.getDesktop();
            desktop.setAboutHandler(e -> aboutAction.run());
            desktop.setPreferencesHandler(e -> settingsAction.run());
            desktop.setQuitHandler((e, response) -> {
                quitAction.run();
                response.cancelQuit();
            });
        } else {
            JMenu appMenu = new JMenu("CodegenIDE");
            JMenuItem aboutItem = new JMenuItem("About CodegenIDE");
            aboutItem.addActionListener(e -> aboutAction.run());
            appMenu.add(aboutItem);
            appMenu.addSeparator();
            JMenuItem settingsItem = new JMenuItem("Settings");
            settingsItem.addActionListener(e -> settingsAction.run());
            appMenu.add(settingsItem);
            appMenu.addSeparator();
            JMenuItem licenseItem = new JMenuItem("License Key...");
            licenseItem.addActionListener(e -> LicenseDialog.show(frame, settings));
            appMenu.add(licenseItem);
            appMenu.addSeparator();
            JMenuItem quitItem = new JMenuItem("Quit CodegenIDE");
            quitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
            quitItem.addActionListener(e -> quitAction.run());
            appMenu.add(quitItem);
            menuBar.add(appMenu);
        }

        // File menu
        JMenu fileMenu = new JMenu("File");
        JMenuItem newItem = new JMenuItem("New");
        newItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        newItem.addActionListener(e -> SwingUtilities.invokeLater(() -> { saveWindowState(); new CodegenApp().createAndShowGUI(); }));
        JMenuItem openItem = new JMenuItem("Open");
        openItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        openItem.addActionListener(e -> openFile());
        JMenuItem closeItem = new JMenuItem("Close");
        closeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_W, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        closeItem.addActionListener(e -> { if (promptSaveIfNeeded()) { saveWindowState(); frame.dispose(); exitIfLastWindow(); } });
        saveItem = new JMenuItem("Save");
        saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        saveItem.setEnabled(false);
        saveItem.addActionListener(e -> saveFile());
        JMenuItem saveAsItem = new JMenuItem("Save As...");
        saveAsItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | KeyEvent.SHIFT_DOWN_MASK));
        saveAsItem.addActionListener(e -> saveFileAs());
        fileMenu.add(newItem);
        fileMenu.add(openItem);
        fileMenu.add(closeItem);
        fileMenu.addSeparator();
        fileMenu.add(saveItem);
        fileMenu.add(saveAsItem);

        // Edit menu
        JMenu editMenu = new JMenu("Edit");
        undoItem = new JMenuItem("Undo");
        undoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Z, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        undoItem.addActionListener(e -> performUndo());
        undoItem.setEnabled(false);
        redoItem = new JMenuItem("Redo");
        redoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Z, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | KeyEvent.SHIFT_DOWN_MASK));
        redoItem.addActionListener(e -> performRedo());
        JMenuItem cutItem = new JMenuItem("Cut");
        cutItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        cutItem.addActionListener(e -> codeEditor.cut());
        JMenuItem copyItem = new JMenuItem("Copy");
        copyItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        copyItem.addActionListener(e -> {
            Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            if (owner instanceof javax.swing.text.JTextComponent tc && !(aiChatPanel != null && aiChatPanel.isChatFocusOwner())) {
                tc.copy(); // editor, preview or args field: whichever has focus
            } else if (aiChatPanel != null && aiChatPanel.isChatFocusOwner()) {
                aiChatPanel.copySelection();
            } else if (owner == null || owner != console) {
                if (codeEditor.getSelectedText() != null) codeEditor.copy();
            } else {
                String sel = console.getSelectedText();
                if (sel != null && !sel.isEmpty()) {
                    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(sel), null);
                }
            }
        });
        JMenuItem pasteItem = new JMenuItem("Paste");
        pasteItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        pasteItem.addActionListener(e -> codeEditor.paste());
        editMenu.add(undoItem);
        editMenu.add(redoItem);
        editMenu.addSeparator();
        editMenu.add(cutItem);
        editMenu.add(copyItem);
        editMenu.add(pasteItem);
        editMenu.addSeparator();
        JMenuItem findItem = new JMenuItem("Find...");
        findItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        findItem.addActionListener(e -> {
            if (findReplaceDialog == null) findReplaceDialog = new FindReplaceDialog(frame, codeEditor);
            findReplaceDialog.show();
        });
        editMenu.add(findItem);
        editMenu.addSeparator();
        JMenuItem shiftLeftItem = new JMenuItem("Shift Selection Left");
        shiftLeftItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_OPEN_BRACKET, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        shiftLeftItem.addActionListener(e -> shiftIndent(false));
        editMenu.add(shiftLeftItem);
        JMenuItem shiftRightItem = new JMenuItem("Shift Selection Right");
        shiftRightItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_CLOSE_BRACKET, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        shiftRightItem.addActionListener(e -> shiftIndent(true));
        editMenu.add(shiftRightItem);

        // Generate menu
        JMenu generateMenu = new JMenu("Generate");
        JMenuItem genCpp = new JMenuItem("C++");
        genCpp.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK));
        genCpp.addActionListener(e -> generateLanguage("cpp"));
        JMenuItem genJava = new JMenuItem("Java");
        genJava.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_J,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK));
        genJava.addActionListener(e -> generateLanguage("java"));
        JMenuItem genJs = new JMenuItem("Javascript");
        genJs.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK));
        genJs.addActionListener(e -> generateLanguage("js"));
        JMenuItem genPerl = new JMenuItem("Perl");
        genPerl.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK));
        genPerl.addActionListener(e -> generateLanguage("pl"));
        JMenuItem genPython = new JMenuItem("Python");
        genPython.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK));
        genPython.addActionListener(e -> generateLanguage("py"));
        JMenuItem genSwift = new JMenuItem("Swift");
        genSwift.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK));
        genSwift.addActionListener(e -> generateLanguage("swift"));
        JMenuItem genRust = new JMenuItem("Rust");
        genRust.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK));
        genRust.addActionListener(e -> generateLanguage("rs"));
        generateMenu.add(genCpp);
        generateMenu.add(genJava);
        generateMenu.add(genJs);
        generateMenu.add(genPerl);
        generateMenu.add(genPython);
        generateMenu.add(genRust);
        generateMenu.add(genSwift);
        generateMenu.addSeparator();
        JMenuItem genAll = new JMenuItem("Generate All");
        genAll.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_A,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK));
        genAll.addActionListener(e -> generateAll());
        generateMenu.add(genAll);

        // Run menu
        JMenu runMenu = new JMenu("Run");
        JMenuItem runCpp = new JMenuItem("C++");
        runCpp.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK));
        runCpp.addActionListener(e -> runLanguage("cpp"));
        JMenuItem runJava = new JMenuItem("Java");
        runJava.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_J,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK));
        runJava.addActionListener(e -> runLanguage("java"));
        JMenuItem runJs = new JMenuItem("Javascript");
        runJs.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK));
        runJs.addActionListener(e -> runLanguage("js"));
        JMenuItem runPerl = new JMenuItem("Perl");
        runPerl.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK));
        runPerl.addActionListener(e -> runLanguage("pl"));
        JMenuItem runPython = new JMenuItem("Python");
        runPython.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK));
        runPython.addActionListener(e -> runLanguage("py"));
        JMenuItem runSwift = new JMenuItem("Swift");
        runSwift.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK));
        runSwift.addActionListener(e -> runLanguage("swift"));
        JMenuItem runRust = new JMenuItem("Rust");
        runRust.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R,
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK));
        runRust.addActionListener(e -> runLanguage("rs"));
        runMenu.add(runCpp);
        runMenu.add(runJava);
        runMenu.add(runJs);
        runMenu.add(runPerl);
        runMenu.add(runPython);
        runMenu.add(runRust);
        runMenu.add(runSwift);
        runMenu.addSeparator();
        stopItem = new JMenuItem("Stop");
        stopItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_PERIOD, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        stopItem.setEnabled(false);
        stopItem.addActionListener(e -> stopRunning());
        runMenu.add(stopItem);

        // Help menu
        JMenu helpMenu = new JMenu("Help");
        JMenuItem ideHelpItem = new JMenuItem("CodegenIDE Help");
        ideHelpItem.addActionListener(e -> {
            try { Desktop.getDesktop().browse(new java.net.URI("http://pureprogrammer.org/CodegenIDE/docs")); }
            catch (Exception ex) { ex.printStackTrace(); }
        });
        helpMenu.add(ideHelpItem);
        JMenuItem langSpecItem = new JMenuItem("Codegen Language Reference");
        langSpecItem.addActionListener(e -> {
            try { Desktop.getDesktop().browse(new java.net.URI("http://pureprogrammer.org/Codegen/docs")); }
            catch (Exception ex) { ex.printStackTrace(); }
        });
        helpMenu.add(langSpecItem);
        helpMenu.addSeparator();
        helpMenu.add(browseItem("Contact Support...", "https://form.jotform.com/261267663007053"));
        helpMenu.add(browseItem("Submit a Bug Report...", "https://github.com/richlesh/CodegenIDE/issues"));
        helpMenu.add(browseItem("Submit Feature Request...", "https://github.com/richlesh/CodegenIDE/issues"));
        helpMenu.addSeparator();
        helpMenu.add(browseItem("Purchase License Key...", "https://glowingcatsoftware.onfastspring.com/"));
        JMenuItem licenseKeyItem = new JMenuItem("License Key...");
        licenseKeyItem.addActionListener(e -> LicenseDialog.show(frame, settings));
        helpMenu.add(licenseKeyItem);
        JMenuItem checkUpdatesItem = new JMenuItem("Check for Updates...");
        checkUpdatesItem.addActionListener(e -> checkForUpdates());
        helpMenu.add(checkUpdatesItem);
        helpMenu.addSeparator();
        JMenuItem aiSettingsItem = new JMenuItem("AI Settings...");
        aiSettingsItem.addActionListener(e -> aiSettingsAction.run());
        helpMenu.add(aiSettingsItem);
        JCheckBoxMenuItem aiToggleItem = new JCheckBoxMenuItem("AI Assistant");
        aiToggleItem.setSelected(settings.aiVisible);
        aiToggleItem.addActionListener(e -> toggleAIPanel(aiToggleItem.isSelected()));
        helpMenu.add(aiToggleItem);

        // Window menu
        JMenu windowMenu = new JMenu("Window");
        windowMenu.addMenuListener(new javax.swing.event.MenuListener() {
            @Override public void menuSelected(javax.swing.event.MenuEvent e) {
                windowMenu.removeAll();

                // Minimize
                JMenuItem minimizeItem = new JMenuItem("Minimize");
                minimizeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M,
                    Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
                minimizeItem.addActionListener(ev -> frame.setState(java.awt.Frame.ICONIFIED));
                windowMenu.add(minimizeItem);

                // Zoom
                JMenuItem zoomItem = new JMenuItem("Zoom");
                zoomItem.addActionListener(ev -> {
                    if ((frame.getExtendedState() & java.awt.Frame.MAXIMIZED_BOTH) != 0) {
                        frame.setExtendedState(java.awt.Frame.NORMAL);
                    } else {
                        frame.setExtendedState(java.awt.Frame.MAXIMIZED_BOTH);
                    }
                });
                windowMenu.add(zoomItem);

                // Previous
                JMenuItem prevItem = new JMenuItem("Previous");
                prevItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA,
                    Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK));
                prevItem.addActionListener(ev -> cycleWindow(-1));
                windowMenu.add(prevItem);

                // Next
                JMenuItem nextItem = new JMenuItem("Next");
                nextItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_PERIOD,
                    Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK));
                nextItem.addActionListener(ev -> cycleWindow(1));
                windowMenu.add(nextItem);

                windowMenu.addSeparator();

                // Cascade All
                JMenuItem cascadeItem = new JMenuItem("Cascade All");
                cascadeItem.addActionListener(ev -> cascadeAllWindows());
                windowMenu.add(cascadeItem);

                // Tile All
                JMenuItem tileItem = new JMenuItem("Tile All");
                tileItem.addActionListener(ev -> tileAllWindows());
                windowMenu.add(tileItem);

                windowMenu.addSeparator();

                // Window list
                java.util.List<JFrame> frames = new java.util.ArrayList<>();
                for (Window w : Window.getWindows()) {
                    if (w instanceof JFrame jf && w.isDisplayable() && w.isVisible()) {
                        frames.add(jf);
                    }
                }
                frames.sort((a, b) -> getWindowLabel(a).compareToIgnoreCase(getWindowLabel(b)));
                for (JFrame jf : frames) {
                    String label = getWindowLabel(jf);
                    JCheckBoxMenuItem item = new JCheckBoxMenuItem(label);
                    if (jf == frame) {
                        item.setSelected(true);
                        item.setFont(item.getFont().deriveFont(Font.BOLD));
                    }
                    item.addActionListener(ev -> {
                        jf.setState(java.awt.Frame.NORMAL);
                        jf.toFront();
                        jf.requestFocus();
                    });
                    windowMenu.add(item);
                }
            }
            @Override public void menuDeselected(javax.swing.event.MenuEvent e) {}
            @Override public void menuCanceled(javax.swing.event.MenuEvent e) {}
        });

        menuBar.add(fileMenu);
        menuBar.add(editMenu);
        menuBar.add(generateMenu);
        menuBar.add(runMenu);
        menuBar.add(windowMenu);
        menuBar.add(helpMenu);
        return menuBar;
    }

    private JSplitPane createMainPanel() {
        editorPanel = new EditorPanel();
        codeEditor = editorPanel.getTextArea();
        codeEditor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));

        // Undo/redo key bindings
        int mod = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        codeEditor.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, mod), "safe-undo");
        codeEditor.getActionMap().put("safe-undo", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { performUndo(); }
        });
        codeEditor.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, mod | KeyEvent.SHIFT_DOWN_MASK), "safe-redo");
        codeEditor.getActionMap().put("safe-redo", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { performRedo(); }
        });

        // Shift indent key bindings
        codeEditor.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_OPEN_BRACKET, mod), "shift-left");
        codeEditor.getActionMap().put("shift-left", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { shiftIndent(false); }
        });
        codeEditor.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_CLOSE_BRACKET, mod), "shift-right");
        codeEditor.getActionMap().put("shift-right", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { shiftIndent(true); }
        });

        codeEditor.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { markModified(); recordUndo(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { markModified(); recordUndo(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) {}
            private void recordUndo() {
                if (undoInProgress) return;
                String current = codeEditor.getText();
                if (current.equals(lastSavedText)) return;
                undoStack.push(lastSavedText);
                if (undoStack.size() > MAX_UNDO) ((java.util.ArrayDeque<String>)undoStack).removeLast();
                redoStack.clear();
                lastSavedText = current;
                updateUndoRedo();
            }
        });

        console = new TerminalPanel(settings.fontName, settings.fontSize);
        console.setColors(settings.consoleFg, settings.consoleBg);
        JScrollBar consoleScrollBar = new JScrollBar(JScrollBar.VERTICAL);
        console.attachScrollBar(consoleScrollBar);

        JPanel consoleScrollPanel = new JPanel(new BorderLayout());
        consoleScrollPanel.add(console, BorderLayout.CENTER);
        consoleScrollPanel.add(consoleScrollBar, BorderLayout.EAST);

        consoleToolBar = new JToolBar();
        consoleToolBar.setFloatable(false);
        consoleToolBar.add(new JLabel("Args: "));
        argsField = new JTextField(20);
        argsField.setMaximumSize(new Dimension(Integer.MAX_VALUE, argsField.getPreferredSize().height));
        consoleToolBar.add(argsField);
        Font toolbarFont = new Font(settings.fontName, Font.PLAIN, settings.fontSize);
        for (Component c : consoleToolBar.getComponents()) c.setFont(toolbarFont);

        JPanel consolePanel = new JPanel(new BorderLayout());
        consolePanel.add(consoleToolBar, BorderLayout.NORTH);
        consolePanel.add(consoleScrollPanel, BorderLayout.CENTER);

        // Preview panel (right of editor, above console)
        previewPanel = new PreviewPanel();
        previewPanel.synchronizeScrolling(editorPanel.getScrollPane());
        editorPanel.setMinimumSize(new Dimension(0, 0));
        previewPanel.setMinimumSize(new Dimension(0, 0));
        editorPreviewSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, editorPanel, previewPanel);
        editorPreviewSplit.setResizeWeight(0.5);
        editorPreviewSplit.setContinuousLayout(true);

        mainSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, editorPreviewSplit, consolePanel);
        mainSplit.setResizeWeight(0.7);

        // AI Chat panel (right side)
        aiPreferences = AIChatPreferences.load();
        var retriever = new com.glowingcat.aichat.DocumentRetriever(
            com.glowingcat.aichat.ConfigPaths.dir("codegenide", ".codegenide"),
            java.util.List.of("/documentation/rag-index.txt"),
            6
        );
        aiChatPanel = AIChatPanel.builder()
            .editor(new com.glowingcat.aichat.DocumentEditor() {
                @Override public String getText() { return codeEditor.getText(); }
                @Override public void setText(String text) { codeEditor.setText(text); }
                @Override public String getFilepath() { return currentFile != null ? currentFile.toString() : null; }
            })
            .preferences(aiPreferences)
            .contentType("codegen")
            // Codegen language reference, function reference, programmer guide and grammar
            .systemPromptDocs("/documentation/doc-index.txt")
            // Programmer guide: retrieved per question, one chunk per ##/### section
            .documentRetriever(retriever)
            .contextProvider("Generated code", () -> {
                String pv = previewPanel.getTextArea().getText();
                return (pv != null && !pv.isEmpty() && !pv.startsWith("// No generated"))
                    ? previewPanel.getSelectedLanguageName() + ":\n" + pv : null;
            })
            .contextProvider("Console output", () -> console.getText())
            .onPromptNag(() -> { if (!LicenseDialog.isLicensed(settings)) SplashScreen.show(); })
            .build();
        aiSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, mainSplit, aiChatPanel);
        aiSplit.setResizeWeight(1.0);
        if (!settings.aiVisible) {
            aiChatPanel.setVisible(false);
            aiSplit.setDividerSize(0);
        } else {
            aiSplit.setDividerLocation(aiSplit.getPreferredSize().width - 380);
        }
        return aiSplit;
    }

    private void openFile() {
        if (!promptSaveIfNeeded()) return;
        FileDialog fd = new FileDialog(frame, "Open Codegen Source", FileDialog.LOAD);
        if (lastDirectory != null) fd.setDirectory(lastDirectory.getAbsolutePath());
        else fd.setDirectory(System.getProperty("user.dir"));
        fd.setFilenameFilter((dir, name) -> name.endsWith(".src"));
        fd.setVisible(true);
        if (fd.getFile() != null) {
            lastDirectory = new File(fd.getDirectory());
            loadFile(Path.of(fd.getDirectory(), fd.getFile()));
        }
    }

    /**
     * Open a file in a new CodegenIDE window.
     */
    private static void openFileInInstance(Path path) {
        pendingFile = path;
        SwingUtilities.invokeLater(() -> new CodegenApp().createAndShowGUI());
    }

    /**
     * Set up drag-and-drop support for .src files on the code editor.
     */
    private void setupEditorDragAndDrop() {
        new DropTarget(codeEditor, DnDConstants.ACTION_COPY_OR_MOVE, new DropTargetAdapter() {
            @Override
            public void dragEnter(DropTargetDragEvent dtde) {
                if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    dtde.acceptDrag(DnDConstants.ACTION_COPY);
                } else {
                    dtde.rejectDrag();
                }
            }

            @Override
            public void dragOver(DropTargetDragEvent dtde) {
                if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    dtde.acceptDrag(DnDConstants.ACTION_COPY);
                } else {
                    dtde.rejectDrag();
                }
            }

            @Override
            @SuppressWarnings("unchecked")
            public void drop(DropTargetDropEvent dtde) {
                try {
                    if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                        dtde.acceptDrop(DnDConstants.ACTION_COPY);
                        List<File> files = (List<File>) dtde.getTransferable()
                                .getTransferData(DataFlavor.javaFileListFlavor);
                        if (files != null && !files.isEmpty()) {
                            File file = files.get(0);
                            if (file.getName().endsWith(".src")) {
                                if (promptSaveIfNeeded()) {
                                    loadFile(file.toPath());
                                }
                                dtde.dropComplete(true);
                            } else {
                                dtde.dropComplete(false);
                            }
                        } else {
                            dtde.dropComplete(false);
                        }
                    } else {
                        dtde.rejectDrop();
                    }
                } catch (Exception ex) {
                    dtde.dropComplete(false);
                }
            }
        }, true);
    }

    void loadFile(Path path) {
        console.clear();
        try {
            String content = Files.readString(path);
            if (content.indexOf('\t') >= 0) {
                StringBuilder sb = new StringBuilder();
                int col = 0;
                for (int i = 0; i < content.length(); i++) {
                    char c = content.charAt(i);
                    if (c == '\t') {
                        int spaces = 4 - (col % 4);
                        sb.append(" ".repeat(spaces));
                        col += spaces;
                    } else if (c == '\n') {
                        sb.append(c);
                        col = 0;
                    } else {
                        sb.append(c);
                        col++;
                    }
                }
                content = sb.toString();
            }
            undoInProgress = true;
            codeEditor.setText(content);
            codeEditor.setCaretPosition(0);
            undoInProgress = false;
            currentFile = path;
            frame.setTitle("CodegenIDE - " + path.getFileName());
            undoStack.clear();
            redoStack.clear();
            lastSavedText = codeEditor.getText();
            modified = false;
            saveItem.setEnabled(false);
            updateUndoRedo();
            previewPanel.setSourceFile(currentFile);
        } catch (IOException e) {
            appendConsole("Error opening file: " + e.getMessage() + "\n");
        }
    }

    private void saveFile() {
        if (currentFile == null) {
            saveFileAs();
            return;
        }
        try {
            Files.writeString(currentFile, codeEditor.getText());
            modified = false;
            saveItem.setEnabled(false);
        } catch (IOException e) {
            appendConsole("Error saving file: " + e.getMessage() + "\n");
        }
    }

    private void saveFileAs() {
        FileDialog fd = new FileDialog(frame, "Save Codegen Source", FileDialog.SAVE);
        if (lastDirectory != null) fd.setDirectory(lastDirectory.getAbsolutePath());
        else fd.setDirectory(System.getProperty("user.dir"));
        if (currentFile != null) fd.setFile(currentFile.getFileName().toString());
        else fd.setFile("untitled.src");
        fd.setFilenameFilter((dir, name) -> name.endsWith(".src"));
        fd.setVisible(true);
        if (fd.getFile() != null) {
            lastDirectory = new File(fd.getDirectory());
            currentFile = Path.of(fd.getDirectory(), fd.getFile());
            if (!currentFile.toString().endsWith(".src")) {
                currentFile = Path.of(currentFile.toString() + ".src");
            }
            saveFile();
            frame.setTitle("CodegenIDE - " + currentFile.getFileName());
            // The preview shows gen/<name>.<ext> next to the saved file
            previewPanel.setSourceFile(currentFile);
        }
    }

    // ===== GENERATE METHODS =====

    private void generateLanguage(String lang) {
        if (currentFile == null) {
            appendConsole("No file open. Open a .src file first.\n");
            return;
        }
        if (modified) saveFile();
        if (modified) return; // save was cancelled

        String visitorClass = getVisitorClass(lang);
        String srcPath = currentFile.toString();
        String bn = currentFile.getFileName().toString();
        if (bn.endsWith(".src")) bn = bn.substring(0, bn.length() - 4);
        final String baseName = bn;

        // Determine destination path based on language
        final String ext = getExtension(lang);
        Path destDir = currentFile.getParent().resolve("gen");
        try { Files.createDirectories(destDir); } catch (IOException ignored) {}
        String destPath = destDir.resolve(baseName + ext).toString();

        console.clear();
        appendConsole("> Generating " + lang.toUpperCase() + " from " + currentFile.getFileName() + "...\n");

        new Thread(() -> {
            try {
                ProcessBuilder pb = new ProcessBuilder(
                    "java", "-cp", CODEGEN_CLASSPATH,
                    visitorClass,
                    "--source=" + srcPath,
                    "--dest=" + destPath
                );
                pb.redirectErrorStream(true);
                pb.directory(currentFile.getParent().toFile());
                Process proc = pb.start();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        final String l = line;
                        SwingUtilities.invokeLater(() -> appendConsole(l + "\n"));
                    }
                }
                int exitCode = proc.waitFor();
                SwingUtilities.invokeLater(() -> {
                    if (exitCode == 0) {
                        appendConsole("> Generation complete: " + baseName + ext + "\n");
                        previewPanel.refreshPreview();
                    } else {
                        appendConsole("> Generation failed (exit code " + exitCode + ")\n");
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> appendConsole("Error: " + ex.getMessage() + "\n"));
            }
        }).start();
    }

    private void generateAll() {
        if (currentFile == null) {
            appendConsole("No file open. Open a .src file first.\n");
            return;
        }
        if (modified) saveFile();
        if (modified) return;

        console.clear();
        appendConsole("> Generating all languages from " + currentFile.getFileName() + "...\n");

        new Thread(() -> {
            String[] langs = {"cpp", "java", "js", "pl", "py", "rs", "swift"};
            for (String lang : langs) {
                String visitorClass = getVisitorClass(lang);
                String srcPath = currentFile.toString();
                String baseName = currentFile.getFileName().toString();
                if (baseName.endsWith(".src")) baseName = baseName.substring(0, baseName.length() - 4);
                String ext = getExtension(lang);
                Path destDir = currentFile.getParent().resolve("gen");
                try { Files.createDirectories(destDir); } catch (IOException ignored) {}
                String destPath = destDir.resolve(baseName + ext).toString();

                final String langLabel = lang.toUpperCase();
                final String finalBaseName = baseName;
                final String finalExt = ext;
                SwingUtilities.invokeLater(() -> appendConsole("> Generating " + langLabel + "...\n"));

                try {
                    ProcessBuilder pb = new ProcessBuilder(
                        "java", "-cp", CODEGEN_CLASSPATH,
                        visitorClass,
                        "--source=" + srcPath,
                        "--dest=" + destPath
                    );
                    pb.redirectErrorStream(true);
                    pb.directory(currentFile.getParent().toFile());
                    Process proc = pb.start();
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            final String l = line;
                            SwingUtilities.invokeLater(() -> appendConsole(l + "\n"));
                        }
                    }
                    int exitCode = proc.waitFor();
                    if (exitCode != 0) {
                        SwingUtilities.invokeLater(() -> appendConsole("> " + langLabel + " generation failed\n"));
                    }
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> appendConsole("Error: " + ex.getMessage() + "\n"));
                }
            }
            SwingUtilities.invokeLater(() -> {
                appendConsole("> All generation complete.\n");
                previewPanel.refreshPreview();
            });
        }).start();
    }

    // ===== RUN METHODS =====

    private void runLanguage(String lang) {
        if (currentFile == null) {
            appendConsole("No file open. Open a .src file first.\n");
            return;
        }
        if (modified) saveFile();
        if (modified) return;

        if (runThread != null) {
            stopRunning();
            return;
        }

        String baseName = currentFile.getFileName().toString();
        if (baseName.endsWith(".src")) baseName = baseName.substring(0, baseName.length() - 4);
        String ext = getExtension(lang);
        Path destDir = currentFile.getParent().resolve("gen");
        try { Files.createDirectories(destDir); } catch (IOException ignored) {}
        Path langSource = destDir.resolve(baseName + ext);

        // Check if language-specific source needs regeneration
        boolean needsRegen = !Files.exists(langSource);
        if (!needsRegen) {
            try {
                needsRegen = Files.getLastModifiedTime(currentFile).compareTo(
                    Files.getLastModifiedTime(langSource)) > 0;
            } catch (IOException ignored) { needsRegen = true; }
        }
        // Also regenerate if the Codegen compiler jar is newer than generated source
        if (!needsRegen) {
            try {
                String cp = CODEGEN_CLASSPATH;
                String libDir = cp.endsWith("/*") ? cp.substring(0, cp.length() - 2) : cp;
                java.io.File codegenJar = findVersionedJar(new java.io.File(libDir), "Codegen");
                if (codegenJar != null) {
                    needsRegen = Files.getLastModifiedTime(codegenJar.toPath()).compareTo(
                        Files.getLastModifiedTime(langSource)) > 0;
                }
            } catch (IOException ignored) { needsRegen = true; }
        }

        // Load the target language source into the preview pane
        previewPanel.setSelectedLanguage(lang);

        console.clear();
        final String fBaseName = baseName;
        final boolean fNeedsRegen = needsRegen;

        new Thread(() -> {
            runThread = Thread.currentThread();
            try {
                // Regenerate if needed
                if (fNeedsRegen) {
                    SwingUtilities.invokeLater(() -> appendConsole("> Regenerating " + lang.toUpperCase() + " source...\n"));
                    String visitorClass = getVisitorClass(lang);
                    String destPath = langSource.toString();
                    ProcessBuilder pb = new ProcessBuilder(
                        "java", "-cp", CODEGEN_CLASSPATH,
                        visitorClass,
                        "--source=" + currentFile.toString(),
                        "--dest=" + destPath
                    );
                    pb.redirectErrorStream(true);
                    pb.directory(currentFile.getParent().toFile());
                    Process proc = pb.start();
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            final String l = line;
                            SwingUtilities.invokeLater(() -> appendConsole(l + "\n"));
                        }
                    }
                    int exitCode = proc.waitFor();
                    if (exitCode != 0) {
                        SwingUtilities.invokeLater(() -> appendConsole("> Generation failed. Cannot run.\n"));
                        return;
                    }
                    SwingUtilities.invokeLater(() -> previewPanel.refreshPreview());
                }

                // Compile and run based on language
                compileAndRun(lang, fBaseName, destDir);

            } catch (InterruptedException ie) {
                SwingUtilities.invokeLater(() -> appendConsole("\n> Interrupted.\n"));
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> appendConsole("Error: " + ex.getMessage() + "\n"));
            } finally {
                currentProcess = null;
                runThread = null;
                SwingUtilities.invokeLater(() -> stopItem.setEnabled(false));
            }
        }).start();
    }

    private void compileAndRun(String lang, String baseName, Path dir) throws Exception {
        String userArgs = argsField.getText().trim();
        java.util.List<String> argsList = userArgs.isEmpty() ?
            java.util.List.of() : java.util.List.of(userArgs.split("\\s+"));

        switch (lang) {
            case "cpp" -> {
                // Copy Utils.hpp (overwrite if it already exists)
                Path utilsHpp = dir.resolve("Utils.hpp");
                try (InputStream hppIn = getClass().getResourceAsStream("/utils/Utils.hpp")) {
                    if (hppIn != null) {
                        Files.copy(hppIn, utilsHpp, StandardCopyOption.REPLACE_EXISTING);
                    }
                }

                SwingUtilities.invokeLater(() -> appendConsole("> Compiling C++...\n"));
                java.util.List<String> compileCmd = new java.util.ArrayList<>(java.util.List.of(
                    settings.getEffectiveToolPath("g++"), "-std=c++20", "-w", baseName + ".cpp", "-o", baseName,
                    "-lfmt"));
                if (System.getProperty("os.name").toLowerCase().contains("mac")) {
                    compileCmd.addAll(java.util.List.of("-I/opt/homebrew/include", "-L/opt/homebrew/lib"));
                }
                runProcess(compileCmd, dir);
                if (Files.exists(dir.resolve(baseName))) {
                    SwingUtilities.invokeLater(() -> appendConsole("> Running...\n"));
                    java.util.List<String> runCmd = new java.util.ArrayList<>();
                    runCmd.add("./" + baseName);
                    runCmd.addAll(argsList);
                    runProcess(runCmd, dir);
                }
            }
            case "java" -> {
                // Copy the versioned Utils jar from lib/ (overwrite if it already exists)
                java.io.File utilsSrc = findVersionedJar(new java.io.File(getLibDir()), "Utils");
                if (utilsSrc != null) {
                    Files.copy(utilsSrc.toPath(), dir.resolve(utilsSrc.getName()), StandardCopyOption.REPLACE_EXISTING);
                }

                SwingUtilities.invokeLater(() -> appendConsole("> Compiling Java...\n"));
                String utilsJar = getUtilsJarPath();
                String javacPath = settings.getEffectiveToolPath("javac");
                String javaPath = javacPath.endsWith("javac") ?
                    javacPath.substring(0, javacPath.length() - 1) : "java";
                java.util.List<String> compileCmd = new java.util.ArrayList<>(java.util.List.of(
                    javacPath, "-cp", ".:" + utilsJar, "-Xlint", baseName + ".java"));
                runProcess(compileCmd, dir);
                if (Files.exists(dir.resolve(baseName + ".class"))) {
                    SwingUtilities.invokeLater(() -> appendConsole("> Running...\n"));
                    java.util.List<String> runCmd = new java.util.ArrayList<>();
                    runCmd.add(javaPath);
                    runCmd.add("-ea");
                    runCmd.add("-cp");
                    runCmd.add(".:" + utilsJar);
                    runCmd.add(baseName);
                    runCmd.addAll(argsList);
                    runProcess(runCmd, dir);
                }
            }
            case "js" -> {
                // Copy Utils.js (overwrite if it already exists)
                Path utilsJs = dir.resolve("Utils.js");
                try (InputStream jsIn = getClass().getResourceAsStream("/utils/Utils.js")) {
                    if (jsIn != null) {
                        Files.copy(jsIn, utilsJs, StandardCopyOption.REPLACE_EXISTING);
                    }
                }

                SwingUtilities.invokeLater(() -> appendConsole("> Running Javascript...\n"));
                java.util.List<String> runCmd = new java.util.ArrayList<>();
                runCmd.add(settings.getEffectiveToolPath("node"));
                runCmd.add(baseName + ".js");
                runCmd.addAll(argsList);
                runProcess(runCmd, dir);
            }
            case "pl" -> {
                // Copy Utils.pm (overwrite if it already exists)
                Path utilsPm = dir.resolve("Utils.pm");
                try (InputStream pmIn = getClass().getResourceAsStream("/utils/Utils.pm")) {
                    if (pmIn != null) {
                        Files.copy(pmIn, utilsPm, StandardCopyOption.REPLACE_EXISTING);
                    }
                }

                SwingUtilities.invokeLater(() -> appendConsole("> Running Perl...\n"));
                java.util.List<String> runCmd = new java.util.ArrayList<>();
                runCmd.add(settings.getEffectiveToolPath("perl"));
                runCmd.add(baseName + ".pl");
                runCmd.addAll(argsList);
                ProcessBuilder pb = new ProcessBuilder(runCmd);
                pb.directory(dir.toFile());
                pb.environment().put("PERL5LIB", ".");
                pb.redirectErrorStream(true);
                runProcessBuilder(pb);
            }
            case "py" -> {
                // Copy Utils.py (overwrite if it already exists)
                Path utilsPy = dir.resolve("Utils.py");
                try (InputStream pyIn = getClass().getResourceAsStream("/utils/Utils.py")) {
                    if (pyIn != null) {
                        Files.copy(pyIn, utilsPy, StandardCopyOption.REPLACE_EXISTING);
                    }
                }

                SwingUtilities.invokeLater(() -> appendConsole("> Running Python...\n"));
                java.util.List<String> runCmd = new java.util.ArrayList<>();
                runCmd.add(settings.getEffectiveToolPath("python3"));
                runCmd.add(baseName + ".py");
                runCmd.addAll(argsList);
                runProcess(runCmd, dir);
            }
            case "swift" -> {
                 // Copy Utils.swift (overwrite if it already exists)
                Path utilsSwift = dir.resolve("Utils.swift");
                try (InputStream sdIn = getClass().getResourceAsStream("/utils/Utils.swift")) {
                    if (sdIn != null) {
                        Files.copy(sdIn, utilsSwift, StandardCopyOption.REPLACE_EXISTING);
                    }
                }

                SwingUtilities.invokeLater(() -> appendConsole("> Compiling Swift...\n"));
                String swiftcPath = settings.getEffectiveToolPath("swiftc");
                java.util.List<String> compileCmd = new java.util.ArrayList<>(java.util.List.of(
                    swiftcPath, "-o", baseName, baseName + ".swift", "Utils.swift"));
                runProcess(compileCmd, dir);
                if (Files.exists(dir.resolve(baseName))) {
                    SwingUtilities.invokeLater(() -> appendConsole("> Running...\n"));
                    java.util.List<String> runCmd = new java.util.ArrayList<>();
                    runCmd.add("./" + baseName);
                    runCmd.addAll(argsList);
                    ProcessBuilder pb = new ProcessBuilder(runCmd);
                    pb.directory(dir.toFile());
                    pb.environment().put("DYLD_LIBRARY_PATH", getSwiftUtilsPath());
                    pb.redirectErrorStream(true);
                    runProcessBuilder(pb);
                }
            }
            case "rs" -> {
                // Create rs_proj/src/bin/ directory structure if it doesn't exist
                Path rsProj = dir.resolve("rs_proj");
                Path rsSrcBin = rsProj.resolve("src").resolve("bin");
                if (!Files.exists(rsSrcBin)) {
                    Files.createDirectories(rsSrcBin);
                }

                // Create Cargo.toml if it doesn't exist
                Path cargoToml = rsProj.resolve("Cargo.toml");
                try (InputStream cargoIn = getClass().getResourceAsStream("/utils/Cargo.toml")) {
                    if (cargoIn != null) {
                        Files.copy(cargoIn, cargoToml, StandardCopyOption.REPLACE_EXISTING);
                    }
                }

                // Copy utils.rs if it doesn't exist
                Path utilsRs = rsSrcBin.resolve("utils.rs");
                try (InputStream utilsIn = getClass().getResourceAsStream("/utils/utils.rs")) {
                    if (utilsIn != null) {
                        Files.copy(utilsIn, utilsRs, StandardCopyOption.REPLACE_EXISTING);
                    }
                }

                // Copy the generated .rs source into rs_proj/src/bin/
                Path rsSource = dir.resolve(baseName + ".rs");
                Path rsDest = rsSrcBin.resolve(baseName + ".rs");
                Files.copy(rsSource, rsDest, StandardCopyOption.REPLACE_EXISTING);

                SwingUtilities.invokeLater(() -> appendConsole("> Compiling Rust...\n"));
                String rustcPath = settings.getEffectiveToolPath("rustc");
                String cargoPath = rustcPath.endsWith("rustc") ?
                    rustcPath.substring(0, rustcPath.length() - 5) + "cargo" : "cargo";
                java.util.List<String> compileCmd = new java.util.ArrayList<>(java.util.List.of(
                    cargoPath, "build", "--bin", baseName));
                runProcess(compileCmd, rsProj);

                Path binaryPath = rsProj.resolve("target").resolve("debug").resolve(baseName);
                if (Files.exists(binaryPath)) {
                    SwingUtilities.invokeLater(() -> appendConsole("> Running...\n"));
                    java.util.List<String> runCmd = new java.util.ArrayList<>();
                    runCmd.add(binaryPath.toString());
                    runCmd.addAll(argsList);
                    runProcess(runCmd, rsProj);
                }
            }
        }
        SwingUtilities.invokeLater(() -> appendConsole("> Done.\n"));
    }

    private void runProcess(java.util.List<String> cmd, Path dir) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(dir.toFile());
        pb.redirectErrorStream(true);
        runProcessBuilder(pb);
    }

    private void stopRunning() {
        Process proc = currentProcess;
        if (proc != null) {
            proc.destroyForcibly();
        }
        Thread t = runThread;
        if (t != null) {
            t.interrupt();
        }
    }

    private void runProcessBuilder(ProcessBuilder pb) throws Exception {
        Process proc = pb.start();
        currentProcess = proc;
        SwingUtilities.invokeLater(() -> stopItem.setEnabled(true));

        // Connect terminal input to process stdin
        PipedOutputStream inputPipe = new PipedOutputStream();
        PipedInputStream pipedIn = new PipedInputStream(inputPipe);
        console.enableInput(inputPipe);

        // Forward terminal input to process stdin
        OutputStream procStdin = proc.getOutputStream();
        Thread inputThread = new Thread(() -> {
            try {
                byte[] buf = new byte[256];
                int n;
                while ((n = pipedIn.read(buf)) != -1) {
                    procStdin.write(buf, 0, n);
                    procStdin.flush();
                }
                procStdin.close();
            } catch (IOException ignored) {}
        });
        inputThread.setDaemon(true);
        inputThread.start();

        // Read output character-by-character so prompts without newlines display immediately
        try (InputStream is = proc.getInputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) {
                String chunk = new String(buf, 0, n, java.nio.charset.StandardCharsets.UTF_8);
                SwingUtilities.invokeLater(() -> console.write(chunk));
            }
        }
        proc.waitFor();

        // Clean up input
        console.disableInput();
        try { inputPipe.close(); } catch (IOException ignored) {}
        try { pipedIn.close(); } catch (IOException ignored) {}
        try { procStdin.close(); } catch (IOException ignored) {}

        currentProcess = null;
        SwingUtilities.invokeLater(() -> stopItem.setEnabled(false));
    }

    private String getVisitorClass(String lang) {
        return switch (lang) {
            case "cpp" -> "org.pureprogrammer.CodegenCPPVisitor";
            case "java" -> "org.pureprogrammer.CodegenJavaVisitor";
            case "js" -> "org.pureprogrammer.CodegenJavascriptVisitor";
            case "pl" -> "org.pureprogrammer.CodegenPerlVisitor";
            case "py" -> "org.pureprogrammer.CodegenPythonVisitor";
            case "rs" -> "org.pureprogrammer.CodegenRustVisitor";
            case "swift" -> "org.pureprogrammer.CodegenSwiftVisitor";
            default -> throw new IllegalArgumentException("Unknown language: " + lang);
        };
    }

    private String getExtension(String lang) {
        return switch (lang) {
            case "cpp" -> ".cpp";
            case "java" -> ".java";
            case "js" -> ".js";
            case "pl" -> ".pl";
            case "py" -> ".py";
            case "rs" -> ".rs";
            case "swift" -> ".swift";
            default -> "";
        };
    }

    private String getUtilsJarPath() {
        // Extract the lib directory from CODEGEN_CLASSPATH (strip the /*)
        java.io.File utils = findVersionedJar(new java.io.File(getLibDir()), "Utils");
        if (utils != null) return utils.getAbsolutePath();
        return "Utils.jar";
    }

    private String getLibDir() {
        String cp = CODEGEN_CLASSPATH;
        return cp.endsWith("/*") ? cp.substring(0, cp.length() - 2) : cp;
    }

    private String getSwiftUtilsPath() {
        // Look for Swift Utils (libUtils.dylib + Utils.swiftmodule) in utils/ sibling of lib/
        String cp = CODEGEN_CLASSPATH;
        if (cp.endsWith("/*")) cp = cp.substring(0, cp.length() - 2);
        java.io.File libDir = new java.io.File(cp);
        java.io.File utilsDir = new java.io.File(libDir.getParentFile(), "utils");
        if (utilsDir.isDirectory()) return utilsDir.getAbsolutePath();
        // Fallback: check if source directory has the files
        return ".";
    }

    // ===== EDITING UTILITIES =====

    private void markModified() {
        if (!undoInProgress && !modified) {
            modified = true;
            saveItem.setEnabled(true);
        }
        updateUndoRedo();
    }

    private void updateUndoRedo() {
        undoItem.setEnabled(!undoStack.isEmpty());
        redoItem.setEnabled(!redoStack.isEmpty());
    }

    private void performUndo() {
        if (undoStack.isEmpty()) return;
        undoInProgress = true;
        redoStack.push(lastSavedText);
        lastSavedText = undoStack.pop();
        int caret = codeEditor.getCaretPosition();
        codeEditor.setText(lastSavedText);
        codeEditor.setCaretPosition(Math.min(caret, lastSavedText.length()));
        undoInProgress = false;
        updateUndoRedo();
    }

    private void performRedo() {
        if (redoStack.isEmpty()) return;
        undoInProgress = true;
        undoStack.push(lastSavedText);
        lastSavedText = redoStack.pop();
        int caret = codeEditor.getCaretPosition();
        codeEditor.setText(lastSavedText);
        codeEditor.setCaretPosition(Math.min(caret, lastSavedText.length()));
        undoInProgress = false;
        updateUndoRedo();
    }

    private void shiftIndent(boolean right) {
        try {
            int selStart = codeEditor.getSelectionStart();
            int selEnd = codeEditor.getSelectionEnd();
            if (selStart == selEnd) {
                int line = codeEditor.getLineOfOffset(selStart);
                selStart = codeEditor.getLineStartOffset(line);
                selEnd = codeEditor.getLineEndOffset(line);
                if (selEnd > selStart && codeEditor.getText().charAt(selEnd - 1) == '\n') selEnd--;
            } else {
                int startLine = codeEditor.getLineOfOffset(selStart);
                int endLine = codeEditor.getLineOfOffset(selEnd - 1);
                selStart = codeEditor.getLineStartOffset(startLine);
                selEnd = codeEditor.getLineEndOffset(endLine);
                if (selEnd > selStart && codeEditor.getText().charAt(selEnd - 1) == '\n') selEnd--;
            }
            String text = codeEditor.getText().substring(selStart, selEnd);
            String[] lines = text.split("\n", -1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.length; i++) {
                if (right) {
                    sb.append("    ").append(lines[i]);
                } else {
                    String line = lines[i];
                    int remove = 0;
                    while (remove < 4 && remove < line.length() && line.charAt(remove) == ' ') remove++;
                    sb.append(line.substring(remove));
                }
                if (i < lines.length - 1) sb.append("\n");
            }
            codeEditor.select(selStart, selEnd);
            codeEditor.replaceSelection(sb.toString());
            codeEditor.select(selStart, selStart + sb.length());
        } catch (javax.swing.text.BadLocationException ignored) {}
    }

    private void cycleWindow(int direction) {
        java.util.List<JFrame> frames = new java.util.ArrayList<>();
        for (Window w : Window.getWindows()) {
            if (w instanceof JFrame jf && w.isDisplayable() && w.isVisible()) {
                frames.add(jf);
            }
        }
        if (frames.size() <= 1) return;
        int idx = frames.indexOf(frame);
        int next = (idx + direction + frames.size()) % frames.size();
        JFrame target = frames.get(next);
        target.setState(java.awt.Frame.NORMAL);
        target.toFront();
        target.requestFocus();
    }

    private void cascadeAllWindows() {
        java.util.List<JFrame> frames = new java.util.ArrayList<>();
        for (Window w : Window.getWindows()) {
            if (w instanceof JFrame jf && w.isDisplayable() && w.isVisible()) {
                frames.add(jf);
            }
        }
        if (frames.isEmpty()) return;
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        Rectangle screenBounds = ge.getMaximumWindowBounds();
        int offsetX = 25;
        int offsetY = 25;
        int width = Math.max(800, screenBounds.width - (frames.size() - 1) * offsetX);
        int height = Math.max(600, screenBounds.height - (frames.size() - 1) * offsetY);
        for (int i = 0; i < frames.size(); i++) {
            JFrame jf = frames.get(i);
            jf.setState(java.awt.Frame.NORMAL);
            jf.setExtendedState(java.awt.Frame.NORMAL);
            jf.setSize(width, height);
            jf.setLocation(screenBounds.x + i * offsetX, screenBounds.y + i * offsetY);
        }
        // Bring last one to front
        JFrame last = frames.get(frames.size() - 1);
        last.toFront();
        last.requestFocus();
    }

    private void tileAllWindows() {
        java.util.List<JFrame> frames = new java.util.ArrayList<>();
        for (Window w : Window.getWindows()) {
            if (w instanceof JFrame jf && w.isDisplayable() && w.isVisible()) {
                frames.add(jf);
            }
        }
        if (frames.isEmpty()) return;
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        Rectangle screenBounds = ge.getMaximumWindowBounds();
        int count = frames.size();
        int cols = (int) Math.ceil(Math.sqrt(count));
        int rows = (int) Math.ceil((double) count / cols);
        int tileWidth = screenBounds.width / cols;
        int tileHeight = screenBounds.height / rows;
        for (int i = 0; i < count; i++) {
            JFrame jf = frames.get(i);
            int row = i / cols;
            int col = i % cols;
            jf.setState(java.awt.Frame.NORMAL);
            jf.setExtendedState(java.awt.Frame.NORMAL);
            jf.setBounds(
                screenBounds.x + col * tileWidth,
                screenBounds.y + row * tileHeight,
                tileWidth,
                tileHeight
            );
        }
    }

    private static String getWindowLabel(JFrame jf) {
        String title = jf.getTitle();
        if (title.startsWith("CodegenIDE - ")) {
            return title.substring("CodegenIDE - ".length());
        }
        return title;
    }

    private boolean promptSaveIfNeeded() {
        if (!modified) return true;
        int result = JOptionPane.showConfirmDialog(frame,
            "Do you want to save changes?", "CodegenIDE",
            JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result == JOptionPane.YES_OPTION) {
            saveFile();
            return !modified;
        }
        return result == JOptionPane.NO_OPTION;
    }

    private void exitIfLastWindow() {
        for (Window w : Window.getWindows()) {
            if (w instanceof JFrame && w.isDisplayable()) return;
        }
        System.exit(0);
    }

    private void saveWindowState() {
        settings.windowWidth = frame.getWidth();
        settings.windowHeight = frame.getHeight();
        settings.mainDivider = mainSplit.getDividerLocation();
        int epWidth = editorPreviewSplit.getWidth() - editorPreviewSplit.getDividerSize();
        settings.editorPreviewDivider = epWidth > 0
            ? (double) editorPreviewSplit.getDividerLocation() / epWidth
            : 0.5;
        if (aiChatPanel.isVisible()) {
            settings.aiDivider = aiSplit.getDividerLocation();
        }
        settings.save();
    }

    private void toggleAIPanel(boolean visible) {
        settings.aiVisible = visible;
        settings.save();
        aiChatPanel.setVisible(visible);
        if (visible) {
            aiSplit.setDividerSize(UIManager.getInt("SplitPane.dividerSize"));
            aiSplit.setDividerLocation(frame.getWidth() - 400);
        } else {
            aiSplit.setDividerSize(0);
        }
        aiSplit.revalidate();
    }

    /** Creates a menu item that opens the given URL in the default browser. */
    private static JMenuItem browseItem(String label, String url) {
        JMenuItem item = new JMenuItem(label);
        item.addActionListener(e -> {
            try { Desktop.getDesktop().browse(new java.net.URI(url)); }
            catch (Exception ex) { ex.printStackTrace(); }
        });
        return item;
    }

    /** Checks the latest GitHub release; opens the releases page if a newer version exists. */
    private void checkForUpdates() {
        new Thread(() -> {
            try {
                java.net.http.HttpClient client = java.net.http.HttpClient.newBuilder()
                    .followRedirects(java.net.http.HttpClient.Redirect.NORMAL)
                    .build();
                java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("https://api.github.com/repos/richlesh/CodegenIDE/releases/latest"))
                    .header("Accept", "application/vnd.github+json")
                    .GET()
                    .build();
                java.net.http.HttpResponse<String> response = client.send(request,
                    java.net.http.HttpResponse.BodyHandlers.ofString());
                String tagName = response.statusCode() == 200 ? extractJsonString(response.body(), "tag_name") : null;
                if (tagName == null) {
                    showUpdateError();
                    return;
                }
                String remote = tagName.startsWith("v") ? tagName.substring(1) : tagName;
                if (isNewerVersion(remote, AppVersion.get())) {
                    SwingUtilities.invokeLater(() -> {
                        try { Desktop.getDesktop().browse(java.net.URI.create("https://github.com/richlesh/CodegenIDE/releases")); }
                        catch (Exception ex) { /* ignore */ }
                    });
                } else {
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(frame,
                        "You have the latest version.", "Check for Updates", JOptionPane.INFORMATION_MESSAGE));
                }
            } catch (Exception ex) {
                showUpdateError();
            }
        }, "UpdateCheck").start();
    }

    private void showUpdateError() {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(frame,
            "Could not check for updates. Please try again later.", "Check for Updates", JOptionPane.WARNING_MESSAGE));
    }

    /** Returns true if the remote version (e.g. "1.3.0") is newer than the current one. */
    private static boolean isNewerVersion(String remote, String current) {
        String[] r = remote.split("\\.");
        String[] c = current.split("\\.");
        for (int i = 0; i < Math.max(r.length, c.length); i++) {
            int rv = i < r.length ? parseVersionPart(r[i]) : 0;
            int cv = i < c.length ? parseVersionPart(c[i]) : 0;
            if (rv != cv) return rv > cv;
        }
        return false;
    }

    private static int parseVersionPart(String part) {
        try { return Integer.parseInt(part.replaceAll("[^0-9]", "")); }
        catch (NumberFormatException e) { return 0; }
    }

    /** Simple JSON string extraction: finds "key":"value" and returns value. */
    private static String extractJsonString(String json, String key) {
        String search = "\"" + key + "\"";
        int idx = json.indexOf(search);
        if (idx < 0) return null;
        idx = json.indexOf(':', idx + search.length());
        if (idx < 0) return null;
        idx = json.indexOf('"', idx + 1);
        if (idx < 0) return null;
        int end = json.indexOf('"', idx + 1);
        return end < 0 ? null : json.substring(idx + 1, end);
    }

    private void appendConsole(String text) {
        console.write(text);
    }

    private static void checkXWayland() {
        String display = System.getenv("DISPLAY");
        if (display == null || display.isEmpty()) {
            System.err.println("Error: CodegenIDE requires an X11 display (DISPLAY not set).");
            System.err.println("If running Wayland, install XWayland: sudo apt install xwayland");
            System.exit(1);
        }
    }
}
