package classman.diagram.common.editor;

import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneGraphicsPainter;
import classman.diagram.common.render.SvgFrame;

import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Function;

import static common.input.UiInputConventions.isMenuShortcutDown;

/** Paints the scene of the diagram with Graphics2D. Mouse wheel with Cmd (macOS) or Ctrl zooms. If the diagram is smaller than the
 * window, the canvas fills the window, so there is room to drop things where the diagram has none yet. */
public class DiagramCanvas extends JPanel implements Scrollable {
  private static final double ZOOM_STEP = 1.1;
  private static final double MIN_ZOOM = 0.25;
  private static final double MAX_ZOOM = 4;
  private static final double ZOOM_ROUNDING_TOLERANCE = 1e-6;
  private static final int SCROLL_UNIT = 16;
  private static final int SELECTION_GAP = 4;
  /** The space which stays around an area which is scrolled into view, in points of the diagram. */
  private static final int SHOW_AREA_MARGIN = 20;
  private static final int SELECTION_WIDTH = 2;
  private static final int SELECTION_ALPHA = 190;
  private static final int RUBBER_BAND_FILL_ALPHA = 40;
  private static final int MEMBER_ROW_FILL_ALPHA = 60;
  private static final double HANDLE_DIAMETER = 9;
  private static final double SQUARE_HANDLE_SIDE = 8;
  private static final double PLACEHOLDER_DASH = 3;
  /** The length of the dashes of the dashed frames, which are as thick as the frames. */
  private static final double DASHED_FRAME_DASH = 3 * SELECTION_WIDTH;
  private static final int PLACEHOLDER_GAP = 2;
  private static final Color HANDLE_FILL = Color.WHITE;
  private static final Color DEFAULT_SELECTION_COLOR = new Color(0x2D7FF9);
  private static final Color GRID_COLOR = new Color(0xDEDEDE);
  private static final double GRID_DOT_UP_TO_PIXELS = 20;
  private static final double GRID_FULL_CROSS_FROM_PIXELS = 50;
  private static final double GRID_ARM_PIXELS = 6;
  private static final double MIN_CROSS_ARM_PIXELS = 1;
  private static final double MIN_GRID_PIXELS = 4;
  private static final double GRID_DOT_PIXELS = 1.5;
  /** The zoom which the user chose last, for the canvases which are made from now on, as long as the application
   * runs. It belongs to the editor and has nothing to do with the zoom of the activity diagram. */
  private static double rememberedZoom = 1;
  /** Whether the grid points are shown on the canvases which are made from now on, as long as the application runs. */
  private static boolean rememberedGridVisible = true;

  private final SceneGraphicsPainter painter = new SceneGraphicsPainter();
  private Scene scene;
  private SelectionMarks marks = SelectionMarks.none();
  private double zoom = rememberedZoom;
  /** The distance of the grid points of the diagram, 0 for a diagram without a grid. */
  private int grid;
  private boolean isGridVisible = rememberedGridVisible;

  /** The point of the diagram at the top left of the canvas, and the size of the canvas in points of the diagram. The
   * origin stays where it is while the user works: the point (0, 0) of the diagram stands at the same place of the canvas,
   * and the user moves the visible part with the scroll bars only. It is the diagram's own top left corner minus a
   * margin, further out if a diagram reaches into negative coordinates. It moves further up or left only when something is
   * put beyond it (a note over the heads of the lifelines) and the editor asked for it, see growBeyondOrigin; the visible
   * part moves along, see keepViewStill. The size
   * follows the scene. */
  private double originX;
  private double originY;
  private boolean hasOrigin;
  private boolean growsBeyondOrigin;
  private double extentWidth;
  private double extentHeight;
  private final PointerAdapter pointer = new PointerAdapter(this::toDiagram, this::showPoint);
  private Function<Point2D, String> toolTipSource = at -> null;

