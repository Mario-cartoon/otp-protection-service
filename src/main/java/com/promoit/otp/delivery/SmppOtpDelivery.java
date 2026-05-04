package com.promoit.otp.delivery;

import com.promoit.otp.config.SmppSettings;
import com.promoit.otp.domain.DeliveryChannel;
import org.jsmpp.bean.Alphabet;
import org.jsmpp.bean.BindType;
import org.jsmpp.bean.ESMClass;
import org.jsmpp.bean.GeneralDataCoding;
import org.jsmpp.bean.NumberingPlanIndicator;
import org.jsmpp.bean.RegisteredDelivery;
import org.jsmpp.bean.SMSCDeliveryReceipt;
import org.jsmpp.bean.TypeOfNumber;
import org.jsmpp.session.BindParameter;
import org.jsmpp.session.SMPPSession;

import java.nio.charset.StandardCharsets;

/**
 * Реализация доставки OTP-кодов по SMS через SMPP.
 */
public class SmppOtpDelivery implements OtpDelivery {
    private final SmppSettings settings;

    public SmppOtpDelivery(SmppSettings settings) {
        this.settings = settings;
    }

    @Override
    public DeliveryChannel channel() {
        return DeliveryChannel.SMS;
    }

    @Override
    public void deliver(String destination, String message) {
        sendCode(destination, message);
    }

    public void sendCode(String destination, String code) {
        SMPPSession session = new SMPPSession();

        try {
            BindParameter bindParameter = new BindParameter(
                    BindType.BIND_TX,
                    settings.systemId(),
                    settings.password(),
                    settings.systemType(),
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    settings.sourceAddr()
            );

            session.connectAndBind(settings.host(), settings.port(), bindParameter);

            session.submitShortMessage(
                    settings.systemType(),
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    settings.sourceAddr(),
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    destination,
                    new ESMClass(),
                    (byte) 0,
                    (byte) 1,
                    null,
                    null,
                    new RegisteredDelivery(SMSCDeliveryReceipt.DEFAULT),
                    (byte) 0,
                    new GeneralDataCoding(Alphabet.ALPHA_DEFAULT),
                    (byte) 0,
                    ("Your code: " + code).getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception e) {
            throw new IllegalStateException("Unable to send SMS via SMPP", e);
        } finally {
            session.unbindAndClose();
        }
    }
}
