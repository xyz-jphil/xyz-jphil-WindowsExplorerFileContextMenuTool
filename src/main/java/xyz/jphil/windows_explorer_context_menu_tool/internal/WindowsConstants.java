package xyz.jphil.windows_explorer_context_menu_tool.internal;

import static xyz.jphil.windows_explorer_context_menu_tool.internal.WindowsNativeUtils.parseGUID;

/**
 * Windows API constants.
 * This is an internal class not exposed to library users.
 */
public class WindowsConstants {
    
    public static final int 
        // Windows HRESULT codes
        S_OK = 0,

        // Context menu flags
        CMF_NORMAL = 0x00000000,

        // Menu item info masks
        MIIM_ID = 0x00000002,
        MIIM_STRING = 0x00000040,
        MIIM_SUBMENU = 0x00000004,
        MIIM_FTYPE = 0x00000100,

        // Window display flags
        SW_SHOWNORMAL = 1,

        // Menu flags
        MF_BYPOSITION = 0x00000400,
        MFT_SEPARATOR = 0x00000800,

        // File attributes
        INVALID_FILE_ATTRIBUTES = -1,

        // Boolean values for Windows API
        TRUE = 1;

    // COM GUIDs
    public static final byte[] 
        IID_IShellFolder = parseGUID("{000214E6-0000-0000-C000-000000000046}"),
        IID_IContextMenu = parseGUID("{000214E4-0000-0000-C000-000000000046}");

    private WindowsConstants() {
        // Utility class, no instantiation
    }
}
