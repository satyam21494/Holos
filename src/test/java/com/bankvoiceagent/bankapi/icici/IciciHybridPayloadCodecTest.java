package com.bankvoiceagent.bankapi.icici;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.config.IciciBankApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IciciHybridPayloadCodecTest {

    private static final String RSA = "RSA/ECB/PKCS1Padding";
    private static final String AES = "AES/CBC/PKCS5Padding";

    private ObjectMapper objectMapper;
    private KeyPair bankKeyPair;
    private KeyPair clientKeyPair;
    private IciciHybridPayloadCodec codec;

    @BeforeEach
    void setUp() throws Exception {
        objectMapper = new ObjectMapper();
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        bankKeyPair = generator.generateKeyPair();
        clientKeyPair = generator.generateKeyPair();

        IciciBankApiProperties properties = new IciciBankApiProperties();
        properties.getCrypto().setBankPublicCertificatePath("classpath:test-bank.cer");
        properties.getCrypto().setClientKeyStorePath("classpath:test-client.p12");
        properties.getCrypto().setClientKeyStorePassword("test-only");
        codec = IciciHybridPayloadCodec.forTesting(
                objectMapper,
                properties,
                bankKeyPair.getPublic(),
                clientKeyPair.getPrivate(),
                new SecureRandom()
        );
    }

    @Test
    void encryptsRequestWithRsaWrappedAesKey() throws Exception {
        JsonNode envelope = codec.encode(
                "CheckBalance",
                "request-123",
                objectMapper.readTree("""
                        {"Type":"DC","MobileNumber":"9999990001","AccountNumber":"000000001234"}
                        """)
        );

        Cipher rsa = Cipher.getInstance(RSA);
        rsa.init(Cipher.DECRYPT_MODE, bankKeyPair.getPrivate());
        byte[] sessionKey = rsa.doFinal(Base64.getDecoder().decode(envelope.path("encryptedKey").asText()));
        byte[] iv = Base64.getDecoder().decode(envelope.path("iv").asText());
        byte[] cipherText = Base64.getDecoder().decode(envelope.path("encryptedData").asText());

        Cipher aes = Cipher.getInstance(AES);
        aes.init(
                Cipher.DECRYPT_MODE,
                new SecretKeySpec(sessionKey, "AES"),
                new IvParameterSpec(iv)
        );
        JsonNode decrypted = objectMapper.readTree(aes.doFinal(cipherText));

        assertThat(envelope.path("requestId").asText()).isEqualTo("request-123");
        assertThat(envelope.path("service").asText()).isEqualTo("CheckBalance");
        assertThat(envelope.path("oaepHashingAlgorithm").asText()).isEqualTo("NONE");
        assertThat(decrypted.path("AccountNumber").asText()).isEqualTo("000000001234");
    }

    @Test
    void decryptsResponseWithIvPrefixedToEncryptedData() throws Exception {
        byte[] sessionKey = "0123456789ABCDEF".getBytes(StandardCharsets.US_ASCII);
        byte[] iv = "FEDCBA9876543210".getBytes(StandardCharsets.US_ASCII);
        byte[] plaintext = """
                {"Balance":"8125.50","Currency":"INR"}
                """.getBytes(StandardCharsets.UTF_8);

        Cipher aes = Cipher.getInstance(AES);
        aes.init(
                Cipher.ENCRYPT_MODE,
                new SecretKeySpec(sessionKey, "AES"),
                new IvParameterSpec(iv)
        );
        byte[] cipherText = aes.doFinal(plaintext);
        byte[] prefixedCipherText = new byte[iv.length + cipherText.length];
        System.arraycopy(iv, 0, prefixedCipherText, 0, iv.length);
        System.arraycopy(cipherText, 0, prefixedCipherText, iv.length, cipherText.length);

        Cipher rsa = Cipher.getInstance(RSA);
        rsa.init(Cipher.ENCRYPT_MODE, clientKeyPair.getPublic());
        byte[] encryptedKey = rsa.doFinal(sessionKey);

        ObjectNode envelope = objectMapper.createObjectNode();
        envelope.put("encryptedKey", Base64.getEncoder().encodeToString(encryptedKey));
        envelope.put("encryptedData", Base64.getEncoder().encodeToString(prefixedCipherText));

        JsonNode decoded = codec.decode(envelope);

        assertThat(decoded.path("Balance").asText()).isEqualTo("8125.50");
        assertThat(decoded.path("Currency").asText()).isEqualTo("INR");
    }
}
