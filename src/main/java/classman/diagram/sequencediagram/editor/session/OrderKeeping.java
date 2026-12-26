package classman.diagram.sequencediagram.editor.session;

/** How far a moved row may change its place among the rows which don't move, see {@link StructureDerivation}. */
public enum OrderKeeping {
  /** The y decides: a row passes every row which stands above its new place, as a message does which is dragged alone. */
  NONE,
  /** A row never passes a row which touches one of its lifelines, whatever its y: the order on a lifeline is what
   * happens there. What stands in the way is pushed down by the settler. */
  ON_LIFELINES,
  /** A row never passes a row which doesn't move: a group which goes down pushes everything behind it down together, so
   * what stands above its y only has not been pushed yet. */
  ALL
}
