package classman.app;

import common.graphics.SvgIcons;
import common.graphics.ToolbarIcons;
import common.input.UiInputConventions;

import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/** The menu bar of the main window. Its File menu has what the user needs to get to a model: start one, open one, open one
 * of the last ones, save, save under another name, and leave. Settings is still without a function. The Edit menu offers
 * undo and redo and the Help menu the About dialog, as the same actions as the ribbon bar where it has them. */
class ClassmanMenuBar extends JMenuBar {
  private final JMenu recentMenu = new JMenu(AppTexts.OPEN_RECENT);
  private final RecentModelFiles recentFiles;
  private final Consumer<Path> openRecentAction;

  ClassmanMenuBar(RecentModelFiles recentFiles, FileActions files, MainWindowActions actions) {
    this.recentFiles = recentFiles;
    this.openRecentAction = files.openRecent;
    JMenu file = new JMenu(AppTexts.GROUP_FILE);
    file.add(item(AppTexts.NEW_MODEL, ToolbarIcons.FILE_NEW, UiInputConventions.menuShortcut(KeyEvent.VK_N),
      files.newModel));
    file.add(item(AppTexts.OPEN, ToolbarIcons.FILE_OPEN, UiInputConventions.menuShortcut(KeyEvent.VK_O), files.open));
    file.add(recentMenu);
    file.add(item(AppTexts.SAVE, ToolbarIcons.FILE_SAVE, UiInputConventions.menuShortcut(KeyEvent.VK_S), files.save));
    file.add(item(AppTexts.SAVE_AS, ToolbarIcons.FILE_SAVE_AS,
      UiInputConventions.menuShortcut(KeyEvent.VK_S, InputEvent.SHIFT_DOWN_MASK), files.saveAs));
    file.addSeparator();
    JMenuItem settings = item(AppTexts.SETTINGS, ToolbarIcons.SETTINGS, UiInputConventions.settingsKeyStroke(), () -> { });
    settings.setEnabled(false);
    file.add(settings);
    file.add(item(AppTexts.EXIT, ToolbarIcons.EXIT, UiInputConventions.exitKeyStroke(), files.exit));
    add(file);

    JMenu edit = new JMenu(AppTexts.GROUP_EDIT);
    edit.add(new JMenuItem(actions.undo));
    edit.add(new JMenuItem(actions.redo));
    add(edit);

    JMenu help = new JMenu(AppTexts.HELP);
    help.add(new JMenuItem(actions.about));
    add(help);

    recentFiles.whenChanged(this::showRecentFiles);
    showRecentFiles();
  }

  private void showRecentFiles() {
    recentMenu.removeAll();
    List<Path> files = recentFiles.existing();
    for (Path file : files) {
      JMenuItem item = new JMenuItem(file.getFileName().toString());
      item.setToolTipText(file.toString());
      item.addActionListener(e -> openRecentAction.accept(file));
      recentMenu.add(item);
    }
    recentMenu.setEnabled(!files.isEmpty());
  }

  private static JMenuItem item(String text, String iconPath, KeyStroke accelerator, Runnable action) {
    JMenuItem item = new JMenuItem(text, SvgIcons.read(iconPath, ToolbarIcons.SIZE_SMALL));
    item.setAccelerator(accelerator);
    item.addActionListener(e -> action.run());
    return item;
  }
}
