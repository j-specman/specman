package classman.diagram.common.editor;

/** A side of a box which the mouse is at, where dragging changes the width of the box.
 * @param <T> what the box belongs to: the model of the box, or the area of it */
public final class ResizeEdge<T> {
  public final T item;
  public final ResizeSide side;

  public ResizeEdge(T item, ResizeSide side) {
    this.item = item;
    this.side = side;
  }
}
