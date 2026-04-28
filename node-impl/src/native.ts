import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import {
  open,
  define,
  isNullPointer,
  DataType,
  type JsExternal,
  type FuncObj,
  type FieldType
} from 'node-ffi-rs';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const projectRoot = path.resolve(__dirname, '..');

export interface Pointer {
  _ptr: JsExternal;
  isNull(): boolean;
}

interface NativeBindings {
  create_context_use_properties(properties: Buffer, clientId: Buffer): Pointer;
  decode_qrcode(ctxPtr: JsExternal, qrdata: Buffer, sysTime: number, offset: number): Pointer;
  free_context(ctxPtr: JsExternal): void;
  qrdata_get_data(ctxPtr: JsExternal, qrdataPtr: JsExternal, id: number, outputBuf: Buffer): number;
  free_qrdata(qrdataPtr: JsExternal): void;
}

function getPlatformInfo(): { libSubdir: string; libName: string } {
  const platform = os.platform();
  const arch = os.arch();

  let libSubdir: string;
  let libName: string;

  if (platform === 'win32') {
    libSubdir = 'x86_64-windows';
    libName = 'unicore_ffi.dll';
  } else if (platform === 'linux') {
    if (arch === 'x64') {
      libSubdir = 'x86_64-linux';
    } else if (arch === 'arm64') {
      libSubdir = 'aarch64-linux';
    } else if (arch === 'arm') {
      libSubdir = 'armv7a-linux';
    } else {
      throw new Error(`Unsupported Linux architecture: ${arch}`);
    }
    libName = 'libunicore_ffi.so';
  } else if (platform === 'darwin') {
    libSubdir = 'x86_64-darwin';
    libName = 'libunicore_ffi.dylib';
  } else {
    throw new Error(`Unsupported platform: ${platform}`);
  }

  return { libSubdir, libName };
}

function findNativeLib(): string {
  const envPath = process.env.NATIVE_LIB_PATH;
  if (envPath) {
    return envPath;
  }

  const { libSubdir, libName } = getPlatformInfo();
  return path.resolve(projectRoot, '..', 'unicore_ffi', libSubdir, libName);
}

let nativeBindings: NativeBindings | null = null;
const LIB_NAME = 'unicore_ffi';

export async function loadNativeLibrary(): Promise<NativeBindings> {
  if (nativeBindings) {
    return nativeBindings;
  }

  const libPath = findNativeLib();
  console.log(`Loading native library from: ${libPath}`);

  try {
    open({ library: LIB_NAME, path: libPath });

    const funcs = define({
      create_context_use_properties: {
        library: LIB_NAME,
        retType: DataType.External,
        paramsType: [DataType.U8Array, DataType.U32, DataType.U8Array, DataType.U32]
      },
      decode_qrcode: {
        library: LIB_NAME,
        retType: DataType.External,
        paramsType: [DataType.External, DataType.U8Array, DataType.U32, DataType.BigInt, DataType.I32]
      },
      free_context: {
        library: LIB_NAME,
        retType: DataType.Void,
        paramsType: [DataType.External]
      },
      qrdata_get_data: {
        library: LIB_NAME,
        retType: DataType.I32,
        paramsType: [DataType.External, DataType.External, DataType.I32, DataType.U8Array]
      },
      free_qrdata: {
        library: LIB_NAME,
        retType: DataType.Void,
        paramsType: [DataType.External]
      }
    } as FuncObj<FieldType>);

    nativeBindings = {
      create_context_use_properties(properties: Buffer, clientId: Buffer): Pointer {
        const ptr = funcs.create_context_use_properties([properties, properties.length, clientId, clientId.length]) as JsExternal;
        return {
          _ptr: ptr,
          isNull: () => isNullPointer(ptr)
        };
      },

      decode_qrcode(ctxPtr: JsExternal, qrdata: Buffer, sysTime: number, offset: number): Pointer {
        const ptr = funcs.decode_qrcode([ctxPtr, qrdata, qrdata.length, BigInt(sysTime), offset]) as JsExternal;
        return {
          _ptr: ptr,
          isNull: () => isNullPointer(ptr)
        };
      },

      free_context(ctxPtr: JsExternal): void {
        funcs.free_context([ctxPtr]);
      },

      qrdata_get_data(ctxPtr: JsExternal, qrdataPtr: JsExternal, id: number, outputBuf: Buffer): number {
        return funcs.qrdata_get_data([ctxPtr, qrdataPtr, id, outputBuf]) as number;
      },

      free_qrdata(qrdataPtr: JsExternal): void {
        funcs.free_qrdata([qrdataPtr]);
      }
    };

    console.log('Native library loaded successfully');
    return nativeBindings;
  } catch (error) {
    console.warn('Warning: Failed to load native library:', (error as Error).message);
    console.warn('Creating mock implementation - QR decoding will not work');

    nativeBindings = {
      create_context_use_properties(): Pointer {
        return { _ptr: null as unknown as JsExternal, isNull: () => false };
      },
      decode_qrcode(): Pointer {
        return { _ptr: null as unknown as JsExternal, isNull: () => true };
      },
      free_context(): void {},
      qrdata_get_data(): number {
        return -1;
      },
      free_qrdata(): void {}
    };

    return nativeBindings;
  }
}

export function getNativeBindings(): NativeBindings {
  if (!nativeBindings) {
    throw new Error('Native library not loaded. Call loadNativeLibrary() first.');
  }
  return nativeBindings;
}