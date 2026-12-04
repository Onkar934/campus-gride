package com.campusgrid.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Servlet filter that re-reads the user's role and permissions from the database on every request, so
 * changing the permission matrix or disabling an account takes effect without a new login.
 */
public class AuthorityRefreshFilter extends OncePerRequestFilter {
    private final CampusUserDetailsService users;

    public AuthorityRefreshFilter(CampusUserDetailsService users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CampusUser old) {
            CampusUser fresh = null;
            try {
                fresh = users.loadUserByUsername(old.getUsername());
            } catch (UsernameNotFoundException ignored) {
                // account was deleted: treated like a disabled one
            }
            SecurityContext ctx = SecurityContextHolder.createEmptyContext();
            if (fresh != null && fresh.isEnabled()) {
                fresh.eraseCredentials();
                ctx.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(fresh, null, fresh.getAuthorities()));
            } else {
                HttpSession session = req.getSession(false);
                if (session != null) session.invalidate();
            }
            SecurityContextHolder.setContext(ctx);
        }
        chain.doFilter(req, res);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String path = req.getRequestURI().substring(req.getContextPath().length());
        return path.startsWith("/css/") || path.startsWith("/js/");
    }
}
