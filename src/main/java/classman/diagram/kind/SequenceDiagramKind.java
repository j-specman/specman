package classman.diagram.kind;

import classman.diagram.common.editor.EditorHost;
import classman.diagram.common.editor.ElementIds;
import classman.diagram.common.model.v001.change.AbstractSourceMarks_V001;
import classman.diagram.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceStereotypeReferences_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.sequencediagram.editor.SequenceDiagramEditorWindow;
import classman.diagram.sequencediagram.editor.SequenceEditorHost;
import classman.diagram.sequencediagram.editor.SequenceEditorHostAdapter;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceActivationCompleter_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceSourceMarks_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceSourceRewriter_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.diagram.sequencediagram.render.LayoutProblems;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;

import java.awt.Component;
import java.security.SecureRandom;
import java.util.List;

/** The sequence diagram, beginning with sequencediagram. */
public final class SequenceDiagramKind implements DiagramKind {
  public static final String SEQUENCE_KIND = SequenceDiagramModel_V001.KEYWORD;

  private static final SequenceSourceMarks_V001 MARKS = new SequenceSourceMarks_V001();
  private static final SequenceStereotypeReferences_V001 REFERENCES = new SequenceStereotypeReferences_V001();

  private final ClassmanServices services;

  SequenceDiagramKind(ClassmanServices services) {
    this.services = services;
  }

  @Override
  public String keyword() {
    return SEQUENCE_KIND;
  }

  @Override
  public String emptySource() {
    return DiagramKind.emptySourceOf(SEQUENCE_KIND);
  }

  @Override
  public String problemOf(String source) {
    try {
      SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(source);
      if (model.elements.isEmpty()) {
        return services.text(ClassmanServices.EMPTY_DIAGRAM_KEY);
      }
      SequenceDiagramLayout layout = renderer().laidOut(model);
      List<String> problems = LayoutProblems.of(layout);
      return problems.isEmpty() ? null : String.join("\n", problems);
    }
    catch (SequenceDiagramParseException | IllegalArgumentException problem) {
      return problem.getMessage();
    }
  }

  /** Completes the activations and the names of the activations of the message ends which the source leaves out, see {@link
   * SequenceActivationCompleter_V001}. The source is only written anew if something was missing. */
  @Override
  public String sanitized(String source) {
    try {
      SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(source);
      SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();
      String before = serializer.serialize(model);
      new SequenceActivationCompleter_V001(new ElementIds(new SecureRandom())).complete(model);
      String after = serializer.serialize(model);
      return after.equals(before) ? source : after;
    }
    catch (SequenceDiagramParseException problem) {
      return source;
    }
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
      SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(source);
      return new DiagramHeader(model.id, model.name);
    }
    catch (SequenceDiagramParseException problem) {
      throw new IllegalArgumentException(problem.getMessage(), problem);
    }
  }

  @Override
  public String withHeader(String source, String id, String name) {
    return new SequenceSourceRewriter_V001().rewritten(source, model -> {
      model.id = id;
      if (name != null) {
        model.name = name;
      }
    });
  }

  @Override
  public boolean openEditor(Component owner, String source, EditorHost host) {
    try {
      new SequenceDiagramEditorWindow(owner, source, editorHost(host)).setVisible(true);
      return true;
    }
    catch (SequenceDiagramParseException | IllegalArgumentException problem) {
      return false;
    }
  }

  /** @return the renderer with what the application knows about change sets and language */
  public SequenceDiagramRenderer renderer() {
    return new SequenceDiagramRenderer(services.changeColors(),
      services.text(ClassmanServices.SEQUENCE_RENDER_ERROR_KEY), services.stereotypes());
  }

  /** @return the host which the sequence diagram editor needs, made from the general one */
  public SequenceEditorHost editorHost(EditorHost host) {
    return new SequenceEditorHostAdapter(host, renderer().withLinkTargets(host::knowsDiagram), services::changeSets, services::stereotypeConfigs, services::stereotypeConfigsFor,
      services::tagKeysOf);
  }
}
