package classman.diagram.common.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.FontFamily_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.DiagramFonts;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.TextFont;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;
import com.jgoodies.forms.layout.RowSpec;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/** The dialog in which the user chooses the look of an element of a diagram: colors, font and font size, as far as the
 * element has them. A preview shows the element in the style, and next to it the user can switch to each change
 * set, to see whether the colors go with the colors of the change marks. The dialog works on a copy of the style.
 * What the preview shows is the business of the form of the diagram, which gives the dialog the function for it. */
public class ElementStyleDialog extends JDialog {
  private static final int PREVIEW_FONT_SIZE = 14;

  private final ChangePalette palette;
  private final EditorTexts texts;
  private final ElementStyleModel_V001 style;
  private final Set<StyleProperty_V001> properties;
  private final StylePreview preview;
  private final ButtonGroup markGroup = new ButtonGroup();
  private final List<JRadioButton> markButtons = new ArrayList<>();
  private final List<ColorChoice> colorChoices = new ArrayList<>();
  private final JComboBox<FontFamily_V001> fontCombo = new JComboBox<>(FontFamily_V001.values());
  private final JComboBox<Integer> sizeCombo = new JComboBox<>(ElementStyleModel_V001.FONT_SIZES.toArray(new Integer[0]));
  private final JButton resetButton;
  private final JButton okButton;
  private ElementStyleModel_V001 result;
  private String shownChangeSet;
  private final List<Runnable> resetCallbacks = new ArrayList<>();
  private JPanel formPanel;
  private int lastFormRow;
  private boolean extrasAreStandard = true;

  /** @param start the style of the element, which the dialog doesn't change
   * @param palette the colors of the change sets
   * @param changeSets the names of the change sets the preview can show
   * @param titleKey the key of the title of the dialog
   * @param properties the parts of the style which the element has, there is a row for each of them
   * @param standard the colors of the element without colors of its own
   * @param previewScenes gives the picture of the element in a style, with the marks of a change set if there is one,
   * null for the unmarked element. It is called when the preview is painted, never while the dialog is built. */
  public ElementStyleDialog(Window owner, ElementStyleModel_V001 start, ChangePalette palette,
                            List<String> changeSets, EditorTexts texts, String titleKey,
                            Set<StyleProperty_V001> properties, StandardColors standard,
                            BiFunction<ElementStyleModel_V001, String, Scene> previewScenes) {
    super(owner, texts.get(titleKey), ModalityType.APPLICATION_MODAL);
    this.palette = palette;
    this.texts = texts;
    this.style = start.copy();
    this.properties = properties;
    this.preview = new StylePreview(previewScenes);
    this.okButton = new JButton(UIManager.getString("OptionPane.okButtonText"));
    this.resetButton = new JButton(texts.get("style.dialog.standard.all"));
    prepareFontCombo();
    prepareSizeCombo();
    setLayout(new FormLayout("pref, 8px, fill:pref:grow", "fill:pref, 8px, pref"));
    ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
    add(form(standard), CC.xy(1, 1));
    add(previewPanel(changeSets), CC.xy(3, 1));
    add(buttons(), CC.xyw(1, 3, 3));
    refreshPreview();
    setResizable(false);
    pack();
    setLocationRelativeTo(owner);
  }

  /** Shows the dialog and waits for the user.
   * @return the style the user has chosen, null if the user cancels */
  public ElementStyleModel_V001 choose() {
    setVisible(true);
    return result;
  }

  /** @return the style the user has confirmed, null while the user hasn't */
  ElementStyleModel_V001 result() { return result; }

  StylePreview preview() { return preview; }

  JComboBox<FontFamily_V001> fontCombo() { return fontCombo; }

  JComboBox<Integer> sizeCombo() { return sizeCombo; }

  JButton okButton() { return okButton; }

  JButton resetButton() { return resetButton; }

