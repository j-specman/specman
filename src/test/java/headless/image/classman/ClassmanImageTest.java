package headless.image.classman;

import headless.HeadlessExtension;
import net.atlanticbb.tantlinger.ui.text.actions.ImageAction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import specman.editarea.EditContainer;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.view.AbstractSchrittView;
import specman.view.EinfacherSchrittView;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static headless.HeadlessExtension.specman;
import static headless.pdf.PdfReader.fontNamesOfTexts;
import static headless.pdf.PdfReader.text;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A Classman class diagram is added from the file with its source. The source is persisted as readable text, and the
 * diagram is laid out and rendered from it. */
@ExtendWith(HeadlessExtension.class)
class ClassmanImageTest {

  private static final String ORDERS = """
    classdiagram {
        class Order (a0000001) <<Entity>> {
            -number : String
        }
        class OrderLine (b0000002)
        composition a0000001 1 -> * b0000002 "consists of"
    }
    """;
  private static final String MESSAGE_KEY_REFUSED = "msg.classman.file.invalid";
  private static final String VACATION = """
    // {"classmanVersion":"0.1","modelType":"SequenceDiagramModel_V001"}
    sequencediagram "Request vacation" {
        lifeline Employee (11111111) : Person
        lifeline Portal (22222222)
        message 11111111 -> 22222222 "submit request"
        return 22222222 -> 11111111 "confirmed"
    }
    """;

  private static final String GESTURE = """
    // {"classmanVersion":"0.1","modelType":"SketchDiagramModel_V001"}
    sketchdiagram "Gesture" {
        box (b1b1b1b1) at(40, 30) size(120, 60) "Save"
        ellipse (e1e1e1e1) at(240, 30) size(80, 60) "Done"
        line from b1b1b1b1 to e1e1e1e1 arrows(end)
    }
    """;

  /** Scenario: The user chooses a class diagram file with the image button. The diagram is added after the text and
   * rendered, and a single undo takes it out again. */
  @Test
  void testChosenFileIsAddedAsDiagram(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();

    addImage(classdiagramFile(directory, ORDERS));

    assertTrue(container.getEditAreaAt(1) instanceof ClassmanImageEditArea, "A diagram must follow the text");
    ClassmanImageEditArea diagram = (ClassmanImageEditArea) container.getEditAreaAt(1);
    assertEquals(ORDERS, diagram.getSource());
    assertTrue(diagram.getFullSizeImage().getWidth() > 0, "The diagram must be rendered");
    assertEquals(List.of(), specman.shownMessages());

    specman.undo();

    assertFalse(hasSecondArea(container), "a single undo must take the diagram out");
  }

  /** Scenario: The diagram is painted with Graphics2D, so its picture must show something. */
  @Test
  void testDiagramIsPainted(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();
    addImage(classdiagramFile(directory, ORDERS));
    ClassmanImageEditArea diagram = (ClassmanImageEditArea) container.getEditAreaAt(1);

    assertTrue(hasVisiblePixel(diagram.getFullSizeImage()), "the diagram must be painted");
  }

  /** Scenario: A source with a syntax error is refused with a message, nothing is added. */
  @Test
  void testSourceWithSyntaxErrorIsRefused(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();

    addImage(classdiagramFile(directory, "classdiagram { class }"));

    assertFalse(hasSecondArea(container), "no diagram must be added");
    assertEquals(List.of(MESSAGE_KEY_REFUSED), specman.shownMessages());
  }

  /** Scenario: A source which refers to a class ID it doesn't have can't be laid out and is refused too. */
  @Test
  void testSourceWithUnknownClassIdIsRefused(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();

    addImage(classdiagramFile(directory, "classdiagram { class A (aaaaaaaa)\nassociation aaaaaaaa -> 99999999 }"));

    assertFalse(hasSecondArea(container), "no diagram must be added");
    assertEquals(List.of(MESSAGE_KEY_REFUSED), specman.shownMessages());
  }

  /** Scenario: A backtick would end the source in the model file. It is refused, even in a comment. */
  @Test
  void testSourceWithBacktickIsRefused(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();

    addImage(classdiagramFile(directory, "classdiagram {\n// don't use `this`\nclass A\n}"));

    assertFalse(hasSecondArea(container), "no diagram must be added");
    assertEquals(List.of(MESSAGE_KEY_REFUSED), specman.shownMessages());
  }

  /** Scenario: The source is saved as text between backticks, and the saved file holds no image data. */
  @Test
  void testSavedFileHoldsTheSourceAsText(@TempDir Path directory) throws IOException {
    containerOfNewStep();
    addImage(classdiagramFile(directory, ORDERS));

    String saved = Files.readString(save(directory).toPath(), StandardCharsets.UTF_8);

    assertTrue(saved.contains("type=classman"), "image type");
    assertTrue(saved.contains("`" + ORDERS + "`"), "source in backticks");
    assertFalse(saved.contains("%, type=png"), "no bitmap must be stored for a diagram");
  }

