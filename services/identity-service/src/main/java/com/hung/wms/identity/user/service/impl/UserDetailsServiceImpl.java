package com.hung.wms.identity.user.service.impl;

import com.hung.wms.identity.user.entity.UserEntity;
import com.hung.wms.identity.user.repository.UserRepository;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.annotation.Autowired;
import com.hung.wms.identity.common.security.UserPrincipal;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    @Autowired
    private UserRepository userRepository;

    @Override
    @NullMarked
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserEntity userEntity = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Username not found for " + username));

        // UserPrincipal = Spring's User + the user id, so the token can carry the id (claim uid) without a 2nd query
        return new UserPrincipal(userEntity.getId(), userEntity.getUsername(), userEntity.getPassword(),
                AuthorityUtils.createAuthorityList("ROLE_" + userEntity.getRole().name()));
    }
}
