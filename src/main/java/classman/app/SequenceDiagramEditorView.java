package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.editor.HostClass;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.kind.DiagramKinds;
import classman.diagram.sequencediagram.editor.SequenceDiagramEditorPanel;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.StereotypeReference_V001;

import javax.swing.JComponent;
import java.awt.Point;
import java.util.List;
import java.util.function.Consumer;

/** A sequence diagram with its editor. */
class SequenceDiagramEditorView extends EditorDiagramView<SequenceDiagramEditorPanel> {
  /** @param showInModel shows the element with the ID in the explorer of the model
   * @throws SequenceDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to a lifeline which it doesn't have */
  static SequenceDiagramEditorView create(ClassmanModel_LIMO model, Diagram_LIMO diagram, DiagramKinds kinds,
      ProfileStereotypes profile, Consumer<String> showInModel) throws SequenceDiagramParseException {
    StandaloneSequenceHost host = new StandaloneSequenceHost(model, diagram,
      new StereotypeTranslation(profile, kinds.sequenceDiagram.stereotypeReferences()));
    host.whenShowingInModel(showInModel);
    try {
      return new SequenceDiagramEditorView(diagram, host, new SequenceDiagramEditorPanel(host.source(),
        kinds.sequenceDiagram.editorHost(host), JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT));
    }
    catch (SequenceDiagramParseException | RuntimeException problem) {
      host.close();
      throw problem;
    }
  }

  private SequenceDiagramEditorView(Diagram_LIMO diagram, StandaloneSequenceHost host,
      SequenceDiagramEditorPanel editor) {
    super(diagram, host, editor);
  }

  @Override
  void showElement(AbstractElement_LIMO element) {
    if (element instanceof Classifier_LIMO) {
      editor().showLifelinesOfType(element.id());
    }
    else if (element instanceof Diagram_LIMO) {
      editor().showLinksToDiagram(element.id());
    }
  }

  @Override
  void showUsersOf(Stereotype_LIMO stereotype) {
    editor().showUsersOfStereotype(StereotypeReference_V001.textOf(stereotype.name.get()));
  }

  @Override
  boolean dropClasses(List<Classifier_LIMO> classes, Point screenPoint) {
    List<HostClass> hostClasses = classes.stream().map(classifier -> new HostClass(classifier.id(),
      classifier.name.get())).toList();
    return isShowing() && editor().dropClasses(hostClasses, screenPoint);
  }
}
