package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.SelectAllOnFocus;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.BorderFactory;
import javax.swing.JFormattedTextField;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.text.NumberFormatter;
import java.text.NumberFormat;
import java.util.function.IntConsumer;

/** The row of the menu of the grid button in which the user types a width of the grid, between the least and the
 * greatest width. Enter takes it over; a text which is not a width in that range is not taken. */
final class GridWidthRow extends JPanel {
    static final int LEAST_WIDTH = 2;
    static final int GREATEST_WIDTH = 200;
    private static final int TEXT_INDENT = 24;
    private static final int FIELD_WIDTH = 64;

    private final JFormattedTextField field;

    /** @param start the width shown first, which is put into the range if it is outside
     * @param entered is run with the width when the user presses Enter */
    GridWidthRow(EditorTexts texts, int start, IntConsumer entered) {
        super(new FormLayout(FIELD_WIDTH + "px", "pref"));
        setBorder(BorderFactory.createEmptyBorder(2, TEXT_INDENT, 2, 8));
        field = new JFormattedTextField(widthFormatter());
        field.setValue(Math.max(LEAST_WIDTH, Math.min(GREATEST_WIDTH, start)));
        field.setHorizontalAlignment(SwingConstants.LEADING);
        field.setToolTipText(texts.get("menu.grid.other"));
        field.addActionListener(e -> entered.accept((Integer) field.getValue()));
        field.addFocusListener(new SelectAllOnFocus());
        add(field, CC.xy(1, 1));
    }

    private static NumberFormatter widthFormatter() {
        NumberFormat format = NumberFormat.getIntegerInstance();
        format.setGroupingUsed(false);
        NumberFormatter formatter = new NumberFormatter(format);
        formatter.setValueClass(Integer.class);
        formatter.setMinimum(LEAST_WIDTH);
        formatter.setMaximum(GREATEST_WIDTH);
        return formatter;
    }

    /** Puts the cursor into the field; its text is selected then, so that typing replaces it. */
    void focusField() {
        field.requestFocusInWindow();
    }
}
