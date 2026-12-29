package classman.app;

import classman.diagram.common.editor.EditorViewPort;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.JPanel;
import java.awt.LayoutManager;
import java.awt.Point;
import java.util.Collection;

/** One diagram of the model, as it is shown in a tab or in a window of its own. */
abstract class DiagramView extends JPanel {
  private Diagram_LIMO diagram;

  DiagramView(Diagram_LIMO diagram, LayoutManager layout) {
    super(layout);
    this.diagram = diagram;
  }

  Diagram_LIMO diagram() {
    return diagram;
  }

  String title() {
    return diagram.name.get();
  }

  /** @return the zoom and the part in view, null for a view which has none to keep */
  EditorViewPort viewPort() {
    return null;
  }

  /** Zooms and scrolls as it was saved from a view of the same diagram. Does nothing for a view without view port. */
  void showViewPort(EditorViewPort viewPort) {
  }

  /** @return the point of the diagram which is at the point on the screen, null for a view which isn't showing, has no
   * diagram to drop something on, or doesn't show that point of the diagram */
  Point diagramPointAt(Point screenPoint) {
    return null;
  }

  /** Selects the element of the model in the diagram and shows it, for a view which has an editor. Nothing happens if
   * the diagram doesn't have the element. */
  void showElement(AbstractElement_LIMO element) {
  }

  /** Selects the elements of the diagram which have the stereotype together and shows them, for a view which has an editor.
   * Nothing happens if the diagram has none. */
  void showUsersOf(Stereotype_LIMO stereotype) {
  }

  /** Selects the classes with the IDs in the diagram, for a view which has an editor. */
  void selectClasses(Collection<String> classIds) {
  }

  /** Shows the same diagram, which the model that has replaced the one before has. Nothing is closed or opened for
   * that, so that the user sees no more than what has changed.
   * @return false if this view can't show the diagram any more, because of what its source says now: it needs
   * another view then */
  final boolean rebind(ClassmanModel_LIMO model, Diagram_LIMO newDiagram) {
    diagram = newDiagram;
    return adopt(model);
  }

  /** Shows the diagram in {@link #diagram()}, which has been replaced by one of the same ID.
   * @return false if this view can't show it */
  abstract boolean adopt(ClassmanModel_LIMO model);

  /** Shows the diagram anew, after its source has changed. */
  abstract void refresh();

  /** Called when the view is closed for good. */
  void dispose() {
  }
}
