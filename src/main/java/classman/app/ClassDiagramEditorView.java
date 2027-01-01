package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.classdiagram.editor.ClassDiagramEditorPanel;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import java.awt.Point;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/** A class diagram with its editor. */
class ClassDiagramEditorView extends EditorDiagramView<ClassDiagramEditorPanel> {
  private final DiagramRenderer renderer;

  /** @param showInModel shows the element with the ID in the explorer of the model
   * @throws ClassDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to an element which it doesn't have */
  static ClassDiagramEditorView create(ClassmanModel_LIMO model, Diagram_LIMO diagram, DiagramKinds kinds,
      ProfileStereotypes profile, Consumer<String> showInModel) throws ClassDiagramParseException {
    StandaloneClassHost host = new StandaloneClassHost(model, diagram,
      new StereotypeTranslation(profile, kinds.classDiagram.stereotypeReferences()));
    host.whenShowingInModel(showInModel);
    try {
      return new ClassDiagramEditorView(diagram, host, new ClassDiagramEditorPanel(host.source(),
        kinds.classDiagram.editorHost(host), JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT),
        kinds.classDiagram.renderer());
    }
    catch (ClassDiagramParseException | RuntimeException problem) {
      host.close();
      throw problem;
    }
  }

  private ClassDiagramEditorView(Diagram_LIMO diagram, StandaloneClassHost host, ClassDiagramEditorPanel editor,
      DiagramRenderer renderer) {
    super(diagram, host, editor);
    this.renderer = renderer;
    host.askBeforeDeleting(new DeletionDialog(this));
  }

  @Override
  void showElement(AbstractElement_LIMO element) {
    boolean isSelected;
    if (element instanceof AbstractMember_LIMO member) {
      isSelected = editor().showMemberWithId(member.classifier().id(), member.id());
    }
    else if (element instanceof Diagram_LIMO) {
      isSelected = editor().showLinksToDiagram(element.id());
    }
    else {
      isSelected = editor().showElementWithId(element.id());
    }
    if (isSelected) {
      SwingUtilities.invokeLater(editor()::scrollToSelection);
    }
  }

  @Override
  void showUsersOf(Stereotype_LIMO stereotype) {
    Collection<String> classIds = new WhereUsed(host().model()).classesWith(stereotype, diagram().source.get())
      .stream().map(Classifier_LIMO::id).toList();
    editor().selectBoxesWithIds(classIds);
    SwingUtilities.invokeLater(editor()::scrollToSelection);
  }

  @Override
  boolean dropClasses(List<Classifier_LIMO> classes, Point screenPoint) {
    Point inDiagram = isShowing() ? editor().diagramPointAt(screenPoint) : null;
    if (inDiagram == null) {
      return false;
    }
    List<Classifier_LIMO> placed = new ClassPlacement(host().model(), renderer).place(diagram(), classes, inDiagram);
    editor().selectBoxesWithIds(placed.stream().map(Classifier_LIMO::id).toList());
    return true;
  }

  @Override
  boolean dropRelation(Relation_LIMO relation, Point screenPoint) {
    Point inDiagram = isShowing() ? editor().diagramPointAt(screenPoint) : null;
    if (inDiagram == null) {
      return false;
    }
    List<Classifier_LIMO> placed = new ClassPlacement(host().model(), renderer).placeRelation(diagram(), relation,
      inDiagram);
    if (placed.isEmpty()) {
      editor().showElementWithId(relation.id());
    }
    else {
      editor().selectBoxesWithIds(placed.stream().map(Classifier_LIMO::id).toList());
    }
    return true;
  }
}
