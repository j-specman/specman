package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.AbstractEditorPalette;
import classman.diagram.common.editor.ChangeTrackingControls;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.PaletteVariant;
import classman.diagram.common.editor.VariantButton;
import classman.diagram.common.editor.shape.FreeBoxTool;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;

import javax.swing.JToggleButton;
import java.util.List;

/**
 * The tool bar of the sequence diagram editor, from the top: the lifeline and the actor, which are dragged onto the
 * diagram from one button with variants; the messages between two lifelines, found and lost ones too, which are drawn
 * from one button with variants; the self message, synchronous or asynchronous, from one button with variants; create and
 * delete, which have buttons of their own; the fragments
 * whose cases are told apart (alt, par) and those with one case, a button with variants each; the note, which is dragged
 * onto the diagram, and the anchor line; then, in a group of their own, the free box and the free text, which lie below
 * all other parts and are dragged onto the diagram or switched on as tools. Behind them stand the buttons which every editor has, see
 * {@link AbstractEditorPalette}.
 */
class SequencePalette extends AbstractEditorPalette {
  /** The operators of the buttons for the fragments, those whose cases are told apart first. */
  static final List<FragmentOperator_V001> MULTI_OPERAND_OPERATORS = List.of(FragmentOperator_V001.ALT,
    FragmentOperator_V001.PAR);
  static final List<FragmentOperator_V001> SINGLE_OPERAND_OPERATORS = List.of(FragmentOperator_V001.GROUP,
    FragmentOperator_V001.OPT, FragmentOperator_V001.LOOP, FragmentOperator_V001.BREAK, FragmentOperator_V001.CRITICAL,
    FragmentOperator_V001.NEG);

  private final SequencePaletteListener listener;
  private final VariantButton<Object> messageButton;
  private final VariantButton<SpecialMessageTool> selfButton;
  private final JToggleButton createButton = new JToggleButton();
  private final JToggleButton deleteButton = new JToggleButton();
  private final VariantButton<FragmentOperator_V001> multiOperandButton;
  private final VariantButton<FragmentOperator_V001> singleOperandButton;
  private final JToggleButton anchorButton = new JToggleButton();

  /** @param changeTracking the buttons of the tracking of changes, which show a text like the others if the palette does */
  SequencePalette(EditorTexts texts, SequencePaletteListener listener, ChangeTrackingControls changeTracking) {
    super(texts, listener::dragSourcePressed, changeTracking);
    this.listener = listener;
    addVariantDragButton("variantLifeline", List.of(
      new PaletteVariant<>("lifeline", LifelineKind_V001.LIFELINE, SequenceEditorIcons.LIFELINE),
      new PaletteVariant<>("actor", LifelineKind_V001.ACTOR, SequenceEditorIcons.ACTOR)), listener::lifelineDropped);
    messageButton = addVariantToolButton("variantMessage", List.of(
      new PaletteVariant<Object>("message", MessageKind_V001.MESSAGE, SequenceEditorIcons.MESSAGE),
      new PaletteVariant<Object>("async", MessageKind_V001.ASYNC, SequenceEditorIcons.ASYNC),
      new PaletteVariant<Object>("return", MessageKind_V001.RETURN, SequenceEditorIcons.RETURN),
      new PaletteVariant<Object>("lost", SpecialMessageTool.LOST, SequenceEditorIcons.LOST),
      new PaletteVariant<Object>("found", SpecialMessageTool.FOUND, SequenceEditorIcons.FOUND)), this::messageToolToggled,
      this::messageToolChosen);
    selfButton = addVariantToolButton("variantSelf", List.of(
      new PaletteVariant<>("self", SpecialMessageTool.SELF, SequenceEditorIcons.SELF),
      new PaletteVariant<>("selfasync", SpecialMessageTool.SELF_ASYNC, SequenceEditorIcons.SELF_ASYNC)),
      listener::specialToolToggled, listener::specialToolChosen);
    addToolButton("create", SequenceEditorIcons.CREATE, createButton, () -> listener.messageToolToggled(MessageKind_V001.CREATE));
    addToolButton("delete", SequenceEditorIcons.DELETE, deleteButton, () -> listener.messageToolToggled(MessageKind_V001.DELETE));
    multiOperandButton = addFragmentButton("variantMultiOperandFragment", MULTI_OPERAND_OPERATORS);
    singleOperandButton = addFragmentButton("variantSingleOperandFragment", SINGLE_OPERAND_OPERATORS);
    addDragButton("note", EditorIcons.NOTE, listener::noteDropped);
    addToolButton("anchor", EditorIcons.ANCHOR, anchorButton, listener::anchorToolToggled);
    addFreeBoxButtons(EditorIcons.BOX, EditorIcons.TEXT_FIELD, listener::freeBoxDropped, listener::freeTextDropped,
      () -> listener.freeBoxToolToggled(FreeBoxTool.BOX), () -> listener.freeBoxToolToggled(FreeBoxTool.TEXT));
    addStandardButtons(listener::formatPainterToggled, listener::zoomedIn, listener::zoomedOut, listener::copied,
      listener::exported);
  }

