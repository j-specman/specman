package classman.cli.sanitize;

import classman.app.ModelFileText;
import classman.diagram.kind.ClassDiagramKind;
import classman.diagram.kind.DiagramHeader;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;

import java.util.List;

/** What a model file says about a diagram twice, in the envelope and in the content, has to agree, and the content has to be
 * a diagram of the kind which the envelope names. A content which can't be read, or which is of another kind, is a problem,
 * which is reported with the address of the diagram. The ID and the name of the envelope are the ones that count, the content
 * is brought to them.
 * <p>
 * A class diagram also has to agree with the model: its classes and relations name elements of the model by ID, and an ID
 * which the model doesn't know is a problem. What the model says about them, the diagram takes from it when the file is
 * written, and each such difference is noted as a change. */
final class DiagramChecks {
  private final DiagramKinds kinds;
  private final ClassmanModel_LIMO model;
  private final ClassDiagramModelCheck classDiagrams;

  DiagramChecks(DiagramKinds kinds, ClassmanModel_LIMO model) {
    this.kinds = kinds;
    this.model = model;
    this.classDiagrams = new ClassDiagramModelCheck(model);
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
    if (isClassDiagram(diagram)) {
      for (String modelProblem : classDiagrams.problemsOf(diagram.source.get())) {
        problems.add(addressOf(diagram) + ": " + modelProblem);
      }
    }
  }

  /** Notes what the model changes in the diagram when the file is written. A change which none of the entries tells is
   * noted for the diagram as a whole, so that no change goes unreported. */
  void noteUpdatesFromModel(Diagram_LIMO diagram, List<String> changes) {
    String source = diagram.source.get();
    List<String> items = isClassDiagram(diagram) ? classDiagrams.changesOf(source) : List.of();
    for (String item : items) {
      changes.add(addressOf(diagram) + ": " + item);
    }
    if (items.isEmpty() && !ModelFileText.diagramTextOf(model, diagram).equals(source)) {
      changes.add(addressOf(diagram) + ": updated from the model");
    }
  }

  private static boolean isClassDiagram(Diagram_LIMO diagram) {
    return diagram.kind().equals(ClassDiagramKind.KEYWORD);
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
