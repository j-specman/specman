package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.ChangeTrackingControls;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.PaletteTextSetting;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tool bar of the sequence diagram editor: the order of its buttons, the buttons with variants, and what is shown
 * when a tool is armed. */
class SequencePaletteTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static Preferences testPreferences;

  /** The choice of the texts is kept in preferences, which the tests don't take from the user and don't leave to the next. */
  @BeforeAll
  static void useOwnPreferences() {
    testPreferences = Preferences.userRoot().node("specman-test-" + UUID.randomUUID());
    PaletteTextSetting.useNode(testPreferences);
  }

  @AfterAll
  static void dropOwnPreferences() throws BackingStoreException {
    PaletteTextSetting.useNode(null);
    testPreferences.removeNode();
  }

  @AfterEach
  void showTextsAgain() {
    PaletteTextSetting.setTextShown(true);
  }

  private final EditorTexts texts = new EditorTexts(Locale.ENGLISH);
  private final RecordingPaletteListener listener = new RecordingPaletteListener();
  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost("sequencediagram {\n}");
  private final SequencePalette palette = new SequencePalette(texts, listener,
    new ChangeTrackingControls(texts, host, host.changeSets(), host.renderer().changePalette(), EditorIcons.SIZE));

  private List<AbstractButton> buttons() {
    return buttonsOf(palette);
  }

  private AbstractButton button(String text) {
    return buttons().stream().filter(button -> text.equals(button.getText())).findFirst().orElse(null);
  }

  /** The buttons of the tracking of changes belong to the editor and move into each new palette, which doesn't make
   * their text larger. */
  @Test
  void textOfTrackingButtonsStaysTheSizeInNewPalettes() {
    ChangeTrackingControls tracking = new ChangeTrackingControls(texts, host, host.changeSets(),
      host.renderer().changePalette(), EditorIcons.SIZE);
    new SequencePalette(texts, listener, tracking);
    float first = tracking.trackButton().getFont().getSize2D();

    new SequencePalette(texts, listener, tracking);
    new SequencePalette(texts, listener, tracking);

    assertEquals(first, tracking.trackButton().getFont().getSize2D());
    assertEquals(first, tracking.changeSetButton().getFont().getSize2D());
  }

  /** From the top: lifelines, messages, self, create, delete, the two kinds of fragments, note, anchor, then the box and
   * the text which lie below all parts, then what every editor has. The button which switches the texts has none. */
  @Test
  void buttonsStandInTheAgreedOrder() {
    List<String> texts = buttons().stream().map(AbstractButton::getText).toList();

    assertEquals(List.of("Lifeline", "Message", "Self", "Create", "Delete", "Fragment alt", "Fragment group", "Note", "Anchor",
      "Box", "Text", "Painter", "Zoom in", "Zoom out", "Copy", "Export"), texts.subList(0, 16));
  }

  /** The buttons for the box and the text are dragged onto the diagram, and a click switches their tool on, which the
   * button shows as pressed. */
  @Test
  void boxAndTextButtonsSwitchTheirToolsOn() {
    button("Box").doClick();
    button("Text").doClick();
    palette.showFreeBoxToolArmed(false, true);

    assertEquals(List.of("freeBoxToolToggled BOX", "freeBoxToolToggled TEXT"), listener.calls);
    assertTrue(button("Text").isSelected());
    assertFalse(button("Box").isSelected());
  }

  /** The button for messages offers the messages between lifelines, and the found and lost ones. Its first variant
   * starts the tool for the synchronous message. */
  @Test
  void messageButtonStartsWithTheSynchronousMessage() {
    button("Message").doClick();

    assertEquals(List.of("messageToolToggled MESSAGE"), listener.calls);
  }

  /** The button shows the variant which is armed, and is pressed; the others are not. */
  @Test
  void armedVariantIsShownAndPressed() {
    palette.showToolArmed(MessageKind_V001.RETURN, null, null, false, false, false);

    assertTrue(button("Return").isSelected());
    assertNull(button("Message"));
    palette.showToolArmed(null, SpecialMessageTool.FOUND, null, false, false, false);
    assertTrue(button("Found").isSelected());
  }

  /** Self, create and delete have buttons of their own, which are pressed when their tool is armed. */
  @Test
  void selfCreateAndDeleteHaveButtonsOfTheirOwn() {
    button("Self").doClick();
    button("Create").doClick();
    button("Delete").doClick();
    palette.showToolArmed(MessageKind_V001.CREATE, null, null, false, false, false);

    assertEquals(List.of("specialToolToggled SELF", "messageToolToggled CREATE", "messageToolToggled DELETE"),
      listener.calls);
    assertTrue(button("Create").isSelected());
    assertFalse(button("Delete").isSelected());
    assertFalse(button("Self").isSelected());
  }

  /** The button for self messages starts the synchronous one and offers the asynchronous one too; it shows the one which
   * is armed. */
  @Test
  void selfButtonOffersTheAsynchronousVariant() {
    button("Self").doClick();
    palette.showToolArmed(null, SpecialMessageTool.SELF_ASYNC, null, false, false, false);

    assertEquals(List.of("specialToolToggled SELF"), listener.calls);
    assertTrue(button("Self async").isSelected());
    assertNull(button("Self"));
  }

  /** Fragments with two cases (alt, par) have a button of their own, the others share another one. The button of the
   * operator which is armed shows it and is pressed. */
  @Test
  void fragmentsAreSplitByTheirNumberOfCases() {
    palette.showToolArmed(null, null, FragmentOperator_V001.PAR, false, false, false);

    assertTrue(button("Fragment par").isSelected());
    assertFalse(button("Fragment group").isSelected());
    palette.showToolArmed(null, null, FragmentOperator_V001.LOOP, false, false, false);
    assertTrue(button("Fragment loop").isSelected());
    assertFalse(button("Fragment par").isSelected(), "The button keeps the variant it showed last");
  }

  /** The operators of the two buttons are told apart by the number of their cases. */
  @Test
  void operatorsOfTheButtonsMatchTheirCases() {
    SequencePalette.MULTI_OPERAND_OPERATORS.forEach(operator -> assertEquals(2, operator.initialOperandCount()));
    SequencePalette.SINGLE_OPERAND_OPERATORS.forEach(operator -> assertEquals(1, operator.initialOperandCount()));
  }

  /** With icons only, the buttons show no text: every button of the palette has an icon now. */
  @Test
  void iconsOnlyModeHidesAllTexts() {
    List<AbstractButton> all = buttons();
    all.get(all.size() - 1).doClick();

    assertTrue(all.subList(0, all.size() - 1).stream().allMatch(button -> button.getText() == null),
      "No button may keep its text, every one has an icon");
    all.get(all.size() - 1).doClick();
    assertNotNull(button("Note"));
  }

  /** What the user chose last is the look of the palettes which are made later. */
  @Test
  void textChoiceIsKept() {
    List<AbstractButton> all = buttons();
    all.get(all.size() - 1).doClick();

    assertFalse(PaletteTextSetting.isTextShown());
    assertNull(newPaletteButtons().get(0).getText());
  }

  /** A palette which is open already keeps its look when the choice is changed in another one. */
  @Test
  void openPaletteDoesNotFollowTheChoiceOfAnother() {
    SequencePalette other = newPalette();
    List<AbstractButton> otherButtons = buttonsOf(other);
    buttons().get(buttons().size() - 1).doClick();

    assertNotNull(otherButtons.get(0).getText());
  }

  private SequencePalette newPalette() {
    return new SequencePalette(texts, listener,
      new ChangeTrackingControls(texts, host, host.changeSets(), host.renderer().changePalette(), EditorIcons.SIZE));
  }

  private List<AbstractButton> newPaletteButtons() {
    return buttonsOf(newPalette());
  }

  private static List<AbstractButton> buttonsOf(SequencePalette palette) {
    List<AbstractButton> buttons = new ArrayList<>();
    for (Component component : palette.getComponents()) {
      if (component instanceof AbstractButton button) {
        buttons.add(button);
      }
    }
    return buttons;
  }

  private static boolean isDrawn(String path) {
    BufferedImage image = new BufferedImage(EditorIcons.SIZE, EditorIcons.SIZE, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = image.createGraphics();
    EditorIcons.read(path, EditorIcons.SIZE).paintIcon(null, g, 0, 0);
    g.dispose();
    for (int x = 0; x < image.getWidth(); x++) {
      for (int y = 0; y < image.getHeight(); y++) {
        if (image.getRGB(x, y) >>> 24 != 0) {
          return true;
        }
      }
    }
    return false;
  }

  /** The synchronous, asynchronous and return message have their icons, which really show something. With the icon the
   * button needs no text when the user chooses icons only. */
  @Test
  void messageVariantsHaveIcons() {
    assertTrue(isDrawn(SequenceEditorIcons.MESSAGE));
    assertTrue(isDrawn(SequenceEditorIcons.ASYNC));
    assertTrue(isDrawn(SequenceEditorIcons.DELETE));
    assertTrue(isDrawn(SequenceEditorIcons.CREATE));
    assertTrue(isDrawn(SequenceEditorIcons.SELF));
    assertTrue(isDrawn(SequenceEditorIcons.SELF_ASYNC));
    assertNotNull(button("Self").getIcon());
    List.of(SequenceEditorIcons.LIFELINE, SequenceEditorIcons.ACTOR, SequenceEditorIcons.FOUND, SequenceEditorIcons.LOST)
      .forEach(path -> assertTrue(isDrawn(path), path));
    assertNotNull(button("Lifeline").getIcon());
    assertNotNull(button("Create").getIcon());
    assertNotNull(button("Delete").getIcon());
    assertTrue(isDrawn(SequenceEditorIcons.RETURN));
    assertTrue(isDrawn(SequenceEditorIcons.ALT));
    assertTrue(isDrawn(SequenceEditorIcons.OPT));
    List.of(SequenceEditorIcons.PAR, SequenceEditorIcons.LOOP, SequenceEditorIcons.NEG, SequenceEditorIcons.BREAK,
      SequenceEditorIcons.CRITICAL, SequenceEditorIcons.GROUP).forEach(path -> assertTrue(isDrawn(path), path));
    assertNotNull(button("Message").getIcon());
    palette.showToolArmed(null, SpecialMessageTool.LOST, null, false, false, false);
    assertNotNull(button("Lost").getIcon());
    palette.showToolArmed(MessageKind_V001.ASYNC, null, null, false, false, false);
    assertNotNull(button("Async").getIcon());
  }

  /** Every fragment of the buttons has an icon: a pentagon with the first three letters of its operator. */
  @Test
  void everyFragmentHasAnIcon() {
    for (FragmentOperator_V001 operator : SequencePalette.MULTI_OPERAND_OPERATORS) {
      palette.showToolArmed(null, null, operator, false, false, false);
      assertNotNull(button("Fragment " + operator.keyword).getIcon());
    }
    for (FragmentOperator_V001 operator : SequencePalette.SINGLE_OPERAND_OPERATORS) {
      palette.showToolArmed(null, null, operator, false, false, false);
      assertNotNull(button("Fragment " + operator.keyword).getIcon(), operator.keyword);
    }
  }

  /** The standard buttons run what the window gives them. */
  @Test
  void standardButtonsAreWired() {
    button("Zoom in").doClick();
    button("Zoom out").doClick();
    button("Copy").doClick();
    button("Export").doClick();

    assertEquals(List.of("zoomedIn", "zoomedOut", "copied", "exported"), listener.calls);
  }
}
