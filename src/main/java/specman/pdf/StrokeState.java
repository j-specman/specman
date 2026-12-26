package specman.pdf;

import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;

import java.util.Objects;

/** Width and color a shape's outline is stroked with. The canvas keeps the last one set, and shapes which
 * stroke without setting their own rely on it, so it is tracked even for shapes which are not drawn. */
final class StrokeState {
  /** What a fresh canvas strokes with, before any shape has set something else. */
  static final StrokeState INITIAL = new StrokeState(1f, Shape.DEFAULT_LINE_COLOR);

  private final float lineWidth;
  private final Color color;

  StrokeState(float lineWidth, Color color) {
    this.lineWidth = lineWidth;
    this.color = color;
  }

  void applyTo(PdfCanvas pdfCanvas) {
    pdfCanvas.setLineWidth(lineWidth);
    pdfCanvas.setStrokeColor(color);
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof StrokeState)) {
      return false;
    }
    StrokeState that = (StrokeState) other;
    return Float.compare(lineWidth, that.lineWidth) == 0 && Objects.equals(color, that.color);
  }

  @Override
  public int hashCode() {
    return Objects.hash(lineWidth, color);
  }
}
