package com.beautethatlasts.salon.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;

import com.beautethatlasts.salon.repository.AdminAccountRepository;
import com.beautethatlasts.salon.repository.CustomerRepository;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class AdminSecurityConfiguration {

    @Bean
    UserDetailsService userDetailsService(AdminAccountRepository admins, CustomerRepository customers) {
        return login -> {
            var admin = admins.findByUsername(login);
            if (admin.isPresent() && admin.get().isEnabled()) {
                var account = admin.get();
                return User.withUsername(account.getUsername()).password(account.getPasswordHash())
                        .roles("ADMIN").build();
            }
            return customers.findByEmail(login.trim().toLowerCase(java.util.Locale.ROOT))
                    .filter(customer -> customer.isEnabled() && customer.getPasswordHash() != null)
                    .map(customer -> User.withUsername(customer.getEmail())
                            .password(customer.getPasswordHash()).roles("CUSTOMER").build())
                    .orElseThrow(() -> new UsernameNotFoundException("Account not found."));
        };
    }

    @Bean
    AuthenticationSuccessHandler roleBasedSuccessHandler() {
        return (request, response, authentication) -> {
            boolean admin = AuthorityUtils.authorityListToSet(authentication.getAuthorities()).contains("ROLE_ADMIN");
            response.sendRedirect(admin ? "/admin/page3" : "/customer/account");
        };
    }

    @Bean
    AuthenticationFailureHandler roleAwareFailureHandler() {
        return (request, response, exception) -> {
            String referer = request.getHeader("Referer");
            response.sendRedirect(referer != null && referer.contains("/admin/page1")
                    ? "/admin/page1?error" : "/user/page1?error");
        };
    }

    @Bean
    AuthenticationEntryPoint roleAwareEntryPoint() {
        return (request, response, exception) -> {
            String target = request.getRequestURI().startsWith("/admin/") ? "/admin/page1" : "/user/page1";
            response.sendRedirect(target);
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            AuthenticationSuccessHandler roleBasedSuccessHandler,
            AuthenticationFailureHandler roleAwareFailureHandler,
            AuthenticationEntryPoint roleAwareEntryPoint) throws Exception {
        return http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/", "/user/page1", "/user/feedback", "/user/page6",
                                "/customer/register", "/css/**", "/admin/page1", "/admin/page2", "/staff/request")
                        .permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/customer/**").hasRole("CUSTOMER")
                        .requestMatchers("/user/page2", "/user/review", "/user/page3", "/user/page4",
                                "/user/page5", "/user/page7", "/appointments").hasRole("CUSTOMER")
                        .anyRequest().denyAll())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(roleAwareEntryPoint))
                .formLogin(form -> form
                        .loginPage("/user/page1")
                        .loginProcessingUrl("/login")
                        .successHandler(roleBasedSuccessHandler)
                        .failureHandler(roleAwareFailureHandler)
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/user/page1?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID"))
                .build();
    }
}
