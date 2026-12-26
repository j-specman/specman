package specman.editarea.image;

import specman.ChangeInfo;
import specman.undo.manager.UndoRecording;
import specman.undo.props.UDBL;

import java.awt.event.MouseEvent;

import static common.input.UiInputConventions.isPopupTrigger;
import static common.input.UiInputConventions.isPrimaryButton;
import static specman.Specman.editor;

/** An edit area which shows a vector diagram rendered from its source. A double click opens the editor of the diagram,
 * a right click its context menu, which offers the same editor as its first item. What the editor is, the subclass
 * says, see {@link #edit()}: PlantUML images have a source editor, a popup to the right of the diagram in which the user
 * types the source, and Classman diagram images have a diagram editor in a window of its own.
 * <p>
 * Subclasses say how the source is rendered, see {@link #pictureOf(String)}. Subclasses can track changes of the source
 * as a whole, see {@link #applySourceChange(String)}, or give the source change marks of its own. */
public abstract class AbstractSourceImageEditArea extends AbstractVectorImageEditArea {
  /** The content of the image area: what the model persists, what the user's changes and undo apply to, and what the
   * editors start from. Unlike {@link #displayedSource}, it doesn't follow a preview. */
  private String source;
  /** What the picture is drawn from right now. It is the {@link #source}, except while an editor shows a preview. */
  private String displayedSource;

  protected AbstractSourceImageEditArea(String source, float individualScalePercent, ChangeInfo changeInfo) {
    super(changeInfo, individualScalePercent);
    this.source = source;
  }

  /** @return the picture shown for the given source, which is also what the PDF export takes over */
  protected abstract Picture pictureOf(String source);

  /** Asks the user for a file and replaces the source by its content. */
  public abstract void importSource();

  /** Opens the editor of the diagram, for the double click and for the context menu. */
  public abstract void edit();

  /** For a diagram that has just been inserted empty: lets the user enter the content right away, in its editor. The
   * relayout which the insertion requested may still be pending, and the editor is placed by the diagram's position on
   * screen at the time it is shown. So the layout has to be completed and the diagram scrolled into view first,
   * otherwise the editor can end up far from the diagram, e.g. for a diagram in the outro. A new diagram which got no
   * content is taken out again, without trace. */
  public abstract void startFirstEdit();

  /** @return whether the user can edit the diagram */
  public boolean isDiagramEditable() { return true; }

  /** @return the message key of the item in the context menu whose action is {@link #importSource()}, for a diagram
   * which doesn't import but does something related instead */
  protected String importMenuItemKey() { return SourceImageContextMenu.IMPORT_ITEM; }

  /** Subclasses call this once they are constructed, to show the diagram for the source. */
  protected void displayInitially() {
    displayedSource = source;
    showPicture(pictureOf(source));
  }

  public String getSource() { return source; }

  /** Not undoable on its own, see {@link #changeSource(String)}. */
  public void setSource(String source) {
    this.source = source;
    display(source);
  }

  // ---- display ----

  /** Shows the diagram for the given source unless it is shown already. */
  protected void display(String sourceToShow) {
    if (!sourceToShow.equals(displayedSource)) {
      show(sourceToShow);
    }
  }

  /** Shows the diagram for the given source, which doesn't have to be the source of the area: an editor can use this
   * for a preview. */
  protected void show(String sourceToShow) {
    displayedSource = sourceToShow;
    showPicture(pictureOf(sourceToShow));
    imageChanged();
  }

  // ---- editing ----

  @Override
  public void mousePressed(MouseEvent e) {
    super.mousePressed(e);
    if (isPopupTrigger(e)) {
      requestFocus();
      SourceImageContextMenu.open(this, e);
    }
  }

  @Override
  public void mouseReleased(MouseEvent e) {
    super.mouseReleased(e);
    if (isPopupTrigger(e)) {
      requestFocus();
      SourceImageContextMenu.open(this, e);
    }
  }

  @Override
  public void mouseClicked(MouseEvent e) {
    super.mouseClicked(e);
    if (isPrimaryButton(e) && e.getClickCount() == 2 && !getChangeInfo().isDeleted()) {
      doubleClicked();
    }
  }

  /** The editor opens by default. */
  protected void doubleClicked() {
    edit();
  }

  /** Replaces the source by an edit of the user, as a single undo step together with what {@link #applySourceChange}
   * records. */
  public void changeSource(String newSource) {
    if (newSource.equals(source)) {
      return;
    }
    try (UndoRecording ur = editor().composeUndo()) {
      applySourceChange(newSource);
    }
  }

  /** Called within the undo recording of {@link #changeSource(String)}. Subclasses record more undoable changes
   * around the change of the source. */
  protected void applySourceChange(String newSource) {
    UDBL.setSourceUDBL(this, newSource);
  }
}