  public DiagramCanvas(Scene scene) {
    setBackground(Color.WHITE);
    setLayout(null);
    setFocusable(true);
    setScene(scene);
    setAutoscrolls(true);
    addMouseListener(pointer);
    addMouseMotionListener(pointer);
    addMouseWheelListener(e -> {
      if (isMenuShortcutDown(e)) {
        zoomBy(e.getWheelRotation() < 0 ? ZOOM_STEP : 1 / ZOOM_STEP);
      }
      else {
        getParent().dispatchEvent(SwingUtilities.convertMouseEvent(this, e, getParent()));
      }
    });
  }

  /** Shows the scene. The canvas never gets smaller than it has been: what is dragged back up or to the left, or deleted,
   * would shrink it under the hands of the user while he edits. The empty space at the right and at the bottom is cut when
   * the editor is closed, the picture is made from the source then. */
  public void setScene(Scene scene) {
    this.scene = scene;
    SvgFrame frame = SvgFrame.of(scene);
    double shiftX = 0;
    double shiftY = 0;
    if (!hasOrigin) {
      originX = Math.min(frame.x, -DiagramStyle.SVG_MARGIN);
      originY = Math.min(frame.y, -DiagramStyle.SVG_MARGIN);
      hasOrigin = true;
    }
    else if (growsBeyondOrigin) {
      shiftX = Math.max(0, originX - frame.x);
      shiftY = Math.max(0, originY - frame.y);
      originX -= shiftX;
      originY -= shiftY;
      extentWidth += shiftX;
      extentHeight += shiftY;
    }
    extentWidth = Math.max(extentWidth, Math.max(0, frame.x + frame.width - originX));
    extentHeight = Math.max(extentHeight, Math.max(0, frame.y + frame.height - originY));
    revalidate();
    repaint();
    if (shiftX > 0 || shiftY > 0) {
      keepViewStill(shiftX, shiftY);
    }
  }

  /** Lets the origin move further up or left when a scene reaches beyond it, with the visible part moving along. Without
   * this the origin never moves, as the class diagram editor wants it. */
  public void growBeyondOrigin() {
    growsBeyondOrigin = true;
  }

  /** The origin has moved up or left because something was put beyond it, which the user does with a note: the visible
   * part is moved with it, so that what the user sees stays where it is on the screen. A canvas which fills the window
   * has no scroll bars to do that with, so the diagram moves down or right instead and what is dragged stays under the
   * mouse. */
  private void keepViewStill(double shiftX, double shiftY) {
    if (!(getParent() instanceof JViewport viewport)) {
      return;
    }
    setSize(getPreferredSize());
    Point position = viewport.getViewPosition();
    viewport.setViewPosition(new Point(position.x + (int) Math.round(shiftX * zoom),
      position.y + (int) Math.round(shiftY * zoom)));
  }

  /** Shows the cursor which the diagram wants where the mouse is, after something has changed without the mouse
   * being moved. */
  public void refreshCursor() {
    pointer.updateCursor(this);
  }

  public void setPointerListener(PointerListener listener) {
    pointer.setListener(listener);
  }

  /** Lets the canvas show a tool tip over the points of the diagram for which the source has a text.
   * @param source gives the text for a point of the diagram, null where there is none */
  public void setToolTipSource(Function<Point2D, String> source) {
    toolTipSource = source;
    ToolTipManager.sharedInstance().registerComponent(this);
  }

  @Override
  public String getToolTipText(MouseEvent event) {
    return toolTipSource.apply(toDiagram(event.getPoint()));
  }

  private void showPoint(Point canvasPoint) {
    scrollRectToVisible(new Rectangle(canvasPoint.x, canvasPoint.y, 1, 1));
  }

  /** Scrolls so that the area of the diagram is in the visible part, with a margin, as far as it fits. */
  public void showArea(Rectangle2D diagramArea) {
    Rectangle area = toCanvas(diagramArea);
    int margin = (int) Math.round(SHOW_AREA_MARGIN * zoom);
    area.grow(margin, margin);
    scrollRectToVisible(area);
  }

