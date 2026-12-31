package classman.app.tree;

import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.SceneColor;
import classman.diagram.common.render.VectorImage;
import classman.diagram.common.render.VectorImageCache;
import classman.diagram.common.render.VectorImageIcon;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.Icon;
import javax.swing.JTree;
import javax.swing.UIManager;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.util.Map;

/** Shows the elements of the live model in a tree with their names. A package has a folder, and so has the root of the
 * model, the title of the profile has a folder with angle brackets, a class has the look of a leaf though it has members
 * below it, and a member or relation has no icon, only its text. A stereotype which has an icon of its own shows it
 * behind its name, as large as the other icons of the tree. */
public class ElementTreeCellRenderer extends DefaultTreeCellRenderer {
  /** The room between the name and the icon behind it, in pixels. */
  static final int ICON_GAP = 6;
  /** The height of the room above the first row of a block for the line, in pixels. */
  private static final int SEPARATOR_ROOM = 4;

  private final VectorImageCache icons = new VectorImageCache();
  /** What the tree shows of change marks, null if it shows none. */
  private TreeMarks marks;
  private ChangePalette palette;
  private final Color plainBackground = getBackgroundNonSelectionColor();
  /** The icon behind the name, null for a row which has none. */
  private Icon iconBehindName;
  /** The tree node of the row if it is the first of a block below a class, with a line above it which separates it from
   * the block before, else null. */
  private DefaultMutableTreeNode blockStart;

