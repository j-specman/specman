package specman.editarea.image.classman;

import specman.ChangeInfo;
import specman.ChangeSet;
import specman.EditException;
import specman.editarea.ImageClipboardSelection;
import specman.editarea.image.Picture;
import specman.editarea.image.PictureLink;
import specman.editarea.image.SourceImageContextMenu;
import specman.link.classman.ClassmanInstanceStarter;
import specman.link.classman.ClassmanLink;
import specman.link.classman.ClassmanLinkResolution;
import specman.link.classman.ClassmanLinkResolver;
import specman.model.v002.AbstractImageEditAreaModel_V002;
import specman.model.v002.LinkedClassmanImageEditAreaModel_V002;
import specman.util.TextFiles;
import specman.visitor.LinkedClassmanAreaCollector;

import javax.swing.ToolTipManager;
import java.awt.Cursor;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.datatransfer.Transferable;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static common.input.UiInputConventions.isPrimaryButton;
import static specman.Specman.editor;

/** A Classman diagram whose source is in a file of its own, which the model only links to. The user edits the diagram
 * like an embedded one. The file is written when the model is saved, if the user changed the diagram, see
 * {@link #saveLinkedFile()}. So whoever saves last wins, also over the other documents which link the file. The link
 * is what the model keeps, also if it leads nowhere. */
public class LinkedClassmanImageEditArea extends ClassmanImageEditArea {
  private ClassmanLinkTarget target;
  private boolean leftAlone;
  /** Follows the file the link leads to, as long as the diagram is part of the window. */
  private final LinkedFileWatch linkedFileWatch = new LinkedFileWatch(this::linkedFileChanged);

  public LinkedClassmanImageEditArea(LinkedClassmanImageEditAreaModel_V002 model) {
    this(model.link, new ClassmanLinkResolver(editor().getDiagrammDatei()).resolve(model.link),
      model.individualScalePercent,
      model.changeInfo != null ? model.changeInfo.toChangeInfo() : ChangeInfo.UNTRACKED);
  }

  /** For a diagram which has just been linked, with the result of reading the file. */
  public LinkedClassmanImageEditArea(String link, ClassmanLinkResolution resolution, ChangeInfo changeInfo) {
    this(link, resolution, 1, changeInfo);
  }

  private LinkedClassmanImageEditArea(String link, ClassmanLinkResolution resolution, float individualScalePercent,
                                      ChangeInfo changeInfo) {
    super(resolution.source() != null ? resolution.source() : "", individualScalePercent, changeInfo);
    this.target = ClassmanLinkTarget.of(link, resolution);
    setToolTipText(link);
    updateCursor();
    addMouseMotionListener(new MouseMotionAdapter() {
      @Override
      public void mouseMoved(MouseEvent e) {
        updateCursorAt(e.getPoint());
        showToolTipAfterPause(e);
      }
    });
    displayInitially();
  }

  /** @return the file which is written when the diagram is saved, null if there is none, see
   * {@link ClassmanLinkTarget#file()} */
  public File linkedFile() {
    return target.file();
  }

  public boolean isDuplicate() {
    return target.isDuplicate();
  }

  /** @return true if the area shows a placeholder with the link instead of the diagram, because the link leads nowhere
   * or the file is linked by another diagram as well */
  public boolean isPlaceholder() {
    return target.placeholderProblem() != null;
  }

  /** @return the alias which the user can say a file for, null if the diagram can't be repaired that way: Only a link by
   * alias which leads nowhere can, and not one whose file is fine but has not the diagram of the link. The alias of a duplicate is fine, and standing for another file would break the diagram
   * which links the file. */
  public String relinkableAlias() {
    return isPlaceholder() && !isDuplicate() && !target.isProblemInModel() ? target.alias() : null;
  }

  public String getLink() {
    return target.link();
  }

  /** Follows the link again, after the alias it names its file by was assigned to a file, and shows the diagram of the
   * file. Not undoable. */
  public void resolveAgain() {
    setLink(target.link());
    setSource(target.savedSource());
  }

  /** Follows the link and shows what it leads to, the diagram of the file or a placeholder. The source stays what it
   * is, which {@link specman.undo.props.UDBL#setLinkUDBL} relies on to undo exactly; the one who links another file also
   * sets the source to the one of the file. Not undoable on its own. */
  public void setLink(String link) {
    target = targetOf(link);
    setToolTipText(link);
    updateCursor();
    show(getSource());
    if (isDisplayable()) {
      linkedFileWatch.watch(target.watchedFile());
    }
  }

