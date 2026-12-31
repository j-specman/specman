package specman.editarea.image;

import org.junit.jupiter.api.Test;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.editarea.image.plantuml.PlantUmlImageEditArea;

import javax.swing.JFileChooser;
import javax.swing.JMenuItem;
import javax.swing.JRadioButton;
import java.awt.Component;
import java.awt.Container;
import java.io.File;

import static classman.diagram.kind.SequenceDiagramKind.KIND_SEQUENCE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static specman.i18n.Messages.i18n;

/** For a new diagram of a kind which can be linked, the dialog offers to link the file instead of taking its content. */
class SourceFileChooserTest {

  private static JRadioButton radioButton(SourceFileChooser chooser, String messageKey) {
    return find(chooser.storagePanel(), i18n(messageKey));
  }

  private static JRadioButton find(Component component, String text) {
    if (component instanceof JRadioButton button && text.equals(button.getText())) {
      return button;
    }
    if (component instanceof Container container) {
      for (Component child : container.getComponents()) {
        JRadioButton found = find(child, text);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  @Test
  void storageDefaultsToEmbedded() {
    SourceFileChooser chooser = new SourceFileChooser(ClassmanImageEditArea.FILE_KIND, null, true);

    assertTrue(radioButton(chooser, "dialog.sourcefile.embedded").isSelected());
    assertFalse(chooser.isLinkedSelected());
    assertTrue(chooser.isEmptyDiagramButtonEnabled());
  }

  @Test
  void linkedStorageDisablesEmptyDiagram() {
    SourceFileChooser chooser = new SourceFileChooser(ClassmanImageEditArea.FILE_KIND, null, true);

    radioButton(chooser, "dialog.sourcefile.linked").doClick();

    assertTrue(chooser.isLinkedSelected());
    assertFalse(chooser.isEmptyDiagramButtonEnabled());

    radioButton(chooser, "dialog.sourcefile.embedded").doClick();

    assertTrue(chooser.isEmptyDiagramButtonEnabled());
  }

  @Test
  void importIntoExistingDiagramDoesNotOfferLinking() {
    SourceFileChooser chooser = new SourceFileChooser(ClassmanImageEditArea.FILE_KIND, null, false);

    assertNull(chooser.storagePanel());
    assertFalse(chooser.isLinkedSelected());
  }

  @Test
  void kindWhichCantBeLinkedDoesNotOfferIt() {
    SourceFileChooser chooser = new SourceFileChooser(PlantUmlImageEditArea.FILE_KIND, null, true);

    assertNull(chooser.storagePanel());
  }

  private static JMenuItem menuItem(SourceFileChooser chooser, String messageKey) {
    for (Component item : chooser.emptyDiagramMenu().getComponents()) {
      if (item instanceof JMenuItem menuItem && i18n(messageKey).equals(menuItem.getText())) {
        return menuItem;
      }
    }
    return null;
  }

  /** The button for an empty diagram of the Classman dialog opens a menu with the kinds of diagram. */
  @Test
  void emptyDiagramMenuOffersTheKindsOfDiagram() {
    SourceFileChooser chooser = new SourceFileChooser(ClassmanImageEditArea.FILE_KIND, null, true);

    assertEquals(3, chooser.emptyDiagramMenu().getComponentCount());
    assertNotNull(menuItem(chooser, "dialog.classman.empty.class"));
    assertNotNull(menuItem(chooser, "dialog.classman.empty.sequence"));
    assertNotNull(menuItem(chooser, "dialog.classman.empty.sketch"));
  }

  /** Choosing a kind in the menu ends the dialog with an empty diagram of that kind. */
  @Test
  void choosingAKindStartsAnEmptyDiagramOfIt() {
    SourceFileChooser chooser = new SourceFileChooser(ClassmanImageEditArea.FILE_KIND, null, true);

    menuItem(chooser, "dialog.classman.empty.sequence").doClick();
    SourceFileChoice choice = chooser.resultOf(JFileChooser.CANCEL_OPTION);

    assertTrue(choice.isEmptyDiagram());
    assertEquals(KIND_SEQUENCE, choice.emptyDiagramKeyword());
  }

  /** The kinds which have only one type of diagram have no menu, the button creates the diagram at once. */
  @Test
  void kindWithOneTypeHasNoMenu() {
    SourceFileChooser chooser = new SourceFileChooser(PlantUmlImageEditArea.FILE_KIND, null, true);

    assertNull(chooser.emptyDiagramMenu());
    chooser.chooseEmptyDiagram(null);
    SourceFileChoice choice = chooser.resultOf(JFileChooser.CANCEL_OPTION);

    assertTrue(choice.isEmptyDiagram());
    assertNull(choice.emptyDiagramKeyword());
  }

  private static SourceFileChooser chooserWithSelected(String fileName, boolean newDiagram) {
    SourceFileChooser chooser = new SourceFileChooser(ClassmanImageEditArea.FILE_KIND, null, newDiagram);
    chooser.setSelectedFile(new File(fileName));
    return chooser;
  }

  /** A model file can only be linked: Open, or a double click, doesn't end the dialog while the diagram would be embedded. */
  @Test
  void modelFileIsNotApprovedForEmbedding() {
    SourceFileChooser chooser = chooserWithSelected("bank.clm", true);

    assertFalse(chooser.isSelectionApprovable());
  }

  @Test
  void modelFileIsApprovedForLinking() {
    SourceFileChooser chooser = chooserWithSelected("bank.clm", true);

    radioButton(chooser, "dialog.sourcefile.linked").doClick();

    assertTrue(chooser.isSelectionApprovable());
  }

  /** Importing the source of a file into a diagram which exists takes the source, so a model file is no use there. */
  @Test
  void modelFileIsNotApprovedForImport() {
    assertFalse(chooserWithSelected("bank.CLM", false).isSelectionApprovable());
  }

  @Test
  void diagramFileIsApprovedForEmbedding() {
    assertTrue(chooserWithSelected("hilfe.cld", true).isSelectionApprovable());
  }
}
