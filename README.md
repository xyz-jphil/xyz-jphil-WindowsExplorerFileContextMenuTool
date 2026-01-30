# Windows Explorer File Context Menu Tool

A powerful Java library and CLI tool for automating Windows Explorer context menu operations. Built with Java Foreign Function and Memory API (stable in Java 22+), this tool provides programmatic access to any Windows context menu action.

## Features

- **100% Dynamic Discovery**: No hardcoded constants - discovers menu structure at runtime
- **Universal Compatibility**: Works with any file type and context menu provider
- **Dual Usage**: Use as a library in your Java projects or as a standalone CLI tool
- **Intelligent Matching**: Case-insensitive partial matching with submenu support
- **Comprehensive Error Reporting**: Detailed XML and human-readable output formats
- **Pure Java**: No external dependencies except SLF4J (optional for logging)

## Key Use Cases

- Google Drive file management (Available offline/Online only)
- Automated file operations (Copy link, Share, Properties, etc.)
- Batch context menu operations
- System integration and workflow automation

## Requirements

- Windows operating system (uses native Windows COM APIs)
- **Java 25 LTS** (Foreign Function & Memory API is stable)
- Maven 3.6+ (for building from source)

## Installation

### As a Maven Dependency

Add to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.xyz-jphil</groupId>
    <artifactId>xyz-jphil-WindowsExplorerFileContextMenuTool</artifactId>
    <version>1.0</version>
</dependency>
```

### Building from Source

```bash
git clone https://github.com/xyz-jphil/xyz-jphil-WindowsExplorerFileContextMenuTool.git
cd xyz-jphil-WindowsExplorerFileContextMenuTool
mvn clean package
```

This creates:
- `target/xyz-jphil-WindowsExplorerFileContextMenuTool-1.0.jar` - Library JAR
- `target/xyz-jphil-WindowsExplorerFileContextMenuTool-1.0-executable.jar` - Shaded JAR with all dependencies

## Usage

### As a Library

See the complete example in [`src/test/java/.../examples/LibraryUsageExample.java`](src/test/java/xyz/jphil/windows_explorer_context_menu_tool/examples/LibraryUsageExample.java):

```java
import xyz.jphil.windows_explorer_context_menu_tool.*;

var api = new WindowsExplorerFileContextMenuTool();
api.initializeCOM();

try {
    var filePath = "G:\\My Drive\\document.pdf";

    // Discover available commands
    var result = api.discoverCommands(filePath);
    if (result.success) {
        System.out.println("Found " + result.commands.size() + " commands:");
        for (var cmd : result.commands) {
            System.out.println("  " + cmd.name + " (ID: " + cmd.id + ")");
        }
    }

    // Execute a command
    var execResult = api.executeCommand(filePath, "copy link");
    if (execResult.success) {
        System.out.println("✓ Command executed successfully!");
    }
} finally {
    api.uninitializeCOM();
}
```

**Run with native access enabled:**

```bash
java --enable-native-access=ALL-UNNAMED -jar your-app.jar
```

### Batch Operations

```java
import java.nio.file.*;

var api = new WindowsExplorerFileContextMenuTool();
api.initializeCOM();

try {
    var files = Files.list(Path.of("G:\\My Drive\\Important"))
        .filter(Files::isRegularFile)
        .toList();

    // Make all files available offline
    for (var file : files) {
        var result = api.executeCommand(file.toString(), "available offline");
        if (result.success) {
            System.out.println("Marked offline: " + file.getFileName());
        }
    }
} finally {
    api.uninitializeCOM();
}
```

### As a CLI Tool

#### List Available Commands

```bash
java --enable-native-access=ALL-UNNAMED \
  -jar target/xyz-jphil-WindowsExplorerFileContextMenuTool-1.0-executable.jar \
  list "C:\path\to\file.pdf"
```

#### Execute a Command

```bash
java --enable-native-access=ALL-UNNAMED \
  -jar target/xyz-jphil-WindowsExplorerFileContextMenuTool-1.0-executable.jar \
  execute "G:\My Drive\document.pdf" "available offline"
