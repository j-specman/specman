package classman.diagram.classdiagram.editor;

/** The tools of the palette which are used on the diagram after the button was pressed, one at a time. */
enum Tool {
  NONE,
  /** Draws a relation of the chosen type from a class to a class. */
  RELATION,
  /** Draws the anchor of a note to the element which the note is attached to. */
  ANCHOR,
  /** Draws the link from a class to the relation it is the association class of. */
  ASSOC_CLASS,
  /** Draws a dependency from a class or attribute to a class or attribute. */
  DEPENDENCY,
  /** Puts a colored box behind the diagram where the mouse is pressed; a click gives it its usual size, pulling opens it. */
  FREE_BOX,
  /** Puts a text without a frame behind the diagram, which is typed at once; a click gives it its usual width. */
  FREE_TEXT,
  /** Gives the style of the element which was selected when it was armed to the element which is clicked next. */
  FORMAT_PAINTER
}
