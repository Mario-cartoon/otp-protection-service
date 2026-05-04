package com.promoit.otp.service;

import com.promoit.otp.delivery.FileOtpDelivery;
import com.promoit.otp.delivery.OtpDelivery;
import com.promoit.otp.domain.DeliveryChannel;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

public class OtpDeliveryService {
    private final Map<DeliveryChannel, OtpDelivery> deliveries = new EnumMap<>(DeliveryChannel.class);

    public OtpDeliveryService(Path outboxDir) {
        deliveries.put(DeliveryChannel.FILE, new FileOtpDelivery(DeliveryChannel.FILE, outboxDir.resolve("file-otp.log")));
        deliveries.put(DeliveryChannel.SMS, new FileOtpDelivery(DeliveryChannel.SMS, outboxDir.resolve("sms-emulator.log")));
        deliveries.put(DeliveryChannel.EMAIL, new FileOtpDelivery(DeliveryChannel.EMAIL, outboxDir.resolve("email-emulator.log")));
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
