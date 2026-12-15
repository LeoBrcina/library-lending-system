package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.service.dto.UserAccountSummary;

import java.util.List;

public interface AdminUserService {

    List<UserAccountSummary> findAllUsers();

    void setAccountEnabled(Long userId, boolean enabled);
}
