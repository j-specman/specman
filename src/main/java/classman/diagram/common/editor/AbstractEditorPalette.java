package classman.diagram.common.editor;

import javax.swing.AbstractButton;
import javax.swing.Box;
import javax.swing.DefaultButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.SwingConstants;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The vertical tool bar at the left edge of a diagram editor window, with what every editor has: the buttons behind the
 * ones for the elements of the diagram (format painter, zoom, copy, export, tracking of changes) and the button at the
 * bottom which switches between buttons with an icon and a text and buttons with an icon only. That choice is remembered
 * while the application runs, for all editors. A button which has no icon shows its text either way.
 * <p>
 * An element is dragged from its button onto the diagram, a tool is switched on and then used on the diagram. A button
 * can have variants, see {@link VariantButton}.
 */
public abstract class AbstractEditorPalette extends JToolBar {
  /** How much larger than a standard button the text of the buttons is, which the trees of the application match. */
  public static final float TEXT_SCALE = 1.2f;
  private static final int ICON_TEXT_GAP = 8;
  private static final String BASE_FONT = "classman.palette.baseFont";

  private final EditorTexts texts;
  private final List<AbstractButton> elementButtons = new ArrayList<>();
  private final JToggleButton formatPainterButton = new JToggleButton();
  private JToggleButton freeBoxButton;
  private JToggleButton freeTextButton;
  private final JButton toggleButton = new JButton();
  private final Map<AbstractButton, String> labels = new HashMap<>();
  private final Map<AbstractButton, String> tooltips = new HashMap<>();
  private final Runnable dragSourcePressed;
  private final ChangeTrackingControls changeTracking;
  private boolean showText;

  /** @param dragSourcePressed is run when the mouse is pressed on the button of an element which is dragged and not
   * switched on, so that a tool which is armed is put away
   * @param changeTracking the buttons of the tracking of changes, which show a text like the others if the palette does */
  protected AbstractEditorPalette(EditorTexts texts, Runnable dragSourcePressed, ChangeTrackingControls changeTracking) {
    super(JToolBar.VERTICAL);
    this.texts = texts;
    this.dragSourcePressed = dragSourcePressed;
    this.changeTracking = changeTracking;
    this.showText = PaletteTextSetting.isTextShown();
    setFloatable(false);
    toggleButton.setMargin(new Insets(0, 0, 0, 0));
    toggleButton.setAlignmentX(Component.LEFT_ALIGNMENT);
    toggleButton.addActionListener(e -> toggleShowText());
  }

  /** Adds a button which is dragged onto the diagram.
   * @param key tells the texts of the button: palette.label.key and palette.create.key
   * @param iconPath null for a button which has no icon yet */
  protected void addDragButton(String key, String iconPath, Consumer<Point> dropped) {
    JButton button = new JButton();
    Icon icon = iconPath == null ? null : EditorIcons.read(iconPath, EditorIcons.SIZE);
    PaletteDragAdapter dragAdapter = new PaletteDragAdapter(() -> texts.get("palette.label." + key), () -> icon,
      dropped, dragSourcePressed);
    button.addMouseListener(dragAdapter);
    button.addMouseMotionListener(dragAdapter);
    addElementButton(button, key, icon);
  }

  /** Adds a button which is dragged onto the diagram, as well as switched on as a tool by a click. Pressing it first runs
   * what a press on a drag button runs, which puts away the tool which is on; a click on the button of the tool which was
   * on then leaves it off. The editor shows whether the tool is on by selecting the button.
   * @param dropped is run with the screen point where the button was dropped
   * @param toggled is run when the button is clicked and its tool was not on */
  protected JToggleButton addDragToolButton(String key, String iconPath, Consumer<Point> dropped, Runnable toggled) {
    JToggleButton button = new JToggleButton();
    Icon icon = iconPath == null ? null : EditorIcons.read(iconPath, EditorIcons.SIZE);
    AtomicBoolean wasOnAtPress = new AtomicBoolean();
    PaletteDragAdapter dragAdapter = new PaletteDragAdapter(() -> texts.get("palette.label." + key), () -> icon,
      dropped, () -> {
        wasOnAtPress.set(button.isSelected());
        dragSourcePressed.run();
      });
    button.addMouseListener(dragAdapter);
    button.addMouseMotionListener(dragAdapter);
    button.addActionListener(e -> {
      if (wasOnAtPress.get()) {
        button.setSelected(false);
      }
      else {
        toggled.run();
      }
    });
    addElementButton(button, key, icon);
    return button;
  }