  /** Shows the grid points of the diagram as dots, a distance of the diagram apart.
   * @param spacing null for a diagram without a grid */
  public void setGrid(Integer spacing) {
    int newGrid = spacing == null ? 0 : spacing;
    if (newGrid != grid) {
      grid = newGrid;
      repaint();
    }
  }

  /** Shows or hides the dots of the grid. The editor still snaps to the grid when they are hidden. */
  public void setGridVisible(boolean isVisible) {
    isGridVisible = isVisible;
    rememberedGridVisible = isVisible;
    repaint();
  }

  public boolean isGridVisible() {
    return isGridVisible;
  }

  public void setSelection(SelectionMarks marks) {
    this.marks = marks;
    repaint();
  }

  /** @return the point of the diagram which the given point of the canvas shows */
  public Point2D toDiagram(Point canvasPoint) {
    return new Point2D.Double(canvasPoint.x / zoom + originX, canvasPoint.y / zoom + originY);
  }

  public double zoom() { return zoom; }

  /** @return the length in the diagram which covers the given number of pixels of the screen */
  public double toDiagramLength(double pixels) { return pixels / zoom; }

  /** @return the area of the canvas which shows the given area of the diagram */
  public Rectangle toCanvas(Rectangle2D diagramArea) {
    return new Rectangle((int) Math.round((diagramArea.getX() - originX) * zoom),
      (int) Math.round((diagramArea.getY() - originY) * zoom),
      (int) Math.round(diagramArea.getWidth() * zoom), (int) Math.round(diagramArea.getHeight() * zoom));
  }

  /** @return the zoom in whole percent */
  public int zoomPercent() {
    return (int) Math.round(zoom * 100);
  }

  /** Zooms to the percent, which is held between the least and the largest zoom of the canvas. */
  public void setZoomPercent(int percent) {
    zoomTo(percent / 100.0);
  }

  /** Zooms in to the next multiple of 10 percent. */
  public void zoomIn() {
    zoomTo((Math.floor(zoom * 10 + ZOOM_ROUNDING_TOLERANCE) + 1) / 10);
  }

  /** Zooms out to the previous multiple of 10 percent. */
  public void zoomOut() {
    zoomTo((Math.ceil(zoom * 10 - ZOOM_ROUNDING_TOLERANCE) - 1) / 10);
  }

  private void zoomBy(double factor) {
    zoomTo(zoom * factor);
  }

