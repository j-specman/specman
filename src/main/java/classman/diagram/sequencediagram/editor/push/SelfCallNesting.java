package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.render.ActivationArea;

/** The bar which a synchronous self message starts lies inside of the bar which the message leaves, with a gap below it
 * (rule 9 of the editor specification). The loop comes back a little below the departure and the nested bar has a height
 * of its own, so a self message near the end of a bar needs room: the bar reaches further down, by the end message which
 * moves along with the followers, or else by an extension. */
final class SelfCallNesting {
  private SelfCallNesting() {
  }

  /** @return the y the bottom of the bar which holds the nested bar must reach */
  static double requiredBottom(ActivationArea nested) {
    return nested.bar.getMaxY() + ActivationArea.NESTING_GAP;
  }
}
