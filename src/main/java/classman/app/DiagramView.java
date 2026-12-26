package classman.app;

import classman.model.live.Diagram_LIMO;

import javax.swing.JPanel;
import java.awt.LayoutManager;

/** One diagram of the model, as it is shown in a tab or in a window of its own. */
abstract class DiagramView extends JPanel {
  private final Diagram_LIMO diagram;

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

  /** Shows the diagram anew, after its source has changed. */
  abstract void refresh();

  /** Called when the view is closed for good. */
  void dispose() {
  }
}
