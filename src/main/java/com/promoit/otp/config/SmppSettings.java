package com.promoit.otp.config;

import com.promoit.otp.util.Strings;

import java.util.Properties;

/**
 * Неизменяемые настройки SMPP-соединения, загружаемые из `sms.properties`.
 */
public record SmppSettings(
        String host,
        int port,
        String systemId,
        String password,
        String systemType,
        String sourceAddr,
        byte sourceTon,
        byte sourceNpi
) {
    public static SmppSettings from(Properties props) {
        return new SmppSettings(
                props.getProperty("smpp.host", ""),
                parseInt(props.getProperty("smpp.port", "2775"), 2775),
                props.getProperty("smpp.system_id", ""),
                props.getProperty("smpp.password", ""),
                props.getProperty("smpp.system_type", "OTP"),
                props.getProperty("smpp.source_addr", "OTPService"),
                (byte) parseInt(props.getProperty("smpp.source_ton", "5"), 5),
                (byte) parseInt(props.getProperty("smpp.source_npi", "0"), 0)
        );
    }

    public boolean isConfigured() {
        return !Strings.isBlank(host)
                && !Strings.isBlank(systemId)
                && !Strings.isBlank(password)
                && !Strings.isBlank(sourceAddr);
    }

    private static int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
