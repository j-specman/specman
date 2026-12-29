package classman.app;

import classman.app.tree.NameCheck;
import classman.diagram.classdiagram.render.ClassDiagramStyle;
import classman.diagram.common.editor.ColorChoice;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.StandardColors;
import classman.diagram.common.editor.StylePreview;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.SceneVectorImage;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.Metaclass_V001;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Color;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The form in which the user changes a stereotype: the name, the metaclass it applies to, the label, the icon, three colors
 * and the tag keys, with a picture of
 * a class which has the stereotype as it is now. A stereotype without a label shows only its icon, so one of the two
 * must be there. A color which is not chosen is the one of the class the stereotype is on.
 */
class StereotypePanel extends JPanel {
  private static final int FIELD_COLUMNS = 24;
  private static final StandardColors CLASS_COLORS = StandardColors.forStereotype(ClassDiagramStyle.CLASS_FILL, null);

  private final Stereotype_LIMO stereotype;
  private final NameCheck nameCheck;
  private final JTextField nameField;
  private final JTextField labelField = new JTextField(FIELD_COLUMNS);
  private final TagKeysEditor tagKeysEditor;
  private final StereotypeIconChooser iconChooser;
  private final MetaclassChooser metaclassChooser;
  private final JLabel problemLabel = new JLabel(" ");
  private final ElementStyleModel_V001 style;
  private final StylePreview preview;
  private final List<Runnable> validityListeners = new ArrayList<>();
  private final List<ColorChoice> colorChoices = new ArrayList<>();
  /** The captions of what a stereotype for a sketch icon doesn't use, greyed with it. */
  private final List<JLabel> sketchIconUnused = new ArrayList<>();

  StereotypePanel(Stereotype_LIMO stereotype, NameCheck nameCheck, EditorTexts texts) {
    super(new FormLayout("right:pref, 8px, fill:pref, 12px, fill:pref",
      "pref, 8px, pref, 8px, pref, 8px, pref, 8px, pref, 8px, pref, 8px, pref, 8px, pref, 8px, pref"));
    this.stereotype = stereotype;
    this.nameCheck = nameCheck;
    this.nameField = new StereotypeNameField(stereotype.name.get(), FIELD_COLUMNS);
    this.style = stereotype.style.get().copy();
    this.iconChooser = new StereotypeIconChooser(stereotype.icon.get());
    this.metaclassChooser = new MetaclassChooser(stereotype.appliesTo.get());
    this.preview = new StylePreview((shownStyle, changeSet) -> metaclassChooser.chosen() == Metaclass_V001.SKETCH_ICON
      ? StereotypePreview.sketchIconScene(iconChooser.iconSvg())
      : StereotypePreview.scene(nameField.getText().trim(), labelOrNull(), iconChooser.iconSvg(), shownStyle));
    setBorder(BorderFactory.createEmptyBorder(12, 12, 0, 12));
    labelField.setText(stereotype.label.get() != null ? stereotype.label.get() : "");
    tagKeysEditor = new TagKeysEditor(stereotype.tagKeys.get());
    problemLabel.setForeground(Color.RED.darker());
    addRow(1, AppTexts.STEREOTYPE_NAME, nameField);
    addRow(3, AppTexts.STEREOTYPE_APPLIES_TO, metaclassChooser);
    sketchIconUnused.add(addRow(5, AppTexts.STEREOTYPE_LABEL, labelField));
    addRow(7, AppTexts.STEREOTYPE_ICON, iconChooser);
    sketchIconUnused.add(addRow(9, texts.get("style.dialog.fill"), colorChoice("style.dialog.fill", CLASS_COLORS.fill,
      style.fill, texts, color -> style.fill = color)));
    sketchIconUnused.add(addRow(11, texts.get("style.dialog.line"), colorChoice("style.dialog.line", CLASS_COLORS.line,
      style.lineColor, texts, color -> style.lineColor = color)));
    sketchIconUnused.add(addRow(13, texts.get("style.dialog.text"), colorChoice("style.dialog.text", CLASS_COLORS.text,
      style.textColor, texts, color -> style.textColor = color)));
    JLabel tagKeysLabel = new JLabel(AppTexts.STEREOTYPE_TAG_KEYS);
    sketchIconUnused.add(tagKeysLabel);
    add(tagKeysLabel, CC.xy(1, 15, CellConstraints.RIGHT, CellConstraints.TOP));
    add(tagKeysEditor, CC.xyw(3, 15, 3));
    add(problemLabel, CC.xyw(3, 17, 3));
    add(previewPanel(texts), CC.xywh(5, 1, 1, 13));
    iconChooser.whenChanged(this::somethingChanged);
    showAppliesTo();
    listenToFields();
    showMessage();
    refreshPreview();
  }

  private JLabel addRow(int row, String label, Component field) {
    JLabel rowLabel = new JLabel(label);
    add(rowLabel, CC.xy(1, row));
    add(field, CC.xy(3, row));
    return rowLabel;
  }

  private ColorChoice colorChoice(String titleKey, String standard, String start, EditorTexts texts,
                                  Consumer<String> setter) {
    ColorChoice choice = new ColorChoice(texts.get(titleKey), standard, start, texts, color -> {
      setter.accept(color);
      refreshPreview();
    });
    colorChoices.add(choice);
    return choice;
  }

