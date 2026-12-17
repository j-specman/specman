package specman.editarea.image.classman;

import specman.metatag.generic.config.MetaTagConfig;
import specman.metatag.generic.config.MetaTagConfigListener;

/** Lets a diagram draw itself anew whenever a configuration of the document changes, because its stereotypes and icons
 * show what the configurations say, and an icon whose configuration is gone shows that. */
final class ConfigChangeRedraw implements MetaTagConfigListener {
  private final Runnable redraw;

  ConfigChangeRedraw(Runnable redraw) {
    this.redraw = redraw;
  }

  @Override
  public void configReplaced(MetaTagConfig oldConfig, MetaTagConfig newConfig) {
    redraw.run();
  }

  @Override
  public void configAdded(MetaTagConfig config) {
    redraw.run();
  }

  @Override
  public void configRemoved(MetaTagConfig config) {
    redraw.run();
  }
}
