package classman.app;

import classman.diagram.common.editor.EditorViewPort;
import classman.diagram.common.editor.EmbeddedDiagramEditor;
import classman.diagram.common.editor.HostDiagram;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JComponent;
import java.awt.Point;
import java.util.List;

/** A diagram with its editor, whatever the form of the diagram. The keys of the editor work only while the focus is in
 * the editor, so that Delete in the tree doesn't delete elements of the diagram. The editor shows what changes the
 * source of the diagram, whoever changes it, see {@link StandaloneHost}.
 * @param <P> the editor panel of the form of diagram */
abstract class EditorDiagramView<P extends JComponent & EmbeddedDiagramEditor> extends DiagramView {
  private final StandaloneHost host;
  private final P editor;

  EditorDiagramView(Diagram_LIMO diagram, StandaloneHost host, P editor) {
    super(diagram, new FormLayout("fill:0px:grow", "fill:0px:grow"));
    this.host = host;
    this.editor = editor;
    host.whenSourceChanged(editor::reloadFromHost);
    host.whenLookChanged(editor::redrawFromHost);
    add(editor, CC.xy(1, 1));
  }

  P editor() {
    return editor;
  }

  StandaloneHost host() {
    return host;
  }

  @Override
  EditorViewPort viewPort() {
    return editor.viewPort();
  }

  @Override
  void showViewPort(EditorViewPort viewPort) {
    editor.showViewPort(viewPort);
  }

  @Override
  boolean adopt(ClassmanModel_LIMO model) {
    host.rebindTo(model, diagram());
    try {
      editor.redrawFromHost();
      return true;
    }
    catch (RuntimeException refused) {
      return false;
    }
  }

  @Override
  boolean dropDiagrams(List<Diagram_LIMO> diagrams, Point screenPoint) {
    List<HostDiagram> hostDiagrams = diagrams.stream()
      .map(each -> new HostDiagram(each.id(), each.name.get(), each.kind())).toList();
    return isShowing() && editor.dropDiagrams(hostDiagrams, screenPoint);
  }

  /** The editor shows changes of the source itself, see {@link StandaloneHost}. */
  @Override
  void refresh() {
  }

  @Override
  void dispose() {
    host.close();
  }
}
