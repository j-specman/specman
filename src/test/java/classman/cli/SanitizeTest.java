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

/** {@code classman --sanitize} writes a model file as the application saves it, so that whoever shows its diagrams without
 * loading the model sees what the model says. */
class SanitizeTest {
  private static final String SAMPLE = "src/test/resources/classman/model/v001/sample.clm";

  private static File copyOfSample(Path directory) throws IOException {
    Path file = directory.resolve("bank.clm");
    Files.writeString(file, Files.readString(Path.of(SAMPLE), StandardCharsets.UTF_8).replace("\r\n", "\n"),
      StandardCharsets.UTF_8);
    return file.toFile();
  }

  private static String contentOf(File file) throws IOException {
    return Files.readString(file.toPath(), StandardCharsets.UTF_8);
  }

  /** The diagram in a file which somebody wrote by hand has only the minimal form of its class: afterwards it has what the
   * model says, which Specman shows without the model. */
  @Test
  void diagramGetsWhatTheModelSays(@TempDir Path directory) throws Exception {
    File file = copyOfSample(directory);
    assertFalse(new ClmFileExcerpts(contentOf(file)).diagram("aaaaaaaa").source.contains("eroeffneKonto"));

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.startsWith("SANITIZED"), result.toString());
    assertTrue(new ClmFileExcerpts(contentOf(file)).diagram("aaaaaaaa").source.contains("eroeffneKonto"));
  }

  /** A stereotype which a hand written file gives no metaclass applies to Element, and the file says so afterwards. */
  @Test
  void stereotypeGetsItsMetaclass(@TempDir Path directory) throws Exception {
    File file = copyOfSample(directory);
    Files.writeString(file.toPath(), contentOf(file).replace(" for Element label \"Service\"", " label \"Service\""),
      StandardCharsets.UTF_8);
    assertFalse(contentOf(file).contains("stereotype Service (7b2f90c2) for"));

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(contentOf(file).contains("stereotype Service (7b2f90c2) for Element label \"Service\""));
  }

  /** A file which has this form already is not written again. */
  @Test
  void sanitizedFileStaysAsItIs(@TempDir Path directory) throws Exception {
    File file = copyOfSample(directory);
    ClassmanCLIFT.sanitize(file);
    String afterFirstRun = contentOf(file);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertEquals("OK", result.stdout.strip());
    assertEquals(afterFirstRun, contentOf(file));
  }

  /** What is no model file is reported and left alone. */
  @Test
  void fileWhichIsNoModelIsRefused(@TempDir Path directory) throws Exception {
    File file = directory.resolve("bank.clm").toFile();
    Files.writeString(file.toPath(), "this is no model", StandardCharsets.UTF_8);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.startsWith("ERROR"), result.toString());
    assertTrue(result.stderr.contains("Invalid model file"), result.toString());
    assertEquals("this is no model", contentOf(file));
  }

  @Test
  void missingFileIsReported(@TempDir Path directory) {
    CLIResult result = ClassmanCLIFT.sanitize(directory.resolve("gone.clm").toFile());

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("File not found"), result.toString());
  }

  /** A diagram whose content can't be read is reported with its address, all such diagrams at once, and nothing is written. */
  @Test
  void diagramWhichCanNotBeReadIsReported(@TempDir Path directory) throws Exception {
    File file = copyOfSample(directory);
    String broken = contentOf(file).replace("lifeline Sachbearbeiter (11111111) at(40) : Person", "lifeline !!! ((")
      .replace("box (b1b1b1b1) at(40, 30) size(120, 60) \"Anmelden\"", "box !!! ((");
    Files.writeString(file.toPath(), broken, StandardCharsets.UTF_8);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("diagram \"Konto eröffnen\" (bbbbbbbb)"), result.toString());
    assertTrue(result.stderr.contains("diagram \"Anmeldemaske\" (cccccccc)"), result.toString());
    assertEquals(broken, contentOf(file));
  }

  /** A content of another kind than the envelope names can't be put right. */
  @Test
  void diagramOfOtherKindThanEnvelopeIsReported(@TempDir Path directory) throws Exception {
    File file = copyOfSample(directory);
    Files.writeString(file.toPath(), contentOf(file).replace("diagram (cccccccc) sketchdiagram", "diagram (cccccccc) classdiagram"),
      StandardCharsets.UTF_8);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("diagram \"Anmeldemaske\" (cccccccc): the envelope says classdiagram"),
      result.toString());
  }

  /** The ID and the name in the content are brought to the ones of the envelope, and the change is listed. */
  @Test
  void contentTakesIdAndNameOfEnvelope(@TempDir Path directory) throws Exception {
    File file = copyOfSample(directory);
    Files.writeString(file.toPath(), contentOf(file)
      .replace("classdiagram \"Kundenübersicht\" (aaaaaaaa) {", "classdiagram \"Alter Name\" (aaaaaaa1) {"),
      StandardCharsets.UTF_8);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("the ID in the content was aaaaaaa1"), result.toString());
    assertTrue(result.stdout.contains("the name in the content was \"Alter Name\""), result.toString());
    String source = new ClmFileExcerpts(contentOf(file)).diagram("aaaaaaaa").source;
    assertTrue(source.contains("Kundenübersicht (aaaaaaaa)"), source);
    assertEquals("OK", ClassmanCLIFT.sanitize(file).stdout.strip());
  }

  /** An agent renames a class in the model and doesn't touch the diagrams, relying on the sanitizer: the diagram has the
   * new name afterwards, and the change is listed. */
  @Test
  void renamedClassShowsInTheDiagram(@TempDir Path directory) throws Exception {
    File file = copyOfSample(directory);
    ClassmanCLIFT.sanitize(file);
    Files.writeString(file.toPath(), contentOf(file).replaceFirst("class Kunde [(]04de91aa[)]", "class Debitor (04de91aa)"),
      StandardCharsets.UTF_8);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("diagram \"Kundenübersicht\" (aaaaaaaa): class \"Debitor\" (04de91aa): name \"Kunde\" -> \"Debitor\""),
      result.toString());
    String source = new ClmFileExcerpts(contentOf(file)).diagram("aaaaaaaa").source;
    assertTrue(source.contains("class Debitor (04de91aa)"), source);
    assertFalse(source.contains("Kunde (04de91aa)"), source);
  }

  /** A member and the label of a relation which are changed in the model are changed in the diagram, each one listed. */
  @Test
  void changedMemberAndRelationLabelAreListed(@TempDir Path directory) throws Exception {
    File file = copyOfSample(directory);
    ClassmanCLIFT.sanitize(file);
    Files.writeString(file.toPath(), contentOf(file).replaceFirst("-name [(]0a0a0a01[)]", "-vorname (0a0a0a01)")
      .replaceFirst("\"besitzt\"", "\"hat\""), StandardCharsets.UTF_8);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("class \"Kunde\" (04de91aa): attribute changed: -name (0a0a0a01)"), result.toString());
    assertTrue(result.stdout.contains("-vorname (0a0a0a01)"), result.toString());
    assertTrue(result.stdout.contains("relation (e0000001): label \"besitzt\" -> \"hat\""), result.toString());
  }

  private static final String MODEL_WITH_TWO_CLASSES = """
    === PROFILE ===
    === MODEL ===
    class Kunde (04de91aa)
    interface Zahlbar (d4e5f6a7)
    === DIAGRAMS ===
    diagram (aaaaaaaa) classdiagram "Uebersicht" `
    classdiagram "Uebersicht" (aaaaaaaa) {
    %s
    }
    `
    """;

  private static File fileWithDiagramContent(Path directory, String content) throws IOException {
    Path file = directory.resolve("bank.clm");
    Files.writeString(file, MODEL_WITH_TWO_CLASSES.formatted(content), StandardCharsets.UTF_8);
    return file.toFile();
  }

  /** A class of a diagram which has no ID, or an ID which the model doesn't know, or another kind of class there, is
   * reported, with all others at once, and nothing is written. */
  @Test
  void unknownClassOfDiagramIsReported(@TempDir Path directory) throws Exception {
    File file = fileWithDiagramContent(directory, """
          class Kunde (04de91aa) at(20, 20)
          class Ghost (99999999) at(200, 20)
          class Anonym at(400, 20)
          class Zahlbar (d4e5f6a7) at(600, 20)""");
    String before = contentOf(file);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("diagram \"Uebersicht\" (aaaaaaaa): class \"Ghost\" (99999999): the model has nothing with this ID"),
      result.toString());
    assertTrue(result.stderr.contains("class \"Anonym\" has no ID"), result.toString());
    assertTrue(result.stderr.contains("class \"Zahlbar\" (d4e5f6a7): the model has an interface with this ID, the diagram class"),
      result.toString());
    assertEquals(before, contentOf(file));
  }

  /** A relation of a diagram which the model doesn't have is reported. */
  @Test
  void unknownRelationOfDiagramIsReported(@TempDir Path directory) throws Exception {
    File file = fileWithDiagramContent(directory, """
          class Kunde (04de91aa) at(20, 20)
          interface Zahlbar (d4e5f6a7) at(300, 20)
          implements (e9999999) 04de91aa -> d4e5f6a7""");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("diagram \"Uebersicht\" (aaaaaaaa): relation (e9999999): the model has nothing with this ID"),
      result.toString());
  }

  /** A class or relation which a diagram has twice is reported with the address of the diagram, and nothing is written:
   * the diagram shows an element of the model in one place only, so the diagram can't be drawn, and the editor refuses
   * it. */
  @Test
  void elementPlacedTwiceIsReported(@TempDir Path directory) throws Exception {
    File twiceClass = fileWithDiagramContent(directory, """
          class Kunde (04de91aa) at(20, 20)
          class Kunde (04de91aa) at(300, 20)""");
    String before = contentOf(twiceClass);

    CLIResult result = ClassmanCLIFT.sanitize(twiceClass);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("diagram \"Uebersicht\" (aaaaaaaa): The ID 04de91aa is used by more than one element"),
      result.toString());
    assertEquals(before, contentOf(twiceClass));
    File twiceRelation = fileWithDiagramContent(directory, """
          class Kunde (04de91aa) at(20, 20)
          class Konto (c3d4e5f6) at(300, 20)
          association (e0000001) 04de91aa -> c3d4e5f6
          association (e0000001) 04de91aa -> c3d4e5f6""");
    assertTrue(ClassmanCLIFT.sanitize(twiceRelation).stderr.contains("The ID e0000001 is used by more than one element"));
  }

  /** The classes which the model knows are fine. */
  @Test
  void knownClassesAreAccepted(@TempDir Path directory) throws Exception {
    File file = fileWithDiagramContent(directory, """
          class Kunde (04de91aa) at(20, 20)
          interface Zahlbar (d4e5f6a7) at(300, 20)""");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
  }

  private static final String MODEL_WITH_SEQUENCE = """
    === PROFILE ===
    stereotype Entity (7b2f90c1)
    === MODEL ===
    package Core (22220000)
    class Debitor (04de91aa)
    === DIAGRAMS ===
    diagram (bbbbbbbb) sequencediagram "Ablauf" `
    sequencediagram "Ablauf" (bbbbbbbb) {
    %s
    }
    `
    """;

  private static File fileWithSequenceContent(Path directory, String content) throws IOException {
    Path file = directory.resolve("bank.clm");
    Files.writeString(file, MODEL_WITH_SEQUENCE.formatted(content), StandardCharsets.UTF_8);
    return file.toFile();
  }

  /** The type of a lifeline which names a class by ID shows the name which the class has now, and the change is listed. */
  @Test
  void typeOfLifelineFollowsRenamedClass(@TempDir Path directory) throws Exception {
    File file = fileWithSequenceContent(directory, "    lifeline Kunde (11111111) at(40) : Kunde type(04de91aa)");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("diagram \"Ablauf\" (bbbbbbbb): lifeline \"Kunde\" (11111111): type \"Kunde\" -> \"Debitor\""),
      result.toString());
    String source = new ClmFileExcerpts(contentOf(file)).diagram("bbbbbbbb").source;
    assertTrue(source.contains(": Debitor type(04de91aa)"), source);
    assertEquals("OK", ClassmanCLIFT.sanitize(file).stdout.strip());
  }

  /** A type which is a free text names no class, so the model has nothing to say about it. */
  @Test
  void typeWithoutClassStaysAsItIs(@TempDir Path directory) throws Exception {
    File file = fileWithSequenceContent(directory, "    lifeline Person (11111111) at(40) : Mensch");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(new ClmFileExcerpts(contentOf(file)).diagram("bbbbbbbb").source.contains(": Mensch"));
  }

  /** A type which names something which is no class of the model can't be put right, all of them are reported. */
  @Test
  void unknownTypeReferenceIsReported(@TempDir Path directory) throws Exception {
    File file = fileWithSequenceContent(directory, """
          lifeline A (11111111) at(40) : A type(99999999)
          lifeline B (22222222) at(240) : B type(22220000)""");
    String before = contentOf(file);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("diagram \"Ablauf\" (bbbbbbbb): lifeline \"A\" (11111111): type(99999999): the model has nothing with this ID"),
      result.toString());
    assertTrue(result.stderr.contains("lifeline \"B\" (22222222): type(22220000): the ID belongs to a package of the model, not to a class"),
      result.toString());
    assertEquals(before, contentOf(file));
  }

  /** The stereotype of a lifeline and of a fragment shows the name which the profile has now, and each is listed. */
  @Test
  void stereotypeTextsFollowTheProfile(@TempDir Path directory) throws Exception {
    File file = fileWithSequenceContent(directory, """
          lifeline Kunde (11111111) at(40) <<Alt>> (7b2f90c1)
          fragment (fffffff1) alt <<Alt>> (7b2f90c1) "x" covers 11111111 {
            operand { }
          }""");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("lifeline \"Kunde\" (11111111): stereotype <<Alt>> -> <<Entity>>"), result.toString());
    assertTrue(result.stdout.contains("fragment alt \"x\" (fffffff1): stereotype <<Alt>> -> <<Entity>>"), result.toString());
    String source = new ClmFileExcerpts(contentOf(file)).diagram("bbbbbbbb").source;
    assertFalse(source.contains("<<Alt>>"), source);
    assertEquals("OK", ClassmanCLIFT.sanitize(file).stdout.strip());
  }

  /** A class whose stereotype applies to another metaclass than its kind is reported: the editor can't give it. A
   * stereotype for Classifier fits. */
  @Test
  void stereotypeWhichDoesNotApplyToAClassIsReported(@TempDir Path directory) throws Exception {
    File file = copyOfSample(directory);
    Files.writeString(file.toPath(), contentOf(file).replace("(7b2f90c1) for Classifier", "(7b2f90c1) for Interface"),
      StandardCharsets.UTF_8);
    String before = contentOf(file);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("The stereotype Entity of Kunde applies to Interface, not to Class."), result.toString());
    assertEquals(before, contentOf(file));
  }

  /** The same for the stereotype of a lifeline or fragment of a sequence diagram. */
  @Test
  void stereotypeWhichDoesNotApplyToLifelineOrFragmentIsReported(@TempDir Path directory) throws Exception {
    File file = fileWithSequenceContent(directory, """
          lifeline Kunde (11111111) at(40) <<Entity>> (7b2f90c1)
          fragment (fffffff1) alt <<Entity>> (7b2f90c1) covers 11111111 {
            operand { }
          }""");
    Files.writeString(file.toPath(), contentOf(file).replace("stereotype Entity (7b2f90c1)",
      "stereotype Entity (7b2f90c1) for Class"), StandardCharsets.UTF_8);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("lifeline \"Kunde\" (11111111): stereotype <<Entity>>: it applies to Class, not to Lifeline"),
      result.toString());
    assertTrue(result.stderr.contains("fragment alt (fffffff1): stereotype <<Entity>>: it applies to Class, not to CombinedFragment"),
      result.toString());
  }

  /** A stereotype for Lifeline and one for CombinedFragment are fine where they stand. */
  @Test
  void stereotypeWhichAppliesToLifelineAndFragmentIsAccepted(@TempDir Path directory) throws Exception {
    File lifelineFile = fileWithSequenceContent(directory, "          lifeline Kunde (11111111) at(40) <<Entity>> (7b2f90c1)");
    Files.writeString(lifelineFile.toPath(), contentOf(lifelineFile).replace("stereotype Entity (7b2f90c1)",
      "stereotype Entity (7b2f90c1) for Lifeline"), StandardCharsets.UTF_8);

    CLIResult result = ClassmanCLIFT.sanitize(lifelineFile);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
  }

  /** A stereotype ID which the profile doesn't have, or which is the one of something else, can't be put right. */
  @Test
  void unknownStereotypeOfSequenceIsReported(@TempDir Path directory) throws Exception {
    File file = fileWithSequenceContent(directory, """
          lifeline Kunde (11111111) at(40) <<Ghost>> (99999999)
          fragment (fffffff1) alt <<Debitor>> (04de91aa) covers 11111111 {
            operand { }
          }""");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("lifeline \"Kunde\" (11111111): stereotype <<Ghost>>: the model has nothing with this ID"),
      result.toString());
    assertTrue(result.stderr.contains("fragment alt (fffffff1): stereotype <<Debitor>>: the ID belongs to a class of the model, not to a stereotype"),
      result.toString());
  }


  private static final String MODEL_WITH_SKETCH = """
    === PROFILE ===
    stereotype Entity (7b2f90c1) for SketchIcon
    === MODEL ===
    package Core (22220000)
    class Debitor (04de91aa)
    === DIAGRAMS ===
    diagram (cccccccc) sketchdiagram "Context" `
    sketchdiagram "Context" (cccccccc) {
    %s
    }
    `
    """;

  private static File fileWithSketchContent(Path directory, String content) throws IOException {
    Path file = directory.resolve("bank.clm");
    Files.writeString(file, MODEL_WITH_SKETCH.formatted(content), StandardCharsets.UTF_8);
    return file.toFile();
  }

  /** The name of an icon which names a stereotype by ID shows the name which the profile has now, and the change is listed. */
  @Test
  void iconNameFollowsTheProfile(@TempDir Path directory) throws Exception {
    File file = fileWithSketchContent(directory, "    icon (1c0c0c01) at(5, 6) size(24, 24) \"Old\" (7b2f90c1)");

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("icon at (5, 6): stereotype \"Old\" -> \"Entity\""), result.toString());
    String source = new ClmFileExcerpts(contentOf(file)).diagram("cccccccc").source;
    assertTrue(source.contains("\"Entity\" (7b2f90c1)"), source);
    assertEquals("OK", ClassmanCLIFT.sanitize(file).stdout.strip());
  }

  /** An icon without an ID which names a stereotype of the profile gets the ID, one with a name the profile doesn't know
   * stays as it is. */
  @Test
  void iconWithoutIdGetsItByName(@TempDir Path directory) throws Exception {
    File file = fileWithSketchContent(directory, """
          icon (1c0c0c01) at(5, 6) size(24, 24) "Entity"
          icon (1c0c0c02) at(40, 6) size(24, 24) "Ghost"
      """);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_SUCCESS, result.exitState, result.toString());
    assertTrue(result.stdout.contains("icon at (5, 6): stereotype \"Entity\" gets its ID 7b2f90c1"), result.toString());
    String source = new ClmFileExcerpts(contentOf(file)).diagram("cccccccc").source;
    assertTrue(source.contains("\"Entity\" (7b2f90c1)"), source);
    assertTrue(source.contains("\"Ghost\"\n"), source);
  }

  /** A stereotype ID which the profile doesn't have, or which is the one of something else, can't be put right. */
  @Test
  void unknownStereotypeOfIconIsReported(@TempDir Path directory) throws Exception {
    File file = fileWithSketchContent(directory, """
          icon (1c0c0c01) at(5, 6) size(24, 24) "Ghost" (99999999)
          icon (1c0c0c02) at(40, 6) size(24, 24) "Debitor" (04de91aa)
      """);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("icon at (5, 6): stereotype \"Ghost\": the model has nothing with this ID"), result.toString());
    assertTrue(result.stderr.contains("icon at (40, 6): stereotype \"Debitor\": the ID belongs to a class of the model, not to a stereotype"),
      result.toString());
  }

  /** An icon which is no SVG which can be shown is reported with the stereotype it belongs to. */
  @Test
  void iconWhichCanNotBeShownIsReported(@TempDir Path directory) throws Exception {
    File file = directory.resolve("bank.clm").toFile();
    Files.writeString(file.toPath(), """
      === PROFILE ===
      stereotype Entity (7b2f90c1) icon `this is no svg`
      stereotype Service (7b2f90c2) icon `<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16"><rect width="16" height="16"/></svg>`
      === MODEL ===
      === DIAGRAMS ===
      """, StandardCharsets.UTF_8);

    CLIResult result = ClassmanCLIFT.sanitize(file);

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("stereotype \"Entity\" (7b2f90c1): the icon is not an SVG which can be shown"),
      result.toString());
    assertFalse(result.stderr.contains("Service"), result.toString());
  }
  @Test
  void fileArgumentIsRequired() {
    CLIResult result = ClassmanCLIFT.call("--sanitize");

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("Usage: classman --sanitize <file>"), result.toString());
  }

  @Test
  void unknownOptionNamesTheValidOnes() {
    CLIResult result = ClassmanCLIFT.call("--nonsense");

    assertEquals(EXIT_ERROR, result.exitState, result.toString());
    assertTrue(result.stderr.contains("Unknown option: --nonsense. Valid options: --sanitize"), result.toString());
  }

  /** A call with an option which asks for an operation doesn't open the window, a file to open and the option which names
   * the diagram to show do. */
  @Test
  void onlyOperationsAreCommandLineCalls() {
    assertTrue(ClassmanCLI.isCLIInvocation(new String[] {"--sanitize", "bank.clm"}));
    assertFalse(ClassmanCLI.isCLIInvocation(new String[] {"bank.clm", "--open-diagram", "aaaaaaaa"}));
    assertFalse(ClassmanCLI.isCLIInvocation(new String[] {"--open-diagram", "aaaaaaaa", "bank.clm"}));
    assertFalse(ClassmanCLI.isCLIInvocation(new String[0]));
  }
}
