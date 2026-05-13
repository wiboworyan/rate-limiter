# Rate Limiter

---

## Features

- Sliding Window Log algorithm
- Token Bucket algorithm
- Thread-safe implementation
- Per-user independent rate limiting
- Extensible architecture
- No external libraries

## Requirements
Java 17+

## Running The Project
### Compile
```bash
javac -d out $(find src -name "*.java")
```

### Run Main Demo
```bash
java -cp out com.example.ratelimiter.Main
```

### Run Tests
```bash
java -ea -cp out com.example.ratelimiter.RateLimiterDemoTest
```
---

## Project Structure

```text
src/
├── main/
│   └── java/
│       └── com/example/ratelimiter/
│           ├── Main.java
│           ├── RateLimiter.java
│           ├── slidingwindow/
│           │   └── SlidingWindowLogRateLimiter.java
│           └── tokenbucket/
│               └── TokenBucketRateLimiter.java
│
└── test/
    └── java/
        └── com/example/ratelimiter/
            └── RateLimiterDemoTest.java
```