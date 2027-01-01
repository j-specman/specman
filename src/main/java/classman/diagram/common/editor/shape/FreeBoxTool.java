package classman.diagram.common.editor.shape;

/** The two tools of the palette which put a free box on the diagram: a click gives the new shape its usual size, pulling
 * the mouse opens it. */
public enum FreeBoxTool {
  /** A colored box, see {@link FreeBoxEditing#newBox}. */
  BOX,
  /** A text without a frame, see {@link FreeBoxEditing#newText}, which is typed at once. */
  TEXT
}
