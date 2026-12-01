package com.techmatrix18.security;

import org.springframework.stereotype.Component;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import java.nio.charset.StandardCharsets;

/**
 * Provides RSA private key for JWT signing.
 *
 * @author Alexander Kuziv <makklays@gmail.com>
 * @company TechMatrix18
 * @version 0.0.1
 * @since 27.01.2026
 */

@Component
public class JwtKeyProvider {

    private final RSAPrivateKey privateKey;

    public JwtKeyProvider(
            @Value("${jwt.private-key-location:file:jwt-private.pem}") Resource privateKeyResource
    ) throws Exception {
        this.privateKey = loadPrivateKey(privateKeyResource);
    }

    public RSAPrivateKey getPrivateKey() {
        return privateKey;
    }

    private RSAPrivateKey loadPrivateKey(Resource resource) throws Exception {
        String rawKey;
        try (var inputStream = resource.getInputStream()) {
            rawKey = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load RSA private key from: " + resource.getDescription(), e);
        }

        String key = rawKey
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");

        byte[] decoded = Base64.getDecoder().decode(key);
        return (RSAPrivateKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }
}

