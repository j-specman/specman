package classman.diagram.kind;

import classman.diagram.classdiagram.editor.ClassDiagramEditorWindow;
import classman.diagram.classdiagram.editor.ClassEditorHost;
import classman.diagram.classdiagram.editor.ClassEditorHostAdapter;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.change.SourceMarks_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.common.editor.EditorHost;
import classman.diagram.common.model.v001.change.AbstractSourceMarks_V001;
import classman.diagram.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.diagram.classdiagram.model.v001.change.StereotypeReferences_V001;
import classman.diagram.common.render.Scene;

import java.awt.Component;

/** The class diagram, beginning with classdiagram. */
public final class ClassDiagramKind implements DiagramKind {
  public static final String CLASS_KIND = ClassDiagramModel_V001.KEYWORD;

  private static final SourceMarks_V001 MARKS = new SourceMarks_V001();
  private static final StereotypeReferences_V001 REFERENCES = new StereotypeReferences_V001();

  private final ClassmanServices services;

  ClassDiagramKind(ClassmanServices services) {
    this.services = services;
  }

  @Override
  public String keyword() {
    return CLASS_KIND;
  }

  @Override
  public String emptySource() {
    return DiagramKind.emptySourceOf(CLASS_KIND);
  }

  @Override
  public String problemOf(String source) {
    try {
      ClassDiagramModel_V001 model = new ClassDiagramParser_V001().parse(source);
      if (model.elements.isEmpty()) {
        return services.text(ClassmanServices.EMPTY_DIAGRAM_KEY);
      }
      renderer().layout(model);
      return null;
    }
    catch (ClassDiagramParseException | IllegalArgumentException problem) {
      return problem.getMessage();
    }
  }

  @Override
  public String sanitized(String source) {
    return source;
  }

  @Override
  public Scene render(String source) {
    return renderer().render(source);
  }

  @Override
  public AbstractSourceMarks_V001<?> sourceMarks() {
    return MARKS;
  }

  @Override
  public AbstractStereotypeReferences_V001<?> stereotypeReferences() {
    return REFERENCES;
  }

  @Override
  public DiagramHeader headerOf(String source) {
    try {
      ClassDiagramModel_V001 model = new ClassDiagramParser_V001().parse(source);
      return new DiagramHeader(model.id, model.name);
    }
    catch (ClassDiagramParseException problem) {
      throw new IllegalArgumentException(problem.getMessage(), problem);
    }
  }

  @Override
  public String withHeader(String source, String id, String name) {
    return new SourceRewriter_V001().rewritten(source, model -> {
      model.id = id;
      if (name != null) {
        model.name = name;
      }
    });
  }

  @Override
  public boolean openEditor(Component owner, String source, EditorHost host) {
    try {
      new ClassDiagramEditorWindow(owner, source, editorHost(host)).setVisible(true);
      return true;
    }
    catch (ClassDiagramParseException | IllegalArgumentException problem) {
      return false;
    }
  }

  /** @return the renderer with what the application knows about change sets, stereotypes and language */
  public DiagramRenderer renderer() {
    return new DiagramRenderer(services.changeColors(), services.stereotypes(),
      services.text(ClassmanServices.CLASS_RENDER_ERROR_KEY));
  }

  /** @return the host which the class diagram editor needs, made from the general one */
  public ClassEditorHost editorHost(EditorHost host) {
    return new ClassEditorHostAdapter(host, renderer().withLinkTargets(host::knowsDiagram), services::changeSets, services::stereotypeConfigs, services::stereotypeConfigsFor,
      services::tagKeysOf);
  }
}
