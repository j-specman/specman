package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.HostClass;
import classman.diagram.common.editor.InlineTextField;
import classman.diagram.common.editor.ElementTextEditor;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.common.editor.shape.ShapeTextEditor;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.render.StereotypeRow;
import classman.diagram.common.render.TextFont;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.NoteArea;

import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Lets the user type the text of a message or a note, or the stereotype of a lifeline, into a text field which lies over the
 * text in the diagram, see {@link InlineTextField}. Return or leaving the field gives the text its content, Esc leaves
 * it as it was. The field of a message which has just been drawn is open at once: if it is empty when the user
 * finishes it, the message is dropped again. The angle brackets around a stereotype stay where they are, the user types
 * only what is between them. A stereotype which can't have the content keeps the field open with a red border if the
 * user pressed Return, and is dropped if the field lost the focus. */
class SequenceTextEditor {
  private static final int MIN_MESSAGE_FIELD_WIDTH = 120;
  private static final int MIN_STEREOTYPE_FIELD_WIDTH = 80;
  private static final int MIN_TAGGED_VALUE_FIELD_WIDTH = 120;
  private static final int MIN_NOTE_FIELD_WIDTH = 120;
  private static final int MIN_NAME_FIELD_WIDTH = 80;
  private static final int MIN_TYPE_FIELD_WIDTH = 80;
  private static final int MIN_FRAGMENT_FIELD_WIDTH = 80;

  private final DiagramCanvas canvas;
  private final SequenceDiagramEditing editing;
  private final Runnable showDiagram;
  private final ShapeTextEditor freeBoxText;
  private final ElementTextEditor<LinkModel_V001> linkName;
  private InlineTextField field;
  private Predicate<String> accepts;
  private Consumer<String> committer;
  private Runnable canceller;

  /** @param showDiagram shows the diagram as the editing has it now */
  SequenceTextEditor(DiagramCanvas canvas, SequenceDiagramEditing editing, Runnable showDiagram) {
    this.canvas = canvas;
    this.editing = editing;
    this.showDiagram = showDiagram;
    this.freeBoxText = new ShapeTextEditor(canvas, editing::freeBoxTextSpecOf, editing::setFreeBoxText, showDiagram);
    this.linkName = new ElementTextEditor<>(canvas, editing.linkEditing()::nameSpecOf,
      editing.linkEditing()::setName, showDiagram);
  }

  boolean isEditing() { return field != null || freeBoxText.isEditing() || linkName.isEditing(); }

  /** Starts to edit the name of the link. Nothing happens while another text is being edited, or if a change set has
   * removed the link. */
  void startLinkName(LinkModel_V001 link) {
    if (!isEditing() && !link.isRemoved()) {
      linkName.start(link);
    }
  }

  /** Starts to edit the text of a free box, or to type the content of a text which was just put on the diagram.
   * Nothing happens while another text is being edited, or if a change set has removed the box. */
  void startFreeBox(BoxModel_V001 box) {
    if (isEditing() || box.isRemoved()) {
      return;
    }
    if (editing.isPendingFreeText(box)) {
      startTypingIntoPendingFreeText(box);
    }
    else {
      freeBoxText.start(box);
    }
  }

  private void startTypingIntoPendingFreeText(BoxModel_V001 box) {
    freeBoxText.startPending(box, text -> editing.setFreeBoxText(box, text), editing::cancelPendingFreeText);
  }

  /** Puts a text without a frame behind the diagram at the point, and starts to type it. It goes away again if nothing
   * is typed. A text which is being typed is finished first. */
  void startNewFreeText(int x, int y) {
    freeBoxText.finish();
    linkName.finish();
    commit(false);
    BoxModel_V001 box = editing.newFreeText(x, y);
    showDiagram.run();
    startTypingIntoPendingFreeText(box);
  }

  /** Starts to edit the text of the message. Nothing happens while another text is being edited.
   * @param isNewMessage true for a message which has just been drawn and is not yet in the history */
  void start(MessageArea message, boolean isNewMessage) {
    if (field != null) {
      return;
    }
    Consumer<String> setText = isNewMessage
      ? editing::completeMessage
      : text -> editing.setMessageText(message.message, text);
    open(spec(editing.textOf(message.message), message.textArea, MIN_MESSAGE_FIELD_WIDTH, false, "", ""), text -> true,
      setText, isNewMessage ? editing::cancelPendingMessage : () -> { });
  }

/** Starts to edit the guard of an operand, between its square brackets, or the free text of a fragment, behind its
 * operator: one line, which is typed into the place of the text, or into its place if there is none yet. The empty
 * text removes it. Nothing happens while another text is being edited. */
void startFragmentText(FragmentTextTarget target) {
  if (field != null) {
    return;
  }
  if (target.isStereotype()) {
    startStereotype(target.fragment);
    return;
  }
  String prefix = target.isGuard() ? "[" : "";
  String suffix = target.isGuard() ? "]" : "";
  InlineTextSpec spec = new InlineTextSpec(editing.textOf(target), target.area, null, TextFont.DEFAULT,
    !target.isGuard(), false, false, false, false, true, MIN_FRAGMENT_FIELD_WIDTH, prefix, suffix,
    editing.trackedFieldColor());
  open(spec, text -> true, text -> editing.setText(target, text), () -> { });
}

/** Starts to edit the text of the note, which is left aligned and wrapped at the width of the box. The empty text
   * leaves the note as it is. Nothing happens while another text is being edited. */
  void startNote(NoteArea note) {
    if (field != null) {
      return;
    }
    open(noteSpec(note), text -> true, text -> editing.setNoteText(note.note, text), () -> { });
  }