  private VariantButton<FragmentOperator_V001> addFragmentButton(String buttonName, List<FragmentOperator_V001> operators) {
    List<PaletteVariant<FragmentOperator_V001>> variants = operators.stream()
      .map(operator -> new PaletteVariant<>("fragment." + operator.keyword, operator, iconOf(operator))).toList();
    return addVariantToolButton(buttonName, variants, listener::fragmentToolToggled, listener::fragmentOperatorChosen);
  }

  /** @return the path of the icon of the operator, null for one which has none yet */
  private static String iconOf(FragmentOperator_V001 operator) {
    return switch (operator) {
      case ALT -> SequenceEditorIcons.ALT;
      case OPT -> SequenceEditorIcons.OPT;
      case PAR -> SequenceEditorIcons.PAR;
      case LOOP -> SequenceEditorIcons.LOOP;
      case NEG -> SequenceEditorIcons.NEG;
      case BREAK -> SequenceEditorIcons.BREAK;
      case CRITICAL -> SequenceEditorIcons.CRITICAL;
      case GROUP -> SequenceEditorIcons.GROUP;
      default -> null;
    };
  }

  private void messageToolToggled(Object tool) {
    if (tool instanceof MessageKind_V001 kind) {
      listener.messageToolToggled(kind);
    }
    else {
      listener.specialToolToggled((SpecialMessageTool) tool);
    }
  }

  private void messageToolChosen(Object tool) {
    if (tool instanceof MessageKind_V001 kind) {
      listener.messageToolChosen(kind);
    }
    else {
      listener.specialToolChosen((SpecialMessageTool) tool);
    }
  }

  /** Shows which tool is armed. A button with variants shows the variant which is armed, if it has it.
   * @param armed the kind of message which the armed tool draws, null if no tool or another one is armed
   * @param armedSpecial the armed tool which makes a message by a click or a drag of its own, null if none is armed
   * @param armedFragment the operator of the armed tool for fragments, null if that is not armed
   * @param isAnchorToolArmed true if the tool for the anchor line is armed
   * @param isFormatPainterArmed true if the format painter is armed
   * @param canPickUpFormat true if an element is selected whose style the format painter can pick up; the button
   * can be pressed while it is armed or while that is so */
  void showToolArmed(MessageKind_V001 armed, SpecialMessageTool armedSpecial, FragmentOperator_V001 armedFragment,
                     boolean isAnchorToolArmed, boolean isFormatPainterArmed, boolean canPickUpFormat) {
    Object armedMessageTool = armed != null ? armed : armedSpecial;
    boolean isMessageToolArmed = armedMessageTool != null && messageButton.offers(armedMessageTool);
    if (isMessageToolArmed) {
      messageButton.showValue(armedMessageTool);
    }
    messageButton.setSelected(isMessageToolArmed);
    boolean isSelfToolArmed = armedSpecial != null && selfButton.offers(armedSpecial);
    if (isSelfToolArmed) {
      selfButton.showValue(armedSpecial);
    }
    selfButton.setSelected(isSelfToolArmed);
    createButton.setSelected(armed == MessageKind_V001.CREATE);
    deleteButton.setSelected(armed == MessageKind_V001.DELETE);
    showFragmentArmed(multiOperandButton, armedFragment);
    showFragmentArmed(singleOperandButton, armedFragment);
    anchorButton.setSelected(isAnchorToolArmed);
    showFormatPainter(isFormatPainterArmed, canPickUpFormat);
  }

  private static void showFragmentArmed(VariantButton<FragmentOperator_V001> button, FragmentOperator_V001 armed) {
    boolean isArmed = armed != null && button.offers(armed);
    if (isArmed) {
      button.showValue(armed);
    }
    button.setSelected(isArmed);
  }
}
