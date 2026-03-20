package com.example.demo.service;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.rest.verify.v2.service.Verification;
import com.twilio.rest.verify.v2.service.VerificationCheck;
import com.twilio.type.PhoneNumber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmsService {

    @Value("${twilio.account.sid}")
    private String accountSid;

    @Value("${twilio.auth.token}")
    private String authToken;

    @Value("${twilio.verify.service.sid}")
    private String verifyServiceSid;

    @Value("${twilio.phone.number}")
    private String fromNumber;

    // ── Send regular SMS (for SOS alerts) ──
    public void sendSms(String toPhone, String message) {
        try {
            Twilio.init(accountSid, authToken);

            String formattedPhone = toPhone.startsWith("+")
                    ? toPhone : "+91" + toPhone;

            Message.creator(
                new PhoneNumber(formattedPhone),
                new PhoneNumber(fromNumber),
                message
            ).create();

            System.out.println("✅ SMS sent to: " + toPhone);

        } catch (Exception e) {
            System.out.println("❌ SMS failed: "
                + e.getMessage());
        }
    }

    // ── Send OTP via Twilio Verify ──
    public boolean sendOtp(String toPhone) {
        try {
            Twilio.init(accountSid, authToken);

            String formattedPhone = toPhone.startsWith("+")
                    ? toPhone : "+91" + toPhone;

            Verification.creator(
                verifyServiceSid,
                formattedPhone,
                "sms"
            ).create();

            System.out.println("✅ OTP sent to: " + toPhone);
            return true;

        } catch (Exception e) {
            System.out.println("❌ OTP failed: "
                + e.getMessage());
            return false;
        }
    }

    // ── Verify OTP via Twilio Verify ──
    public boolean verifyOtp(String toPhone, String otp) {
        try {
            Twilio.init(accountSid, authToken);

            String formattedPhone = toPhone.startsWith("+")
                    ? toPhone : "+91" + toPhone;

            VerificationCheck check =
                VerificationCheck.creator(verifyServiceSid)
                    .setTo(formattedPhone)
                    .setCode(otp)
                    .create();

            return "approved".equals(check.getStatus());

        } catch (Exception e) {
            System.out.println("❌ Verify failed: "
                + e.getMessage());
            return false;
        }
    }

    // ── Send SOS Alert SMS ──
    public void sendSosAlert(String toPhone,
            String userName, double lat, double lon) {

        String mapLink = "https://maps.google.com/?q="
                + lat + "," + lon;

        String message = "🚨 SOS ALERT! " + userName
                + " needs your help urgently!"
                + " Location: " + mapLink
                + " Please respond immediately!";

        sendSms(toPhone, message);
    }
}