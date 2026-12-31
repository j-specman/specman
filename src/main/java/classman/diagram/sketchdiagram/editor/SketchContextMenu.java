package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.ShapeFormatting;
import classman.diagram.common.editor.shape.ShapeStyleChoice;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ShowInModelMenuItem;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import java.awt.geom.Point2D;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The menu of the diagram. With elements selected it has cut and copy, the style (shapes: with bold and italic, and the
 * alignment of their text; lines: colors, arrowheads, width, pattern) and the arrangement. What the elements have in
 * common is shown as set, and a choice is made for all of them. Paste is always there, it puts the pasted elements where
 * the menu was asked for. */
class SketchContextMenu extends JPopupMenu {
    private final EditorTexts texts;
    private final Runnable showDiagram;

    /** @param at the point of the diagram the menu was asked for
     * @param shapeStylePicker asks the user for the style and the font look of the shapes, and gives null if the user
     * cancels
     * @param lineStylePicker asks the user for the style and the look of the lines, and gives null if the user cancels
     * @param showDiagram shows the diagram as the editing has it now */
    SketchContextMenu(SketchDiagramEditing editing, SketchClipboardActions clipboard, Point2D at, EditorTexts texts,
                      Supplier<ShapeStyleChoice> shapeStylePicker, Supplier<SketchLineChoice> lineStylePicker,
                      Runnable showDiagram) {
        this.texts = texts;
        this.showDiagram = showDiagram;
        boolean hasSelection = editing.hasSelection();
        if (hasSelection) {
            add(action("menu.sketch.cut", SketchShortcuts.CUT, true, clipboard::cutSelection));
            add(action("menu.sketch.copy", SketchShortcuts.COPY, true, clipboard::copySelectionOrDiagram));
        }
        add(action("menu.sketch.paste", SketchShortcuts.PASTE, clipboard.canPaste(), () -> clipboard.pasteAt(at)));
        if (hasSelection) {
            addSeparator();
            addStyleItems(editing, shapeStylePicker, lineStylePicker);
            addArrangementItems(editing);
        }
        if (editing.canShowSelectedIconInModel()) {
            addSeparator();
            add(ShowInModelMenuItem.of(texts, editing::showSelectedIconInModel));
        }
    }

    private void addStyleItems(SketchDiagramEditing editing, Supplier<ShapeStyleChoice> shapeStylePicker,
                               Supplier<SketchLineChoice> lineStylePicker) {
        boolean hasShapes = !editing.formattingOfSelection().isEmpty();
        boolean hasLines = !editing.lineFormattingOfSelection().isEmpty();
        boolean hasIcons = !editing.iconFormattingOfSelection().isEmpty();
        if (hasShapes) {
            addShapeItems(editing, shapeStylePicker);
        }
        if (hasShapes && hasLines) {
            addSeparator();
        }
        if (hasLines) {
            add(styleItem(hasShapes ? "menu.sketch.linestyle" : "menu.style", lineStylePicker,
                chosen -> editing.changeLineFormat(lines -> lines.apply(chosen))));
        }
        if (hasIcons) {
            if (hasShapes || hasLines) {
                addSeparator();
            }
            add(opacityMenu(editing));
        }
        if (hasShapes || hasLines || hasIcons) {
            addSeparator();
        }
    }

    /** The submenu with the opacities for the selected icons, the one which all of them have marked. */
    private JMenu opacityMenu(SketchDiagramEditing editing) {
        JMenu menu = new JMenu(texts.get("menu.sketch.opacity"));
        Integer current = editing.iconFormattingOfSelection().commonOpacity();
        ButtonGroup group = new ButtonGroup();
        for (int opacity : IconFormatting.OPACITY_STEPS) {
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(opacity + " %", current != null && current == opacity);
            item.addActionListener(e -> {
                editing.changeIconFormat(icons -> icons.setOpacity(opacity));
                showDiagram.run();
            });
            group.add(item);
            menu.add(item);
        }
        return menu;
    }

