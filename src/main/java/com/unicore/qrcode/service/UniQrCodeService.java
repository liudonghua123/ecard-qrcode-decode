package com.unicore.qrcode.service;

import com.unicore.qrcode.config.NativeLibraryConfig.UniQrCode;
import com.sun.jna.Pointer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class UniQrCodeService {

    private static final Logger log = LoggerFactory.getLogger(UniQrCodeService.class);
    private final UniQrCode nativeLib;

    public UniQrCodeService(UniQrCode nativeLib) {
        this.nativeLib = nativeLib;
    }

    public Pointer createContext(byte[] properties, byte[] clientId) {
        return nativeLib.create_context_use_properties(properties, properties.length, clientId, clientId.length);
    }

    public void freeContext(Pointer ctx) {
        if (ctx != null) {
            nativeLib.free_context(ctx);
        }
    }

    public Pointer decode(Pointer ctx, String qrData, long sysTime, int offset) {
        byte[] qrBytes = qrData.getBytes(StandardCharsets.UTF_8);
        return nativeLib.decode_qrcode(ctx, qrBytes, qrBytes.length, sysTime, offset);
    }

    public String getData(Pointer ctx, Pointer qrData, int id) {
        byte[] output = new byte[64];
        int len = nativeLib.qrdata_get_data(ctx, qrData, id, output);
        if (len <= 0) {
            return null;
        }
        return new String(output, 0, len, StandardCharsets.UTF_8);
    }

    public void freeQrData(Pointer qrData) {
        if (qrData != null) {
            nativeLib.free_qrdata(qrData);
        }
    }

    public Map<Integer, String> decodeQrCode(String qrData, String properties, String clientId, int timeOffset) {
        Map<Integer, String> result = new HashMap<>();

        if (qrData == null || qrData.isEmpty() || properties == null || properties.isEmpty() || clientId == null || clientId.isEmpty()) {
            log.error("Invalid parameters: qrData or properties or clientId is empty");
            return null;
        }

        Pointer ctx = null;
        Pointer qr = null;

        try {
            byte[] propBytes = properties.getBytes(StandardCharsets.UTF_8);
            byte[] clientIdBytes = clientId.getBytes(StandardCharsets.UTF_8);

            ctx = createContext(propBytes, clientIdBytes);
            if (ctx == null) {
                log.error("Failed to create context");
                return null;
            }

            long sysTime = System.currentTimeMillis() / 1000;
            qr = decode(ctx, qrData, sysTime, timeOffset);
            if (qr == null) {
                log.error("Failed to decode QR code");
                return null;
            }

            int[] dataIds = {1, 2, 3, 4, 5, 6, 7, 8};
            String[] dataNames = {"stuempno", "balance", "virtualphyid", "feetype", "type", "schoolcode", "sex", "tac"};

            for (int i = 0; i < dataIds.length; i++) {
                String value = getData(ctx, qr, dataIds[i]);
                if (value != null) {
                    result.put(dataIds[i], value);
                    log.debug("Data {} ({}): {}", dataIds[i], dataNames[i], value);
                }
            }

            return result;
        } catch (Exception e) {
            log.error("Error decoding QR code", e);
            return null;
        } finally {
            if (qr != null) {
                freeQrData(qr);
            }
            if (ctx != null) {
                freeContext(ctx);
            }
        }
    }
}