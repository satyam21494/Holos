package com.bankvoiceagent.bankapi.icici;

import com.bankvoiceagent.bankapi.BankApiException;
import com.bankvoiceagent.bankapi.BankApiFailure;
import com.bankvoiceagent.config.IciciBankApiProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Base64;
import java.util.Enumeration;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.vendor", havingValue = "icici")
public class IciciHybridPayloadCodec {

    private static final String OPERATION = "icici_payload_crypto";
    private static final String RSA_TRANSFORMATION = "RSA/ECB/PKCS1Padding";
    private static final String AES_TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final int AES_KEY_BYTES = 16;
    private static final int IV_BYTES = 16;

    private final ObjectMapper objectMapper;
    private final IciciBankApiProperties properties;
    private final PublicKey bankPublicKey;
    private final PrivateKey clientPrivateKey;
    private final SecureRandom secureRandom;

    @Autowired
    public IciciHybridPayloadCodec(
            ObjectMapper objectMapper,
            IciciBankApiProperties properties,
            ResourceLoader resourceLoader
    ) {
        this(
                objectMapper,
                properties,
                loadBankPublicKey(properties, resourceLoader),
                loadClientPrivateKey(properties, resourceLoader),
                new SecureRandom()
        );
    }

    private IciciHybridPayloadCodec(
            ObjectMapper objectMapper,
            IciciBankApiProperties properties,
            PublicKey bankPublicKey,
            PrivateKey clientPrivateKey,
            SecureRandom secureRandom
    ) {
        properties.validateForUse();
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.bankPublicKey = bankPublicKey;
        this.clientPrivateKey = clientPrivateKey;
        this.secureRandom = secureRandom;
    }

    static IciciHybridPayloadCodec forTesting(
            ObjectMapper objectMapper,
            IciciBankApiProperties properties,
            PublicKey bankPublicKey,
            PrivateKey clientPrivateKey,
            SecureRandom secureRandom
    ) {
        return new IciciHybridPayloadCodec(
                objectMapper,
                properties,
                bankPublicKey,
                clientPrivateKey,
                secureRandom
        );
    }

    public JsonNode encode(String service, String requestId, Object request) {
        if (!properties.getCrypto().isEnabled()) {
            return objectMapper.valueToTree(request);
        }

        byte[] sessionKey = randomBytes(AES_KEY_BYTES);
        byte[] iv = randomBytes(IV_BYTES);
        try {
            byte[] plaintext = objectMapper.writeValueAsBytes(request);
            byte[] encryptedData = aes(Cipher.ENCRYPT_MODE, plaintext, sessionKey, iv);
            byte[] encryptedKey = rsa(Cipher.ENCRYPT_MODE, sessionKey, bankPublicKey);

            ObjectNode envelope = objectMapper.createObjectNode();
            envelope.put("requestId", requestId);
            envelope.put("service", service);
            envelope.put("encryptedKey", Base64.getEncoder().encodeToString(encryptedKey));
            envelope.put("oaepHashingAlgorithm", "NONE");
            envelope.put("iv", Base64.getEncoder().encodeToString(iv));
            envelope.put("encryptedData", Base64.getEncoder().encodeToString(encryptedData));
            envelope.put("clientInfo", properties.getCrypto().getClientInfo());
            envelope.put("optionalParam", "");
            return envelope;
        } catch (GeneralSecurityException | JsonProcessingException exception) {
            throw cryptoFailure("Unable to encrypt the ICICI request payload.", exception);
        } finally {
            Arrays.fill(sessionKey, (byte) 0);
            Arrays.fill(iv, (byte) 0);
        }
    }

    public JsonNode decode(JsonNode response) {
        JsonNode encryptedDataNode = response.path("encryptedData");
        if (!encryptedDataNode.isTextual() || encryptedDataNode.asText().isBlank()) {
            if (properties.getCrypto().isAllowPlaintextResponse()) {
                return response;
            }
            throw new BankApiException(
                    BankApiFailure.INVALID_RESPONSE,
                    OPERATION,
                    "ICICI response did not contain an encryptedData envelope."
            );
        }
        if (!properties.getCrypto().isEnabled() || clientPrivateKey == null) {
            throw new BankApiException(
                    BankApiFailure.CONFIGURATION,
                    OPERATION,
                    "ICICI response encryption is enabled but no client private key is configured."
            );
        }

        byte[] sessionKey = null;
        byte[] iv = null;
        try {
            byte[] encryptedKey = decodeBase64(response, "encryptedKey");
            sessionKey = rsa(Cipher.DECRYPT_MODE, encryptedKey, clientPrivateKey);
            byte[] encryptedData = decodeBase64(response, "encryptedData");
            byte[] cipherText;

            JsonNode ivNode = response.path("iv");
            if (ivNode.isTextual() && !ivNode.asText().isBlank()) {
                iv = Base64.getDecoder().decode(ivNode.asText());
                cipherText = encryptedData;
            } else {
                if (encryptedData.length <= IV_BYTES) {
                    throw new BankApiException(
                            BankApiFailure.INVALID_RESPONSE,
                            OPERATION,
                            "ICICI encrypted response is too short to contain an IV."
                    );
                }
                iv = Arrays.copyOfRange(encryptedData, 0, IV_BYTES);
                cipherText = Arrays.copyOfRange(encryptedData, IV_BYTES, encryptedData.length);
            }

            byte[] plaintext = aes(Cipher.DECRYPT_MODE, cipherText, sessionKey, iv);
            return objectMapper.readTree(plaintext);
        } catch (GeneralSecurityException | IOException | IllegalArgumentException exception) {
            throw new BankApiException(
                    BankApiFailure.INVALID_RESPONSE,
                    OPERATION,
                    null,
                    "Unable to decrypt the ICICI response payload.",
                    exception
            );
        } finally {
            if (sessionKey != null) {
                Arrays.fill(sessionKey, (byte) 0);
            }
            if (iv != null) {
                Arrays.fill(iv, (byte) 0);
            }
        }
    }

