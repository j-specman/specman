package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

/** One of the things the push solver sees to, again and again, until none of them finds anything to do. The solver lays
 * the diagram out anew after each rule which has written something, so a rule works on what the ones before wrote. */
interface PushRule {
  /** @param layout the diagram as it is laid out with what the push has written so far
   * @param places where its events are
   * @return true if the rule has written something, so the diagram has to be laid out again */
  boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places);
}
