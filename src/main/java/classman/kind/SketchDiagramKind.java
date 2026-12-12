package classman.kind;

import classman.common.editor.EditorHost;
import classman.common.model.v001.change.AbstractSourceMarks_V001;
import classman.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.common.render.Scene;
import classman.sketchdiagram.editor.SketchDiagramEditorWindow;
import classman.sketchdiagram.editor.SketchEditorHost;
import classman.sketchdiagram.editor.SketchEditorHostAdapter;
import classman.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.sketchdiagram.model.v001.change.SketchSourceMarks_V001;
import classman.sketchdiagram.model.v001.change.SketchStereotypeReferences_V001;
import classman.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.sketchdiagram.render.SketchDiagramRenderer;

import java.awt.Component;

/** The sketch diagram, beginning with sketchdiagram. */
public final class SketchDiagramKind implements DiagramKind {
  public static final String KEYWORD = "sketchdiagram";

  private static final SketchSourceMarks_V001 MARKS = new SketchSourceMarks_V001();
  private static final SketchStereotypeReferences_V001 REFERENCES = new SketchStereotypeReferences_V001();

  private final ClassmanServices services;

  SketchDiagramKind(ClassmanServices services) {
    this.services = services;
  }

  @Override
  public String keyword() {
    return KEYWORD;
  }

  @Override
  public String emptySource() {
    return DiagramKind.emptySourceOf(KEYWORD);
  }

  @Override
  public String problemOf(String source) {
    try {
      SketchDiagramModel_V001 model = new SketchDiagramParser_V001().parse(source);
      if (model.elements.isEmpty()) {
        return services.text(ClassmanServices.EMPTY_DIAGRAM_KEY);
      }
      renderer().layout(model);
      return null;
    }
    catch (SketchDiagramParseException | IllegalArgumentException problem) {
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
      SketchDiagramModel_V001 model = new SketchDiagramParser_V001().parse(source);
      return new DiagramHeader(model.id, model.name);
    }
    catch (SketchDiagramParseException problem) {
      throw new IllegalArgumentException(problem.getMessage(), problem);
    }
  }

  @Override
  public boolean openEditor(Component owner, String source, EditorHost host) {
    try {
      new SketchDiagramEditorWindow(owner, source, editorHost(host)).setVisible(true);
      return true;
    }
    catch (SketchDiagramParseException | IllegalArgumentException problem) {
      return false;
    }
  }

  /** @return the renderer with what the application knows about change sets and language */
  public SketchDiagramRenderer renderer() {
    return new SketchDiagramRenderer(services.changeColors(),
      services.text(ClassmanServices.SKETCH_RENDER_ERROR_KEY));
  }

  /** @return the host which the sketch diagram editor needs, made from the general one */
  public SketchEditorHost editorHost(EditorHost host) {
    return new SketchEditorHostAdapter(host, renderer(), services::changeSets);
  }
}
