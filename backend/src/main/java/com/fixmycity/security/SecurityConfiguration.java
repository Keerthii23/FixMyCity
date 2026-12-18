package com.fixmycity.security;
import java.util.Collection;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.core.convert.converter.Converter;
@Configuration @EnableMethodSecurity
public class SecurityConfiguration {
 @Bean SecurityFilterChain securityFilterChain(HttpSecurity http)throws Exception{
  return http.cors(Customizer.withDefaults()).csrf(AbstractHttpConfigurer::disable).formLogin(AbstractHttpConfigurer::disable)
   .httpBasic(AbstractHttpConfigurer::disable).logout(AbstractHttpConfigurer::disable).requestCache(AbstractHttpConfigurer::disable)
   .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/actuator/health","/actuator/health/**").permitAll()
    .requestMatchers("/api/v1/auth/register","/api/v1/auth/login","/api/v1/categories","/api/v1/categories/**").permitAll().anyRequest().authenticated())
   .oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(jwtAuthenticationConverter())))
   .headers(h->h.frameOptions(f->f.deny())).build();
 }
 @Bean JwtAuthenticationConverter jwtAuthenticationConverter(){
  Converter<Jwt,Collection<GrantedAuthority>> converter=jwt->{
   List<String> roles=jwt.getClaimAsStringList("roles");
   if(roles==null)return List.of();
   return roles.stream().filter(r->r!=null&&r.matches("[A-Z_]+"))
    .map(r->new SimpleGrantedAuthority("ROLE_"+r)).map(GrantedAuthority.class::cast).toList();
  };
  JwtAuthenticationConverter result=new JwtAuthenticationConverter();result.setJwtGrantedAuthoritiesConverter(converter);return result;
 }
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
}
