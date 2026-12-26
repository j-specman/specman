package classman.diagram.sequencediagram.editor;

/** The tools of the palette which make a message by a click or a drag of their own, not between two lifelines. */
enum SpecialMessageTool {
  /** A click on a bar makes a synchronous message from the bar to itself, which starts a nested bar. */
  SELF,
  /** A click on a bar makes an asynchronous message from the bar to itself, which starts no bar: it comes back to the bar
   * it left. */
  SELF_ASYNC,
  /** A click on free ground sets the dot of an asynchronous message, which is dragged to the lifeline it ends at. */
  FOUND,
  /** A press on a lifeline and a drag to free ground makes an asynchronous message which ends in a dot there. */
  LOST;

  /** @return the part of the keys of the texts of the button */
  String textKey() {
    return name().toLowerCase();
  }
}
