package classman.cli;

import classman.model.v001.io.ClmFileExcerpts;
import cli.CLIResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static classman.cli.ClassmanCLI.EXIT_ERROR;
import static classman.cli.ClassmanCLI.EXIT_SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link to a diagram of the model has the name and the kind of its target, as the model says them, and a link which
 * leads nowhere is reported. */
class LinkSanitizeTest {
  private static final String MODEL = """
    === PROFILE ===
    === MODEL ===
    class Kunde (04de91aa)
    === DIAGRAMS ===
    diagram (aaaaaaaa) classdiagram "Uebersicht" `
    classdiagram "Uebersicht" (aaaaaaaa) {
    %s
    }
    `
    diagram (bbbbbbbb) sequencediagram "Ablauf" `
    sequencediagram "Ablauf" (bbbbbbbb) {
    %s
    }
    `
    diagram (cccccccc) sketchdiagram "Maske" `
    sketchdiagram "Maske" (cccccccc) {
    %s
    }
    `
    """;

  private static final String SEQUENCE_FILLER = "    lifeline A (11111111) at(40)";
  private static final String SKETCH_FILLER = "    box (b1b1b1b1) at(10, 10) size(50, 30)";

  private static File fileWith(Path directory, String classContent, String sequenceContent, String sketchContent)
    throws IOException {
    Path file = directory.resolve("bank.clm");
    Files.writeString(file, MODEL.formatted(classContent, sequenceContent, sketchContent), StandardCharsets.UTF_8);
    return file.toFile();
  }

  private static File fileWithClassContent(Path directory, String classContent) throws IOException {
    return fileWith(directory, classContent, SEQUENCE_FILLER, SKETCH_FILLER);
  }

  private static String contentOf(File file) throws IOException {
    return Files.readString(file.toPath(), StandardCharsets.UTF_8);
  }

  private static String sourceOf(File file, String diagramId) throws Exception {
    return new ClmFileExcerpts(contentOf(file)).diagram(diagramId).source;
  }

