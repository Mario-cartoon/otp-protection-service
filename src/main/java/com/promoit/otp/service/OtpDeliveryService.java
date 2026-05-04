package com.promoit.otp.service;

import com.promoit.otp.config.SmppSettings;
import com.promoit.otp.delivery.FileOtpDelivery;
import com.promoit.otp.delivery.EmailNotificationService;
import com.promoit.otp.delivery.OtpDelivery;
import com.promoit.otp.delivery.SmppOtpDelivery;
import com.promoit.otp.domain.DeliveryChannel;

import java.util.Properties;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/**
 * Маршрутизирует OTP-сообщения к реализованному каналу доставки.
 */
public class OtpDeliveryService {
    private final Map<DeliveryChannel, OtpDelivery> deliveries = new EnumMap<>(DeliveryChannel.class);

    public OtpDeliveryService(Path outboxDir, Properties smppProperties) {
        deliveries.put(DeliveryChannel.FILE, new FileOtpDelivery(DeliveryChannel.FILE, outboxDir.resolve("file-otp.log")));
        SmppSettings smppSettings = SmppSettings.from(smppProperties);

        deliveries.put(DeliveryChannel.SMS, smppSettings.isConfigured()
                ? new SmppOtpDelivery(smppSettings)
                : new FileOtpDelivery(DeliveryChannel.SMS, outboxDir.resolve("sms-emulator.log")));
        deliveries.put(DeliveryChannel.EMAIL, new EmailNotificationService());
    }

    public void send(DeliveryChannel channel, String destination, String code, String operationId) {
        OtpDelivery delivery = deliveries.get(channel);
        if (delivery == null) {
            throw new IllegalArgumentException("Unsupported delivery channel: " + channel);
        }
        String message = "OTP for operation '" + operationId + "': " + code;
        delivery.deliver(destination, message);
    }
}