```

#### XML Output for Scripting

```bash
java --enable-native-access=ALL-UNNAMED \
  -jar target/xyz-jphil-WindowsExplorerFileContextMenuTool-1.0-executable.jar \
  --xml execute "C:\file.txt" "delete"
```

#### CLI Options

```
Usage: java -jar WindowsExplorerFileContextMenuTool.jar [OPTIONS] <command> <file_path> [action]

Commands:
  list <file_path>               List all available context menu commands
  explore <file_path>            Explore available context menu options
  execute <file_path> <action>   Execute a specific action

Options:
  --xml                     Output in XML format with detailed reporting
  --quiet                   Quiet mode (minimal output, no command list)
  --no-list                 Do not show full command list in output
  --help                    Show this help message
```

## API Reference

### Main Class: `WindowsExplorerFileContextMenuTool`

#### Methods

##### `void initializeCOM()`
Initialize COM interface. Must be called before using context menu operations.

##### `void uninitializeCOM()`
Uninitialize COM interface. Should be called when done with operations.

##### `Result discoverCommands(String filePath)`
Discovers all available context menu commands for a file.

**Parameters:**
- `filePath` - Absolute path to the file

**Returns:** `Result` object containing discovered commands

##### `Result executeCommand(String filePath, String action)`
Executes a context menu action on a file.

**Parameters:**
- `filePath` - Absolute path to the file
- `action` - Command name or partial match (case-insensitive)

**Returns:** `Result` object with execution status

##### `Result exploreCommands(String filePath)`
Alias for `discoverCommands()` - explores available commands.

##### `boolean fileExists(String filePath)`
Check if a file exists.

### Result Object

Public API class representing operation results.

#### Fields

- `public boolean success` - Whether the operation succeeded
- `public DiscoveryMethod method` - Discovery method used
- `public String details` - Detailed information
- `public int commandId` - ID of executed command (0 if not executed)
- `public int hresult` - Windows HRESULT code
- `public List<Command> commands` - All discovered commands
- `public List<String> matches` - Matching commands (when multiple matches)

#### Methods

- `boolean isSuccess()` - Check if operation succeeded
- `DiscoveryMethod getMethod()` - Get discovery method
- `String getDetails()` - Get operation details
- `List<Command> getCommands()` - Get all discovered commands
- `List<String> getMatches()` - Get matching command names
- `int getCommandId()` - Get executed command ID
- `String getHResultHex()` - Get HRESULT as hex string

### Command Object

Public API class representing a context menu command.

#### Fields

- `public int id` - Command ID
- `public String name` - Display name
- `public String parent` - Parent menu name (for submenu items)
- `public boolean isSubmenu` - Whether this is a submenu item

### DiscoveryMethod Enum

- `DYNAMIC_SUCCESS` - Commands discovered successfully via COM
- `DYNAMIC_FAILED` - Dynamic discovery failed

## Technical Architecture

### Dynamic Discovery Approach

This tool uses **100% dynamic discovery** for maximum reliability:

1. **No Hardcoded Constants**: All command IDs discovered at runtime via COM
2. **No Caching**: Fresh discovery for every operation ensures accuracy
3. **Windows Shell Integration**: Uses `IShellFolder` and `IContextMenu` COM interfaces
4. **Flexible Matching**: Intelligent case-insensitive partial matching

### Why Dynamic Discovery?

Research revealed context menu command IDs vary by file type:

```
PDF Files:    Available offline = 113, Online only = 114
Excel Files:  Available offline = 111, Online only = 112
Word Files:   Available offline = 111, Online only = 112
Text Files:   Available offline = 109, Online only = 110
```

This variation makes caching unreliable. The dynamic-only approach guarantees correctness.

### Windows COM APIs Used

- **SHParseDisplayName**: Converts file paths to PIDLs
- **SHBindToParent**: Gets parent folder's IShellFolder interface
- **IShellFolder::GetUIObjectOf**: Obtains IContextMenu interface
- **IContextMenu::QueryContextMenu**: Populates menu with commands
- **IContextMenu::InvokeCommand**: Executes selected command

### Java Foreign Function & Memory API

Uses FFI API (stable in Java 22+, LTS in Java 25) for:
- Native library loading (`shell32.dll`, `ole32.dll`, `user32.dll`, `kernel32.dll`)
- COM interface method invocation
- Memory structure handling (MENUITEMINFO, CMINVOKECOMMANDINFO)
- Wide string (UTF-16LE) conversion for Windows APIs

## Project Structure

```
xyz-jphil-WindowsExplorerFileContextMenuTool/
├── pom.xml
├── README.md
├── src/
│   ├── main/java/xyz/jphil/windows_explorer_context_menu_tool/
│   │   ├── WindowsExplorerFileContextMenuTool.java  # Main API
│   │   ├── Command.java                              # Public API
│   │   ├── Result.java                               # Public API
│   │   ├── DiscoveryMethod.java                      # Public API
│   │   ├── cli/
│   │   │   ├── WindowsContextMenuCLI.java           # CLI entry point
│   │   │   └── OutputFormatter.java                  # XML/text output
│   │   └── internal/
│   │       ├── WindowsConstants.java                 # Internal constants
│   │       ├── WindowsNativeUtils.java               # Internal utilities
│   │       └── COMInterface.java                     # Internal COM wrapper
│   └── test/java/xyz/jphil/windows_explorer_context_menu_tool/
│       ├── examples/
│       │   └── LibraryUsageExample.java             # Usage example
│       ├── TestGUID.java
│       └── TestMemorySegmentAPI.java
└── target/
    ├── xyz-jphil-WindowsExplorerFileContextMenuTool-1.0.jar
    └── xyz-jphil-WindowsExplorerFileContextMenuTool-1.0-executable.jar
