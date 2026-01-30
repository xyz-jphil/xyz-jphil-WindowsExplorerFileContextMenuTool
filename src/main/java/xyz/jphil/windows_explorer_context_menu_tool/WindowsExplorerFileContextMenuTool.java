package xyz.jphil.windows_explorer_context_menu_tool;

import java.lang.foreign.*;
import java.lang.invoke.*;
import java.util.*;

import static java.lang.foreign.MemoryLayout.*;
import static java.lang.foreign.MemoryLayout.PathElement.*;
import static java.lang.foreign.SymbolLookup.*;
import static java.lang.foreign.ValueLayout.*;
import static xyz.jphil.windows_explorer_context_menu_tool.internal.WindowsConstants.*;
import static xyz.jphil.windows_explorer_context_menu_tool.internal.WindowsNativeUtils.*;

import xyz.jphil.windows_explorer_context_menu_tool.internal.COMInterface;

/**
 * Main API for automating Windows Explorer context menu operations.
 * Uses Java Foreign Function and Memory API to interact with Windows COM interfaces.
 */
public class WindowsExplorerFileContextMenuTool {

    static final Linker LINKER = Linker.nativeLinker();
    static final SymbolLookup 
        STDLIB = LINKER.defaultLookup(),
        SHELL32 = libraryLookup("shell32.dll", Arena.global()),
        OLE32 = libraryLookup("ole32.dll", Arena.global()),
        USER32 = libraryLookup("user32.dll", Arena.global()),
        KERNEL32 = libraryLookup("kernel32.dll", Arena.global());

    static final MethodHandle 
        CoInitialize, CoUninitialize, CoTaskMemFree, SHParseDisplayName,
        SHBindToParent, CreatePopupMenu, DestroyMenu, GetMenuItemCount,
        GetMenuItemInfoW, GetFileAttributesW;

    static final GroupLayout MENUITEMINFO_LAYOUT = structLayout(
        JAVA_INT.withName("cbSize"), JAVA_INT.withName("fMask"), JAVA_INT.withName("fType"),
        JAVA_INT.withName("fState"), JAVA_INT.withName("wID"), paddingLayout(4),
        ADDRESS.withName("hSubMenu"), ADDRESS.withName("hbmpChecked"),
        ADDRESS.withName("hbmpUnchecked"), ADDRESS.withName("dwItemData"),
        ADDRESS.withName("dwTypeData"), JAVA_INT.withName("cch"), paddingLayout(4),
        ADDRESS.withName("hbmpItem")
    ).withName("MENUITEMINFO");

    static final GroupLayout CMINVOKECOMMANDINFO_LAYOUT = structLayout(
        JAVA_INT.withName("cbSize"), JAVA_INT.withName("fMask"), ADDRESS.withName("hwnd"),
        ADDRESS.withName("lpVerb"), ADDRESS.withName("lpParameters"),
        ADDRESS.withName("lpDirectory"), JAVA_INT.withName("nShow"),
        JAVA_INT.withName("dwHotKey"), ADDRESS.withName("hIcon")
    ).withName("CMINVOKECOMMANDINFO");

    static final VarHandle 
        MII_cbSize = MENUITEMINFO_LAYOUT.varHandle(groupElement("cbSize")),
        MII_fMask = MENUITEMINFO_LAYOUT.varHandle(groupElement("fMask")),
        MII_fType = MENUITEMINFO_LAYOUT.varHandle(groupElement("fType")),
        MII_wID = MENUITEMINFO_LAYOUT.varHandle(groupElement("wID")),
        MII_hSubMenu = MENUITEMINFO_LAYOUT.varHandle(groupElement("hSubMenu")),
        MII_dwTypeData = MENUITEMINFO_LAYOUT.varHandle(groupElement("dwTypeData")),
        MII_cch = MENUITEMINFO_LAYOUT.varHandle(groupElement("cch"));