  /** Label, colors and tag keys mean nothing for a stereotype which is only a picture of a sketch, so the form leaves them
   * out then, empty and greyed, and the icon is what it needs. Choosing another metaclass makes them usable again, empty. */
  private void showAppliesTo() {
    boolean usable = metaclassChooser.chosen() != Metaclass_V001.SKETCH_ICON;
    if (!usable) {
      labelField.setText("");
      style.fill = null;
      style.lineColor = null;
      style.textColor = null;
      colorChoices.forEach(ColorChoice::showStandard);
      tagKeysEditor.clear();
    }
    labelField.setEnabled(usable);
    sketchIconUnused.forEach(label -> label.setEnabled(usable));
    colorChoices.forEach(choice -> choice.setEnabled(usable));
    tagKeysEditor.setEnabled(usable);
  }

  private void appliesToChanged() {
    showAppliesTo();
    somethingChanged();
  }

  private JPanel previewPanel(EditorTexts texts) {
    JPanel panel = new JPanel(new FormLayout("fill:pref:grow", "fill:0px:grow"));
    panel.setBorder(BorderFactory.createTitledBorder(texts.get("style.dialog.preview")));
    panel.add(preview, CC.xy(1, 1));
    return panel;
  }

  private void listenToFields() {
    nameField.getDocument().addDocumentListener(listener(this::somethingChanged));
    labelField.getDocument().addDocumentListener(listener(this::somethingChanged));
    tagKeysEditor.whenChanged(this::somethingChanged);
    metaclassChooser.whenChanged(this::appliesToChanged);
  }

  private static DocumentListener listener(Runnable changed) {
    return new DocumentListener() {
      @Override
      public void insertUpdate(DocumentEvent e) {
        changed.run();
      }

      @Override
      public void removeUpdate(DocumentEvent e) {
        changed.run();
      }

      @Override
      public void changedUpdate(DocumentEvent e) {
        changed.run();
      }
    };
  }

  private void somethingChanged() {
    showMessage();
    refreshPreview();
    validityListeners.forEach(Runnable::run);
  }

  /** @return what the message area says: what keeps the form from being accepted, else a warning which doesn't, that the
   * label is shown by another stereotype too, else what is to say about the icon, else nothing */
  String message() {
    String problem = problem();
    if (problem != null) {
      return problem;
    }
    String labelWarning = labelWarning();
    return labelWarning != null ? labelWarning : iconChooser.notice();
  }

  /** @return the warning that another stereotype shows the label too, null if none does or there is no label */
  private String labelWarning() {
    String shown = labelOrNull();
    if (shown == null) {
      return null;
    }
    for (Stereotype_LIMO other : stereotype.model().stereotypes()) {
      if (other != stereotype && shown.equals(other.label.get())) {
        return AppTexts.stereotypeLabelShared(shown);
      }
    }
    return null;
  }

  private void showMessage() {
    String message = message();
    problemLabel.setText(message == null ? " " : message);
  }

  private void refreshPreview() {
    preview.show(style, null);
  }

  /** @return null if the label is empty, which is what a stereotype has which shows only its icon */
  private String labelOrNull() {
    String label = labelField.getText().trim();
    return label.isEmpty() ? null : label;
  }

  JTextField nameField() {
    return nameField;
  }

  JTextField labelField() {
    return labelField;
  }

  StereotypeIconChooser iconChooser() {
    return iconChooser;
  }

  TagKeysEditor tagKeysEditor() {
    return tagKeysEditor;
  }

  /** @return what the form says now */
  StereotypeProperties properties() {
    return new StereotypeProperties(nameField.getText().trim(), labelOrNull(), iconChooser.iconSvg(),
      metaclassChooser.chosen(), style, tagKeysEditor.keys());
  }

  MetaclassChooser metaclassChooser() {
    return metaclassChooser;
  }

  /** @return what is wrong with the form, null if nothing is: the name is not empty, has only characters which the
   * editors can write, and no other stereotype has it, there is a label or an icon, and a tag key which is typed is one
   * which could be added */
  String problem() {
    String name = nameField.getText().trim();
    if (name.isEmpty()) {
      return AppTexts.STEREOTYPE_NAME_EMPTY;
    }
    String nameProblem = nameCheck.problemOf(stereotype, name);
    if (nameProblem != null) {
      return nameProblem;
    }
    if (metaclassChooser.chosen() == Metaclass_V001.SKETCH_ICON) {
      if (iconChooser.iconSvg() == null) {
        return AppTexts.STEREOTYPE_ICON_REQUIRED;
      }
    }
    else if (labelOrNull() == null && iconChooser.iconSvg() == null) {
      return AppTexts.STEREOTYPE_LABEL_OR_ICON_MISSING;
    }
    return tagKeysEditor.problem();
  }

  boolean isAcceptable() {
    return problem() == null;
  }

  /** @param listener is told when what the form says has changed, so that what depends on it being valid is updated */
  void whenValidityMayHaveChanged(Runnable listener) {
    validityListeners.add(listener);
  }

  /** @return whether the picture shows an icon at the class */
  boolean previewShowsIcon() {
    return preview.scene().elements.stream().anyMatch(SceneVectorImage.class::isInstance);
  }

  /** @return the texts of the picture */
  List<String> previewTexts() {
    return preview.scene().elements.stream().filter(SceneText.class::isInstance)
      .map(element -> ((SceneText) element).text).toList();
  }
}
