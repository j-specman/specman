package classman.app;

import common.input.UiInputConventions;

import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/** The menu bar of the main window. Its File menu has what the user needs to get to a model: open one, open one of the
 * last ones, save, and leave. */
class ClassmanMenuBar extends JMenuBar {
  private final JMenu recentMenu = new JMenu(AppTexts.OPEN_RECENT);
  private final JMenuItem saveItem = new JMenuItem(AppTexts.SAVE);
  private final RecentModelFiles recentFiles;
  private final Consumer<Path> openRecentAction;

  /**
   * @param openAction is run when the user wants to choose a model file to open
   * @param openRecentAction is run with the file when the user chooses one of the last ones
   * @param saveAction is run when the user wants to write the model to its file
   * @param exitAction is run when the user wants to leave Classman
   */
  ClassmanMenuBar(RecentModelFiles recentFiles, Runnable openAction, Consumer<Path> openRecentAction,
                  Runnable saveAction, Runnable exitAction) {
    this.recentFiles = recentFiles;
    this.openRecentAction = openRecentAction;
    JMenu file = new JMenu(AppTexts.GROUP_FILE);
    file.add(item(AppTexts.OPEN, UiInputConventions.menuShortcut(KeyEvent.VK_O), openAction));
    file.add(recentMenu);
    saveItem.setAccelerator(UiInputConventions.menuShortcut(KeyEvent.VK_S));
    saveItem.addActionListener(e -> saveAction.run());
    saveItem.setEnabled(false);
    file.add(saveItem);
    file.addSeparator();
    file.add(item(AppTexts.EXIT, UiInputConventions.exitKeyStroke(), exitAction));
    add(file);
    recentFiles.whenChanged(this::showRecentFiles);
    showRecentFiles();
  }

  void showCanSave(boolean canSave) {
    saveItem.setEnabled(canSave);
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