    static final VarHandle 
        CICI_cbSize = CMINVOKECOMMANDINFO_LAYOUT.varHandle(groupElement("cbSize")),
        CICI_fMask = CMINVOKECOMMANDINFO_LAYOUT.varHandle(groupElement("fMask")),
        CICI_hwnd = CMINVOKECOMMANDINFO_LAYOUT.varHandle(groupElement("hwnd")),
        CICI_lpVerb = CMINVOKECOMMANDINFO_LAYOUT.varHandle(groupElement("lpVerb")),
        CICI_lpParameters = CMINVOKECOMMANDINFO_LAYOUT.varHandle(groupElement("lpParameters")),
        CICI_lpDirectory = CMINVOKECOMMANDINFO_LAYOUT.varHandle(groupElement("lpDirectory")),
        CICI_nShow = CMINVOKECOMMANDINFO_LAYOUT.varHandle(groupElement("nShow")),
        CICI_dwHotKey = CMINVOKECOMMANDINFO_LAYOUT.varHandle(groupElement("dwHotKey")),
        CICI_hIcon = CMINVOKECOMMANDINFO_LAYOUT.varHandle(groupElement("hIcon"));

    static {
        try {
            CoInitialize = LINKER.downcallHandle(OLE32.find("CoInitialize").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS));
            CoUninitialize = LINKER.downcallHandle(OLE32.find("CoUninitialize").orElseThrow(),
                FunctionDescriptor.ofVoid());
            CoTaskMemFree = LINKER.downcallHandle(OLE32.find("CoTaskMemFree").orElseThrow(),
                FunctionDescriptor.ofVoid(ADDRESS));
            SHParseDisplayName = LINKER.downcallHandle(SHELL32.find("SHParseDisplayName").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, ADDRESS, JAVA_INT, ADDRESS));
            SHBindToParent = LINKER.downcallHandle(SHELL32.find("SHBindToParent").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, ADDRESS, ADDRESS));
            CreatePopupMenu = LINKER.downcallHandle(USER32.find("CreatePopupMenu").orElseThrow(),
                FunctionDescriptor.of(ADDRESS));
            DestroyMenu = LINKER.downcallHandle(USER32.find("DestroyMenu").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS));
            GetMenuItemCount = LINKER.downcallHandle(USER32.find("GetMenuItemCount").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS));
            GetMenuItemInfoW = LINKER.downcallHandle(USER32.find("GetMenuItemInfoW").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, JAVA_INT, ADDRESS));
            GetFileAttributesW = LINKER.downcallHandle(KERNEL32.find("GetFileAttributesW").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS));
        } catch (Throwable e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public Result discoverCommands(String filePath) {
        var result = new Result();
        result.success = false;
        result.method = DiscoveryMethod.DYNAMIC_FAILED;

        try (var arena = Arena.ofConfined()) {
            var filePathW = toWideString(arena, filePath);
            var pidlPtr = arena.allocate(ADDRESS);
            var hr = (int) SHParseDisplayName.invokeExact(filePathW, MemorySegment.NULL, pidlPtr, 0, MemorySegment.NULL);
            if (hr != S_OK) {
                result.details = "Failed to parse file path - HRESULT: 0x" + Integer.toHexString(hr);
                return result;
            }

            var pidl = pidlPtr.get(ADDRESS, 0);
            var parentFolderPtr = arena.allocate(ADDRESS);
            var pidlLastPtr = arena.allocate(ADDRESS);
            var iidShellFolder = arena.allocate(16);
            iidShellFolder.copyFrom(MemorySegment.ofArray(IID_IShellFolder));

            hr = (int) SHBindToParent.invokeExact(pidl, iidShellFolder, parentFolderPtr, pidlLastPtr);
            if (hr != S_OK) {
                result.details = "Failed to get parent folder - HRESULT: 0x" + Integer.toHexString(hr);
                CoTaskMemFree.invokeExact(pidl);
                return result;
            }

            var pParentFolder = parentFolderPtr.get(ADDRESS, 0);
            var pidlLast = pidlLastPtr.get(ADDRESS, 0);
            var contextMenuPtr = arena.allocate(ADDRESS);
            var iidContextMenu = arena.allocate(16);
            iidContextMenu.copyFrom(MemorySegment.ofArray(IID_IContextMenu));
            var apidl = arena.allocate(ADDRESS);
            apidl.set(ADDRESS, 0, pidlLast);

            var shellFolder = new COMInterface(pParentFolder, arena);
            var getUIObjectOf = shellFolder.getMethod(10,
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT, ADDRESS, ADDRESS, ADDRESS, ADDRESS));

            hr = (int) getUIObjectOf.invokeExact(pParentFolder, MemorySegment.NULL, 1, apidl,
                iidContextMenu, MemorySegment.NULL, contextMenuPtr);
            if (hr != S_OK) {
                result.details = "Failed to get IContextMenu interface - HRESULT: 0x" + Integer.toHexString(hr);
                shellFolder.release(pParentFolder);
                CoTaskMemFree.invokeExact(pidl);
                return result;
            }

            var pContextMenu = contextMenuPtr.get(ADDRESS, 0);
            var hMenu = (MemorySegment) CreatePopupMenu.invokeExact();
            final int idCmdFirst = 1;

            var contextMenu = new COMInterface(pContextMenu, arena);
            var queryContextMenu = contextMenu.getMethod(3,
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT));

            hr = (int) queryContextMenu.invokeExact(pContextMenu, hMenu, 0, idCmdFirst, 0x7FFF, CMF_NORMAL);
            if (hr < 0) {
                result.details = "Failed to query context menu - HRESULT: 0x" + Integer.toHexString(hr);
                DestroyMenu.invokeExact(hMenu);
                contextMenu.release(pContextMenu);
                shellFolder.release(pParentFolder);
                CoTaskMemFree.invokeExact(pidl);
                return result;
            }

            var menuItemCount = (int) GetMenuItemCount.invokeExact(hMenu);
            result.commands.clear();

            for (int i = 0; i < menuItemCount; i++) {
                var mii = arena.allocate(MENUITEMINFO_LAYOUT);
                MII_cbSize.set(mii, 0, (int)MENUITEMINFO_LAYOUT.byteSize());
                MII_fMask.set(mii, 0, MIIM_ID | MIIM_STRING | MIIM_SUBMENU);
                var menuText = arena.allocate(512);
                MII_dwTypeData.set(mii, 0, menuText);
                MII_cch.set(mii, 0, 256);

                if ((int)GetMenuItemInfoW.invokeExact(hMenu, i, TRUE, mii) != 0) {
                    var text = fromWideString(menuText);
                    var wID = (int)MII_wID.get(mii, 0);
                    if (text.isEmpty() || wID == 0) continue;

                    result.commands.add(new Command(wID, text, "", false));

                    var hSubMenu = (MemorySegment)MII_hSubMenu.get(mii, 0);
                    if (hSubMenu != MemorySegment.NULL) {
                        var submenuCount = (int)GetMenuItemCount.invokeExact(hSubMenu);
                        for (int j = 0; j < submenuCount; j++) {
                            var submii = arena.allocate(MENUITEMINFO_LAYOUT);
                            MII_cbSize.set(submii, 0, (int)MENUITEMINFO_LAYOUT.byteSize());
                            MII_fMask.set(submii, 0, MIIM_ID | MIIM_STRING);
                            var submenuText = arena.allocate(512);
                            MII_dwTypeData.set(submii, 0, submenuText);
                            MII_cch.set(submii, 0, 256);

                            if ((int)GetMenuItemInfoW.invokeExact(hSubMenu, j, TRUE, submii) != 0) {
                                var subtext = fromWideString(submenuText);
                                var subID = (int)MII_wID.get(submii, 0);
                                var subType = (int)MII_fType.get(submii, 0);
                                if ((subType & MFT_SEPARATOR) != 0 || subtext.isEmpty() || subID == 0) continue;
                                result.commands.add(new Command(subID, subtext, text, true));
                            }
                        }
                    }
                }
            }

            DestroyMenu.invokeExact(hMenu);
            contextMenu.release(pContextMenu);
            shellFolder.release(pParentFolder);
            CoTaskMemFree.invokeExact(pidl);

            result.success = true;
            result.method = DiscoveryMethod.DYNAMIC_SUCCESS;
            result.details = "Pure dynamic discovery successful - found " + result.commands.size() +
                           " commands via COM interface (no caching, no hardcoded constants)";

        } catch (Throwable e) {
            result.details = "Exception during discovery: " + e.getMessage();
            e.printStackTrace();
        }
        return result;
    }

    static List<Integer> findCommandsMatching(List<Command> commands, String action) {
        var matches = new ArrayList<Integer>();
        var lowerAction = action.toLowerCase();

        // First pass: exact matches
        for (var cmd : commands) {
            if (cmd.name == null || cmd.name.isEmpty()) continue;
            if (cmd.name.toLowerCase().equals(lowerAction)) matches.add(cmd.id);
        }
        if (!matches.isEmpty()) return matches;

        // Second pass: partial matches
        var submenuMatches = new ArrayList<Integer>();
        var parentMatches = new ArrayList<Integer>();
        for (var cmd : commands) {
            if (cmd.name == null || cmd.name.isEmpty()) continue;
            var lowerName = cmd.name.toLowerCase();
            if (lowerName.contains(lowerAction) || lowerAction.contains(lowerName)) {
                (cmd.isSubmenu ? submenuMatches : parentMatches).add(cmd.id);
            }
        }
        matches.addAll(submenuMatches);
        matches.addAll(parentMatches);
        return matches;
    }

    public Result executeCommand(String filePath, String action) {
        var result = new Result();
        var discoveryResult = discoverCommands(filePath);
        if (!discoveryResult.success) {
            result.success = false;
            result.method = DiscoveryMethod.DYNAMIC_FAILED;
            result.details = "Dynamic discovery failed: " + discoveryResult.details;
            return result;
        }

        var commandIds = findCommandsMatching(discoveryResult.commands, action);
        if (commandIds.isEmpty()) {
            result.success = false;
            result.method = DiscoveryMethod.DYNAMIC_FAILED;
            result.details = "Command not found via dynamic discovery - action: '" + action +
                           "'. Available commands: " + discoveryResult.commands.size();
            result.commands = discoveryResult.commands;
            return result;
        }

        if (commandIds.size() > 1) {
            result.success = false;
            result.method = DiscoveryMethod.DYNAMIC_FAILED;
            result.details = "Multiple matching commands found - action: '" + action + "'. Please be more specific.";
            result.commands = discoveryResult.commands;
            for (var id : commandIds) {
                for (var cmd : discoveryResult.commands) {
                    if (cmd.id == id) {
                        result.matches.add(cmd.isSubmenu && cmd.parent != null && !cmd.parent.isEmpty()
                            ? cmd.parent + " > " + cmd.name : cmd.name);
                        break;
                    }
                }
            }
            return result;
        }

        var commandId = commandIds.get(0);

        try (var arena = Arena.ofConfined()) {
            var filePathW = toWideString(arena, filePath);
            var pidlPtr = arena.allocate(ADDRESS);
            var hr = (int) SHParseDisplayName.invokeExact(filePathW, MemorySegment.NULL, pidlPtr, 0, MemorySegment.NULL);
            if (hr != S_OK) {
                result.success = false;
                result.method = DiscoveryMethod.DYNAMIC_FAILED;
                result.details = "Execution failed - parse path error: 0x" + Integer.toHexString(hr);
                return result;
            }

            var pidl = pidlPtr.get(ADDRESS, 0);
            var parentFolderPtr = arena.allocate(ADDRESS);
            var pidlLastPtr = arena.allocate(ADDRESS);
            var iidShellFolder = arena.allocate(16);
            iidShellFolder.copyFrom(MemorySegment.ofArray(IID_IShellFolder));

            hr = (int) SHBindToParent.invokeExact(pidl, iidShellFolder, parentFolderPtr, pidlLastPtr);
            if (hr != S_OK) {
                result.success = false;
                result.method = DiscoveryMethod.DYNAMIC_FAILED;
                result.details = "Execution failed - parent folder error: 0x" + Integer.toHexString(hr);
                CoTaskMemFree.invokeExact(pidl);
                return result;
            }

            var pParentFolder = parentFolderPtr.get(ADDRESS, 0);
            var pidlLast = pidlLastPtr.get(ADDRESS, 0);
            var contextMenuPtr = arena.allocate(ADDRESS);
            var iidContextMenu = arena.allocate(16);
            iidContextMenu.copyFrom(MemorySegment.ofArray(IID_IContextMenu));
            var apidl = arena.allocate(ADDRESS);
            apidl.set(ADDRESS, 0, pidlLast);

            var shellFolder = new COMInterface(pParentFolder, arena);
            var getUIObjectOf = shellFolder.getMethod(10,
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT, ADDRESS, ADDRESS, ADDRESS, ADDRESS));

            hr = (int) getUIObjectOf.invokeExact(pParentFolder, MemorySegment.NULL, 1, apidl,
                iidContextMenu, MemorySegment.NULL, contextMenuPtr);
            if (hr != S_OK) {
                result.success = false;
                result.method = DiscoveryMethod.DYNAMIC_FAILED;
                result.details = "Execution failed - context menu error: 0x" + Integer.toHexString(hr);
                shellFolder.release(pParentFolder);
                CoTaskMemFree.invokeExact(pidl);
                return result;
            }

            var pContextMenu = contextMenuPtr.get(ADDRESS, 0);
            var hExecMenu = (MemorySegment) CreatePopupMenu.invokeExact();
            final int idCmdFirst = 1;

            var contextMenu = new COMInterface(pContextMenu, arena);
            var queryContextMenu = contextMenu.getMethod(3,
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT));

            hr = (int) queryContextMenu.invokeExact(pContextMenu, hExecMenu, 0, idCmdFirst, 0x7FFF, CMF_NORMAL);
            if (hr < 0) {
                result.success = false;
                result.method = DiscoveryMethod.DYNAMIC_FAILED;
                result.details = "Execution failed - query menu error: 0x" + Integer.toHexString(hr);
                DestroyMenu.invokeExact(hExecMenu);
                contextMenu.release(pContextMenu);
                shellFolder.release(pParentFolder);
                CoTaskMemFree.invokeExact(pidl);
                return result;
            }

            var ici = arena.allocate(CMINVOKECOMMANDINFO_LAYOUT);
            CICI_cbSize.set(ici, 0, (int)CMINVOKECOMMANDINFO_LAYOUT.byteSize());
            CICI_fMask.set(ici, 0, 0);
            CICI_hwnd.set(ici, 0, MemorySegment.NULL);
            CICI_nShow.set(ici, 0, SW_SHOWNORMAL);
            CICI_lpVerb.set(ici, 0, MemorySegment.ofAddress(commandId - idCmdFirst));
            CICI_lpParameters.set(ici, 0, MemorySegment.NULL);
            CICI_lpDirectory.set(ici, 0, MemorySegment.NULL);
            CICI_dwHotKey.set(ici, 0, 0);
            CICI_hIcon.set(ici, 0, MemorySegment.NULL);

            var invokeCommand = contextMenu.getMethod(4,
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
            hr = (int) invokeCommand.invokeExact(pContextMenu, ici);

            DestroyMenu.invokeExact(hExecMenu);
            contextMenu.release(pContextMenu);
            shellFolder.release(pParentFolder);
            CoTaskMemFree.invokeExact(pidl);

            result.success = (hr == S_OK);
            result.method = DiscoveryMethod.DYNAMIC_SUCCESS;
            result.commandId = commandId;
            result.hresult = hr;
            result.commands = discoveryResult.commands;
            result.details = result.success
                ? "Command executed successfully via pure dynamic discovery - ID: " + commandId
                : "Command execution failed - HRESULT: 0x" + Integer.toHexString(hr);

        } catch (Throwable e) {
            result.success = false;
            result.method = DiscoveryMethod.DYNAMIC_FAILED;
            result.details = "Exception during execution: " + e.getMessage();
            e.printStackTrace();
        }
        return result;
    }

    public Result exploreCommands(String filePath) {
        var result = discoverCommands(filePath);
        if (result.success) {
            result.details = "Exploration completed - found " + result.commands.size() + " commands";
        }
        return result;
    }

    public void initializeCOM() {
        try {
            int hr = (int) CoInitialize.invokeExact(MemorySegment.NULL);
            if (hr != S_OK) {
                throw new RuntimeException("Failed to initialize COM interface - HRESULT: 0x" + Integer.toHexString(hr));
            }
        } catch (Throwable e) {
            throw new RuntimeException("Failed to initialize COM interface", e);
        }
    }

    public void uninitializeCOM() {
        try {
            CoUninitialize.invokeExact();
        } catch (Throwable ignore) {}
    }

    public boolean fileExists(String filePath) {
        try (var arena = Arena.ofConfined()) {
            var filePathW = toWideString(arena, filePath);
            var fileAttributes = (int) GetFileAttributesW.invokeExact(filePathW);
            return fileAttributes != INVALID_FILE_ATTRIBUTES;
        } catch (Throwable e) {
            return false;
        }
    }
}
