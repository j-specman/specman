package classman.sequencediagram.editor;

/** The tools of the palette which make a message by a click or a drag of their own, not between two lifelines. */
enum SpecialMessageTool {
  /** A click on a bar makes a synchronous message from the bar to itself, which starts a nested bar. */
  SELF;

  /** @return the part of the keys of the texts of the button */
  String textKey() {
    return name().toLowerCase();
  }
}
