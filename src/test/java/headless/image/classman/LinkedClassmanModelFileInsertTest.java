package headless.image.classman;

import headless.HeadlessExtension;
import headless.ModelCopyLoader;
import net.atlanticbb.tantlinger.ui.text.actions.ClassmanAction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import specman.editarea.EditContainer;
import specman.editarea.image.SourceFileChoice;
import specman.editarea.image.classman.LinkedClassmanImageEditArea;
import specman.link.LinkAliases;
import specman.link.LinkLocation;
import specman.link.classman.ClassmanDiagramEntry;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static builder.BuilderFactory.diagramm;
import static builder.BuilderFactory.sequence;
import static builder.BuilderFactory.simple;
import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The user links a diagram of a model file: the file is chosen like any diagram file, then one dialog asks which diagram
 * of the model and how the link names the file. */
@ExtendWith(HeadlessExtension.class)
class LinkedClassmanModelFileInsertTest extends AbstractClassmanTest {
  private static final String KUNDEN = "classdiagram \"Kunden\" (aaaaaaaa) {\n    class Kunde (04de91aa) at(20, 20)\n}\n";
  private static final String KONTO = "sequencediagram \"Konto eroeffnen\" (bbbbbbbb) {\n    lifeline A (11111111) at(40)\n}\n";
  private static final String MODEL_FILE = "=== PROFILE ===\n=== MODEL ===\n=== DIAGRAMS ===\n"
    + "diagram (aaaaaaaa) classdiagram \"Kunden\" `\n" + KUNDEN + "`\n"
    + "diagram (bbbbbbbb) sequencediagram \"Konto eroeffnen\" `\n" + KONTO + "`\n";
  private static final String EMPTY_MODEL_FILE = "=== PROFILE ===\n=== MODEL ===\n=== DIAGRAMS ===\n";

  private static File modelFile(Path directory, String content) throws IOException {
    Path file = directory.resolve("bank.clm");
    Files.writeString(file, content, StandardCharsets.UTF_8);
    return file.toFile();
  }

  private static void insertFromModel(File file, SourceFileChoice choice, LinkLocation location, String diagramId) {
    specman.answerClassmanFileChoiceWith(choice);
    specman.answerClassmanLocationWith(location);
    specman.answerClassmanDiagramWith(diagramId);
    specman.doEdit(ClassmanAction.class);
    specman.layoutComponents();
  }

  private static String linkOf(EditContainer container) {
    return ((LinkedClassmanImageEditArea) container.getEditAreaAt(1)).getLink();
  }

  /** Scenario: The user links the file and chooses a diagram and an alias in the one dialog. The diagram shows, the link
   * names alias, ID and name, and the user was offered all diagrams of the model in the order of the file. */
  @Test
  void testDiagramOfModelIsLinked(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();
    File file = modelFile(directory, MODEL_FILE);

    insertFromModel(file, SourceFileChoice.linkedFile(file), LinkLocation.alias("bank"), "bbbbbbbb");

    LinkedClassmanImageEditArea diagram = (LinkedClassmanImageEditArea) container.getEditAreaAt(1);
    assertEquals("classman://bank#bbbbbbbb,Konto eroeffnen", linkOf(container));
    assertEquals(KONTO, diagram.getSource());
    assertFalse(diagram.isPlaceholder());
    assertEquals("bank", LinkAliases.aliasOf(file));
    List<ClassmanDiagramEntry> offered = specman.classmanDiagramsOffered().get(0);
    assertEquals(List.of("Kunden", "Konto eroeffnen"), offered.stream().map(ClassmanDiagramEntry::name).toList());
    assertEquals(List.of(), specman.shownMessages());
  }

  /** Scenario: The user cancels the dialog. No diagram is inserted. */
  @Test
  void testCancellingInsertsNothing(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();
    File file = modelFile(directory, MODEL_FILE);

    insertFromModel(file, SourceFileChoice.linkedFile(file), LinkLocation.alias("bank"), null);

    assertFalse(hasDiagram(container));
  }

  /** Scenario: The same model file is linked by two diagrams of the document, which is fine as Specman never writes it. */
  @Test
  void testModelFileCanBeLinkedSeveralTimes(@TempDir Path directory) throws IOException {
    File file = modelFile(directory, MODEL_FILE);
    EditContainer first = containerOfNewStep();
    insertFromModel(file, SourceFileChoice.linkedFile(file), LinkLocation.alias("bank"), "aaaaaaaa");
    EditContainer second = containerOfNewStep();

    insertFromModel(file, SourceFileChoice.linkedFile(file), LinkLocation.alias("bank"), "bbbbbbbb");

    assertTrue(hasDiagram(first));
    assertTrue(hasDiagram(second));
    assertEquals(List.of(), specman.shownMessages());
  }

  /** Scenario: The model has no diagrams. The user is told, and isn't asked anything. */
  @Test
  void testModelWithoutDiagramsIsRefused(@TempDir Path directory) throws IOException {
    EditContainer container = containerOfNewStep();
    File file = modelFile(directory, EMPTY_MODEL_FILE);

    insertFromModel(file, SourceFileChoice.linkedFile(file), LinkLocation.alias("bank"), "aaaaaaaa");

    assertFalse(hasDiagram(container));
    assertEquals(List.of("msg.classman.model.no.diagrams"), specman.shownMessages());
    assertEquals(List.of(), specman.classmanDiagramsOffered());
  }

  /** Scenario: A link names an alias which stands for a model file, but the model has no such diagram. Assigning the alias
   * to another file would not repair it, so the click on the placeholder asks for the file and the diagram like a new
   * link, and the link is replaced. */
  @Test
  void testPlaceholderForMissingDiagramIsRelinkedByNewLink(@TempDir Path directory) throws IOException {
    File file = modelFile(directory, MODEL_FILE);
    LinkAliases.assign(file, "bank");
    var sequence = sequence().withStep(simple("step").withLinkedClassmanDiagram("classman://bank#deadbeef,Gone"));
    new ModelCopyLoader(specman).loadModelCopy(diagramm().withMainSequence(sequence).persist(), directory);
    LinkedClassmanImageEditArea placeholder = (LinkedClassmanImageEditArea) specman.findStepByStepID("1")
      .getFirstEditArea().asTextArea().getParent().getEditAreaAt(1);
    assertTrue(placeholder.isPlaceholder());
    specman.answerFileChoicesWith(file);
    specman.answerClassmanLocationWith(LinkLocation.alias("bank"));
    specman.answerClassmanDiagramWith("aaaaaaaa");

    specman.leftClick(placeholder);

    LinkedClassmanImageEditArea relinked = (LinkedClassmanImageEditArea) specman.findStepByStepID("1")
      .getFirstEditArea().asTextArea().getParent().getEditAreaAt(1);
    assertFalse(relinked.isPlaceholder());
    assertEquals("classman://bank#aaaaaaaa,Kunden", relinked.getLink());
    assertEquals(KUNDEN, relinked.getSource());
    assertEquals(List.of(), specman.aliasesAskedFor());
  }
}
