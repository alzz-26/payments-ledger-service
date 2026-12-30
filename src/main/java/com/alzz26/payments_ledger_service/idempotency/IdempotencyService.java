package com.alzz26.payments_ledger_service.idempotency;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

// Runs an action at most once per idempotency key and returns the saved response
@Service
public class IdempotencyService {
    private final IdempotencyKeyRepository keyRepo;
    private final JsonMapper jsonMapper;

    // Receives the repository and the JSON mapper from Spring (constructor injection)
    public IdempotencyService(IdempotencyKeyRepository key, JsonMapper json) {
        this.keyRepo = key;
        this.jsonMapper = json;
    }

    // New key: runs the action, saves its response and returns it.
    // Known key: returns the saved response without running the action; throws if the request is different.
    @Transactional
    public IdempotencyKey execute(String key, String operation, Object request, int status, Supplier<?> action) {
        String hash = sha256(operation + jsonMapper.writeValueAsString(request));

        int inserted = keyRepo.insertIfNew(key, hash);
        IdempotencyKey saved = keyRepo.findByIdempotencyKey(key).orElseThrow();

        if (inserted == 0) {                          // someone used this key before
            if (!saved.getRequestHash().equals(hash)) {
                throw new IdempotencyKeyReusedException(key);   // -> 422
            }
            return saved;
        }

        Object response = action.get();                  // the transfer runs here
        saved.saveResponse(status, jsonMapper.writeValueAsString(response));
        return saved;
    }

    // Returns the SHA-256 of a text as 64 hex characters
    private String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}