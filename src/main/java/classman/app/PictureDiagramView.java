package classman.app;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JScrollPane;

/** The picture of a diagram which can't be edited here, in a scroll pane: a form of diagram which has no editor in the
 * main window yet, or a source which the editor refuses, for which the picture shows the problem. */
class PictureDiagramView extends DiagramView {
  private final DiagramKinds kinds;
  private final DiagramCanvas canvas;

  PictureDiagramView(Diagram_LIMO diagram, DiagramKinds kinds) {
    super(diagram, new FormLayout("fill:0px:grow", "fill:0px:grow"));
    this.kinds = kinds;
    canvas = new DiagramCanvas(kinds.render(diagram.source.get()));
    add(new JScrollPane(canvas), CC.xy(1, 1));
  }

  @Override
  boolean adopt(ClassmanModel_LIMO model) {
    refresh();
    return true;
  }

  @Override
  void refresh() {
    canvas.setScene(kinds.render(diagram().source.get()));
  }
}
