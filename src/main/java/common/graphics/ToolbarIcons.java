package common.graphics;

/** The sizes and SVG resources of the toolbar and menu icons which Specman and Classman share. */
public final class ToolbarIcons {
  private ToolbarIcons() {}

  /** Menus, popups, context menus and the SHEF format toolbar. */
  public static final int SIZE_SMALL = 16;
  /** Large toolbar buttons. */
  public static final int SIZE_TOOLBAR = 24;
  /** Toggles which stay selected for a long time, like auto-load: their selected background would look too big next
   * to the other buttons. */
  public static final int SIZE_TOOLBAR_COMPACT = 20;

  private static final String MATERIAL = "images/svg/material/";

  public static final String FILE_SAVE = MATERIAL + "save.svg";
  public static final String FILE_NEW = MATERIAL + "note_add.svg";
  public static final String FILE_OPEN = MATERIAL + "folder_open.svg";
  public static final String FILE_SAVE_AS = MATERIAL + "save_as.svg";
  public static final String SETTINGS = MATERIAL + "settings.svg";
  public static final String EXIT = MATERIAL + "logout.svg";
  public static final String UNDO = MATERIAL + "undo.svg";
  public static final String REDO = MATERIAL + "redo.svg";
  public static final String AUTO_LOAD = MATERIAL + "autorenew.svg";
  public static final String AUTO_SAVE = MATERIAL + "save_clock.svg";
  public static final String TRACK_CHANGES = MATERIAL + "format_ink_highlighter.svg";
  public static final String ACCEPT_CHANGES = MATERIAL + "check_circle.svg";
  public static final String REJECT_CHANGES = MATERIAL + "cancel.svg";
  public static final String MERGE_CHANGE_SETS = MATERIAL + "merge.svg";
  public static final String REVIEW = MATERIAL + "text_compare.svg";
}
