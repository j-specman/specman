package classman.diagram.common.editor.shape;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.model.v001.shape.LinePattern_V001;
import classman.diagram.common.model.v001.shape.OutlineModel_V001;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** The controls for the width and the pattern of an outline in a style dialog, which tell an {@link OutlineChoice} what
 * the user chose. */
public final class OutlineControls {
    /** The widths the user can choose from, in pixels; the first is the standard width. */
    private static final List<Integer> WIDTHS = List.of(1, 2, 3, 4, 6, 8);
    private static final int STANDARD_WIDTH = WIDTHS.get(0);

    private final JComboBox<Integer> widthBox;
    private final JComboBox<LinePattern_V001> patternBox = new JComboBox<>(LinePattern_V001.values());
    private final JCheckBox sketchyBox = new JCheckBox();

    /** @param initial the outline the controls start from, which they show
     * @param changed is run after the user has chosen something */
    public OutlineControls(EditorTexts texts, OutlineModel_V001 initial, OutlineChoice choice, Runnable changed) {
        widthBox = new JComboBox<>(widthsWith(initial.width).toArray(new Integer[0]));
        widthBox.setSelectedItem(initial.width == null ? STANDARD_WIDTH : initial.width);
        patternBox.setSelectedItem(initial.pattern);
        sketchyBox.setSelected(initial.isSketchy);
        sketchyBox.addActionListener(e -> {
            choice.isSketchy = sketchyBox.isSelected();
            changed.run();
        });
        patternBox.setRenderer((list, value, index, selected, focus) -> {
            JLabel label = (JLabel) new DefaultListCellRenderer().getListCellRendererComponent(list, value, index,
                selected, focus);
            label.setText(texts.get("style.dialog.pattern." + value.keyword()));
            return label;
        });
        widthBox.addActionListener(e -> {
            int chosen = (Integer) widthBox.getSelectedItem();
            choice.isWidthChosen = true;
            choice.width = chosen == STANDARD_WIDTH ? null : chosen;
            changed.run();
        });
        patternBox.addActionListener(e -> {
            choice.pattern = (LinePattern_V001) patternBox.getSelectedItem();
            changed.run();
        });
    }

    /** @return the widths of the list and the width of the outline, which an agent may have written, sorted */
    private static List<Integer> widthsWith(Integer width) {
        TreeSet<Integer> widths = new TreeSet<>(WIDTHS);
        if (width != null) {
            widths.add(width);
        }
        return new ArrayList<>(widths);
    }

    public JComboBox<Integer> widthBox() {
        return widthBox;
    }

    public JComboBox<LinePattern_V001> patternBox() {
        return patternBox;
    }

    public JCheckBox sketchyBox() {
        return sketchyBox;
    }

    /** Shows the standard width, a solid and clean line, which counts as the user's choice. */
    public void showStandard() {
        widthBox.setSelectedItem(STANDARD_WIDTH);
        patternBox.setSelectedItem(LinePattern_V001.SOLID);
        sketchyBox.setSelected(false);
    }

    public boolean isStandard() {
        return (Integer) widthBox.getSelectedItem() == STANDARD_WIDTH
            && patternBox.getSelectedItem() == LinePattern_V001.SOLID && !sketchyBox.isSelected();
    }
}
