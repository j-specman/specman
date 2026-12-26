package classman.app;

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
 * of the last ones, save, save under another name, and leave. */
class ClassmanMenuBar extends JMenuBar {
  private final JMenu recentMenu = new JMenu(AppTexts.OPEN_RECENT);
  private final RecentModelFiles recentFiles;
  private final Consumer<Path> openRecentAction;

  ClassmanMenuBar(RecentModelFiles recentFiles, FileActions files) {
    this.recentFiles = recentFiles;
    this.openRecentAction = files.openRecent;
    JMenu file = new JMenu(AppTexts.GROUP_FILE);
    file.add(item(AppTexts.NEW_MODEL, UiInputConventions.menuShortcut(KeyEvent.VK_N), files.newModel));
    file.add(item(AppTexts.OPEN, UiInputConventions.menuShortcut(KeyEvent.VK_O), files.open));
    file.add(recentMenu);
    file.add(item(AppTexts.SAVE, UiInputConventions.menuShortcut(KeyEvent.VK_S), files.save));
    file.add(item(AppTexts.SAVE_AS, UiInputConventions.menuShortcut(KeyEvent.VK_S, InputEvent.SHIFT_DOWN_MASK),
      files.saveAs));
    file.addSeparator();
    file.add(item(AppTexts.EXIT, UiInputConventions.exitKeyStroke(), files.exit));
    add(file);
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

  private static JMenuItem item(String text, KeyStroke accelerator, Runnable action) {
    JMenuItem item = new JMenuItem(text);
    item.setAccelerator(accelerator);
    item.addActionListener(e -> action.run());
    return item;
  }
}
