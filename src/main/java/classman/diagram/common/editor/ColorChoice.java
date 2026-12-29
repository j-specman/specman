package classman.diagram.common.editor;

import classman.diagram.common.render.SceneColor;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JPanel;
import java.awt.Color;
import java.util.function.Consumer;

/** One color of the style dialog: a button which shows the color and opens the color chooser, and a button which takes
 * the color back to the standard, which can't be pressed while the color is the standard. The first button shows the
 * standard color then. Choosing the standard color is the same as pressing the second button. */
public class ColorChoice extends JPanel {
  /** What stands for "no color" as the standard of an element which has none of that kind: fully transparent. */
  static final String NO_COLOR = "#ffffff00";

  private final String title;
  private final String standardColor;
  private final JButton choose = new JButton();
  private final JButton standard;
  private String color;

  /** @param standardColor the color which the box has without one of its own, as #rrggbb or #rrggbbaa, null if it has
   * none (a background it doesn't have), which is shown as transparent
   * @param start the color of the style, null for the standard one
   * @param changed gets the color the user has chosen as #rrggbb, or #rrggbbaa if the user made it transparent, or
   * null for the standard one */
  public ColorChoice(String title, String standardColor, String start, EditorTexts texts, Consumer<String> changed) {
    super(new FormLayout("pref, 4px, pref", "pref"));
    this.title = title;
    this.standardColor = standardColor != null ? standardColor : NO_COLOR;
    color = start;
    standard = new JButton(texts.get("style.dialog.standard"));
    choose.addActionListener(e -> {
      Color chosen = JColorChooser.showDialog(this, title, SceneColor.parse(shownColor()));
      if (chosen != null) {
        String hex = SceneColor.of(chosen);
        color = hex.equalsIgnoreCase(standardColor) ? null : hex;
        update(changed);
      }
    });
    standard.addActionListener(e -> {
      color = null;
      update(changed);
    });
    add(choose, CC.xy(1, 1));
    add(standard, CC.xy(3, 1));
    showColor();
  }

  /** @return the color the button shows: the chosen one, or the standard one */
  public String shownColor() {
    return color != null ? color : standardColor;
  }

  /** @return the button which opens the color chooser */
  public JButton chooseButton() {
    return choose;
  }

  /** Shows the standard color, without telling anyone: for the dialog which takes the whole style back to standard. */
  public void showStandard() {
    color = null;
    showColor();
  }

  @Override
  public void setEnabled(boolean enabled) {
    super.setEnabled(enabled);
    choose.setEnabled(enabled);
    showColor();
  }

  private void update(Consumer<String> changed) {
    showColor();
    changed.accept(color);
  }

  private void showColor() {
    choose.setIcon(new ColorSwatchIcon(shownColor()));
    standard.setEnabled(isEnabled() && color != null);
    choose.setToolTipText(title);
  }
}
