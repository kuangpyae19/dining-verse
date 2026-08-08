package Resturant_system.demo.service;

import Resturant_system.demo.dto.ProfileResponse;
import Resturant_system.demo.entity.AppUser;
import Resturant_system.demo.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class StaffPresenceService {

    public static final long ONLINE_WINDOW_MINUTES = 2;

    private final UserRepository userRepository;

    public StaffPresenceService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public ProfileResponse touchAndGetProfile(String username) {
        AppUser user = getRequiredUser(username);
        user.touch();
        userRepository.save(user);
        return toProfile(user, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(String username) {
        AppUser user = getRequiredUser(username);
        return toProfile(user, LocalDateTime.now());
    }

    public boolean isOnline(AppUser user, LocalDateTime now) {
        return user.getLastSeenAt() != null
                && !user.getLastSeenAt().isBefore(now.minusMinutes(ONLINE_WINDOW_MINUTES));
    }

    public ProfileResponse toProfile(AppUser user, LocalDateTime now) {
        return new ProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                user.isActive(),
                isOnline(user, now),
                user.getLastSeenAt(),
                user.getRestaurant() == null ? null : user.getRestaurant().getId(),
                user.getRestaurant() == null ? "All Restaurants" : user.getRestaurant().getName()
        );
    }

    private AppUser getRequiredUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Staff account was not found."
                ));
    }
}
