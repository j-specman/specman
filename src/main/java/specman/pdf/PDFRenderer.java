package specman.pdf;

import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.canvas.PdfCanvasConstants.LineCapStyle;
import com.itextpdf.kernel.pdf.canvas.PdfCanvasConstants.LineJoinStyle;
import com.itextpdf.kernel.pdf.extgstate.PdfExtGState;
import com.itextpdf.layout.Document;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PDFRenderer {
  // This factor turned out to be the one, which causes the PDF-rendered
  // diagramm to get nearly the same size in Acrobat Reader as it appears
  // in the UI on the same monitor. For size comparison, make sure to
  // set the Acrobat Reader's zoom factor in a way, that the pages are actually
  // displayed with the size of an A4 sheet. Hold a sheet on the monitor for
  // zoom factor adaption. On my monitor the Acrobat Reader requires a zoom
  // factor of 85% rather than 100% to display the pages correctly.
  public static float SWING2PDF_SCALEFACTOR_100PERCENT = 0.77f;

  public static final int LEFT_RIGHT_PAGE_MARGIN = 10;
  /** Absorbs what the shapes' vertical ranges don't cover: line widths, and glyphs reaching beyond their line.
   * In PDF units. */
  private static final float CULLING_MARGIN = 20f;

  String pdfFilename;
  PdfWriter writer;
  PdfDocument pdfDoc;
  Document document;
  PdfCanvas pdfCanvas;
  ByteArrayOutputStream pdfOutputStream;
  PageSize pageSize;
  boolean withPageTiling;
  int uizoomfactor;
  float swing2pdfScaleFactor;
  // Collected while drawing a page, added to it afterwards, see addNotes()
  private final List<PlacedNote> notes = new ArrayList<>();
  // Where on the overlength canvas a shape has to reach into to be drawn on the current page
  private VerticalRange visibleRange;
  // The stroke the canvas would have if all shapes of the current page had been drawn...
  private StrokeState pendingStroke;
  // ...and the one it actually has
  private StrokeState canvasStroke;

  public PDFRenderer(String pdfFilename, PageSize pageSize, boolean portrait, boolean withPageTiling, int uizoomfactor) {
    try {
      this.pdfFilename = pdfFilename;
      this.pageSize = portrait ? pageSize : pageSize.rotate();
      this.withPageTiling = withPageTiling;
      this.uizoomfactor = uizoomfactor;
    }
    catch(Exception x) {
      x.printStackTrace();
    }
  }

  private void initWriterAndDocument() {
    pdfOutputStream = new ByteArrayOutputStream();
    writer = new PdfWriter(pdfOutputStream);
    pdfDoc = new PdfDocument(writer);
    document = new Document(pdfDoc);
  }

  public void render(Shape rootShape) throws IOException {
    initWriterAndDocument();
    initScaleFactor(rootShape);
    FormattedShapeText.initFont(uizoomfactor, swing2pdfScaleFactor);

    // We lay the shape out on a canvas which is high enough to contain the whole shape but therefore potentially
    // exceeds the maximum height of the selected page size. This happens on purpose. Either the user
    // has decided to allow over-length pages or we split the over-length canvas into multiple tiles,
    // each drawn on a page of its own. There is currently no intelligent way to find reasonable splitting
    // points in a multipage rendering
    float overlengthHeight = Math.max(pageSize.getHeight(), rootShape.getHeight() * swing2pdfScaleFactor);
    boolean hasOverlength = overlengthHeight > pageSize.getHeight();
    int yTop = hasOverlength
      ? rootShape.getHeight()
      : (int)(pageSize.getHeight() / swing2pdfScaleFactor);
    Point topLeftCorner = new Point(0, yTop);
    ShapeExtent extent = ShapeExtent.of(rootShape, topLeftCorner, swing2pdfScaleFactor);

    if (hasOverlength && withPageTiling) {
      renderTiles(extent, topLeftCorner, overlengthHeight);
    }
    else {
      renderOverlengthPage(extent, topLeftCorner, overlengthHeight);
    }
    document.close();
    pdfOutputStream.close();

    FileOutputStream fos = new FileOutputStream(pdfFilename);
    fos.write(pdfOutputStream.toByteArray());
    fos.close();
  }

  private void initScaleFactor(Shape rootShape) {
    swing2pdfScaleFactor = SWING2PDF_SCALEFACTOR_100PERCENT;
    int shapeWidth = rootShape.getWidth();
    float availableWidth100Percent = pageSize.getWidth() / SWING2PDF_SCALEFACTOR_100PERCENT;
    float requiredWidth = shapeWidth + 2 * LEFT_RIGHT_PAGE_MARGIN;
    if (requiredWidth > availableWidth100Percent) {
      swing2pdfScaleFactor *= availableWidth100Percent / requiredWidth;
    }
  }

  private void renderOverlengthPage(ShapeExtent extent, Point topLeftCorner, float pageHeight) {
    PdfPage page = pdfDoc.addNewPage(new PageSize(pageSize.getWidth(), pageHeight));
    drawPage(page, extent, topLeftCorner, 0, VerticalRange.EVERYTHING);
    addNotes(page, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, 0);
  }

  /** Each tile is a page of its own which gets just the shapes reaching into the tile. The tiles
   * are numbered from the top of the overlength canvas downwards. */
  private void renderTiles(ShapeExtent extent, Point topLeftCorner, float overlengthHeight) {
    float tileHeight = pageSize.getHeight();
    for (int tileNo = 1; (tileNo-1) * tileHeight < overlengthHeight; tileNo++) {
      float tileTop = overlengthHeight - tileHeight * (tileNo - 1);
      float tileBottom = overlengthHeight - tileHeight * tileNo;
      PdfPage tilePage = pdfDoc.addNewPage(pageSize);
      VerticalRange tileRange = new VerticalRange(tileBottom, tileTop).inflated(CULLING_MARGIN);
      drawPage(tilePage, extent, topLeftCorner, -tileBottom, tileRange);
      addNotes(tilePage, tileBottom, tileTop, -tileBottom);
    }
  }

  /** @param shiftY how far the overlength canvas is moved up, so the part to draw ends up on the page
   * @param visibleRange where on the overlength canvas a shape has to reach into to be drawn at all */
  private void drawPage(PdfPage page, ShapeExtent extent, Point topLeftCorner, float shiftY, VerticalRange visibleRange) {
    pdfCanvas = new PdfCanvas(page);
    if (shiftY != 0) {
      pdfCanvas.concatMatrix(1, 0, 0, 1, 0, shiftY);
    }
    pdfCanvas.setFillColor(Shape.DEFAULT_FILL_COLOR);
    pdfCanvas.setStrokeColor(Shape.DEFAULT_LINE_COLOR);
    pdfCanvas.setLineJoinStyle(LineJoinStyle.ROUND);
    pdfCanvas.setLineCapStyle(LineCapStyle.PROJECTING_SQUARE);
    this.visibleRange = visibleRange;
    pendingStroke = StrokeState.INITIAL;
    canvasStroke = StrokeState.INITIAL;
    notes.clear();
    drawShape(extent, topLeftCorner);
  }

  /** Adds the notes whose vertical center lies within the given range of the page they were drawn
   * on, moved by the given distance. Annotations are not part of the page content, so the notes
   * are added to the pages on their own. */
  private void addNotes(PdfPage page, float minY, float maxY, float shiftY) {
    for (PlacedNote placed : notes) {
      float centerY = placed.area.getY() + placed.area.getHeight() / 2;
      if (centerY >= minY && centerY < maxY) {
        Rectangle shifted = new Rectangle(placed.area.getX(), placed.area.getY() + shiftY,
          placed.area.getWidth(), placed.area.getHeight());
        page.addAnnotation(placed.note.toAnnotation(shifted));
      }
    }
  }

  /** Shapes which don't reach into the visible range are left out together with their subshapes. */
  private void drawShape(ShapeExtent extent, Point renderOffset) {
    Shape shape = extent.getShape();
    if (!extent.getSubtreeRange().intersects(visibleRange)) {
      if (extent.getLastStroke() != null) {
        pendingStroke = extent.getLastStroke();
      }
      return;
    }
    drawPath(extent, renderOffset);
    renderOffset = shape.translate(renderOffset);
    if (extent.getContentRange().intersects(visibleRange)) {
      ShapeNote note = shape.getNote();
      if (note != null) {
        notes.add(new PlacedNote(note, note.placeOnPage(renderOffset, swing2pdfScaleFactor)));
      }
      writeShapeText(shape, renderOffset);
      drawShapeImage(shape, renderOffset);
    }
    for (ShapeExtent child : extent.getChildren()) {
      drawShape(child, renderOffset);
    }
    if (extent.getDecorationRange().intersects(visibleRange)) {
      applyPendingStroke();
      shape.applyDecoration(renderOffset, swing2pdfScaleFactor, pdfCanvas);
    }
  }

  private void drawPath(ShapeExtent extent, Point renderOffset) {
    Shape shape = extent.getShape();
    StrokeState outlineStroke = extent.getOutlineStroke();
    if (outlineStroke != null) {
      pendingStroke = outlineStroke;
    }
    if (!shape.hasForm() || !extent.getPathRange().intersects(visibleRange)) {
      return;
    }
    if (!shape.isLine()) {
      float fillOpacity = shape.getFillOpacity();
      if (fillOpacity < 1f) {
        pdfCanvas.saveState();
        pdfCanvas.setExtGState(new PdfExtGState().setFillOpacity(fillOpacity));
      }
      pdfCanvas.setFillColor(shape.getPDFBackgroundColor());
      shape.runPath(renderOffset, swing2pdfScaleFactor, pdfCanvas);
      // This looks wrong and is probably caused by a lack of knowledge of the iText API:
      // If we run the shape's path *twice*, the gap between the shapes shows up with a
      // reasonable width. If we run the path only *once*, the gaps appear thinner than
      // expected when displaying the PDF in Acrobat Reader in 100% resolution. The
      // solution with the double-run was an accidential finding.
      shape.runPath(renderOffset, swing2pdfScaleFactor, pdfCanvas);
      pdfCanvas.fill();
      if (fillOpacity < 1f) {
        pdfCanvas.restoreState();
      }
    }
    if (outlineStroke != null) {
      applyPendingStroke();
      shape.runPath(renderOffset, swing2pdfScaleFactor, pdfCanvas);
      pdfCanvas.stroke();
    }
  }

  /** Shapes which don't set a stroke of their own, e.g. rounded borders, are drawn with the one the last
   * outlined shape has set. This also holds if that shape was left out because it is not visible. */
  private void applyPendingStroke() {
    if (!pendingStroke.equals(canvasStroke)) {
      pendingStroke.applyTo(pdfCanvas);
      canvasStroke = pendingStroke;
    }
  }

  private void drawShapeImage(Shape shape, Point renderOffset) {
    ShapeImage image = shape.getImage();
    if (image != null) {
      image.drawToPDF(renderOffset, swing2pdfScaleFactor, pdfCanvas, document);
    }
  }

  private void writeShapeText(Shape shape, Point renderOffset) {
    AbstractShapeText text = shape.getText();
    if (text != null) {
      text.writeToPDF(renderOffset, swing2pdfScaleFactor, pdfCanvas, document);
    }
  }

  private static class PlacedNote {
    final ShapeNote note;
    final Rectangle area;

    PlacedNote(ShapeNote note, Rectangle area) {
      this.note = note;
      this.area = area;
    }
  }

}
