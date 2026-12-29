package classman.app;

import classman.diagram.common.editor.EditorTexts;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.Metaclass_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The form in which the user changes the name, label, colors and tag keys of a stereotype. */
class StereotypePanelTest {
  private ClassmanModel_LIMO model;
  private Stereotype_LIMO entity;
  private Stereotype_LIMO service;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    entity = model.createStereotype("7b2f90c1", "Entity");
    entity.label.set("Entity");
    entity.tagKeys.set(List.of("TABLENAME", "OWNER"));
    entity.style.get().fill = "#fff2b3";
    service = model.createStereotype("7b2f90c2", "Service");
    service.label.set("Dienst");
  }

  private StereotypePanel panelOf(Stereotype_LIMO stereotype) {
    return new StereotypePanel(stereotype, new StereotypeNameCheck(model), new EditorTexts(Locale.ENGLISH));
  }

  @Test
  void showsWhatTheStereotypeHas() {
    StereotypePanel panel = panelOf(entity);

    assertEquals("Entity", panel.nameField().getText());
    assertEquals("Entity", panel.labelField().getText());
    assertEquals(List.of("TABLENAME", "OWNER"), panel.properties().tagKeys);
    assertEquals("#fff2b3", panel.properties().style.fill);
  }

  /** A label of its own is shown as it is. */
  @Test
  void showsLabelOfItsOwn() {
    assertEquals("Dienst", panelOf(service).labelField().getText());
  }

  /** The label doesn't follow the name: no label means that only the icon is shown. */
  @Test
  void labelDoesNotFollowName() {
    StereotypePanel panel = panelOf(entity);

    panel.nameField().setText("Aggregate");

    assertEquals("Entity", panel.labelField().getText());
  }

  /** An empty label is no label: nothing is stored. */
  @Test
  void emptyLabelIsNoLabel() {
    StereotypePanel panel = panelOf(entity);

    panel.labelField().setText("  ");

    assertNull(panel.properties().label);
    panel.labelField().setText("Root");
    assertEquals("Root", panel.properties().label);
  }

  /** A stereotype without label shows only its icon, so one of the two is needed to accept the form. */
  @Test
  void labelOrIconIsRequired() {
    StereotypePanel panel = panelOf(entity);

    panel.labelField().setText("");
    assertFalse(panel.isAcceptable());
    assertEquals(AppTexts.STEREOTYPE_LABEL_OR_ICON_MISSING, panel.problem());

    panel.iconChooser().use(GOOD_SVG);
    assertTrue(panel.isAcceptable());
    assertNull(panel.properties().label);
  }

  /** The problem of the name comes before the one of the missing label and icon. */
  @Test
  void problemOfNameComesBeforeMissingLabelAndIcon() {
    StereotypePanel panel = panelOf(entity);

    panel.labelField().setText("");
    panel.nameField().setText("Service");

    assertEquals(AppTexts.stereotypeNameTaken("Service"), panel.problem());
  }

  /** The keys of the stereotype are the ones of the list, and a key which is typed and forgotten counts too. */
  @Test
  void tagKeysComeFromTheList() {
    StereotypePanel panel = panelOf(entity);

    panel.tagKeysEditor().keyField().setText("SCHEMA");

    assertEquals(List.of("TABLENAME", "OWNER", "SCHEMA"), panel.properties().tagKeys);
    panel.tagKeysEditor().keyList().setSelectedIndex(0);
    panel.tagKeysEditor().removeSelected();
    assertEquals(List.of("OWNER", "SCHEMA"), panel.properties().tagKeys);
  }

  /** A text which is typed as a tag key and is none keeps the form from being accepted, so that it is not lost silently. */
  @Test
  void typedTextWhichIsNoKeyIsAProblem() {
    StereotypePanel panel = panelOf(entity);

    panel.tagKeysEditor().keyField().setText("OWNER    bla");

    assertFalse(panel.isAcceptable());
    assertEquals(AppTexts.tagKeyInvalid("OWNER    bla"), panel.problem());
    panel.tagKeysEditor().keyField().setText("");
    assertTrue(panel.isAcceptable());
  }

  /** The metaclass is the one of the stereotype, Element for all as long as nothing else was chosen. */
  @Test
  void metaclassStartsWithTheOneOfTheStereotype() {
    entity.appliesTo.set(Metaclass_V001.LIFELINE);

    assertEquals(Metaclass_V001.LIFELINE, panelOf(entity).properties().appliesTo);
    assertEquals(Metaclass_V001.ELEMENT, panelOf(service).properties().appliesTo);
  }

  /** The box offers all metaclasses, and what the user chooses is what the properties say. */
  @Test
  void chosenMetaclassIsPartOfThePropertiesAndCountsAsChange() {
    StereotypePanel panel = panelOf(entity);
    int[] calls = {0};
    panel.whenValidityMayHaveChanged(() -> calls[0]++);
    assertEquals(Metaclass_V001.values().length, panel.metaclassChooser().getItemCount());

    panel.metaclassChooser().choose(Metaclass_V001.INTERFACE);

    assertEquals(Metaclass_V001.INTERFACE, panel.properties().appliesTo);
    assertEquals(1, calls[0]);
  }

  /** Choosing the metaclass which is chosen is no change. */
  @Test
  void choosingTheSameMetaclassIsNoChange() {
    StereotypePanel panel = panelOf(entity);
    int[] calls = {0};
    panel.whenValidityMayHaveChanged(() -> calls[0]++);

    panel.metaclassChooser().choose(Metaclass_V001.ELEMENT);

    assertEquals(0, calls[0]);
  }

  /** A stereotype which is only a picture of a sketch has no label, colors or tag keys: they are cleared and greyed. */
  @Test
  void sketchIconClearsAndGreysWhatItDoesNotUse() {
    StereotypePanel panel = panelOf(entity);

    panel.metaclassChooser().choose(Metaclass_V001.SKETCH_ICON);

    StereotypeProperties properties = panel.properties();
    assertNull(properties.label);
    assertNull(properties.style.fill);
    assertTrue(properties.tagKeys.isEmpty());
    assertFalse(panel.labelField().isEnabled());
    assertFalse(panel.tagKeysEditor().isEnabled());
  }

  /** The picture of a sketch icon shows the icon alone, not a class which has the stereotype. */
  @Test
  void sketchIconPreviewShowsOnlyTheIcon() {
    StereotypePanel panel = panelOf(entity);
    assertFalse(panel.previewTexts().isEmpty());

    panel.metaclassChooser().choose(Metaclass_V001.SKETCH_ICON);
    assertFalse(panel.previewShowsIcon());
    panel.iconChooser().use(GOOD_SVG);

    assertTrue(panel.previewShowsIcon());
    assertTrue(panel.previewTexts().isEmpty());
  }

  /** The icon is what such a stereotype consists of, so it is required instead of "label or icon". */
  @Test
  void sketchIconNeedsIcon() {
    StereotypePanel panel = panelOf(entity);

    panel.metaclassChooser().choose(Metaclass_V001.SKETCH_ICON);

    assertFalse(panel.isAcceptable());
    assertEquals(AppTexts.STEREOTYPE_ICON_REQUIRED, panel.problem());
    panel.iconChooser().use(GOOD_SVG);
    assertTrue(panel.isAcceptable());
  }

  /** Another metaclass makes label, colors and tag keys usable again, as empty ones. */
  @Test
  void leavingSketchIconEnablesTheFieldsAgain() {
    StereotypePanel panel = panelOf(entity);
    panel.metaclassChooser().choose(Metaclass_V001.SKETCH_ICON);

    panel.metaclassChooser().choose(Metaclass_V001.CLASS);

    assertTrue(panel.labelField().isEnabled());
    assertTrue(panel.tagKeysEditor().isEnabled());
    assertEquals("", panel.labelField().getText());
  }

  /** A stereotype which is a sketch icon already is shown as such: greyed, without what it can't have. */
  @Test
  void existingSketchIconStartsGreyed() {
    service.appliesTo.set(Metaclass_V001.SKETCH_ICON);
    service.icon.set(GOOD_SVG);

    StereotypePanel panel = panelOf(service);

    assertFalse(panel.labelField().isEnabled());
    assertTrue(panel.isAcceptable());
    assertNull(panel.properties().label);
  }

  /** What the dialog doesn't show, the font of the style, is kept. */
  @Test
  void restOfTheStyleIsKept() {
    entity.style.get().fontSize = 14;

    assertEquals(14, panelOf(entity).properties().style.fontSize);
  }

  @Test
  void nameWhichIsRefusedIsAProblem() {
    StereotypePanel panel = panelOf(entity);
    assertTrue(panel.isAcceptable());
    assertNull(panel.problem());

    panel.nameField().setText("Service");
    assertFalse(panel.isAcceptable());
    assertEquals(AppTexts.stereotypeNameTaken("Service"), panel.problem());

    panel.nameField().setText("");
    assertFalse(panel.isAcceptable());

    panel.nameField().setText("Entity");
    assertTrue(panel.isAcceptable());
  }

  /** The name field lets only characters in which a name can have, typed or pasted, like the field for the name of a meta
   * tag in Specman. */
  @Test
  void nameFieldRefusesInvalidCharacters() {
    StereotypePanel panel = panelOf(entity);

    panel.nameField().setText("Two Words");
    assertEquals("Entity", panel.nameField().getText());
    panel.nameField().setText("Domain_Value2");
    assertEquals("Domain_Value2", panel.nameField().getText());
    panel.nameField().setText("Dömain");
    assertEquals("Domain_Value2", panel.nameField().getText());
  }

  /** A name which a file has and which is not valid is shown as it is, with the problem, so that the user can correct it. */
  @Test
  void invalidNameOfFileIsShownWithProblem() {
    Stereotype_LIMO handWritten = model.createStereotype("7b2f90c3", "Two Words");
    handWritten.label.set("Hand");

    StereotypePanel panel = panelOf(handWritten);

    assertEquals("Two Words", panel.nameField().getText());
    assertEquals(AppTexts.stereotypeNameInvalid("Two Words"), panel.problem());
  }

  @Test
  void validityListenerHearsOfChanges() {
    StereotypePanel panel = panelOf(entity);
    int[] calls = {0};
    panel.whenValidityMayHaveChanged(() -> calls[0]++);

    panel.nameField().setText("Other");

    assertTrue(calls[0] > 0);
  }

  private static final String GOOD_SVG =
    "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"16\" height=\"16\"><rect width=\"16\" height=\"16\"/></svg>";

  /** The icon the user chooses is part of the properties, and the picture shows it on the class. */
  @Test
  void iconIsPartOfThePropertiesAndThePreview() {
    StereotypePanel panel = panelOf(entity);
    assertNull(panel.properties().iconSvg);
    assertFalse(panel.previewShowsIcon());

    panel.iconChooser().use(GOOD_SVG);

    assertEquals(GOOD_SVG, panel.properties().iconSvg);
    assertTrue(panel.previewShowsIcon());
  }

  /** What is to say about the icon shows in the message area, and doesn't keep the form from being accepted. */
  @Test
  void noticeOfTheIconIsInTheMessageAreaAndNoProblem() {
    StereotypePanel panel = panelOf(entity);
    assertNull(panel.message());

    panel.iconChooser().use(GOOD_SVG.replace("<rect", "<!--" + "x".repeat(StereotypeIconChooser.SIZE_WARNING_BYTES)
      + "--><rect"));

    assertEquals(panel.iconChooser().notice(), panel.message());
    assertTrue(panel.isAcceptable());
  }

  /** A problem of the form comes before the notice of the icon. */
  @Test
  void problemComesBeforeTheNotice() {
    StereotypePanel panel = panelOf(entity);
    panel.iconChooser().use(GOOD_SVG.replace("<rect", "<!--" + "x".repeat(StereotypeIconChooser.SIZE_WARNING_BYTES)
      + "--><rect"));

    panel.nameField().setText("Service");

    assertEquals(AppTexts.stereotypeNameTaken("Service"), panel.message());
  }

  /** A label which another stereotype shows too is a warning in the message area, which doesn't keep the form from being
   * accepted: the user may want it. A stereotype without label shows none, so it clashes with nothing. */
  @Test
  void labelWhichAnotherStereotypeShowsIsOnlyAWarning() {
    StereotypePanel panel = panelOf(entity);
    assertNull(panel.message());

    panel.labelField().setText("Dienst");
    assertEquals(AppTexts.stereotypeLabelShared("Dienst"), panel.message());
    assertTrue(panel.isAcceptable());

    model.createStereotype("7b2f90c3", "Plain");
    panel.labelField().setText("Plain");
    assertNull(panel.message());

    panel.labelField().setText("Unique");
    assertNull(panel.message());
  }

  /** The name is not only warned about, a name which another stereotype has is refused. */
  @Test
  void nameWhichAnotherStereotypeHasIsStillAProblem() {
    StereotypePanel panel = panelOf(entity);

    panel.nameField().setText("Service");

    assertEquals(AppTexts.stereotypeNameTaken("Service"), panel.message());
    assertFalse(panel.isAcceptable());
  }

  /** The label of the stereotype itself is no clash. */
  @Test
  void ownLabelIsNoClash() {
    assertNull(panelOf(service).message());
    assertNull(panelOf(entity).message());
  }

  /** The preview shows the stereotype on a class, with what the form has now. */
  @Test
  void previewShowsLabelOfTheForm() {
    StereotypePanel panel = panelOf(entity);
    panel.labelField().setText("Root");

    assertTrue(panel.previewTexts().stream().anyMatch(text -> text.contains("Root")), panel.previewTexts().toString());
  }

  /** Without a label the preview shows the icon alone. */
  @Test
  void previewShowsOnlyTheIconWithoutLabel() {
    StereotypePanel panel = panelOf(entity);
    panel.iconChooser().use(GOOD_SVG);
    panel.labelField().setText("");

    assertTrue(panel.previewShowsIcon());
    assertTrue(panel.previewTexts().stream().noneMatch(text -> text.contains("<<")), panel.previewTexts().toString());
  }
}
