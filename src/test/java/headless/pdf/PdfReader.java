package headless.pdf;

import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.canvas.parser.EventType;
import com.itextpdf.kernel.pdf.canvas.parser.PdfCanvasProcessor;
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor;
import com.itextpdf.kernel.pdf.canvas.parser.data.IEventData;
import com.itextpdf.kernel.pdf.canvas.parser.data.PathRenderInfo;
import com.itextpdf.kernel.pdf.canvas.parser.data.TextRenderInfo;
import com.itextpdf.kernel.pdf.canvas.parser.listener.IEventListener;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** Reads back what a test has exported to PDF. */
public class PdfReader {

  private PdfReader() {}

  /** The text of all pages in reading order. Lines are separated by line breaks. */
  public static String text(File pdf) throws IOException {
    try (PdfDocument document = new PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(pdf))) {
      StringBuilder text = new StringBuilder();
      for (int pageNo = 1; pageNo <= document.getNumberOfPages(); pageNo++) {
        text.append(PdfTextExtractor.getTextFromPage(document.getPage(pageNo))).append('\n');
      }
      return text.toString();
    }
  }

  /** The height of the first page. */
  public static float firstPageHeight(File pdf) throws IOException {
    try (PdfDocument document = new PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(pdf))) {
      return document.getFirstPage().getPageSize().getHeight();
    }
  }

  /** The vertical baseline positions on the first page of every text drawn with the given content,
   * measured from the bottom of the page like PDF does. */
  public static List<Float> baselineYsOfText(File pdf, String content) throws IOException {
    List<Float> ys = new ArrayList<>();
    onFirstPage(pdf, EventType.RENDER_TEXT, data -> {
      TextRenderInfo info = (TextRenderInfo) data;
      if (content.equals(info.getText())) {
        ys.add(info.getBaseline().getStartPoint().get(1));
      }
    });
    return ys;
  }

  /** The fill colors on the first page of every text drawn with the given content, in drawing order. Specman draws
   * its texts character by character. */
  public static List<Color> fillColorsOfText(File pdf, String content) throws IOException {
    List<Color> colors = new ArrayList<>();
    onFirstPage(pdf, EventType.RENDER_TEXT, data -> {
      TextRenderInfo info = (TextRenderInfo) data;
      if (content.equals(info.getText())) {
        colors.add(info.getFillColor());
      }
    });
    return colors;
  }

  /** The names of the fonts of everything drawn as text on the first page, without blanks. */
  public static Set<String> fontNamesOfTexts(File pdf) throws IOException {
    Set<String> names = new java.util.LinkedHashSet<>();
    onFirstPage(pdf, EventType.RENDER_TEXT, data -> {
      TextRenderInfo info = (TextRenderInfo) data;
      if (!info.getText().isBlank()) {
        names.add(info.getFont().getFontProgram().getFontNames().getFontName());
      }
    });
    return names;
  }

  /** The stroke colors on the first page of everything which is stroked as a line or path, e.g. underlines, in drawing order. */
  public static List<Color> strokeColorsOfPaths(File pdf) throws IOException {
    List<Color> colors = new ArrayList<>();
    onFirstPage(pdf, EventType.RENDER_PATH, data -> {
      PathRenderInfo info = (PathRenderInfo) data;
      if ((info.getOperation() & PathRenderInfo.STROKE) != 0) {
        colors.add(info.getStrokeColor());
      }
    });
    return colors;
  }

  private static void onFirstPage(File pdf, EventType eventType, Consumer<IEventData> handler) throws IOException {
    try (PdfDocument document = new PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(pdf))) {
      new PdfCanvasProcessor(listener(eventType, handler)).processPageContent(document.getFirstPage());
    }
  }

  public static int pageCount(File pdf) throws IOException {
    try (PdfDocument document = new PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(pdf))) {
      return document.getNumberOfPages();
    }
  }

  /** How many characters a viewer has to interpret to show the given page, whether they are on it or not and whether
   * the page draws them itself or embeds them as form. Specman draws its texts character by character. */
  public static int textEventsOnPage(File pdf, int pageNo) throws IOException {
    int[] events = {0};
    try (PdfDocument document = new PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(pdf))) {
      new PdfCanvasProcessor(listener(EventType.RENDER_TEXT, data -> events[0]++))
        .processPageContent(document.getPage(pageNo));
    }
    return events[0];
  }

  /** Each character whose baseline lies on a page, as the character and its horizontal position, for all pages.
   * The pages are cut into tiles of the given height from the top. Characters closer to the edge of a tile than the
   * given distance are left out, as it depends on rounding which one of two neighbour tiles they belong to. */
  public static List<String> characters(File pdf, float tileHeight, float edgeDistance) throws IOException {
    List<String> characters = new ArrayList<>();
    try (PdfDocument document = new PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(pdf))) {
      for (int pageNo = 1; pageNo <= document.getNumberOfPages(); pageNo++) {
        float pageHeight = document.getPage(pageNo).getPageSize().getHeight();
        new PdfCanvasProcessor(listener(EventType.RENDER_TEXT, data -> {
          for (TextRenderInfo character : ((TextRenderInfo) data).getCharacterRenderInfos()) {
            float x = character.getBaseline().getStartPoint().get(0);
            float y = character.getBaseline().getStartPoint().get(1);
            float distanceFromTileTop = (pageHeight - y) % tileHeight;
            boolean onPage = y >= 0 && y < pageHeight;
            boolean nearTileEdge = distanceFromTileTop < edgeDistance || tileHeight - distanceFromTileTop < edgeDistance;
            if (onPage && !nearTileEdge) {
              characters.add(character.getText() + String.format(Locale.ROOT, "@%.1f", x));
            }
          }
        })).processPageContent(document.getPage(pageNo));
      }
    }
    return characters;
  }

  private static IEventListener listener(EventType eventType, Consumer<IEventData> handler) {
    return new IEventListener() {
      @Override
      public void eventOccurred(IEventData data, EventType type) {
        handler.accept(data);
      }

      @Override
      public Set<EventType> getSupportedEvents() {
        return Collections.singleton(eventType);
      }
    };
  }
}
