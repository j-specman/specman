package classman.diagram.common.editor;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** What every diagram editor needs from the application it runs in, whatever the form of the diagram, and the way it
 * reports its work. The editor is modal, so nothing else changes the source while it is open. */
public interface EditorHost {
  /** Called after each completed operation, with the whole new source of the diagram. */
  void sourceChanged(String source);

  /** @return the current source of the diagram: after {@link #undo()} or {@link #redo()}, the editor reads it from
   * here. */
  String source();

  /** Takes back the last source reported by {@link #sourceChanged(String)}. The editor asks for this only as many
   * times as it has reported sources. */
  void undo();

  /** Restores the source which {@link #undo()} took back, as long as nothing was reported since. */
  void redo();

  /** @return whether the host keeps one history for more than this editor, so that it says itself what can be undone
   * and redone ({@link #canUndo()}, {@link #canRedo()}), and the editor doesn't count its own steps. Then undo may take
   * back what was not done in this editor. */
  default boolean isUndoGlobal() {
    return false;
  }

  /** @return whether {@link #undo()} can take something back. Only asked if {@link #isUndoGlobal()}. */
  default boolean canUndo() {
    return false;
  }

  /** @return whether {@link #redo()} can restore something. Only asked if {@link #isUndoGlobal()}. */
  default boolean canRedo() {
    return false;
  }

  /** @return the name of the change set whose marks the editor writes, null if the host doesn't track changes */
  String trackedChangeSet();

  /** @return the name of the change set the document is on, whether or not changes are tracked right now */
  String currentChangeSet();

  /** Switches the tracking of changes on or off for the whole document, not only for this editor. */
  void trackChanges(boolean enabled);

  /** Makes the change set with the name the one whose marks are written, for the whole document. */
  void chooseChangeSet(String name);

  /** @param refresh is run when the tracking or the change set was changed by somebody else than this editor, like in the
   * ribbon bar of the application, so that the buttons of the editor show it. A host whose tracking can only be changed
   * by the editors needs no such call. */
  default void whenTrackingChanged(Runnable refresh) {
  }

  /** @return the language of the editor's texts */
  Locale locale();

  /** Asked before the editor deletes elements with Delete: a host which keeps the elements somewhere else, like a
   * model, may tell the user what else goes with them. What the editor takes out of the diagram without asking, like
   * {@link #canHide() hiding}, is not deleted anywhere else.
   * @param ids the IDs of the selected elements, among them some which the host doesn't know
   * @return false if the user doesn't want it, then the editor deletes nothing */
  default boolean confirmDelete(Set<String> ids) {
    return true;
  }

  /** @return whether the editor offers to take a class out of the diagram only, while it stays where the host keeps it */
  default boolean canHide() {
    return false;
  }

  /** @return whether the editor offers to show a class, a row of a class or a relation where the host keeps it, like in
   * the explorer of a model */
  default boolean canShowInModel() {
    return false;
  }

  /** @return the classes which the host keeps outside of the diagram, which an element of the diagram can refer to, in
   * the order the user sees them. Empty for a host which has none. */
  default List<HostClass> classes() {
    return List.of();
  }

  /** Shows the element with the ID where the host keeps it. Only asked if {@link #canShowInModel()}.
   * @param id the ID of the element in the diagram, which is the one of the element in the host */
  default void showInModel(String id) {
  }

  /** @return whether the diagram with the ID exists where the host keeps the diagrams. A host which keeps none cannot
   * tell and says yes, so that no link looks broken. */
  default boolean knowsDiagram(String id) {
    return true;
  }

  /** @return whether the host has a diagram with the ID which it can show, where a link of the diagram leads to */
  default boolean canOpenDiagram(String id) {
    return false;
  }

  /** Shows the diagram with the ID, in a tab of its own if it is not open. Only asked if {@link #canOpenDiagram}. */
  default void openDiagram(String id) {
  }

  /** @return whether the editor offers to show the configuration of that name, which an element of the diagram refers to
   * by name, where the host keeps it */
  default boolean canShowConfigInModel(String name) {
    return false;
  }

  /** Shows the configuration of that name where the host keeps it. Only asked if {@link #canShowConfigInModel}. */
  default void showConfigInModel(String name) {
  }
}
