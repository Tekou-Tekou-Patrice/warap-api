package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.UserRepo;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminAccessService {
	private final UserRepo users;
	private final PasswordService passwords;

	public User requireAdmin(UUID userId, String password) {
		User user = users.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.UNAUTHORIZED, "Compte administrateur introuvable"));
		if (user.getRole() != User.Role.ADMIN || !passwords.matchesAndUpgrade(user, password)) {
			throw new ResponseStatusException(
					HttpStatus.UNAUTHORIZED, "Vérification administrateur refusée");
		}
		return user;
	}
}
