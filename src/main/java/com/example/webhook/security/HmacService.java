package com.example.webhook.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;

@Service
public class HmacService {
    public String generateSignature(String payload, String secret) throws GeneralSecurityException {
        // Implementation for generating HMAC signature
        //The cryptographic engine that performs HMAC. 
        Mac mac = Mac.getInstance("HmacSHA256");

        //Converting our secret into a byte array using UTF-8 encoding.
        SecretKeySpec secretKey = new SecretKeySpec( secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");

        //This initialises the HMAC engine with our secret key.
        mac.init(secretKey);

        //Process the payload bytes using hmac 
        byte[] signatureBytes = mac.doFinal( payload.getBytes(StandardCharsets.UTF_8));

        //Converts the byte array into a hexadecimal string
        return HexFormat.of().formatHex(signatureBytes);
    }

    //We use the bytes[] payload so we can verify before converting to java object due to @RequestBody in controller
    public String generateSignature(byte[] payload, String secret) throws GeneralSecurityException {
        // Implementation for generating HMAC signature
        //The cryptographic engine that performs HMAC. 
        Mac mac = Mac.getInstance("HmacSHA256");

        //Converting our secret into a byte array using UTF-8 encoding.
        SecretKeySpec secretKey = new SecretKeySpec( secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");

        //This initialises the HMAC engine with our secret key.
        mac.init(secretKey);

        //Process the payload bytes using hmac 
        byte[] signatureBytes = mac.doFinal(payload);

        //Converts the byte array into a hexadecimal string
        return HexFormat.of().formatHex(signatureBytes);
    }

    public boolean verifySignature(String payload,String secret,String receivedSignature) throws GeneralSecurityException{
        String expectedSignature = generateSignature(payload, secret);

        return MessageDigest.isEqual(
            expectedSignature.getBytes(StandardCharsets.UTF_8), 
            receivedSignature.getBytes(StandardCharsets.UTF_8)
        );
    }

    public boolean verifySignature(byte[] payload,String secret,String receivedSignature) throws GeneralSecurityException{
        String expectedSignature = generateSignature(payload, secret);

        return MessageDigest.isEqual(
            expectedSignature.getBytes(StandardCharsets.UTF_8), 
            receivedSignature.getBytes(StandardCharsets.UTF_8)
        );
    }
}
