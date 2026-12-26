package classman.app;

import common.input.WindowClosingListener;

import javax.swing.Box;
import javax.swing.JFrame;
import javax.swing.JMenuBar;
import java.awt.Component;

/** A diagram in a window of its own. A small button in the title bar puts it back into the tabs of the main window,
 * where FlatLaf embeds the menu bar into the title bar (Windows 10 and 11); elsewhere the button is on a bar of its own
 * above the diagram. Closing the window closes the diagram. */
class DetachedDiagramWindow extends JFrame {
  private static final String DOCK_ICON = "images/svg/material/back_to_main.svg";
  private static final int WIDTH = 760;
  private static final int HEIGHT = 560;

  /** @param near the component whose window the new one is placed over
   * @param onDock called when the user wants the diagram back in the main window
   * @param onClose called when the user closes the window */
  DetachedDiagramWindow(DiagramView view, Component near, Runnable onDock, Runnable onClose) {
    super(view.title());
    setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
    addWindowListener(new WindowClosingListener(onClose));
    setJMenuBar(dockBar(onDock));
    setContentPane(view);
    setSize(WIDTH, HEIGHT);
    setLocationRelativeTo(near);
  }

  void showTitle(String title) {
    setTitle(title);
  }

  private static JMenuBar dockBar(Runnable onDock) {
    JMenuBar bar = new JMenuBar();
    bar.add(Box.createHorizontalGlue());
    bar.add(new SmallIconButton(DOCK_ICON, AppTexts.DOCK_DIAGRAM, onDock));
    return bar;
  }
}
