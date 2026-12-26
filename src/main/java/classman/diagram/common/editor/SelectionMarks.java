package classman.diagram.common.editor;

import java.awt.Color;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** What the canvas shows to mark the selection, apart from the diagram itself. */
public class SelectionMarks {
  /** The areas of the diagram which get a frame: the selected box, and the class which the end of a relation is
   * going to be hung onto or ended at. */
  public final List<Rectangle2D> frames;
  /** The points of a selected relation which are marked with small circles. */
  public final List<Point2D> handles;
  /** The places of the texts which a selected relation could get, marked by dashed rectangles. */
  public final List<Rectangle2D> placeholders;
  /** The thin dashed lines which join the texts of a selected relation which the user has moved far away to its line. */
  public final List<Line2D> leaders;
  /** The fill of the places while changes are tracked, the pale color of the change set, null otherwise. */
  public final Color placeholderFill;
  /** The line of a relation which is being drawn, null if none is. */
  public final Line2D connectionLine;
  /** The color of the frames if the usual one can't be told from what is selected, null otherwise. */
  public final Color specialColor;
  /** The rectangle which the user pulls open to select boxes, null if none is. */
  public final Rectangle2D rubberBand;
  /** The row of the selected member, across the width of its class, null if no row is selected. */
  public final Rectangle2D memberRow;
  /** The points of a selected shape which are marked with small squares: the handles for its size. */
  public final List<Point2D> squareHandles;
  /** Areas which get a dashed frame at the same distance as the frames: what surrounds the selection, as the group
   * around a selected member. */
  public final List<Rectangle2D> dashedFrames;

  public SelectionMarks(List<Rectangle2D> frames, List<Point2D> handles, List<Rectangle2D> placeholders, List<Line2D> leaders,
                 Color placeholderFill, Line2D connectionLine, Color specialColor, Rectangle2D rubberBand,
                 Rectangle2D memberRow) {
    this(frames, handles, List.of(), placeholders, leaders, placeholderFill, connectionLine, specialColor, rubberBand,
      memberRow);
  }

  public SelectionMarks(List<Rectangle2D> frames, List<Point2D> handles, List<Point2D> squareHandles,
                 List<Rectangle2D> placeholders, List<Line2D> leaders, Color placeholderFill, Line2D connectionLine,
                 Color specialColor, Rectangle2D rubberBand, Rectangle2D memberRow) {
    this(frames, handles, squareHandles, placeholders, leaders, placeholderFill, connectionLine, specialColor,
      rubberBand, memberRow, List.of());
  }

  private SelectionMarks(List<Rectangle2D> frames, List<Point2D> handles, List<Point2D> squareHandles,
                 List<Rectangle2D> placeholders, List<Line2D> leaders, Color placeholderFill, Line2D connectionLine,
                 Color specialColor, Rectangle2D rubberBand, Rectangle2D memberRow, List<Rectangle2D> dashedFrames) {
    this.frames = List.copyOf(frames);
    this.handles = List.copyOf(handles);
    this.squareHandles = List.copyOf(squareHandles);
    this.placeholders = List.copyOf(placeholders);
    this.leaders = List.copyOf(leaders);
    this.placeholderFill = placeholderFill;
    this.connectionLine = connectionLine;
    this.specialColor = specialColor;
    this.rubberBand = rubberBand;
    this.memberRow = memberRow;
    this.dashedFrames = List.copyOf(dashedFrames);
  }

  /** The same marks with dashed frames added, which a kind of diagram uses for what surrounds the selection, a group
   * around a selected member. */
  public SelectionMarks withDashedFrames(List<Rectangle2D> added) {
    if (added.isEmpty()) {
      return this;
    }
    List<Rectangle2D> allDashedFrames = new ArrayList<>(dashedFrames);
    allDashedFrames.addAll(added);
    return new SelectionMarks(frames, handles, squareHandles, placeholders, leaders, placeholderFill, connectionLine,
      specialColor, rubberBand, memberRow, allDashedFrames);
  }

  public static SelectionMarks none() {
    return new SelectionMarks(List.of(), List.of(), List.of(), List.of(), null, null, null, null, null);
  }

  /** The marks of a kind of diagram whose selection is only framed. */
  public static SelectionMarks framing(List<Rectangle2D> frames) {
    return new SelectionMarks(frames, List.of(), List.of(), List.of(), null, null, null, null, null);
  }

  /** The marks of a kind of diagram whose selected line shows the points where it can be taken hold of, and frames what
   * the dragged end would be hung onto. */
  public static SelectionMarks handles(List<Point2D> handles, List<Rectangle2D> frames) {
    return new SelectionMarks(frames, handles, List.of(), List.of(), null, null, null, null, null);
  }

  /** The marks of a kind of diagram whose selected shape shows round handles (for what is not its size) and square ones
   * (for its size). */
  public static SelectionMarks handles(List<Point2D> roundHandles, List<Point2D> squareHandles, List<Rectangle2D> frames) {
    return new SelectionMarks(frames, roundHandles, squareHandles, List.of(), List.of(), null, null, null, null, null);
  }

  /** The marks of a selected line which shows handles, and the thin lines from its texts to it. */
  public static SelectionMarks handlesAndLeaders(List<Point2D> handles, List<Line2D> leaders) {
    return new SelectionMarks(List.of(), handles, List.of(), leaders, null, null, null, null, null);
  }

  /** The marks while an area is drawn: the area as it would be, and the frames of what it would take in. */
  public static SelectionMarks drawingArea(Rectangle2D area, List<Rectangle2D> frames) {
    return new SelectionMarks(frames, List.of(), List.of(), List.of(), null, null, null, area, null);
  }

  /** The marks while a line is drawn or the end of one is dragged: the line as it would be, what the end would hang at,
   * framed, and the dashed places where something new would be made for it. */
  public static SelectionMarks hanging(Line2D connectionLine, List<Rectangle2D> frames, List<Rectangle2D> dashedPlaces) {
    return new SelectionMarks(frames, List.of(), dashedPlaces, List.of(), null, connectionLine, null, null, null);
  }

  /** The marks of a selection which shows only the thin lines from texts to what they belong to. */
  public static SelectionMarks leaders(List<Line2D> leaders) {
    return new SelectionMarks(List.of(), List.of(), List.of(), leaders, null, null, null, null, null);
  }
}
