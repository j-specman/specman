package classman.cli.sanitize;

import classman.diagram.kind.DiagramHeader;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.Diagram_LIMO;

import java.util.List;

/** What a model file says about a diagram twice, in the envelope and in the content, has to agree, and the content has to be
 * a diagram of the kind which the envelope names. A content which can't be read, or which is of another kind, is a problem,
 * which is reported with the address of the diagram. The ID and the name of the envelope are the ones that count, the content
 * is brought to them. */
final class DiagramChecks {
  private final DiagramKinds kinds;

  DiagramChecks(DiagramKinds kinds) {
    this.kinds = kinds;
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
