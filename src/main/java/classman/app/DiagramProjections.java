package classman.app;

import classman.diagram.kind.ClassDiagramKind;
import classman.diagram.kind.SequenceDiagramKind;
import classman.diagram.kind.SketchDiagramKind;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;

/** The text which a model file gets for a diagram: the source as it is stored, for the forms of diagram which refer to the
 * model as the model says it. */
final class DiagramProjections {
  private final ClassDiagramProjection classDiagrams;
  private final SequenceDiagramProjection sequenceDiagrams;
  private final SketchDiagramProjection sketchDiagrams;

  DiagramProjections(ClassmanModel_LIMO model) {
    this.classDiagrams = new ClassDiagramProjection(model);
    this.sequenceDiagrams = new SequenceDiagramProjection(model);
    this.sketchDiagrams = new SketchDiagramProjection(model);
  }

  String textOf(Diagram_LIMO diagram) {
    String source = diagram.source.get();
    return switch (diagram.kind()) {
      case ClassDiagramKind.KEYWORD -> classDiagrams.project(source);
      case SequenceDiagramKind.KEYWORD -> sequenceDiagrams.project(source);
      case SketchDiagramKind.KEYWORD -> sketchDiagrams.project(source);
      default -> source;
    };
  }
}
