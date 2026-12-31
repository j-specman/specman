package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import static classman.diagram.kind.SketchDiagramKind.KIND_SKETCH;
import static classman.diagram.kind.SequenceDiagramKind.KIND_SEQUENCE;
import static classman.diagram.kind.ClassDiagramKind.KIND_CLASS;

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
      case KIND_CLASS -> classDiagrams.project(source);
      case KIND_SEQUENCE -> sequenceDiagrams.project(source);
      case KIND_SKETCH -> sketchDiagrams.project(source);
      default -> source;
    };
  }
}
