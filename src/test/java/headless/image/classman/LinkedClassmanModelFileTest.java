package headless.image.classman;

import headless.HeadlessExtension;
import headless.ModelCopyLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.editarea.image.classman.LinkedClassmanImageEditArea;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static builder.BuilderFactory.diagramm;
import static builder.BuilderFactory.sequence;
import static builder.BuilderFactory.simple;
import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A diagram which the model links to in a model file is shown with the looks of the profile of that file, and Specman
 * never writes the file. */
@ExtendWith(HeadlessExtension.class)
class LinkedClassmanModelFileTest {
  private static final int ENTITY_FILL = 0xfff2b3;
  private static final int GREEN_FILL = 0xc8f0c8;
  private static final long CHANGE_TIMEOUT_MS = 10_000;
  private static final String DIAGRAM = "classdiagram \"Kunden\" (aaaaaaaa) {\n"
    + "    class Kunde (04de91aa) at(20, 20) <<Entity>> (7b2f90c1)\n}\n";
  private static final String MODEL_FILE = "=== PROFILE ===\n"
    + "stereotype Entity (7b2f90c1) label \"Entity\" style(fill=\"#fff2b3\")\n"
    + "=== MODEL ===\n"
    + "=== DIAGRAMS ===\n"
    + "diagram (aaaaaaaa) classdiagram \"Kunden\" `\n" + DIAGRAM + "`\n";

  private static LinkedClassmanImageEditArea load(Path directory, String link) throws IOException {
    Files.writeString(directory.resolve("bank.clm"), MODEL_FILE, StandardCharsets.UTF_8);
    File nsd = diagramm()
      .withMainSequence(sequence().withStep(simple("first").withLinkedClassmanDiagram(link)))
      .persist();
    new ModelCopyLoader(specman).loadModelCopy(nsd, directory);
    return (LinkedClassmanImageEditArea) ((ClassmanImageEditArea) specman.findStepByStepID("1").getFirstEditArea()
      .asTextArea().getParent().getEditAreaAt(1));
  }

  private static boolean hasColor(BufferedImage image, int rgb) {
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        if ((image.getRGB(x, y) & 0xffffff) == rgb) {
          return true;
        }
      }
    }
    return false;
  }

  /** Scenario: The link names the diagram in a model file. The class is drawn in the color which the profile gives its
   * stereotype, and the source is the one of the file. */
  @Test
  void testDiagramHasLooksOfProfile(@TempDir Path directory) throws IOException {
    LinkedClassmanImageEditArea area = load(directory, "classman://./bank.clm#aaaaaaaa,Kunden");

    assertFalse(area.isPlaceholder());
    assertEquals(DIAGRAM, area.getSource());
    assertTrue(hasColor(area.getFullSizeImage(), ENTITY_FILL));
  }

  /** Scenario: Specman never writes into a model file. The diagram has no file to save, and the user can't edit it. */
  @Test
  void testModelFileIsNeverWritten(@TempDir Path directory) throws IOException {
    LinkedClassmanImageEditArea area = load(directory, "classman://./bank.clm#aaaaaaaa,Kunden");

    assertNull(area.linkedFile());
    assertFalse(area.needsSaving());
    assertFalse(area.isDiagramEditable());
  }

  /** Scenario: The model has no diagram with this ID. The area shows a placeholder, and the model keeps the link. */
  @Test
  void testDiagramWhichTheModelDoesNotHaveShowsPlaceholder(@TempDir Path directory) throws IOException {
    LinkedClassmanImageEditArea area = load(directory, "classman://./bank.clm#deadbeef,Gone");

    assertTrue(area.isPlaceholder());
    assertEquals("classman://./bank.clm#deadbeef,Gone", area.getLink());
  }

  private static boolean showsColorSoon(LinkedClassmanImageEditArea area, int rgb) throws InterruptedException {
    long end = System.currentTimeMillis() + CHANGE_TIMEOUT_MS;
    while (System.currentTimeMillis() < end) {
      if (hasColor(area.getFullSizeImage(), rgb)) {
        return true;
      }
      Thread.sleep(50);
    }
    return false;
  }

  /** Scenario: The diagram is part of the window. Somebody saves the model file with another color for the stereotype.
   * The diagram shows the new color without anything being done in Specman. */
  @Test
  void testDiagramFollowsChangeOfProfile(@TempDir Path directory) throws Exception {
    LinkedClassmanImageEditArea area = load(directory, "classman://./bank.clm#aaaaaaaa,Kunden");
    area.addNotify();

    Files.writeString(directory.resolve("bank.clm"), MODEL_FILE.replace("#fff2b3", "#c8f0c8"), StandardCharsets.UTF_8);

    assertTrue(showsColorSoon(area, GREEN_FILL));
    area.removeNotify();
  }

  /** Scenario: The link names a diagram which the model doesn't have yet, so there is a placeholder. When the model file
   * is saved with the diagram, the placeholder goes. */
  @Test
  void testPlaceholderGoesWhenModelHasTheDiagram(@TempDir Path directory) throws Exception {
    LinkedClassmanImageEditArea area = load(directory, "classman://./bank.clm#deadbeef,Kunden");
    area.addNotify();

    Files.writeString(directory.resolve("bank.clm"), MODEL_FILE.replace("aaaaaaaa", "deadbeef"), StandardCharsets.UTF_8);

    assertTrue(showsColorSoon(area, ENTITY_FILL));
    assertFalse(area.isPlaceholder());
    area.removeNotify();
  }
}
