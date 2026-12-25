package headless.pdf;

import headless.HeadlessExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A diagram which doesn't fit onto a single page is exported as tiles, each of them a page of its own. */
@ExtendWith(HeadlessExtension.class)
class PdfTilingTest {

  private static final float A4_HEIGHT = 842;
  private static final int STEP_COUNT = 150;
  private static final float EDGE_DISTANCE = 0.5f;

  @TempDir
  Path directory;

  private File singlePagePdf;
  private File tiledPdf;

  @BeforeEach
  void exportDiagramBothWays() {
    for (int i = 1; i <= STEP_COUNT; i++) {
      specman.clickNewSimpleStep().getFirstEditArea().asTextArea().setText("Step number " + i + " with a text of its own");
    }
    singlePagePdf = directory.resolve("single.pdf").toFile();
    tiledPdf = directory.resolve("tiled.pdf").toFile();
    specman.exportPdf(singlePagePdf, "A4", true, false);
    specman.exportPdf(tiledPdf, "A4", true, true);
  }

  /** Cutting the diagram into tiles neither loses nor doubles a character, wherever the tile edges fall. */
  @Test
  void testTileEdges() throws IOException {
    List<String> onSinglePage = PdfReader.characters(singlePagePdf, A4_HEIGHT, EDGE_DISTANCE);
    List<String> onTiles = PdfReader.characters(tiledPdf, A4_HEIGHT, EDGE_DISTANCE);

    Collections.sort(onSinglePage);
    Collections.sort(onTiles);
    assertEquals(onSinglePage, onTiles);
  }

  /** A viewer has to interpret only what belongs onto the tile it shows, not the whole diagram for every tile. */
  @Test
  void testTilesWithOwnContent() throws IOException {
    int pageCount = PdfReader.pageCount(tiledPdf);
    int eventsOfWholeDiagram = PdfReader.textEventsOnPage(singlePagePdf, 1);

    assertTrue(pageCount > 3, "diagram too short to be tiled: " + pageCount + " pages");
    for (int pageNo = 1; pageNo <= pageCount; pageNo++) {
      int eventsOfTile = PdfReader.textEventsOnPage(tiledPdf, pageNo);
      assertTrue(eventsOfTile < eventsOfWholeDiagram / 2,
        "page " + pageNo + " has " + eventsOfTile + " characters of " + eventsOfWholeDiagram + " in the whole diagram");
    }
  }
}
