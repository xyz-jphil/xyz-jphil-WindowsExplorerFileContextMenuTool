package xyz.jphil.windows_explorer_context_menu_tool.cli;

import xyz.jphil.windows_explorer_context_menu_tool.*;

/**
 * Command-line interface for Windows Explorer File Context Menu Tool.
 * Provides a CLI for discovering and executing context menu commands.
 */
public class WindowsContextMenuCLI {

    private static void printUsage() {
        System.out.println("WindowsExplorerFileContextMenuTool - Generic Context Menu Automation");
        System.out.println("=================================================================");
        System.out.println("");
        System.out.println("Usage:");
        System.out.println("  java -jar WindowsExplorerFileContextMenuTool.jar [OPTIONS] <command> <file_path> [action]");
        System.out.println("");
        System.out.println("Commands:");
        System.out.println("  list <file_path>               List all available context menu commands");
        System.out.println("  explore <file_path>            Explore available context menu options");
        System.out.println("  execute <file_path> <action>   Execute a specific action");
        System.out.println("");
        System.out.println("Options:");
        System.out.println("  --xml                     Output in XML format with detailed reporting");
        System.out.println("  --quiet                   Quiet mode (minimal output, no command list)");
        System.out.println("  --no-list                 Do not show full command list in output");
        System.out.println("  --help                    Show this help message");
        System.out.println("");
        System.out.println("🎯 Common Actions (case-insensitive matching):");
        System.out.println("  \"available offline\"         Mark file as available offline (Google Drive)");
        System.out.println("  \"online only\"              Mark file as online only (Google Drive)");
        System.out.println("  \"copy link\"                Copy link to clipboard");
        System.out.println("  \"share\"                    Share file");
        System.out.println("  \"open\"                     Open file");
        System.out.println("  \"delete\"                   Delete file");
        System.out.println("  \"properties\"               Show file properties");
        System.out.println("");
        System.out.println("🔄 Features:");
        System.out.println("  ✓ 100% Dynamic discovery (no caching, no hardcoded constants)");
        System.out.println("  ✓ Works with any file type and context menu");
        System.out.println("  ✓ Intelligent sub-menu handling");
        System.out.println("  ✓ Case-insensitive partial matching");
        System.out.println("  ✓ Multiple match detection with error reporting");
        System.out.println("  ✓ Comprehensive error handling and debugging info");
        System.out.println("");
        System.out.println("Examples:");
        System.out.println("  java -jar tool.jar list \"C:\\\\Users\\\\Name\\\\document.pdf\"");
        System.out.println("  java -jar tool.jar explore \"G:\\\\My Drive\\\\file.docx\"");
        System.out.println("  java -jar tool.jar execute \"G:\\\\My Drive\\\\file.pdf\" \"available offline\"");
        System.out.println("  java -jar tool.jar --xml --quiet execute \"C:\\\\file.txt\" \"delete\"");
    }

