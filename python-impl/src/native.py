"""Native library FFI wrapper using cffi.

Based on unicore_ffi.h header definitions:
- Context create_context_use_properties(properties, len, client_id, client_id_len)
- QrData decode_qrcode(ctx, qrdata, qr_len, sys_time, offset)
- void free_context(ctx)
- int get_qrdata_ver(qrdata)
- int qrdata_get_data(ctx, qrdata, id, output)
"""

import os
import sys
import cffi
import platform

ffi = cffi.FFI()

# Include the header definitions
ffi.cdef("""
    typedef void* Context;
    typedef void* QrData;

    Context* create_context_use_properties(const uint8_t* properties,
                                           uint32_t len,
                                           const uint8_t* client_id,
                                           uint32_t client_id_len);

    QrData* decode_qrcode(const Context* ctx,
                          const uint8_t* qrdata,
                          size_t qr_len,
                          unsigned long long sys_time,
                          int offset);

    void free_context(Context* ctx);

    int get_qrdata_ver(const QrData* qrdata);

    int qrdata_get_data(const Context* ctx, const QrData* qrdata, int id, uint8_t* output);

    void free_qrdata(QrData* qr);
""")

# Platform-specific library
_lib = None


def _get_library_path() -> str:
    """Get the native library path based on platform."""
    base_path = os.path.join(os.path.dirname(__file__), "..", "..", "unicore_ffi")

    if sys.platform == "win32":
        lib_path = os.path.join(base_path, "x86_64-windows", "unicore_ffi.dll")
    elif sys.platform == "linux":
        machine = platform.machine()
        if machine == "x86_64":
            lib_path = os.path.join(base_path, "x86_64-linux", "libunicore_ffi.so")
        elif machine == "aarch64":
            lib_path = os.path.join(base_path, "aarch64-linux", "libunicore_ffi.so")
        elif machine.startswith("arm"):
            lib_path = os.path.join(base_path, "armv7a-linux", "libunicore_ffi.so")
        else:
            raise RuntimeError(f"Unsupported Linux architecture: {machine}")
    else:
        lib_path = os.path.join(base_path, "x86_64-linux", "libunicore_ffi.so")

    return lib_path


def load_library():
    """Load the native library."""
    global _lib
    if _lib is not None:
        return _lib

    lib_path = _get_library_path()
    if not os.path.exists(lib_path):
        raise FileNotFoundError(f"Native library not found at: {lib_path}")

    _lib = ffi.dlopen(lib_path)
    return _lib


def get_lib():
    """Get the loaded native library."""
    return load_library()


class NativeContext:
    """Wrapper for native Context pointer."""

    def __init__(self, ptr):
        self._ptr = ptr
        self._lib = get_lib()

    def __del__(self):
        if self._ptr != ffi.NULL:
            self._lib.free_context(self._ptr)

    @property
    def ptr(self):
        return self._ptr


class NativeQrData:
    """Wrapper for native QrData pointer."""

    def __init__(self, ptr):
        self._ptr = ptr
        self._lib = get_lib()

    def __del__(self):
        if self._ptr != ffi.NULL:
            self._lib.free_qrdata(self._ptr)

    @property
    def ptr(self):
        return self._ptr


def create_context(properties: bytes, client_id: bytes) -> NativeContext:
    """Create context using properties and client ID.

    Args:
        properties: Base64 encoded key string
        client_id: Client application ID

    Returns:
        NativeContext wrapper

    Raises:
        RuntimeError: If context creation fails
    """
    lib = get_lib()

    # Copy data to C buffers - ffi.from_buffer creates a temporary buffer
    prop_ptr = ffi.from_buffer(properties)
    client_ptr = ffi.from_buffer(client_id)

    ptr = lib.create_context_use_properties(
        prop_ptr,
        len(properties),
        client_ptr,
        len(client_id)
    )

    if ptr == ffi.NULL:
        raise RuntimeError("Failed to create native context")

    return NativeContext(ptr)


def decode_qrcode(ctx: NativeContext, qrdata: bytes, sys_time: int, offset: int) -> NativeQrData:
    """Decode a QR code.

    Args:
        ctx: NativeContext from create_context
        qrdata: QR code data string
        sys_time: System time in seconds
        offset: Time offset in seconds

    Returns:
        NativeQrData wrapper

    Raises:
        RuntimeError: If decoding fails
    """
    lib = get_lib()

    # Copy QR data to C buffer
    qr_ptr = ffi.from_buffer(qrdata)

    ptr = lib.decode_qrcode(
        ctx.ptr,
        qr_ptr,
        len(qrdata),
        sys_time,
        offset
    )

    if ptr == ffi.NULL:
        raise RuntimeError("Failed to decode QR code")

    return NativeQrData(ptr)


def get_qrdata(ctx: NativeContext, qr_data: NativeQrData, element_id: int) -> bytes:
    """Get data element from decoded QR code.

    Args:
        ctx: NativeContext
        qr_data: NativeQrData from decode_qrcode
        element_id: Data element ID (1-8)

    Returns:
        Data bytes or empty bytes if not found
    """
    lib = get_lib()

    # Allocate output buffer (64 bytes, matching header convention)
    output = ffi.new("uint8_t[]", 64)

    length = lib.qrdata_get_data(ctx.ptr, qr_data.ptr, element_id, output)

    if length <= 0:
        return b""

    # Return exactly 'length' bytes using ffi.buffer
    return bytes(ffi.buffer(output, length))