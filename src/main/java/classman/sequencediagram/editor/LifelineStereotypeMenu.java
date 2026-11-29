package classman.sequencediagram.editor;

import classman.common.editor.EditorTexts;
import classman.sequencediagram.model.v001.LifelineModel_V001;

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JRadioButtonMenuItem;

/** The submenu of a lifeline for its stereotype: free text, which is typed into the head, then one entry for each
 * configuration of the host, then removing the stereotype. The entry of the kind the stereotype has is selected. It
 * is the counterpart of the submenu of a class. */
class LifelineStereotypeMenu extends JMenu {
  private final SequenceDiagramEditing editing;
  private final LifelineModel_V001 lifeline;
  private final Runnable showDiagram;

  LifelineStereotypeMenu(SequenceDiagramEditing editing, LifelineModel_V001 lifeline, SequenceTextEditor textEditor,
                         EditorTexts texts, Runnable showDiagram) {
    super(texts.get("menu.class.stereotype"));
    this.editing = editing;
    this.lifeline = lifeline;
    this.showDiagram = showDiagram;
    editing.canChangeStereotypeOf(lifeline).applyTo(this);
    ButtonGroup kinds = new ButtonGroup();
    JRadioButtonMenuItem freeText = new JRadioButtonMenuItem(texts.get("menu.class.stereotype.freetext"),
      editing.hasFreeTextStereotype(lifeline));
    freeText.addActionListener(e -> textEditor.startStereotype(lifeline));
    kinds.add(freeText);
    add(freeText);
    addSeparator();
    for (String configName : editing.stereotypeConfigs()) {
      JRadioButtonMenuItem item = configItem(configName);
      kinds.add(item);
      add(item);
    }
    if (!editing.stereotypeConfigs().isEmpty()) {
      addSeparator();
    }
    add(removeItem(texts));
  }

  private JRadioButtonMenuItem configItem(String configName) {
    JRadioButtonMenuItem item = new JRadioButtonMenuItem(configName,
      configName.equals(editing.stereotypeConfigOf(lifeline)));
    item.addActionListener(e -> {
      editing.setStereotypeConfig(lifeline, configName);
      showDiagram.run();
    });
    return item;
  }

  private JMenuItem removeItem(EditorTexts texts) {
    JMenuItem item = new JMenuItem(texts.get("menu.class.stereotype.remove"));
    editing.canRemoveStereotypeOf(lifeline).applyTo(item);
    item.addActionListener(e -> {
      editing.removeStereotype(lifeline);
      showDiagram.run();
    });
    return item;
  }
}
