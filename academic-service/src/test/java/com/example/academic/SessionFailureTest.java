package com.example.academic;
import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
import com.example.academic.security.*;import java.util.*;import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.*;import org.springframework.mock.web.*;import org.springframework.security.core.context.SecurityContextHolder;
import io.jsonwebtoken.*;import io.jsonwebtoken.security.Keys;
class SessionFailureTest {
 String secret="rds7-test-only-signing-key-more-than-thirty-two-bytes";SessionDirectory sessions;JwtAuthenticationFilter filter;String bearer;
 @BeforeEach void setup(){sessions=mock(SessionDirectory.class);filter=new JwtAuthenticationFilter(secret,sessions);bearer="Bearer "+Jwts.builder().setSubject("admin").claim("role","ADMIN").claim("accountId",7L).setExpiration(new Date(System.currentTimeMillis()+60000)).signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 MockHttpServletResponse request(boolean expectedChain)throws Exception{var req=new MockHttpServletRequest("GET","/protected");req.addHeader("Authorization",bearer);var res=new MockHttpServletResponse();var called=new java.util.concurrent.atomic.AtomicBoolean();filter.doFilter(req,res,(a,b)->called.set(true));assertEquals(expectedChain,called.get());return res;}
 SessionDirectory.Session live(boolean enabled){return new SessionDirectory.Session(7L,8L,1L,List.of(1L),"ADMIN","admin",enabled);}
 @Test void authFailureNeverReusesPreviouslyVerifiedPrincipal()throws Exception{when(sessions.get(bearer)).thenReturn(live(true));assertEquals(200,request(true).getStatus());assertNotNull(SecurityContextHolder.getContext().getAuthentication());when(sessions.get(bearer)).thenThrow(new org.springframework.web.client.ResourceAccessException("unavailable"));assertEquals(503,request(false).getStatus());assertNull(SecurityContextHolder.getContext().getAuthentication());verify(sessions,times(2)).get(bearer);}
 @Test void lockedAccountIsRejected()throws Exception{when(sessions.get(bearer)).thenReturn(live(false));assertEquals(401,request(false).getStatus());assertNull(SecurityContextHolder.getContext().getAuthentication());}
 @Test void revokedMembershipCannotReuseOldBranch()throws Exception{when(sessions.get(bearer)).thenReturn(new SessionDirectory.Session(7L,8L,1L,List.of(2L),"ADMIN","admin",true));assertEquals(403,request(false).getStatus());assertNull(SecurityContextHolder.getContext().getAuthentication());}
 @Test void backendAuthFailureAndRevocationHaveDifferentStatus()throws Exception{when(sessions.get(bearer)).thenThrow(org.springframework.web.client.HttpServerErrorException.create(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,"upstream",org.springframework.http.HttpHeaders.EMPTY,new byte[0],null));assertEquals(503,request(false).getStatus());doThrow(org.springframework.web.client.HttpClientErrorException.create(org.springframework.http.HttpStatus.UNAUTHORIZED,"revoked",org.springframework.http.HttpHeaders.EMPTY,new byte[0],null)).when(sessions).get(bearer);assertEquals(401,request(false).getStatus());}
}
