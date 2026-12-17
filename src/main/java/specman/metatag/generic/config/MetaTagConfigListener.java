package specman.metatag.generic.config;

/** Gets informed by the {@link MetaTagConfigRegistry} when a configuration was edited, added or removed. Whoever only
 * cares about edits implements {@link #configReplaced} alone. */
public interface MetaTagConfigListener {
  void configReplaced(MetaTagConfig oldConfig, MetaTagConfig newConfig);

  /** Called after the configuration is in the registry. */
  default void configAdded(MetaTagConfig config) {
  }

  /** Called after the configuration is out of the registry. */
  default void configRemoved(MetaTagConfig config) {
  }
}
