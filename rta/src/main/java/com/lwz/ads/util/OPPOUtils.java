package com.lwz.ads.util;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.util.Base64;

/**
 * @author liweizhou 2024/8/28
 */
public class OPPOUtils {
    
    public static String encode(String data, String base64Key) throws GeneralSecurityException {
        final Key dataKey = new SecretKeySpec(Base64.getDecoder().decode(base64Key), "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, dataKey);
        byte[] encryptData = cipher.doFinal(data.getBytes());
        return Base64.getEncoder().encodeToString(encryptData)
                .replaceAll("\r", "")
                .replaceAll("\n", "");
    }
    
}
