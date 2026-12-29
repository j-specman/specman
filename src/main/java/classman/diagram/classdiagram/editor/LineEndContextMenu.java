package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.CenterEndMenuItem;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ShowInModelMenuItem;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.classdiagram.model.v001.EndType_V001;
import classman.model.v001.shared.RelationEnd_V001;

import javax.swing.Icon;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.util.Locale;
import java.util.function.UnaryOperator;

/** The menu of the handle at an end of a selected relation or anchor line. For an association, aggregation or
 * composition it has the submenu *Type*, which says what there is at that end (an arrowhead, nothing, or a diamond) and
 * changes it. For a relation it also opens the dialog for the style of the relation, so that there is one menu less to
 * know: it is the only menu on a relation, and where a host which keeps the relation elsewhere lets the user hide it
 * from the diagram. For both it links the end to the center of its box. An entry which doesn't
 * fit the end right now is there but can't be chosen, and its tooltip says why. */
class LineEndContextMenu extends JPopupMenu {
  private static final int TYPE_ICON_SIZE = 20;
  private static final EndType_V001[] TYPES_IN_MENU = {EndType_V001.NAVIGABLE, EndType_V001.ASSOCIATION,
    EndType_V001.COMPOSITION, EndType_V001.AGGREGATION};

  /** @param stylePicker asks the user for the style of a relation, given a copy of the one to start from, and gives
   * null if the user doesn't choose one
   * @param showDiagram shows the diagram as the editing has it now */
  LineEndContextMenu(DiagramEditing editing, RelationEnd_V001 end, EditorTexts texts,
                     UnaryOperator<ElementStyleModel_V001> stylePicker, Runnable showDiagram) {
    if (editing.isRelationSelected() && editing.offersEndTypes()) {
      add(typeMenu(editing, end, texts, showDiagram));
    }
    add(new CenterEndMenuItem(texts, editing.canCenterEnd(end), () -> {
      editing.centerEnd(end);
      showDiagram.run();
    }));
    if (editing.isRelationSelected()) {
      addSeparator();
      add(ClassStyleMenuEntry.of(editing, editing.selectedRelation(), texts, stylePicker, showDiagram));
      if (editing.canShowInModel()) {
        addSeparator();
        add(ShowInModelMenuItem.of(texts, editing::showSelectionInModel));
      }
      if (editing.canHide()) {
        addSeparator();
        add(hideItem(editing, texts, showDiagram));
      }
    }
  }

  private static JMenuItem hideItem(DiagramEditing editing, EditorTexts texts, Runnable showDiagram) {
    JMenuItem item = new JMenuItem(texts.get("menu.relation.hide"));
    item.addActionListener(e -> {
      editing.hide(editing.selectedRelation());
      showDiagram.run();
    });
    return item;
  }

  /** The types as they look at the end: the icons of the tool bar have the diamond at the left and the arrowhead at the
   * right, so they are turned around where the end is on the other side: the diamond for the end at the right, the
   * arrowhead for the end at the left. */
  private static JMenu typeMenu(DiagramEditing editing, RelationEnd_V001 end, EditorTexts texts, Runnable showDiagram) {
    JMenu menu = new JMenu(texts.get("menu.line.end.type"));
    for (EndType_V001 type : TYPES_IN_MENU) {
      JMenuItem item = new JMenuItem(texts.get("menu.line.end.type." + type.name().toLowerCase(Locale.ROOT)),
        iconOf(type, end));
      editing.canSetEndType(end, type).applyTo(item);
      item.addActionListener(e -> {
        editing.setEndType(end, type);
        showDiagram.run();
      });
      menu.add(item);
    }
    return menu;
  }

  private static Icon iconOf(EndType_V001 type, RelationEnd_V001 end) {
    String path = switch (type) {
      case NAVIGABLE -> ClassEditorIcons.NAVIGABLE;
      case ASSOCIATION -> ClassEditorIcons.ASSOCIATION;
      case COMPOSITION -> ClassEditorIcons.COMPOSITION;
      case AGGREGATION -> ClassEditorIcons.AGGREGATION;
    };
    Icon icon = EditorIcons.read(path, TYPE_ICON_SIZE);
    boolean isOnOtherSide = type.isDiamond() ? end == RelationEnd_V001.TO
      : type == EndType_V001.NAVIGABLE && end == RelationEnd_V001.FROM;
    return isOnOtherSide ? new MirroredIcon(icon) : icon;
  }
}
