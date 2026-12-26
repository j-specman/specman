package classman.diagram.common.editor;

import javax.swing.Icon;

/** One of the things which a palette button can create: an element kind or a relation type.
 * @param <T> what the variant stands for */
public class PaletteVariant<T> {
  public final T value;
  public final String iconPath;
  private final String key;

  /** @param key tells the texts of the variant: palette.label.key and palette.create.key */
  public PaletteVariant(String key, T value, String iconPath) {
    this.key = key;
    this.value = value;
    this.iconPath = iconPath;
  }

  public String key() {
    return key;
  }

  /** @return the icon of the variant in the size, null if it has none; a variant whose icon doesn't come from a file
   * of the application overrides this */
  public Icon icon(int size) {
    return iconPath == null ? null : EditorIcons.read(iconPath, size);
  }

  /** @return the text of the variant on its button and in the menu */
  public String label(EditorTexts texts) {
    return texts.get("palette.label." + key);
  }

  /** @return what the tooltip of the button says about the variant if the button shows no text */
  public String creationHint(EditorTexts texts) {
    return texts.get("palette.create." + key);
  }
}
