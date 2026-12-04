package io.github.hugodavidrs.turnos.auth;

import io.github.hugodavidrs.turnos.common.ConflictException;
import io.github.hugodavidrs.turnos.common.NotFoundException;
import io.github.hugodavidrs.turnos.user.Role;
import io.github.hugodavidrs.turnos.user.User;
import io.github.hugodavidrs.turnos.user.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    /** Hash válido de una contraseña cualquiera; ver {@link #login}. */
    private final String dummyHash;

    AuthService(UserRepository users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
        this.dummyHash = encoder.encode("contraseña-que-nadie-usa");
    }

    /** El registro público solo crea pacientes; los profesionales los da de alta un administrador. */
    @Transactional
    public TokenResponse register(AuthRequests.Register req) {
        return tokens.issue(createUser(req.email(), req.password(), req.fullName(), Role.PATIENT));
    }

    @Transactional
    public User createUser(String email, String rawPassword, String fullName, Role role) {
        if (users.existsByEmail(email)) {
            throw new ConflictException("correo-registrado", "Ya existe una cuenta con el correo " + email);
        }
        return users.save(new User(email, encoder.encode(rawPassword), fullName, role));
    }

    /**
     * Mismo mensaje y casi el mismo tiempo de respuesta si el correo no existe o si la contraseña
     * es incorrecta: así la API no revela qué correos están registrados.
     */
    @Transactional(readOnly = true)
    public TokenResponse login(AuthRequests.Login req) {
        var user = users.findByEmail(req.email().trim());
        String hash = user.map(User::getPasswordHash).orElse(dummyHash);
        boolean matches = encoder.matches(req.password(), hash);
        if (user.isEmpty() || !matches) {
            throw new BadCredentialsException("Correo o contraseña incorrectos");
        }
        return tokens.issue(user.get());
    }

    @Transactional(readOnly = true)
    public User get(long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Usuario", id));
    }
}
