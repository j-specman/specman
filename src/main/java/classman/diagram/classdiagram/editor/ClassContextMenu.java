package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.Can;
import classman.diagram.common.editor.EditorTexts;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.Compartment_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.MethodModel_V001;
import classman.diagram.classdiagram.model.v001.change.MethodLineFormat_V001;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.util.List;
import java.util.function.UnaryOperator;

/** The menu of a class: it adds the parts which a class can have, each typed into its place in the class right away,
 * shows and hides single attributes and methods by submenus of check items, which stay open while the user checks
 * them. It opens the dialog for the style of the box (colors, font, font size), shows or hides its compartments, and
 * switches back to the width which follows the content. An entry which doesn't fit the class right now, like a second
 * stereotype, is there but can't be chosen, and its tooltip says why. */
class ClassContextMenu extends JPopupMenu {

  /** @param stylePicker asks the user for a style, given a copy of the one to start from, and gives null if the user
   * doesn't choose one
   * @param showDiagram shows the diagram as the editing has it now */
  ClassContextMenu(DiagramEditing editing, ClassModel_V001 box, TextEditor textEditor, EditorTexts texts,
                   UnaryOperator<ElementStyleModel_V001> stylePicker, Runnable showDiagram) {
    add(new StereotypeMenu(editing, box, textEditor, texts, showDiagram));
    add(taggedValueEntry(editing, box, textEditor, texts));
    for (Compartment_V001 compartment : Compartment_V001.values()) {
      add(entry(texts.get("menu.class.add." + word(box, compartment)), editing.canAddMemberTo(box, compartment),
        () -> textEditor.startNewMember(box, compartment)));
    }
    for (Compartment_V001 compartment : Compartment_V001.values()) {
      add(visibleMembersMenu(editing, box, compartment, texts, showDiagram));
    }
    addSeparator();
    add(ClassStyleMenuEntry.of(editing, box, texts, stylePicker, showDiagram));
    addSeparator();
    add(new AutomaticWidthMenuItem(editing, box, texts, showDiagram));
    if (editing.canHide()) {
      addSeparator();
      JMenuItem hide = new JMenuItem(texts.get("menu.class.hide"));
      hide.addActionListener(e -> {
        editing.hide(box);
        showDiagram.run();
      });
      add(hide);
    }
  }

  /** What the members of the compartment are called for the user: attributes, the values of an enum, methods. */
  private static String word(ClassModel_V001 box, Compartment_V001 compartment) {
    if (compartment == Compartment_V001.METHODS) {
      return "method";
    }
    return box.kind == ClassKind_V001.ENUM ? "value" : "attribute";
  }

  private static JCheckBoxMenuItem showsCompartmentItem(DiagramEditing editing, ClassModel_V001 box,
                                                        Compartment_V001 compartment, EditorTexts texts,
                                                        Runnable showDiagram) {
    JCheckBoxMenuItem item = new JCheckBoxMenuItem(texts.get("menu.class.show." + word(box, compartment) + "s"),
      compartment.isShownIn(box));
    editing.canHideCompartmentOf(box, compartment).applyTo(item);
    item.addActionListener(e -> {
      editing.setCompartmentHidden(box, compartment, compartment.isShownIn(box));
      showDiagram.run();
    });
    return item;
  }

  /** The submenu of a compartment: first a check item which shows or hides the whole compartment, then, below a
   * separator, a check item for each attribute or method, checked while it is shown. */
  private static JMenu visibleMembersMenu(DiagramEditing editing, ClassModel_V001 box, Compartment_V001 compartment,
                                          EditorTexts texts, Runnable showDiagram) {
    JMenu menu = new JMenu(texts.get("menu.class.visible." + word(box, compartment)));
    menu.add(showsCompartmentItem(editing, box, compartment, texts, showDiagram));
    boolean separated = false;
    for (AbstractMemberModel_V001 member : box.members(compartment)) {
      if (!member.hiddenMarker) {
        if (!separated) {
          menu.addSeparator();
          separated = true;
        }
        menu.add(visibleItem(editing, box, member, showDiagram));
      }
    }
    return menu;
  }

  private static JCheckBoxMenuItem visibleItem(DiagramEditing editing, ClassModel_V001 box,
                                               AbstractMemberModel_V001 member, Runnable showDiagram) {
    JCheckBoxMenuItem item = new StayOpenCheckBoxMenuItem(label(member), !member.hidden);
    canSwitch(editing, box, member).applyTo(item);
    item.addActionListener(e -> {
      if (member.hidden) {
        editing.showMember(box, member);
      }
      else {
        editing.hideMember(box, member);
      }
      item.setSelected(!member.hidden);
      canSwitch(editing, box, member).applyTo(item);
      showDiagram.run();
    });
    return item;
  }

  /** A method is told from one with the same name and other parameters by its whole line. */
  private static String label(AbstractMemberModel_V001 member) {
    return member instanceof MethodModel_V001 method ? new MethodLineFormat_V001().textOf(method) : member.name;
  }

  private static Can canSwitch(DiagramEditing editing, ClassModel_V001 box, AbstractMemberModel_V001 member) {
    return member.hidden ? editing.canShowMember(box, member) : editing.canHideMember(box, member);
  }

  /** The entry for a new tagged value. If the stereotype of the class suggests keys which the class doesn't have yet it is
   * a menu of them, with the way to type any other key right behind them. Else it is the entry which types the tagged value
   * whole. */
  private static JMenuItem taggedValueEntry(DiagramEditing editing, ClassModel_V001 box, TextEditor textEditor,
                                            EditorTexts texts) {
    Can can = editing.canAddPartsTo(box);
    String label = texts.get("menu.class.add.taggedvalue");
    List<String> offered = editing.offeredTagKeys(box);
    if (offered.isEmpty()) {
      return entry(label, can, () -> textEditor.startNewTaggedValue(box));
    }
    JMenu menu = new JMenu(label);
    can.applyTo(menu);
    for (String key : offered) {
      menu.add(entry(key, can, () -> textEditor.startNewTaggedValueWithKey(box, key)));
    }
    menu.add(entry(texts.get("menu.other"), can, () -> textEditor.startNewTaggedValue(box)));
    return menu;
  }

  private static JMenuItem entry(String label, Can can, Runnable action) {
    JMenuItem item = new JMenuItem(label);
    can.applyTo(item);
    item.addActionListener(e -> action.run());
    return item;
  }
}
