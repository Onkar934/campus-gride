package com.campusgrid.security;

import static com.campusgrid.model.Permission.*;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/** URL rules guard the pages and servlets; {@code @PreAuthorize} guards each REST method as well. */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http, CampusUserDetailsService users) throws Exception {
        http.authorizeHttpRequests(a -> a
                .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.INCLUDE, DispatcherType.ERROR).permitAll()
                .requestMatchers("/css/**", "/js/**", "/favicon.ico", "/login", "/error").permitAll()
                .requestMatchers("/timetable", "/api/timetable/**").hasAnyAuthority(TIMETABLE_VIEW_OWN.name(), TIMETABLE_VIEW_ALL.name())
                .requestMatchers("/generate").hasAnyAuthority(TIMETABLE_GENERATE.name(), TIMETABLE_PUBLISH.name())
                .requestMatchers("/floorplan", "/api/floors/**", "/servlet/occupancy").hasAuthority(FLOORPLAN_VIEW.name())
                .requestMatchers("/servlet/export").hasAuthority(REPORT_EXPORT.name())
                .requestMatchers("/availability").hasAnyAuthority(AVAILABILITY_EDIT_OWN.name(), MASTER_MANAGE.name())
                .requestMatchers("/manage/**", "/api/master/**").hasAuthority(MASTER_MANAGE.name())
                .requestMatchers("/users", "/api/users/**").hasAuthority(USER_MANAGE.name())
                .requestMatchers("/roles", "/api/roles/**").hasAuthority(ROLE_MANAGE.name())
                .requestMatchers("/audit").hasAuthority(AUDIT_VIEW.name())
                .anyRequest().authenticated())
            .userDetailsService(users)
            .formLogin(f -> f.loginPage("/login").defaultSuccessUrl("/", true).failureUrl("/login?error").permitAll())
            .logout(l -> l.logoutRequestMatcher(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/logout"))
                .logoutSuccessUrl("/login?logout"))
            .exceptionHandling(e -> e
                // API calls get a status code the JavaScript can handle; pages get the login screen
                .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        PathPatternRequestMatcher.withDefaults().matcher("/api/**"))
                .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"), r -> true))
            .addFilterBefore(new AuthorityRefreshFilter(users), AuthorizationFilter.class);
        return http.build();
    }
}
