package com.unicore.qrcode.config;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.unicore.qrcode.service.UniQrCodeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

@Configuration
public class NativeLibraryConfig {

    private static final Logger log = LoggerFactory.getLogger(NativeLibraryConfig.class);

    @Bean
    public UniQrCodeService uniQrCodeService() {
        return new UniQrCodeService(loadNativeLibrary());
    }

    private UniQrCode loadNativeLibrary() {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);

        String libPath;
        if (os.contains("win")) {
            libPath = "/unicore_ffi/x86_64-windows/unicore_ffi.dll";
        } else if (os.contains("linux")) {
            if (arch.contains("aarch64")) {
                libPath = "/unicore_ffi/aarch64-linux/libunicore_ffi.so";
            } else if (arch.contains("arm")) {
                libPath = "/unicore_ffi/armv7a-linux/libunicore_ffi.so";
            } else {
                libPath = "/unicore_ffi/x86_64-linux/libunicore_ffi.so";
            }
        } else if (os.contains("mac")) {
            libPath = "/unicore_ffi/x86_64-linux/libunicore_ffi.so";
        } else {
            throw new RuntimeException("Unsupported OS: " + os);
        }

        try {
            Path tempDir = Files.createTempDirectory("unicore_lib");
            Path tempLib = tempDir.resolve(getLibraryFileName(os));

            try (InputStream is = getClass().getResourceAsStream(libPath)) {
                if (is == null) {
                    File externalLib = new File("unicore_ffi", getExternalLibPath(os));
                    if (externalLib.exists()) {
                        log.info("Loading external library from: {}", externalLib.getAbsolutePath());
                        return Native.load(externalLib.getAbsolutePath(), UniQrCode.class);
                    }
                    throw new RuntimeException("Native library not found: " + libPath);
                }
                Files.copy(is, tempLib, StandardCopyOption.REPLACE_EXISTING);
            }

            tempLib.toFile().deleteOnExit();
            log.info("Loading native library from temp: {}", tempLib);
            return Native.load(tempLib.toAbsolutePath().toString(), UniQrCode.class);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load native library", e);
        }
    }

    private String getLibraryFileName(String os) {
        if (os.contains("win")) {
            return "unicore_ffi.dll";
        }
        return "libunicore_ffi.so";
    }

    private String getExternalLibPath(String os) {
        if (os.contains("win")) {
            return "x86_64-windows/unicore_ffi.dll";
        } else if (os.contains("linux")) {
            return "x86_64-linux/libunicore_ffi.so";
        }
        return "x86_64-linux/libunicore_ffi.so";
    }

    public interface UniQrCode extends Library {
        Pointer create_context_use_properties(byte[] properties, int propLen, byte[] clientID, int clientLen);
        void free_context(Pointer ctx);
        void free_qrdata(Pointer qr);
        int qrdata_get_data(Pointer ctx, Pointer qrdata, int id, byte[] output);
        Pointer decode_qrcode(Pointer ctx, byte[] qrdata, int qr_len, long sys_time, int offset);
    }
}