  /** Adds a row below the others, for a part of the look which is not in the style model: a derived dialog calls this
   * after the constructor of this class is done, so that its own fields are set. */
  protected final void appendRow(String labelKey, JComponent component) {
    FormLayout layout = (FormLayout) formPanel.getLayout();
    layout.appendRow(RowSpec.decode("8px"));
    layout.appendRow(RowSpec.decode("pref"));
    lastFormRow += 2;
    formPanel.add(new JLabel(texts.get(labelKey)), CC.xy(1, lastFormRow));
    formPanel.add(component, CC.xy(3, lastFormRow));
    pack();
  }

  /** Registers what is done when the user takes everything back to the standard, for the rows which were appended. */
  protected final void onResetToStandard(Runnable callback) {
    resetCallbacks.add(callback);
  }

  /** Tells the dialog whether the appended rows show the standard, which decides whether there is anything to reset,
   * and shows the preview anew. */
  protected final void extrasChanged(boolean areStandard) {
    extrasAreStandard = areStandard;
    refreshPreview();
  }

  /** @return the choices of the colors the element has, in the order fill, text, line */
  List<ColorChoice> colorChoices() { return colorChoices; }

  /** @return the radio buttons: first the one for the unmarked element, then one for each change set */
  List<JRadioButton> markButtons() { return markButtons; }

  private JPanel form(StandardColors standard) {
    Map<String, JComponent> rows = new LinkedHashMap<>();
    if (properties.contains(StyleProperty_V001.FILL)) {
      rows.put("style.dialog.fill", colorChoice("style.dialog.fill", standard.fill, style.fill,
        color -> style.fill = color));
    }
    if (properties.contains(StyleProperty_V001.TEXT_COLOR)) {
      rows.put("style.dialog.text", colorChoice("style.dialog.text", standard.text, style.textColor,
        color -> style.textColor = color));
    }
    if (properties.contains(StyleProperty_V001.LINE_COLOR)) {
      rows.put("style.dialog.line", colorChoice("style.dialog.line", standard.line, style.lineColor,
        color -> style.lineColor = color));
    }
    if (properties.contains(StyleProperty_V001.FONT)) {
      rows.put("style.dialog.font", fontCombo);
    }
    if (properties.contains(StyleProperty_V001.FONT_SIZE)) {
      rows.put("style.dialog.size", sizeCombo);
    }
    return formOf(rows);
  }

  private JPanel formOf(Map<String, JComponent> rows) {
    StringBuilder rowSpecs = new StringBuilder();
    for (int i = 0; i < rows.size(); i++) {
      rowSpecs.append(i == 0 ? "pref" : ", 8px, pref");
    }
    JPanel form = new JPanel(new FormLayout("right:pref, 12px, fill:pref", rowSpecs.toString()));
    formPanel = form;
    int row = 1;
    for (Map.Entry<String, JComponent> entry : rows.entrySet()) {
      form.add(new JLabel(texts.get(entry.getKey())), CC.xy(1, row));
      form.add(entry.getValue(), CC.xy(3, row));
      lastFormRow = row;
      row += 2;
    }
    return form;
  }

  private ColorChoice colorChoice(String titleKey, String standardColor, String start, Consumer<String> setter) {
    ColorChoice choice = new ColorChoice(texts.get(titleKey), standardColor, start, texts, color -> {
      setter.accept(color);
      refreshPreview();
    });
    colorChoices.add(choice);
    return choice;
  }

  /** The names of the fonts are shown in their own fonts. */
  private void prepareFontCombo() {
    DefaultListCellRenderer base = new DefaultListCellRenderer();
    fontCombo.setRenderer((list, value, index, selected, focus) -> {
      JLabel label = (JLabel) base.getListCellRendererComponent(list, value, index, selected, focus);
      label.setText(value.sourceName);
      label.setFont(DiagramFonts.plain(value, PREVIEW_FONT_SIZE));
      return label;
    });
    fontCombo.setSelectedItem(style.font != null ? style.font : TextFont.DEFAULT.family);
    fontCombo.addActionListener(e -> {
      FontFamily_V001 chosen = (FontFamily_V001) fontCombo.getSelectedItem();
      style.font = chosen == TextFont.DEFAULT.family ? null : chosen;
      refreshPreview();
    });
  }

