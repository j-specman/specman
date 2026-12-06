package specman.draganddrop;

import static specman.Specman.editor;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Rectangle;

import javax.swing.JPanel;

public class GlassPane extends JPanel {
	private JPanel insertPosIndicator;

	public GlassPane() {
		setOpaque(false);
		setLayout(null);
		createInsertPosIndicator();
		add(insertPosIndicator);
	}

	private void createInsertPosIndicator() {
		insertPosIndicator = new JPanel();
		insertPosIndicator.setBackground(new Color(85,85,85, 95));
	}

	public void setInputRecBounds(int x, int y, int width, int height) {
		insertPosIndicator.setBounds(x, y, width, height);
		editor().setCursor(new Cursor(Cursor.CROSSHAIR_CURSOR));
	}

	public Rectangle getInsertPosIndicatorBounds() {
		return insertPosIndicator.getBounds();
	}
}
