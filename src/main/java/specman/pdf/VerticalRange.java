package specman.pdf;

/** A closed interval on the vertical axis. Which unit and direction it measures depends on the context it is used in. */
final class VerticalRange {
  /** Contains nothing: It intersects no range and is neutral for {@link #union}. */
  static final VerticalRange NONE = new VerticalRange(Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY);
  static final VerticalRange EVERYTHING = new VerticalRange(Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);

  private final float min;
  private final float max;

  VerticalRange(float min, float max) {
    this.min = min;
    this.max = max;
  }

  float min() { return min; }

  float max() { return max; }

  boolean intersects(VerticalRange other) {
    return !isEmpty() && !other.isEmpty() && min <= other.max && other.min <= max;
  }

  private boolean isEmpty() {
    return min > max;
  }

  VerticalRange union(VerticalRange other) {
    return new VerticalRange(Math.min(min, other.min), Math.max(max, other.max));
  }

  VerticalRange inflated(float margin) {
    return new VerticalRange(min - margin, max + margin);
  }

  /** Maps a range of Swing pixels, measured downwards from the given offset, to the PDF coordinates it is painted at. */
  VerticalRange toPdf(int offsetY, float swing2pdfScaleFactor) {
    if (this == NONE) {
      return NONE;
    }
    return new VerticalRange((offsetY - max) * swing2pdfScaleFactor, (offsetY - min) * swing2pdfScaleFactor);
  }
}
