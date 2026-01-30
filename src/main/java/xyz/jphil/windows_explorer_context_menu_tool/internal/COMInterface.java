package xyz.jphil.windows_explorer_context_menu_tool.internal;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;

import static java.lang.foreign.ValueLayout.*;

/**
 * Wrapper for COM interface interactions.
 * This is an internal class not exposed to library users.
 */
public class COMInterface {
    private static final Linker LINKER = Linker.nativeLinker();

    MemorySegment vtable;
    Arena arena;

    public COMInterface(MemorySegment pInterface, Arena arena) {
        this.arena = arena;
        try {
            // Reinterpret with known size (8 bytes for vtable pointer)
            MemorySegment unboundedInterface = MemorySegment.ofAddress(pInterface.address()).reinterpret(8);
            this.vtable = unboundedInterface.get(ADDRESS, 0);
        } catch (Throwable e) {
            e.printStackTrace();
            this.vtable = MemorySegment.NULL;
        }
    }

    public MethodHandle getMethod(int index, FunctionDescriptor descriptor) {
        try {
            // Reinterpret vtable with sufficient size for method pointers
            MemorySegment vtableUnbounded = MemorySegment.ofAddress(vtable.address()).reinterpret((index + 1) * 8L);
            MemorySegment methodPtr = vtableUnbounded.getAtIndex(ADDRESS, index);
            return LINKER.downcallHandle(methodPtr, descriptor);
        } catch (Throwable e) {
            e.printStackTrace();
            return null;
        }
    }

    public void release(MemorySegment pInterface) {
        try {
            // Reinterpret with size for vtable pointer
            MemorySegment unboundedInterface = MemorySegment.ofAddress(pInterface.address()).reinterpret(8);
            MethodHandle release = getMethod(2, FunctionDescriptor.of(JAVA_INT, ADDRESS));
            if (release != null) {
                int refCount = (int) release.invokeExact(pInterface);
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }
}