  /** Puts a note without a text at the point of the diagram and starts to type the text. If it is empty when the user
   * finishes it, the note is dropped again. Nothing happens while another text is being edited. */
  void startNewNote(int x, int y) {
    if (field != null) {
      return;
    }
    NoteArea note = editing.newNote(x, y);
    showDiagram.run();
    open(noteSpec(note), text -> true, editing::completeNote, editing::cancelPendingNote);
  }

  /** Puts a lifeline without a name at the x of the diagram and starts to type the name into its head. If it is empty
   * when the user finishes it, the lifeline is dropped again. Nothing happens while another text is being edited. */
  void startNewLifeline(int x, LifelineKind_V001 kind) {
    if (field != null) {
      return;
    }
    LifelineModel_V001 lifeline = editing.newLifeline(x, kind);
    showDiagram.run();
    open(nameSpec(lifeline), text -> true, editing::completeLifeline, editing::cancelPendingLifeline);
  }

  /** Puts a lifeline without a name at the x of the diagram for the first class, which is its type, and starts to type
   * the name into its head, like for a new lifeline. When the name is typed, the next class gets its lifeline right of
   * that one, and so on. If a name is left empty or the user presses Esc, that lifeline is dropped again, and so are the
   * ones for the classes which follow. Nothing happens while another text is being edited. */
  void startNewLifelinesOfClasses(int x, List<HostClass> classes) {
    if (field != null || classes.isEmpty()) {
      return;
    }
    LifelineModel_V001 lifeline = editing.newLifelineOfClass(x, classes.get(0));
    showDiagram.run();
    open(nameSpec(lifeline), text -> true, name -> {
      editing.completeLifeline(name);
      if (!name.isBlank()) {
        startNewLifelinesOfClasses((int) Math.ceil(editing.headRightEdgeOf(lifeline)) + 1,
          classes.subList(1, classes.size()));
      }
    }, editing::cancelPendingLifeline);
  }

  /** Starts to change the name of the lifeline in its head. The empty text leaves the name as it is. Nothing happens
   * while another text is being edited. */
  void startLifelineName(LifelineModel_V001 lifeline) {
    if (field != null) {
      return;
    }
    open(nameSpec(lifeline), text -> true, text -> editing.setLifelineName(lifeline, text), () -> { });
  }

  /** Starts to type the type of the lifeline into its head, behind the colon: into a blank row if it shows none, else
   * the type is edited where it stands. The empty text removes the type. Nothing happens while another text is being
   * edited. */
  void startLifelineType(LifelineModel_V001 lifeline) {
    if (field != null) {
      return;
    }
    Rectangle2D area = editing.typeTextArea(lifeline);
    showDiagram.run();
    open(spec(editing.typeTextOf(lifeline), area, MIN_TYPE_FIELD_WIDTH, true, LifelineArea.TYPE_PREFIX, ""),
      editing::acceptsTypeText, text -> editing.setTypeText(lifeline, text), editing::discardPendingType);
  }

  private InlineTextSpec nameSpec(LifelineModel_V001 lifeline) {
    return new InlineTextSpec(lifeline.name, editing.nameTextArea(lifeline), null, TextFont.DEFAULT, true, true, false,
      false, false, false, MIN_NAME_FIELD_WIDTH, "", "", editing.trackedFieldColor());
  }

  private InlineTextSpec noteSpec(NoteArea note) {
    return new InlineTextSpec(note.note.text, note.textArea, note.frame, TextFont.DEFAULT, false, false, false, true, false,
      false, MIN_NOTE_FIELD_WIDTH, "", "", editing.trackedFieldColor());
  }

  /** Starts to type a stereotype of free text into the head of the lifeline: into a blank row for a new one, a
   * stereotype which a change set has removed is typed into its struck row, the text of a free text stereotype is
   * edited, and a stereotype which refers to a configuration is replaced by a blank row, which brings it back if
   * nothing is typed. Nothing happens while another text is being edited. */
  void startStereotype(LifelineModel_V001 lifeline) {
    if (field != null) {
      return;
    }
    Rectangle2D area = editing.stereotypeTextArea(lifeline);
    showDiagram.run();
    open(spec(editing.stereotypeTextOf(lifeline), area, MIN_STEREOTYPE_FIELD_WIDTH, false, StereotypeRow.PREFIX,
        StereotypeRow.SUFFIX),
      editing::acceptsStereotypeText, text -> editing.setStereotypeText(lifeline, text),
      editing::discardPendingStereotype);
  }

