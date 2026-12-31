package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;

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
      case CLASS_KIND -> classDiagrams.project(source);
      case SEQUENCE_KIND -> sequenceDiagrams.project(source);
      case SKETCH_KIND -> sketchDiagrams.project(source);
      default -> source;
    };
  }
}
