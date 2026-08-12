# DLQ Flow - Fixed & Corrected

## 🐛 Issues Found & Fixed

### Issue 1: Test Exception in EmailService
**Problem:** Line 33 had `throw new RuntimeException("Testing retry")` which always failed
```java
// BEFORE (BROKEN)
public void sendEmail(EmailDto emailDto) throws Exception {
    throw new RuntimeException("Testing retry");  // ❌ ALWAYS FAILS
}
```

**Solution:** Restored actual email sending logic
```java
// AFTER (FIXED)
public void sendEmail(EmailDto emailDto) throws Exception {
    Properties props = new Properties();
    props.put("mail.smtp.host", "smtp.gmail.com");
    // ... actual SMTP code
    EmailUtil.sendEmail(session, emailDto.getTo(), ...);  // ✅ WORKS
}
```

---

### Issue 2: Wrong Retry Count Initialization
**Problem:** Main consumer sent `retryCount=3` on first failure
```java
// BEFORE (BROKEN)
catch (Exception exception) {
    emailService.sendToRetry(message, 3);  // ❌ Sets to 3 on FIRST failure!
}
```

**Solution:** Start retry count at 1
```java
// AFTER (FIXED)
catch (Exception exception) {
    emailService.sendToRetry(message, 1);  // ✅ Starts at 1
}
```

---

### Issue 3: JSON Format Error in Retry Message
**Problem:** Message not properly escaped/quoted in JSON
```java
// BEFORE (BROKEN)
String retryMessage = String.format(
    "{\"message\":%s,\"retryCount\":%d,\"timestamp\":%d}",
    message,  // ❌ message is STRING but needs to be QUOTED JSON
    retryCount,
    System.currentTimeMillis()
);
// Result: {"message":{"to":"...invalid JSON}  ❌
```

**Solution:** Properly escape and quote the message
```java
// AFTER (FIXED)
String escapedMessage = objectMapper.writeValueAsString(message);
String retryMessage = String.format(
    "{\"message\":%s,\"retryCount\":%d,\"timestamp\":%d}",
    escapedMessage,  // ✅ Properly escaped JSON string
    retryCount,
    System.currentTimeMillis()
);
// Result: {"message":"{\\"to\\":\\"...\\"}","retryCount":1,...}  ✅
```

---

### Issue 4: Missing Retry Count Increment
**Problem:** Retry attempts kept sending with same count, never progressing
```java
// BEFORE (BROKEN)
@KafkaListener(topics = "user_signedin-retry")
public void handleRetry(String message) {
    try {
        if (retryCount >= MAX_RETRY_ATTEMPTS) {
            // send to DLQ
        }
        emailService.sendEmail(emailDto);
    } catch (Exception exception) {
        emailService.sendToDlq(message, exception);  // ❌ No retry increment!
        // If this fails, it goes to DLQ immediately
        // Doesn't retry with count 2 or 3
    }
}
```

**Solution:** Increment retry count on failure before retrying
```java
// AFTER (FIXED)
@KafkaListener(topics = "user_signedin-retry")
public void handleRetry(String message) {
    try {
        DeadLetterQueueDto dlqDto = objectMapper.readValue(message, DeadLetterQueueDto.class);
        int retryCount = dlqDto.getRetryCount() != null ? dlqDto.getRetryCount() : 0;
        
        if (retryCount >= MAX_RETRY_ATTEMPTS) {
            // send to DLQ
            return;
        }
        
        emailService.sendEmail(emailDto);
    } catch (Exception exception) {
        DeadLetterQueueDto dlqDto = objectMapper.readValue(message, DeadLetterQueueDto.class);
        int currentRetryCount = dlqDto.getRetryCount() != null ? dlqDto.getRetryCount() : 0;
        
        if (currentRetryCount < MAX_RETRY_ATTEMPTS) {
            // INCREMENT count and retry again!
            emailService.sendToRetry(dlqDto.getOriginalMessage(), currentRetryCount + 1);  // ✅
        } else {
            emailService.sendToDlq(dlqDto.getOriginalMessage(), exception);
        }
    }
}
```

---

## ✅ FIXED FLOW DIAGRAM

```
┌─────────────────────────────────────┐
│ Message arrives on user_signedin    │
└────────────┬────────────────────────┘
             ↓
┌─────────────────────────────────────────────┐
│ KafkaSendEmailConsumerClient.sendEmail()    │
└────────────┬────────────────────────────────┘
             ↓
       ┌─────────────────┐
       │ Try Send Email  │
       └────┬────────┬───┘
            │        │
       ✅ OK   ❌ ERROR
            │        │
            ↓        ↓
        [DONE]  ┌────────────────────────────┐
                │ sendToRetry(msg, count=1)  │
                └────────┬───────────────────┘
                         ↓
            ┌────────────────────────────────┐
            │ user_signedin-retry topic      │
            │ Message: {                     │
            │  "message": "{...original...}" │  ✅ Properly quoted JSON
            │  "retryCount": 1,              │  ✅ Starts at 1
            │  "timestamp": 1720...          │
            │ }                              │
            └────────┬────────────────────────┘
                     ↓
       ┌─────────────────────────────────────────┐
       │ KafkaSendEmailConsumerClient.handleRetry()
       │ ATTEMPT #1 (retryCount=1)               │
       └────────┬────────────────────────────────┘
                ↓
          ┌──────────────────────┐
          │ Check retryCount >= 3│
          └──┬────────────────┬──┘
            NO              YES
             │               │
        ✅ OK │          ❌   │ (skip to DLQ)
             │ ❌             │
             ↓  ERROR         │
        [DONE]  │          ┌──┴─────────────────────┐
             │  │          │ sendToDlq()            │
             │  ↓          └────┬──────────────────┘
             │  │               ↓
             │  │  ┌────────────────────────────┐
             │  │  │ user_signedin-dlt (DLQ)    │
             │  │  │ Message: {                 │
             │  │  │  "originalMessage": "..." │
             │  │  │  "error": "...",           │
             │  │  │  "timestamp": ...          │
             │  │  │ }                          │
             │  │  └────────┬───────────────────┘
             │  │           ↓
             │  └─→ sendToRetry(msg, count=2)  ✅ Incremented!
             │           ↓
             │    ┌─────────────────────────────┐
             │    │ user_signedin-retry topic   │
             │    │ ATTEMPT #2 (retryCount=2)   │
             │    └────────┬────────────────────┘
             │             ↓
             │        [Same logic...]
             │             │
             ├─[REPEATS]────┤
             │             │
             ↓             ↓
        Attempt #3   Attempt #4...
        (retryCount   (retryCount >= 3)
         = 2)         → Send to DLQ
```

