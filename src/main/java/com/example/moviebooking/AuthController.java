package com.example.moviebooking;

import java.time.Instant;
import java.util.*;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mail.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final Accounts accounts;
    private final BCryptPasswordEncoder encoder;
    private final MailSender mail;
    private final SecureRandom random = new SecureRandom();
    @Value("${ADMIN_EMAIL:}") String admin;
    @Value("${MAIL_FROM:cinema@framehouse.test}") String from;
    @Value("${APP_MAIL_MODE:smtp}") String mode;

    AuthController(Accounts accounts, BCryptPasswordEncoder encoder, MailSender mail) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.mail = mail;
    }

    record Profile(String email, String role, String csrf, String delivery) {}
    record Registration(@Email @NotBlank @Size(max=200) String email,
                        @NotBlank @Size(min=10,max=72) String password) {}
    record Verification(@NotNull @Pattern(regexp="[0-9]{6}") String code) {}
    record Pending(String email, String hash, String code, Instant expires,
                   AtomicInteger attempts, AtomicBoolean used) {}

    @GetMapping("/session")
    Profile session(Authentication auth, CsrfToken token) {
        String role = auth == null ? "GUEST" :
            (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")) ? "ADMIN" : "USER");
        return new Profile(auth==null ? "" : auth.getName(),role,token.getToken(),mode);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void register(@Valid @RequestBody Registration data, HttpSession session) {
        String email = SecurityConfig.normalize(data.email());
        if(data.password().getBytes(StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use a password of at most 72 UTF-8 bytes.");
        if(email.equals(SecurityConfig.normalize(admin)) || accounts.existsById(email))
            throw ApiErrors.conflict("This address is unavailable. Try signing in.");
        Instant next=(Instant)session.getAttribute("nextCode");
        if(next!=null && Instant.now().isBefore(next))
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Wait 30 seconds before requesting another code.");
        session.setAttribute("nextCode", Instant.now().plusSeconds(30));
        String code = String.valueOf(100000 + random.nextInt(900000));
        String hash = encoder.encode(data.password());
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("Verify your Framehouse account");
        message.setText("Your Framehouse code is " + code + ". It expires in 10 minutes.");
        try {
            if ("console".equals(mode)) System.out.println("Local registration code for "+email+" = "+code);
            else mail.send(message);
        } catch (MailException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Email delivery failed. Check the SMTP configuration.");
        }
        session.setAttribute("pending",new Pending(email,hash,code,Instant.now().plusSeconds(600),
            new AtomicInteger(5),new AtomicBoolean()));
    }

    @PostMapping("/verify")
    @ResponseStatus(HttpStatus.CREATED)
    void verify(@Valid @RequestBody Verification input, HttpSession session) {
        Pending p = (Pending)session.getAttribute("pending");
        if(p==null || !p.expires().isAfter(Instant.now()) || p.attempts().getAndDecrement()<=0
            || !p.code().equals(input.code()) || !p.used().compareAndSet(false,true))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid or expired code. Request a new code after five attempts.");
        session.removeAttribute("pending");
        try { accounts.saveAndFlush(new Account(p.email(),p.hash())); }
        catch(DataIntegrityViolationException | org.springframework.dao.OptimisticLockingFailureException ex) {
            throw ApiErrors.conflict("Account already exists.");
        }
    }
}
