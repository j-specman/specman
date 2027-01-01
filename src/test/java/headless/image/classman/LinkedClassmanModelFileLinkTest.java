package headless.image.classman;

import headless.HeadlessExtension;
import headless.ModelCopyLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import specman.editarea.image.PictureLink;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.editarea.image.classman.LinkedClassmanImageEditArea;

import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

import static builder.BuilderFactory.diagramm;
import static builder.BuilderFactory.sequence;
import static builder.BuilderFactory.simple;
import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A diagram out of a model file which has a link to another diagram of the model: the link in the picture leads to the
 * ID of that diagram, and only the link does. */
@ExtendWith(HeadlessExtension.class)
class LinkedClassmanModelFileLinkTest {
  private static final int AREA_WIDTH = 900;
  private static final int AREA_HEIGHT = 500;
  private static final int SCAN_STEP = 3;
  private static final String FIRST = "classdiagram \"Kunden\" (aaaaaaaa) {\n"
    + "    class Kunde (04de91aa) at(20, 20)\n"
    + "    link (c1c1c1c1) at(300, 20) <<classdiagram>> \"classman://#bbbbbbbb,Bestellungen\"\n}\n";
  private static final String SECOND = "classdiagram \"Bestellungen\" (bbbbbbbb) {\n}\n";
  private static final String MODEL_FILE = "=== PROFILE ===\n=== MODEL ===\n=== DIAGRAMS ===\n"
    + "diagram (aaaaaaaa) classdiagram \"Kunden\" `\n" + FIRST + "`\n"
    + "diagram (bbbbbbbb) classdiagram \"Bestellungen\" `\n" + SECOND + "`\n";

  private static LinkedClassmanImageEditArea load(Path directory, String link) throws Exception {
    Files.writeString(directory.resolve("bank.clm"), MODEL_FILE, StandardCharsets.UTF_8);
    File nsd = diagramm()
      .withMainSequence(sequence().withStep(simple("first").withLinkedClassmanDiagram(link)))
      .persist();
    new ModelCopyLoader(specman).loadModelCopy(nsd, directory);
    LinkedClassmanImageEditArea area = (LinkedClassmanImageEditArea) ((ClassmanImageEditArea) specman
      .findStepByStepID("1").getFirstEditArea().asTextArea().getParent().getEditAreaAt(1));
    SwingUtilities.invokeAndWait(() -> {
      area.setSize(AREA_WIDTH, AREA_HEIGHT);
      area.doLayout();
    });
    SwingUtilities.invokeAndWait(area::doLayout);
    return area;
  }

  private static Set<String> targetsFoundBy(LinkedClassmanImageEditArea area) {
    Set<String> found = new TreeSet<>();
    for (int y = 0; y < AREA_HEIGHT; y += SCAN_STEP) {
      for (int x = 0; x < AREA_WIDTH; x += SCAN_STEP) {
        PictureLink link = area.linkedDiagramAt(new Point(x, y));
        found.add(link == null ? "-" : link.diagramId());
      }
    }
    return found;
  }

  /** Scenario: The diagram comes out of a model file. Somewhere on the picture is the link to another diagram, it leads
   * to the ID of that diagram; the rest of the picture leads nowhere. */
  @Test
  void testLinkLeadsToItsDiagram(@TempDir Path directory) throws Exception {
    LinkedClassmanImageEditArea area = load(directory, "classman://./bank.clm#aaaaaaaa,Kunden");

    Set<String> found = targetsFoundBy(area);

    assertEquals(Set.of("-", "bbbbbbbb"), found);
  }

  /** Scenario: Hovering over the link shows the link of the diagram it leads to: the file of the diagram which is shown,
   * the ID and the name of the other one. Anywhere else the tooltip is the link of the diagram which is shown. */
  @Test
  void testTooltipIsLinkOfTargetDiagram(@TempDir Path directory) throws Exception {
    String link = "classman://./bank.clm#aaaaaaaa,Kunden";
    LinkedClassmanImageEditArea area = load(directory, link);
    Point onLink = pointOnLink(area);

    assertEquals("classman://./bank.clm#bbbbbbbb,Bestellungen", tooltipAt(area, onLink));
    assertEquals(link, tooltipAt(area, new Point(-20, -20)));
  }

  private static Point pointOnLink(LinkedClassmanImageEditArea area) {
    for (int y = 0; y < AREA_HEIGHT; y += SCAN_STEP) {
      for (int x = 0; x < AREA_WIDTH; x += SCAN_STEP) {
        if (area.linkedDiagramAt(new Point(x, y)) != null) {
          return new Point(x, y);
        }
      }
    }
    throw new AssertionError("No link found in the picture");
  }

  private static String tooltipAt(LinkedClassmanImageEditArea area, Point point) {
    return area.getToolTipText(new MouseEvent(area, MouseEvent.MOUSE_MOVED, 0, 0, point.x, point.y, 0, false));
  }

  /** Scenario: A point outside the area leads nowhere. */
  @Test
  void testPointOutsideLeadsNowhere(@TempDir Path directory) throws Exception {
    LinkedClassmanImageEditArea area = load(directory, "classman://./bank.clm#aaaaaaaa,Kunden");

    assertNull(area.linkedDiagramAt(new Point(-20, -20)));
  }
}