    private void addArrangementItems(SketchDiagramEditing editing) {
        add(action("menu.sketch.group", SketchShortcuts.GROUP, editing.canGroup(), editing::groupSelected));
        add(action("menu.sketch.ungroup", SketchShortcuts.UNGROUP, editing.canUngroup(), editing::ungroupSelected));
        add(alignMenu(editing));
        addSeparator();
        add(split("menu.sketch.tofront", editing.canOrder(), editing::selectedToFront,
            action("menu.sketch.tofront", SketchShortcuts.TO_FRONT, editing.canOrder(), editing::selectedToFront),
            action("menu.sketch.forward", SketchShortcuts.FORWARD, editing.canOrder(), editing::selectedForward)));
        add(split("menu.sketch.toback", editing.canOrder(), editing::selectedToBack,
            action("menu.sketch.toback", SketchShortcuts.TO_BACK, editing.canOrder(), editing::selectedToBack),
            action("menu.sketch.backward", SketchShortcuts.BACKWARD, editing.canOrder(), editing::selectedBackward)));
    }

    /** The submenu to align the selected elements with each other (two at least) and to distribute them (three). */
    private JMenu alignMenu(SketchDiagramEditing editing) {
        JMenu menu = new JMenu(texts.get("menu.sketch.alignobjects"));
        menu.setEnabled(editing.canAlign());
        for (SketchAlign kind : SketchAlign.values()) {
            if (kind == SketchAlign.TOP) {
                menu.addSeparator();
            }
            menu.add(action("menu.sketch.align." + kind.name().toLowerCase(Locale.ROOT), null, true,
                () -> editing.alignSelected(kind)));
        }
        menu.addSeparator();
        menu.add(action("menu.sketch.distribute.horizontal", null, editing.canDistribute(),
            () -> editing.distributeSelected(true)));
        menu.add(action("menu.sketch.distribute.vertical", null, editing.canDistribute(),
            () -> editing.distributeSelected(false)));
        return menu;
    }

    /** An entry which does the operation when it is clicked, and has a submenu with the variants and their keys. */
    private JMenu split(String textKey, boolean isEnabled, Runnable operation, JMenuItem... variants) {
        SplitMenu menu = new SplitMenu(texts.get(textKey), () -> {
            operation.run();
            showDiagram.run();
        });
        menu.setEnabled(isEnabled);
        for (JMenuItem variant : variants) {
            menu.add(variant);
        }
        return menu;
    }

    private JMenuItem action(String textKey, KeyStroke shortcut, boolean isEnabled, Runnable operation) {
        JMenuItem item = new JMenuItem(texts.get(textKey));
        item.setAccelerator(shortcut);
        item.setEnabled(isEnabled);
        item.addActionListener(e -> {
            operation.run();
            showDiagram.run();
        });
        return item;
    }

    private void addShapeItems(SketchDiagramEditing editing, Supplier<ShapeStyleChoice> stylePicker) {
        ShapeFormatting formatting = editing.formattingOfSelection();
        add(styleItem("menu.style", stylePicker, chosen -> editing.changeFormat(shapes -> shapes.apply(chosen))));
        addSeparator();
        add(choice("menu.sketch.align.horizontal", HorizontalAlign_V001.values(), formatting.commonHorizontal(),
            horizontal -> editing.changeFormat(shapes -> shapes.setHorizontal(horizontal))));
        add(choice("menu.sketch.align.vertical", VerticalAlign_V001.values(), formatting.commonVertical(),
            vertical -> editing.changeFormat(shapes -> shapes.setVertical(vertical))));
    }

    /** An entry which asks the user for a choice and applies it unless the user cancels. */
    private <C> JMenuItem styleItem(String textKey, Supplier<C> picker, Consumer<C> apply) {
        JMenuItem item = new JMenuItem(texts.get(textKey));
        item.addActionListener(e -> {
            C chosen = picker.get();
            if (chosen != null) {
                apply.accept(chosen);
                showDiagram.run();
            }
        });
        return item;
    }

    /** A submenu with one radio item for each value, the current one marked, none if the shapes differ. */
    private <T extends Enum<T>> JMenu choice(String titleKey, T[] values, T current, Consumer<T> chosen) {
        JMenu menu = new JMenu(texts.get(titleKey));
        ButtonGroup group = new ButtonGroup();
        for (T value : values) {
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(
                texts.get("menu.sketch.align." + value.name().toLowerCase(Locale.ROOT)), value == current);
            item.addActionListener(e -> {
                chosen.accept(value);
                showDiagram.run();
            });
            group.add(item);
            menu.add(item);
        }
        return menu;
    }
}
