package xyz.jphil.windows_explorer_context_menu_tool;

/**
 * Represents a Windows Explorer context menu command.
 * This is a public API class that library users will interact with.
 */
public class Command {
    /** Command ID as assigned by Windows */
    public int id;

    /** Display name of the command */
    public String name;

    /** Parent menu name (for submenu items, empty for top-level items) */
    public String parent;

    /** Whether this command is in a submenu */
    public boolean isSubmenu;

    /**
     * Create a new Command.
     *
     * @param id Command ID
     * @param name Display name
     * @param parent Parent menu name (empty if top-level)
     * @param isSubmenu Whether this is a submenu item
     */
    public Command(int id, String name, String parent, boolean isSubmenu) {
        this.id = id;
        this.name = name;
        this.parent = parent;
        this.isSubmenu = isSubmenu;
    }

    @Override
    public String toString() {
        if (isSubmenu && parent != null && !parent.isEmpty()) {
            return parent + " > " + name + " (ID: " + id + ")";
        }
        return name + " (ID: " + id + ")";
    }
}
