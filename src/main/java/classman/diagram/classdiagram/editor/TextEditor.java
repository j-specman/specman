package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.ElementTextEditor;
import classman.diagram.common.editor.shape.ShapeTextEditor;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.Compartment_V001;
import classman.diagram.classdiagram.render.SceneTextArea;
import classman.diagram.classdiagram.render.TextKind;
import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.InlineTextField;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.render.TextFont;

import java.awt.geom.Rectangle2D;

/** Lets the user type a text of the diagram, like the name of a class, into a text field which lies over the text in
 * the diagram, in the font of the text, aligned like it, see {@link InlineTextField}. Return or leaving the field gives
 * the text its new content, Esc leaves it as it was. Ctrl+Return or Shift+Return make a line break, which stays in the
 * text. The diagram is laid out again after that, not while typing. */
class TextEditor {
  private final DiagramCanvas canvas;
  private final DiagramEditing editing;
  private final Runnable showDiagram;
  private final ShapeTextEditor freeBoxText;
  private final ElementTextEditor<LinkModel_V001> linkName;
  private InlineTextField field;
  private SceneTextArea edited;

  /** @param showDiagram shows the diagram as the editing has it now */
  TextEditor(DiagramCanvas canvas, DiagramEditing editing, Runnable showDiagram) {
    this.canvas = canvas;
    this.editing = editing;
    this.showDiagram = showDiagram;
    this.freeBoxText = new ShapeTextEditor(canvas, editing::freeBoxTextSpecOf, editing::setFreeBoxText, showDiagram);
    this.linkName = new ElementTextEditor<>(canvas, editing.linkEditing()::nameSpecOf,
      editing.linkEditing()::setName, showDiagram);
  }

  boolean isEditing() { return field != null || freeBoxText.isEditing() || linkName.isEditing(); }

  /** Starts to edit the name of the link. Nothing happens while another text is being edited. */
  void startLinkName(LinkModel_V001 link) {
    if (!isEditing() && !link.isRemoved()) {
      linkName.start(link);
    }
  }