  /** The name in the URL is the name which the target has now, and the change is listed. */
  @Test
  void staleNameIsUpdated(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory,
      "    link (c1c1c1c1) at(20, 20) <<sequencediagram>> \"classman://#bbbbbbbb,Alter Name\"");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("diagram \"Uebersicht\" (aaaaaaaa): link (c1c1c1c1): name \"Alter Name\" -> \"Ablauf\""),
      result.toString());
    assertTrue(sourceOf(file, "aaaaaaaa").contains("\"classman://#bbbbbbbb,Ablauf\""), sourceOf(file, "aaaaaaaa"));
  }

  /** The stereotype of a link to a diagram is the kind of the diagram, whatever the text says. */
  @Test
  void wrongStereotypeIsCorrected(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory,
      "    link (c1c1c1c1) at(20, 20) <<classdiagram>> \"classman://#bbbbbbbb,Ablauf\"");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("link (c1c1c1c1): stereotype <<classdiagram>> -> <<sequencediagram>>"), result.toString());
    assertTrue(sourceOf(file, "aaaaaaaa").contains("<<sequencediagram>>"), sourceOf(file, "aaaaaaaa"));
  }

  /** A link without a stereotype gets the one of its target, so that Specman knows the icon from the text. */
  @Test
  void missingStereotypeIsSet(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory, "    link at(20, 20) \"classman://#cccccccc,Maske\"");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("stereotype none -> <<sketchdiagram>>"), result.toString());
    assertTrue(sourceOf(file, "aaaaaaaa").contains("<<sketchdiagram>>"), sourceOf(file, "aaaaaaaa"));
  }

  /** A link which is right already is not written again. */
  @Test
  void correctLinkStaysAsItIs(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory,
      "    link (c1c1c1c1) at(20, 20) <<sequencediagram>> \"classman://#bbbbbbbb,Ablauf\"");
    ClassmanCLIFT.sanitize(file);
    String afterFirstRun = contentOf(file);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.startsWith("OK"), result.toString());
    assertEquals(afterFirstRun, contentOf(file));
  }

  /** The links of a sequence diagram and of a sketch diagram are brought to the model as well. */
  @Test
  void linksOfOtherKindsOfDiagramAreUpdated(@TempDir Path directory) throws Exception {
    File file = fileWith(directory, "    link (c0c0c0c0) at(20, 20) \"http://example.org\" \"Wiki\"",
      "    link (c1c1c1c1) at(20, 20) <<classdiagram>> \"classman://#aaaaaaaa,alt\"",
      "    link (c2c2c2c2) at(20, 20) <<classdiagram>> \"classman://#aaaaaaaa,alt\"");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(sourceOf(file, "bbbbbbbb").contains("\"classman://#aaaaaaaa,Uebersicht\""), sourceOf(file, "bbbbbbbb"));
    assertTrue(sourceOf(file, "cccccccc").contains("\"classman://#aaaaaaaa,Uebersicht\""), sourceOf(file, "cccccccc"));
  }

  /** A link to a diagram may lead to the diagram it stands in. */
  @Test
  void linkToItsOwnDiagramIsFine(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory,
      "    link (c1c1c1c1) at(20, 20) <<classdiagram>> \"classman://#aaaaaaaa,Uebersicht\"");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
  }

  /** A link to a diagram which the model doesn't have, or to something which is not a diagram, is a problem, with all
   * others at once, and nothing is written. */
  @Test
  void unknownTargetIsReported(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory, """
          link (c1c1c1c1) at(20, 20) <<classdiagram>> "classman://#99999999,Ghost"
          link (c2c2c2c2) at(120, 20) <<classdiagram>> "classman://#04de91aa,Kunde\"""");
    String before = contentOf(file);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("diagram \"Uebersicht\" (aaaaaaaa): link (c1c1c1c1): the model has nothing with this ID"),
      result.toString());
    assertTrue(result.stderr.contains("link (c2c2c2c2): the ID belongs to a class of the model, not to a diagram"),
      result.toString());
    assertEquals(before, contentOf(file));
  }

  /** A link to a diagram with a name of its own keeps it when the diagram has another name: only the URL is updated. */
  @Test
  void ownNameOfDiagramLinkIsKept(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory,
      "    link (c1c1c1c1) at(20, 20) <<sequencediagram>> \"classman://#bbbbbbbb,Alter Name\" \"Mein Name\"");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(sourceOf(file, "aaaaaaaa").contains("\"classman://#bbbbbbbb,Ablauf\" \"Mein Name\""),
      sourceOf(file, "aaaaaaaa"));
  }

  /** A name which is still the name in the URL follows the diagram, and the change is listed. */
  @Test
  void nameEqualToUrlNameFollowsDiagram(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory,
      "    link (c1c1c1c1) at(20, 20) <<sequencediagram>> \"classman://#bbbbbbbb,Alter Name\" \"Alter Name\"");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("link (c1c1c1c1): name \"Alter Name\" -> \"Ablauf\""), result.toString());
    assertTrue(sourceOf(file, "aaaaaaaa").contains("\"classman://#bbbbbbbb,Ablauf\" \"Ablauf\""),
      sourceOf(file, "aaaaaaaa"));
  }

  /** The stereotypes of the diagrams are for links to diagrams, any other link can't have one. */
  @Test
  void builtInStereotypeOnForeignLinkIsReported(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory,
      "    link (c1c1c1c1) at(20, 20) <<classdiagram>> \"http://example.org\" \"Wiki\"");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("link (c1c1c1c1): <<classdiagram>> is for links to diagrams"), result.toString());
  }

  /** A link to anything else is left as it is. */
  @Test
  void foreignLinkStaysAsItIs(@TempDir Path directory) throws Exception {
    File file = fileWithClassContent(directory, "    link at(20, 20) \"http://example.org\" \"Wiki\"");
    String before = sourceOf(file, "aaaaaaaa");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertFalse(result.stdout.contains("link"), result.toString());
    assertEquals(before, sourceOf(file, "aaaaaaaa"));
  }
}