  /** Adds a button which is dragged onto the diagram and creates what its current variant stands for. */
  protected <T> VariantButton<T> addVariantDragButton(String buttonName, List<PaletteVariant<T>> variants,
                                                      BiConsumer<T, Point> dropped) {
    VariantButton<T> button = new VariantButton<>(texts, variants, buttonName, value -> { });
    PaletteDragAdapter dragAdapter = new PaletteDragAdapter(button::currentLabel,
      () -> button.currentIconPath() == null ? null : EditorIcons.read(button.currentIconPath(), EditorIcons.SIZE),
      screenPoint -> dropped.accept(button.currentValue(), screenPoint), dragSourcePressed);
    button.setModel(new DefaultButtonModel());
    button.addMouseListener(dragAdapter);
    button.addMouseMotionListener(dragAdapter);
    styleElementButton(button);
    add(button);
    return button;
  }

  /** Adds a button which switches on a tool, which has variants.
   * @param toggled is run with the value of the current variant when the button is pressed
   * @param chosen is run with the value of the variant which the user chose in the menu */
  protected <T> VariantButton<T> addVariantToolButton(String buttonName, List<PaletteVariant<T>> variants,
                                                      Consumer<T> toggled, Consumer<T> chosen) {
    VariantButton<T> button = new VariantButton<>(texts, variants, buttonName, chosen);
    button.addActionListener(e -> toggled.accept(button.currentValue()));
    styleElementButton(button);
    add(button);
    return button;
  }

  /** Adds a button with variants which can be dragged onto the diagram, as well as switched on as a tool by a click, or
   * by choosing a variant in the menu. Pressing it first runs what a press on a drag button runs, which puts away the
   * tool which is on; a click on the button of the tool which was on then leaves it off.
   * @param dropped is run with the value of the current variant and the screen point where the button was dropped
   * @param toggled is run with the value of the current variant when the button is clicked and its tool was not on
   * @param chosen is run with the value of the variant which the user chose in the menu */
  protected <T> VariantButton<T> addVariantDragToolButton(String buttonName, List<PaletteVariant<T>> variants,
                                                          BiConsumer<T, Point> dropped, Consumer<T> toggled,
                                                          Consumer<T> chosen) {
    VariantButton<T> button = new VariantButton<>(texts, variants, buttonName, chosen);
    AtomicBoolean wasOnAtPress = new AtomicBoolean();
    PaletteDragAdapter dragAdapter = new PaletteDragAdapter(button::currentLabel,
      () -> button.currentIconPath() == null ? null : EditorIcons.read(button.currentIconPath(), EditorIcons.SIZE),
      screenPoint -> dropped.accept(button.currentValue(), screenPoint), () -> {
        wasOnAtPress.set(button.isSelected());
        dragSourcePressed.run();
      });
    button.addMouseListener(dragAdapter);
    button.addMouseMotionListener(dragAdapter);
    button.addActionListener(e -> {
      if (wasOnAtPress.get()) {
        button.setSelected(false);
      }
      else {
        toggled.accept(button.currentValue());
      }
    });
    styleElementButton(button);
    add(button);
    return button;
  }

  /** Adds a button which switches on a tool. */
  protected void addToolButton(String key, String iconPath, JToggleButton button, Runnable toggled) {
    button.addActionListener(e -> toggled.run());
    addElementButton(button, key, iconPath == null ? null : EditorIcons.read(iconPath, EditorIcons.SIZE));
  }

  /** Adds the group of the buttons for the free box and the free text behind the diagram, apart from the buttons of the
   * formal elements: each is dragged onto the diagram, as well as switched on as a tool by a click, which is then used
   * by clicking or pulling on the diagram, as the sketch diagram does it. */
  protected void addFreeBoxButtons(String boxIconPath, String textIconPath, Consumer<Point> boxDropped,
                                   Consumer<Point> textDropped, Runnable boxToolToggled, Runnable textToolToggled) {
    addSeparator();
    freeBoxButton = addDragToolButton("freebox", boxIconPath, boxDropped, boxToolToggled);
    freeTextButton = addDragToolButton("freetext", textIconPath, textDropped, textToolToggled);
  }

  /** Shows which of the tools for the free box and the free text is switched on, if one is, as a pressed button. */
  public void showFreeBoxToolArmed(boolean isBoxToolArmed, boolean isTextToolArmed) {
    freeBoxButton.setSelected(isBoxToolArmed);
    freeTextButton.setSelected(isTextToolArmed);
  }

  protected void addActionButton(String key, String iconPath, Runnable pressed) {
    JButton button = new JButton();
    button.addActionListener(e -> pressed.run());
    addElementButton(button, key, iconPath == null ? null : EditorIcons.read(iconPath, EditorIcons.SIZE));
  }

  /** Adds what every editor has behind its own buttons, and the button which switches the texts: the format painter, zoom
   * in and out, copy and export, the tracking of changes. */
  protected void addStandardButtons(Runnable formatPainterToggled, Runnable zoomedIn, Runnable zoomedOut, Runnable copied,
                                    Runnable exported) {
    addStandardButtons(formatPainterToggled, zoomedIn, zoomedOut, () -> { }, copied, exported);
  }

