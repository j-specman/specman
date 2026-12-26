package classman.diagram.common.editor;

import classman.diagram.common.render.Scene;
import common.input.UiInputConventions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MacEditorInputTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private final String originalOsName = System.getProperty("os.name");

  @AfterEach
  void restoreOsName() {
    if (originalOsName == null) {
      System.clearProperty("os.name");
    } else {
      System.setProperty("os.name", originalOsName);
    }
    UiInputConventions.reinitialize();
  }

  @Test
  void pointerAdapterUsesCtrlClickForContextMenuAndCmdClickForMultiSelectOnMac() {
    System.setProperty("os.name", "Mac OS X");
    UiInputConventions.reinitialize();
    List<String> calls = new ArrayList<>();
    DiagramCanvas canvas = new DiagramCanvas(emptyScene());
    canvas.setPointerListener(recordingListener(calls));

    // Ctrl+left-click opens context menu on press and does not press/select/release
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_PRESSED, 0L,
      MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, 10, 10, 1, false, MouseEvent.BUTTON1));
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_RELEASED, 0L,
      MouseEvent.CTRL_DOWN_MASK, 10, 10, 1, false, MouseEvent.BUTTON1));
    assertEquals(List.of("contextMenu"), calls);

    // Cmd+left-click performs additive multi-selection
    calls.clear();
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_PRESSED, 0L,
      MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.META_DOWN_MASK, 20, 20, 1, false, MouseEvent.BUTTON1));
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_RELEASED, 0L,
      MouseEvent.META_DOWN_MASK, 20, 20, 1, false, MouseEvent.BUTTON1));
    assertEquals(List.of("pressedWithCtrl", "released"), calls);

    // Right-click opens context menu on press only
    calls.clear();
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_PRESSED, 0L,
      MouseEvent.BUTTON3_DOWN_MASK, 30, 30, 1, true, MouseEvent.BUTTON3));
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_RELEASED, 0L,
      0, 30, 30, 1, false, MouseEvent.BUTTON3));
    assertEquals(List.of("contextMenu"), calls);
  }

  @Test
  void pointerAdapterUsesRightClickReleaseForContextMenuAndCtrlClickForMultiSelectOnWindows() {
    System.setProperty("os.name", "Windows 11");
    UiInputConventions.reinitialize();
    List<String> calls = new ArrayList<>();
    DiagramCanvas canvas = new DiagramCanvas(emptyScene());
    canvas.setPointerListener(recordingListener(calls));

    // Ctrl+left-click performs additive multi-selection on Windows
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_PRESSED, 0L,
      MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, 10, 10, 1, false, MouseEvent.BUTTON1));
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_RELEASED, 0L,
      MouseEvent.CTRL_DOWN_MASK, 10, 10, 1, false, MouseEvent.BUTTON1));
    assertEquals(List.of("pressedWithCtrl", "released"), calls);

    // Right-click opens context menu on release on Windows
    calls.clear();
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_PRESSED, 0L,
      MouseEvent.BUTTON3_DOWN_MASK, 30, 30, 1, false, MouseEvent.BUTTON3));
    assertEquals(List.of(), calls);
    canvas.dispatchEvent(new MouseEvent(canvas, MouseEvent.MOUSE_RELEASED, 0L,
      0, 30, 30, 1, true, MouseEvent.BUTTON3));
    assertEquals(List.of("contextMenu"), calls);
  }

  @Test
  void mouseWheelZoomUsesCmdOnMacAndCtrlOnWindows() {
    JPanel parent = new JPanel();
    DiagramCanvas canvas = new DiagramCanvas(emptyScene());
    parent.add(canvas);

    System.setProperty("os.name", "Mac OS X");
    UiInputConventions.reinitialize();
    double initialZoom = canvas.zoom();
    canvas.dispatchEvent(wheelEvent(canvas, InputEvent.CTRL_DOWN_MASK, -1));
    assertEquals(initialZoom, canvas.zoom(), 1e-6, "Ctrl+wheel must not zoom on macOS");
    canvas.dispatchEvent(wheelEvent(canvas, InputEvent.META_DOWN_MASK, -1));
    assertTrue(canvas.zoom() > initialZoom, "Cmd+wheel must zoom in on macOS");

    System.setProperty("os.name", "Windows 11");
    UiInputConventions.reinitialize();
    double afterMacZoom = canvas.zoom();
    canvas.dispatchEvent(wheelEvent(canvas, InputEvent.META_DOWN_MASK, -1));
    assertEquals(afterMacZoom, canvas.zoom(), 1e-6, "Meta+wheel must not zoom on Windows");
    canvas.dispatchEvent(wheelEvent(canvas, InputEvent.CTRL_DOWN_MASK, -1));
    assertTrue(canvas.zoom() > afterMacZoom, "Ctrl+wheel must zoom in on Windows");
  }

  @Test
  void editorKeysBindMacShortcutsAndDeleteBackspace() {
    AtomicBoolean typing = new AtomicBoolean(false);
    AtomicInteger deletes = new AtomicInteger();
    AtomicInteger selectAll = new AtomicInteger();
    AtomicInteger undos = new AtomicInteger();
    AtomicInteger redos = new AtomicInteger();

    System.setProperty("os.name", "Mac OS X");
    UiInputConventions.reinitialize();
    JRootPane macRoot = new JRootPane();
    EditorKeys macKeys = new EditorKeys(macRoot, typing::get, () -> { });
    macKeys.bindUndoRedo(stubEditing(undos, redos));
    macKeys.bindDelete(deletes::incrementAndGet);
    macKeys.bindMenuShortcut(KeyEvent.VK_A, selectAll::incrementAndGet);

    fire(macRoot, KeyEvent.VK_Z, InputEvent.META_DOWN_MASK);
    fire(macRoot, KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
    fire(macRoot, KeyEvent.VK_A, InputEvent.META_DOWN_MASK);
    fire(macRoot, KeyEvent.VK_DELETE, 0);
    fire(macRoot, KeyEvent.VK_BACK_SPACE, 0);
    assertEquals(1, undos.get());
    assertEquals(1, redos.get());
    assertEquals(1, selectAll.get());
    assertEquals(2, deletes.get());
    assertNull(macRoot.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK)));
    assertNull(macRoot.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK)));
    assertNull(macRoot.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK)));

    // While typing text, Backspace and Delete must not trigger diagram deletion
    typing.set(true);
    fire(macRoot, KeyEvent.VK_BACK_SPACE, 0);
    fire(macRoot, KeyEvent.VK_DELETE, 0);
    assertEquals(2, deletes.get());

    System.setProperty("os.name", "Windows 11");
    UiInputConventions.reinitialize();
    JRootPane winRoot = new JRootPane();
    EditorKeys winKeys = new EditorKeys(winRoot, () -> false, () -> { });
    winKeys.bindUndoRedo(stubEditing(undos, redos));
    winKeys.bindMenuShortcut(KeyEvent.VK_A, selectAll::incrementAndGet);

    assertNotNull(winRoot.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK)));
    assertNotNull(winRoot.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK)));
    assertNotNull(winRoot.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)));
    assertNotNull(winRoot.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK)));
    assertNull(winRoot.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK)));
  }

  private static void fire(JRootPane root, int keyCode, int modifiers) {
    ActionListener action = root.getActionForKeyStroke(KeyStroke.getKeyStroke(keyCode, modifiers));
    assertNotNull(action, "Expected binding for keyCode=" + keyCode + ", modifiers=" + modifiers);
    action.actionPerformed(new ActionEvent(root, ActionEvent.ACTION_PERFORMED, ""));
  }

  private static MouseWheelEvent wheelEvent(DiagramCanvas canvas, int modifiers, int wheelRotation) {
    return new MouseWheelEvent(canvas, MouseEvent.MOUSE_WHEEL, 0L, modifiers, 10, 10, 0, false,
      MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, wheelRotation);
  }

  private static Scene emptyScene() {
    return new Scene(List.of(), 0, 0, 100, 100);
  }

  private static PointerListener recordingListener(List<String> calls) {
    return new PointerListener() {
      @Override public void pressed(Point2D at) { calls.add("pressed"); }
      @Override public void pressedWithCtrl(Point2D at) { calls.add("pressedWithCtrl"); }
      @Override public void dragged(Point2D at) { calls.add("dragged"); }
      @Override public void released(Point2D at) { calls.add("released"); }
      @Override public void doubleClicked(Point2D at) { calls.add("doubleClicked"); }
      @Override public void contextMenuRequested(Point2D at) { calls.add("contextMenu"); }
      @Override public Cursor cursorAt(Point2D at) { return Cursor.getDefaultCursor(); }
    };
  }

  private static AbstractDiagramEditing<RuntimeException> stubEditing(AtomicInteger undos, AtomicInteger redos) {
    return new AbstractDiagramEditing<>(new EditorHost() {
      @Override public java.util.Locale locale() { return java.util.Locale.ENGLISH; }
      @Override public void sourceChanged(String source) {}
      @Override public String source() { return ""; }
      @Override public void undo() {}
      @Override public void redo() {}
      @Override public String trackedChangeSet() { return null; }
      @Override public void chooseChangeSet(String name) {}
      @Override public String currentChangeSet() { return null; }
      @Override public void trackChanges(boolean enabled) {}
    }) {
      @Override protected void load(String newSource) {}
      @Override public void undo() { undos.incrementAndGet(); }
      @Override public void redo() { redos.incrementAndGet(); }
    };
  }
}
