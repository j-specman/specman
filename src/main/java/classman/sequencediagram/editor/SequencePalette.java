package classman.sequencediagram.editor;

import classman.common.editor.EditorTexts;
import classman.common.editor.ChangeTrackingControls;
import classman.common.editor.PaletteDragAdapter;
import classman.sequencediagram.model.v001.FragmentOperator_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import java.awt.Point;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/** The vertical tool bar at the left edge of the sequence diagram editor: a button for each kind of message, those for
 * the messages which are made by a click or a drag of their own, one for the anchor line of a note and the format
 * painter, which are switched on and then used on the diagram, and the button of a note, which is dragged onto the
 * diagram. The destroy of a lifeline is an entry of its context menu. */
class SequencePalette extends JToolBar {
  private final Map<MessageKind_V001, JToggleButton> kindButtons = new EnumMap<>(MessageKind_V001.class);
  private final Map<SpecialMessageTool, JToggleButton> specialButtons = new EnumMap<>(SpecialMessageTool.class);
  private final JToggleButton anchorButton;
  private final FragmentToolButton fragmentButton;
  private final JToggleButton formatPainterButton;

  /** @param toolToggled is run with the kind of message when its button is pressed
   * @param specialToolToggled is run with the tool when the button of a message which is made by a click or a drag of its
   * own is pressed
   * @param fragmentToolToggled is run with the operator when the button of the fragment is pressed
   * @param fragmentOperatorChosen is run with the operator which the user chose in the menu of that button
   * @param anchorToolToggled is run when the button of the anchor line is pressed
   * @param formatPainterToggled is run when the button of the format painter is pressed
   * @param noteDropped gets the point on the screen where the note button was released
   * @param lifelineDropped gets the point on the screen where the lifeline button was released
   * @param actorDropped gets the point on the screen where the actor button was released
   * @param dragSourcePressed is run when the mouse is pressed on the note or lifeline button, which is dragged and not switched
   * on, so that a tool which is armed is put away
   * @param changeTracking the buttons of the tracking of changes, which stand at the bottom, with their texts */
  SequencePalette(EditorTexts texts, Consumer<MessageKind_V001> toolToggled,
                  Consumer<SpecialMessageTool> specialToolToggled, Consumer<FragmentOperator_V001> fragmentToolToggled,
                  Consumer<FragmentOperator_V001> fragmentOperatorChosen, Runnable anchorToolToggled,
                  Runnable formatPainterToggled,
                  Consumer<Point> noteDropped, Consumer<Point> lifelineDropped, Consumer<Point> actorDropped,
                  Runnable dragSourcePressed,
                  ChangeTrackingControls changeTracking) {
    super(JToolBar.VERTICAL);
    setFloatable(false);
    add(dragButton(texts, "lifeline", lifelineDropped, dragSourcePressed));
    add(dragButton(texts, "actor", actorDropped, dragSourcePressed));
    addSeparator();
    for (MessageKind_V001 kind : MessageKind_V001.values()) {
      JToggleButton button = toolButton(texts, kind.keyword, () -> toolToggled.accept(kind));
      kindButtons.put(kind, button);
      add(button);
    }
    for (SpecialMessageTool tool : SpecialMessageTool.values()) {
      JToggleButton button = toolButton(texts, tool.textKey(), () -> specialToolToggled.accept(tool));
      specialButtons.put(tool, button);
      add(button);
    }
    fragmentButton = new FragmentToolButton(texts, fragmentToolToggled, fragmentOperatorChosen);
    add(fragmentButton);
    anchorButton = anchorButton(texts, anchorToolToggled);
    add(anchorButton);
    add(dragButton(texts, "note", noteDropped, dragSourcePressed));
    addSeparator();
    formatPainterButton = formatPainterButton(texts, formatPainterToggled);
    add(formatPainterButton);
    add(Box.createVerticalGlue());
    addSeparator();
    add(changeTracking.trackButton());
    add(changeTracking.changeSetButton());
  }

  private JButton dragButton(EditorTexts texts, String name, Consumer<Point> dropped, Runnable dragSourcePressed) {
    JButton button = new JButton(texts.get("palette.label." + name));
    button.setToolTipText(texts.get("palette.create." + name));
    button.setFocusable(false);
    PaletteDragAdapter dragAdapter = new PaletteDragAdapter(() -> texts.get("palette.label." + name), () -> null,
      dropped, dragSourcePressed);
    button.addMouseListener(dragAdapter);
    button.addMouseMotionListener(dragAdapter);
    return button;
  }

  private JToggleButton formatPainterButton(EditorTexts texts, Runnable formatPainterToggled) {
    JToggleButton button = new JToggleButton(texts.get("palette.label.formatpainter"));
    button.setToolTipText(texts.get("palette.create.formatpainter"));
    button.setFocusable(false);
    button.setEnabled(false);
    button.addActionListener(e -> formatPainterToggled.run());
    return button;
  }

  private JToggleButton anchorButton(EditorTexts texts, Runnable anchorToolToggled) {
    JToggleButton button = new JToggleButton(texts.get("palette.label.anchor"));
    button.setToolTipText(texts.get("palette.create.anchor"));
    button.setFocusable(false);
    button.addActionListener(e -> anchorToolToggled.run());
    return button;
  }

  private JToggleButton toolButton(EditorTexts texts, String name, Runnable toggled) {
    JToggleButton button = new JToggleButton(texts.get("palette.label." + name));
    button.setToolTipText(texts.get("palette.create." + name));
    button.setFocusable(false);
    button.addActionListener(e -> toggled.run());
    return button;
  }

  /** Shows which tool is armed.
   * @param armed the kind of message which the armed tool draws, null if no tool or another one is armed
   * @param armedSpecial the armed tool which makes a message by a click or a drag of its own, null if none is armed
   * @param armedFragment the operator of the armed tool for fragments, null if that is not armed
   * @param isAnchorToolArmed true if the tool for the anchor line is armed
   * @param isFormatPainterArmed true if the format painter is armed
   * @param canPickUpFormat true if an element is selected whose style the format painter can pick up; the button
   * can be pressed while it is armed or while that is so */
  void showToolArmed(MessageKind_V001 armed, SpecialMessageTool armedSpecial, FragmentOperator_V001 armedFragment,
                     boolean isAnchorToolArmed, boolean isFormatPainterArmed, boolean canPickUpFormat) {
    formatPainterButton.setSelected(isFormatPainterArmed);
    formatPainterButton.setEnabled(isFormatPainterArmed || canPickUpFormat);
    anchorButton.setSelected(isAnchorToolArmed);
    fragmentButton.setSelected(armedFragment != null);
    kindButtons.forEach((kind, button) -> button.setSelected(armed == kind));
    specialButtons.forEach((tool, button) -> button.setSelected(armedSpecial == tool));
  }
}
