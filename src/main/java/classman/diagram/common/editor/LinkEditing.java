package classman.diagram.common.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.LinkArea;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** What the editor of any kind of diagram does with the selected link: open what it leads to, show that in the model,
 * change the name, and decide what a double click does. The editor of a diagram keeps one of these and says which link
 * is selected and where the links are drawn. */
public final class LinkEditing implements LinkMenuActions {
  private final EditorHost host;
  private final Supplier<LinkModel_V001> selectedLink;
  private final Function<LinkModel_V001, LinkArea> areaOf;
  private final Supplier<Color> trackedFieldColor;
  private final Runnable publish;

  /** @param host the host which keeps the diagrams
   * @param selectedLink tells the link which is selected, null if something else or nothing is
   * @param areaOf tells where a link is drawn, null if it is not
   * @param trackedFieldColor the pale color of the change set which tracks changes, null if changes are not tracked
   * @param publish tells the host that the diagram has changed, as one operation */
  public LinkEditing(EditorHost host, Supplier<LinkModel_V001> selectedLink,
                     Function<LinkModel_V001, LinkArea> areaOf, Supplier<Color> trackedFieldColor, Runnable publish) {
    this.host = host;
    this.selectedLink = selectedLink;
    this.areaOf = areaOf;
    this.trackedFieldColor = trackedFieldColor;
    this.publish = publish;
  }

  /** @return whether the selected link leads to a diagram which the host can show */
  @Override
  public boolean canOpenSelectedLink() {
    LinkModel_V001 link = selectedLink.get();
    return link != null && link.targetDiagramId() != null && host.canOpenDiagram(link.targetDiagramId());
  }

  /** Shows the diagram which the selected link leads to. Nothing in this diagram changes. */
  @Override
  public void openSelectedLink() {
    if (canOpenSelectedLink()) {
      host.openDiagram(selectedLink.get().targetDiagramId());
    }
  }

  @Override
  public boolean canShowSelectedLinkTargetInModel() {
    return host.canShowInModel() && canOpenSelectedLink();
  }

  @Override
  public void showSelectedLinkTargetInModel() {
    if (canShowSelectedLinkTargetInModel()) {
      host.showInModel(selectedLink.get().targetDiagramId());
    }
  }

  /** @return whether the selected link has a name which the user can change: no change set has removed it */
  @Override
  public boolean canRenameSelectedLink() {
    LinkModel_V001 link = selectedLink.get();
    return link != null && !link.isRemoved();
  }

  /** @return whether the point is on the name of the selected link, the lower part of it, and not on its icon */
  public boolean isOnNameOfSelectedLink(Point2D point) {
    LinkModel_V001 link = selectedLink.get();
    LinkArea area = link != null ? areaOf.apply(link) : null;
    return area != null && area.isOnName(point);
  }

  /** @return what the text field for the name of the link needs to know */
  public InlineTextSpec nameSpecOf(LinkModel_V001 link) {
    return LinkNameSpecs.of(areaOf.apply(link), trackedFieldColor.get());
  }

  /** Gives the link the name which the user typed, which is one operation, see {@link LinkModel_V001#rename}. Nothing
   * happens if the name stays as it is, or a change set has removed the link. */
  public void setName(LinkModel_V001 link, String text) {
    if (!link.isRemoved() && link.rename(text)) {
      publish.run();
    }
  }

  /** Lets the user type the name of the selected link, if it has a name which can be changed.
   * @param editName lets the user type the name of the link */
  public void renameSelectedLink(Consumer<LinkModel_V001> editName) {
    if (canRenameSelectedLink()) {
      editName.accept(selectedLink.get());
    }
  }

  /** A double click on the selected link: on its name the user changes the name, elsewhere on it the diagram which it
   * leads to is shown.
   * @param editName lets the user type the name of the link */
  public void doubleClickedSelectedLink(Point2D at, Consumer<LinkModel_V001> editName) {
    if (isOnNameOfSelectedLink(at) && canRenameSelectedLink()) {
      editName.accept(selectedLink.get());
    }
    else {
      openSelectedLink();
    }
  }

  /** @return the index of the handle of a line, without the first one if the line starts at a link: where it leaves the
   * link is always worked out, so the user can't take hold of its start */
  public static int draggableHandleIndex(int handle, boolean startsAtLink) {
    return handle == 0 && startsAtLink ? -1 : handle;
  }

  /** @return the handles of a line which the user can drag: all, but the first one if the line starts at a link */
  public static <T> List<T> draggableHandles(List<T> handles, boolean startsAtLink) {
    return startsAtLink ? handles.subList(1, handles.size()) : handles;
  }
}
