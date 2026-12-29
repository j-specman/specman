package classman.cli.sanitize;

import classman.app.ModelFileText;
import classman.diagram.kind.ClassDiagramKind;
import classman.diagram.kind.DiagramHeader;
import classman.diagram.kind.DiagramKinds;
import classman.diagram.kind.SequenceDiagramKind;
import classman.diagram.kind.SketchDiagramKind;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;

import java.util.List;

/** What a model file says about a diagram twice, in the envelope and in the content, has to agree, and the content has to be
 * a diagram of the kind which the envelope names. A content which can't be read, or which is of another kind, is a problem,
 * which is reported with the address of the diagram. The ID and the name of the envelope are the ones that count, the content
 * is brought to them.
 * <p>
 * A class diagram, a sequence diagram and a sketch diagram also have to agree with the model: what they name there by ID, a class, a
 * relation or a stereotype, has to be in the model, or it is a problem. What the model says about those, the diagram takes
 * from it when the file is written, and each such difference is noted as a change. */
final class DiagramChecks {
  private final DiagramKinds kinds;
  private final ClassmanModel_LIMO model;
  private final ClassDiagramModelCheck classDiagrams;
  private final SequenceDiagramModelCheck sequenceDiagrams;
  private final SketchDiagramModelCheck sketchDiagrams;

  DiagramChecks(DiagramKinds kinds, ClassmanModel_LIMO model) {
    this.kinds = kinds;
    this.model = model;
    this.classDiagrams = new ClassDiagramModelCheck(model);
    this.sequenceDiagrams = new SequenceDiagramModelCheck(model);
    this.sketchDiagrams = new SketchDiagramModelCheck(model);
  }

  /** @return how the user finds the diagram in the file */
  static String addressOf(Diagram_LIMO diagram) {
    return "diagram \"" + diagram.name.get() + "\" (" + diagram.id() + ")";
  }

  /** Checks the diagram, and brings its content to the ID and the name of the envelope. Those are the changes which are
   * noted, the problems are the ones which nobody can repair without knowing what was meant. */
  void check(Diagram_LIMO diagram, List<String> problems, List<String> changes) {
    String source = diagram.source.get();
    String problem = kinds.problemOf(source);
    if (problem != null) {
      problems.add(addressOf(diagram) + ": " + problem);
      return;
    }
    String keyword = kinds.kindOf(source).keyword();
    if (!keyword.equals(diagram.kind())) {
      problems.add(addressOf(diagram) + ": the envelope says " + diagram.kind() + ", but the content is a " + keyword);
      return;
    }
    bringToEnvelope(diagram, source, changes);
    for (String modelProblem : modelProblemsOf(diagram)) {
      problems.add(addressOf(diagram) + ": " + modelProblem);
    }
  }

  /** Notes what the model changes in the diagram when the file is written. A change which none of the entries tells is
   * noted for the diagram as a whole, so that no change goes unreported. */
  void noteUpdatesFromModel(Diagram_LIMO diagram, List<String> changes) {
    String source = diagram.source.get();
    List<String> items = modelChangesOf(diagram);
    for (String item : items) {
      changes.add(addressOf(diagram) + ": " + item);
    }
    if (items.isEmpty() && !ModelFileText.diagramTextOf(model, diagram).equals(source)) {
      changes.add(addressOf(diagram) + ": updated from the model");
    }
  }

  private List<String> modelProblemsOf(Diagram_LIMO diagram) {
    String source = diagram.source.get();
    return switch (diagram.kind()) {
      case ClassDiagramKind.KEYWORD -> classDiagrams.problemsOf(source);
      case SequenceDiagramKind.KEYWORD -> sequenceDiagrams.problemsOf(source);
      case SketchDiagramKind.KEYWORD -> sketchDiagrams.problemsOf(source);
      default -> List.of();
    };
  }

  private List<String> modelChangesOf(Diagram_LIMO diagram) {
    String source = diagram.source.get();
    return switch (diagram.kind()) {
      case ClassDiagramKind.KEYWORD -> classDiagrams.changesOf(source);
      case SequenceDiagramKind.KEYWORD -> sequenceDiagrams.changesOf(source);
      case SketchDiagramKind.KEYWORD -> sketchDiagrams.changesOf(source);
      default -> List.of();
    };
  }

  private void bringToEnvelope(Diagram_LIMO diagram, String source, List<String> changes) {
    DiagramHeader inContent = kinds.headerOf(source);
    String fixed = kinds.withHeader(source, diagram.id(), diagram.name.get());
    if (fixed.equals(source)) {
      return;
    }
    diagram.source.set(fixed);
    if (!diagram.id().equals(inContent.id)) {
      changes.add(addressOf(diagram) + ": the ID in the content was " + inContent.id + ", now it is the one of the envelope");
    }
    if (inContent.name != null && !diagram.name.get().equals(inContent.name)) {
      changes.add(addressOf(diagram) + ": the name in the content was \"" + inContent.name
        + "\", now it is the one of the envelope");
    }
  }
}
