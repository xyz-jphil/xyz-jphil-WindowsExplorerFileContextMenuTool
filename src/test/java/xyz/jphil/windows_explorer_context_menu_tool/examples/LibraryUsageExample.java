package xyz.jphil.windows_explorer_context_menu_tool.examples;

import xyz.jphil.windows_explorer_context_menu_tool.*;

/**
 * Example showing how to use WindowsExplorerFileContextMenuTool as a library.
 */
public class LibraryUsageExample {
    public static void main(String[] args) {
        var api = new WindowsExplorerFileContextMenuTool();
        api.initializeCOM();

        try {
            var filePath = "G:\\My Drive\\2025-05-07-2.txt";

            // Example 1: Discover available commands
            System.out.println("=== Discovering Commands ===");
            var result = api.discoverCommands(filePath);
            if (result.success) {
                System.out.println("Found " + result.commands.size() + " commands:");
                for (var cmd : result.commands) {
                    if (cmd.isSubmenu && cmd.parent != null && !cmd.parent.isEmpty()) {
                        System.out.println("  " + cmd.parent + " > " + cmd.name + " (ID: " + cmd.id + ")");
                    } else {
                        System.out.println("  " + cmd.name + " (ID: " + cmd.id + ")");
                    }
                }
            }

            // Example 2: Execute a command
            System.out.println("\n=== Executing Command ===");
            var execResult = api.executeCommand(filePath, "copy link");
            if (execResult.success) {
                System.out.println("✓ Command executed successfully!");
                System.out.println("  Command ID: " + execResult.commandId);
                System.out.println("  HRESULT: " + execResult.getHResultHex());
            } else {
                System.err.println("✗ Command failed: " + execResult.details);
            }

        } finally {
            api.uninitializeCOM();
        }
    }
}
