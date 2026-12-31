package headless.links;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import specman.link.AliasPanel;
import specman.link.LinkLocation;
import specman.link.classman.ClassmanDiagramChooser;
import specman.link.classman.ClassmanDiagramEntry;
import specman.link.classman.ClassmanLinkAliasPanel;
import specman.link.classman.ClassmanLinkChoice;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JTextField;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static headless.SpecmanFT.findByName;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The dialog which asks how the link names a model file also asks which of the diagrams of the model is meant. */
class ClassmanLinkAliasPanelModelTest extends AbstractLinkTest {
  private static final List<ClassmanDiagramEntry> DIAGRAMS = List.of(
    new ClassmanDiagramEntry("aaaaaaaa", CLASS_KIND, "Kundenübersicht"),
    new ClassmanDiagramEntry("bbbbbbbb", SEQUENCE_KIND, "Konto eröffnen"),
    new ClassmanDiagramEntry("cccccccc", SKETCH_KIND, "Anmeldemaske"),
    new ClassmanDiagramEntry("dddddddd", CLASS_KIND, "Konto Übersicht"));

  private final List<ClassmanLinkChoice> accepted = new ArrayList<>();

  private AliasPanel panel(Path directory) {
    File file = directory.resolve("bank.clm").toFile();
    return new ClassmanLinkAliasPanel(file, DIAGRAMS, LinkLocation.relative(file, file.getParentFile()), accepted::add);
  }

  @SuppressWarnings("unchecked")
  private static JList<ClassmanDiagramEntry> list(AliasPanel panel) {
    return findByName(panel, ClassmanDiagramChooser.LIST, JList.class);
  }

  private static List<String> shownNames(AliasPanel panel) {
    JList<ClassmanDiagramEntry> list = list(panel);
    List<String> names = new ArrayList<>();
    for (int i = 0; i < list.getModel().getSize(); i++) {
      names.add(list.getModel().getElementAt(i).name());
    }
    return names;
  }

  private static void filterText(AliasPanel panel, String text) {
    findByName(panel, ClassmanDiagramChooser.TEXT_FIELD, JTextField.class).setText(text);
  }

  @SuppressWarnings("unchecked")
  private static JComboBox<String> kindBox(AliasPanel panel) {
    return findByName(panel, ClassmanDiagramChooser.KIND_BOX, JComboBox.class);
  }

  /** Scenario: The dialog opens. Nothing is chosen, so the link has no diagram yet, and the user can't confirm. */
  @Test
  void testNothingIsChosenToStartWith(@TempDir Path directory) {
    AliasPanel panel = panel(directory);
    typeAlias(panel, "bank");

    assertEquals(-1, list(panel).getSelectedIndex());
    assertEquals("classman://bank", preview(panel));
    assertFalse(okButton(panel).isEnabled());
  }

  /** Scenario: The user chooses a diagram. The link has its ID and name, and the user can confirm, which hands over the
   * alias and the diagram. */
  @Test
  void testChoosingADiagramCompletesTheLink(@TempDir Path directory) {
    AliasPanel panel = panel(directory);
    typeAlias(panel, "bank");

    list(panel).setSelectedIndex(1);

    assertEquals("classman://bank#bbbbbbbb,Konto eröffnen", preview(panel));
    click(panel, AliasPanel.OK_BUTTON);
    assertEquals(1, accepted.size());
    assertEquals(LinkLocation.alias("bank"), accepted.get(0).location());
    assertEquals("bbbbbbbb", accepted.get(0).diagramId());
    assertEquals("Konto eröffnen", accepted.get(0).diagramName());
  }

  /** Scenario: The user types a text which names of diagrams have to contain, in other case than they are written. Only
   * these remain. */
  @Test
  void testTextFilterIgnoresCase(@TempDir Path directory) {
    AliasPanel panel = panel(directory);

    filterText(panel, "KONTO");

    assertEquals(List.of("Konto eröffnen", "Konto Übersicht"), shownNames(panel));
  }

  /** Scenario: The user chose a diagram, then types a text which it doesn't contain. The choice is gone, so the link has
   * no diagram again and can't be confirmed. */
  @Test
  void testChoiceIsGoneWhenFilteredOut(@TempDir Path directory) {
    AliasPanel panel = panel(directory);
    typeAlias(panel, "bank");
    list(panel).setSelectedIndex(0);

    filterText(panel, "anmelde");

    assertEquals(-1, list(panel).getSelectedIndex());
    assertEquals("classman://bank", preview(panel));
    assertFalse(okButton(panel).isEnabled());
  }

  /** Scenario: The user chose a diagram, then types a text which it contains. The choice stays. */
  @Test
  void testChoiceStaysWhenStillShown(@TempDir Path directory) {
    AliasPanel panel = panel(directory);
    typeAlias(panel, "bank");
    list(panel).setSelectedIndex(3);

    filterText(panel, "konto");

    assertEquals("classman://bank#dddddddd,Konto Übersicht", preview(panel));
    assertTrue(okButton(panel).isEnabled());
  }

  /** Scenario: The user narrows the list to the class diagrams. The kinds on offer are those which the model has. */
  @Test
  void testKindFilter(@TempDir Path directory) {
    AliasPanel panel = panel(directory);

    assertEquals(4, kindBox(panel).getItemCount());
    kindBox(panel).setSelectedIndex(1);

    assertEquals(List.of("Kundenübersicht", "Konto Übersicht"), shownNames(panel));
  }

  /** Scenario: The user sorts alphabetically, and takes the sorting away again. */
  @Test
  void testSorting(@TempDir Path directory) {
    AliasPanel panel = panel(directory);

    findByName(panel, ClassmanDiagramChooser.SORT_BOX, JCheckBox.class).doClick(0);
    assertEquals(List.of("Anmeldemaske", "Konto eröffnen", "Konto Übersicht", "Kundenübersicht"), shownNames(panel));

    findByName(panel, ClassmanDiagramChooser.SORT_BOX, JCheckBox.class).doClick(0);
    assertEquals(List.of("Kundenübersicht", "Konto eröffnen", "Anmeldemaske", "Konto Übersicht"), shownNames(panel));
  }
}
