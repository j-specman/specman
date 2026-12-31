package classman.app;

import common.graphics.SvgIcons;
import common.graphics.ToolbarIcons;
import common.input.RunnableAction;
import common.input.UiInputConventions;

import javax.swing.Action;
import java.awt.event.KeyEvent;

/** The functions of the main window which the ribbon bar and the menu both offer. Each is one action, so that name,
 * tooltip, key and whether it is enabled or selected are the same in both places. The icon which the ribbon bar shows is
 * the large icon of the action. */
final class MainWindowActions {
  final Action undo;
  final Action redo;
  final Action track;
  final Action accept;
  final Action reject;
  final Action review;
  final Action about;
  private final ChangeModeActions changes;

  /**
   * @param changes what the user can do with the tracking of changes
   * @param undoWork is run when the user wants to take back the last step
   * @param redoWork is run when the user wants to do the step again which was taken back
   * @param reviewWork is run when the user wants to see only what has changes in the model tree
   * @param aboutWork is run when the user wants to know what program this is
   */
  MainWindowActions(ChangeModeActions changes, Runnable undoWork, Runnable redoWork, Runnable reviewWork,
                    Runnable aboutWork) {
    this.changes = changes;
    undo = action(AppTexts.UNDO, null, null, undoWork);
    undo.putValue(Action.ACCELERATOR_KEY, UiInputConventions.menuShortcut(KeyEvent.VK_Z));
    undo.putValue(Action.SMALL_ICON, SvgIcons.read(ToolbarIcons.UNDO, ToolbarIcons.SIZE_SMALL));
    redo = action(AppTexts.REDO, null, null, redoWork);
    redo.putValue(Action.ACCELERATOR_KEY, UiInputConventions.redoKeyStrokes().get(0));
    redo.putValue(Action.SMALL_ICON, SvgIcons.read(ToolbarIcons.REDO, ToolbarIcons.SIZE_SMALL));
    track = action(AppTexts.TRACK_CHANGES, AppTexts.TRACK_CHANGES_TIP, ToolbarIcons.TRACK_CHANGES,
      () -> changes.track(!changes.isTracking()));
    accept = action(AppTexts.ACCEPT_CHANGES, AppTexts.ACCEPT_CHANGES_TIP, ToolbarIcons.ACCEPT_CHANGES, changes::accept);
    reject = action(AppTexts.REJECT_CHANGES, AppTexts.REJECT_CHANGES_TIP, ToolbarIcons.REJECT_CHANGES, changes::reject);
    review = action(AppTexts.REVIEW, AppTexts.REVIEW_TIP, ToolbarIcons.REVIEW, reviewWork);
    about = action(AppTexts.ABOUT, null, null, aboutWork);
    showUndoState(false, false);
  }

  private static Action action(String name, String tooltip, String iconPath, Runnable work) {
    Action action = new RunnableAction(work);
    action.putValue(Action.NAME, name);
    action.putValue(Action.SHORT_DESCRIPTION, tooltip);
    if (iconPath != null) {
      action.putValue(Action.LARGE_ICON_KEY, SvgIcons.read(iconPath, ToolbarIcons.SIZE_TOOLBAR));
    }
    return action;
  }

  void showUndoState(boolean canUndo, boolean canRedo) {
    undo.setEnabled(canUndo);
    redo.setEnabled(canRedo);
  }

  /** Shows whether changes are tracked, as the model says. */
  void showChangeState() {
    track.putValue(Action.SELECTED_KEY, changes.isTracking());
  }
}
