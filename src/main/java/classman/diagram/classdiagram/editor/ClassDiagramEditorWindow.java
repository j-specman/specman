package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.editor.EditorKeys;
import classman.diagram.common.editor.WindowPlacement;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;

/** The window in which a class diagram is edited for Specman. It is modal: While it is open the rest of the
 * application can't be operated, so nothing else changes the diagram. Esc and closing the window leave the editor,
 * every operation has already been reported to the host when it was completed. */
public class ClassDiagramEditorWindow extends JDialog {
  private final ClassDiagramEditorPanel panel;

  /** @throws ClassDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to an element which it doesn't have */
  public ClassDiagramEditorWindow(Component owner, String source, ClassEditorHost host) throws ClassDiagramParseException {
    super(SwingUtilities.getWindowAncestor(owner), ModalityType.APPLICATION_MODAL);
    setIconImages(EditorIcons.logoImages());
    panel = new ClassDiagramEditorPanel(source, host, JComponent.WHEN_IN_FOCUSED_WINDOW);
    setTitle(panel.title());
    getContentPane().add(panel, BorderLayout.CENTER);

    pack();
    setSize(Math.max(WindowPlacement.MIN_EDITOR_WIDTH, getWidth()),
      Math.max(WindowPlacement.MIN_EDITOR_HEIGHT, getHeight()));
    EditorKeys keys = new EditorKeys(getRootPane(), panel::isTextTyped, () -> { });
    keys.bindEscape(this::escape);
    keys.bindUndoRedo(panel::undo, panel::redo);
    panel.rememberWhenClosing(this);
    WindowPlacement.placeNear(this, owner, panel.scrollPane());
  }

  @Override
  public void dispose() {
    panel.remember();
    super.dispose();
  }

  /** Esc takes back what the panel can take back, and leaves the editor if there is nothing left. */
  private void escape() {
    if (!panel.escape()) {
      dispose();
    }
  }
}
