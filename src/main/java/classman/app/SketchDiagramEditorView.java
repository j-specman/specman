package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.kind.DiagramKinds;
import classman.diagram.sketchdiagram.editor.SketchDiagramEditorPanel;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.JComponent;
import java.util.function.Consumer;

/** A sketch diagram with its editor. */
class SketchDiagramEditorView extends EditorDiagramView<SketchDiagramEditorPanel> {
  /** @param showInModel shows the element with the ID in the explorer of the model
   * @throws SketchDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram has an ID twice, or a line glued to something which is not there */
  static SketchDiagramEditorView create(ClassmanModel_LIMO model, Diagram_LIMO diagram, DiagramKinds kinds,
      ProfileStereotypes profile, Consumer<String> showInModel) throws SketchDiagramParseException {
    StandaloneSketchHost host = new StandaloneSketchHost(model, diagram,
      new StereotypeTranslation(profile, kinds.sketchDiagram.stereotypeReferences()));
    host.whenShowingInModel(showInModel);
    try {
      return new SketchDiagramEditorView(diagram, host, new SketchDiagramEditorPanel(host.source(),
        kinds.sketchDiagram.editorHost(host), JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT));
    }
    catch (SketchDiagramParseException | RuntimeException problem) {
      host.close();
      throw problem;
    }
  }

  private SketchDiagramEditorView(Diagram_LIMO diagram, StandaloneSketchHost host, SketchDiagramEditorPanel editor) {
    super(diagram, host, editor);
  }

  @Override
  void showElement(AbstractElement_LIMO element) {
    if (element instanceof Diagram_LIMO) {
      editor().showLinksToDiagram(element.id());
    }
  }

  @Override
  void showUsersOf(Stereotype_LIMO stereotype) {
    editor().showIconsOfStereotype(stereotype.name.get());
  }
}