  /** Scenario: The saved diagram is loaded again with the same source and rendered. */
  @Test
  void testSourceSurvivesSavingAndLoading(@TempDir Path directory) throws IOException {
    containerOfNewStep();
    addImage(classdiagramFile(directory, ORDERS));

    specman.diagrammLaden(save(directory));

    assertEquals(ORDERS, reloadedDiagram().getSource());
    assertTrue(reloadedDiagram().getFullSizeImage().getWidth() > 0, "The reloaded diagram must be rendered");
  }

  /** Scenario: An agent edits the source in the file. The edited source is shown after loading. */
  @Test
  void testSourceEditedInTheFileIsShownAfterLoading(@TempDir Path directory) throws IOException {
    containerOfNewStep();
    addImage(classdiagramFile(directory, ORDERS));
    File file = save(directory);
    String edited = Files.readString(file.toPath(), StandardCharsets.UTF_8).replace("OrderLine", "Position");
    Files.writeString(file.toPath(), edited, StandardCharsets.UTF_8);

    specman.diagrammLaden(file);

    assertEquals(ORDERS.replace("OrderLine", "Position"), reloadedDiagram().getSource());
  }

  /** Scenario: An agent leaves a syntax error in the source. The file can still be loaded, the diagram shows the
   * problem, and the source is kept so that it can be repaired. */
  @Test
  void testBrokenSourceInTheFileStillLoads(@TempDir Path directory) throws IOException {
    containerOfNewStep();
    addImage(classdiagramFile(directory, ORDERS));
    File file = save(directory);
    String broken = Files.readString(file.toPath(), StandardCharsets.UTF_8).replace("class OrderLine", "clas OrderLine");
    Files.writeString(file.toPath(), broken, StandardCharsets.UTF_8);

    specman.diagrammLaden(file);

    assertTrue(reloadedDiagram().getSource().contains("clas OrderLine"), "the source must be kept as it is");
    assertTrue(reloadedDiagram().getFullSizeImage().getWidth() > 0, "a picture of the problem must be shown");
  }

  /** Scenario: A sequence diagram file is chosen like a class diagram file. It is shown as a diagram, painted, and its
   * source survives saving and loading. */
  @Test
  void testSequenceDiagramIsAddedAndPersisted(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();

    addImage(classdiagramFile(directory, VACATION));

    ClassmanImageEditArea diagram = (ClassmanImageEditArea) container.getEditAreaAt(1);
    assertEquals(VACATION, diagram.getSource());
    assertTrue(hasVisiblePixel(diagram.getFullSizeImage()), "the sequence diagram must be painted");
    assertEquals(List.of(), specman.shownMessages());

    save(directory);
    specman.diagrammLaden(directory.resolve("classman.nsd").toFile());

    assertEquals(VACATION, reloadedDiagram().getSource());
  }

  /** Scenario: A sketch diagram file is chosen like a class diagram file. It is shown as a diagram, painted, its source
   * survives saving and loading, and its texts are real PDF text. */
  @Test
  void testSketchDiagramIsAddedPersistedAndExported(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();

    addImage(classdiagramFile(directory, GESTURE));

    ClassmanImageEditArea diagram = (ClassmanImageEditArea) container.getEditAreaAt(1);
    assertEquals(GESTURE, diagram.getSource());
    assertTrue(hasVisiblePixel(diagram.getFullSizeImage()), "the sketch diagram must be painted");
    assertEquals(List.of(), specman.shownMessages());

    save(directory);
    specman.diagrammLaden(directory.resolve("classman.nsd").toFile());
    assertEquals(GESTURE, reloadedDiagram().getSource());

    File pdf = directory.resolve("sketch.pdf").toFile();
    specman.exportPdf(pdf, "A4", true, false);

    assertEquals(List.of(), specman.shownMessages());
    String pdfText = text(pdf);
    assertTrue(pdfText.contains("Save"), pdfText);
    assertTrue(pdfText.contains("Done"), pdfText);
  }

  /** Scenario: The texts of a sequence diagram are real PDF text too. */
  @Test
  void testSequenceDiagramTextsAreRealPdfText(@TempDir Path directory) throws IOException {
    containerOfNewStep();
    addImage(classdiagramFile(directory, VACATION));
    File pdf = directory.resolve("sequence.pdf").toFile();

    specman.exportPdf(pdf, "A4", true, false);

    assertEquals(List.of(), specman.shownMessages());
    String pdfText = text(pdf);
    assertTrue(pdfText.contains("submit request"), pdfText);
    assertTrue(pdfText.contains("Employee"), pdfText);
  }

