package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.editor.EditorKeys;
import classman.diagram.common.editor.WindowPlacement;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;

/** The window in which a sequence diagram is edited for Specman. It is modal: While it is open the rest of the
 * application can't be operated, so nothing else changes the diagram. Esc and closing the window leave the editor, every
 * operation has already been reported to the host when it was completed. */
public class SequenceDiagramEditorWindow extends JDialog {
  private final SequenceDiagramEditorPanel panel;

  /** @throws SequenceDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to a lifeline which it doesn't have */
  public SequenceDiagramEditorWindow(Component owner, String source, SequenceEditorHost host)
      throws SequenceDiagramParseException {
    super(SwingUtilities.getWindowAncestor(owner), ModalityType.APPLICATION_MODAL);
    setIconImages(EditorIcons.logoImages());
    panel = new SequenceDiagramEditorPanel(source, host, JComponent.WHEN_IN_FOCUSED_WINDOW);
    setTitle(panel.title());
    getContentPane().add(panel, BorderLayout.CENTER);

    pack();
    setSize(Math.max(WindowPlacement.MIN_EDITOR_WIDTH, getWidth()),
      Math.max(WindowPlacement.MIN_EDITOR_HEIGHT, getHeight()));
    EditorKeys keys = new EditorKeys(getRootPane(), () -> false, () -> { });
    keys.bindEscape(this::escape);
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
