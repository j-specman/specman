package specman.pdf;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Where a {@link Shape} and its subshapes paint, as vertical ranges in PDF coordinates of the page the whole
 * shape tree is laid out on. Mirrors the shape tree and is computed with the same offsets the renderer draws with,
 * so the renderer can leave out everything which doesn't reach into the part of the page it draws just now.
 */
final class ShapeExtent {
  private final Shape shape;
  private final List<ShapeExtent> children;
  private final VerticalRange pathRange;
  private final VerticalRange contentRange;
  private final VerticalRange decorationRange;
  private final VerticalRange subtreeRange;
  private final StrokeState outlineStroke;
  private final StrokeState lastStroke;

  /** @param renderOffset the offset the given shape is drawn with, like {@link PDFRenderer} passes it down */
  static ShapeExtent of(Shape shape, Point renderOffset, float swing2pdfScaleFactor) {
    Point translatedOffset = shape.translate(renderOffset);
    List<ShapeExtent> children = new ArrayList<>();
    for (Shape subshape : shape.getSubshapes()) {
      children.add(of(subshape, translatedOffset, swing2pdfScaleFactor));
    }
    return new ShapeExtent(shape, children, renderOffset, translatedOffset, swing2pdfScaleFactor);
  }

  private ShapeExtent(Shape shape, List<ShapeExtent> children, Point renderOffset, Point translatedOffset,
      float swing2pdfScaleFactor) {
    this.shape = shape;
    this.children = Collections.unmodifiableList(children);
    this.pathRange = shape.pathRange().toPdf(renderOffset.y, swing2pdfScaleFactor);
    this.contentRange = contentRange(shape, translatedOffset.y, swing2pdfScaleFactor);
    this.decorationRange = shape.decorationRange().toPdf(translatedOffset.y, swing2pdfScaleFactor);
    this.outlineStroke = shape.outlineStroke(swing2pdfScaleFactor);
    this.subtreeRange = subtreeRange();
    this.lastStroke = lastStroke();
  }

  /** Text, image and note are all painted relative to the translated offset. */
  private static VerticalRange contentRange(Shape shape, int translatedOffsetY, float swing2pdfScaleFactor) {
    VerticalRange range = VerticalRange.NONE;
    if (shape.getText() != null) {
      range = range.union(shape.getText().verticalRange().toPdf(translatedOffsetY, swing2pdfScaleFactor));
    }
    if (shape.getImage() != null) {
      range = range.union(shape.getImage().verticalRange().toPdf(translatedOffsetY, swing2pdfScaleFactor));
    }
    if (shape.getNote() != null) {
      range = range.union(shape.getNote().verticalRange().toPdf(translatedOffsetY, swing2pdfScaleFactor));
    }
    return range;
  }

  private VerticalRange subtreeRange() {
    VerticalRange range = pathRange.union(contentRange).union(decorationRange);
    for (ShapeExtent child : children) {
      range = range.union(child.subtreeRange);
    }
    return range;
  }

  /** The stroke which is left over on the canvas when the shape and all its subshapes are drawn. */
  private StrokeState lastStroke() {
    StrokeState last = outlineStroke;
    for (ShapeExtent child : children) {
      if (child.lastStroke != null) {
        last = child.lastStroke;
      }
    }
    return last;
  }

  Shape getShape() { return shape; }

  List<ShapeExtent> getChildren() { return children; }

  /** Where the shape's own path is filled and outlined. */
  VerticalRange getPathRange() { return pathRange; }

  /** Where the shape's text, image and note are. */
  VerticalRange getContentRange() { return contentRange; }

  VerticalRange getDecorationRange() { return decorationRange; }

  /** Where the shape and all its subshapes paint together. */
  VerticalRange getSubtreeRange() { return subtreeRange; }

  /** @return null if the shape doesn't outline its path */
  StrokeState getOutlineStroke() { return outlineStroke; }

  /** @return null if neither the shape nor one of its subshapes outlines a path */
  StrokeState getLastStroke() { return lastStroke; }
}
