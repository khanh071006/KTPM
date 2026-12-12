package com.example.demo.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.stereotype.Component;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.JwtService;
import org.springframework.lang.NonNull; 
import java.io.IOException;
import java.util.Collections;

/**
 * Đọc JWT trong header Authorization và gắn người dùng vào phiên xử lý.
 * Token chỉ được chấp nhận khi tài khoản còn tồn tại, chưa bị khóa và quyền trong token khớp quyền hiện tại trong CSDL.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter { 

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request, 
            @NonNull HttpServletResponse response, 
            @NonNull FilterChain chain) throws ServletException, IOException {

        String token = request.getHeader("Authorization");

        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7); 

            try {
                String username = jwtService.extractUsername(token);
                String role = jwtService.extractRole(token);

                if (username != null && role != null && SecurityContextHolder.getContext().getAuthentication() == null
                        && isAccountUsable(username, role)) {
                    User user = new User(username, "", Collections.singleton(new SimpleGrantedAuthority(role)));
                    Authentication authentication =
                            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception e) {
                System.out.println("⛔ Invalid Token: " + e.getMessage());
            }
        }
        chain.doFilter(request, response);
    }

    /** Tài khoản phải còn trong CSDL, đang hoạt động và có đúng quyền ghi trong token. */
    private boolean isAccountUsable(String username, String role) {
        com.example.demo.entity.User account = userRepository.findByName(username);
        return account != null
                && account.isActivation()
                && role.equals("ROLE_" + account.getRole());
    }
}
