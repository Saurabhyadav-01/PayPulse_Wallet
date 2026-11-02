package com.saurabh.paypulse_backend.service;
import com.saurabh.paypulse_backend.security.*;

import static com.saurabh.paypulse_backend.exception.Errors.*;

import com.saurabh.paypulse_backend.entity.RequestRecord;
import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.enums.PrincipalType;
import com.saurabh.paypulse_backend.repository.AccountRepository;
import com.saurabh.paypulse_backend.repository.MerchantRepository;
import com.saurabh.paypulse_backend.repository.RequestRecordRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.*;

import java.time.*;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class IdempotencyService {
    private final AccountRepository accounts;
    private final MerchantRepository merchants;
    private final RequestRecordRepository requests;
    private final ObjectMapper json;
    private final Secrets secrets;

    public record Result(int status, Object body) {
        public static Result created(Object body) {
            return new Result(201, body);
        }
    }

    // The row lock, ledger posting, encrypted receipt and outbox record share one commit.
    @Transactional
    public ResponseEntity<JsonNode> run(
            PrincipalType type,
            UUID id,
            String operation,
            String key,
            Object payload,
            Supplier<Result> work) {
        if (key == null || !key.matches("[A-Za-z0-9_.:-]{1,128}"))
            throw invalid("Invalid Idempotency-Key");
        String digest = Secrets.hash(key);
        String fingerprint = Secrets.hash(json.writeValueAsString(payload));
        UUID owner =
                type == PrincipalType.ACCOUNT
                        ? id
                        : merchants.findById(id).orElseThrow(() -> missing()).getAccount().getId();
        if (accounts.lock(owner).orElseThrow(() -> missing()).getStatus() != AccountStatus.ACTIVE)
            throw forbidden();
        String aad = type + "/" + id + "/" + operation + "/" + digest;
        RequestRecord existing =
                requests.findByPrincipalTypeAndPrincipalIdAndOperationAndIdempotencyKey(
                                type, id, operation, digest)
                        .orElse(null);
        if (existing != null) {
            if (!existing.getRequestHash().equals(fingerprint))
                throw conflict("Key already used with different data");
            JsonNode replay = json.readTree(secrets.open(existing.getResponseBody(), aad));
            return ResponseEntity.status(existing.getResponseStatus())
                    .header("Idempotency-Replayed", "true")
                    .body(replay);
        }

        Result result = work.get();
        String body = json.writeValueAsString(result.body());
        RequestRecord receipt = new RequestRecord();
        receipt.setStatus(com.saurabh.paypulse_backend.enums.RequestStatus.COMPLETED);
        receipt.setPrincipalId(id);
        receipt.setPrincipalType(type);
        receipt.setIdempotencyKey(digest);
        receipt.setOperation(operation);
        receipt.setRequestHash(fingerprint);
        receipt.setResponseStatus(result.status());
        receipt.setResponseBody(secrets.seal(body, aad));
        receipt.setExpiresAt(Instant.now().plus(Duration.ofDays(30)));
        requests.save(receipt);
        return ResponseEntity.status(result.status()).body(json.readTree(body));
    }
}