  /** Starts to type a stereotype of free text into the pentagon of the fragment, with the same rules as for a
   * lifeline. Nothing happens while another text is being edited. */
  void startStereotype(FragmentModel_V001 fragment) {
    if (field != null) {
      return;
    }
    Rectangle2D area = editing.stereotypeTextArea(fragment);
    showDiagram.run();
    open(spec(editing.stereotypeTextOf(fragment), area, MIN_STEREOTYPE_FIELD_WIDTH, false, StereotypeRow.PREFIX,
        StereotypeRow.SUFFIX),
      editing::acceptsStereotypeText, text -> editing.setStereotypeText(fragment, text),
      editing::discardPendingStereotype);
  }

  /** Puts a blank row after the last tagged value of the lifeline and starts to type a new one into it, KEY=value
   * without the braces. Nothing happens while another text is being edited. */
  void startNewTaggedValue(LifelineModel_V001 lifeline) {
    startNewTaggedValue(lifeline, "");
  }

  /** Puts a blank row after the last tagged value of the lifeline and starts to type a new one into it, which begins with
   * the key and the equals sign, so that only the value is left to type. Nothing happens while another text is being
   * edited. */
  void startNewTaggedValueWithKey(LifelineModel_V001 lifeline, String key) {
    startNewTaggedValue(lifeline, key + "=");
  }

  private void startNewTaggedValue(LifelineModel_V001 lifeline, String beginning) {
    if (field != null) {
      return;
    }
    TaggedValueModel_V001 tag = editing.addTaggedValueRow(lifeline);
    showDiagram.run();
    startTaggedValue(lifeline, tag, beginning);
  }

  /** Starts to change the tagged value in its row. The empty text deletes it. Nothing happens while another text is
   * being edited. */
  void startTaggedValue(LifelineModel_V001 lifeline, TaggedValueModel_V001 tag) {
    startTaggedValue(lifeline, tag, "");
  }

  private void startTaggedValue(LifelineModel_V001 lifeline, TaggedValueModel_V001 tag, String beginning) {
    if (field != null) {
      return;
    }
    String content = beginning.isEmpty() ? editing.taggedValueTextOf(tag) : beginning;
    open(spec(content, editing.taggedValueRowOf(lifeline, tag), MIN_TAGGED_VALUE_FIELD_WIDTH,
        true, "{", "}"),
      editing::acceptsTaggedValueText, text -> editing.setTaggedValueText(lifeline, tag, text),
      editing::discardPendingTaggedValue);
    if (!beginning.isEmpty()) {
      field.caretToEnd();
    }
  }

  /** The texts of a sequence diagram are centered, in one line or in several, and drawn in the font of the diagram. */
  private InlineTextSpec spec(String content, Rectangle2D textArea, int minFieldWidth, boolean singleLine,
                              String prefix, String suffix) {
    return new InlineTextSpec(content, textArea, null, TextFont.DEFAULT, false, true, true, false, false, singleLine,
      minFieldWidth, prefix, suffix, editing.trackedFieldColor());
  }

  private void open(InlineTextSpec spec, Predicate<String> acceptedText, Consumer<String> setText,
                    Runnable cancelAction) {
    accepts = acceptedText;
    committer = setText;
    canceller = cancelAction;
    field = new InlineTextField(canvas, spec, () -> commit(true), () -> commit(false), this::cancel);
  }

  /** Gives the text its content. For a message which has just been drawn that completes it, and the empty text drops
   * it. For any other message the empty text removes its text. A content which the text can't have keeps the field
   * open with a red border if the user pressed Return, and is dropped if the field lost the focus.
   * @param returnPressed true if the user pressed Return */
  private void commit(boolean returnPressed) {
    if (field == null) {
      return;
    }
    String content = field.content();
    boolean isAccepted = accepts.test(content);
    if (!isAccepted && returnPressed) {
      field.showRejected();
      return;
    }
    Consumer<String> setText = committer;
    Runnable cancelAction = canceller;
    close();
    if (isAccepted) {
      setText.accept(content);
    }
    else {
      cancelAction.run();
    }
    showDiagram.run();
  }

  /** Leaves the text as it was, and drops a message or note which has just been created, or a blank row for a stereotype. */
  private void cancel() {
    Runnable cancelAction = canceller;
    close();
    cancelAction.run();
    showDiagram.run();
  }

  /** Closes the field without taking over what was typed, because the diagram has been read anew. */
  void abandon() {
    freeBoxText.abandon();
    linkName.abandon();
    if (field != null) {
      close();
    }
  }

  private void close() {
    InlineTextField closing = field;
    field = null;
    closing.remove();
  }
}
