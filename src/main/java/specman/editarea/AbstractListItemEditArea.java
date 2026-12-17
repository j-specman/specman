package specman.editarea;

import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.ColumnSpec;
import com.jgoodies.forms.layout.FormLayout;
import org.jetbrains.annotations.NotNull;
import specman.Aenderungsart;
import specman.ChangeInfo;
import specman.ChangeSet;
import specman.EditorI;
import specman.editarea.document.WrappedPosition;
import specman.editarea.image.AbstractImageEditArea;
import specman.model.v002.EditorContentModel_V002;
import specman.model.v002.ListItemEditAreaModel_V002;
import specman.undo.UndoableListItemSplitted;
import specman.undo.manager.UndoRecording;
import specman.undo.props.UDBL;
import specman.visitor.DiagramVisitor;
import specman.visitor.StopTraversalException;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentListener;
import java.awt.event.FocusListener;
import java.util.List;

import static specman.ChangeSet.changeset;
import static specman.Specman.editor;

abstract public class AbstractListItemEditArea extends JPanel implements EditArea<ListItemEditAreaModel_V002> {
  static final int DEFAULT_PROMPT_SPACE = 20;
  protected EditContainer content;
  protected ChangeInfo changeInfo;
  protected int promptSpace;
  protected JPanel itemPrompt;
  protected FormLayout layout;

  public AbstractListItemEditArea(TextEditArea initialContent, ChangeInfo changeInfo) {
    this.changeInfo = changeInfo;
    this.content = new EditContainer(initialContent, null);
    initLayout();
  }

  public AbstractListItemEditArea(ListItemEditAreaModel_V002 model) {
    this.changeInfo = model.changeInfo != null ? model.changeInfo.toChangeInfo() : ChangeInfo.UNTRACKED;
    this.content = new EditContainer(model.content, null);
    initLayout();
  }

  protected void initLayout() {
    this.promptSpace = DEFAULT_PROMPT_SPACE * editor().getZoomFactor() / 100;

    layout = new FormLayout(promptSpace + "px, default:grow", "fill:pref:grow");
    setLayout(layout);
    add(content, CC.xy(2, 1));

    this.itemPrompt = new JPanel() {
      @Override
      public void paint(Graphics g) {
        super.paint(g);
        drawPrompt((Graphics2D)g);
      }
    };
    this.itemPrompt.setOpaque(true);
    this.setBackground(changeInfo.panelColor());

    add(itemPrompt, CC.xy(1, 1));
  }

  @Override
  public void setBackground(Color bg) {
    super.setBackground(bg);
    if (itemPrompt != null) { // is null on look&feel defaults init
      itemPrompt.setBackground(bg);
    }
    if (content != null) {
      content.setBackground(bg);
    }
  }

  protected abstract void drawPrompt(Graphics2D g);

  @Override
  public void setGeloeschtMarkiertStilUDBL(ChangeSet triggerSet) {
    UDBL.setChangeInfo(this, changeInfo.deleted(triggerSet));
    setBackgroundUDBL(triggerSet.panelColor());
    content.setGeloeschtMarkiertStilUDBL(null, triggerSet);
  }

  @Override
  public ListItemEditAreaModel_V002 toModel(boolean formatierterText) {
    EditorContentModel_V002 contentModel = content.editorContent2Model(formatierterText);
    return new ListItemEditAreaModel_V002(contentModel, ordered(), changeInfo);
  }

  abstract protected boolean ordered();

  public void skalieren(int prozentNeu, int prozentAktuell) {
    promptSpace = DEFAULT_PROMPT_SPACE * prozentNeu / 100;
    layout.setColumnSpec(1, ColumnSpec.decode(promptSpace + "px"));
  }

  @Override
  public int aenderungenUebernehmen() {
    ChangeSet currentSet = changeset();
    int changesMade = changeInfo.numChangesBy(currentSet);
    if (changeInfo.deletedBy(currentSet)) {
      getParent().removeEditAreaUDBL(this);
      changesMade++;
    }
    else {
      changesMade += content.aenderungenUebernehmen();
    }
    resolveChangeInfo(currentSet);
    return changesMade;
  }

  @Override
  public int aenderungenVerwerfen() {
    ChangeSet currentSet = changeset();
    int changesMade = changeInfo.numChangesBy(currentSet);
    if (changeInfo.addedBy(currentSet)) {
      getParent().removeEditAreaUDBL(this);
      changesMade++;
    }
    else {
      changesMade += content.aenderungenVerwerfen();
    }
    resolveChangeInfo(currentSet);
    return changesMade;
  }

  private void resolveChangeInfo(ChangeSet currentSet) {
    if (changeInfo.changedBy(currentSet)) {
      aenderungsmarkierungenEntfernen();
    }
    changeInfo = changeInfo.untrack(currentSet);
    setBackground(changeInfo.panelColor());
  }

  @Override
  public specman.pdf.Shape getShape() {
    return new specman.pdf.Shape(this)
      .add(content.getShape());
  }

  @Override
  public void setEditBackgroundUDBL(Color bg) {
    // The step's background is applied to its edit areas after loading. A list item which is
    // a change itself must keep its own change color, like AbstractImageEditArea does.
    Color itemBackground = changeInfo.isChange() ? changeInfo.panelColor() : bg;
    content.setBackgroundUDBL(changeInfo.panelColor());
    setBackgroundUDBL(itemBackground);
  }

