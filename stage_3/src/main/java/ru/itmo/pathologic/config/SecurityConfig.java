package ru.itmo.pathologic.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import ru.itmo.pathologic.repository.ApplicationUserRepository;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }
    @Bean UserDetailsService userDetailsService(ApplicationUserRepository users) {
        return login -> users.findByLogin(login)
            .map(u->new UserPrincipal(u.getUserId(),u.getLogin(),u.getRole(),u.getPasswordHash()))
            .orElseThrow(()->new UsernameNotFoundException("Неверные учетные данные"));
    }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(c->c.csrfTokenRepository(new HttpSessionCsrfTokenRepository()))
            .authorizeHttpRequests(a->a.requestMatchers("/api/public/**","/api/auth/csrf","/api/auth/register","/api/auth/login","/error").permitAll().anyRequest().authenticated())
            .requestCache(c->c.disable())
            .formLogin(f->f.loginProcessingUrl("/api/auth/login").usernameParameter("login")
                .successHandler((req,res,auth)->{res.setContentType("application/json;charset=UTF-8");res.getWriter().write("{\"authenticated\":true}");})
                .failureHandler((req,res,e)->jsonError(res,401,"Неверный логин или пароль")))
            .logout(l->l.logoutUrl("/api/auth/logout").invalidateHttpSession(true).clearAuthentication(true).deleteCookies("JSESSIONID")
                .logoutSuccessHandler((req,res,auth)->res.setStatus(204)))
            .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->jsonError(res,401,"Нужен вход в систему"))
                .accessDeniedHandler((req,res,ex)->jsonError(res,403,"Недостаточно прав или неверный CSRF-токен")));
        return http.build();
    }
    private static void jsonError(jakarta.servlet.http.HttpServletResponse response,int status,String message) throws java.io.IOException {
        response.setStatus(status);response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"message\":\""+message+"\"}");
    }
}
