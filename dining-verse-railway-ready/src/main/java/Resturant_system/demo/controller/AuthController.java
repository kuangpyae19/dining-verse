package Resturant_system.demo.controller;

import Resturant_system.demo.dto.LoginRequest;
import Resturant_system.demo.dto.LoginResponse;
import Resturant_system.demo.dto.ProfileResponse;
import Resturant_system.demo.entity.AppUser;
import Resturant_system.demo.repository.UserRepository;
import Resturant_system.demo.service.StaffPresenceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UserRepository userRepository;
    private final StaffPresenceService staffPresenceService;

    public AuthController(
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            UserRepository userRepository,
            StaffPresenceService staffPresenceService
    ) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.userRepository = userRepository;
        this.staffPresenceService = staffPresenceService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        try {
            UsernamePasswordAuthenticationToken loginToken =
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.username(),
                            loginRequest.password()
                    );

            Authentication authentication = authenticationManager.authenticate(loginToken);

            SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
            securityContext.setAuthentication(authentication);
            SecurityContextHolder.setContext(securityContext);
            securityContextRepository.saveContext(securityContext, request, response);

            AppUser user = userRepository.findByUsername(loginRequest.username()).orElseThrow();
            user.touch();
            userRepository.save(user);

            return ResponseEntity.ok(new LoginResponse(
                    user.getUsername(),
                    user.getFullName(),
                    user.getRole().name()
            ));
        } catch (AuthenticationException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid username or password."));
        }
    }

    @GetMapping("/me")
    public ProfileResponse me(Authentication authentication) {
        return staffPresenceService.getProfile(authentication.getName());
    }

    @PostMapping("/heartbeat")
    public ProfileResponse heartbeat(Authentication authentication) {
        return staffPresenceService.touchAndGetProfile(authentication.getName());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }
}
