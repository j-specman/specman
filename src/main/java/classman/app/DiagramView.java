package classman.app;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.Diagram_LIMO;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** The picture of one diagram of the model, in a scroll pane. It only shows the diagram for now. */
class DiagramView extends JPanel {
  private final Diagram_LIMO diagram;
  private final DiagramKinds kinds;
  private final DiagramCanvas canvas;

  DiagramView(Diagram_LIMO diagram, DiagramKinds kinds) {
    super(new FormLayout("fill:0px:grow", "fill:0px:grow"));
    this.diagram = diagram;
    this.kinds = kinds;
    canvas = new DiagramCanvas(kinds.render(diagram.source.get()));
    add(new JScrollPane(canvas), CC.xy(1, 1));
  }

  Diagram_LIMO diagram() {
    return diagram;
  }

  String title() {
    return diagram.name.get();
  }

  /** Draws the diagram again, after its source has changed. */
  void refresh() {
    canvas.setScene(kinds.render(diagram.source.get()));
  }
}
