package xyz.jphil.windows_explorer_context_menu_tool.cli;

import xyz.jphil.windows_explorer_context_menu_tool.*;

/**
 * Handles formatting and output of command results in different formats (XML and human-readable).
 */
public class OutputFormatter {

    private boolean quietMode;
    private boolean showAllCommands;

    public OutputFormatter(boolean quietMode, boolean showAllCommands) {
        this.quietMode = quietMode;
        this.showAllCommands = showAllCommands;
    }

    /**
     * Output result in XML format with detailed information.
     */
    public void outputXML(Result result, String operation, String filePath, String action) {
        System.out.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        System.out.println("<result>");
        System.out.println("  <status>" + (result.success ? "success" : "error") + "</status>");
        System.out.println("  <operation>" + operation + "</operation>");

        if (filePath != null && !filePath.isEmpty()) {
            System.out.println("  <filePath><![CDATA[" + filePath + "]]></filePath>");
        }

        if (action != null && !action.isEmpty()) {
            System.out.println("  <requestedAction><![CDATA[" + action + "]]></requestedAction>");
        }

        System.out.println("  <discoveryMethod>");
        System.out.println("    <type>" +
            (result.method == DiscoveryMethod.DYNAMIC_SUCCESS ? "pure_dynamic_discovery" : "discovery_failed") +
            "</type>");
        System.out.println("    <details><![CDATA[" + result.details + "]]></details>");
        System.out.println("    <note>No caching or hardcoded fallbacks - 100% dynamic discovery for maximum reliability</note>");
        System.out.println("  </discoveryMethod>");

        if (result.commandId > 0) {
            System.out.println("  <executedCommand>");
            System.out.println("    <commandId>" + result.commandId + "</commandId>");
            System.out.println("    <hresult>0x" + Integer.toHexString(result.hresult) + "</hresult>");
            System.out.println("  </executedCommand>");
        }

        if (!result.matches.isEmpty()) {
            System.out.println("  <matches>");
            for (String match : result.matches) {
                System.out.println("    <match><![CDATA[" + match + "]]></match>");
            }
            System.out.println("  </matches>");
        }

        if (showAllCommands && !result.commands.isEmpty()) {
            System.out.println("  <allDiscoveredCommands count=\"" + result.commands.size() + "\">");
            for (Command cmd : result.commands) {
                System.out.println("    <command>");
                System.out.println("      <id>" + cmd.id + "</id>");
                System.out.println("      <name><![CDATA[" + cmd.name + "]]></name>");
                if (cmd.parent != null && !cmd.parent.isEmpty()) {
                    System.out.println("      <parent><![CDATA[" + cmd.parent + "]]></parent>");
                }
                System.out.println("      <isSubmenu>" + cmd.isSubmenu + "</isSubmenu>");
                System.out.println("    </command>");
            }
            System.out.println("  </allDiscoveredCommands>");
        }

        System.out.println("</result>");
    }

    /**
     * Output result in human-readable format.
     */
    public void outputHuman(Result result, String operation, String filePath, String action) {
        if (quietMode && result.success) {
            return;
        }

        System.out.println((result.success ? "✓ " : "✗ ") + operation +
                          (result.success ? " completed successfully" : " failed"));

        if (result.commandId > 0) {
            System.out.println("  Command ID used: " + result.commandId);
        }

        if (result.details != null && !result.details.isEmpty()) {
            System.out.println("  Details: " + result.details);
        }

        if (!result.matches.isEmpty() && result.matches.size() > 1) {
            System.out.println("  Multiple matches found:");
            for (String match : result.matches) {
                System.out.println("    - " + match);
            }
        }

        if (!result.commands.isEmpty() && ("list".equals(operation) || "explore".equals(operation)) && showAllCommands) {
            System.out.println("\n📋 All Commands Discovered (" + result.commands.size() + "):");
            System.out.println("=========================================");
            for (Command cmd : result.commands) {
                System.out.print("ID: " + cmd.id);
                if (cmd.isSubmenu && cmd.parent != null && !cmd.parent.isEmpty()) {
                    System.out.println(" | " + cmd.parent + " > " + cmd.name);
                } else {
                    System.out.println(" | " + cmd.name);
                }
            }
        }
    }
}