  private void setBackgroundUDBL(Color bg) {
    UDBL.setBackgroundUDBL(this, bg);
  }

  public EditContainer getContent() {
    return content;
  }

  abstract protected AbstractListItemEditArea createSplittedItem(TextEditArea splitTextEditArea);

  private void addEditAreas(List<EditArea> areas) {
    content.addEditAreas(areas);
  }

  public void split(TextEditArea initiatingEditArea) {
    EditorI editor = editor();
    try (UndoRecording ur = editor.composeUndo()) {
      WrappedPosition initiatingCaretPosition = initiatingEditArea.getWrappedCaretPosition();
      TextEditArea splitTextEditArea = initiatingEditArea.split(initiatingCaretPosition);
      if (splitTextEditArea == null) {
        splitTextEditArea = new TextEditArea(initiatingEditArea.getFont());
      }
      AbstractListItemEditArea splitListItemEditArea = createSplittedItem(splitTextEditArea);
      moveEditAreas(initiatingEditArea, splitListItemEditArea);
      editor.addEdit(new UndoableListItemSplitted(this, initiatingEditArea, splitListItemEditArea));
      editor.diagrammAktualisieren(splitListItemEditArea.content.getFirstEditArea());
    }
  }

  public void moveEditAreas(TextEditArea initiatingEditArea, AbstractListItemEditArea splitListItemEditArea) {
    int splitAreaIndex = content.indexOf(initiatingEditArea);
    List<EditArea> removedAreas = content.removeEditAreaComponents(splitAreaIndex + 1);
    splitListItemEditArea.addEditAreas(removedAreas);
    this.getParent().addListItem(this, splitListItemEditArea);
  }

  public TextEditArea appendText(TextEditArea text) {
    TextEditArea lastArea = content.getLastEditArea().asTextArea();
    if (lastArea == null) {
      lastArea = text.copyArea();
      content.appendTextEditArea(lastArea);
    }
    else {
      lastArea.appendText(text);
    }
    return lastArea;
  }

  public void viewsNachinitialisieren() {
    if (changeInfo.isDeleted()) {
      content.setGeloeschtMarkiertStilUDBL(null, changeInfo.changeSet());
    }
  }

  public EditArea getFirstEditArea() { return content.getFirstEditArea(); }

  public void removeEditAreaComponent(EditArea editArea) { content.removeEditAreaComponent(editArea); }

  public List<EditArea> removeEditAreaComponents(int fromIndex) { return content.removeEditAreaComponents(fromIndex); }

  public EditArea getLastEditArea() { return content.getLastEditArea(); }

  @Override public EditArea getInnermostLastArea() { return getLastEditArea().getInnermostLastArea(); }

  @Override public synchronized void addFocusListener(FocusListener l) { content.addEditAreasFocusListener(l); }
  @Override public synchronized void addComponentListener(ComponentListener l) { content.addEditComponentListener(l); }
  @Override public void requestFocus() { content.requestFocus(); }

  public void mergeChangeSetUDBL(@NotNull ChangeSet target, @NotNull ChangeSet source, boolean withMarkups) {
    if (changeInfo.changedBy(source)) {
      UDBL.setChangeInfo(this, changeInfo.reassign(target));
      setEditBackgroundUDBL(null);
    }
  }

  /** Removes the list item with everything in it if it is marked as deleted, no matter by which change set.
   * For the caller to compose the undo. */
  @Override
  public void removeDeletedPartsUDBL() {
    if (changeInfo.isDeleted()) {
      getParent().removeEditAreaUDBL(this);
    }
  }

  /** Makes the list item an addition of the given change set. A deleted list item is expected to be removed before,
   * see {@link #removeDeletedPartsUDBL()}. The areas inside are no business of the list item. */
  @Override
  public void markAsAddedUDBL(@NotNull ChangeSet target) {
    UDBL.setChangeInfo(this, new ChangeInfo(Aenderungsart.Hinzugefuegt, target));
    setEditBackgroundUDBL(null);
  }

  //**************** canonical EditArea method implementations ************************
  @Override public void aenderungsmarkierungenEntfernen() { content.aenderungsmarkierungenEntfernen(null); }
  @Override public boolean enthaelt(InteractiveStepFragment fragment) { return content.enthaelt(fragment); }
  @Override public ChangeInfo getChangeInfo() { return changeInfo; }
  @Override public void setChangeInfo(ChangeInfo changeInfo) { this.changeInfo = changeInfo; }
  @Override public EditContainer getParent() { return (EditContainer) super.getParent(); }
  @Override public Component asComponent() { return this; }
  @Override public String getPlainText() { return content.getPlainText(); }
  @Override public TextEditArea asTextArea() { return null; }
  @Override public AbstractImageEditArea asImageArea() { return null; }
  @Override public AbstractListItemEditArea asListItemArea() { return this; };
  @Override public boolean isListItemArea() { return true; }
  @Override public void setQuellStil(ChangeSet changeSet) { /* Not required for list items - source steps only contain an empty text area */ }
  @Override public void setEditDecorationIndentions(Indentions indentions) { /* Nothing to do here */ }
  @Override public String getText() { return "list item"; }
  @Override public void accept(DiagramVisitor visitor) throws StopTraversalException {
    if (DiagramVisitor.mayDescend(() -> visitor.visitListItem(this))) {
      content.accept(visitor);
    }
  }

}
