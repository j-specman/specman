package classman.common.editor;

import javax.swing.Icon;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** A button of the palette which can create several kinds of elements, or draw several kinds of relations. It shows the icon and the text of the
 * current kind and has a small arrow at its corner, which opens a menu with all kinds. Choosing one makes it the
 * current kind, which is remembered while the application runs, and arms the tool for it. A button which is made
 * for the first time shows its first kind. */
public class VariantButton<T> extends DropdownArrowButton {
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
  public VariantButton(EditorTexts texts, List<PaletteVariant<T>> variants, String buttonName, Consumer<T> chosen) {
    this.texts = texts;
    this.variants = variants;
    this.buttonName = buttonName;
    this.chosen = chosen;
    this.current = remembered();
    show(current);
  }

  public T currentValue() {
    return current.value;
  }

  public String currentIconPath() {
    return current.iconPath;
  }

  public String currentLabel() {
    return labelOf(current);
  }

  /** @return true if the button has a kind with the value */
  public boolean offers(T value) {
    return variants.stream().anyMatch(v -> v.value == value);
  }

  /** Shows the kind with the value as the current one, without remembering it. */
  public void showValue(T value) {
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
    setIcon(variant.iconPath == null ? null : EditorIcons.read(variant.iconPath, EditorIcons.SIZE));
    refreshTexts();
  }

  private String labelOf(PaletteVariant<T> variant) {
    return texts.get("palette.label." + variant.key());
  }

  /** Shows the text of the current kind, or none. */
  public void showText(boolean withText) {
    this.withText = withText;
    refreshTexts();
  }

  private void refreshTexts() {
    boolean showsText = withText || current.iconPath == null;
    setText(showsText ? labelOf(current) : null);
    setToolTipText(withText ? null : texts.get("palette.create." + current.key()));
  }

  /** The button is as wide as it needs to be for the longest text of its kinds. */
  @Override
  protected List<String> possibleTexts() {
    return variants.stream().map(this::labelOf).toList();
  }

  @Override
  protected void openMenu() {
    JPopupMenu menu = new JPopupMenu();
    for (PaletteVariant<T> variant : variants) {
      Icon icon = variant.iconPath == null ? null : EditorIcons.read(variant.iconPath, EditorIcons.TOGGLE_SIZE);
      JMenuItem item = new JMenuItem(labelOf(variant), icon);
      item.addActionListener(e -> choose(variant));
      menu.add(item);
    }
    menu.show(this, getWidth(), 0);
  }

  /** Makes the kind with the value the current one, remembers it, and runs what a choice in the menu runs. */
  public void chooseValue(T value) {
    for (PaletteVariant<T> variant : variants) {
      if (variant.value == value) {
        choose(variant);
      }
    }
  }

  /** Lets all buttons start with their first kind again, as after a restart of the application. */
  public static void forgetChoices() {
    CHOSEN.clear();
  }

  private void choose(PaletteVariant<T> variant) {
    CHOSEN.put(buttonName, variant.key());
    show(variant);
    chosen.accept(variant.value);
  }
}