  private void zoomTo(double newZoom) {
    zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, newZoom));
    rememberedZoom = zoom;
    revalidate();
    repaint();
  }

  @Override
  public Dimension getPreferredSize() {
    return new Dimension((int) Math.ceil(extentWidth * zoom), (int) Math.ceil(extentHeight * zoom));
  }

  @Override
  protected void paintComponent(Graphics graphics) {
    super.paintComponent(graphics);
    Graphics2D g = (Graphics2D) graphics.create();
    try {
      g.scale(zoom, zoom);
      g.translate(-originX, -originY);
      paintGrid(g);
      painter.paint(scene, g);
      paintMemberRow(g);
      paintSelection(g);
      paintRubberBand(g);
      paintConnectionLine(g);
      paintPlaceholders(g);
      paintLeaders(g);
      paintHandles(g);
      paintSquareHandles(g);
    }
    finally {
      g.dispose();
    }
  }

  /** @return how far, on the screen, the arms of the cross which marks a grid point reach beyond the dot in its middle: none
   * while the points are close, so that they stay dots, growing as they get farther apart, up to a limit */
  static double gridArmPixels(double spacingPixels) {
    double growth = (spacingPixels - GRID_DOT_UP_TO_PIXELS) / (GRID_FULL_CROSS_FROM_PIXELS - GRID_DOT_UP_TO_PIXELS);
    return Math.max(0, Math.min(1, growth)) * GRID_ARM_PIXELS;
  }

  /** The grid points in the visible part, as dots which are as large on the screen at every zoom, which turn into crosses
   * the farther apart they are. The arms of a cross are lines of one pixel of the screen at every zoom. Not drawn where
   * the points would be too close to tell apart. */
  private void paintGrid(Graphics2D canvasGraphics) {
    Rectangle visible = canvasGraphics.getClipBounds();
    if (!isGridVisible || grid <= 0 || visible == null || grid * zoom < MIN_GRID_PIXELS) {
      return;
    }
    Graphics2D g = (Graphics2D) canvasGraphics.create();
    try {
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
      g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);
      g.setStroke(new BasicStroke((float) (1 / zoom)));
      g.setColor(GRID_COLOR);
      double armPixels = gridArmPixels(grid * zoom);
      long firstColumn = (long) Math.floor(visible.getMinX() / grid);
      long firstRow = (long) Math.floor(visible.getMinY() / grid);
      for (long column = firstColumn; column * grid <= visible.getMaxX(); column++) {
        for (long row = firstRow; row * grid <= visible.getMaxY(); row++) {
          paintGridPoint(g, column * grid, row * grid, armPixels);
        }
      }
    }
    finally {
      g.dispose();
    }
  }

  private void paintGridPoint(Graphics2D g, double x, double y, double armPixels) {
    if (armPixels < MIN_CROSS_ARM_PIXELS) {
      double dot = GRID_DOT_PIXELS / zoom;
      g.fill(new Rectangle2D.Double(x - dot / 2, y - dot / 2, dot, dot));
      return;
    }
    double arm = armPixels / zoom;
    g.draw(new Line2D.Double(x - arm, y, x + arm, y));
    g.draw(new Line2D.Double(x, y - arm, x, y + arm));
  }

  /** A translucent frame around each framed box, so what it covers shines through. It is as thick and as far from the
   * box on the screen at every zoom. The dashed frames are as far from their area and as thick as the others. */
  private void paintSelection(Graphics2D g) {
    double gap = SELECTION_GAP / zoom;
    g.setColor(selectionColor());
    g.setStroke(new BasicStroke((float) (SELECTION_WIDTH / zoom)));
    for (Rectangle2D frame : marks.frames) {
      g.draw(new Rectangle2D.Double(frame.getX() - gap, frame.getY() - gap,
        frame.getWidth() + 2 * gap, frame.getHeight() + 2 * gap));
    }
    float[] dashes = {(float) (DASHED_FRAME_DASH / zoom), (float) (DASHED_FRAME_DASH / zoom)};
    g.setStroke(new BasicStroke((float) (SELECTION_WIDTH / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, dashes, 0));
    for (Rectangle2D frame : marks.dashedFrames) {
      g.draw(new Rectangle2D.Double(frame.getX() - gap, frame.getY() - gap,
        frame.getWidth() + 2 * gap, frame.getHeight() + 2 * gap));
    }
  }

  /** The row of the selected member: a translucent fill in the color of the selection. */
  private void paintMemberRow(Graphics2D g) {
    if (marks.memberRow != null) {
      g.setColor(withAlpha(selectionColor(), MEMBER_ROW_FILL_ALPHA));
      g.fill(marks.memberRow);
    }
  }

  /** The rectangle which is pulled open to select boxes: a light fill and a thin outline in the color of the selection. */
  private void paintRubberBand(Graphics2D g) {
    if (marks.rubberBand != null) {
      g.setColor(withAlpha(selectionColor(), RUBBER_BAND_FILL_ALPHA));
      g.fill(marks.rubberBand);
      g.setColor(selectionColor());
      g.setStroke(new BasicStroke((float) (1 / zoom)));
      g.draw(marks.rubberBand);
    }
  }

  /** The line of a relation which is being drawn, as thick on the screen at every zoom as the frames. */
  private void paintConnectionLine(Graphics2D g) {
    if (marks.connectionLine != null) {
      g.setColor(selectionColor());
      g.setStroke(new BasicStroke((float) (SELECTION_WIDTH / zoom)));
      g.draw(marks.connectionLine);
    }
  }

  /** Dashed rectangles in the color of the selection where a selected relation could get a text, as thin and with as
   * long dashes on the screen at every zoom. While changes are tracked they are filled with the pale color of the
   * change set, like the field in which the text is typed. */
  private void paintPlaceholders(Graphics2D g) {
    float[] dashes = {(float) (PLACEHOLDER_DASH / zoom), (float) (PLACEHOLDER_DASH / zoom)};
    double gap = PLACEHOLDER_GAP / zoom;
    for (Rectangle2D placeholder : marks.placeholders) {
      Rectangle2D.Double outline = new Rectangle2D.Double(placeholder.getX() - gap, placeholder.getY() - gap,
        placeholder.getWidth() + 2 * gap, placeholder.getHeight() + 2 * gap);
      if (marks.placeholderFill != null) {
        g.setColor(marks.placeholderFill);
        g.fill(outline);
      }
      g.setColor(selectionColor());
      g.setStroke(new BasicStroke((float) (1 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, dashes, 0));
      g.draw(outline);
    }
  }

  /** Thin dashed lines in the color of the selection from the texts of a selected relation which stand far from its line
   * to the line, as thin and with as long dashes on the screen at every zoom. */
  private void paintLeaders(Graphics2D g) {
    float[] dashes = {(float) (PLACEHOLDER_DASH / zoom), (float) (PLACEHOLDER_DASH / zoom)};
    g.setColor(selectionColor());
    g.setStroke(new BasicStroke((float) (1 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, dashes, 0));
    for (Line2D leader : marks.leaders) {
      g.draw(leader);
    }
  }

  /** @return how far, in pixels of the screen, the dashed rectangle of a place for a missing text reaches out of the
   * area of the text */
  public int placeholderMargin() { return PLACEHOLDER_GAP; }

  /** Small white circles outlined in the color of the selection, as large on the screen at every zoom. */
  private void paintHandles(Graphics2D g) {
    double diameter = HANDLE_DIAMETER / zoom;
    for (Point2D handle : marks.handles) {
      Ellipse2D circle = new Ellipse2D.Double(handle.getX() - diameter / 2, handle.getY() - diameter / 2,
        diameter, diameter);
      g.setColor(HANDLE_FILL);
      g.fill(circle);
      g.setColor(selectionColor());
      g.setStroke(new BasicStroke((float) (SELECTION_WIDTH / zoom)));
      g.draw(circle);
    }
  }

  /** Small white squares outlined in the color of the selection, as large on the screen at every zoom. */
  private void paintSquareHandles(Graphics2D g) {
    double side = SQUARE_HANDLE_SIDE / zoom;
    for (Point2D handle : marks.squareHandles) {
      Rectangle2D square = new Rectangle2D.Double(handle.getX() - side / 2, handle.getY() - side / 2, side, side);
      g.setColor(HANDLE_FILL);
      g.fill(square);
      g.setColor(selectionColor());
      g.setStroke(new BasicStroke((float) (SELECTION_WIDTH / zoom)));
      g.draw(square);
    }
  }

  private Color selectionColor() {
    if (marks.specialColor != null) {
      return withAlpha(marks.specialColor, SELECTION_ALPHA);
    }
    Color accent = UIManager.getColor("Component.focusColor");
    return withAlpha(accent != null ? accent : DEFAULT_SELECTION_COLOR, SELECTION_ALPHA);
  }

  private static Color withAlpha(Color color, int alpha) {
    return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
  }

  @Override
  public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

  @Override
  public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return SCROLL_UNIT; }

  @Override
  public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
    return orientation == javax.swing.SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width;
  }

  @Override
  public boolean getScrollableTracksViewportWidth() {
    return getParent() instanceof JViewport && getParent().getWidth() > getPreferredSize().width;
  }

  @Override
  public boolean getScrollableTracksViewportHeight() {
    return getParent() instanceof JViewport && getParent().getHeight() > getPreferredSize().height;
  }
}