---

## 📊 CORRECTED FLOW EXAMPLE

### Scenario: Email fails 2 times, succeeds on 3rd attempt

```
T1. Message: {"to": "user@example.com", "subject": "Hello"}
    ↓
T2. KafkaSendEmailConsumerClient.sendEmail()
    ├─ Attempt to send
    ├─ ❌ FAIL (SMTP timeout)
    └─ sendToRetry(message, retryCount=1)
    ↓
T3. user_signedin-retry receives:
    {
      "message": "{\"to\": \"user@example.com\", \"subject\": \"Hello\"}",
      "retryCount": 1,
      "timestamp": 1720694054686
    }
    ↓
T4. KafkaSendEmailConsumerClient.handleRetry()
    ├─ Check: retryCount (1) >= 3? NO
    ├─ Attempt to send
    ├─ ❌ FAIL (Network error)
    └─ sendToRetry(message, retryCount=2)  ✅ INCREMENTED
    ↓
T5. user_signedin-retry receives (AGAIN):
    {
      "message": "{\"to\": \"user@example.com\", \"subject\": \"Hello\"}",
      "retryCount": 2,
      "timestamp": 1720694054687
    }
    ↓
T6. KafkaSendEmailConsumerClient.handleRetry()
    ├─ Check: retryCount (2) >= 3? NO
    ├─ Attempt to send
    ├─ ✅ SUCCESS! Email sent!
    └─ Message discarded (Process complete)
    ↓
RESULT: Email delivered after 3 attempts! 🎉
```

---

## 🔍 Complete Retry Cycle Flow

```
INITIAL FAILURE (Main Topic)
├─ sendToRetry(msg, 1)
│
RETRY TOPIC - ATTEMPT 1
├─ retryCount = 1
├─ Try send
│  ├─ ✅ SUCCESS → DONE
│  └─ ❌ FAIL → sendToRetry(msg, 2)
│
RETRY TOPIC - ATTEMPT 2
├─ retryCount = 2
├─ Try send
│  ├─ ✅ SUCCESS → DONE
│  └─ ❌ FAIL → sendToRetry(msg, 3)
│
RETRY TOPIC - ATTEMPT 3
├─ retryCount = 3
├─ Try send
│  ├─ ✅ SUCCESS → DONE
│  └─ ❌ FAIL → sendToDlq(msg, error)
│
DEAD LETTER QUEUE TOPIC
├─ Message stored
├─ DeadLetterQueueConsumer processes
├─ Logged for manual investigation
└─ Awaits admin action
```

---

## 📋 Changes Made

### 1. `EmailService.java`
✅ Fixed: Removed test exception, restored email sending logic
✅ Fixed: Changed `sendToRetry()` to properly escape JSON

### 2. `KafkaSendEmailConsumerClient.java`
✅ Fixed: Removed test exception
✅ Fixed: Changed `sendToRetry(message, 3)` → `sendToRetry(message, 1)`
✅ Fixed: Added proper retry count increment in `handleRetry()` failure path

### 3. Compilation
✅ Status: **BUILD SUCCESS** ✓

---

## 🧪 Testing the Fixed Flow

### Test Case 1: Successful Email
```
Input: {"to": "test@example.com", "subject": "Test"}
Expected Output: "Email sent successfully to: test@example.com"
Result: ✅ Message discarded (no retry)
```

### Test Case 2: Temporary Failure (Success on 2nd Attempt)
```
Input: {"to": "test@example.com", "subject": "Test"}
Attempt 1: ❌ Fails
→ sendToRetry(msg, 1)
Attempt 2: ✅ Succeeds
Result: ✅ Email delivered
```

### Test Case 3: Persistent Failure (After 3 Attempts)
```
Input: {"to": "test@example.com", "subject": "Test"}
Attempt 1: ❌ Fails → retry with count=1
Attempt 2: ❌ Fails → retry with count=2
Attempt 3: ❌ Fails → retry with count=3
Attempt 4: Check: 3 >= 3? YES → sendToDlq()
Result: ✅ Message moved to DLQ
         DeadLetterQueueConsumer processes and logs
```

---

## ✨ Summary

All 4 issues have been fixed:
1. ✅ Real email sending logic restored
2. ✅ Retry count starts at 1 (not 3)
3. ✅ JSON properly escaped and formatted
4. ✅ Retry count properly incremented on each failure

The flow now works correctly with 3 total attempts before moving to DLQ!
