package com.smartdesk.service;

import com.smartdesk.exception.TooManyAttemptsException;
import java.time.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Counts failed attempts per key (for example one account) and blocks the key once it fails too
 * often.
 */
@Component
public class AttemptLimiter {
  private static final class Entry {
    int failures;
    Instant first;
  }

  private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();
  private final int maxFailures;
  private final Duration window;
  private final Clock clock;

  @Autowired
  public AttemptLimiter(
      @Value("${app.rate-limit.max-failures:5}") int maxFailures,
      @Value("${app.rate-limit.window-minutes:15}") long windowMinutes) {
    this(maxFailures, windowMinutes, Clock.systemUTC());
  }

  public AttemptLimiter(int maxFailures, long windowMinutes, Clock clock) {
    this.maxFailures = maxFailures;
    this.window = Duration.ofMinutes(windowMinutes);
    this.clock = clock;
  }

  /** Throws if this key has already used up its failures in the current window. */
  public void check(String key) {
    Entry e = entries.get(key);
    if (e == null) {
      return;
    }
    synchronized (e) {
      Instant now = clock.instant();
      if (!now.isBefore(e.first.plus(window))) {
        entries.remove(key, e);
        return;
      }
      if (e.failures >= maxFailures) {
        throw new TooManyAttemptsException(
            Duration.between(now, e.first.plus(window)).toSeconds() + 1);
      }
    }
  }

  public void failure(String key) {
    Instant now = clock.instant();
    if (entries.size() > 10_000) {
      entries.entrySet().removeIf(x -> !now.isBefore(x.getValue().first.plus(window)));
    }
    entries.compute(
        key,
        (k, e) -> {
          if (e == null || !now.isBefore(e.first.plus(window))) {
            e = new Entry();
            e.first = now;
          }
          e.failures++;
          return e;
        });
  }

  public void success(String key) {
    entries.remove(key);
  }
}
