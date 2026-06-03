package app.product.ex01;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class MovieTicketJwtExample {

	public static void main(String[] args) {
		// (1) Tạo ra Secret Key - ✓ SỬ DỤNG KEY ĐỢI ĐÂY CHO CẢ KÍ VÀ XÁC MINH
		Key key = Keys.secretKeyFor(SignatureAlgorithm.HS256);

		// (2) Định nghĩa claims
		Map<String, Object> claims = new HashMap<>();
		claims.put("userId", 123L);
		claims.put("roles", "USER");

		// (3) Thiết lập thời gian phát hành và hết hạn
		Date now = new Date();
		Date expiration = new Date(now.getTime() + 3600 * 1000); // 1 giờ

		// (4) Xây dựng và ký JWT
		String jwtToken = Jwts.builder()
				                  .setClaims(claims)
				                  .setSubject("user@movieticket.com")
				                  .setIssuedAt(now)
				                  .setExpiration(expiration)
				                  .signWith(key, SignatureAlgorithm.HS256)
				                  .compact();

		System.out.println("Generated JWT: " + jwtToken);
		System.out.println("=" .repeat(80));

		// (5) Xác minh JWT với CÙNG SECRET KEY - ✓ KHẮC PHỤC LỖI
		try {
			Claims claim = Jwts.parser()
					                .verifyWith((SecretKey) key)
					                .build()
					                .parseSignedClaims(jwtToken)
					                .getPayload();

			System.out.println("✓ JWT is valid and verified!");
			System.out.println("=" .repeat(80));

			// Trích xuất thông tin từ JWT payload
			String subject = claim.getSubject();
			Long userId = claim.get("userId", Long.class);
			String roles = claim.get("roles", String.class);

			// In ra các thông tin từ JWT
			System.out.println("JWT Payload Information:");
			System.out.println("  Subject: " + subject);
			System.out.println("  User ID: " + userId);
			System.out.println("  Roles: " + roles);
			System.out.println("  Issued At: " + claim.getIssuedAt());
			System.out.println("  Expiration: " + claim.getExpiration());

		} catch (Exception e) {
			System.err.println("✗ Invalid JWT: " + e.getMessage());
		}
	}
}