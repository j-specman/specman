package specman.editarea;

import specman.ChangeInfo;
import specman.ChangeSet;
import specman.editarea.image.AbstractImageEditArea;
import specman.model.v002.AbstractEditAreaModel_V002;
import specman.pdf.Shape;
import specman.visitor.DiagramVisitor;
import specman.visitor.StopTraversalException;

import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Component;
import java.awt.event.FocusListener;

public interface EditArea<MODEL extends AbstractEditAreaModel_V002> extends InteractiveStepFragment {
  int getWidth();

  /** The passed ChangeSet is the one which the deletion has been triggered with. The EditArea
   * might already have a change set assigned e.g. which caused the area to be created. The
   * deletion trigger change set rules over the existing one. */
  void setGeloeschtMarkiertStilUDBL(ChangeSet triggerSet);

  Component asComponent();

  MODEL toModel(boolean formatierterText);

  /** The text a user can see in this area, without anything invisible like the leading newline of a text. */
  String getPlainText();

  void addFocusListener(FocusListener focusListener);

  void requestFocus();

  void setBorder(Border editorPaneBorder);

  void setOpaque(boolean isOpaque);

  Color getBackground();

  /** Unlike {@link #getBackground()}, this doesn't fall back to the parent's background if the area has none of its own. */
  default boolean isBackgroundSet() { return asComponent().isBackgroundSet(); }

  int aenderungenUebernehmen();

  int aenderungenVerwerfen();

  TextEditArea asTextArea();

  default boolean isTextArea() { return false; }

  default boolean isOrderedListItemArea() { return false; }
  AbstractImageEditArea asImageArea();

  void setQuellStil(ChangeSet changeSet);

  void aenderungsmarkierungenEntfernen();

  Shape getShape();

  void setEditBackgroundUDBL(Color bg);

  void setEditDecorationIndentions(Indentions indentions);

  boolean enthaelt(InteractiveStepFragment fragment);

  void setChangeInfo(ChangeInfo changeInfo);

  /** Removes what is marked as deleted in this area, no matter by which change set: The whole area or a part of it
   * which can't be an addition. The text area has nothing to do here, it handles its deleted text itself when being
   * marked as added. Has to be done for all areas of a step before any of them is marked as added, because that
   * hides what has been deleted. For the caller to compose the undo. */
  default void removeDeletedPartsUDBL() {}

  /** Makes the area an addition of the given change set, whatever has been changed in it before. Does not touch the
   * areas inside a table or list item. For the caller to compose the undo. */
  void markAsAddedUDBL(ChangeSet target);

  ChangeInfo getChangeInfo();

  EditContainer getParent();

  default boolean isListItemArea() { return false; }

  default boolean isTableEditArea() { return false; }

  default boolean isImageEditArea() { return false; }

  default AbstractListItemEditArea asListItemArea() { return null; };

  /** The area the caret would reach when moving to the very end of this area: this one, unless it contains other areas. */
  default EditArea getInnermostLastArea() { return this; }

  /** Reports the edit area to the visitor. Containers (table, list item) then pass the visitor on to the areas inside them. */
  void accept(DiagramVisitor visitor) throws StopTraversalException;
}