  private void prepareSizeCombo() {
    sizeCombo.setSelectedItem(style.fontSize != null ? style.fontSize : TextFont.DEFAULT.size);
    sizeCombo.addActionListener(e -> {
      Integer chosen = (Integer) sizeCombo.getSelectedItem();
      style.fontSize = chosen == TextFont.DEFAULT.size ? null : chosen;
      refreshPreview();
    });
  }

  private JPanel previewPanel(List<String> changeSets) {
    JPanel panel = new JPanel(new FormLayout("fill:pref:grow, 8px, fill:pref", "fill:pref:grow"));
    panel.setBorder(BorderFactory.createTitledBorder(texts.get("style.dialog.preview")));
    panel.add(preview, CC.xy(1, 1));
    panel.add(markRows(changeSets), CC.xy(3, 1));
    return panel;
  }

  /** One row for the unmarked element and one for each change set, all of the same height. */
  private JPanel markRows(List<String> changeSets) {
    StringBuilder rowSpecs = new StringBuilder("fill:pref:grow");
    for (int i = 0; i < changeSets.size(); i++) {
      rowSpecs.append(", 2px, fill:pref:grow");
    }
    JPanel marks = new JPanel(new FormLayout("fill:pref", rowSpecs.toString()));
    marks.add(markRow(texts.get("style.dialog.unmarked"), null), CC.xy(1, 1));
    for (int i = 0; i < changeSets.size(); i++) {
      String changeSet = changeSets.get(i);
      marks.add(markRow(changeSet, changeSet), CC.xy(1, 3 + 2 * i));
    }
    return marks;
  }

  /** A radio button which switches the preview to the change set. Like the items of Specman's change set menu, the row
   * has the pale color of the change set and the name has the strong one behind it. */
  private JPanel markRow(String label, String changeSet) {
    JRadioButton button = new JRadioButton(label, changeSet == null);
    button.addActionListener(e -> {
      shownChangeSet = changeSet;
      refreshPreview();
    });
    markGroup.add(button);
    markButtons.add(button);
    JPanel row = new JPanel(new FormLayout("2px, left:pref", "center:pref:grow"));
    row.add(button, CC.xy(2, 1));
    if (changeSet != null) {
      button.setText("<html><table cellspacing='0' cellpadding='1'><tr><td bgcolor='" + palette.strong(changeSet)
        + "'>" + label + "</td></tr></table></html>");
      button.setOpaque(false);
      row.setBackground(Color.decode(palette.pale(changeSet)));
    }
    return row;
  }

  private JPanel buttons() {
    JPanel buttons = new JPanel(new FormLayout("pref, fill:pref:grow, pref, 6px, pref", "pref"));
    resetButton.addActionListener(e -> resetToStandard());
    okButton.addActionListener(e -> {
      result = style.copy();
      dispose();
    });
    JButton cancel = new JButton(UIManager.getString("OptionPane.cancelButtonText"));
    cancel.addActionListener(e -> dispose());
    buttons.add(resetButton, CC.xy(1, 1));
    buttons.add(okButton, CC.xy(3, 1));
    buttons.add(cancel, CC.xy(5, 1));
    getRootPane().setDefaultButton(okButton);
    return buttons;
  }

  /** Takes all parts of the style back to the standard: the colors, the font and its size. */
  private void resetToStandard() {
    style.fill = null;
    style.textColor = null;
    style.lineColor = null;
    style.font = null;
    style.fontSize = null;
    colorChoices.forEach(ColorChoice::showStandard);
    resetCallbacks.forEach(Runnable::run);
    extrasAreStandard = true;
    fontCombo.setSelectedItem(TextFont.DEFAULT.family);
    sizeCombo.setSelectedItem(TextFont.DEFAULT.size);
    refreshPreview();
  }

  /** The button which resets everything can only be pressed while something is not standard. */
  private void refreshPreview() {
    preview.show(style, shownChangeSet);
    resetButton.setEnabled(!style.isStandard() || !extrasAreStandard);
  }
}
