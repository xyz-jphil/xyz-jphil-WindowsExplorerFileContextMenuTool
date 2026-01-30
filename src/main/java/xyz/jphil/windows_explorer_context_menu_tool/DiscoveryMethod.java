package xyz.jphil.windows_explorer_context_menu_tool;

/**
 * Indicates how context menu commands were discovered.
 * This is a public API enum that library users can check.
 */
public enum DiscoveryMethod {
    /** Commands were successfully discovered via dynamic COM interface querying */
    DYNAMIC_SUCCESS,

    /** Dynamic discovery failed */
    DYNAMIC_FAILED
}