  /** Scenario: The texts of the diagram are real PDF text, because the diagram is a vector graphic in the PDF. */
  @Test
  void testDiagramTextsAreRealPdfText(@TempDir Path directory) throws IOException {
    containerOfNewStep();
    addImage(classdiagramFile(directory, ORDERS));
    specman.layoutComponents();
    File pdf = directory.resolve("classman.pdf").toFile();

    specman.exportPdf(pdf, "A4", true, false);

    assertEquals(List.of(), specman.shownMessages());
    String pdfText = text(pdf);
    assertTrue(pdfText.contains("consists of"), pdfText);
    assertTrue(pdfText.contains("OrderLine"), pdfText);
  }

  /** Scenario: A diagram with added, removed and changed elements is rendered with the colors of Specman's change
   * sets, and its texts are still real PDF text. */
  @Test
  void testChangeMarksAreRenderedAndExported(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();
    addImage(classdiagramFile(directory, """
      classdiagram {
          class Order was(yellow, Bestellung) (a0000001) {
              -number change(added, yellow) : String
              -note change(removed, blue)
          }
          class Invoice (b0000002) change(added, lilac)
          association change(removed, pink) a0000001 -> b0000002 "billed by"
      }
      """));
    specman.layoutComponents();
    File pdf = directory.resolve("classman-changes.pdf").toFile();

    specman.exportPdf(pdf, "A4", true, false);

    assertTrue(((ClassmanImageEditArea) container.getEditAreaAt(1)).getFullSizeImage().getWidth() > 0,
      "The marked diagram must be rendered");
    assertEquals(List.of(), specman.shownMessages());
    assertTrue(text(pdf).contains("billed by"), text(pdf));
  }

  /** Scenario: A note and a relation with a font of their own are exported with these fonts, so the names which the
   * SVG uses are the ones the PDF export knows. The classes keep the standard font, which proves that the fonts in the
   * PDF are the ones of the note and the relation. */
  @Test
  void testStyledNoteAndRelationAreExportedWithTheirFonts(@TempDir Path directory) throws IOException {
    containerOfNewStep();
    addImage(classdiagramFile(directory, """
      classdiagram {
          class Hello (a0000001)
          class World (b0000002)
          association style(font=CourierPrime, textcolor="#ff0000") a0000001 -> b0000002 "typed"
          note style(font=SitkaDisplay) "serif"
      }
      """));
    specman.layoutComponents();
    File pdf = directory.resolve("classman-styled.pdf").toFile();

    specman.exportPdf(pdf, "A4", true, false);

    assertEquals(List.of(), specman.shownMessages());
    Set<String> fonts = fontNamesOfTexts(pdf);
    assertTrue(fonts.stream().anyMatch(name -> name.contains("SitkaDisplay")), fonts.toString());
    assertTrue(fonts.stream().anyMatch(name -> name.contains("CourierPrime")), fonts.toString());
    assertTrue(fonts.stream().anyMatch(name -> name.contains("Roboto")), fonts.toString());
  }

  /** Scenario: The font Comic Neue is shipped with Specman, so a note set in it is exported with that font. */
  @Test
  void testComicNoteIsExportedWithComicFont(@TempDir Path directory) throws IOException {
    containerOfNewStep();
    addImage(classdiagramFile(directory, """
      classdiagram {
          class Hello (a0000001)
          note style(font=ComicNeue) "handwritten"
      }
      """));
    specman.layoutComponents();
    File pdf = directory.resolve("classman-comic.pdf").toFile();

    specman.exportPdf(pdf, "A4", true, false);

    assertEquals(List.of(), specman.shownMessages());
    Set<String> fonts = fontNamesOfTexts(pdf);
    assertTrue(fonts.stream().anyMatch(name -> name.contains("ComicNeue")), fonts.toString());
  }

  private static EditContainer containerOfNewStep() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    specman.focus(step);
    return step.getFirstEditArea().asTextArea().getParent();
  }

  private static boolean hasVisiblePixel(BufferedImage image) {
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        if ((image.getRGB(x, y) >>> 24) != 0) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean hasSecondArea(EditContainer container) {
    try {
      container.getEditAreaAt(1);
      return true;
    }
    catch (IndexOutOfBoundsException noSecondArea) {
      return false;
    }
  }

  private static File classdiagramFile(Path directory, String content) throws IOException {
    Path file = directory.resolve("orders.cld");
    Files.writeString(file, content, StandardCharsets.UTF_8);
    return file.toFile();
  }

  private static void addImage(File file) {
    specman.answerImageFileChoiceWith(file);
    specman.doEdit(ImageAction.class);
    specman.layoutComponents();
  }

  private static File save(Path directory) {
    File file = directory.resolve("classman.nsd").toFile();
    specman.setDiagrammDatei(file);
    specman.diagrammSpeichern(false);
    return file;
  }

  private static ClassmanImageEditArea reloadedDiagram() {
    AbstractSchrittView step = specman.findStepByStepID("1");
    EditContainer container = step.getFirstEditArea().asTextArea().getParent();
    return (ClassmanImageEditArea) container.getEditAreaAt(1);
  }
}