    public static void main(String[] args) {
        boolean xmlOutput = false;
        boolean quietMode = false;
        boolean showAllCommands = true;
        int argStart = 0;

        // Parse options
        while (argStart < args.length && args[argStart].startsWith("-")) {
            switch (args[argStart]) {
                case "--xml":
                    xmlOutput = true;
                    break;
                case "--quiet":
                    quietMode = true;
                    break;
                case "--no-list":
                    showAllCommands = false;
                    break;
                case "--help":
                case "-h":
                    printUsage();
                    System.exit(0);
                    break;
                default:
                    if (xmlOutput) {
                        Result errorResult = new Result();
                        errorResult.success = false;
                        errorResult.method = DiscoveryMethod.DYNAMIC_FAILED;
                        errorResult.details = "Unknown option: " + args[argStart];
                        OutputFormatter formatter = new OutputFormatter(quietMode, showAllCommands);
                        formatter.outputXML(errorResult, "error", null, null);
                    } else {
                        System.out.println("Error: Unknown option: " + args[argStart]);
                    }
                    System.exit(1);
            }
            argStart++;
        }

        // Create formatter
        OutputFormatter formatter = new OutputFormatter(quietMode, showAllCommands);

        // Check for help
        if (args.length <= argStart) {
            printUsage();
            System.exit(0);
        }

        if (args.length < argStart + 2) {
            if (xmlOutput) {
                Result errorResult = new Result();
                errorResult.success = false;
                errorResult.method = DiscoveryMethod.DYNAMIC_FAILED;
                errorResult.details = "Invalid arguments - file path required";
                formatter.outputXML(errorResult, "error", null, null);
            } else {
                System.out.println("Error: Invalid arguments. Use --help for usage information.");
            }
            System.exit(1);
        }

        // Create API instance
        WindowsExplorerFileContextMenuTool api = new WindowsExplorerFileContextMenuTool();

        // Initialize COM
        try {
            api.initializeCOM();
        } catch (RuntimeException e) {
            if (xmlOutput) {
                Result errorResult = new Result();
                errorResult.success = false;
                errorResult.method = DiscoveryMethod.DYNAMIC_FAILED;
                errorResult.details = "Failed to initialize COM interface: " + e.getMessage();
                formatter.outputXML(errorResult, "error", null, null);
            } else {
                System.out.println("Error: Failed to initialize COM interface: " + e.getMessage());
            }
            System.exit(1);
        }

        String command = args[argStart];
        String filePath = args[argStart + 1];

        // Check if file exists
        if (!api.fileExists(filePath)) {
            Result errorResult = new Result();
            errorResult.success = false;
            errorResult.method = DiscoveryMethod.DYNAMIC_FAILED;
            errorResult.details = "File not found: " + filePath;
            if (xmlOutput) {
                formatter.outputXML(errorResult, "error", filePath, null);
            } else {
                System.out.println("Error: File not found: " + filePath);
            }
            api.uninitializeCOM();
            System.exit(2);
        }

        try {
            if ("list".equals(command) || "explore".equals(command)) {
                Result result = api.exploreCommands(filePath);
                if (xmlOutput) {
                    formatter.outputXML(result, command, filePath, null);
                } else {
                    formatter.outputHuman(result, command, filePath, null);
                }
            } else if ("execute".equals(command)) {
                if (args.length < argStart + 3) {
                    Result errorResult = new Result();
                    errorResult.success = false;
                    errorResult.method = DiscoveryMethod.DYNAMIC_FAILED;
                    errorResult.details = "Action parameter required for execute command";
                    if (xmlOutput) {
                        formatter.outputXML(errorResult, "error", filePath, null);
                    } else {
                        System.out.println("Error: Action parameter required for execute command");
                    }
                    api.uninitializeCOM();
                    System.exit(1);
                }

                String action = args[argStart + 2];
                Result result = api.executeCommand(filePath, action);
                if (xmlOutput) {
                    formatter.outputXML(result, "execute", filePath, action);
                } else {
                    formatter.outputHuman(result, "execute", filePath, action);
                }
            } else {
                Result errorResult = new Result();
                errorResult.success = false;
                errorResult.method = DiscoveryMethod.DYNAMIC_FAILED;
                errorResult.details = "Unknown command: " + command;
                if (xmlOutput) {
                    formatter.outputXML(errorResult, "error", null, null);
                } else {
                    System.out.println("Error: Unknown command: " + command);
                }
                api.uninitializeCOM();
                System.exit(1);
            }

            api.uninitializeCOM();
            System.exit(0);

        } catch (Throwable e) {
            Result errorResult = new Result();
            errorResult.success = false;
            errorResult.method = DiscoveryMethod.DYNAMIC_FAILED;
            errorResult.details = "Unexpected error: " + e.getMessage();
            if (xmlOutput) {
                formatter.outputXML(errorResult, "error", null, null);
            } else {
                System.out.println("Error: Unexpected error: " + e.getMessage());
                e.printStackTrace();
            }
            api.uninitializeCOM();
            System.exit(1);
        }
    }
}
