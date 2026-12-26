package classman.diagram.sketchdiagram.editor;

/** The shapes which the button of the palette for shapes can put onto the diagram. A box and an ellipse are shapes of
 * their own; every other kind is a closed line, whose corners are given as x and y of each, relative to the top left
 * corner of the rectangle around it, in the size which a new one has. */
enum SketchShapeKind {
    BOX,
    ELLIPSE,
    TRIANGLE(48, 0, 96, 72, 0, 72);

    private final int[] corners;

    SketchShapeKind(int... corners) {
        this.corners = corners;
    }

    /** @return true if the kind is a closed line, false for a box and an ellipse */
    boolean isClosedLine() {
        return corners.length > 0;
    }

    /** @return the number of corners of a closed line */
    int cornerCount() {
        return corners.length / 2;
    }

    int cornerX(int index) {
        return corners[2 * index];
    }

    int cornerY(int index) {
        return corners[2 * index + 1];
    }

    /** @return the width of the rectangle around the corners of a closed line, in the size which a new one has */
    int width() {
        return extent(0);
    }

    /** @return the height of the rectangle around the corners of a closed line, in the size which a new one has */
    int height() {
        return extent(1);
    }

    private int extent(int firstIndex) {
        int largest = 0;
        for (int i = firstIndex; i < corners.length; i += 2) {
            largest = Math.max(largest, corners[i]);
        }
        return largest;
    }
}
