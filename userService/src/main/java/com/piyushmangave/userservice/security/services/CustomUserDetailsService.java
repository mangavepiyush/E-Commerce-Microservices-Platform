package com.piyushmangave.userservice.security.services;

import com.piyushmangave.userservice.models.User;
import com.piyushmangave.userservice.repositories.UserRepository;
import com.piyushmangave.userservice.security.models.CustomUserDetail;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CustomUserDetailsService implements UserDetailsService
{
    private UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository)
    {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException
    {
        Optional<User> userOptional = userRepository.findByEmail(email);
        if(userOptional.isEmpty())
        {
            throw new UsernameNotFoundException("User not found");
        }

        User user = userOptional.get();

        return org.springframework.security.core.userdetails.User
            .withUsername(user.getEmail())
            .password(user.getPassword())
            .authorities(user.getRoles().stream()
                    .map(role -> new SimpleGrantedAuthority(role.getRole()))
                    .toList())
            .build();
    }
}