  @Override
  public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                                                boolean leaf, int row, boolean hasFocus) {
    Object userObject = userObjectOf(value);
    iconBehindName = null;
    blockStart = ClassChildOrder.startsBlock(value) ? (DefaultMutableTreeNode) value : null;
    Component component = super.getTreeCellRendererComponent(tree, textShownFor(value), selected, expanded, leaf, row,
      hasFocus);
    if (userObject instanceof Package_LIMO || userObject instanceof ProfilePackage_LIMO) {
      setIcon(TreeIcons.PACKAGE);
    }
    else if (userObject instanceof String) {
      setIcon(TreeIcons.PROFILE);
    }
    else if (userObject instanceof Classifier_LIMO classifier) {
      setIcon(switch (classifier.kind()) {
        case CLASS -> TreeIcons.CLASS;
        case INTERFACE -> TreeIcons.INTERFACE;
        case ENUM -> TreeIcons.ENUM;
      });
    }
    else if (userObject instanceof Diagram_LIMO diagram) {
      setIcon(TreeIcons.diagramOfKind(diagram.kind()));
    }
    else if (userObject instanceof Stereotype_LIMO stereotype) {
      setIcon(TreeIcons.STEREOTYPE);
      iconBehindName = iconOf(stereotype);
    }
    else if (userObject instanceof AbstractMember_LIMO || userObject instanceof Relation_LIMO) {
      setIcon(null);
    }
    showMarksOf(value, expanded);
    return component;
  }

  /** @param marks says what to show of the marks of the elements, null for none
   * @param palette gives the colors of the change sets */
  void showMarks(TreeMarks marks, ChangePalette palette) {
    this.marks = marks;
    this.palette = palette;
  }

  /** A row of a marked element has the pale color of the change set behind its text, and its text is struck through if the
   * element is removed. A row which hides a mark, a collapsed node or a diagram with marks in it, gets a dot in the color
   * of the change set on its icon. */
  private void showMarksOf(Object value, boolean expanded) {
    setBackgroundNonSelectionColor(plainBackground);
    setFont(null);
    if (marks == null || !(value instanceof DefaultMutableTreeNode treeNode)) {
      return;
    }
    TreeMark mark = marks.markOf(treeNode);
    if (mark != null) {
      setBackgroundNonSelectionColor(SceneColor.parse(palette.pale(mark.changeSet())));
      if (mark.isRemoval()) {
        setFont(getFont().deriveFont(Map.of(TextAttribute.STRIKETHROUGH, TextAttribute.STRIKETHROUGH_ON)));
      }
    }
    String hint = marks.hintOf(treeNode, expanded);
    if (hint != null && getIcon() != null) {
      setIcon(new MarkedIcon(getIcon(), SceneColor.parse(palette.strong(hint))));
    }
  }

  /** @return the icon of the stereotype as large as the other icons of the tree, null if it has none or it can't be shown */
  private Icon iconOf(Stereotype_LIMO stereotype) {
    VectorImage image = icons.of(stereotype.icon.get());
    return image == null ? null : new VectorImageIcon(image, TreeIcons.SIZE);
  }

  @Override
  public Dimension getPreferredSize() {
    Dimension size = super.getPreferredSize();
    int width = iconBehindName == null ? size.width : size.width + ICON_GAP + iconBehindName.getIconWidth();
    if (blockStart != null) {
      width = Math.max(width, getInsets().left + widthOfWidestSibling() + 1);
    }
    return new Dimension(width, size.height);
  }

  @Override
  public Insets getInsets() {
    Insets insets = super.getInsets();
    return blockStart != null
      ? new Insets(insets.top + SEPARATOR_ROOM, insets.left, insets.bottom, insets.right) : insets;
  }

  @Override
  public Insets getInsets(Insets insets) {
    Insets filled = super.getInsets(insets);
    if (blockStart != null) {
      filled.top += SEPARATOR_ROOM;
    }
    return filled;
  }

  @Override
  protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    if (blockStart != null) {
      int x = getInsets().left;
      int y = SEPARATOR_ROOM / 2;
      g.setColor(UIManager.getColor("Separator.foreground"));
      g.drawLine(x, y, x + widthOfWidestSibling(), y);
    }
    if (iconBehindName != null) {
      int x = getInsets().left + (getIcon() == null ? 0 : getIcon().getIconWidth() + getIconTextGap())
        + getFontMetrics(getFont()).stringWidth(getText()) + ICON_GAP;
      iconBehindName.paintIcon(this, g, x, centerOfCapitals((Graphics2D) g) - iconBehindName.getIconHeight() / 2);
    }
  }

  /** @return the width of the longest text of the rows below the class of the row, which is the length of the line above
   * the first row of a block */
  private int widthOfWidestSibling() {
    FontMetrics metrics = getFontMetrics(getFont());
    DefaultMutableTreeNode classNode = (DefaultMutableTreeNode) blockStart.getParent();
    int widest = 0;
    for (int index = 0; index < classNode.getChildCount(); index++) {
      widest = Math.max(widest, metrics.stringWidth(textOf(classNode.getChildAt(index))));
    }
    return widest;
  }

  /** @return the y of the middle of the capital letters of the text, which is where the eye puts the middle of an icon
   * next to it. The middle of the row is lower or higher than that, depending on the font. */
  private int centerOfCapitals(Graphics2D g2) {
    FontRenderContext context = g2.getFontRenderContext();
    double capitalHeight = getFont().createGlyphVector(context, "E").getVisualBounds().getHeight();
    return getBaseline(getWidth(), getHeight()) - (int) Math.round(capitalHeight / 2);
  }

  /** @return the text which a row shows. The place for the name of a new element has no text, which would make its row
   * hardly a pixel high, and with it the field to type the name into: it shows a space, so that it is as high as a
   * name. */
  private static String textShownFor(Object value) {
    return userObjectOf(value) instanceof PendingNode ? " " : textOf(value);
  }

  /** @return the text for a tree node or the element it carries */
  public static String textOf(Object value) {
    Object userObject = userObjectOf(value);
    if (userObject instanceof AbstractNode_LIMO node) {
      return node.name.get();
    }
    if (userObject instanceof Stereotype_LIMO stereotype) {
      return stereotype.name.get();
    }
    if (userObject instanceof ProfilePackage_LIMO profilePackage) {
      return profilePackage.name.get();
    }
    if (userObject instanceof AbstractMember_LIMO member) {
      return MemberText.of(member);
    }
    if (userObject instanceof Relation_LIMO relation) {
      return RelationText.of(relation);
    }
    if (userObject instanceof PendingNode) {
      return "";
    }
    return String.valueOf(userObject);
  }

  private static Object userObjectOf(Object value) {
    return value instanceof DefaultMutableTreeNode treeNode ? treeNode.getUserObject() : value;
  }
}
