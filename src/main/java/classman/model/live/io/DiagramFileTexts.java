package classman.model.live.io;

import classman.model.live.Diagram_LIMO;

/** Says which text of a diagram goes into the model file. It is the source which the model holds, unless the diagram
 * is a form which gets what the model says about its elements written into it. */
@FunctionalInterface
public interface DiagramFileTexts {
  DiagramFileTexts AS_STORED = diagram -> diagram.source.get();

  /** @return the text of the diagram for the file */
  String of(Diagram_LIMO diagram);
}
