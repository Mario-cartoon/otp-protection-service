package com.promoit.otp.delivery;

import com.promoit.otp.domain.DeliveryChannel;

/**
 * Общий контракт для отправки OTP-кодов через канал доставки.
 */
public interface OtpDelivery {
    DeliveryChannel channel();

    void deliver(String destination, String message);
}