  @Override
  public void addNotify() {
    super.addNotify();
    linkedFileWatch.watch(target.watchedFile());
  }

  @Override
  public void removeNotify() {
    linkedFileWatch.stop();
    super.removeNotify();
  }

  private ClassmanLinkTarget targetOf(String link) {
    ClassmanLinkTarget resolved = ClassmanLinkTarget.of(link, new ClassmanLinkResolver(editor().getDiagrammDatei()).resolve(link));
    return isLinkedElsewhere(resolved.file()) ? resolved.asDuplicate() : resolved;
  }

  /** The file changed, so the diagram is read from it again. A diagram out of a model file is shown anew even if its
   * source is the same: the stereotypes may look different. A diagram of a diagram file the user changed and didn't save
   * stays as it is, so nothing the user did is lost, and whoever saves last wins, as always. Writing the file ourselves
   * ends here too, as nothing has changed then. Not undoable, the document keeps the link only. */
  private void linkedFileChanged() {
    if (needsSaving()) {
      return;
    }
    ClassmanLinkTarget reread = targetOf(target.link());
    if (!reread.isInModelFile() && reread.showsSameAs(target)) {
      return;
    }
    target = reread;
    updateCursor();
    String fileSource = target.savedSource();
    if (fileSource.equals(getSource())) {
      show(getSource());
    }
    else {
      setSource(fileSource);
    }
  }

  private boolean isLinkedElsewhere(File file) {
    if (file == null) {
      return false;
    }
    List<LinkedClassmanImageEditArea> others = new ArrayList<>(LinkedClassmanAreaCollector.areasOf(editor()::traverseDiagram));
    others.remove(this);
    return LinkedClassmanDuplicates.isLinkedBy(file, others);
  }

  /** The diagram is not the first in the document to link its file, so it never writes the file and shows a placeholder
   * instead of the diagram. */
  public void markDuplicate() {
    target = target.asDuplicate();
    updateCursor();
    show(getSource());
  }

