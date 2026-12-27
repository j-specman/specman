package classman.app;

import classman.diagram.common.render.VectorImage;
import classman.diagram.common.render.VectorImageIcon;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Chooses the icon of a stereotype: a button to take an SVG file, a button to take the icon away, and a small picture of
 * the icon. The icon is optional and held as the markup of the SVG, not as a reference to the file, so the model file has
 * all it needs. What is to say about the icon, that a file can't be used or that an SVG is large for something which is
 * drawn tiny, is a notice which the dialog shows with its other messages, see {@link #notice()}.
 */
class StereotypeIconChooser extends JPanel {
  private static final int PREVIEW_SIZE = 16;
  private static final int GAP = 6;
  private static final int BYTES_PER_KB = 1024;
  /** The size above which an SVG is a lot for something which is drawn at the size of a letter. */
  static final int SIZE_WARNING_BYTES = 2 * BYTES_PER_KB;

  private final JLabel preview = new JLabel(AppTexts.STEREOTYPE_NO_ICON);
  private final JButton removeButton = new JButton(AppTexts.STEREOTYPE_ICON_REMOVE);
  private final List<Runnable> changeListeners = new ArrayList<>();
  private String iconSvg;
  private String notice;

  /** @param start the markup of the icon to start with, null for none */
  StereotypeIconChooser(String start) {
    setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
    JButton chooseButton = new JButton(AppTexts.STEREOTYPE_ICON_CHOOSE);
    chooseButton.addActionListener(e -> chooseFile());
    removeButton.addActionListener(e -> {
      show(null);
      changed();
    });
    add(chooseButton);
    add(Box.createHorizontalStrut(GAP));
    add(removeButton);
    add(Box.createHorizontalStrut(GAP));
    add(preview);
    show(start);
  }

  /** @return the markup of the chosen icon, null if there is none */
  String iconSvg() {
    return iconSvg;
  }

  /** @return what the user should know about the icon, null if there is nothing: that a file could not be used, that the
   * icon can't be shown, or that it is large. It goes away with the next choice. */
  String notice() {
    return notice;
  }

  /** @param listener is told when the icon or the notice has changed */
  void whenChanged(Runnable listener) {
    changeListeners.add(listener);
  }

  /** Takes the SVG as the icon, if it can be shown.
   * @return false if it can't, then the icon stays as it is */
  boolean use(String svg) {
    try {
      VectorImage.of(svg);
    }
    catch (IllegalArgumentException notShowable) {
      return false;
    }
    show(svg);
    changed();
    return true;
  }

  private void chooseFile() {
    JFileChooser chooser = new JFileChooser();
    chooser.setFileFilter(new FileNameExtensionFilter(AppTexts.SVG_FILTER, "svg"));
    if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
      return;
    }
    File file = chooser.getSelectedFile();
    try {
      if (!use(Files.readString(file.toPath(), StandardCharsets.UTF_8))) {
        refuse(file, AppTexts.STEREOTYPE_ICON_NO_SVG);
      }
    }
    catch (IOException e) {
      refuse(file, e.getMessage());
    }
  }

  private void refuse(File file, String reason) {
    notice = AppTexts.iconUnusable(file.getName(), reason);
    changed();
  }

  /** Shows the icon. An SVG which can't be shown, which a file somebody wrote can have, is shown as that, and the user can
   * replace it or take it away. */
  private void show(String svg) {
    iconSvg = svg;
    notice = null;
    removeButton.setEnabled(svg != null);
    preview.setIcon(null);
    preview.setText(svg == null ? AppTexts.STEREOTYPE_NO_ICON : AppTexts.STEREOTYPE_ICON_BROKEN);
    if (svg == null) {
      return;
    }
    try {
      preview.setIcon(new VectorImageIcon(VectorImage.of(svg), PREVIEW_SIZE));
      preview.setText(null);
    }
    catch (IllegalArgumentException notShowable) {
      notice = AppTexts.STEREOTYPE_ICON_CAN_NOT_BE_SHOWN;
      return;
    }
    int bytes = svg.getBytes(StandardCharsets.UTF_8).length;
    if (bytes > SIZE_WARNING_BYTES) {
      notice = AppTexts.iconTooLarge(kilobytes(bytes), kilobytes(SIZE_WARNING_BYTES));
    }
  }

  private void changed() {
    changeListeners.forEach(Runnable::run);
  }

  private static int kilobytes(int bytes) {
    return (bytes + BYTES_PER_KB - 1) / BYTES_PER_KB;
  }
}
