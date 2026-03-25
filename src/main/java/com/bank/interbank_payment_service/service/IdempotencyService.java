package com.bank.interbank_payment_service.service;

import com.bank.interbank_payment_service.dto.TransferResponse;
import tools.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
public class IdempotencyService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    
    private static final String LOCK_PREFIX = "idempotency_lock:";
    private static final String CACHE_PREFIX = "idempotency_cache:";

    public IdempotencyService(RedisTemplate<String, Object> redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public boolean acquireLock(String idempotencyKey) {
        String lockKey = LOCK_PREFIX + idempotencyKey;
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, "LOCKED", Duration.ofSeconds(5));
        return acquired != null && acquired;
    }

    public void releaseLock(String idempotencyKey) {
        String lockKey = LOCK_PREFIX + idempotencyKey;
        redisTemplate.delete(lockKey);
    }

    public void cacheResponse(String idempotencyKey, TransferResponse response) {
        String cacheKey = CACHE_PREFIX + idempotencyKey;
        redisTemplate.opsForValue().set(cacheKey, response, Duration.ofHours(24));
        
        if (response.getTransferId() != null) {
            String idCacheKey = "transfer_id:" + response.getTransferId();
            redisTemplate.opsForValue().set(idCacheKey, response, Duration.ofHours(24));
        }
    }

    public Optional<TransferResponse> getCachedResponse(String idempotencyKey) {
        String cacheKey = CACHE_PREFIX + idempotencyKey;
        Object cachedObj = redisTemplate.opsForValue().get(cacheKey);
        if (cachedObj != null) {
            TransferResponse response = objectMapper.convertValue(cachedObj, TransferResponse.class);
            return Optional.of(response);
        }
        return Optional.empty();
    }

    public Optional<TransferResponse> getResponseByTransferId(String transferId) {
        String cacheKey = "transfer_id:" + transferId;
        Object cachedObj = redisTemplate.opsForValue().get(cacheKey);
        if (cachedObj != null) {
            TransferResponse response = objectMapper.convertValue(cachedObj, TransferResponse.class);
            return Optional.of(response);
        }
        return Optional.empty();
    }
}
