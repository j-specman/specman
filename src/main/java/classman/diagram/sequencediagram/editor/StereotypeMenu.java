package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.Can;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JRadioButtonMenuItem;
import java.util.List;
import java.util.function.Consumer;

/** The submenu of a lifeline or a fragment for its stereotype: free text, which is typed into the head or the pentagon,
 * then one entry for each configuration of the host, then removing the stereotype. The entry of the kind the stereotype
 * has is selected. It is the counterpart of the submenu of a class. */
class StereotypeMenu extends JMenu {

  /** @param canChange whether the stereotype can be changed at all
   * @param canRemove whether there is a stereotype which can be removed
   * @param hasFreeText true if the stereotype is a free text
   * @param configName the name of the configuration which the stereotype refers to, null if it doesn't refer to one
   * @param configNames the configurations of the host to choose from
   * @param startFreeText lets the user type the free text
   * @param chooseConfig gives the element the stereotype which refers to the configuration
   * @param remove takes the stereotype away
   * @param showDiagram shows the diagram as the editing has it now */
  private StereotypeMenu(EditorTexts texts, Can canChange, Can canRemove, boolean hasFreeText, String configName,
                         List<String> configNames, Runnable startFreeText, Consumer<String> chooseConfig,
                         Runnable remove, Runnable showDiagram) {
    super(texts.get("menu.class.stereotype"));
    canChange.applyTo(this);
    ButtonGroup kinds = new ButtonGroup();
    JRadioButtonMenuItem freeText = new JRadioButtonMenuItem(texts.get("menu.class.stereotype.freetext"), hasFreeText);
    freeText.addActionListener(e -> startFreeText.run());
    kinds.add(freeText);
    add(freeText);
    addSeparator();
    for (String name : configNames) {
      JRadioButtonMenuItem item = new JRadioButtonMenuItem(name, name.equals(configName));
      item.addActionListener(e -> {
        chooseConfig.accept(name);
        showDiagram.run();
      });
      kinds.add(item);
      add(item);
    }
    if (!configNames.isEmpty()) {
      addSeparator();
    }
    JMenuItem removeItem = new JMenuItem(texts.get("menu.class.stereotype.remove"));
    canRemove.applyTo(removeItem);
    removeItem.addActionListener(e -> {
      remove.run();
      showDiagram.run();
    });
    add(removeItem);
  }

  /** @return the menu of the stereotype of the lifeline */
  static StereotypeMenu of(SequenceDiagramEditing editing, LifelineModel_V001 lifeline, SequenceTextEditor textEditor,
                           EditorTexts texts, Runnable showDiagram) {
    return new StereotypeMenu(texts, editing.canChangeStereotypeOf(lifeline), editing.canRemoveStereotypeOf(lifeline),
      editing.hasFreeTextStereotype(lifeline), editing.stereotypeConfigOf(lifeline), editing.stereotypeConfigs(),
      () -> textEditor.startStereotype(lifeline), name -> editing.setStereotypeConfig(lifeline, name),
      () -> editing.removeStereotype(lifeline), showDiagram);
  }

  /** @return the menu of the stereotype of the fragment */
  static StereotypeMenu of(SequenceDiagramEditing editing, FragmentModel_V001 fragment, SequenceTextEditor textEditor,
                           EditorTexts texts, Runnable showDiagram) {
    return new StereotypeMenu(texts, editing.canChangeStereotypeOf(fragment), editing.canRemoveStereotypeOf(fragment),
      editing.hasFreeTextStereotype(fragment), editing.stereotypeConfigOf(fragment), editing.stereotypeConfigs(),
      () -> textEditor.startStereotype(fragment), name -> editing.setStereotypeConfig(fragment, name),
      () -> editing.removeStereotype(fragment), showDiagram);
  }
}
