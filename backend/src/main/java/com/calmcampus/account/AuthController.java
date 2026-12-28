package com.calmcampus.account;

import com.calmcampus.demo.DemoData;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // BCrypt reads at most 72 bytes, so longer passwords are refused instead of silently cut.
    public record RegisterRequest(
            @NotBlank(message = "Enter your name.") @Size(max = 100, message = "The name is too long.") String fullName,
            @NotBlank(message = "Enter your email.") @Email(message = "Enter a valid email.") @Size(max = 255) String email,
            @NotNull(message = "Enter a password.") @Size(min = 8, max = 72, message = "Use 8 to 72 characters for the password.") String password) {
    }

    public record LoginRequest(@NotNull String email, @NotNull String password) {
    }

    public record UserResponse(long id, String fullName, String email, boolean demo) {
        static UserResponse of(User user) {
            return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.isDemo());
        }
    }

    private final AccountService accounts;
    private final AuthenticationManager authentication;
    private final SecurityContextRepository contexts;
    private final LoginLimiter limiter;
    private final DemoData demoData;

    public AuthController(AccountService accounts, AuthenticationManager authentication,
                          SecurityContextRepository contexts, LoginLimiter limiter, DemoData demoData) {
        this.accounts = accounts;
        this.authentication = authentication;
        this.contexts = contexts;
        this.limiter = limiter;
        this.demoData = demoData;
    }

    @PostMapping("/register")
    UserResponse register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request, HttpServletResponse response) {
        accounts.register(body.fullName(), body.email(), body.password(), false);
        return signIn(body.email(), body.password(), request, response);
    }

    @PostMapping("/login")
    UserResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        String key = request.getRemoteAddr() + ":" + AccountService.normalise(body.email());
        limiter.check(key);
        try {
            UserResponse user = signIn(body.email(), body.password(), request, response);
            limiter.reset(key);
            return user;
        } catch (AuthenticationException e) { // the same answer for an unknown email and a wrong password
            limiter.addFailure(key);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
    }

    /** A throwaway account full of invented data, so visitors can look around. */
    @PostMapping("/demo")
    UserResponse demo(HttpServletRequest request, HttpServletResponse response) {
        String key = "demo:" + request.getRemoteAddr();
        limiter.check(key);
        limiter.addFailure(key);
        demoData.checkRoom();
        String email = "demo-" + UUID.randomUUID() + "@demo.invalid";
        String password = UUID.randomUUID().toString();
        demoData.fill(accounts.register("Demo student", email, password, true).getId());
        return signIn(email, password, request, response);
    }

    @GetMapping("/me")
    UserResponse me(@AuthenticationPrincipal SignedInUser user) {
        return UserResponse.of(accounts.get(user.id()));
    }

    private UserResponse signIn(String email, String password, HttpServletRequest request, HttpServletResponse response) {
        Authentication result = authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        if (request.getSession(false) != null) {
            request.changeSessionId(); // stops an attacker from reusing a session id they planted earlier
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(result);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        return UserResponse.of(accounts.get(((SignedInUser) result.getPrincipal()).id()));
    }
}
