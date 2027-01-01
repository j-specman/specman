package classman.diagram.classdiagram.editor;

import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.diagram.common.editor.AbstractEditorPalette;
import classman.diagram.common.editor.ChangeTrackingControls;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.PaletteVariant;
import classman.diagram.common.editor.VariantButton;

import javax.swing.JToggleButton;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** The tool bar of the class diagram editor. The most important element comes first, at the top. A class or a note is
 * dragged from its button onto the diagram, the button of a tool for relations is switched on and then used on the
 * diagram. The relation buttons have variants, see {@link VariantButton}. Below a separator come the buttons
 * which work on what is there already, like the format painter, so that more of them fit in later, see
 * {@link AbstractEditorPalette}. */
class EditorPalette extends AbstractEditorPalette {
  private final List<VariantButton<RelationType_V001>> relationButtons = new ArrayList<>();
  private final JToggleButton anchorToolButton = new JToggleButton();
  private final JToggleButton assocClassToolButton = new JToggleButton();
  private final JToggleButton dependencyToolButton = new JToggleButton();

  /** @param classDropped gets the kind of the class which the class button creates, and the point on the screen where
   * it was released
   * @param noteDropped gets the point on the screen where the note button was released
   * @param boxDropped gets the point on the screen where the button for a box behind the diagram was released
   * @param textDropped gets the point on the screen where the button for a text behind the diagram was released
   * @param boxToolToggled is run when the button for a box behind the diagram is clicked, which switches its tool on
   * @param textToolToggled is run when the button for a text behind the diagram is clicked, which switches its tool on
   * @param relationToolToggled is run with the type of the relation when the button for drawing relations is pressed
   * @param relationTypeChosen is run with the type of the relation which the user chose in the menu of a button
   * @param anchorToolToggled is run when the button for drawing the anchor of a note is pressed
   * @param assocClassToolToggled is run when the button for drawing the link of an association class is pressed
   * @param dependencyToolToggled is run when the button for drawing a dependency is pressed
   * @param formatPainterToggled is run when the button for the format painter is pressed
   * @param dragSourcePressed is run when the mouse is pressed on the button of a class or a note, which are dragged
   * and not switched on, so that a tool which is armed is put away
   * @param zoomedIn is run when the button for zooming in is pressed
   * @param zoomedOut is run when the button for zooming out is pressed
   * @param copied is run when the button for copying the diagram to the clipboard is pressed
   * @param exported is run when the button for exporting the diagram to a file is pressed
   * @param changeTracking the buttons of the tracking of changes, which show a text like the others if the palette does */
  EditorPalette(EditorTexts texts, BiConsumer<ClassKind_V001, Point> classDropped, Consumer<Point> noteDropped,
                Consumer<Point> boxDropped, Consumer<Point> textDropped, Runnable boxToolToggled, Runnable textToolToggled,
                Consumer<RelationType_V001> relationToolToggled, Consumer<RelationType_V001> relationTypeChosen,
                Runnable anchorToolToggled, Runnable assocClassToolToggled, Runnable dependencyToolToggled,
                Runnable formatPainterToggled, Runnable dragSourcePressed, Runnable zoomedIn, Runnable zoomedOut,
                Runnable copied, Runnable exported, ChangeTrackingControls changeTracking) {
    super(texts, dragSourcePressed, changeTracking);
    addVariantDragButton("variantClass", List.of(
      new PaletteVariant<>("class", ClassKind_V001.CLASS, ClassEditorIcons.CLASS),
      new PaletteVariant<>("interface", ClassKind_V001.INTERFACE, ClassEditorIcons.INTERFACE),
      new PaletteVariant<>("enum", ClassKind_V001.ENUM, ClassEditorIcons.ENUM)), classDropped);
    addRelationButton("variantAssociation", relationToolToggled, relationTypeChosen,
      new PaletteVariant<>("association", RelationType_V001.ASSOCIATION, ClassEditorIcons.ASSOCIATION),
      new PaletteVariant<>("aggregation", RelationType_V001.AGGREGATION, ClassEditorIcons.AGGREGATION),
      new PaletteVariant<>("composition", RelationType_V001.COMPOSITION, ClassEditorIcons.COMPOSITION));
    addRelationButton("variantInheritance", relationToolToggled, relationTypeChosen,
      new PaletteVariant<>("extends", RelationType_V001.EXTENDS, ClassEditorIcons.EXTENDS),
      new PaletteVariant<>("implements", RelationType_V001.IMPLEMENTS, ClassEditorIcons.IMPLEMENTS));
    addDragButton("note", ClassEditorIcons.NOTE, noteDropped);
    addToolButton("anchor", ClassEditorIcons.ANCHOR, anchorToolButton, anchorToolToggled);
    addToolButton("assocclass", ClassEditorIcons.ASSOC_CLASS, assocClassToolButton, assocClassToolToggled);
    addToolButton("dependency", ClassEditorIcons.DEPENDENCY, dependencyToolButton, dependencyToolToggled);
    addFreeBoxButtons(ClassEditorIcons.BOX, ClassEditorIcons.FREE_TEXT, boxDropped, textDropped, boxToolToggled,
      textToolToggled);
    addStandardButtons(formatPainterToggled, zoomedIn, zoomedOut, copied, exported);
  }

  @SafeVarargs
  private void addRelationButton(String buttonName, Consumer<RelationType_V001> toggled,
                                 Consumer<RelationType_V001> chosen, PaletteVariant<RelationType_V001>... variants) {
    relationButtons.add(addVariantToolButton(buttonName, List.of(variants), toggled, chosen));
  }

  /** Shows which tool is armed, if one is, as a pressed button. The button of a relation shows the type which is armed.
   * The format painter can be pressed while it is armed, or while an element which it can pick up is selected.
   * @param armedRelationType null if the tool for relations isn't armed */
  void showToolsArmed(RelationType_V001 armedRelationType, boolean isAnchorToolArmed,
                      boolean isAssocClassToolArmed, boolean isDependencyToolArmed, boolean isFormatPainterArmed,
                      boolean canPickUpFormat) {
    for (VariantButton<RelationType_V001> button : relationButtons) {
      boolean isArmed = armedRelationType != null && button.offers(armedRelationType);
      if (isArmed) {
        button.showValue(armedRelationType);
      }
      button.setSelected(isArmed);
    }
    anchorToolButton.setSelected(isAnchorToolArmed);
    assocClassToolButton.setSelected(isAssocClassToolArmed);
    dependencyToolButton.setSelected(isDependencyToolArmed);
    showFormatPainter(isFormatPainterArmed, canPickUpFormat);
  }
}
