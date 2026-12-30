package com.finance.utils;


import com.finance.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Component
public class JwtUtil {
   private final JwtProperties jwtProperties;


   public JwtUtil(JwtProperties jwtProperties) {
      this.jwtProperties = jwtProperties;
   }

   private SecretKey getSigningKey() {
      return Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
      //这个方法内部会分类字节数来贴算法的标签,还没有加密好
      //java的密码框架只认识字节类型
   }

   public  String  createToken(Long userId,String username){
       Date now = new Date();
       return  Jwts.builder()
              .subject(String.valueOf(userId)).claim("username",username)
              .issuedAt(new Date())
              .expiration(new Date(now.getTime() +jwtProperties.getExpire() * 1000L))
              .signWith(getSigningKey())
              .compact();
   }

   public  Claims parseToken(String token){
   return Jwts.parser()
          .verifyWith(getSigningKey())
          .build()
          .parseSignedClaims(token)
          .getPayload();
   }



}
