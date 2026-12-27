package classman.diagram.common.render;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Reads the SVGs of icons once, not at every drawing. A graphic which can't be shown is remembered as none, so that it is
 * not read again either. The cache grows by every different SVG it is asked for, which is no more than the icons which the
 * user has had in a session. */
public final class VectorImageCache {
  private final Map<String, Optional<VectorImage>> images = new HashMap<>();

  /** @return the graphic of the SVG, null if there is no SVG or it can't be shown */
  public VectorImage of(String svg) {
    if (svg == null) {
      return null;
    }
    return images.computeIfAbsent(svg, VectorImageCache::parsed).orElse(null);
  }

  private static Optional<VectorImage> parsed(String svg) {
    try {
      return Optional.of(VectorImage.of(svg));
    }
    catch (IllegalArgumentException notShowable) {
      return Optional.empty();
    }
  }
}
