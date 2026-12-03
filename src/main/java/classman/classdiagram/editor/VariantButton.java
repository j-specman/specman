package classman.classdiagram.editor;

import classman.common.editor.EditorIcons;
import classman.common.editor.EditorTexts;
import classman.common.editor.PlatformInput;
import javax.swing.Icon;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JToggleButton;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** A button of the palette which can create several kinds of elements, or draw several kinds of relations. It shows the icon and the text of the
 * current kind and has a small arrow at its corner, which opens a menu with all kinds. Choosing one makes it the
 * current kind, which is remembered while the application runs, and arms the tool for it. A button which is made
 * for the first time shows its first kind. */
class VariantButton<T> extends JToggleButton {
  private static final int ARROW_WIDTH = 7;
  private static final int ARROW_HEIGHT = 4;
  private static final int ARROW_ROOM = 12;
  private static final int ARROW_MARGIN = 4;
  /** The kind which the user chose last, by the name of the button, as long as the application runs. */
  private static final Map<String, String> CHOSEN = new HashMap<>();

  private final EditorTexts texts;
  private final List<PaletteVariant<T>> variants;
  private final String buttonName;
  private final Consumer<T> chosen;
  private PaletteVariant<T> current;
  private boolean withText = true;

  /** @param variants the kinds of the button, the first one is current as long as the user hasn't chosen
   * @param buttonName names the button, under this name the choice is remembered
   * @param chosen is run with the value of a kind which the user chose in the menu */
  VariantButton(EditorTexts texts, List<PaletteVariant<T>> variants, String buttonName, Consumer<T> chosen) {
    this.texts = texts;
    this.variants = variants;
    this.buttonName = buttonName;
    this.chosen = chosen;
    this.current = remembered();
    show(current);
  }

  T currentValue() {
    return current.value;
  }

  String currentIconPath() {
    return current.iconPath;
  }

  String currentLabel() {
    return labelOf(current);
  }

  /** @return true if the button has a kind with the value */
  boolean offers(T value) {
    return variants.stream().anyMatch(v -> v.value == value);
  }

  /** Shows the kind with the value as the current one, without remembering it. */
  void showValue(T value) {
    for (PaletteVariant<T> variant : variants) {
      if (variant.value == value) {
        show(variant);
      }
    }
  }

  private PaletteVariant<T> remembered() {
    String name = CHOSEN.get(buttonName);
    for (PaletteVariant<T> variant : variants) {
      if (variant.key().equals(name)) {
        return variant;
      }
    }
    return variants.get(0);
  }

  private void show(PaletteVariant<T> variant) {
    current = variant;
    setIcon(EditorIcons.read(variant.iconPath, EditorIcons.SIZE));
    refreshTexts();
  }

  private String labelOf(PaletteVariant<T> variant) {
    return texts.get("palette.label." + variant.key());
  }

  /** Shows the text of the current kind, or none. */
  void showText(boolean withText) {
    this.withText = withText;
    refreshTexts();
  }

  private void refreshTexts() {
    setText(withText ? labelOf(current) : null);
    setToolTipText(withText ? null : texts.get("palette.create." + current.key()));
  }

  /** The button is as wide as it needs to be for the longest text of its kinds, so it doesn't change its width when
   * the user chooses another one. */
  @Override
  public Dimension getPreferredSize() {
    Dimension size = super.getPreferredSize();
    if (getText() == null || isPreferredSizeSet()) {
      return size;
    }
    FontMetrics metrics = getFontMetrics(getFont());
    int widest = variants.stream().mapToInt(v -> metrics.stringWidth(labelOf(v))).max().orElse(0);
    return new Dimension(size.width - metrics.stringWidth(getText()) + widest, size.height);
  }

  @Override
  public Insets getInsets() {
    Insets insets = super.getInsets();
    return new Insets(insets.top, insets.left, insets.bottom, insets.right + ARROW_ROOM);
  }

  @Override
  protected void processMouseEvent(MouseEvent e) {
    boolean isPress = e.getID() == MouseEvent.MOUSE_PRESSED || e.getID() == MouseEvent.MOUSE_RELEASED
      || e.getID() == MouseEvent.MOUSE_CLICKED;
    if (isPress && PlatformInput.isPrimaryButton(e) && isInArrowZone(e.getPoint()) && !getModel().isPressed()) {
      if (e.getID() == MouseEvent.MOUSE_PRESSED && isEnabled()) {
        openMenu();
      }
      e.consume();
      return;
    }
    super.processMouseEvent(e);
  }

  private boolean isInArrowZone(Point at) {
    return at.x >= getWidth() - ARROW_ROOM - ARROW_MARGIN;
  }

  private void openMenu() {
    JPopupMenu menu = new JPopupMenu();
    for (PaletteVariant<T> variant : variants) {
      Icon icon = EditorIcons.read(variant.iconPath, EditorIcons.TOGGLE_SIZE);
      JMenuItem item = new JMenuItem(labelOf(variant), icon);
      item.addActionListener(e -> choose(variant));
      menu.add(item);
    }
    menu.show(this, getWidth(), 0);
  }

  /** Makes the kind with the value the current one, remembers it, and runs what a choice in the menu runs. */
  void chooseValue(T value) {
    for (PaletteVariant<T> variant : variants) {
      if (variant.value == value) {
        choose(variant);
      }
    }
  }

  /** Lets all buttons start with their first kind again, as after a restart of the application. */
  static void forgetChoices() {
    CHOSEN.clear();
  }

  private void choose(PaletteVariant<T> variant) {
    CHOSEN.put(buttonName, variant.key());
    show(variant);
    chosen.accept(variant.value);
  }

  @Override
  protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    Graphics2D g2 = (Graphics2D) g.create();
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    Color color = UIManager.getColor("Label.foreground");
    g2.setColor(color != null ? color : Color.BLACK);
    int right = getWidth() - ARROW_MARGIN;
    int bottom = getHeight() - ARROW_MARGIN;
    g2.fillPolygon(new int[] {right - ARROW_WIDTH, right, right - ARROW_WIDTH / 2},
      new int[] {bottom - ARROW_HEIGHT, bottom - ARROW_HEIGHT, bottom}, 3);
    g2.dispose();
  }
}
