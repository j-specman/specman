package headless.image.classman;

import headless.HeadlessExtension;
import headless.ModelCopyLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.editarea.image.classman.LinkedClassmanImageEditArea;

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
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A diagram which the model links to follows its diagram file when somebody else changes it, unless the user has
 * changed the diagram and not saved it yet. */
@ExtendWith(HeadlessExtension.class)
class LinkedClassmanFileChangeTest {
  private static final long CHANGE_TIMEOUT_MS = 10_000;
  private static final long SILENCE_MS = 1500;
  private static final String SOURCE = "classdiagram {\n    class A (aaaaaaaa)\n}\n";
  private static final String CHANGED_BY_OTHER = "classdiagram {\n    class B (bbbbbbbb)\n}\n";
  private static final String CHANGED_BY_USER = "classdiagram {\n    class C (cccccccc)\n}\n";

  private static LinkedClassmanImageEditArea load(Path directory) throws IOException {
    Files.writeString(directory.resolve("hilfe.cld"), SOURCE, StandardCharsets.UTF_8);
    File nsd = diagramm()
      .withMainSequence(sequence().withStep(simple("first").withLinkedClassmanDiagram("classman://./hilfe.cld")))
      .persist();
    new ModelCopyLoader(specman).loadModelCopy(nsd, directory);
    LinkedClassmanImageEditArea area = (LinkedClassmanImageEditArea) ((ClassmanImageEditArea) specman
      .findStepByStepID("1").getFirstEditArea().asTextArea().getParent().getEditAreaAt(1));
    area.addNotify();
    return area;
  }

  private static boolean showsSourceSoon(LinkedClassmanImageEditArea area, String source) throws InterruptedException {
    long end = System.currentTimeMillis() + CHANGE_TIMEOUT_MS;
    while (System.currentTimeMillis() < end) {
      if (area.getSource().equals(source)) {
        return true;
      }
      Thread.sleep(50);
    }
    return false;
  }

  /** Scenario: Somebody saves the diagram file, the user did nothing to the diagram. The diagram shows the new one. */
  @Test
  void testDiagramFollowsFile(@TempDir Path directory) throws Exception {
    LinkedClassmanImageEditArea area = load(directory);

    Files.writeString(directory.resolve("hilfe.cld"), CHANGED_BY_OTHER, StandardCharsets.UTF_8);

    assertTrue(showsSourceSoon(area, CHANGED_BY_OTHER));
    area.removeNotify();
  }

  /** Scenario: The user changed the diagram and didn't save. Somebody saves the file. The diagram of the user stays, so
   * nothing the user did is lost. */
  @Test
  void testUnsavedChangeOfUserStays(@TempDir Path directory) throws Exception {
    LinkedClassmanImageEditArea area = load(directory);
    area.setSource(CHANGED_BY_USER);

    Files.writeString(directory.resolve("hilfe.cld"), CHANGED_BY_OTHER, StandardCharsets.UTF_8);
    Thread.sleep(SILENCE_MS);

    assertEquals(CHANGED_BY_USER, area.getSource());
    area.removeNotify();
  }
}