  /** Starts to edit the text of a free box, or to type the content of a text which was just put on the diagram. Nothing
   * happens while another text is being edited. */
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
    freeBoxText.startPending(box, text -> editing.setFreeBoxText(box, text), editing::discardNewPart);
  }

  /** Starts to edit the text. Nothing happens while another text is being edited. */
  void start(SceneTextArea text) {
    start(text, null);
  }

  /** Starts to edit the text, with the text which it has, or with the beginning if there is one: the user types on from
   * the end of it. Nothing happens while another text is being edited.
   * @param beginning null to edit the text as it is */
  private void start(SceneTextArea text, String beginning) {
    if (isEditing()) {
      return;
    }
    edited = text;
    field = new InlineTextField(canvas, specOf(text, beginning), () -> commit(true), () -> commit(false), this::cancel);
    if (beginning != null && !beginning.isEmpty()) {
      field.caretToEnd();
    }
  }

  private InlineTextSpec specOf(SceneTextArea text, String beginning) {
    TextKind kind = text.kind;
    Rectangle2D boxArea = kind.wrapped ? editing.boxOf(text) : null;
    boolean singleLine = kind.compartment() != null || kind == TextKind.TAGGED_VALUE;
    String content = beginning != null && !beginning.isEmpty() ? beginning : editing.textOf(text);
    return new InlineTextSpec(content, text.area, boxArea,
      TextFont.of(text.element.style.font, text.element.style.fontSize), kind.bold, kind.centered, false, kind.wrapped,
      text.placeholder, singleLine, kind.minFieldWidth, kind.prefix, kind.suffix, editing.trackedFieldColor());
  }

  /** An empty text is no text: a mandatory text keeps its old content, an optional one is removed. Tabs which were
   * typed or pasted become spaces. A content which the text can't have keeps the field open with a red border if the
   * user pressed Return, and is dropped if the field lost the focus. Return in the last line of the attributes or methods of a
   * class goes on with a blank line below it for the next one, an empty line, Esc or leaving the field ends that.
   * @param returnPressed true if the user pressed Return */
  private void commit(boolean returnPressed) {
    if (field == null) {
      return;
    }
    String content = field.content();
    SceneTextArea text = edited;
    boolean unchanged = content.isEmpty() && !text.kind.optional;
    boolean accepted = unchanged || editing.accepts(text, content);
    if (!accepted && returnPressed) {
      field.showRejected();
      return;
    }
    boolean goOn = returnPressed && accepted && !content.isEmpty() && editing.isLastMemberLine(text);
    close();
    if (accepted && !unchanged) {
      editing.setText(text, content);
    }
    editing.discardNewPart();
    if (goOn) {
      startNewMember((ClassModel_V001) text.element, text.kind.compartment());
      return;
    }
    showDiagram.run();
  }

  /** Puts a text without a frame behind the diagram at the point, and starts to type it. It goes away again if nothing
   * is typed. A text which is being typed is finished first. */
  void startNewFreeText(int x, int y) {
    finishTexts();
    BoxModel_V001 box = editing.newFreeText(x, y);
    showDiagram.run();
    startTypingIntoPendingFreeText(box);
  }

  /** Takes over what is being typed, in whichever text field is open. */
  private void finishTexts() {
    freeBoxText.finish();
    linkName.finish();
    commit(false);
  }

  /** Puts a class without a name at the point of the diagram and starts to type the name. A text which is being typed
   * is finished first. */
  void startNewClass(int x, int y) {
    startNewClass(x, y, ClassKind_V001.CLASS);
  }

  /** Puts a box of the kind (class, interface, enum) without a name at the point of the diagram and starts to type the
   * name. A text which is being typed is finished first. */
  void startNewClass(int x, int y, ClassKind_V001 kind) {
    finishTexts();
    SceneTextArea name = editing.newClass(x, y, kind);
    showDiagram.run();
    start(name);
  }

  /** Puts a note without a text at the point of the diagram and starts to type the text. A text which is being typed
   * is finished first. */
  void startNewNote(int x, int y) {
    finishTexts();
    SceneTextArea text = editing.newNote(x, y);
    showDiagram.run();
    start(text);
  }

  /** Puts a blank row after the tagged values of the class and starts to type a new one into it. */
  void startNewTaggedValue(ClassModel_V001 box) {
    startNewTaggedValue(box, "");
  }

  /** Puts a blank row after the tagged values of the class and starts to type a new one into it, which begins with the
   * key and the equals sign, so that only the value is left to type. */
  void startNewTaggedValueWithKey(ClassModel_V001 box, String key) {
    startNewTaggedValue(box, key + "=");
  }

  private void startNewTaggedValue(ClassModel_V001 box, String beginning) {
    SceneTextArea row = editing.newTaggedValue(box);
    showDiagram.run();
    start(row, beginning);
  }

  /** Puts a blank line at the end of the compartment of the class and starts to type a new attribute or method into
   * it. */
  void startNewMember(ClassModel_V001 box, Compartment_V001 compartment) {
    SceneTextArea line = editing.newMemberAtEnd(box, compartment);
    showDiagram.run();
    start(line);
  }

  /** Starts to type a stereotype of free text into the class: into a blank row for a new one, a stereotype which a
   * change set has removed is typed into its struck row, the text of a free text stereotype is edited, and a stereotype
   * which refers to a configuration is replaced by a blank row, which brings it back if nothing is typed. */
  void startFreeTextStereotype(ClassModel_V001 box) {
    SceneTextArea row = editing.stereotypeRowForFreeText(box);
    showDiagram.run();
    start(row);
  }

  /** Closes the field without taking over what was typed, because the diagram has been read anew. */
  void abandon() {
    freeBoxText.abandon();
    linkName.abandon();
    if (field != null) {
      close();
    }
  }

  private void cancel() {
    close();
    editing.discardNewPart();
    showDiagram.run();
  }

  private void close() {
    InlineTextField closing = field;
    field = null;
    edited = null;
    closing.remove();
  }
}
