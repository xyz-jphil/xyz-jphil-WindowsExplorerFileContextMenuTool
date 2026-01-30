package xyz.jphil.windows_explorer_context_menu_tool;

import java.util.ArrayList;
import java.util.List;

/**
 * Result of a context menu operation (discovery or execution).
 * This is a public API class that library users will receive from operations.
 */
public class Result {
    /** Whether the operation succeeded */
    public boolean success;

    /** How the commands were discovered */
    public DiscoveryMethod method;

    /** Detailed information about the operation */
    public String details;

    /** ID of the command that was executed (0 if not executed) */
    public int commandId;

    /** Windows HRESULT code from the operation */
    public int hresult;

    /** All commands discovered from the context menu */
    public List<Command> commands = new ArrayList<>();

    /** Matching command names (when multiple matches found) */
    public List<String> matches = new ArrayList<>();

    /**
     * Check if the operation was successful.
     * @return true if successful
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * Get the discovery method used.
     * @return discovery method
     */
    public DiscoveryMethod getMethod() {
        return method;
    }

    /**
     * Get operation details.
     * @return details string
     */
    public String getDetails() {
        return details;
    }

    /**
     * Get all discovered commands.
     * @return list of commands
     */
    public List<Command> getCommands() {
        return commands;
    }

    /**
     * Get matching command names (when multiple matches).
     * @return list of match names
     */
    public List<String> getMatches() {
        return matches;
    }

    /**
     * Get the executed command ID.
     * @return command ID (0 if not executed)
     */
    public int getCommandId() {
        return commandId;
    }

    /**
     * Get Windows HRESULT code.
     * @return HRESULT as hex string
     */
    public String getHResultHex() {
        return "0x" + Integer.toHexString(hresult);
    }
}
