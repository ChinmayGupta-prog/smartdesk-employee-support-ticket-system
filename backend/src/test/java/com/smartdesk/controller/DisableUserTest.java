package com.smartdesk.controller;

import com.smartdesk.dto.ActiveRequest;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import org.junit.jupiter.api.Test;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class DisableUserTest {
  @Test void disablingAnAccountCancelsItsRefreshTokens(){
    UserRepository users=mock(UserRepository.class);RefreshTokenRepository tokens=mock(RefreshTokenRepository.class);
    User user=new User("Asha","EMP-1","IT","asha@example.com","hash",Role.EMPLOYEE);user.setId(5L);
    when(users.findById(5L)).thenReturn(Optional.of(user));
    new ManagementController(users,null,null,null,null,tokens).active(5L,new ActiveRequest(false));
    assertThat(user.isActive()).isFalse();
    verify(tokens).revokeAll(5L);
  }
}
