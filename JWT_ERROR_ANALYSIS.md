# Phân Tích Lỗi "Invalid JWT" trong MovieTicketJwtExample

## 1. Tại sao JWT không hợp lệ?

Lỗi "Invalid JWT" xảy ra tại dòng 61 vì **JWT được ký bằng một secret key nhưng được xác minh bằng một secret key hoàn toàn khác**.

### Song song quá trình hiện tại:

```
Quá trình ký (Signing):
├─ Dòng 18: Key key = Keys.secretKeyFor(SignatureAlgorithm.HS256);  
│           → Tạo Secret Key #1 (ví dụ: "abc123xyz...")
├─ Dòng 30-36: Jwts.builder()...signWith(key, SignatureAlgorithm.HS256)
│           → Sử dụng Key #1 để tính HMAC(payload, Key #1)
│           → JWT = Header.Payload.Signature
└─ Kết quả: JWT được ký với Key #1

Quá trình xác minh (Verification):
├─ Dòng 41: Key differentKey = Keys.secretKeyFor(SignatureAlgorithm.HS256);
│           → Tạo Secret Key #2 (ví dụ: "def456uvw...")
│           → ❌ Hoàn toàn khác với Key #1!
├─ Dòng 44-48: Jwts.parser().verifyWith((SecretKey) differentKey)...
│           → Cố gắng xác minh signature bằng Key #2
│           → Tính HMAC(payload, Key #2) và so sánh với signature
│           → HMAC(payload, Key #2) ≠ HMAC(payload, Key #1)
└─ Kết quả: ❌ SignatureException - "Invalid JWT"
```

## 2. Quy trình tạo JWT (JWT Creation Flow)

JWT gồm 3 phần: `Header.Payload.Signature`

```
1. Header Creation
   - Algorithm (HS256)
   - Token type (JWT)

2. Payload Creation  (Claims)
   - userId, roles, subject, issuedAt, expiration
   - Mã hóa Base64

3. Signature Generation
   - HMAC-SHA256(Header.Payload, SecretKey)
   - Kết quả là chữ ký số
```

**Công thức:**
```
Signature = HMAC-SHA256(Base64(Header) + "." + Base64(Payload), SecretKey)
JWT = Base64(Header) + "." + Base64(Payload) + "." + Signature
```

## 3. Quy trình xác minh JWT (JWT Verification Flow)

```
1. Parse JWT
   - Tách Header, Payload, Signature

2. Extract Payload
   - Giải mã Base64 để lấy claims

3. Verify Signature
   - Tính HMAC-SHA256(Header.Payload, SecretKey_verification)
   - So sánh với Signature nhận được
   - ❌ Nếu SecretKey_verification ≠ SecretKey_creation → FAIL

4. Validate Claims
   - Kiểm tra expiration
   - Kiểm tra subject, issuer, v.v.

5. Return Claims nếu hợp lệ
```

## 4. Lỗi cụ thể trong code

| Bước | Lỗi | Nguyên nhân |
|------|-----|-----------|
| Tạo Secret Key (dòng 18) | ✓ Đúng | Tạo một key mạnh HS256 |
| Ký JWT (dòng 30-36) | ✓ Đúng | Sử dụng key này để ký |
| Tạo Secret Key khác (dòng 41) | ❌ **SAI** | Gọi `Keys.secretKeyFor()` lần thứ 2 → Tạo key hoàn toàn mới |
| Xác minh (dòng 44-48) | ❌ **THẤT BẠI** | Signature không khớp vì key khác nhau |

## 5. Giải pháp

**Sử dụng cùng một Secret Key cho cả ký lẫn xác minh:**

```java
// ✓ ĐÚNG: Cùng một key
Key key = Keys.secretKeyFor(SignatureAlgorithm.HS256);

// Ký JWT
Jwts.builder().signWith(key, SignatureAlgorithm.HS256)...

// Xác minh JWT - sử dụng CÙNG key
Jwts.parser().verifyWith((SecretKey) key)...
```

## 6. Key Takeaway

**Bất kỳ thay đổi nào trong secret key đều làm JWT trở nên không hợp lệ vì:**
- HMAC-SHA256 là **xác định** (deterministic)
- Signature = f(Payload, SecretKey)
- Nếu SecretKey thay đổi → Signature tính được sẽ khác → xác minh thất bại

**Điều này là điều mong muốn về mặt bảo mật!** Nó đảm bảo rằng không ai có thể sửa đổi token nếu không có secret key.