  /** The hand tells that a click on the placeholder does something. */
  private void updateCursor() {
    setCursor(Cursor.getPredefinedCursor(isPlaceholder() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
  }

  /** The hand tells that a double click on a link of the diagram opens the diagram it leads to. */
  private void updateCursorAt(Point pointInArea) {
    boolean isOnLink = linkedDiagramAt(pointInArea) != null;
    setCursor(Cursor.getPredefinedCursor(isPlaceholder() || isOnLink ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
  }

  /** The tooltip depends on where the mouse is, so it goes away as soon as the mouse moves, and comes back with the text
   * of the new place when the mouse rests. Swing alone keeps a tooltip where it is as long as its text stays the same, and
   * shows the next one without waiting. */
  private void showToolTipAfterPause(MouseEvent moved) {
    ToolTipManager toolTips = ToolTipManager.sharedInstance();
    toolTips.mousePressed(moved);
    toolTips.mouseMoved(moved);
  }

  /** @return the diagram which the link at the point of this area leads to, null if there is none. Only the diagram out
   * of a model file has links which lead somewhere: Specman doesn't know the diagrams of a file it writes itself. */
  public PictureLink linkedDiagramAt(Point pointInArea) {
    return target.isInModelFile() ? linkAt(pointInArea) : null;
  }

  /** Over a link of the diagram the tooltip is the link to the diagram which the link leads to: the file is the one of
   * the diagram which is shown, so only the part behind the # is another. Elsewhere it is the link of the diagram which
   * is shown. */
  @Override
  public String getToolTipText(MouseEvent event) {
    PictureLink link = linkedDiagramAt(event.getPoint());
    if (link == null) {
      return super.getToolTipText(event);
    }
    return ClassmanLink.of(ClassmanLink.parse(target.link()).location(), link.diagramId(), link.diagramName());
  }

  /** A double click on a link of a diagram out of a model file opens the diagram which the link leads to in Classman,
   * a double click anywhere else opens the diagram itself. */
  @Override
  public void mouseClicked(MouseEvent e) {
    PictureLink link = isPrimaryButton(e) && e.getClickCount() == 2 && !getChangeInfo().isDeleted()
      ? linkedDiagramAt(e.getPoint()) : null;
    if (link != null) {
      openInClassman(link.diagramId());
      return;
    }
    super.mouseClicked(e);
    if (isPlaceholder() && isPrimaryButton(e) && e.getClickCount() == 1) {
      editor().relinkClassman(this);
    }
  }

  /** A placeholder tells why there is no diagram. A diagram out of a model file is drawn with the looks of the stereotypes
   * which the profile of the file has. */
  @Override
  protected Picture pictureOf(String source) {
    String problem = target.placeholderProblem();
    if (problem != null) {
      return new ScenePicture(ClassmanKinds.kinds().linkPlaceholder(target.link(), problem));
    }
    ModelFileDiagram modelFileDiagram = target.modelFileDiagram();
    return modelFileDiagram != null ? new ScenePicture(modelFileDiagram.render(source)) : super.pictureOf(source);
  }

  /** A diagram which can't be written is not edited: its source is nobody's diagram, and nothing the user did to it
   * would reach the file. The user can link another file instead. A diagram out of a model file is edited in Classman,
   * see {@link #edit()}. */
  @Override
  public boolean isDiagramEditable() {
    return target.file() != null || target.isInModelFile();
  }

  /** A diagram out of a model file is edited in Classman, which Specman starts for it. Specman only reads model files. */
  @Override
  public void edit() {
    if (target.isInModelFile()) {
      openInClassman(ClassmanLink.parse(target.link()).diagramId());
    }
    else {
      super.edit();
    }
  }

  /** Classman opens in a window of its own, so the diagram is not selected any more, also not when the user comes back
   * to Specman: the window gives the focus back to what had it last, which is now the root pane of the window. If the
   * root pane doesn't take it, nothing has the focus, which is the next best thing. */
  private void openInClassman(String diagramId) {
    if (getRootPane() == null || !getRootPane().requestFocusInWindow()) {
      KeyboardFocusManager.getCurrentKeyboardFocusManager().clearFocusOwner();
    }
    try {
      ClassmanInstanceStarter.ofRunningInstance().start(target.watchedFile(), diagramId);
    }
    catch (IOException cantStart) {
      editor().showError(new EditException("msg.classman.open.failed", cantStart.getMessage()));
    }
  }

  @Override
  protected String importMenuItemKey() {
    return SourceImageContextMenu.RELINK_ITEM;
  }

  /** The user links another file instead of importing a source into the diagram. */
  @Override
  public void importSource() {
    editor().relinkClassman(this);
  }

  @Override
  protected void doubleClicked() {
    if (isDiagramEditable()) {
      super.doubleClicked();
    }
  }

  /** The source of a diagram which can't be written is not the diagram of anybody, so only the picture is copied. */
  @Override
  protected Transferable clipboardContent() {
    return target.file() != null ? super.clipboardContent() : new ImageClipboardSelection(getFullSizeImage());
  }

  /** Marks and configurations are in the file, which a diagram that can't be written must not change, and neither one
   * which the user wants left alone, see {@link #setLeftAlone}. */
  @Override
  protected int changeSourceUDBL(String newSource) {
    return target.file() != null && !leftAlone ? super.changeSourceUDBL(newSource) : 0;
  }

  /** While an operation of change mode runs, the diagram keeps its source, so the marks stay in the file. The change
   * of the area itself, being added or deleted in the document, is not affected. */
  public void setLeftAlone(boolean leftAlone) {
    this.leftAlone = leftAlone;
  }

  /** @return true if accepting, rejecting or merging the change set changes the diagram, and so the file */
  public boolean hasMarksToChange(ChangeSet changeSet) {
    return target.file() != null && hasMarksOf(changeSet);
  }

  /** @return true if the user changed the diagram since its file was read or written, and the file is one which can be
   * written */
  public boolean needsSaving() {
    return target.file() != null && !getSource().equals(target.savedSource());
  }

  /** Writes the source to the file, exactly as it is. */
  public void saveLinkedFile() throws IOException {
    TextFiles.write(target.file(), getSource());
    target = target.saved(getSource());
  }

  @Override
  public AbstractImageEditAreaModel_V002 toModel(boolean formatierterText) {
    return new LinkedClassmanImageEditAreaModel_V002(target.link(), individualScalePercent, getChangeInfo());
  }
}
