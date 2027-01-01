package classman.diagram.common.editor.shape;

import java.util.function.Predicate;

/** What the menu of a selected free box asks of the editor of the diagram which holds it. */
public interface FreeBoxMenuActions {
  /** @return the look of the selected free box, which the menu shows and the style dialog changes */
  ShapeFormatting freeBoxFormatting();

  /** @return whether a free box is selected which can get another look and text: no change set has removed it */
  boolean canChangeFreeBox();

  /** Changes the look of the selected free box, as one operation if the change changed something.
   * @param change changes the look and tells whether it changed anything */
  void changeFreeBoxFormat(Predicate<ShapeFormatting> change);

  /** @return whether the order of the free boxes can be changed: a free box is selected and there are two at least */
  boolean canOrderFreeBox();

  /** Moves the selected free box in the order of the boxes, which decides which one is drawn on top. One operation if
   * the order changed. */
  void orderFreeBox(FreeBoxOrder.Step step);
}
