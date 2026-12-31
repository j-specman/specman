package specman.menubar;

import net.atlanticbb.tantlinger.shef.HTMLEditorPane;
import org.jetbrains.annotations.NotNull;
import specman.graphics.IconReader;
import specman.graphics.SpecmanIcons;
import specman.i18n.IMenu;
import specman.i18n.IMenuItem;
import specman.ops.SpecmanOpContext;

import javax.swing.*;
import java.awt.event.KeyEvent;
import java.io.File;

import static common.input.UiInputConventions.exitKeyStroke;
import static common.input.UiInputConventions.menuShortcut;
import static common.input.UiInputConventions.settingsKeyStroke;

public class SpecmanMenuBar extends JMenuBar {

  public static final String FILE_MENU = "menu.file";
  public static final String NEW_ITEM = "menu.file.new";
  public static final String LOAD_ITEM = "menu.file.load";
  public static final String SAVE_ITEM = "menu.file.save";
  public static final String SAVE_AS_ITEM = "menu.file.save.as";
  public static final String EXPORT_PDF_ITEM = "menu.file.export.pdf";
  public static final String EXPORT_GRAPHVIZ_ITEM = "menu.file.export.graphviz";
  public static final String OPEN_LINK_ITEM = "menu.file.open.link";
  public static final String ALIASES_ITEM = "menu.file.aliases";
  public static final String META_TAGS_ITEM = "menu.file.meta.tags";
  public static final String SETTINGS_ITEM = "menu.file.settings";
  public static final String EXIT_ITEM = "menu.file.exit";
  public static final String HELP_MENU = "menu.help";
  public static final String ABOUT_ITEM = "menu.help.about";

  private final RecentFiles recentFiles;

  public SpecmanMenuBar(SpecmanOpContext context, HTMLEditorPane shefEditorPane) {
    recentFiles = new RecentFiles();
    setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")));

    JMenu fileMenu = createFileMenu(context);
    add(fileMenu);

    add(shefEditorPane.getEditMenu());
    add(shefEditorPane.getFormatMenu());
    add(shefEditorPane.getInsertMenu());
    add(createHelpMenu(context));
  }

  private static JMenu createHelpMenu(SpecmanOpContext context) {
    JMenuItem about = new IMenuItem(ABOUT_ITEM);
    about.addActionListener(e -> context.openAbout());
    JMenu helpMenu = new IMenu(HELP_MENU);
    helpMenu.add(about);
    return helpMenu;
  }

  private @NotNull JMenu createFileMenu(SpecmanOpContext context) {
    JMenuItem neu = new IMenuItem(NEW_ITEM, icon(SpecmanIcons.FILE_NEW));
    neu.setAccelerator(menuShortcut(KeyEvent.VK_N));
    neu.addActionListener(e -> context.diagrammNeu());

    JMenuItem laden = new IMenuItem(LOAD_ITEM, icon(SpecmanIcons.FILE_OPEN));
    laden.setAccelerator(menuShortcut(KeyEvent.VK_O));
    laden.addActionListener(e -> context.diagrammLaden());

    JMenuItem speichern = new IMenuItem(SAVE_ITEM, icon(SpecmanIcons.FILE_SAVE));
    speichern.setAccelerator(menuShortcut(KeyEvent.VK_S));
    speichern.addActionListener(e -> context.diagrammSpeichern(false));

    JMenuItem speichernUnter = new IMenuItem(SAVE_AS_ITEM, icon(SpecmanIcons.FILE_SAVE_AS));
    speichernUnter.setAccelerator(menuShortcut(KeyEvent.VK_S, KeyEvent.SHIFT_DOWN_MASK));
    speichernUnter.addActionListener(e -> context.diagrammSpeichern(true));

    JMenuItem exportAsPDF = new IMenuItem(EXPORT_PDF_ITEM);
    exportAsPDF.setAccelerator(menuShortcut(KeyEvent.VK_E));
    exportAsPDF.addActionListener(e -> context.exportAsPDF());

    JMenuItem exportAsGraphviz = new IMenuItem(EXPORT_GRAPHVIZ_ITEM);
    exportAsGraphviz.addActionListener(e -> context.exportAsGraphviz());

    JMenuItem openLink = new IMenuItem(OPEN_LINK_ITEM);
    openLink.setAccelerator(menuShortcut(KeyEvent.VK_L));
    openLink.addActionListener(e -> context.navigateToLinkInClipboard());

    JMenuItem exit = new IMenuItem(EXIT_ITEM, icon(SpecmanIcons.EXIT));
    exit.setAccelerator(exitKeyStroke());
    exit.addActionListener(e -> context.exit());

    JMenuItem metaTags = new IMenuItem(META_TAGS_ITEM);
    metaTags.addActionListener(e -> context.openMetaTagConfigs());

    JMenuItem aliases = new IMenuItem(ALIASES_ITEM);
    aliases.addActionListener(e -> context.openAliases());

    JMenuItem settings = new IMenuItem(SETTINGS_ITEM, icon(SpecmanIcons.SETTINGS));
    KeyStroke settingsAccelerator = settingsKeyStroke();
    if (settingsAccelerator != null) {
      settings.setAccelerator(settingsAccelerator);
    }
    settings.addActionListener(e -> context.openSettings());

    JMenu dateiMenu = new IMenu(FILE_MENU);
    dateiMenu.add(neu);
    dateiMenu.add(laden);
    dateiMenu.add(recentFiles.menu());
    dateiMenu.add(openLink);
    dateiMenu.add(speichern);
    dateiMenu.add(speichernUnter);
    dateiMenu.add(exportAsPDF);
    dateiMenu.add(exportAsGraphviz);
    dateiMenu.addSeparator();
    dateiMenu.add(metaTags);
    dateiMenu.add(aliases);
    dateiMenu.add(settings);
    dateiMenu.add(exit);
    return dateiMenu;
  }

  private static Icon icon(String svgPath) {
    return IconReader.readSvgIcon(svgPath, SpecmanIcons.SIZE_SMALL);
  }

  public void addRecentFile(File file) {
    recentFiles.add(file);
  }

}
