package classman.diagram.common.editor;

import java.awt.Cursor;
import java.awt.dnd.DragSource;

/** The cursor which tells the user that letting go now would not work: the "no drop" cursor of the system, which Java
 * offers for drag and drop. AWT has no cursor of that kind for anything else. Where there is none (no display), it is
 * the default cursor. */
public final class ProhibitionCursor {
  private ProhibitionCursor() {
  }

  /** @return the cursor */
  public static Cursor get() {
    Cursor noDrop = DragSource.DefaultMoveNoDrop;
    return noDrop != null ? noDrop : Cursor.getDefaultCursor();
  }
}