    private byte[] randomBytes(int size) {
        byte[] value = new byte[size];
        secureRandom.nextBytes(value);
        return value;
    }

    private static byte[] aes(
            int mode,
            byte[] input,
            byte[] key,
            byte[] iv
    ) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
        cipher.init(mode, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        return cipher.doFinal(input);
    }

    private static byte[] rsa(int mode, byte[] input, Key key) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(RSA_TRANSFORMATION);
        cipher.init(mode, key);
        return cipher.doFinal(input);
    }

    private static byte[] decodeBase64(JsonNode response, String field) {
        JsonNode value = response.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new BankApiException(
                    BankApiFailure.INVALID_RESPONSE,
                    OPERATION,
                    "ICICI encrypted response is missing " + field + "."
            );
        }
        return Base64.getDecoder().decode(value.asText());
    }

    private static PublicKey loadBankPublicKey(
            IciciBankApiProperties properties,
            ResourceLoader resourceLoader
    ) {
        properties.validateForUse();
        if (!properties.getCrypto().isEnabled()) {
            return null;
        }
        Resource certificateResource = resourceLoader.getResource(
                properties.getCrypto().getBankPublicCertificatePath()
        );
        try (InputStream input = certificateResource.getInputStream()) {
            X509Certificate certificate = (X509Certificate) CertificateFactory
                    .getInstance("X.509")
                    .generateCertificate(input);
            return certificate.getPublicKey();
        } catch (GeneralSecurityException | IOException exception) {
            throw cryptoFailure("Unable to load the ICICI public certificate.", exception);
        }
    }

    private static PrivateKey loadClientPrivateKey(
            IciciBankApiProperties properties,
            ResourceLoader resourceLoader
    ) {
        if (!properties.getCrypto().isEnabled()) {
            return null;
        }
        IciciBankApiProperties.Crypto crypto = properties.getCrypto();
        char[] storePassword = crypto.getClientKeyStorePassword().toCharArray();
        String configuredKeyPassword = crypto.getClientKeyPassword();
        char[] keyPassword = (configuredKeyPassword == null || configuredKeyPassword.isBlank())
                ? storePassword.clone()
                : configuredKeyPassword.toCharArray();
        try (InputStream input = resourceLoader.getResource(crypto.getClientKeyStorePath()).getInputStream()) {
            KeyStore keyStore = KeyStore.getInstance(crypto.getClientKeyStoreType());
            keyStore.load(input, storePassword);
            String alias = keyAlias(keyStore, crypto.getClientKeyAlias());
            Key key = keyStore.getKey(alias, keyPassword);
            if (!(key instanceof PrivateKey privateKey)) {
                throw new BankApiException(
                        BankApiFailure.CONFIGURATION,
                        OPERATION,
                        "Configured ICICI client key entry is not a private key."
                );
            }
            return privateKey;
        } catch (GeneralSecurityException | IOException exception) {
            throw cryptoFailure("Unable to load the ICICI client private key.", exception);
        } finally {
            Arrays.fill(storePassword, '\0');
            Arrays.fill(keyPassword, '\0');
        }
    }

    private static String keyAlias(KeyStore keyStore, String configuredAlias)
            throws GeneralSecurityException {
        if (configuredAlias != null && !configuredAlias.isBlank()) {
            return configuredAlias;
        }
        Enumeration<String> aliases = keyStore.aliases();
        while (aliases.hasMoreElements()) {
            String alias = aliases.nextElement();
            if (keyStore.isKeyEntry(alias)) {
                return alias;
            }
        }
        throw new BankApiException(
                BankApiFailure.CONFIGURATION,
                OPERATION,
                "ICICI client key store does not contain a private key entry."
        );
    }

    private static BankApiException cryptoFailure(String message, Exception cause) {
        return new BankApiException(
                BankApiFailure.CONFIGURATION,
                OPERATION,
                null,
                message,
                cause
        );
    }
}
