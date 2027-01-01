package classman.app;

import classman.diagram.common.editor.EditorViewPort;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.JPanel;
import java.awt.LayoutManager;
import java.awt.Point;
import java.util.List;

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

  /** Puts the classes into the diagram at the point on the screen and selects them there, for a view which has an editor
   * that takes classes from the model: a class diagram shows them as boxes, a sequence diagram as lifelines. Nothing
   * happens if the point is not on the diagram, or the view can't take classes.
   * @return whether the point is on the diagram and the view took the classes */
  boolean dropClasses(List<Classifier_LIMO> classes, Point screenPoint) {
    return false;
  }

  /** Puts a link to each of the diagrams into the diagram at the point on the screen and selects it there, for a view
   * which has an editor that holds links. Nothing happens if the point is not on the diagram, or the view can't hold
   * links.
   * @return whether the point is on the diagram and the view took the links */
  boolean dropDiagrams(List<Diagram_LIMO> diagrams, Point screenPoint) {
    return false;
  }

  /** Puts the relation into the diagram with the classes at its ends which the diagram doesn't have yet, at the point on
   * the screen, and selects them there, for a view which shows relations. Nothing happens if the point is not on the
   * diagram, or the view can't show relations.
   * @return whether the point is on the diagram and the view took the relation */
  boolean dropRelation(Relation_LIMO relation, Point screenPoint) {
    return false;
  }

  /** Selects the element of the model in the diagram and shows it, for a view which has an editor. Nothing happens if
   * the diagram doesn't have the element. */
  void showElement(AbstractElement_LIMO element) {
  }

  /** Selects the elements of the diagram which have the stereotype together and shows them, for a view which has an editor.
   * Nothing happens if the diagram has none. */
  void showUsersOf(Stereotype_LIMO stereotype) {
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
