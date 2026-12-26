package classman.diagram.sketchdiagram.editor;

import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/** A short line with an arrowhead at one end, for the choice of an arrowhead in the style dialog. The head stands at the
 * right for the end of a line and at the left for its start. */
final class ArrowheadIcon implements Icon {
    private static final int WIDTH = 28;
    private static final int HEIGHT = 16;
    private static final int MARGIN = 2;
    private static final int HEAD_LENGTH = 10;
    private static final int HEAD_HALF_WIDTH = 5;

    private final Arrowhead_V001 kind;
    private final boolean isAtStart;

    ArrowheadIcon(Arrowhead_V001 kind, boolean isAtStart) {
        this.kind = kind;
        this.isAtStart = isAtStart;
    }

    @Override
    public int getIconWidth() {
        return WIDTH;
    }

    @Override
    public int getIconHeight() {
        return HEIGHT;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(1.2f));
        int middle = y + HEIGHT / 2;
        int direction = isAtStart ? 1 : -1;
        int tip = isAtStart ? x + MARGIN : x + WIDTH - MARGIN;
        int other = isAtStart ? x + WIDTH - MARGIN : x + MARGIN;
        g.setColor(Color.BLACK);
        g.drawLine(kind == Arrowhead_V001.NONE || kind == Arrowhead_V001.OPEN ? tip : tip + direction * HEAD_LENGTH, middle,
            other, middle);
        if (kind != Arrowhead_V001.NONE) {
            paintHead(g, tip, middle, direction);
        }
        g.dispose();
    }

    private void paintHead(Graphics2D g, int tip, int middle, int direction) {
        int base = tip + direction * HEAD_LENGTH;
        if (kind == Arrowhead_V001.OPEN) {
            g.drawLine(base, middle - HEAD_HALF_WIDTH, tip, middle);
            g.drawLine(base, middle + HEAD_HALF_WIDTH, tip, middle);
            return;
        }
        Path2D.Double triangle = new Path2D.Double();
        triangle.moveTo(tip, middle);
        triangle.lineTo(base, middle - HEAD_HALF_WIDTH);
        triangle.lineTo(base, middle + HEAD_HALF_WIDTH);
        triangle.closePath();
        g.setColor(kind == Arrowhead_V001.FILLED ? Color.BLACK : Color.WHITE);
        g.fill(triangle);
        g.setColor(Color.BLACK);
        g.draw(triangle);
    }
}