  /** @param addViewButtons adds the buttons of an editor which change how the diagram is shown, behind the zoom buttons */
  protected void addStandardButtons(Runnable formatPainterToggled, Runnable zoomedIn, Runnable zoomedOut,
                                    Runnable addViewButtons, Runnable copied, Runnable exported) {
    addSeparator();
    addToolButton("formatpainter", EditorIcons.FORMAT_PAINTER, formatPainterButton, formatPainterToggled);
    formatPainterButton.setEnabled(false);
    addSeparator();
    addActionButton("zoomin", EditorIcons.ZOOM_IN, zoomedIn);
    addActionButton("zoomout", EditorIcons.ZOOM_OUT, zoomedOut);
    addViewButtons.run();
    addSeparator();
    addActionButton("copy", EditorIcons.COPY, copied);
    addActionButton("export", EditorIcons.EXPORT, exported);
    addSeparator();
    for (AbstractButton button : List.of(changeTracking.trackButton(), changeTracking.changeSetButton())) {
      styleElementButton(button);
      add(button);
    }
    add(Box.createVerticalGlue());
    addSeparator();
    add(toggleButton);
    applyShowText();
  }

  /** Shows whether the format painter is armed. It can be pressed while it is armed, or while an element which it can
   * pick up is selected. */
  protected void showFormatPainter(boolean isArmed, boolean canPickUpFormat) {
    formatPainterButton.setSelected(isArmed);
    formatPainterButton.setEnabled(isArmed || canPickUpFormat);
  }

  /** @param key tells the texts of the button: palette.label.key and palette.create.key
   * @param icon null if the button has none yet, which makes it show its text whatever the user chose */
  private void addElementButton(AbstractButton button, String key, Icon icon) {
    button.setIcon(icon);
    styleElementButton(button);
    labels.put(button, texts.get("palette.label." + key));
    tooltips.put(button, texts.get("palette.create." + key));
    add(button);
  }

  /** Scales the text from the font the button had before any palette styled it: the buttons of the tracking of changes
   * are the editor's and move into every new palette, so a scale on top of the current font would grow the text with
   * each palette. */
  protected void styleElementButton(AbstractButton button) {
    Font baseFont = (Font) button.getClientProperty(BASE_FONT);
    if (baseFont == null) {
      baseFont = button.getFont();
      button.putClientProperty(BASE_FONT, baseFont);
    }
    button.setMargin(new Insets(0, 0, 0, 0));
    button.setFont(baseFont.deriveFont(baseFont.getSize2D() * TEXT_SCALE));
    button.setIconTextGap(ICON_TEXT_GAP);
    button.setHorizontalAlignment(SwingConstants.LEADING);
    button.setHorizontalTextPosition(SwingConstants.TRAILING);
    button.setAlignmentX(Component.LEFT_ALIGNMENT);
    elementButtons.add(button);
  }

  private void toggleShowText() {
    showText = !showText;
    PaletteTextSetting.setTextShown(showText);
    applyShowText();
    Container topLevel = getTopLevelAncestor();
    if (topLevel != null) {
      topLevel.revalidate();
      topLevel.repaint();
    }
  }

  private void applyShowText() {
    toggleButton.setIcon(EditorIcons.read(showText ? EditorIcons.HIDE_TEXT : EditorIcons.SHOW_TEXT,
      EditorIcons.TOGGLE_SIZE));
    toggleButton.setToolTipText(texts.get(showText ? "palette.toggle.icons.only" : "palette.toggle.icons.text"));
    changeTracking.showText(showText);
    for (AbstractButton button : elementButtons) {
      if (button instanceof VariantButton<?> variantButton) {
        variantButton.showText(showText);
      }
      else if (labels.containsKey(button)) {
        boolean showsText = showText || button.getIcon() == null;
        button.setText(showsText ? labels.get(button) : null);
        button.setToolTipText(showText ? null : tooltips.get(button));
      }
      button.setPreferredSize(null);
      button.setMaximumSize(null);
    }
    toggleButton.setMaximumSize(null);
    equalizeButtonWidths();
  }

  /** Gives all buttons, including the toggle button, the width of the widest one. */
  private void equalizeButtonWidths() {
    int maxWidth = elementButtons.stream().mapToInt(b -> b.getPreferredSize().width).max().orElse(0);
    for (AbstractButton button : elementButtons) {
      button.setPreferredSize(new Dimension(maxWidth, button.getPreferredSize().height));
      button.setMaximumSize(button.getPreferredSize());
    }
    toggleButton.setMaximumSize(new Dimension(maxWidth, toggleButton.getPreferredSize().height));
  }
}