```

## Limitations

- **Windows Only**: Requires Windows operating system
- **File System Access**: Needs appropriate permissions for target files
- **Context Menu Dependencies**: Relies on properly installed context menu providers
- **Java 25 LTS Required**: Uses Foreign Function & Memory API
- **Performance**: Dynamic discovery has slight overhead (~100ms per operation)

## Running Tests

```bash
# Run all tests
mvn test

# Run specific test
mvn test -Dtest=TestGUID
mvn test -Dtest=TestMemorySegmentAPI
```

## Building and Packaging

```bash
# Build library and shaded JAR
mvn clean package

# Skip tests during build
mvn clean package -DskipTests

# Install to local Maven repository
mvn clean install
```

## Troubleshooting

### "UnsupportedClassVersionError"
**Issue**: Running with Java version < 25

**Solution**: Ensure Java 25+ is installed:
```bash
java -version  # Should show Java 25 or higher
```

### "Failed to initialize COM interface"
**Issue**: COM initialization failed

**Solution**: Ensure running on Windows with proper permissions. Always call `initializeCOM()` before operations and `uninitializeCOM()` in a finally block.

### "File not found" errors
**Issue**: Invalid file path

**Solution**: Use absolute paths with proper escaping:
```java
// Correct
api.executeCommand("C:\\Users\\Name\\file.pdf", "open");

// Incorrect
api.executeCommand("C:\Users\Name\file.pdf", "open");  // Missing escape
api.executeCommand("file.pdf", "open");  // Relative path
```

### Multiple matches found
**Issue**: Command name too generic

**Solution**: Be more specific:
```java
// Too generic
api.executeCommand("file.pdf", "copy");

// More specific
api.executeCommand("file.pdf", "copy link");
```

## License

This project is open source. See individual source files for specific licensing information.

## Acknowledgments

Originally developed as "GDriveContextTool" for Google Drive automation, evolved into a generic Windows Explorer context menu automation library.

Key architectural decisions:
- Eliminated caching due to command ID variations across file types
- Prioritized submenu items in matching algorithms
- Implemented bidirectional string matching for flexible command discovery
- Separated public API from internal implementation
- Used modern Java features (var, pattern matching, records)

## See Also

- [Java Foreign Function & Memory API](https://openjdk.org/jeps/454) - JEP 454
- [Windows Shell Documentation](https://docs.microsoft.com/en-us/windows/win32/shell/) - Microsoft Docs
