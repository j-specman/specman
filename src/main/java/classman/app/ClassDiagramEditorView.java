package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.classdiagram.editor.ClassDiagramEditorPanel;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.common.editor.EditorViewPort;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import java.awt.Point;
import java.util.Collection;
import java.util.function.Consumer;

/** A class diagram with its editor. The keys of the editor work only while the focus is in the editor, so that Delete
 * in the tree doesn't delete elements of the diagram. The editor shows what changes the source of the diagram, whoever
 * changes it. */
class ClassDiagramEditorView extends DiagramView {
  private final StandaloneEditorHost host;
  private final ClassDiagramEditorPanel editor;

  /** @param showInModel shows the element with the ID in the explorer of the model
   * @throws ClassDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to an element which it doesn't have */
  ClassDiagramEditorView(ClassmanModel_LIMO model, Diagram_LIMO diagram, DiagramKinds kinds,
      ProfileStereotypes profile, Consumer<String> showInModel) throws ClassDiagramParseException {
    super(diagram, new FormLayout("fill:0px:grow", "fill:0px:grow"));
    host = new StandaloneEditorHost(model, diagram,
      new StereotypeTranslation(profile, kinds.classDiagram.stereotypeReferences()));
    host.whenShowingInModel(showInModel);
    try {
      editor = new ClassDiagramEditorPanel(host.source(), kinds.classDiagram.editorHost(host),
        JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
    }
    catch (ClassDiagramParseException | RuntimeException problem) {
      host.close();
      throw problem;
    }
    host.askBeforeDeleting(new DeletionDialog(this));
    host.whenSourceChanged(editor::reloadFromHost);
    host.whenLookChanged(editor::redrawFromHost);
    add(editor, CC.xy(1, 1));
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
  void showElement(AbstractElement_LIMO element) {
    boolean isSelected = element instanceof AbstractMember_LIMO member
      ? editor.showMemberWithId(member.classifier().id(), member.id())
      : editor.showElementWithId(element.id());
    if (isSelected) {
      SwingUtilities.invokeLater(editor::scrollToSelection);
    }
  }

  @Override
  void showClasses(Collection<String> classIds) {
    editor.selectBoxesWithIds(classIds);
    SwingUtilities.invokeLater(editor::scrollToSelection);
  }

  @Override
  void selectClasses(Collection<String> classIds) {
    editor.selectBoxesWithIds(classIds);
  }

  @Override
  Point diagramPointAt(Point screenPoint) {
    return isShowing() ? editor.diagramPointAt(screenPoint) : null;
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

  /** The editor shows changes of the source itself, see {@link StandaloneEditorHost}. */
  @Override
  void refresh() {
  }

  @Override
  void dispose() {
    host.close();
  }
}
